/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.git.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.git.EasyGitService;
import com.sap.cx.boosters.easy.core.git.GitAddress;
import com.sap.cx.boosters.easy.core.helper.EasyConfigurationHelper;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.RepositoryLocation;
import de.hybris.platform.util.Utilities;
import jakarta.annotation.Nonnull;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.eclipse.jgit.api.*;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.api.errors.InvalidRemoteException;
import org.eclipse.jgit.api.errors.TransportException;
import org.eclipse.jgit.errors.RepositoryNotFoundException;
import org.eclipse.jgit.lib.Constants;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.Ref;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;
import org.eclipse.jgit.transport.CredentialsProvider;
import org.eclipse.jgit.transport.RefSpec;
import org.eclipse.jgit.transport.RemoteConfig;
import org.eclipse.jgit.transport.URIish;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.CollectionUtils;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static org.eclipse.jgit.api.Git.open;

/**
 * Default implementation of {@link EasyGitService}
 */
public class DefaultEasyGitService implements EasyGitService {
    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyGitService.class);
    private static final String REMOTE = "origin";
    private static final String REFS_TAGS = "refs/tags/";
    private static final String REFS = "refs/";

    private EasyConfigurationHelper easyConfigurationHelper;

    @Override
    public GIT_STATUS pullRepo(@Nonnull final EasyGitRepositoryModel repo) throws EasyCoreException {
        Objects.requireNonNull(repo, "repository should be set");
        return pullRepo(repo.getUrl(), repo.getBranch(), repo.getLocation(), repo.getLogin(), repo.getSecret());
    }

    private GIT_STATUS pullRepo(final String repoURL, final String repoBranch, final String repoLocation,
                                final String userId,
                                final String secret) throws EasyCoreException {
        final String myRepoBranch = Optional.ofNullable(repoBranch).filter(StringUtils::isNotBlank).orElse("main");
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

        final String destFolder = getDestFolder(repoLocation);

        try {
            final Git git = findRepo(repoURL, destFolder);
            // If no git
            if (git == null) {
                final var directory = new File(destFolder);

                FileUtils.deleteDirectory(directory);
                try (Git ignored = Git.cloneRepository().setURI(repoURL).setBranch(myRepoBranch).setDirectory(directory)
                        .setCredentialsProvider(authentication).call()) {
                    LOG.info("Cloned repository from {} to {}", GitAddress.withoutLogin(repoURL), destFolder);
                }
            } else {
                // Wrap in try-with-resources to guarantee the Git resource is closed after use
                try (git) {
                    switchTo(git, myRepoBranch, authentication);
                    LOG.info("Repository in {} is now at {}", destFolder, getObjectId(git.getRepository()));
                }
            }
        } catch (final InvalidRemoteException ire) {
            return GIT_STATUS.INVALID_URL;
        } catch (final TransportException te) {
            LOG.debug("could not fetch git repository from URL {}, and branch {}", GitAddress.withoutLogin(repoURL), repoBranch, GitAddress.withoutLogin(te));
            return printGitStatus(te);
        } catch (final IOException | GitAPIException exception) {
            throw GitAddress.withoutLogin(exception);
        }
        return GIT_STATUS.DONE;
    }

    private String getDestFolder(final String repoLocation) {
        return RepositoryLocation.resolve(Path.of(easyConfigurationHelper.getRepositoryBaseDirectory()), repoLocation).toString();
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
        if (msg.contains("not found in upstream") || msg.contains("available for fetch")) {
            return GIT_STATUS.BRANCH_NOT_FOUND;
        }
        if (msg.contains("not authorized")) {
            return GIT_STATUS.NOT_AUTHORIZED;
        }
        throw GitAddress.withoutLogin(te);
    }

    /**
     * Returns {@link Git} instance only when contains repository URL is in remote list.
     *
     * @param repoURL        searched URL in remote URLs
     * @param branch         the branch in the repository
     * @param destFolder     directory where Git repository is looked for
     * @param authentication the credentials provider
     * @return returns {@link Git} instance if exists and matches URL from repository URL.
     */
    @Override
    public Git getRepo(final String repoURL, final String branch, final String destFolder, final CredentialsProvider authentication) throws EasyCoreException {
        final Git git = findRepo(repoURL, destFolder);
        try {
            if (git != null && !Strings.CI.equals(branch, git.getRepository().getBranch())) {
                switchTo(git, branch, authentication);
            }
            return git;
        } catch (IOException | GitAPIException exception) {
            throw new EasyCoreException("Exception while retrieving the repository.", GitAddress.withoutLogin(exception));
        }
    }

    /**
     * Opens the checkout in a directory, or returns null if there is none for this URL.
     */
    private Git findRepo(final String repoURL, final String destFolder) throws EasyCoreException {
        final var directory = Paths.get(destFolder).toFile();
        if (!directory.exists()) {
            return null;
        }
        try (final var git = open(directory)) {
            if (null != git.getRepository().getBranch() && doesRemoteURIMatch(repoURL, git.remoteList().call(), destFolder)) {
                return git;
            }
            return null;
        } catch (RepositoryNotFoundException exception) {
            LOG.info("No existing checked out repository available. Cloning repository...");
            return null;
        } catch (IOException | GitAPIException exception) {
            throw new EasyCoreException("Exception while retrieving the repository.", GitAddress.withoutLogin(exception));
        }
    }

    /**
     * Brings the checkout to the state of a branch of the remote repository. This is not a pull: the checkout has no own
     * changes, and a merge fails if the history of the branch is new.
     */
    private void switchTo(final Git git, final String branch, final CredentialsProvider authentication) throws IOException, GitAPIException {
        final String remoteBranch = Constants.R_REMOTES + REMOTE + "/" + branch;
        git.fetch().setCredentialsProvider(authentication).setRemote(REMOTE)
                .setRefSpecs(new RefSpec("+" + Constants.R_HEADS + branch + ":" + remoteBranch)).call();
        git.reset().setMode(ResetCommand.ResetType.HARD).call();
        if (!branch.equals(git.getRepository().getBranch())) {
            // The branch exists already if the repository used it before
            final boolean isNew = git.getRepository().findRef(Constants.R_HEADS + branch) == null;
            git.checkout().setName(branch).setCreateBranch(isNew)
                    .setUpstreamMode(CreateBranchCommand.SetupUpstreamMode.TRACK).setStartPoint(remoteBranch).call();
        }
        git.reset().setMode(ResetCommand.ResetType.HARD).setRef(remoteBranch).call();
    }

    @Override
    public String getCommitId(final String location) {
        final var directory = new File(getDestFolder(location));
        if (directory.exists()) {
            try (final var git = open(directory)) {
                final Repository repository = git.getRepository();
                final String objectId = getObjectId(repository);
                if (objectId != null) return objectId;
            } catch (IOException exception) {
                LOG.debug("Error occurred while finding the commit details", exception);
            }
        }
        return null;
    }

    private static String getObjectId(final Repository repository) throws IOException {
        if (repository != null) {
            final String branch = repository.getBranch();
            if (branch != null) {
                final Ref repositoryRef = repository.findRef(branch);
                if (null != repositoryRef) {
                    final ObjectId objectId = repositoryRef.getObjectId();
                    if (null != objectId) {
                        return objectId.abbreviate(7).name();
                    }
                }
            }
            // Detached HEAD (e.g. a release tag checkout) has no branch ref; resolve HEAD directly.
            final ObjectId head = repository.resolve(Constants.HEAD);
            if (null != head) {
                return head.abbreviate(7).name();
            }
        }
        return null;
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
        LOG.info("could not find in GIT repo in dir: {}, URL {}. Found only ({})", destFolder, GitAddress.withoutLogin(repoURL),
                remoteList);
        return false;
    }

    @Override
    public GIT_STATUS validate(final String repoURL, final String repoBranch, final String userId, final String secret) {
        LOG.debug("repo URL: [{}] Branch: [{}]", GitAddress.withoutLogin(repoURL), repoBranch);
        final GIT_STATUS status = GIT_STATUS.ERROR;
        try {
            final File validationsDirectory = Files.createTempDirectory(Utilities.getPlatformTempDir().toPath(), "gitValidations").toFile();

            final Repository tempLocalRepository = FileRepositoryBuilder.create(validationsDirectory);

            final Git git = Git.wrap(tempLocalRepository);

            final LsRemoteCommand lsCmd = git.lsRemote();
            lsCmd.setRemote(repoURL);
            if (null != userId && null != secret) {
                lsCmd.setCredentialsProvider(new UsernamePasswordCredentialsProvider(userId, secret));
            }

            final Collection<Ref> refs = lsCmd.call();
            if (CollectionUtils.isEmpty(refs)) {
                return GIT_STATUS.INVALID_URL;
            } else {
                LOG.debug("Retrieved refs are : {}", refs);
                if (refs.stream().map(Ref::getName).anyMatch(("refs/heads/" + repoBranch)::equalsIgnoreCase)) {
                    return GIT_STATUS.DONE;
                } else {
                    return GIT_STATUS.BRANCH_NOT_FOUND;
                }
            }

        } catch (final IOException | GitAPIException exception) {
            LOG.error("Error occurred while validating git repository. Refer to debug logs for more details...");
            LOG.debug("Error occurred while validating git repository.", GitAddress.withoutLogin(exception));
        }
        return status;
    }

    @Override
    public GIT_STATUS pullRelease(final String repoURL, final String release, final String repoLocation,
                                  final String userId, final String secret) throws EasyCoreException {
        if (StringUtils.isBlank(release)) {
            return GIT_STATUS.BRANCH_NOT_FOUND;
        }
        final String destFolder = getDestFolder(repoLocation);
        final File directory = new File(destFolder);
        final String tagRef = release.startsWith(REFS) ? release : REFS_TAGS + release;
        final CredentialsProvider authentication = credentialsFor(userId, secret);
        try {
            // Recreate the directory to guarantee a clean checkout of the (immutable) release tag.
            FileUtils.deleteDirectory(directory);
            try (Git ignored = Git.cloneRepository()
                    .setURI(repoURL)
                    .setDirectory(directory)
                    .setBranchesToClone(List.of(tagRef))
                    .setBranch(tagRef)
                    .setCredentialsProvider(authentication)
                    .call()) {
                LOG.info("Cloned repository from {} at release {} to {}", GitAddress.withoutLogin(repoURL), release, destFolder);
            }
        } catch (final InvalidRemoteException ire) {
            return GIT_STATUS.INVALID_URL;
        } catch (final TransportException te) {
            LOG.debug("could not fetch git repository from URL {} for release {}", GitAddress.withoutLogin(repoURL), release, GitAddress.withoutLogin(te));
            return printGitStatus(te);
        } catch (final IOException | GitAPIException exception) {
            throw GitAddress.withoutLogin(exception);
        }
        return GIT_STATUS.DONE;
    }

    @Override
    public List<String> listRemoteTags(final String repoURL, final String userId, final String secret) throws EasyCoreException {
        try {
            final LsRemoteCommand lsCmd = Git.lsRemoteRepository().setRemote(repoURL).setHeads(false).setTags(true);
            final CredentialsProvider authentication = credentialsFor(userId, secret);
            if (null != authentication) {
                lsCmd.setCredentialsProvider(authentication);
            }
            final Collection<Ref> refs = lsCmd.call();
            return refs.stream()
                    .map(Ref::getName)
                    .filter(name -> name.startsWith(REFS_TAGS))
                    .map(name -> name.substring(REFS_TAGS.length()))
                    .filter(name -> !name.endsWith("^{}"))
                    .distinct()
                    .sorted(Comparator.reverseOrder())
                    .toList();
        } catch (final GitAPIException exception) {
            throw new EasyCoreException("Unable to list remote tags for repository: " + GitAddress.withoutLogin(repoURL), GitAddress.withoutLogin(exception));
        }
    }

    /**
     * Builds a credentials provider from a user id and secret, mirroring the token-fallback logic used for
     * repository pulls. Returns {@code null} when both are blank (public repository).
     */
    private CredentialsProvider credentialsFor(final String userId, final String secret) {
        if (StringUtils.isAllBlank(userId, secret)) {
            return null;
        }
        if (StringUtils.isNoneBlank(userId, secret)) {
            return new UsernamePasswordCredentialsProvider(userId, secret);
        }
        final String token = Optional.ofNullable(StringUtils.trimToNull(secret)).orElse(StringUtils.trimToNull(userId));
        return new UsernamePasswordCredentialsProvider(token, "");
    }

    /**
     * Sets easy core helper.
     *
     * @param easyConfigurationHelper the easy core helper
     */
    public void setEasyConfigurationHelper(final EasyConfigurationHelper easyConfigurationHelper) {
        this.easyConfigurationHelper = easyConfigurationHelper;
    }
}
