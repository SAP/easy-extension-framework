/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.helper.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import com.sap.cx.boosters.easy.core.extension.validator.EasyExtensionManifestValidator;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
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
    public String formatVersion(final String repositoryVersion, final String extensionVersion) {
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
    public String getInstallationDirectory(final EasyExtensionModel extension) {
        if (extension.getRepository() instanceof EasyLocalRepositoryModel localRepository) {
            return Path.of(localRepository.getSourceLocation(), extension.getPath()).toString();
        }


        return this.getDirectoryForPhase(extension, this.getPhase(extension, ExtensionVersionType.INSTALLED));
    }

    @Override
    public String getInstallationDirectory(final EasyEventModel event) {
        final EasyExtensionModel extension = event.getExtension();
        if (event.getType() != EasyEventTypeEnum.UNINSTALL_EXTENSION || StringUtils.isEmpty(event.getInstalledPhase())
                || extension.getRepository() instanceof EasyLocalRepositoryModel) {
            return this.getInstallationDirectory(extension);
        }
        // The extension itself has no phase any more as soon as the first node is done
        return this.getDirectoryForPhase(extension, event.getInstalledPhase());
    }

    private String getDirectoryForPhase(final EasyExtensionModel extension, final String phase) {
        return Path.of(this.getBaseDataDirectory(), this.getBaseInstallationDir(), EasyCoreConstants.EASY_EXTENSIONS_DIR,
                sanitize(extension.getRepository().getCode()), this.getExtensionPath(extension, phase)).toString();
    }

    @Override
    public String getPhase(final EasyExtensionModel extension, final ExtensionVersionType type) {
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

    private String flipPhase(final String currentPhase) {
        return (null == currentPhase || FLOP.equals(currentPhase)) ? FLIP : FLOP;
    }


    private String getBaseInstallationDir() {
        final String tenantId = Registry.getCurrentTenant().getTenantID();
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
    public String getAvailableVersionDirectory(final EasyExtensionModel extension) {
        if (extension.getRepository() instanceof EasyLocalRepositoryModel localRepository) {
            Assert.notNull(localRepository.getSourceLocation(), "Source location must be provided for local repository");
            Assert.notNull(extension.getPath(), "Path must be provided for extension.");
            return Path.of(localRepository.getSourceLocation(), extension.getPath()).toString();
        }
        final String targetPhase = this.getPhase(extension, ExtensionVersionType.AVAILABLE);
        final String targetDir = Path.of(this.getBaseDataDirectory(), this.getBaseInstallationDir(), EasyCoreConstants.EASY_EXTENSIONS_DIR,
                sanitize(extension.getRepository().getCode()), this.getExtensionPath(extension, targetPhase)).toString();
        if (extension.getCurrentPhase() == null && new File(targetDir).exists()) {
            LOG.warn("Extension '{}': currentPhase is null but '{}' slot already exists — possible incomplete prior install. Proceeding with overwrite.",
                    extension.getId(), targetPhase);
        }
        return targetDir;
    }

    @Override
    public String getAvailableVersionDirectory(final EasyEventModel event) {
        final EasyExtensionModel extension = event.getExtension();
        if (event.getType() != EasyEventTypeEnum.INSTALL_EXTENSION || extension.getRepository() instanceof EasyLocalRepositoryModel) {
            return this.getAvailableVersionDirectory(extension);
        }
        // Without a phase in the event, the extension was not installed when the event was created
        return this.getDirectoryForPhase(extension, this.flipPhase(event.getInstalledPhase()));
    }

    private String getAvailableRevision(final Object object) {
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
    public String getRepositoryDirectory(final EasyExtensionModel extension) {
        if (extension.getRepository() instanceof EasyLocalRepositoryModel localRepository) {
            return localRepository.getSourceLocation();
        }
        final EasyRepositoryModel repository = extension.getRepository();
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
    public boolean isEasyExtension(final File easyExtensionDir) {
        if (easyExtensionDir.isHidden() || OBJECTS.equals(easyExtensionDir.getName())) {
            return false;
        }

        final File easyExtensionJsonFile = new File(easyExtensionDir, EASY_JSON_FILENAME);
        if (easyExtensionJsonFile.exists() && easyExtensionJsonFile.isFile()) {
            return true;
        }
        LOG.info("File 'easy.json' is missing in directory '{}'. Ignoring it.", easyExtensionDir.getName());
        return false;
    }

    @Override
    public List<EasyExtension> parseEasyExtensions(final EasyRepositoryModel repository) throws EasyCoreException {

        final Path repositoryLocation = repository instanceof EasyLocalRepositoryModel localRepository ? Path.of(localRepository.getSourceLocation()) : Path.of(getRepositoryBaseDirectory(), repository.getLocation());
        try (Stream<Path> paths = Files.list(repositoryLocation)) {
            final List<File> easyJSONList = paths.filter(Files::isDirectory).map(Path::toFile).filter(this::isEasyExtension).toList();
            final List<EasyExtension> easyExtensions = new ArrayList<>();
            for (final File file : easyJSONList) {
                this.easyExtensionManifestValidator.validate(file.toPath());
                final EasyExtension extension = this.parseEasyExtension(file);

                if (null != extension) {
                    easyExtensions.add(extension);
                }
            }
            return easyExtensions;
        } catch (IOException | ValidationException exception) {
            throw new EasyCoreException(String.format("Unable to list easy extensions of repository '%s': %s", repository.getCode(), exception.getMessage()), exception);
        }
    }

    @Override
    public EasyExtension parseEasyExtension(final File easyExtensionDir) throws IOException {
        final EasyExtension extension = OBJECT_MAPPER.readValue(Path.of(easyExtensionDir.getAbsolutePath(), EASY_JSON_FILENAME).toFile(), EasyExtension.class);
        extension.setPath(String.format("/%s", easyExtensionDir.getName()));
        return extension;
    }

    @Override
    public boolean isExtensionSupportedWithDeployedEasyVersion(final EasyExtension extension) {
        return this.isSupportedEasyVersion(this.getAvailableRevision(extension.getEasyVersion()));
    }

    @Override
    public boolean isSupportedEasyVersion(final Object easyVersion) {
        if (!this.configurationService.getConfiguration().getBoolean(EASY_VALIDATE_EASY_VERSION, false)) {
            return true;
        }
        final String versionStr = this.getAvailableRevision(easyVersion);
        if (StringUtils.isBlank(versionStr)) {
            return false;
        }
        final String minVersion = this.configurationService.getConfiguration().getString(EasyCoreConstants.MIN_SUPPORTED_EASY_VERSION, null);
        if (StringUtils.isNotBlank(minVersion)) {
            return compareVersions(versionStr, minVersion.trim()) >= 0;
        }
        // fall back to explicit list
        final String[] supportedEasyVersions = this.configurationService.getConfiguration().getString(EasyCoreConstants.SUPPORTED_EASY_VERSIONS,
                ConfigUtil.getPlatformConfig(Registry.class).getExtensionInfo(EXTENSIONNAME).getVersion()).split(",");
        return Arrays.stream(supportedEasyVersions).anyMatch(version -> version.trim().equals(versionStr));
    }

    /**
     * Compares two version strings of the form MAJOR[.MINOR[.PATCH...]].
     * Returns negative if v1 < v2, zero if equal, positive if v1 > v2.
     */
    private int compareVersions(final String v1, final String v2) {
        final String[] parts1 = v1.split("\\.");
        final String[] parts2 = v2.split("\\.");
        final int length = Math.max(parts1.length, parts2.length);
        for (int idx = 0; idx < length; idx++) {
            final int seg1 = idx < parts1.length ? parseVersionSegment(parts1[idx]) : 0;
            final int seg2 = idx < parts2.length ? parseVersionSegment(parts2[idx]) : 0;
            if (seg1 != seg2) {
                return Integer.compare(seg1, seg2);
            }
        }
        return 0;
    }

    private int parseVersionSegment(final String segment) {
        try {
            return Integer.parseInt(segment.trim());
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    @Override
    public File getInstalledBaseEasyDirectory() {
        final String baseDir = this.configurationService.getConfiguration().getString(EasyCoreConstants.CONFIG_EASY_BASE_DATA_DIRECTORY);
        if (StringUtils.isBlank(baseDir)) {
            throw new EasySystemException("Required configuration property '" + EasyCoreConstants.CONFIG_EASY_BASE_DATA_DIRECTORY + "' is not set.");
        }
        return Path.of(baseDir, getBaseInstallationDir()).toFile();
    }

    @Override
    public boolean isAzureBlobMediaStorageStrategyUsed() {
        final String defaultMediaStorageStrategy = this.configurationService.getConfiguration().getString(MEDIA_DEFAULT_STORAGE_STRATEGY);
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

    private String getInstallationRevision(final EasyExtensionModel extension) {
        final Map<ExtensionVersionType, String> revMap = extension.getRevision();
        if (revMap == null) {
            return null;
        }
        return BooleanUtils.isTrue(extension.getInstalled())
                ? revMap.get(ExtensionVersionType.INSTALLED)
                : revMap.get(ExtensionVersionType.AVAILABLE);
    }

    private String getExtensionPath(final EasyExtensionModel easyExtension, final String revision) {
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
    public String getHashForDirectory(final String path) {
        try {
            final MessageDigest digest = MessageDigest.getInstance("SHA-256");
            this.traverseDirectory(path, digest);
            // Apply PBKDF2 on the SHA-256 digest bytes combined with the salt
            final byte[] digestBytes = digest.digest();
            final PBEKeySpec spec = new PBEKeySpec(bytesToHex(digestBytes).toCharArray(), this.easyCheckHashSalt.getBytes(StandardCharsets.UTF_8), 10000, 128);
            final SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            final byte[] hashBytes = skf.generateSecret(spec).getEncoded();
            return this.bytesToHex(hashBytes);
        } catch (IOException | NoSuchAlgorithmException | InvalidKeySpecException exception) {
            throw new EasySystemException("Failed to generate hash for directory", exception);
        }
    }

    @Override
    public String getHashForContent(final String content) {
        try {
            final PBEKeySpec spec = new PBEKeySpec(content.toCharArray(), this.easyCheckHashSalt.getBytes(), 10000, 128);
            final SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            final byte[] hashBytes = skf.generateSecret(spec).getEncoded();
            return this.bytesToHex(hashBytes);
        } catch (NoSuchAlgorithmException | InvalidKeySpecException exception) {
            throw new EasySystemException("Failed to generate hash for content", exception);
        }
    }

    /**
     * Recursively traverses the directory in sorted order and feeds file content into the MessageDigest.
     * Sorting ensures deterministic hash results across different OS/file systems.
     */
    private void traverseDirectory(final String path, final MessageDigest digest) throws IOException {
        final File file = new File(path);
        if (!file.isHidden()) {
            if (file.isDirectory()) {
                final File[] files = file.listFiles();
                if (files != null) {
                    Arrays.sort(files);
                    for (final File subFile : files) {
                        this.traverseDirectory(subFile.getAbsolutePath(), digest);
                    }
                }
            } else {
                this.processFile(file, digest);
            }
        }
    }

    private void processFile(final File file, final MessageDigest digest) throws IOException {
        final byte[] buffer = new byte[8192];
        try (final InputStream in = new FileInputStream(file)) {
            int bytesRead;
            while ((bytesRead = in.read(buffer)) != -1) {
                digest.update(buffer, 0, bytesRead);
            }
        }
    }

    private String bytesToHex(final byte[] bytes) {
        final StringBuilder result = new StringBuilder();
        for (final byte byt : bytes) {
            result.append(String.format("%02X", byt));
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
    public void setConfigurationService(final ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    public void setCcv2ExtensionIdentifier(final String ccv2ExtensionIdentifier) {
        this.ccv2ExtensionIdentifier = ccv2ExtensionIdentifier;
    }

    public void setEasyRepositoryCheckHashEnabled(final boolean easyRepositoryCheckHashEnabled) {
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
            final Properties props = new Properties();
            final InputStream input = this.getClass().getResourceAsStream(String.format("/%s.build.number", EXTENSIONNAME));
            if (input != null) {
                props.load(input);
            }
            IOUtils.closeQuietly(input);
            return props.getProperty("version");
        } catch (IOException exception) {
            return null;
        }
    }

    public void setEasyExtensionCheckHashEnabled(final boolean easyExtensionCheckHashEnabled) {
        this.easyExtensionCheckHashEnabled = easyExtensionCheckHashEnabled;
    }

    public void setEasyExtensionManifestValidator(final EasyExtensionManifestValidator easyExtensionManifestValidator) {
        this.easyExtensionManifestValidator = easyExtensionManifestValidator;
    }

    public void setEasyCheckHashSalt(final String easyCheckHashSalt) {
        this.easyCheckHashSalt = easyCheckHashSalt;
    }

}
