/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package de.hybris.platform.hac.controller;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.enums.EasyEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionEvent;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.event.EventService;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.keygenerator.KeyGenerator;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.collections.CollectionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.annotation.Resource;
import java.lang.invoke.MethodHandles;
import java.util.Collections;
import java.util.List;
import java.util.Optional;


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

    /** The logger for {@link EasyRepositoryController} */
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    /** The instance of {@link EasyExtensionService} to support*/
    @Resource
    private EasyExtensionService easyExtensionService;

    /** The instance of {@link EasyRepositoryService} */
    @Resource
    private EasyRepositoryService easyRepositoryService;

    /** The instance of {@link EventService} */
    @Resource
    private EventService eventService;

    /** The instance of {@link ClusterService} */
    @Resource
    private ClusterService clusterService;

    /** The instance of {@link UserService} */
    @Resource
    private UserService userService;

    /** The instance of {@link KeyGenerator} */
    @Resource
    private KeyGenerator easyExtensionDeploymentIdGenerator;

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
     *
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
     *
     * @return the status of repository update with message to display
     */
    @PostMapping(value = "repository/{code}/update", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<String> updateRepository(@PathVariable final String code) {
        try {
            LOG.info("Updating repository [{}] from remote...", code);
            easyRepositoryService.updateRepository(code);
            LOG.info("Updated repository [{}] from remote successfully.", code);
            if (clusterService.isClusteringEnabled()) {
                LOG.info("Dispatching update repository request to other cluster nodes...");
                EasyExtensionEvent event = new EasyExtensionEvent();
                event.setClusterId(clusterService.getClusterId());
                event.setEventType(EasyEventType.UPDATE_REPOSITORY);
                event.setRepoCode(code);
                eventService.publishEvent(event);
                LOG.info("Dispatched update repository event to other cluster nodes.");
            }
        } catch (EasyCoreException exception) {
            LOG.error("Error occurred while updating repository from remote!!", exception);
            return ResponseEntity.of(Optional.of("Repository update failed.")).status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
        return ResponseEntity.ok("Repository has been updated from remote successfully.");
    }

    /**
     * installs/updates an easy extension
     *
     * @param repoCode the code of the repository
     * @param id       the id of easy extension
     *
     * @return the status of extension installation with message to display
     */
    @PostMapping("repository/{repoCode}/extension/{id}/install")
    @ResponseBody
    public ResponseEntity<String> installExtension(@PathVariable final String repoCode, @PathVariable final String id) {
        try {
            String user = userService.getCurrentUser().getUid();
            String globalDeploymentId = easyExtensionDeploymentIdGenerator.generate().toString();
            EasyExtensionActionParameters parameters = EasyExtensionActionParameters.instance().withInitImpexEnabled(true).withInitScriptEnabled(true).withInitPropertiesEnabled(true).withLoadBeansEnabled(true).withGlobalEventId(globalDeploymentId).withUserId(user);
            installExtension(repoCode, id, user, globalDeploymentId, parameters);
        } catch (EasyCoreException exception) {
            LOG.error("Error occurred while installing extension!!", exception);
            return ResponseEntity.of(Optional.of("Extension installation failed.")).status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
        return ResponseEntity.ok("Extension installed successfully.");
    }

    /**
     * re-installs the already installed version of an easy extension.
     *
     * @param repoCode the code of the repository
     * @param id       the id of easy extension
     *
     * @return the status of re-installation with message to display
     */
    @PostMapping("repository/{repoCode}/extension/{id}/reinstall")
    @ResponseBody
    public ResponseEntity<String> reinstallExtension(@PathVariable final String repoCode, @PathVariable final String id) {
        try {
            String user = userService.getCurrentUser().getUid();
            String globalDeploymentId = easyExtensionDeploymentIdGenerator.generate().toString();
            EasyExtensionActionParameters parameters =
                    EasyExtensionActionParameters.instance().withInitImpexEnabled(false).withInitScriptEnabled(true).withInitPropertiesEnabled(true).withLoadBeansEnabled(true).withGlobalEventId(globalDeploymentId).withUserId(user);
            installExtension(repoCode, id, user, globalDeploymentId, parameters);
        } catch (EasyCoreException exception) {
            LOG.error("Error occurred while reinstalling extension!!", exception);
            return ResponseEntity.of(Optional.of("Extension re-installation failed.")).status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
        return ResponseEntity.ok("Extension re-installed successfully.");
    }

    /**
     * executes the installation of the easy extension
     * @param repoCode the code of repository
     * @param id the id of easy extension
     * @param user the user who invokes the installation
     * @param globalDeploymentId the global installation id for installation
     * @param parameters the action parameters having conditions of installation
     * @throws EasyCoreException if installation fails
     */
    private void installExtension(String repoCode, String id, String user, String globalDeploymentId, EasyExtensionActionParameters parameters) throws EasyCoreException {
        LOG.info("Installing easy extension. Repository code '{}', Extension id: '{}'", repoCode, id);
        easyExtensionService.installExtension(repoCode, id, parameters);
        LOG.info("Installed easy extension. Repository code '{}', Extension id: '{}'", repoCode, id);
        if (clusterService.isClusteringEnabled()) {
            LOG.info("Dispatching installation event to other cluster nodes...");
            EasyExtensionEvent event = new EasyExtensionEvent();
            event.setClusterId(clusterService.getClusterId());
            event.setEventType(EasyEventType.INSTALL_EXTENSION);
            event.setRepoCode(repoCode);
            event.setExtensionId(id);
            event.setEventOwner(user);
            event.setGlobalDeploymentId(globalDeploymentId);
            eventService.publishEvent(event);
            LOG.info("Dispatched installation event to other cluster nodes...");
        }
    }

    /**
     * uninstalls the already installed version of an easy extension.
     *
     * @param repoCode the code of the repository
     * @param id       the id of easy extension
     *
     * @return the status of uninstallation with message to display
     */
    @PostMapping("repository/{repoCode}/extension/{id}/uninstall")
    @ResponseBody
    public ResponseEntity<String> uninstallExtension(@PathVariable final String repoCode,
                                                    @PathVariable final String id) {
        LOG.info("Uninstalling easy extension. Repository code '{}', Extension id: '{}'", repoCode, id);
        try {
            String user = userService.getCurrentUser().getUid();
            String globalDeploymentId = easyExtensionDeploymentIdGenerator.generate().toString();
            EasyExtensionActionParameters parameters =
                    EasyExtensionActionParameters.instance().withUninstall(true).withGlobalEventId(globalDeploymentId).withUserId(user);
            easyExtensionService.uninstallExtension(repoCode, id, parameters);
            LOG.info("Uninstalled easy extension. Repository code '{}', Extension id: '{}'", repoCode, id);
            if (clusterService.isClusteringEnabled()) {
                LOG.info("Dispatching uninstallation event to other cluster nodes...");
                EasyExtensionEvent event = new EasyExtensionEvent();
                event.setClusterId(clusterService.getClusterId());
                event.setEventType(EasyEventType.UNINSTALL_EXTENSION);
                event.setRepoCode(repoCode);
                event.setExtensionId(id);
                event.setEventOwner(user);
                event.setGlobalDeploymentId(globalDeploymentId);
                eventService.publishEvent(event);
                LOG.info("Dispatched uninstallation event to other cluster nodes...");
            }
        } catch (EasyCoreException exception) {
            LOG.error("Error occurred while uninstalling extension!!", exception);
            return ResponseEntity.of(Optional.of("Extension uninstallation failed.")).status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
        return ResponseEntity.ok("Extension uninstalled successfully.");
    }
}
