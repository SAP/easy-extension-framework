package com.sap.cx.boosters.easy.core.extension.task.hook.impl;

import com.sap.cx.boosters.easy.core.cloudstorage.CloudStorageSynchronizer;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.extension.dao.EasyExtensionDao;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.io.File;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.CLOUD_AZURE_BLOB_STORAGE_STRATEGY;
import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.MEDIA_DEFAULT_STORAGE_STRATEGY;
import static de.hybris.platform.servicelayer.util.ServicesUtil.validateIfSingleResult;

public class EasyExtensionPriorityUpdateHook extends AbstractEasyExtensionTaskHook {

    /**
     * The instance of {@link EasyExtensionDao}
     */
    private EasyExtensionDao easyExtensionGenericDao;

    /**
     * The instance of {@link GenericDao} for {@link EasyRepositoryModel}
     */
    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    /**
     * The instance of {@link GenericDao} for {@link EasyRepositoryModel}
     */
    private ModelService modelService;

    @Override
    protected boolean canHandleBefore(EasyExtension extension, EasyExtensionActionParameters parameters) {
        return false;
    }

    @Override
    protected boolean canHandleAfter(EasyExtension extension, EasyExtensionActionParameters parameters) {
        return !parameters.isStartup() && !parameters.isReinstall() && !extension.isInstalled();
    }

    @Override
    public EasyExtensionTaskResult performBefore(EasyExtension easyExtension, EasyExtensionActionParameters parameters) {
        return EasyExtensionTaskResult.SUCCESS;
    }

    @Override
    public EasyExtensionTaskResult performAfter(EasyExtension easyExtension, EasyExtensionActionParameters parameters) {
        Map<String, Object> criteria = new HashMap<>();
        criteria.put(EasyExtensionModel.ID, easyExtension.getId());
        criteria.put(EasyExtensionModel.REPOSITORY, repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, easyExtension.getRepoCode())).get(0));

        List<EasyExtensionModel> extensions = easyExtensionGenericDao.find(criteria);
        if(CollectionUtils.isNotEmpty(extensions)) {
            EasyExtensionModel extension = extensions.get(0);
            int maxPriority = easyExtensionGenericDao.getMaxPriority();
            if(maxPriority <=0){
                extension.setPriority(100);
            }else{
                extension.setPriority(maxPriority + 100);
            }
            modelService.save(extension);
        }
        return EasyExtensionTaskResult.SUCCESS;
    }

    public void setEasyExtensionGenericDao(EasyExtensionDao easyExtensionGenericDao) {
        this.easyExtensionGenericDao = easyExtensionGenericDao;
    }

    public void setRepositoryGenericDao(GenericDao<EasyRepositoryModel> repositoryGenericDao) {
        this.repositoryGenericDao = repositoryGenericDao;
    }

    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }
}
