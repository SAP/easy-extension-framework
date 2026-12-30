package de.hybris.platform.hac.controller;

import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.event.log.EasyLocalEventLogData;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.security.EasyConsoleRoles;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import java.util.List;

/**
 * The controller implementation responsible for:
 * <ul>
 *     <li>retrieving the logs for an Easy Event</li>
 *     <li>retrieving the logs for the last executed event on an easy extension</li>
 * </ul>
 */
@RestController
@RequestMapping(value = "/easyhac/event")
@Secured({EasyConsoleRoles.ADMIN, EasyConsoleRoles.EASY_ADMIN, EasyConsoleRoles.EASY_MANAGER, EasyConsoleRoles.EASY_VIEWER})
public class EasyEventController {

    /**
     * The logger for {@link EasyEventController}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyEventController.class);

    /**
     * The instance of {@link EasyLogger}
     */
    @Resource
    private EasyLogger easyLogger;

    @Resource
    private EasyEventService easyEventService;

    @GetMapping(path = {"/{code}"}, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<EasyEventLogData> getEventLogs(@PathVariable final String code) {
        LOG.debug("Retrieving the logs for event {}", code);
        EasyEventLogData eventData = easyLogger.getLogsForEvent(code);
        if (null == eventData) {
            LOG.debug("No logs found for event {}!", code);
            return ResponseEntity.notFound().build();
        }
        LOG.debug("Logs for event {}: {}", code, eventData);
        return ResponseEntity.ok(eventData);
    }

    @GetMapping(path = {"/latest/extension/{id}/repository/{repoCode}"}, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<EasyEventLogData> getLatestEventDetailsForExtension(@PathVariable final String repoCode, @PathVariable final String id) {
        LOG.debug("Retrieving the logs of latest event for extension [{}:{}]", repoCode, id);
        EasyEventLogData eventData = easyLogger.getLatestEventDetails(repoCode, id);
        if (null == eventData) {
            LOG.debug("No logs found of latest event for extension '{}' and repository '{}'!", id, repoCode);
            return ResponseEntity.notFound().build();
        }
        LOG.debug("logs of latest event for extension [{}:{}]: {}", id, repoCode, eventData);
        return ResponseEntity.ok(eventData);
    }

    @GetMapping(path = {"/node-status/extension/{id}/repository/{repoCode}"}, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<EasyLocalEventLogData>> getNodeStatusForExtension(@PathVariable final String repoCode, @PathVariable final String id) {
        LOG.debug("Retrieving per-node event status for extension [{}:{}]", repoCode, id);
        final List<EasyLocalEventLogData> nodeStatus = easyEventService.getLatestNodeStatusForExtension(repoCode, id);
        return ResponseEntity.ok(nodeStatus);
    }
}
