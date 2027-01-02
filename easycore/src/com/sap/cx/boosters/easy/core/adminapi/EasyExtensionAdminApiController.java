/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.adminapi;

import com.sap.cx.boosters.easy.core.administration.EasyAdministrationService;
import com.sap.cx.boosters.easy.core.adminapi.data.ExtensionData;
import com.sap.cx.boosters.easy.core.adminapi.data.ExtensionListData;
import com.sap.cx.boosters.easy.core.adminapi.data.InstallExtensionRequest;
import com.sap.cx.boosters.easy.core.adminapi.data.NodeStatusData;
import com.sap.cx.boosters.easy.core.adminapi.data.NodeStatusListData;
import com.sap.cx.boosters.easy.core.adminapi.data.PaginationData;
import com.sap.cx.boosters.easy.core.adminapi.data.StartedEventData;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.platform.adminapi.annotation.AdminApiController;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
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

/**
 * The Admin API for single easy extensions.
 */
@AdminApiController
@RequestMapping(path = AbstractEasyAdminApiController.BASE_PATH + "/repositories/{repository}/extensions", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Easy Extensions", description = "Easy extensions of a repository")
public class EasyExtensionAdminApiController extends AbstractEasyAdminApiController {

    @Resource
    private EasyRepositoryService easyRepositoryService;

    @Resource
    private EasyExtensionService easyExtensionService;

    @Resource
    private EasyAdministrationService easyAdministrationService;

    @Resource
    private EasyInstaller easyInstaller;

    @Resource
    private EasyEventService easyEventService;

    @Resource
    private EasyLogger easyLogger;

    @Resource
    private EasyEventLogSecrets easyEventLogSecrets;

    /**
     * @return a page of the extensions of a repository
     */
    @GetMapping
    @Operation(summary = "List the extensions of a repository", description = "Sorted by id. Scope: easy_viewer or easy_admin")
    public ExtensionListData getExtensions(@PathVariable("repository") final String repository,
                                           @Parameter(description = "From 0") @RequestParam(name = "page", defaultValue = "0") final int page,
                                           @Parameter(description = "1 to 100") @RequestParam(name = "pageSize", defaultValue = "100") final int pageSize) {
        checkIdentifier("code of the repository", repository);
        checkPage(page, pageSize);
        final List<EasyExtension> extensions = easyRepositoryService.getRepositoryForCode(repository).getExtensions().stream()
                .sorted(Comparator.comparing(EasyExtension::getId)).toList();
        return PaginationData.page(extensions, page, pageSize,
                (entries, pagination) -> new ExtensionListData(entries.stream().map(ExtensionData::of).toList(), pagination));
    }

    /**
     * @return an extension
     */
    @GetMapping("/{extension}")
    @Operation(summary = "Show an extension", description = "Scope: easy_viewer or easy_admin")
    public ExtensionData getExtension(@PathVariable("repository") final String repository, @PathVariable("extension") final String extension) {
        checkIdentifiers(repository, extension);
        return ExtensionData.of(easyExtensionService.getExtensionByRepositoryCodeAndExtensionId(repository, extension));
    }

    /**
     * @return the last event of an extension, with its logs
     */
    @GetMapping("/{extension}/events/latest")
    @Operation(summary = "Show the last event of an extension", description = "With its logs. Scope: easy_viewer or easy_admin")
    public EasyEventLogData getLatestEvent(@PathVariable("repository") final String repository, @PathVariable("extension") final String extension) {
        checkIdentifiers(repository, extension);
        final EasyEventLogData event = easyLogger.getLatestEventDetails(repository, extension);
        if (null == event) {
            throw new UnknownIdentifierException("Extension '" + extension + "' has no event yet.");
        }
        return easyEventLogSecrets.hide(event);
    }

    /**
     * @return the state of an extension on each node
     */
    @GetMapping("/{extension}/nodes")
    @Operation(summary = "Show the state of an extension on each node", description = "Scope: easy_viewer or easy_admin")
    public NodeStatusListData getNodes(@PathVariable("repository") final String repository, @PathVariable("extension") final String extension) {
        checkIdentifiers(repository, extension);
        return new NodeStatusListData(easyEventService.getLatestNodeStatusForExtension(repository, extension).stream().map(NodeStatusData::of).toList());
    }

    /**
     * Installs an extension, or another version of it, or the same one with other settings.
     */
    @PostMapping("/{extension}/install")
    @Operation(summary = "Install or upgrade an extension, or change its settings", description = "Installs the version that the repository has since its last update. Scope: easy_admin")
    @ApiResponse(responseCode = "202", description = "The installation has started")
    public ResponseEntity<StartedEventData> installExtension(@PathVariable("repository") final String repository, @PathVariable("extension") final String extension,
                                                             @RequestBody(required = false) final InstallExtensionRequest body, final HttpServletRequest request) throws EasyCoreException {
        checkIdentifiers(repository, extension);
        return started(request, easyAdministrationService.installExtension(repository, extension, null == body ? null : body.getConfiguration()));
    }

    /**
     * Reloads an extension.
     */
    @PostMapping("/{extension}/reload")
    @Operation(summary = "Reload an extension", description = "Loads the installed version again. Scope: easy_admin")
    @ApiResponse(responseCode = "202", description = "The reload has started")
    public ResponseEntity<StartedEventData> reloadExtension(@PathVariable("repository") final String repository, @PathVariable("extension") final String extension,
                                                            final HttpServletRequest request) throws EasyCoreException {
        checkIdentifiers(repository, extension);
        return started(request, easyInstaller.reinstall(repository, extension, true));
    }

    /**
     * Uninstalls an extension.
     */
    @PostMapping("/{extension}/uninstall")
    @Operation(summary = "Uninstall an extension", description = "Scope: easy_admin")
    @ApiResponse(responseCode = "202", description = "The uninstallation has started")
    public ResponseEntity<StartedEventData> uninstallExtension(@PathVariable("repository") final String repository, @PathVariable("extension") final String extension,
                                                               final HttpServletRequest request) throws EasyCoreException {
        checkIdentifiers(repository, extension);
        return started(request, easyAdministrationService.uninstallExtension(repository, extension));
    }

    private static void checkIdentifiers(final String repository, final String extension) {
        checkIdentifier("code of the repository", repository);
        checkIdentifier("id of the extension", extension);
    }
}
