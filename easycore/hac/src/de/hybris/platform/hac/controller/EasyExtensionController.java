/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 */
package de.hybris.platform.hac.controller;

import com.sap.cx.boosters.easy.core.data.Repository;
import com.sap.cx.boosters.easy.core.enums.UpdateEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionUpdateEvent;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.service.EasyExtensionInstaller;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import com.sap.cx.boosters.easycore.data.EasyExtensionReloadParameters;
import de.hybris.platform.servicelayer.config.ConfigurationService;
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

import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.CLUSTER_ID;
import static com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.DEFAULT_CLUSTER_ID;


@Controller
@RequestMapping(value = "/easyhac")
public class EasyExtensionController {
    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    @Resource
    private ConfigurationService configurationService;

    @Resource
    private EasyExtensionService easyExtensionService;

    @Resource
    private EventService eventService;

    @Resource
    private UserService userService;

    @Resource
    private KeyGenerator easyExtensionDeploymentIdGenerator;

    @Resource
    private EasyExtensionInstaller easyExtensionInstaller;

    @GetMapping(value = "repositories", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public List<Repository> getRepositories() {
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
            easyExtensionService.updateRepository(code);
            EasyExtensionUpdateEvent event = new EasyExtensionUpdateEvent();
            event.setClusterId(configurationService.getConfiguration().getString(CLUSTER_ID, DEFAULT_CLUSTER_ID));
            event.setEventType(UpdateEventType.CONFIG_UPDATE);
            event.setRepoCode(code);
            eventService.publishEvent(event);
            return ResponseEntity.status(HttpStatus.OK).build();
        } catch (final EasyCoreException exception) {
            LOG.info("Couldn't find repository with code: '{}'", code, exception);
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }
    }

    @PostMapping("repository/{code}/redeploy")
    @ResponseBody
    public String redeployExtensions(@PathVariable final String code) {
        try {
            String globalDeploymentId = easyExtensionDeploymentIdGenerator.generate().toString();
            easyExtensionService.reloadEasyExtensions(code, globalDeploymentId);
            EasyExtensionUpdateEvent event = new EasyExtensionUpdateEvent();
            event.setClusterId(configurationService.getConfiguration().getString(CLUSTER_ID, DEFAULT_CLUSTER_ID));
            event.setEventType(UpdateEventType.REDEPLOY_REPOSITORY);
            event.setRepoCode(code);
            event.setEventOwner(userService.getCurrentUser().getUid());
            event.setGlobalDeploymentId(globalDeploymentId);
            eventService.publishEvent(event);
        } catch (final EasyCoreException ex) {
            LOG.error("Redeploy Extensions Failed: ", ex);
            return "configparam.redeploy.ext.error";
        }

        return "configparam.redeploy.ext.event.success";
    }

    @PostMapping("repository/{repoCode}/extension/{id}/redeploy")
    @ResponseBody
    public String redeployExtension(@PathVariable final String repoCode, @PathVariable final String id) {

        LOG.info("Extension deployment triggered. Repository code '{}', Extension id: '{}'", repoCode, id);

        try {
            String globalDeploymentId = easyExtensionDeploymentIdGenerator.generate().toString();
            easyExtensionInstaller.loadEasyExtension(repoCode, id,
                    EasyExtensionReloadParameters.instance().withInitImpexEnabled(true).withInitScriptEnabled(true).withInitPropertiesEnabled(true).withLoadBeansEnabled(true).withGlobalEventId(globalDeploymentId));
            EasyExtensionUpdateEvent event = new EasyExtensionUpdateEvent();
            event.setClusterId(configurationService.getConfiguration().getString(CLUSTER_ID, DEFAULT_CLUSTER_ID));
            event.setEventType(UpdateEventType.REDEPLOY_EXTENSION);
            event.setRepoCode(repoCode);
            event.setExtensionId(id);
            event.setEventOwner(userService.getCurrentUser().getUid());
            event.setGlobalDeploymentId(globalDeploymentId);
            eventService.publishEvent(event);
        } catch (final Exception ex) {
            LOG.error("Redeploy Extensions Failed: ", ex);
            return "configparam.redeploy.ext.error";
        }

        return "configparam.redeploy.ext.event.success";
    }

    @PostMapping("repository/{repoCode}/extension/{id}/uninstall")
    @ResponseBody
    public String uninstallExtension(@PathVariable final String repoCode, @PathVariable final String id) {

        LOG.info("Extension uninstall triggered. Repository code '{}', Extension id: '{}'", repoCode, id);

        return "configparam.redeploy.ext.event.success";
    }
}
