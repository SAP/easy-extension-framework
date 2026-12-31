/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easy.core.repository.operation.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.event.validation.EasyExtensionContentChecker;
import com.sap.cx.boosters.easy.core.event.validation.EasyExtensionPrerequisitesChecker;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.operation.EasyDependencies;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationPlan;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationPlanner;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationProblem;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperations;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import jakarta.validation.ValidationException;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.apache.commons.lang3.BooleanUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The default implementation of {@link EasyRepositoryOperationPlanner}
 */
public class DefaultEasyRepositoryOperationPlanner implements EasyRepositoryOperationPlanner {

    private EasyExtensionService easyExtensionService;

    private EasyEventService easyEventService;

    private ConfigurationService configurationService;

    private EasyExtensionContentChecker easyExtensionContentChecker;

    private EasyExtensionPrerequisitesChecker easyExtensionPrerequisitesChecker;

    @Override
    public EasyRepositoryOperationPlan plan(final EasyRepositoryModel repository, final EasyEventTypeEnum type, final Set<String> excludedExtensions) {
        if (!EasyRepositoryOperations.isRepositoryOperation(type)) {
            throw new IllegalArgumentException("Event type '" + type + "' is not for all extensions of a repository.");
        }
        if (type != EasyEventTypeEnum.INSTALL_REPOSITORY && !excludedExtensions.isEmpty()) {
            throw new IllegalArgumentException("Extensions can only be left out of an installation.");
        }
        try {
            this.assertAllowed(repository);
        } catch (final EasyCoreException exception) {
            return new EasyRepositoryOperationPlan(List.of(), List.of(new EasyRepositoryOperationProblem(null, exception.getMessage())));
        }

        final boolean install = type == EasyEventTypeEnum.INSTALL_REPOSITORY;
        final boolean uninstall = type == EasyEventTypeEnum.UNINSTALL_REPOSITORY;
        final Set<EasyExtensionModel> selected = CollectionUtils.emptyIfNull(repository.getExtensions()).stream()
                .filter(extension -> !excludedExtensions.contains(extension.getId()))
                .filter(extension -> install ? this.isInstallationNeeded(extension) : BooleanUtils.isTrue(extension.getInstalled())).collect(Collectors.toSet());
        final List<EasyExtensionModel> installed = easyExtensionService.getInstalledExtensions();
        final List<EasyExtensionModel> extensions = this.sort(selected, installed);

        final List<EasyRepositoryOperationProblem> problems = new ArrayList<>(this.findCycles(extensions));
        if (install) {
            // Mostly a wrong spelling, and then the extension would be installed
            problems.addAll(this.findUnknownExtensions(repository, excludedExtensions));
            extensions.forEach(extension -> easyExtensionPrerequisitesChecker.findSystemProblems(extension)
                    .forEach(problem -> problems.add(new EasyRepositoryOperationProblem(extension.getId(), String.format("Extension '%s': %s", extension.getId(), problem)))));
            problems.addAll(this.findMissingExtensions(extensions, installed));
            problems.addAll(this.findConfigurationProblems(extensions));
            problems.addAll(this.findContentProblems(extensions));
        }
        if (uninstall) {
            problems.addAll(this.findDependents(repository, extensions, installed));
            if (this.isSystemLocked(repository)) {
                problems.add(new EasyRepositoryOperationProblem(null, String.format("The extensions of system repository '%s' can't be uninstalled while system item locking is enabled.", repository.getCode())));
            }
        }
        return new EasyRepositoryOperationPlan(uninstall ? extensions.reversed() : extensions, List.copyOf(problems));
    }

    @Override
    public void assertAllowed(final EasyRepositoryModel repository) throws EasyCoreException {
        if (!BooleanUtils.isTrue(repository.getBulkOperationsEnabled())) {
            throw new EasyCoreException(String.format("Actions for all extensions are switched off for repository '%s'. They can be allowed in its settings in Backoffice.", repository.getCode()));
        }
    }

    @Override
    public boolean isInstallationNeeded(final EasyExtensionModel extension) {
        if (BooleanUtils.isTrue(extension.getOrphaned())) {
            return false;
        }
        final Map<ExtensionVersionType, String> revision = MapUtils.emptyIfNull(extension.getRevision());
        return !BooleanUtils.isTrue(extension.getInstalled())
                || !Objects.equals(revision.get(ExtensionVersionType.INSTALLED), revision.get(ExtensionVersionType.AVAILABLE));
    }

    /**
     * An extension can require another one of this repository through an extension of another repository, so all installed ones
     * are sorted too.
     */
    private List<EasyExtensionModel> sort(final Set<EasyExtensionModel> selected, final List<EasyExtensionModel> installed) {
        final List<EasyExtensionModel> all = new ArrayList<>(installed);
        final Set<EasyExtensionModel> known = new HashSet<>(installed);
        selected.stream().filter(extension -> !known.contains(extension)).sorted(Comparator.comparing(EasyExtensionModel::getId)).forEach(all::add);
        return easyExtensionService.sortByEasyDependencies(all).stream().filter(selected::contains).toList();
    }

    /**
     * After the sorting, an extension only comes before one that it requires if they require each other.
     */
    private List<EasyRepositoryOperationProblem> findCycles(final List<EasyExtensionModel> extensions) {
        final List<EasyRepositoryOperationProblem> problems = new ArrayList<>();
        for (int i = 0; i < extensions.size(); i++) {
            final EasyExtensionModel extension = extensions.get(i);
            extensions.subList(i, extensions.size()).stream().filter(later -> EasyDependencies.requires(extension, later))
                    .forEach(later -> problems.add(new EasyRepositoryOperationProblem(extension.getId(), String.format("Extension '%s' requires '%s', but this one also requires '%s'.", extension.getId(), later.getId(), extension.getId()))));
        }
        return problems;
    }

    private List<EasyRepositoryOperationProblem> findMissingExtensions(final List<EasyExtensionModel> extensions, final List<EasyExtensionModel> installed) {
        final Collection<EasyExtensionModel> available = CollectionUtils.union(extensions, installed);
        final List<EasyRepositoryOperationProblem> problems = new ArrayList<>();
        for (final EasyExtensionModel extension : extensions) {
            EasyDependencies.getRequired(extension).stream().sorted().filter(required -> available.stream().noneMatch(other -> EasyDependencies.matches(other, required)))
                    .forEach(required -> problems.add(new EasyRepositoryOperationProblem(extension.getId(), String.format("Extension '%s' requires '%s', which is not installed and not part of this installation.", extension.getId(), required))));
        }
        return problems;
    }

    private List<EasyRepositoryOperationProblem> findUnknownExtensions(final EasyRepositoryModel repository, final Set<String> excludedExtensions) {
        final Set<String> known = CollectionUtils.emptyIfNull(repository.getExtensions()).stream().map(EasyExtensionModel::getId).collect(Collectors.toSet());
        return excludedExtensions.stream().filter(id -> !known.contains(id)).sorted()
                .map(id -> new EasyRepositoryOperationProblem(null, String.format("Extension '%s' can't be left out, because repository '%s' does not have it.", id, repository.getCode()))).toList();
    }

    /**
     * Without this, the extensions before the wrong one would already be installed when it is refused.
     */
    private List<EasyRepositoryOperationProblem> findContentProblems(final List<EasyExtensionModel> extensions) {
        final List<EasyRepositoryOperationProblem> problems = new ArrayList<>();
        for (final EasyExtensionModel extension : extensions) {
            try {
                easyExtensionContentChecker.check(extension);
            } catch (final ValidationException exception) {
                problems.add(new EasyRepositoryOperationProblem(extension.getId(), String.format("Extension '%s': %s", extension.getId(), exception.getMessage())));
            }
        }
        return problems;
    }

    private List<EasyRepositoryOperationProblem> findConfigurationProblems(final List<EasyExtensionModel> extensions) {
        final List<EasyRepositoryOperationProblem> problems = new ArrayList<>();
        for (final EasyExtensionModel extension : extensions) {
            try {
                easyEventService.validateConfiguration(extension);
            } catch (final IllegalArgumentException exception) {
                problems.add(new EasyRepositoryOperationProblem(extension.getId(), String.format("Extension '%s': %s.", extension.getId(), exception.getMessage())));
            }
        }
        return problems;
    }

    private List<EasyRepositoryOperationProblem> findDependents(final EasyRepositoryModel repository, final List<EasyExtensionModel> extensions, final List<EasyExtensionModel> installed) {
        final List<EasyRepositoryOperationProblem> problems = new ArrayList<>();
        installed.stream().filter(other -> !repository.equals(other.getRepository())).forEach(other ->
                extensions.stream().filter(extension -> EasyDependencies.requires(other, extension)).forEach(extension ->
                        problems.add(new EasyRepositoryOperationProblem(extension.getId(), String.format("Extension '%s' of repository '%s' is installed and requires '%s'.", other.getId(), other.getRepository().getCode(), extension.getId())))));
        return problems;
    }

    private boolean isSystemLocked(final EasyRepositoryModel repository) {
        return repository instanceof EasySystemGitRepositoryModel
                && configurationService.getConfiguration().getBoolean(EasyCoreConstants.EASY_SYSTEM_ITEMS_LOCKING_ENABLED, true);
    }

    public void setEasyExtensionService(final EasyExtensionService easyExtensionService) {
        this.easyExtensionService = easyExtensionService;
    }

    public void setEasyEventService(final EasyEventService easyEventService) {
        this.easyEventService = easyEventService;
    }

    public void setEasyExtensionPrerequisitesChecker(final EasyExtensionPrerequisitesChecker easyExtensionPrerequisitesChecker) {
        this.easyExtensionPrerequisitesChecker = easyExtensionPrerequisitesChecker;
    }

    public void setEasyExtensionContentChecker(final EasyExtensionContentChecker easyExtensionContentChecker) {
        this.easyExtensionContentChecker = easyExtensionContentChecker;
    }

    public void setConfigurationService(final ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

}
