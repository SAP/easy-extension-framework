/*
 * Copyright (c) 2021 SAP SE or an SAP affiliate company. All rights reserved.
 */
package de.hybris.platform.hac.controller;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.domain.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.UpdateEventType;
import com.sap.cx.boosters.easy.core.event.EasyExtensionUpdateEvent;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.service.EasyExtensionService;
import com.sap.cx.boosters.easy.core.service.EasyGitService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.event.EventService;
import de.hybris.platform.servicelayer.keygenerator.KeyGenerator;
import de.hybris.platform.servicelayer.user.UserService;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.annotation.Resource;
import java.lang.invoke.MethodHandles;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;


@Controller
@RequestMapping(value = "/easyhac")
public class EasyExtensionController {

    /**
     * String Constants
     */
    private static final String MAIN = "main";
    private static final String DEFAULT_CLUSTER_ID = "0";
    private static final String CLUSTER_ID = "cluster.id";

    private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    @Resource
    private ConfigurationService configurationService;

    @Resource
    private EasyExtensionService easyExtensionService;

    @Resource
    private EasyGitService easyGitService;

    @Resource
    private EventService eventService;

    @Resource
    private UserService userService;

    @Resource
    private KeyGenerator easyExtensionDeploymentIdGenerator;


    @GetMapping(value = "extensions")
    public String listExtensions(final Model model) {
        final var c = getConfigurationService().getConfiguration();
        final var repoURL = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_URL);
        final var repoBranch = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_BRANCH, MAIN);
        final var userId = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_USERID);
        final var secret = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET);

        model.addAttribute("repoURL", repoURL);
        model.addAttribute("repoBranch", repoBranch);
        model.addAttribute("userId", userId);
        model.addAttribute("secret", secret);

        if (StringUtils.isNotEmpty(repoURL) && StringUtils.isNotEmpty(repoBranch)) {
            final List<EasyExtension> extensions = new ArrayList<>(getEasyExtensionService().getEasyExtensions());
            model.addAttribute("easyExtensions", extensions);
        }
        return "easyextensions";
    }

    @PostMapping("redeployExtns")
    @ResponseBody
    public String redeployExtensions(@RequestParam(required = false) final String secret) {
        try {
            getEasyExtensionService().reloadEasyExtensions(secret, easyExtensionDeploymentIdGenerator.generate().toString());
            final var clusterId = getConfigurationService().getConfiguration().getString(CLUSTER_ID, DEFAULT_CLUSTER_ID);
            var event = new EasyExtensionUpdateEvent();
            event.setClusterId(clusterId);
            event.setEventType(UpdateEventType.REDEPLOYEXTENSIONS);
            event.setEventOwner(userService.getCurrentUser().getUid());
            event.setGlobalDeploymentId(easyExtensionDeploymentIdGenerator.generate().toString());
            eventService.publishEvent(event);
        } catch (final Exception ex) {
            LOG.error("Redeploy Extensions Failed. {}. Please check the debug logs for more details..", ex.getMessage());
            LOG.debug("Redeploy Extensions Failed.", ex);
            return "configparam.redeploy.ext.error";
        }

        return "configparam.redeploy.ext.event.success";
    }

    @PostMapping("configUpdate")
    @ResponseBody
    public String execute(@RequestParam final String repoURL, @RequestParam final String repoBranch, @RequestParam(required = false) final String userId, @RequestParam(required = false) final String secret) throws EasyCoreException {
        LOG.debug("repo URL: [{}] Branch: [{}]", repoURL, repoBranch);
        final var c = getConfigurationService().getConfiguration();
        final var currRepoURL = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_URL);
        final var currRepoBranch = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_BRANCH);
        final var currUserId = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_USERID);
        final var currSecret = c.getString(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET);

        final GIT_STATUS result = easyGitService.validate(repoURL, repoBranch, userId, secret);

        // wrong repo configuration
        if (GIT_STATUS.DONE != result) {
            LOG.warn("could not pull repository with given credentials. Error: {}, URL: {}, branch: {}", result, repoURL, repoBranch);
            return result.name();
        }
        // send successful information when it is validated and data haven't been changed
        if (currRepoURL.equals(repoURL) && currRepoBranch.equals(repoBranch) && Objects.equals(currUserId, userId)
                && Objects.equals(currSecret, secret)) {
            return "configparam.gitrepo.nochange";
        } else {
            final GIT_STATUS pullRepoStatus = easyGitService.pullRepo(repoURL, repoBranch, easyGitService.getEasyExtensionsDir(),
                    userId, secret);
            if (pullRepoStatus == GIT_STATUS.DONE) {
                // storing in configuration in-memory
                c.setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_URL, repoURL);
                c.setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_BRANCH, repoBranch);
                c.setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_USERID, userId);
                LOG.info("GIT credentials have been stored in memory and broadcasted.");
                c.setProperty(EasyCoreConstants.CONFIG_EASY_REPOSITORY_SECRET, secret);
                getEasyExtensionService().reloadEasyExtensions(secret, easyExtensionDeploymentIdGenerator.generate().toString());

                final var clusterId = getConfigurationService().getConfiguration().getString(CLUSTER_ID, DEFAULT_CLUSTER_ID);
                var event = new EasyExtensionUpdateEvent();
                event.setClusterId(clusterId);
                event.setEventType(UpdateEventType.CONFIG_UPDATE);
                event.setEventOwner(userService.getCurrentUser().getUid());
                event.setGlobalDeploymentId(easyExtensionDeploymentIdGenerator.generate().toString());
                event.setRepoURL(repoURL);
                event.setRepoBranch(repoBranch);
                event.setUserId(userId);
                event.setPassword(secret);
                event.setRepoBranch(repoBranch);
                eventService.publishEvent(event);
                return "configparam.gitrepo.update.success";
            }
            return pullRepoStatus.name();
        }
    }

    @GetMapping("results")
    @ResponseBody
    public List<EasyExtension> getEasyExtensions() {
        return getEasyExtensionService().getEasyExtensions();
    }


    /**
     * @return the extensionService
     */
    public EasyExtensionService getEasyExtensionService() {
        return easyExtensionService;
    }

    /**
     * @return the configurationService
     */
    public ConfigurationService getConfigurationService() {
        return configurationService;
    }

}
