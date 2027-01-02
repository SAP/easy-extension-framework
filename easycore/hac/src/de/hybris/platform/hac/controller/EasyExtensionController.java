package de.hybris.platform.hac.controller;

import com.sap.cx.boosters.easy.core.administration.EasyAdministrationService;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.data.EasyExtensionOperationPlanData;
import com.sap.cx.boosters.easy.core.enums.EasyEventType;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.security.EasyConsoleData;
import com.sap.cx.boosters.easy.core.security.EasyConsoleRoles;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;


import jakarta.annotation.Resource;
import java.util.Map;

/**
 * The controller implementation responsible for:
 * <ul>
 *     <li>retrieving the details of an easy extension</li>
 * </ul>
 */
@RestController
@RequestMapping(value = "/easyhac/extensions")
@Secured({EasyConsoleRoles.ADMIN, EasyConsoleRoles.EASY_ADMIN, EasyConsoleRoles.EASY_MANAGER, EasyConsoleRoles.EASY_VIEWER})
public class EasyExtensionController {

    /**
     * The logger for {@link EasyExtensionController}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionController.class);

    /**
     * The instance of {@link EasyExtensionService}
     */
    @Resource
    private EasyExtensionService easyExtensionService;

    @Resource
    private EasyAdministrationService easyAdministrationService;


    /**
     * Shows the page with the extensions of all repositories in the SAP Commerce Administration Console (HAC). The query
     * of its address is only read by the page.
     *
     * @return the view
     */
    @GetMapping(value = "/")
    public ModelAndView renderExtensions() {
        return new ModelAndView("easy", Map.of("page", "extensions", "pageTitle", "Extensions"));
    }

    /**
     * retrieves the easy extensions details.
     *
     * @param code the code of repository
     * @param id   the id of easy extension
     * @return easy extension
     */
    @GetMapping(value = "/{id}/repository/{code}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<EasyExtension> getExtensions(@PathVariable final String id, @PathVariable final String code) {
        LOG.debug("Retrieving details for extension [{}:{}]...", code, id);
        EasyExtension extension = easyExtensionService.getExtensionByRepositoryCodeAndExtensionId(code, id);
        if (null == extension) {
            LOG.debug("Extension [{}:{}]: not found", code, id);
            return ResponseEntity.notFound().build();
        }
        LOG.debug("Retrieved details for extension [{}:{}]", code, id);
        return ResponseEntity.ok(EasyConsoleData.forCurrentUser(extension));
    }

    /**
     * Shows what a reload or an uninstallation of an extension would do. It changes nothing.
     *
     * @param id        the extension id
     * @param code      the repository code
     * @param eventType the action
     * @return the plan
     */
    @GetMapping(value = "/{id}/repository/{code}/plan", produces = MediaType.APPLICATION_JSON_VALUE)
    public EasyExtensionOperationPlanData getPlan(@PathVariable final String id, @PathVariable final String code, @RequestParam final EasyEventType eventType) {
        return easyAdministrationService.getExtensionPlan(code, id, EasyEventTypeEnum.valueOf(eventType.name()));
    }
}
