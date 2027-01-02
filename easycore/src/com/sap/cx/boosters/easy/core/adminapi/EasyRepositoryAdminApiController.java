/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.adminapi;

import com.sap.cx.boosters.easy.core.administration.EasyAdministrationService;
import com.sap.cx.boosters.easy.core.adminapi.data.InstallRepositoryRequest;
import com.sap.cx.boosters.easy.core.adminapi.data.PaginationData;
import com.sap.cx.boosters.easy.core.adminapi.data.ReleaseListData;
import com.sap.cx.boosters.easy.core.adminapi.data.RepositoryData;
import com.sap.cx.boosters.easy.core.adminapi.data.RepositoryListData;
import com.sap.cx.boosters.easy.core.adminapi.data.StartedEventData;
import com.sap.cx.boosters.easy.core.adminapi.data.UpdateRepositoryRequest;
import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.data.EasyRepositoryOperationPlanData;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.platform.adminapi.annotation.AdminApiController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * The Admin API for the repositories, and for the actions with all extensions of a repository.
 */
@AdminApiController
@RequestMapping(path = AbstractEasyAdminApiController.BASE_PATH + "/repositories", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Easy Repositories", description = "Repositories of easy extensions, and actions for all extensions of a repository")
public class EasyRepositoryAdminApiController extends AbstractEasyAdminApiController {

    private static final Pattern RELEASE = Pattern.compile("[\\w][\\w.+/-]{0,254}");

    private static final Map<String, EasyEventTypeEnum> ACTIONS = Map.of(
            "install", EasyEventTypeEnum.INSTALL_REPOSITORY,
            "reload", EasyEventTypeEnum.REINSTALL_REPOSITORY,
            "uninstall", EasyEventTypeEnum.UNINSTALL_REPOSITORY);

    @Resource
    private EasyRepositoryService easyRepositoryService;

    @Resource
    private EasyAdministrationService easyAdministrationService;

    @Resource
    private EasyInstaller easyInstaller;

    /**
     * @return a page of the repositories
     */
    @GetMapping
    @Operation(summary = "List the repositories", description = "Sorted by code. Scope: easy_viewer or easy_admin")
    public RepositoryListData getRepositories(@Parameter(description = "From 0") @RequestParam(name = "page", defaultValue = "0") final int page,
                                              @Parameter(description = "1 to 100") @RequestParam(name = "pageSize", defaultValue = "100") final int pageSize) {
        checkPage(page, pageSize);
        final List<RepositoryData> repositories = easyRepositoryService.getRepositories().stream()
                .sorted(Comparator.comparing(EasyRepository::getCode)).map(RepositoryData::of).toList();
        return PaginationData.page(repositories, page, pageSize, RepositoryListData::new);
    }

    /**
     * @return a repository
     */
    @GetMapping("/{repository}")
    @Operation(summary = "Show a repository", description = "Scope: easy_viewer or easy_admin")
    public RepositoryData getRepository(@PathVariable("repository") final String repository) {
        checkIdentifier("code of the repository", repository);
        return RepositoryData.of(easyRepositoryService.getRepositoryForCode(repository));
    }

    /**
     * @return the releases that a system repository can change to
     */
    @GetMapping("/{repository}/releases")
    @Operation(summary = "List the releases of a system repository", description = "Asks the Git server. Scope: easy_viewer or easy_admin")
    public ReleaseListData getReleases(@PathVariable("repository") final String repository) throws EasyCoreException {
        checkIdentifier("code of the repository", repository);
        final List<String> releases = easyRepositoryService.getAvailableReleases(repository);
        return new ReleaseListData(null == releases ? List.of() : releases);
    }

    /**
     * @return what an action for all extensions would do
     */
    @GetMapping("/{repository}/plan")
    @Operation(summary = "Show what an action for all extensions would do", description = "Changes nothing. The action is possible if there are no problems. Scope: easy_viewer or easy_admin")
    public EasyRepositoryOperationPlanData getPlan(@PathVariable("repository") final String repository,
                                                   @Parameter(description = "install, reload or uninstall") @RequestParam("action") final String action,
                                                   @Parameter(description = "The ids of extensions that are left out of an installation") @RequestParam(name = "exclude", required = false) final Set<String> exclude) {
        checkIdentifier("code of the repository", repository);
        final EasyEventTypeEnum type = ACTIONS.get(action);
        if (null == type) {
            throw new IllegalArgumentException("'action' must be install, reload or uninstall.");
        }
        return easyAdministrationService.getPlan(repository, type, checkExclude(exclude));
    }

    /**
     * Gets the latest state of a repository from its source.
     */
    @PostMapping("/{repository}/update")
    @Operation(summary = "Update a repository from its source", description = "Changes no installed extension. Scope: easy_admin")
    @ApiResponse(responseCode = "202", description = "The update has started")
    public ResponseEntity<StartedEventData> updateRepository(@PathVariable("repository") final String repository,
                                                             @RequestBody(required = false) final UpdateRepositoryRequest body, final HttpServletRequest request) throws EasyCoreException {
        checkIdentifier("code of the repository", repository);
        final String release = null == body ? null : body.getRelease();
        if (null != release && (!RELEASE.matcher(release).matches() || release.contains(".."))) {
            throw new IllegalArgumentException("'release' is not the name of a release.");
        }
        return started(request, easyInstaller.updateRepository(repository, release, true));
    }

    /**
     * Installs all extensions that are not installed or have another version.
     */
    @PostMapping("/{repository}/install")
    @Operation(summary = "Install all extensions of a repository", description = "Must be allowed in the repository. Scope: easy_admin")
    @ApiResponse(responseCode = "202", description = "The installation has started")
    public ResponseEntity<StartedEventData> installExtensions(@PathVariable("repository") final String repository,
                                                              @RequestBody(required = false) final InstallRepositoryRequest body, final HttpServletRequest request) throws EasyCoreException {
        checkIdentifier("code of the repository", repository);
        final Map<String, Map<String, Object>> configurations = null == body || null == body.getConfigurations() ? Map.of() : body.getConfigurations();
        if (configurations.values().stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Each entry of 'configurations' must be an object with settings.");
        }
        return started(request, easyInstaller.installRepository(repository, configurations, checkExclude(null == body ? null : body.getExclude()), true));
    }

    /**
     * Reloads all installed extensions.
     */
    @PostMapping("/{repository}/reload")
    @Operation(summary = "Reload all extensions of a repository", description = "Must be allowed in the repository. Scope: easy_admin")
    @ApiResponse(responseCode = "202", description = "The reload has started")
    public ResponseEntity<StartedEventData> reloadExtensions(@PathVariable("repository") final String repository, final HttpServletRequest request) throws EasyCoreException {
        checkIdentifier("code of the repository", repository);
        return started(request, easyInstaller.reinstallRepository(repository, true));
    }

    /**
     * Uninstalls all installed extensions.
     */
    @PostMapping("/{repository}/uninstall")
    @Operation(summary = "Uninstall all extensions of a repository", description = "Must be allowed in the repository. Scope: easy_admin")
    @ApiResponse(responseCode = "202", description = "The uninstallation has started")
    public ResponseEntity<StartedEventData> uninstallExtensions(@PathVariable("repository") final String repository, final HttpServletRequest request) throws EasyCoreException {
        checkIdentifier("code of the repository", repository);
        return started(request, easyInstaller.uninstallRepository(repository, true));
    }

    private static Set<String> checkExclude(final Set<String> exclude) {
        if (null == exclude) {
            return Set.of();
        }
        exclude.forEach(id -> checkIdentifier("id in 'exclude'", id));
        return exclude;
    }
}
