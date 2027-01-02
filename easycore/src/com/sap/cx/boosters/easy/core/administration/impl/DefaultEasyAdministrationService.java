/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.administration.impl;

import com.sap.cx.boosters.easy.core.administration.EasyAdministrationService;
import com.sap.cx.boosters.easy.core.data.EasyRepositoryOperationExtensionData;
import com.sap.cx.boosters.easy.core.data.EasyRepositoryOperationPlanData;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationPlan;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationPlanner;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationProblem;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import org.apache.commons.collections4.MapUtils;

import java.util.Map;
import java.util.Set;

/**
 * The default implementation of {@link EasyAdministrationService}
 */
public class DefaultEasyAdministrationService implements EasyAdministrationService {

    private EasyRepositoryService easyRepositoryService;

    private EasyRepositoryOperationPlanner easyRepositoryOperationPlanner;

    private EasyInstaller easyInstaller;

    @Override
    public EasyRepositoryOperationPlanData getPlan(final String repositoryCode, final EasyEventTypeEnum type, final Set<String> excludedExtensions) {
        final EasyRepositoryOperationPlan plan = easyRepositoryOperationPlanner.plan(easyRepositoryService.getRepositoryByCode(repositoryCode), type, excludedExtensions);
        final EasyRepositoryOperationPlanData data = new EasyRepositoryOperationPlanData();
        data.setExtensions(plan.extensions().stream().map(extension -> toExtensionData(extension, plan)).toList());
        data.setProblems(plan.messages());
        return data;
    }

    @Override
    public String installExtension(final String repositoryCode, final String extensionId, final Map<String, Object> configuration) throws EasyCoreException {
        easyInstaller.checkInstallation(repositoryCode, extensionId);
        return easyInstaller.install(repositoryCode, extensionId, configuration, true);
    }

    private static EasyRepositoryOperationExtensionData toExtensionData(final EasyExtensionModel extension, final EasyRepositoryOperationPlan plan) {
        final EasyRepositoryOperationExtensionData data = new EasyRepositoryOperationExtensionData();
        data.setId(extension.getId());
        data.setName(extension.getName());
        if (Boolean.TRUE.equals(extension.getInstalled())) {
            data.setInstalledVersion(MapUtils.emptyIfNull(extension.getVersion()).get(ExtensionVersionType.INSTALLED));
        }
        data.setAvailableVersion(MapUtils.emptyIfNull(extension.getVersion()).get(ExtensionVersionType.AVAILABLE));
        data.setProblems(plan.problems().stream().filter(problem -> extension.getId().equals(problem.extensionId())).map(EasyRepositoryOperationProblem::message).toList());
        return data;
    }

    public void setEasyRepositoryService(final EasyRepositoryService easyRepositoryService) {
        this.easyRepositoryService = easyRepositoryService;
    }

    public void setEasyRepositoryOperationPlanner(final EasyRepositoryOperationPlanner easyRepositoryOperationPlanner) {
        this.easyRepositoryOperationPlanner = easyRepositoryOperationPlanner;
    }

    public void setEasyInstaller(final EasyInstaller easyInstaller) {
        this.easyInstaller = easyInstaller;
    }
}
