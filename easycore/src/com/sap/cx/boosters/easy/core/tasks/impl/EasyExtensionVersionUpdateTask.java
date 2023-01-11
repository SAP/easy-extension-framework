package com.sap.cx.boosters.easy.core.tasks.impl;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EasyExtensionVersionUpdateTask extends AbstractEasyExtensionTask {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionVersionUpdateTask.class);

    private ModelService modelService;

    private GenericDao<EasyExtensionModel> easyExtensionGenericDao;

    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    private EasyGitService easyGitService;

    @Override
    protected EasyExtensionTaskResult performTask(EasyExtension extension, EasyExtensionActionParameters params) {
        if (StringUtils.equals(extension.getInstalledVersion(), extension.getAvailableVersion())) {
            LOG.debug("Installed version '{}' and available version '{}' are same", extension.getInstalledVersion(),
                    extension.getAvailableVersion());
        } else if (params.isInitImpexEnabled() || params.isUninstall()) {
            EasyRepositoryModel repository =
                    repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE,
                            extension.getRepoCode())).get(0);
            Map<String, Object> searchParameters = new HashMap<>();
            searchParameters.put(EasyExtensionModel.ID, extension.getId());
            searchParameters.put(EasyExtensionModel.REPOSITORY, repository);
            List<EasyExtensionModel> extensions = easyExtensionGenericDao.find(searchParameters);
            EasyExtensionModel model = extensions.get(0);
            if(params.isUninstall()){
                model.setInstalled(false);
            }else {
                model.setInstalledVersion(getExtensionVersion(repository, extension.getAvailableVersion()));
            }

            modelService.save(model);
        } else {
            LOG.debug("Version update is not required for extension reloading.");
        }
        return EasyExtensionTaskResult.SUCCESS;
    }

    private String getExtensionVersion(final EasyRepositoryModel repo, final String availableVersion) {
        if (repo instanceof EasyGitRepositoryModel) {
            return String.format("%s@%s", easyGitService.getCommitId(repo.getLocation()), availableVersion);
        } else {
            return availableVersion;
        }
    }

    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    public void setEasyExtensionGenericDao(GenericDao<EasyExtensionModel> easyExtensionGenericDao) {
        this.easyExtensionGenericDao = easyExtensionGenericDao;
    }

    public void setRepositoryGenericDao(GenericDao<EasyRepositoryModel> repositoryGenericDao) {
        this.repositoryGenericDao = repositoryGenericDao;
    }

    public void setEasyGitService(EasyGitService easyGitService) {
        this.easyGitService = easyGitService;
    }
}
