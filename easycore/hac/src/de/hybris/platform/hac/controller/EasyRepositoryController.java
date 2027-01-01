/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package de.hybris.platform.hac.controller;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.data.EasyRepositoryOperationExtensionData;
import com.sap.cx.boosters.easy.core.data.EasyRepositoryOperationPlanData;
import com.sap.cx.boosters.easy.core.enums.EasyEventType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationPlan;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationPlanner;
import com.sap.cx.boosters.easy.core.repository.operation.EasyRepositoryOperationProblem;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import com.sap.cx.boosters.easy.core.security.EasyConsoleData;
import com.sap.cx.boosters.easy.core.security.EasyConsoleRoles;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.security.access.annotation.Secured;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Set;


/**
 * The controller implementation responsible for:
 * <ul>
 *     <li>listing the easy repositories</li>
 *     <li>updating an easy repository from remote location</li>
 *     <li>listing extensions from a repository</li>
 *     <li>actions on extension:
 *      <ul>
 *          <li>install an extension</li>
 *          <li>reinstall an extension</li>
 *          <li>uninstall an installed extension</li>
 *      </ul>
 *     </li>
 * </ul>
 */
@Controller
@RequestMapping(value = "/easyhac/repositories")
@Secured({EasyConsoleRoles.ADMIN, EasyConsoleRoles.EASY_ADMIN, EasyConsoleRoles.EASY_MANAGER, EasyConsoleRoles.EASY_VIEWER})
public class EasyRepositoryController {

    /**
     * The logger for {@link EasyRepositoryController}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyRepositoryController.class);

    /**
     * The instance of {@link EasyRepositoryService}
     */
    @Resource
    private EasyRepositoryService easyRepositoryService;

    /**
     * The instance of {@link EasyRepositoryOperationPlanner}
     */
    @Resource
    private EasyRepositoryOperationPlanner easyRepositoryOperationPlanner;

    /**
     * Gets repositories.
     *
     * @return the repositories
     */
    @GetMapping(value = "/list", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public List<EasyRepository> getRepositories() {
        LOG.info("Retrieving all configured repositories...");
        List<EasyRepository> repositories = easyRepositoryService.getRepositories();
        if (CollectionUtils.isEmpty(repositories)) {
            LOG.warn("No repositories configured yet!!!");
            return Collections.emptyList();
        } else {
            LOG.info("Retrieved {} configured and valid repositories.", repositories.size());
            return EasyConsoleData.forCurrentUser(repositories);
        }
    }

    /**
     * retrieves the list of easy extensions for a repository.
     *
     * @param code the code of repository
     * @return easy extensions in the repository
     */
    @GetMapping(value = "/{code}/extensions", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public List<EasyExtension> getExtensions(@PathVariable final String code) {
        LOG.info("Retrieving all configured extensions for repository [{}]...", code);
        EasyRepository repository = easyRepositoryService.getRepositoryForCode(code);
        if (null == repository) {
            throw new UnknownIdentifierException("No repository found with code: " + code);
        } else {
            List<EasyExtension> extensions = EasyConsoleData.forCurrentUser(List.of(repository)).getFirst().getExtensions();
            if (CollectionUtils.isEmpty(extensions)) {
                LOG.warn("No configured extensions found from repository '{}' ", code);
                return Collections.emptyList();
            }
            LOG.info("Retrieved {} configured and extensions from repository with code: {}.", extensions.size(), code);
            return extensions;
        }
    }


    /**
     * Retrieves the available release versions (git tags) a system repository can be updated/upgraded to. Returns an
     * empty list for non-system repositories.
     *
     * @param code the code of repository
     * @return the available release tags, newest-name first
     */
    @GetMapping(value = "/{code}/releases", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public List<String> getReleases(@PathVariable final String code) {
        LOG.info("Retrieving available releases for repository [{}]...", code);
        try {
            List<String> releases = easyRepositoryService.getAvailableReleases(code);
            return CollectionUtils.isEmpty(releases) ? Collections.emptyList() : releases;
        } catch (final EasyCoreException e) {
            LOG.error("Unable to retrieve releases for repository [{}]", code, e);
            throw new IllegalStateException("Unable to retrieve releases for repository: " + code, e);
        }
    }


    /**
     * Shows what an action for all extensions of a repository would do, without doing it.
     *
     * @param code      the code of repository
     * @param eventType the action
     * @param excluded  the ids of extensions that are left out of an installation
     * @return the extensions in the order in which they are processed, and the reasons if the action is not possible
     */
    @GetMapping(value = "/{code}/plan", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public EasyRepositoryOperationPlanData getPlan(@PathVariable final String code, @RequestParam final EasyEventType eventType,
                                                  @RequestParam(required = false) final Set<String> excluded) {
        final EasyRepositoryOperationPlan plan = easyRepositoryOperationPlanner.plan(easyRepositoryService.getRepositoryByCode(code), EasyEventTypeEnum.valueOf(eventType.name()),
                null == excluded ? Set.of() : excluded);
        final EasyRepositoryOperationPlanData data = new EasyRepositoryOperationPlanData();
        data.setExtensions(plan.extensions().stream().map(extension -> toExtensionData(extension, plan)).toList());
        data.setProblems(plan.messages());
        return data;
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

    /**
     * Renders the repositories on SAP Commerce Administration Console (HAC)
     *
     * @return the mvc view of the repositories
     */
    @GetMapping(value = "/")
    public String renderRepositories() {
        return "repositories";
    }

}
