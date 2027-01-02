package com.sap.cx.boosters.easy.core.event.validation.impl;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionDependencyType;
import com.sap.cx.boosters.easy.core.event.validation.EasyExtensionPrerequisitesChecker;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.repository.operation.EasyDependencies;
import de.hybris.platform.core.Registry;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.ListUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.collections4.SetUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.validation.ValidationException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class EasyExtensionPrerequisitesValidator extends EasyRepositoryCheckoutStatusValidator implements EasyExtensionPrerequisitesChecker {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionPrerequisitesValidator.class);

    private GenericDao<EasyExtensionModel> easyExtensionGenericDao;

    @Override
    protected void validateEvent(final EasyEventModel easyEvent) {
        super.validateEvent(easyEvent);
        if (EasyEventTypeEnum.INSTALL_EXTENSION == easyEvent.getType()) {
            LOG.debug("Validating easy extension installation prerequisites for event '{}'", easyEvent.getCode());
            final EasyExtensionModel installExtension = easyEvent.getExtension();
            final List<String> problems = ListUtils.union(this.findSystemProblems(installExtension), this.findMissingExtensions(installExtension));
            if (!problems.isEmpty()) {
                throw new ValidationException(String.join(" ", problems));
            }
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
        final List<String> problems = this.findDependentProblems(extension);
        if (!problems.isEmpty()) {
            throw new ValidationException(String.join(" ", problems));
        }
    }

    @Override
    public List<EasyExtensionModel> findDirectDependents(final EasyExtensionModel extension) {
        return this.easyExtensionGenericDao.find(Map.of(EasyExtensionModel.INSTALLED, Boolean.TRUE)).stream()
                .filter(other -> EasyDependencies.requires(other, extension)).sorted(Comparator.comparing(EasyExtensionModel::getId)).toList();
    }

    @Override
    public List<String> findDependentProblems(final EasyExtensionModel extension) {
        final List<EasyExtensionModel> dependents = this.findDirectDependents(extension);
        return dependents.isEmpty() ? List.of() : List.of("This extension has dependent installed extensions: "
                + dependents.stream().map(dependent -> "'" + dependent.getId() + "'").collect(Collectors.joining(", "))
                + ". Can't uninstall it. Please uninstall dependent extensions before uninstalling it.");
    }

    @Override
    public List<String> findSystemProblems(final EasyExtensionModel extension) {
        final List<String> problems = new ArrayList<>();
        if (!easyCoreHelper.isSupportedEasyVersion(extension.getEasyVersion())) {
            problems.add("Easy extension is not compatible with installed easy version.");
        }
        final Set<String> required = SetUtils.emptyIfNull(MapUtils.emptyIfNull(extension.getRequires()).get(ExtensionDependencyType.COMMERCE));
        if (!required.isEmpty()) {
            final List<String> deployed = Registry.getCurrentTenant().getTenantSpecificExtensionNames();
            required.stream().filter(name -> !deployed.contains(name)).sorted()
                    .forEach(name -> problems.add("Required Commerce extension '" + name + "' not deployed. Please redeploy with required commerce extension first."));
        }
        return problems;
    }

    @Override
    public List<String> findMissingExtensions(final EasyExtensionModel extension) {
        return EasyDependencies.getRequired(extension).stream().sorted().filter(required -> CollectionUtils.isEmpty(this.easyExtensionGenericDao.find(this.getParameters(required))))
                .map(required -> "Required Easy extension '" + required + "' is not installed. Please install it first.").toList();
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
        } else {
            params.put(EasyExtensionModel.ID, requiredExtension);
        }
        params.put(EasyExtensionModel.INSTALLED, Boolean.TRUE);
        return params;
    }

    public void setEasyExtensionGenericDao(final GenericDao<EasyExtensionModel> easyExtensionGenericDao) {
        this.easyExtensionGenericDao = easyExtensionGenericDao;
    }
}
