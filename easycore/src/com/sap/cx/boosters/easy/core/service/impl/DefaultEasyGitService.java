/*
 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.service.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.util.Utilities;
import org.apache.commons.configuration.Configuration;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.api.errors.InvalidRemoteException;
import org.eclipse.jgit.api.errors.TransportException;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.transport.RemoteConfig;
import org.eclipse.jgit.transport.URIish;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.FileSystemUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;

import static org.eclipse.jgit.api.Git.open;

/**
 * Default implementation of {@link EasyGitService}
 */
public class DefaultEasyGitService implements EasyGitService {
    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyGitService.class);

    private static final String EASY_EXTENSIONS_SUB_DIR = "easy_extensions";
    public static final String OBJECTS = "objects";

    private ConfigurationService configurationService;

    @Override
    public GIT_STATUS pullRepo(final String destFolder, final String secret) throws EasyCoreException {
        final Configuration c = configurationService.getConfiguration();
        final String repoURL = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_URL);
        final String repoBranch = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_BRANCH, "");
        final String userId = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_USERID, "");
        // fallback to configuration. if secret is null (case for EasyExecuteOnStartup), then try to fetch it from configuration.
        final String currSecret = Optional.ofNullable(secret)
                .orElse(c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET, null));

        if (repoURL == null) {
            return GIT_STATUS.INVALID_URL;
        }

        return pullRepo(repoURL, repoBranch, destFolder, userId, currSecret);
    }

    @Override
    public GIT_STATUS pullRepo(final String repoURL, final String repoBranch, final String destFolder, final String userId,
                               final String secret) throws EasyCoreException {
        final String myRepoBranch = Optional.ofNullable(repoBranch).filter(StringUtils::isNotBlank).orElse(null);
        UsernamePasswordCredentialsProvider authentication;

        // create authentication for cloning
        if (StringUtils.isNoneBlank(userId, secret)) {
            authentication = new UsernamePasswordCredentialsProvider(userId, secret);
        } else {
            // if secret is not filled, maybe username is filled. used as fallback
            final String token = Optional.ofNullable(StringUtils.trimToNull(secret)).filter(StringUtils::isNotBlank)
                    .orElse(StringUtils.trimToNull(userId));
            // case for GitHub just authentication token
            authentication = new UsernamePasswordCredentialsProvider(token, "");
        }

        final Git git = getRepo(repoURL, myRepoBranch, destFolder);
        if (git == null) {
            final File directory = new File(destFolder);

            try {
                FileUtils.deleteDirectory(directory);
                Git.cloneRepository().setURI(repoURL).setBranch(myRepoBranch).setDirectory(directory)
                        .setCredentialsProvider(authentication).call();
            } catch (final InvalidRemoteException ire) {
                return GIT_STATUS.INVALID_URL;
            } catch (final TransportException te) {
                LOG.debug("could not fetch git repository from URL {}, and branch {}", repoURL, repoBranch, te);
                return printGitStatus(te);
            } catch (final IOException | GitAPIException exception) {
                throw new EasyCoreException(exception.getMessage(), exception);
            }
        }
        return GIT_STATUS.DONE;
    }

    /**
     * @throws EasyCoreException passing original exception higher
     */
    private GIT_STATUS printGitStatus(final TransportException te) throws EasyCoreException {
        final String msg = te.getMessage();
        if (msg.contains("cannot open git-upload-pack")) {
            return GIT_STATUS.INVALID_URL;
        }
        if (msg.contains("Authentication is required")) {
            return GIT_STATUS.AUTHENTICATION_REQUIRED;
        }
        if (msg.contains("not found in upstream")) {
            return GIT_STATUS.BRANCH_NOT_FOUND;
        }
        if (msg.contains("not authorized")) {
            return GIT_STATUS.NOT_AUTHORIZED;
        }
        throw new EasyCoreException(te.getMessage(), te);
    }

    /**
     * Returns {@link Git} instance only when contains repository URL is in remote list.
     *
     * @param repoURL    searched URL in remote urls
     * @param branch     the branch in the repository
     * @param destFolder directory where Git repository is looked for
     *
     * @return returns {@link Git} instance if exists and matches URL from repository URL.
     */
    @Override
    public Git getRepo(final String repoURL, final String branch, final String destFolder) throws EasyCoreException {
        final File directory = Paths.get(destFolder).toFile();
        createHiddenObjectsDirectory(directory);
        try (final Git git = open(directory)) {
            if (StringUtils.equalsIgnoreCase(branch, git.getRepository().getBranch())) {
                git.checkout().setName(branch).call();
            }
            //Check URI
            if (doesRemoteURIMatch(repoURL, git.remoteList().call(), destFolder)) {
                return git;
            }
        } catch (IOException | GitAPIException exception) {
            throw new EasyCoreException("Exception while retrieving the repository.", exception);
        }
        return null;
    }

    @Override
    public String getCommitId(String destFolder) {
        final File directory = new File(destFolder);
        if(directory.exists()) {
            try (final Git git = open(directory)) {
            RevWalk walk = new RevWalk(git.getRepository());
            ObjectId main = git.getRepository().resolve("main");
            RevCommit lastCommit = walk.parseCommit(main);
            return lastCommit.getId().getName();
            } catch (IOException exception) {
                LOG.debug("Error occurred while finding the commit details", exception);
            }
        }
        return null;
    }

    private void createHiddenObjectsDirectory(File directory) {
        // Create objects directory for validation
        if(new File(directory, OBJECTS).mkdirs()){
            LOG.debug("Created the 'objects' directory.");
        }else{
            LOG.debug("Failed to create the 'objects' directory.");
        }
    }

    private boolean doesRemoteURIMatch(final String repoURL, final List<RemoteConfig> remoteList, final String destFolder) {
        for (final RemoteConfig remote : remoteList) {
            final List<URIish> uris = remote.getURIs();
            for (final URIish uri : uris) {
                if (null != uri && uri.toString().equals(repoURL)) {
                    return true;
                }
            }
        }
        LOG.info("could not find in GIT repo in dir: {}, URL {}. Found only ({})", destFolder, repoURL,
                remoteList);
        return false;
    }

    /**
     * Returns root easy-extensions absolute path.
     *
     * @return Returns root easy-extensions absolute path.
     */
    public String getEasyExtensionsDir() {
        final String platformTempDir = Utilities.getPlatformConfig().getSystemConfig().getTempDir().getPath();
        final File tmpDir = new File(platformTempDir, EASY_EXTENSIONS_SUB_DIR);
        if (!tmpDir.isDirectory() && !tmpDir.mkdirs() && LOG.isWarnEnabled()) {
            LOG.warn("Failed to create tmp directory '{}'.", tmpDir.getAbsolutePath());
        }

        return tmpDir.getAbsolutePath();
    }

    public ConfigurationService getConfigurationService() {
        return configurationService;
    }

    public void setConfigurationService(final ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    @Override
    public GIT_STATUS validate(final String repoURL, final String repoBranch, final String userId, final String secret)
            throws EasyCoreException {
        LOG.debug("repo URL: [{}] Branch: [{}]", repoURL, repoBranch);

        try {
            final String validationsDirectory = Files.createTempDirectory("gitValidations").toFile().getAbsolutePath();

            final GIT_STATUS result = this.pullRepo(repoURL, repoBranch, validationsDirectory, userId, secret);
            FileSystemUtils.deleteRecursively(Paths.get(validationsDirectory));
            return result;
        } catch (final IOException exception) {
            throw new EasyCoreException(exception.getMessage(), exception);
        }
    }

}
