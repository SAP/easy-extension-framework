/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package de.hybris.platform.hac.controller;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import org.apache.commons.collections4.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.Collections;
import java.util.List;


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
@PreAuthorize("hasAnyRole('ROLE_HAC_CONSOLE_EASY_MANAGER', 'ROLE_HAC_CONSOLE_EASY_VIEWER', 'ROLE_ADMINGROUP')")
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
     * Gets repositories.
     *
     * @return the repositories
     */
    @GetMapping(value = "/list", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    @PreAuthorize("hasAnyRole('ROLE_HAC_CONSOLE_EASY_MANAGER', 'ROLE_HAC_CONSOLE_EASY_VIEWER', 'ROLE_ADMINGROUP')")
    public List<EasyRepository> getRepositories() {
        LOG.info("Retrieving all configured repositories...");
        List<EasyRepository> repositories = easyRepositoryService.getRepositories();
        if (CollectionUtils.isEmpty(repositories)) {
            LOG.warn("No repositories configured yet!!!");
            return Collections.emptyList();
        } else {
            LOG.info("Retrieved {} configured and valid repositories.", repositories.size());
            return repositories;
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
    @PreAuthorize("hasAnyRole('ROLE_HAC_CONSOLE_EASY_MANAGER', 'ROLE_HAC_CONSOLE_EASY_VIEWER', 'ROLE_ADMINGROUP')")
    public List<EasyExtension> getExtensions(@PathVariable final String code) {
        LOG.info("Retrieving all configured extensions for repository [{}]...", code);
        EasyRepository repository = easyRepositoryService.getRepositoryForCode(code);
        if (null == repository) {
            throw new UnknownIdentifierException("No repository found with code: " + code);
        } else {
            List<EasyExtension> extensions = repository.getExtensions();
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
    @PreAuthorize("hasAnyRole('ROLE_HAC_CONSOLE_EASY_MANAGER', 'ROLE_HAC_CONSOLE_EASY_VIEWER', 'ROLE_ADMINGROUP')")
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
     * Renders the repositories on SAP Commerce Administration Console (HAC)
     *
     * @return the mvc view of the repositories
     */
    @GetMapping(value = "/")
    @PreAuthorize("hasAnyRole('ROLE_HAC_CONSOLE_EASY_MANAGER', 'ROLE_HAC_CONSOLE_EASY_VIEWER', 'ROLE_ADMINGROUP')")
    public String renderRepositories() {
        return "repositories";
    }

}
