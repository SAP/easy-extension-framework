/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package de.hybris.platform.hac.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import org.apache.commons.collections.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.ValidationException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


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
@RequestMapping(value = "/easyhac")
public class EasyRepositoryController {

    /**
     * The logger for {@link EasyRepositoryController}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyRepositoryController.class);
    public static final String MESSAGE_FORMAT = "%s. Event Id: %s";

    /**
     * The instance of {@link EasyInstaller}
     */
    @Resource
    private EasyInstaller easyInstaller;

    /**
     * The instance of {@link EasyLogger}
     */
    @Resource
    private EasyLogger easyLogger;

    /**
     * The instance of {@link EasyRepositoryService}
     */
    @Resource
    private EasyRepositoryService easyRepositoryService;

    @Resource
    private EasyExtensionService easyExtensionService;

    /**
     * Gets repositories.
     *
     * @return the repositories
     */
    @GetMapping(value = "repositories/list", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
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
    @GetMapping(value = "repository/{code}/extensions", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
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
     * Renders the repositories on SAP Commerce Administration Console (HAC)
     *
     * @return the mvc view of the repositories
     */
    @GetMapping(value = "repositories")
    public String renderRepositories() {
        return "repositories";
    }

    /**
     * rest endpoint for SAP Commerce Administration Console (HAC) to update the repository from remote.
     *
     * @param code the code of the repository
     * @return the status of repository update with message to display
     */
    @PostMapping(value = "repository/{code}/update", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<String> updateRepository(@PathVariable final String code) {
        String eventId;
        try {
            eventId = easyInstaller.updateRepository(code, false);
        } catch (EasyCoreException exception) {
            LOG.error("Error occurred while updating repository!!", exception);
            String message;
            if (null == exception.getEventId()) {
                message = exception.getMessage();
            } else {
                message = String.format(MESSAGE_FORMAT, exception.getMessage(), exception.getEventId());
            }
            return ResponseEntity.internalServerError().body(message);
        } catch (ValidationException exception) {
            LOG.error("Repository validation failed!", exception);
            return ResponseEntity.internalServerError().body("Repository validation failed!");
        } catch (Exception exception) {
            LOG.error("Error occurred while updating repository!", exception);
            return ResponseEntity.internalServerError().body(exception.getMessage());
        }
        return ResponseEntity.ok("Repository updated successfully. Event Id: " + eventId);
    }

    /**
     * retrieves the easy extensions details.
     *
     * @param code the code of repository
     * @param id   the id of easy extension
     * @return easy extension
     */
    @GetMapping(value = "repository/{code}/extension/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<EasyExtension> getExtensions(@PathVariable final String code, @PathVariable final String id) {
        LOG.info("Retrieving details for extension [{}:{}]...", code, id);
        EasyExtension extension = easyExtensionService.getExtensionByRepositoryCodeAndExtensionId(code, id);
        if (null == extension) {
            ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(extension);
    }

    /**
     * installs/updates an easy extension
     *
     * @param repoCode the code of the repository
     * @param id       the id of easy extension
     * @return the status of extension installation with message to display
     */
    @PostMapping("repository/{repoCode}/extension/{id}/install")
    @ResponseBody
    public ResponseEntity<String> installExtension(@PathVariable final String repoCode, @PathVariable final String id, @RequestBody(required = false) final String sConfiguration) {
        String eventId;
        try {
            LOG.debug("Install extension - repoCode: {} - id: {} - body:{}", repoCode, id, sConfiguration);

            eventId = easyInstaller.install(repoCode, id, getInstallConfiguration(sConfiguration), true);
        } catch (EasyCoreException exception) {
            LOG.error("Error occurred while extension installation!!", exception);
            String message;
            if (null == exception.getEventId()) {
                message = exception.getMessage();
            } else {
                message = String.format(MESSAGE_FORMAT, exception.getMessage(), exception.getEventId());
            }
            return ResponseEntity.internalServerError().body(message);
        } catch (ValidationException exception) {
            LOG.error("Extension validation failed!", exception);
            return ResponseEntity.internalServerError().body("Extension validation failed!");
        } catch (Exception exception) {
            LOG.error("Error occurred while extension installation!!", exception);
            return ResponseEntity.internalServerError().body(exception.getMessage());
        }
        return ResponseEntity.ok("Extension installation request submitted. Event Id: " + eventId);
    }

    private static Map<String, Object> getInstallConfiguration(String sConfiguration) throws EasyCoreException {
        Map<String, Object> configuration = null;

        if (sConfiguration != null && !sConfiguration.isEmpty()) {
            ObjectMapper mapper = new ObjectMapper();

            try {
                configuration = mapper.readValue(sConfiguration, mapper.getTypeFactory().constructParametricType(LinkedHashMap.class, String.class, Object.class));
            } catch (Exception e) {
                LOG.error("Error occurred while parsing JSON configuration", e);
                throw new EasyCoreException("Invalid JSON configuration");
            }
        }
        return configuration;
    }

    /**
     * re-installs the already installed version of an easy extension.
     *
     * @param repoCode the code of the repository
     * @param id       the id of easy extension
     * @return the status of re-installation with message to display
     */
    @PostMapping("repository/{repoCode}/extension/{id}/reinstall")
    @ResponseBody
    public ResponseEntity<String> reinstallExtension(@PathVariable final String repoCode, @PathVariable final String id) {
        String eventId;
        try {
            eventId = easyInstaller.reinstall(repoCode, id, true);
        } catch (EasyCoreException exception) {
            LOG.error("Error occurred while extension re-installation!!", exception);
            String message;
            if (null == exception.getEventId()) {
                message = exception.getMessage();
            } else {
                message = String.format(MESSAGE_FORMAT, exception.getMessage(), exception.getEventId());
            }
            return ResponseEntity.internalServerError().body(message);
        } catch (ValidationException exception) {
            LOG.error("Extension validation failed!", exception);
            return ResponseEntity.internalServerError().body("Extension validation failed!");
        } catch (Exception exception) {
            LOG.error("Error occurred while extension re-installation!!", exception);
            return ResponseEntity.internalServerError().body(exception.getMessage());
        }
        return ResponseEntity.ok("Extension re-installation request submitted. Event Id: " + eventId);
    }

    /**
     * uninstalls the already installed version of an easy extension.
     *
     * @param repoCode the code of the repository
     * @param id       the id of easy extension
     * @return the status of uninstallation with message to display
     */
    @PostMapping("repository/{repoCode}/extension/{id}/uninstall")
    @ResponseBody
    public ResponseEntity<String> uninstallExtension(@PathVariable final String repoCode,
                                                     @PathVariable final String id) {
        String eventId;
        try {
            eventId = easyInstaller.uninstall(repoCode, id, true);
        } catch (EasyCoreException exception) {
            LOG.error("Error occurred while extension uninstallation!!", exception);
            String message;
            if (null == exception.getEventId()) {
                message = exception.getMessage();
            } else {
                message = String.format(MESSAGE_FORMAT, exception.getMessage(), exception.getEventId());
            }
            return ResponseEntity.internalServerError().body(message);
        } catch (ValidationException exception) {
            LOG.error("Extension validation failed!", exception);
            return ResponseEntity.internalServerError().body("Extension validation failed!");
        } catch (Exception exception) {
            LOG.error("Error occurred while extension uninstallation!!", exception);
            return ResponseEntity.internalServerError().body(exception.getMessage());
        }
        return ResponseEntity.ok("Extension uninstallation request submitted. Event Id: " + eventId);
    }

    @GetMapping({"repository/{repoCode}/extension/{id}/latest-event", "repository/{repoCode}/extension/{id}/logs"})
    @ResponseBody
    public ResponseEntity<EasyEventLogData> getLatestEventDetails(@PathVariable final String repoCode,
                                                                  @PathVariable final String id) {
        EasyEventLogData eventData = easyLogger.getLatestEventDetails(repoCode, id);
        if (null == eventData) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(eventData);
    }

}
