package com.sap.cx.boosters.easy.core.helpers.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.helpers.EasyExtensionHelper;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.internal.dao.DefaultGenericDao;
import org.apache.commons.lang3.StringUtils;

import javax.validation.constraints.NotBlank;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class EasyExtensionHelperImpl implements EasyExtensionHelper {

    private static final String BASE_INSTALLATION_DIR = "easy";

    private static final String EASY_EXTENSIONS_DIR = "easy_extensions";

    private EasyGitService easyGitService;

    private ConfigurationService configurationService;

    private DefaultGenericDao<EasyRepositoryModel> repositoryGenericDao;

    @Override
    public String formatVersion(EasyRepositoryModel repository, String version) {
        String formattedVersion = null;
        if (StringUtils.contains(version, "@")) {
            formattedVersion = version;
        } else {
            if (repository instanceof EasyGitRepositoryModel) {
                formattedVersion = String.format("%s@%s", version,
                        easyGitService.getCommitId(repository.getLocation()));
            } else {
                formattedVersion = version;
            }
        }
        return formattedVersion;
    }

    @Override
    public String getInstallationDirectory(EasyExtension easyExtension) {
        return Path.of(getBaseDataDirectory(), BASE_INSTALLATION_DIR, EASY_EXTENSIONS_DIR,
                sanitize(easyExtension.getRepoCode()),
                getExtensionPath(easyExtension, getInstallationVersion(easyExtension))).toString();
    }

    private String getBaseDataDirectory() {
        return configurationService.getConfiguration().getString("HYBRIS_DATA_DIR");
    }

    @Override
    public String getAvailableVersionDirectory(EasyExtension easyExtension) {
        return Path.of(getBaseDataDirectory(), BASE_INSTALLATION_DIR, EASY_EXTENSIONS_DIR,
                sanitize(easyExtension.getRepoCode()), getExtensionPath(easyExtension, easyExtension.getAvailableVersion())).toString();
    }

    @Override
    public String getRepositoryDirectory(EasyExtension easyExtension) {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE,
                easyExtension.getRepoCode()));
        return Path.of(repositories.get(0).getLocation(), easyExtension.getPath()).toString();
    }

    private String getInstallationVersion(EasyExtension easyExtension) {
        return StringUtils.isEmpty(easyExtension.getInstalledVersion()) ?
                easyExtension.getAvailableVersion() : easyExtension.getInstalledVersion();
    }

    private String getExtensionPath(EasyExtension easyExtension, String version) {
        return Path.of(getCommitIdFromVersion(version), easyExtension.getPath()).toString();
    }

    private String getCommitIdFromVersion(String version) {
        return StringUtils.substringAfter(version, '@');
    }

    @Override
    public String sanitize(@NotBlank final String input) {
        return Optional.ofNullable(input).map(i -> i.replaceAll("[^A-Za-z0-9]", "")).orElse(UUID.randomUUID().toString());
    }

    public void setEasyGitService(EasyGitService easyGitService) {
        this.easyGitService = easyGitService;
    }

    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    public void setRepositoryGenericDao(DefaultGenericDao<EasyRepositoryModel> repositoryGenericDao) {
        this.repositoryGenericDao = repositoryGenericDao;
    }
}
