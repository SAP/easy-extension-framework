package com.sap.cx.boosters.easy.core.event.validation.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionDependencyType;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.platform.core.Registry;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.validation.ValidationException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EasyExtensionPrerequisitesValidator extends EasyRepositoryCheckoutStatusValidator {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionPrerequisitesValidator.class);

    private GenericDao<EasyExtensionModel> easyExtensionGenericDao;

    @Override
    protected void validateEvent(final EasyEventModel easyEvent) {
        super.validateEvent(easyEvent);
        if (EasyEventTypeEnum.INSTALL_EXTENSION == easyEvent.getType()) {
            LOG.debug("Validating easy extension compatibility for event '{}'", easyEvent.getCode());
            if (!easyCoreHelper.isSupportedEasyVersion(easyEvent.getExtension().getEasyVersion())) {
                throw new ValidationException("Easy extension is not compatible with installed easy version.");
            }
            LOG.debug("Validated easy extension compatibility for event '{}'", easyEvent.getCode());

            LOG.debug("Validating easy extension installation prerequisites for event '{}'", easyEvent.getCode());
            final EasyExtensionModel installExtension = easyEvent.getExtension();
            this.validateEasyExtensionsDependencies(installExtension);
            this.validateCommerceExtensionsDependencies(installExtension);
            this.validateInstallConfigurations(installExtension);
            LOG.debug("Validated easy extension installation prerequisites for event '{}'", easyEvent.getCode());
        } else if (EasyEventTypeEnum.UNINSTALL_EXTENSION == easyEvent.getType()) {
            LOG.debug("Validating easy extension uninstallation prerequisites for event '{}'", easyEvent.getCode());
            final EasyExtensionModel extension = easyEvent.getExtension();
            this.validateDependentsInstallation(extension);
            LOG.debug("Validated easy extension uninstallation prerequisites for event '{}'", easyEvent.getCode());
        }
    }

    private void validateInstallConfigurations(final EasyExtensionModel extension) {
        if (StringUtils.isNotEmpty(extension.getConfigurationSchema()) && StringUtils.isEmpty(extension.getConfiguration())) {
            throw new ValidationException("This extension expects install configurations. Can't install it. Please configure the install configurations before installing it.");
        }
    }

    private void validateDependentsInstallation(final EasyExtensionModel extension) {
        if (this.easyExtensionGenericDao.find(Map.of(EasyExtensionModel.INSTALLED, Boolean.TRUE)).stream().map(EasyExtensionModel::getRequires).filter(MapUtils::isNotEmpty)
                .filter(requires -> requires.containsKey(ExtensionDependencyType.EASY)).map(requires -> requires.get(ExtensionDependencyType.EASY))
                .anyMatch(dependencies -> dependencies.contains(String.format("%s:%s", extension.getGroupId(), extension.getId())))) {
            throw new ValidationException("This extension has dependent installed extensions. Can't uninstall it. Please uninstall dependent extensions before uninstalling it.");
        }
    }

    private void validateEasyExtensionsDependencies(final EasyExtensionModel extension) {
        if (MapUtils.isNotEmpty(extension.getRequires()) && extension.getRequires().containsKey(ExtensionDependencyType.EASY)) {
            for (final String requiredExtension : extension.getRequires().get(ExtensionDependencyType.EASY)) {
                final Map<String, Object> params = getParameters(requiredExtension);
                final List<EasyExtensionModel> models = this.easyExtensionGenericDao.find(params);
                if (CollectionUtils.isEmpty(models)) {
                    throw new ValidationException("Required Easy extension '" + params.get(EasyExtensionModel.GROUPID) + ":" + params.get(EasyExtensionModel.ID) + "' in not installed. Please install dependency first.");
                }
            }
        }
    }

    private void validateCommerceExtensionsDependencies(final EasyExtensionModel extension) {
        if (MapUtils.isNotEmpty(extension.getRequires()) && extension.getRequires().containsKey(ExtensionDependencyType.COMMERCE)) {
            final List<String> deployedCommerceExtensions = Registry.getCurrentTenant().getTenantSpecificExtensionNames();
            for (final String extName : extension.getRequires().get(ExtensionDependencyType.COMMERCE)) {
                if (!deployedCommerceExtensions.contains(extName)) {
                    throw new ValidationException("Required Commerce extension '" + extName + "' not deployed. Please redeploy with required commerce extension first.");
                }
            }
        }
    }

    protected Map<String, Object> getParameters(final String requiredExtension) {
        final Map<String, Object> params = new HashMap<>();
        if (requiredExtension.contains(":")) {
            final String[] extensionParts = requiredExtension.split(":", -1);
            if (extensionParts.length < 2 || StringUtils.isEmpty(extensionParts[0]) || StringUtils.isEmpty(extensionParts[1])) {
                throw new ValidationException("Malformed dependency identifier '" + requiredExtension + "'. Expected format: 'groupId:extensionId'.");
            }
            params.put(EasyExtensionModel.GROUPID, extensionParts[0]);
            params.put(EasyExtensionModel.ID, extensionParts[1]);
            params.put(EasyExtensionModel.INSTALLED, Boolean.TRUE);
        } else {
            params.put(EasyExtensionModel.ID, requiredExtension);
        }
        return params;
    }

    public void setEasyExtensionGenericDao(final GenericDao<EasyExtensionModel> easyExtensionGenericDao) {
        this.easyExtensionGenericDao = easyExtensionGenericDao;
    }
}
