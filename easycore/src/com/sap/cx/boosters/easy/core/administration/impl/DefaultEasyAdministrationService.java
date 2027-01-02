/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.administration.impl;

import com.sap.cx.boosters.easy.core.administration.EasyAdministrationService;
import com.sap.cx.boosters.easy.core.data.EasyExtensionOperationPlanData;
import com.sap.cx.boosters.easy.core.data.EasyRepositoryOperationExtensionData;
import com.sap.cx.boosters.easy.core.data.EasyRepositoryOperationPlanData;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.event.validation.EasyExtensionPrerequisitesChecker;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.exception.EasyProblemsException;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.extension.task.processor.impl.AbstractEasyExtensionTaskProcessor;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationPlan;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationPlanner;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationProblem;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import com.sap.cx.boosters.easy.core.security.EasySettings;
import de.hybris.platform.cluster.PingBroadcastHandler;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * The default implementation of {@link EasyAdministrationService}
 */
public class DefaultEasyAdministrationService implements EasyAdministrationService {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyAdministrationService.class);

    private EasyRepositoryService easyRepositoryService;

    private EasyRepositoryOperationPlanner easyRepositoryOperationPlanner;

    private EasyInstaller easyInstaller;

    private EasyExtensionService easyExtensionService;

    private EasyExtensionPrerequisitesChecker easyExtensionPrerequisitesChecker;

    private EasyCoreHelper easyCoreHelper;

    private ClusterService clusterService;

    private String masterNodeGroup;

    private String impexUninstallDirectory;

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

    @Override
    public String installExtension(final String repositoryCode, final String extensionId, final Map<String, Object> configuration, final Set<String> keptSettings) throws EasyCoreException {
        Map<String, Object> settings = configuration;
        if (null != configuration && CollectionUtils.isNotEmpty(keptSettings)) {
            settings = EasySettings.keep(configuration, easyExtensionService.getExtensionByRepositoryCodeAndExtensionId(repositoryCode, extensionId).getConfiguration(), keptSettings);
        }
        return this.installExtension(repositoryCode, extensionId, settings);
    }

    @Override
    public EasyExtensionOperationPlanData getExtensionPlan(final String repositoryCode, final String extensionId, final EasyEventTypeEnum type) {
        if (type != EasyEventTypeEnum.REINSTALL_EXTENSION && type != EasyEventTypeEnum.UNINSTALL_EXTENSION) {
            throw new IllegalArgumentException("There is a plan only for a reload and an uninstallation of an extension.");
        }
        final EasyExtensionModel extension = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(repositoryCode, extensionId);
        final EasyExtensionOperationPlanData data = new EasyExtensionOperationPlanData();
        data.setProblems(List.of());
        if (!Boolean.TRUE.equals(extension.getInstalled())) {
            // The page can be older than the last uninstallation
            data.setDependents(List.of());
            data.setProblems(List.of(String.format("Extension '%s' is not installed.", extensionId)));
        } else if (type == EasyEventTypeEnum.UNINSTALL_EXTENSION) {
            data.setDependents(toExtensionData(easyExtensionPrerequisitesChecker.findDirectDependents(extension)));
            data.setUninstallScripts(this.findUninstallScripts(extension));
            try {
                easyInstaller.checkUninstallation(repositoryCode, extensionId);
            } catch (final EasyProblemsException exception) {
                data.setProblems(exception.getProblems());
            }
        } else {
            data.setDependents(toExtensionData(easyExtensionService.getInstalledDependents(extension)));
        }
        data.setNodes(this.getNodeCount());
        data.setMasterNodeGroup(clusterService.isClusteringEnabled() ? masterNodeGroup : null);
        return data;
    }

    @Override
    public String uninstallExtension(final String repositoryCode, final String extensionId) throws EasyCoreException {
        easyInstaller.checkUninstallation(repositoryCode, extensionId);
        return easyInstaller.uninstall(repositoryCode, extensionId, true);
    }

    /** The same nodes as an event waits for. */
    protected int getNodeCount() {
        return clusterService.isClusteringEnabled() ? Math.max(1, CollectionUtils.size(PingBroadcastHandler.getInstance().getNodes())) : 1;
    }

    private List<String> findUninstallScripts(final EasyExtensionModel extension) {
        final String directory = easyCoreHelper.getInstallationDirectory(extension);
        if (null == directory || !Files.isDirectory(Path.of(directory))) {
            return null;
        }
        final Path scripts = Path.of(directory, StringUtils.defaultString(AbstractEasyExtensionTaskProcessor.getResourcePath(extension)), impexUninstallDirectory);
        if (!Files.isDirectory(scripts)) {
            return List.of();
        }
        try (Stream<Path> files = Files.walk(scripts)) {
            return files.filter(file -> file.toString().endsWith(".impex") && Files.isRegularFile(file))
                    .map(file -> scripts.relativize(file).toString()).sorted().toList();
        } catch (final IOException | UncheckedIOException exception) {
            LOG.warn("Couldn't read the uninstall scripts of extension '{}'", extension.getId(), exception);
            return null;
        }
    }

    private static List<EasyRepositoryOperationExtensionData> toExtensionData(final List<EasyExtensionModel> extensions) {
        final EasyRepositoryOperationPlan noProblems = new EasyRepositoryOperationPlan(extensions, List.of());
        return extensions.stream().map(extension -> toExtensionData(extension, noProblems)).toList();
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

    public void setEasyExtensionService(final EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }

    public void setEasyExtensionPrerequisitesChecker(final EasyExtensionPrerequisitesChecker easyExtensionPrerequisitesChecker) {
        this.easyExtensionPrerequisitesChecker = easyExtensionPrerequisitesChecker;
    }

    public void setEasyCoreHelper(final EasyCoreHelper easyCoreHelper) {
        this.easyCoreHelper = easyCoreHelper;
    }

    public void setClusterService(final ClusterService clusterService) {
        this.clusterService = clusterService;
    }

    public void setMasterNodeGroup(final String masterNodeGroup) {
        this.masterNodeGroup = masterNodeGroup;
    }

    public void setImpexUninstallDirectory(final String impexUninstallDirectory) {
        this.impexUninstallDirectory = impexUninstallDirectory;
    }
}
