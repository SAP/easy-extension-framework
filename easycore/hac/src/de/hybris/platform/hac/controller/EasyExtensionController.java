/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package de.hybris.platform.hac.controller;

import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.enums.UpdateEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionUpdateEvent;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.service.EasyExtensionInstaller;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.event.EventService;
import de.hybris.platform.servicelayer.keygenerator.KeyGenerator;
import de.hybris.platform.servicelayer.user.UserService;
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
import java.util.List;


@Controller
@RequestMapping(value = "/easyhac")
public class EasyExtensionController {
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    @Resource
    private EasyExtensionService easyExtensionService;

    @Resource
    private EventService eventService;

    @Resource
    private ClusterService clusterService;

    @Resource
    private UserService userService;

    @Resource
    private EasyExtensionInstaller easyExtensionInstaller;

    @Resource
    private KeyGenerator easyExtensionDeploymentIdGenerator;

    @GetMapping(value = "repositories", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public List<EasyRepository> getRepositories() {
        return easyExtensionService.getRepositories();
    }

    @GetMapping(value = "extensions")
    public String listExtensions() {
        return "easyextensions";
    }

    @PostMapping(value = "repository/{code}/update", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<String> updateRepository(@PathVariable final String code) {
        try {
            LOG.info("Pulling repository from remote...");
            easyExtensionService.updateRepository(code);
            LOG.info("Pulled repository successfully.");
            if (clusterService.isClusteringEnabled()) {
                LOG.info("Dispatching pull repository request to other cluster nodes...");
                EasyExtensionUpdateEvent event = new EasyExtensionUpdateEvent();
                event.setClusterId(clusterService.getClusterId());
                event.setEventType(UpdateEventType.CONFIG_UPDATE);
                event.setRepoCode(code);
                eventService.publishEvent(event);
                LOG.info("Dispatched pull repository request to other cluster nodes.");
            }
        } catch (EasyCoreException exception) {
            LOG.error("Error occurred while pulling repository!!", exception);
            return ResponseEntity.status(HttpStatus.EXPECTATION_FAILED).build();
        }
        return ResponseEntity.status(HttpStatus.OK).build();
    }

    @PostMapping("repository/{code}/redeploy")
    @ResponseBody
    public String redeployExtensions(@PathVariable final String code) {
        LOG.info("Redeploying all extensions for repository '{}' ...", code);
        String user = userService.getCurrentUser().getUid();
        String globalDeploymentId = easyExtensionDeploymentIdGenerator.generate().toString();
        LOG.info("Redeployed all extensions for repository '{}'.", code);
        try {
            easyExtensionService.reloadEasyExtensions(code, globalDeploymentId, user);
            if (clusterService.isClusteringEnabled()) {
                LOG.info("Dispatching redeployment request to other cluster nodes...");
                EasyExtensionUpdateEvent event = new EasyExtensionUpdateEvent();
                event.setClusterId(clusterService.getClusterId());
                event.setEventType(UpdateEventType.REDEPLOY_REPOSITORY);
                event.setRepoCode(code);
                event.setEventOwner(user);
                event.setGlobalDeploymentId(globalDeploymentId);
                eventService.publishEvent(event);
                LOG.info("Dispatched redeployment request to other cluster nodes...");
            }
        } catch (EasyCoreException exception) {
            LOG.error("Error occurred while redeploying extensions!!", exception);
            return "configparam.redeploy.ext.error";
        }
        return "configparam.redeploy.ext.event.success";
    }

    @PostMapping("repository/{repoCode}/extension/{id}/install")
    @ResponseBody
    public String installExtension(@PathVariable final String repoCode, @PathVariable final String id) {

        LOG.info("Deploying easy extension. Repository code '{}', Extension id: '{}'", repoCode, id);
        try {
            String user = userService.getCurrentUser().getUid();
            String globalDeploymentId = easyExtensionDeploymentIdGenerator.generate().toString();
            EasyExtensionActionParameters parameters = EasyExtensionActionParameters.instance().withInitImpexEnabled(true).withInitScriptEnabled(true).withInitPropertiesEnabled(true).withLoadBeansEnabled(true).withGlobalEventId(globalDeploymentId).withUserId(user);
            loadExtension(repoCode, id, user, globalDeploymentId, parameters);
        } catch (EasyCoreException exception) {
            LOG.error("Error occurred while installing extension!!", exception);
            return "configparam.redeploy.ext.error";
        }
        return "configparam.redeploy.ext.event.success";
    }

    @PostMapping("repository/{repoCode}/extension/{id}/redeploy")
    @ResponseBody
    public String redeployExtension(@PathVariable final String repoCode, @PathVariable final String id) {

        LOG.info("Deploying easy extension. Repository code '{}', Extension id: '{}'", repoCode, id);
        try {
            String user = userService.getCurrentUser().getUid();
            String globalDeploymentId = easyExtensionDeploymentIdGenerator.generate().toString();
            EasyExtensionActionParameters parameters =
                    EasyExtensionActionParameters.instance().withInitImpexEnabled(false).withInitScriptEnabled(true).withInitPropertiesEnabled(true).withLoadBeansEnabled(true).withGlobalEventId(globalDeploymentId).withUserId(user);
            loadExtension(repoCode, id, user, globalDeploymentId, parameters);
        } catch (EasyCoreException exception) {
            LOG.error("Error occurred while redeploying extension!!", exception);
            return "configparam.redeploy.ext.error";
        }
        return "configparam.redeploy.ext.event.success";
    }

    private void loadExtension(String repoCode, String id, String user, String globalDeploymentId, EasyExtensionActionParameters parameters) throws EasyCoreException {
        easyExtensionInstaller.loadEasyExtension(repoCode, id, parameters);
        if (clusterService.isClusteringEnabled()) {
            LOG.info("Dispatching redeployment request to other cluster nodes...");
            EasyExtensionUpdateEvent event = new EasyExtensionUpdateEvent();
            event.setClusterId(clusterService.getClusterId());
            event.setEventType(UpdateEventType.REDEPLOY_EXTENSION);
            event.setRepoCode(repoCode);
            event.setExtensionId(id);
            event.setEventOwner(user);
            event.setGlobalDeploymentId(globalDeploymentId);
            eventService.publishEvent(event);
            LOG.info("Dispatched redeployment request to other cluster nodes...");
        }
    }

    @PostMapping("repository/{repoCode}/extension/{id}/uninstall")
    @ResponseBody
    public String uninstallExtension(@PathVariable final String repoCode, @PathVariable final String id) {

        LOG.info("Uninstalling easy extension. Repository code '{}', Extension id: '{}'", repoCode, id);
        try {
            String user = userService.getCurrentUser().getUid();
            String globalDeploymentId = easyExtensionDeploymentIdGenerator.generate().toString();
            EasyExtensionActionParameters parameters =
                    EasyExtensionActionParameters.instance().withUninstall(true).withGlobalEventId(globalDeploymentId).withUserId(user);
            easyExtensionInstaller.uninstallEasyExtension(repoCode, id, parameters);
            if (clusterService.isClusteringEnabled()) {
                LOG.info("Dispatching uninstallation request to other cluster nodes...");
                EasyExtensionUpdateEvent event = new EasyExtensionUpdateEvent();
                event.setClusterId(clusterService.getClusterId());
                event.setEventType(UpdateEventType.UNINSTALL_EXTENSION);
                event.setRepoCode(repoCode);
                event.setExtensionId(id);
                event.setEventOwner(user);
                event.setGlobalDeploymentId(globalDeploymentId);
                eventService.publishEvent(event);
                LOG.info("Dispatched uninstallation request to other cluster nodes...");
            }
        } catch (EasyCoreException exception) {
            LOG.error("Error occurred while uninstalling extension!!", exception);
            return "configparam.uninstall.ext.error";
        }
        return "configparam.uninstall.ext.event.success";
    }
}
