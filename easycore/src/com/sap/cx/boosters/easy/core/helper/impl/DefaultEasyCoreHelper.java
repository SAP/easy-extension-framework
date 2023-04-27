/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.helper.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.bootstrap.config.ConfigUtil;
import de.hybris.platform.core.Registry;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.internal.dao.DefaultGenericDao;
import de.hybris.platform.util.Utilities;
import groovy.json.JsonSlurper;
import org.apache.commons.codec.digest.MessageDigestAlgorithms;
import org.apache.commons.lang3.StringUtils;
import org.apache.groovy.json.internal.LazyMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.DigestUtils;

import javax.validation.constraints.NotBlank;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.stream.Stream;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.*;

/**
 * The default implementation of {@link EasyCoreHelper} to support following utilities:
 * <ul>
 *     <li>format the version from repository version and extension version</li>
 *     <li>get the path of installation directory for an easy extension</li>
 *     <li>get the path of base data directory</li>
 *     <li>get the path of available version directory for an easy extension</li>
 *     <li>get the path of repository directory for an easy extension</li>
 *     <li>identify if a directory is an easy extension</li>
 *     <li>parse easy extension from a directory</li>
 *     <li>parse easy extension from a repository</li>
 *     <li>sanitize a string to make it alphanumeric</li>
 * </ul>
 */
public class DefaultEasyCoreHelper implements EasyCoreHelper {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyCoreHelper.class);

    private ConfigurationService configurationService;

    private DefaultGenericDao<EasyRepositoryModel> repositoryGenericDao;

    private String ccv2ExtensionIdentifier;

    private boolean easyCheckHashEnabled;

    @Override
    public String formatVersion(String repositoryVersion, String extensionVersion) {
        String formattedVersion;
        if (StringUtils.contains(extensionVersion, "@")) {
            formattedVersion = extensionVersion;
        } else {
            if (StringUtils.isEmpty(repositoryVersion)) {
                formattedVersion = extensionVersion;
            } else {
                formattedVersion = String.format("%s@%s", extensionVersion, repositoryVersion);
            }
        }
        return formattedVersion;
    }

    @Override
    public String getInstallationDirectory(EasyExtension easyExtension) {
        return Path.of(getBaseDataDirectory(), EasyCoreConstants.BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR,
                sanitize(easyExtension.getRepoCode()),
                getExtensionPath(easyExtension, getInstallationVersion(easyExtension))).toString();
    }

    private String getBaseDataDirectory() {
        return Utilities.getPlatformConfig().getSystemConfig().getDataDir().getPath();
    }

    @Override
    public String getAvailableVersionDirectory(EasyExtension easyExtension) {
        return Path.of(getBaseDataDirectory(), EasyCoreConstants.BASE_INSTALLATION_DIR, EasyCoreConstants.EASY_EXTENSIONS_DIR,
                sanitize(easyExtension.getRepoCode()), getExtensionPath(easyExtension, easyExtension.getAvailableVersion())).toString();
    }

    @Override
    public String getRepositoryDirectory(EasyExtension easyExtension) {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE,
                easyExtension.getRepoCode()));
        return Path.of(getRepositoryBaseDirectory(), repositories.get(0).getLocation(), easyExtension.getPath()).toString();
    }

    /**
     * Returns root easy-extensions absolute path.
     *
     * @return Returns root easy-extensions absolute path.
     */
    @Override
    public String getRepositoryBaseDirectory() {
        final String platformTempDir = Utilities.getPlatformConfig().getSystemConfig().getTempDir().getPath();
        final File tmpDir = new File(platformTempDir, EasyCoreConstants.EASY_EXTENSIONS_DIR);
        if (!tmpDir.isDirectory() && !tmpDir.mkdirs() && LOG.isWarnEnabled()) {
            LOG.warn(String.format("Failed to create base directory '%s'.", tmpDir.getAbsolutePath()));
        }

        return tmpDir.getAbsolutePath();
    }

    @Override
    public boolean isEasyExtension(File easyExtensionDir) {
        if (easyExtensionDir.isHidden() || OBJECTS.equals(easyExtensionDir.getName())) {
            return false;
        }

        final var easyExtensionJsonFile = new File(easyExtensionDir, EASY_JSON_FILENAME);
        if (easyExtensionJsonFile.exists() && easyExtensionJsonFile.isFile()) {
            return true;
        }
        LOG.info("File 'easy.json' is missing in directory '{}'. Ignoring it.", easyExtensionDir.getName());
        return false;
    }

    @Override
    public List<EasyExtension> parseEasyExtensions(final EasyRepositoryModel repository) throws EasyCoreException {
        try (Stream<Path> paths = Files.list(Path.of(getRepositoryBaseDirectory(), repository.getLocation()))) {
            return paths.filter(Files::isDirectory).map(Path::toFile).filter(this::isEasyExtension).map(this::parseEasyExtension).toList();
        } catch (IOException exception) {
            throw new EasyCoreException("Unable to list easy extensions...", exception);
        }
    }

    @Override
    public EasyExtension parseEasyExtension(File easyExtensionDir) {
        final LazyMap easyJsonMap = (LazyMap) new JsonSlurper().parse(new File(easyExtensionDir, EASY_JSON_FILENAME));

        EasyExtension easyExtension = EasyExtension.instance().withGroupId((String) easyJsonMap.get(EasyExtension.GROUPID))
                .withId((String) easyJsonMap.get(EasyExtension.ID)).withAvailableVersion((String) easyJsonMap.get(VERSION))
                .withEasyVersion((String) easyJsonMap.get(EasyExtension.EASYVERSION)).withName((String) easyJsonMap.get(EasyExtension.NAME))
                .withDescription((String) easyJsonMap.get(EasyExtension.DESCRIPTION)).withPath(easyExtensionDir.getName())
                .withInit((String) easyJsonMap.get(EasyExtension.INIT)).withGroovyMainPath((String) easyJsonMap.get(GROOVY_MAIN_PATH))
                .withGroovyTestPath((String) easyJsonMap.get(GROOVY_TEST_PATH)).withVendor((String) easyJsonMap.get(EasyExtension.VENDOR))
                .withDocumentation((String) easyJsonMap.get(EasyExtension.DOCUMENTATION));

        parseAuthors(easyJsonMap, easyExtension);
        parseTags(easyJsonMap, easyExtension);
        parseRequires(easyJsonMap, easyExtension);
        parseThumbnail(easyJsonMap, easyExtension);
        return easyExtension;
    }

    @Override
    public boolean isExtensionSupportedWithDeployedEasyVersion(String easyExtensionDirPath) {
        if (configurationService.getConfiguration().getBoolean(EASY_VALIDATE_EASY_VERSION, false)) {
            File easyExtensionDir = Path.of(easyExtensionDirPath).toFile();
            if (easyExtensionDir.exists()) {
                final LazyMap easyJsonMap = (LazyMap) new JsonSlurper().parse(new File(easyExtensionDir, EASY_JSON_FILENAME));
                if (easyJsonMap.containsKey(EasyExtension.EASYVERSION)) {
                    String extensionEasyVersion = String.valueOf(easyJsonMap.get(EasyExtension.EASYVERSION));
                    return ConfigUtil.getPlatformConfig(Registry.class).getExtensionInfo(EXTENSIONNAME).getVersion().equals(extensionEasyVersion);
                } else {
                    return true;
                }
            } else {
                return false;
            }
        } else {
            return true;
        }
    }

    private void parseThumbnail(LazyMap easyJsonMap, EasyExtension easyExtension) {
        if (easyJsonMap.containsKey(EasyExtension.THUMBNAIL)) {
            easyExtension.withThumbnail((String) easyJsonMap.get(EasyExtension.THUMBNAIL));
        } else {
            easyExtension.withThumbnail((String) easyJsonMap.get(EasyExtension.ICON));
        }
    }

    private void parseRequires(LazyMap easyJsonMap, EasyExtension easyExtension) {
        if (easyJsonMap.containsKey(REQUIRES) && easyJsonMap.get(REQUIRES) instanceof LazyMap requires) {
            if (requires.containsKey(EASY) && requires.get(EASY) instanceof List requiredEasyExtensions) {
                easyExtension.withRequiresEasyExtensions(requiredEasyExtensions);
            }
            if (requires.containsKey(COMMERCE) && requires.get(COMMERCE) instanceof List requiredCommerceExtensions) {
                easyExtension.withRequiresCommerceExtensions(requiredCommerceExtensions);
            }
        }
    }

    private void parseTags(LazyMap easyJsonMap, EasyExtension easyExtension) {
        if (easyJsonMap.containsKey(EasyExtension.TAGS) && easyJsonMap.get(EasyExtension.TAGS) instanceof List tags) {
            easyExtension.withTags(tags);
        }
    }

    private void parseAuthors(LazyMap easyJsonMap, EasyExtension easyExtension) {
        if (easyJsonMap.containsKey(EasyExtension.AUTHORS) && easyJsonMap.get(EasyExtension.AUTHORS) instanceof List authors) {
            easyExtension.withAuthors(authors);
        }
    }

    /**
     * Easy enabled boolean.
     *
     * @return the boolean
     */
    @Override
    public boolean easyEnabled() {
        return configurationService.getConfiguration().getBoolean(EASY_ENABLED, true);
    }

    private String getInstallationVersion(EasyExtension easyExtension) {
        return StringUtils.isEmpty(easyExtension.getInstalledVersion()) ?
                easyExtension.getAvailableVersion() : easyExtension.getInstalledVersion();
    }

    private String getExtensionPath(EasyExtension easyExtension, String version) {
        return Path.of(getCommitIdFromVersion(version), easyExtension.getPath()).toString();
    }

    private String getCommitIdFromVersion(String version) {
        return StringUtils.substringAfter(version, "@");
    }

    @Override
    public String sanitize(@NotBlank final String input) {
        return Optional.ofNullable(input).map(i -> i.replaceAll("[^A-Za-z0-9]", StringUtils.EMPTY)).orElse(UUID.randomUUID().toString());
    }

    @Override
    public String getHashForDirectory(String path) throws IOException, NoSuchAlgorithmException {
        MessageDigest md = MessageDigest.getInstance(MessageDigestAlgorithms.SHA_256);
        traverseDirectory(path, md);
        byte[] hashBytes = md.digest();
        return DigestUtils.md5DigestAsHex(hashBytes);
    }

    private void traverseDirectory(String path, MessageDigest md) throws IOException {
        File file = new File(path);
        if (file.isDirectory()) {
            for (File subFile : Objects.requireNonNull(file.listFiles())) {
                traverseDirectory(subFile.getAbsolutePath(), md);
            }
        } else {
            try (InputStream is = new FileInputStream(file)) {
                md.update(is.readAllBytes());
            }
        }
    }

    @Override
    public boolean isDeployedOnModelT() {
        return Registry.getCurrentTenant().getTenantSpecificExtensionNames().contains(ccv2ExtensionIdentifier);
    }

    /**
     * Sets configuration service.
     *
     * @param configurationService the configuration service
     */
    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    /**
     * Sets repository generic dao.
     *
     * @param repositoryGenericDao the repository generic dao
     */
    public void setRepositoryGenericDao(DefaultGenericDao<EasyRepositoryModel> repositoryGenericDao) {
        this.repositoryGenericDao = repositoryGenericDao;
    }

    public void setCcv2ExtensionIdentifier(String ccv2ExtensionIdentifier) {
        this.ccv2ExtensionIdentifier = ccv2ExtensionIdentifier;
    }

    public void setEasyCheckHashEnabled(boolean easyCheckHashEnabled) {
        this.easyCheckHashEnabled = easyCheckHashEnabled;
    }

    @Override
    public boolean isEasyCheckHashEnabled() {
        return easyCheckHashEnabled;
    }
}
