/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.helper.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import com.sap.cx.boosters.easy.core.extension.validator.EasyExtensionManifestValidator;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.bootstrap.config.ConfigUtil;
import de.hybris.platform.core.Registry;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.util.Utilities;
import jakarta.validation.ValidationException;
import jakarta.validation.constraints.NotBlank;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.Strings;
import org.apache.poi.util.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.Assert;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;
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

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final String MASTER = "master";
    public static final String FLOP = "flop";
    public static final String FLIP = "flip";

    private ConfigurationService configurationService;

    private String ccv2ExtensionIdentifier;

    private boolean easyRepositoryCheckHashEnabled;

    private boolean easyExtensionCheckHashEnabled;

    private EasyExtensionManifestValidator easyExtensionManifestValidator;

    private String easyCheckHashSalt;

    @Override
    public String formatVersion(String repositoryVersion, String extensionVersion) {
        String formattedVersion;
        if (Strings.CS.contains(extensionVersion, "@")) {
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
    public String getInstallationDirectory(EasyExtensionModel extension) {
        if (extension.getRepository() instanceof EasyLocalRepositoryModel localRepository) {
            return Path.of(localRepository.getSourceLocation(), extension.getPath()).toString();
        }


        return Path.of(this.getBaseDataDirectory(), this.getBaseInstallationDir(), EasyCoreConstants.EASY_EXTENSIONS_DIR,
                sanitize(extension.getRepository().getCode()),
                this.getExtensionPath(extension, this.getPhase(extension, ExtensionVersionType.INSTALLED))).toString();
    }

    @Override
    public String getPhase(EasyExtensionModel extension, ExtensionVersionType type) {
        if (type == ExtensionVersionType.INSTALLED) {
            if (!BooleanUtils.isTrue(extension.getInstalled())) {
                throw new EasySystemException("Cannot get installed phase for extension '" + extension.getId() + "': extension is not installed.");
            }
            if (StringUtils.isEmpty(extension.getCurrentPhase())) {
                return this.getInstallationRevision(extension);
            } else {
                // Non legacy mode
                return extension.getCurrentPhase();
            }
        }

        // Always use the inactive slot for AVAILABLE (write target), regardless of version match.
        // Even when available and installed versions are equal, we must write to the inactive slot
        // so a same-version reinstall never overwrites the currently live folder.
        return this.flipPhase(extension.getCurrentPhase());
    }

    private String flipPhase(String currentPhase) {
        return (null == currentPhase || FLOP.equals(currentPhase)) ? FLIP : FLOP;
    }


    private String getBaseInstallationDir() {
        String tenantId = Registry.getCurrentTenant().getTenantID();
        if (tenantId.equals(MASTER)) {
            return EasyCoreConstants.BASE_INSTALLATION_DIR;
        } else {
            return String.format("%s_%s", EasyCoreConstants.BASE_INSTALLATION_DIR, tenantId);
        }
    }

    private String getBaseDataDirectory() {
        return Utilities.getPlatformConfig().getSystemConfig().getDataDir().getPath();
    }

    @Override
    public String getAvailableVersionDirectory(EasyExtensionModel extension) {
        if (extension.getRepository() instanceof EasyLocalRepositoryModel localRepository) {
            Assert.notNull(localRepository.getSourceLocation(), "Source location must be provided for local repository");
            Assert.notNull(extension.getPath(), "Path must be provided for extension.");
            return Path.of(localRepository.getSourceLocation(), extension.getPath()).toString();
        }
        String targetDir = Path.of(this.getBaseDataDirectory(), this.getBaseInstallationDir(), EasyCoreConstants.EASY_EXTENSIONS_DIR,
                sanitize(extension.getRepository().getCode()), this.getExtensionPath(extension, this.getPhase(extension, ExtensionVersionType.AVAILABLE))).toString();
        // When currentPhase is null (legacy/partially-migrated) and the target slot already exists,
        // a prior install failed mid-way leaving stale files. Delete the stale slot so the new install
        // starts clean and does not inherit partially-written content.
        if (extension.getCurrentPhase() == null) {
            java.io.File targetSlot = new java.io.File(targetDir);
            if (targetSlot.exists()) {
                LOG.warn("Extension '{}': currentPhase is null but target slot '{}' already exists — possible incomplete prior install. Deleting stale slot before overwrite.",
                        extension.getId(), targetDir);
                try {
                    org.apache.commons.io.FileUtils.deleteDirectory(targetSlot);
                } catch (java.io.IOException ex) {
                    LOG.error("Extension '{}': failed to delete stale slot '{}' — proceeding, but content may be corrupted.",
                            extension.getId(), targetDir, ex);
                }
            }
        }
        return targetDir;
    }

    private String getAvailableRevision(Object object) {
        switch (object) {
            case null -> {
                return null;
            }
            case String value -> {
                return value;
            }
            case Map<?, ?> map -> {
                if (map.containsKey(ExtensionVersionType.AVAILABLE)) {
                    return map.get(ExtensionVersionType.AVAILABLE).toString();
                }
                if (map.containsKey(AVAILABLE)) {
                    return map.get(AVAILABLE).toString();
                }
            }
            default -> {
                // Unsupported type – fall through to return null
            }
        }
        return null;
    }

    @Override
    public String getRepositoryDirectory(EasyExtensionModel extension) {
        if (extension.getRepository() instanceof EasyLocalRepositoryModel localRepository) {
            return localRepository.getSourceLocation();
        }
        EasyRepositoryModel repository = extension.getRepository();
        return Path.of(this.getRepositoryBaseDirectory(), repository.getLocation(), extension.getPath()).toString();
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
            LOG.warn("Failed to create base directory '{}'.", tmpDir.getAbsolutePath());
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

        Path repositoryLocation = repository instanceof EasyLocalRepositoryModel localRepository ? Path.of(localRepository.getSourceLocation()) : Path.of(getRepositoryBaseDirectory(), repository.getLocation());
        try (Stream<Path> paths = Files.list(repositoryLocation)) {
            List<File> easyJSONList = paths.filter(Files::isDirectory).map(Path::toFile).filter(this::isEasyExtension).toList();
            List<EasyExtension> easyExtensions = new ArrayList<>();
            for (File file : easyJSONList) {
                this.easyExtensionManifestValidator.validate(file.toPath());
                var extension = this.parseEasyExtension(file);

                if (null != extension) {
                    easyExtensions.add(extension);
                }
            }
            return easyExtensions;
        } catch (IOException | ValidationException exception) {
            throw new EasyCoreException("Unable to list easy extensions...", exception);
        }
    }

    @Override
    public EasyExtension parseEasyExtension(File easyExtensionDir) throws IOException {
        EasyExtension extension = OBJECT_MAPPER.readValue(Path.of(easyExtensionDir.getAbsolutePath(), EASY_JSON_FILENAME).toFile(), EasyExtension.class);
        extension.setPath(String.format("/%s", easyExtensionDir.getName()));
        return extension;
    }

    @Override
    public boolean isExtensionSupportedWithDeployedEasyVersion(EasyExtension extension) {
        return this.isSupportedEasyVersion(this.getAvailableRevision(extension.getEasyVersion()));
    }

    @Override
    public boolean isSupportedEasyVersion(Object easyVersion) {
        if (!this.configurationService.getConfiguration().getBoolean(EASY_VALIDATE_EASY_VERSION, false)) {
            return true;
        }
        String versionStr = this.getAvailableRevision(easyVersion);
        if (StringUtils.isBlank(versionStr)) {
            return false;
        }
        String minVersion = this.configurationService.getConfiguration().getString(EasyCoreConstants.MIN_SUPPORTED_EASY_VERSION, null);
        if (StringUtils.isNotBlank(minVersion)) {
            return compareVersions(versionStr, minVersion.trim()) >= 0;
        }
        // fall back to explicit list
        String[] supportedEasyVersions = this.configurationService.getConfiguration().getString(EasyCoreConstants.SUPPORTED_EASY_VERSIONS,
                ConfigUtil.getPlatformConfig(Registry.class).getExtensionInfo(EXTENSIONNAME).getVersion()).split(",");
        return Arrays.stream(supportedEasyVersions).anyMatch(version -> version.trim().equals(versionStr));
    }

    /**
     * Compares two version strings of the form MAJOR[.MINOR[.PATCH...]].
     * Returns negative if v1 < v2, zero if equal, positive if v1 > v2.
     */
    private int compareVersions(String v1, String v2) {
        String[] parts1 = v1.split("\\.");
        String[] parts2 = v2.split("\\.");
        int length = Math.max(parts1.length, parts2.length);
        for (int i = 0; i < length; i++) {
            int seg1 = i < parts1.length ? parseVersionSegment(parts1[i]) : 0;
            int seg2 = i < parts2.length ? parseVersionSegment(parts2[i]) : 0;
            if (seg1 != seg2) {
                return Integer.compare(seg1, seg2);
            }
        }
        return 0;
    }

    private int parseVersionSegment(String segment) {
        try {
            return Integer.parseInt(segment.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    @Override
    public File getInstalledBaseEasyDirectory() {
        String baseDir = this.configurationService.getConfiguration().getString(EasyCoreConstants.CONFIG_EASY_BASE_DATA_DIRECTORY);
        if (StringUtils.isBlank(baseDir)) {
            throw new EasySystemException("Required configuration property '" + EasyCoreConstants.CONFIG_EASY_BASE_DATA_DIRECTORY + "' is not set.");
        }
        return Path.of(baseDir, getBaseInstallationDir()).toFile();
    }

    @Override
    public boolean isAzureBlobMediaStorageStrategyUsed() {
        String defaultMediaStorageStrategy = this.configurationService.getConfiguration().getString(MEDIA_DEFAULT_STORAGE_STRATEGY);
        return Strings.CS.equals(defaultMediaStorageStrategy, CLOUD_AZURE_BLOB_STORAGE_STRATEGY);
    }

    /**
     * Easy enabled boolean.
     *
     * @return the boolean
     */
    @Override
    public boolean easyEnabled() {
        return this.configurationService.getConfiguration().getBoolean(EASY_ENABLED, true);
    }

    private String getInstallationRevision(EasyExtensionModel extension) {
        Map<ExtensionVersionType, String> revMap = extension.getRevision();
        if (revMap == null) {
            return null;
        }
        return BooleanUtils.isTrue(extension.getInstalled())
                ? revMap.get(ExtensionVersionType.INSTALLED)
                : revMap.get(ExtensionVersionType.AVAILABLE);
    }

    private String getExtensionPath(EasyExtensionModel easyExtension, String revision) {
        if (revision == null) {
            throw new EasySystemException("Cannot resolve extension path: revision is null for extension '" + easyExtension.getId() + "'");
        }
        return Path.of(revision, easyExtension.getPath()).toString();
    }

    @Override
    public String sanitize(@NotBlank final String input) {
        return Optional.ofNullable(input).map(i -> i.replaceAll("[^A-Za-z0-9]", StringUtils.EMPTY)).orElse(UUID.randomUUID().toString());
    }

    @Override
    public String getHashForDirectory(String path) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            this.traverseDirectory(path, digest);
            // Apply PBKDF2 on the SHA-256 digest bytes combined with the salt
            byte[] digestBytes = digest.digest();
            PBEKeySpec spec = new PBEKeySpec(bytesToHex(digestBytes).toCharArray(), this.easyCheckHashSalt.getBytes(StandardCharsets.UTF_8), 10000, 128);
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] hashBytes = skf.generateSecret(spec).getEncoded();
            return this.bytesToHex(hashBytes);
        } catch (IOException | NoSuchAlgorithmException | InvalidKeySpecException exception) {
            throw new EasySystemException("Failed to generate hash for directory", exception);
        }
    }

    @Override
    public String getHashForContent(String content) {
        try {
            PBEKeySpec spec = new PBEKeySpec(content.toCharArray(), this.easyCheckHashSalt.getBytes(), 10000, 128);
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] hashBytes = skf.generateSecret(spec).getEncoded();
            return this.bytesToHex(hashBytes);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException exception) {
            throw new EasySystemException("Failed to generate hash for content", exception);
        }
    }

    /**
     * Recursively traverses the directory in sorted order and feeds file content into the MessageDigest.
     * Sorting ensures deterministic hash results across different OS/file systems.
     */
    private void traverseDirectory(String path, MessageDigest digest) throws IOException {
        File file = new File(path);
        if (!file.isHidden()) {
            if (file.isDirectory()) {
                File[] files = file.listFiles();
                if (files != null) {
                    Arrays.sort(files);
                    for (File subFile : files) {
                        this.traverseDirectory(subFile.getAbsolutePath(), digest);
                    }
                }
            } else {
                this.processFile(file, digest);
            }
        }
    }

    private void processFile(File file, MessageDigest digest) throws IOException {
        byte[] buffer = new byte[8192];
        try (InputStream in = new FileInputStream(file)) {
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                digest.update(buffer, 0, bytesRead);
            }
        }
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) {
            result.append(String.format("%02X", b));
        }
        return result.toString();
    }

    @Override
    public boolean isDeployedOnModelT() {
        return Registry.getCurrentTenant().getTenantSpecificExtensionNames().contains(this.ccv2ExtensionIdentifier);
    }

    /**
     * Sets configuration service.
     *
     * @param configurationService the configuration service
     */
    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    public void setCcv2ExtensionIdentifier(String ccv2ExtensionIdentifier) {
        this.ccv2ExtensionIdentifier = ccv2ExtensionIdentifier;
    }

    public void setEasyRepositoryCheckHashEnabled(boolean easyRepositoryCheckHashEnabled) {
        this.easyRepositoryCheckHashEnabled = easyRepositoryCheckHashEnabled;
    }

    @Override
    public boolean isEasyRepositoryCheckHashEnabled() {
        return this.easyRepositoryCheckHashEnabled;
    }

    @Override
    public boolean isEasyExtensionCheckHashEnabled() {
        return this.easyExtensionCheckHashEnabled;
    }

    @Override
    public String getDeployedEasyVersion() {
        try {
            Properties props = new Properties();
            InputStream input = this.getClass().getResourceAsStream(String.format("/%s.build.number", EXTENSIONNAME));
            if (input != null) {
                props.load(input);
            }
            IOUtils.closeQuietly(input);
            return props.getProperty("version");
        } catch (IOException exception) {
            return null;
        }
    }

    public void setEasyExtensionCheckHashEnabled(boolean easyExtensionCheckHashEnabled) {
        this.easyExtensionCheckHashEnabled = easyExtensionCheckHashEnabled;
    }

    public void setEasyExtensionManifestValidator(EasyExtensionManifestValidator easyExtensionManifestValidator) {
        this.easyExtensionManifestValidator = easyExtensionManifestValidator;
    }

    public void setEasyCheckHashSalt(String easyCheckHashSalt) {
        this.easyCheckHashSalt = easyCheckHashSalt;
    }

}
