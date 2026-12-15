package de.hybris.platform.hac.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.enums.EasyEventType;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import de.hybris.platform.hac.data.InstallerRequestWsDto;
import de.hybris.platform.hac.data.InstallerResponseWsDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.annotation.Resource;
import jakarta.validation.ValidationException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The controller implementation responsible for processing an installer event.
 */
@RestController
@RequestMapping(value = "/easyhac/installer")
@PreAuthorize("hasAnyRole('ROLE_HAC_CONSOLE_EASY_MANAGER', 'ROLE_ADMINGROUP')")
public class EasyInstallerController {

    /**
     * The logger for {@link EasyInstallerController}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyInstallerController.class);

    /**
     * The instance of {@link EasyInstaller}
     */
    @Resource
    private EasyInstaller easyInstaller;

    /**
     * rest endpoint for SAP Commerce Administration Console (HAC) to process an installer event.
     *
     * @param requestData the installer request data provided in body
     * @return the result of repository update with event id (if available) and message to the user
     */
    @PreAuthorize("hasAnyRole('ROLE_HAC_CONSOLE_EASY_MANAGER', 'ROLE_ADMINGROUP')")
    @PostMapping(value = "/process", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<InstallerResponseWsDto> process(@RequestBody final InstallerRequestWsDto requestData) {
        LOG.debug("Processing requestData: {}", requestData);
        InstallerResponseWsDto responseData = new InstallerResponseWsDto();
        try {
            this.validateRequest(requestData);
            responseData.setEventId(this.getEventIdForRequest(requestData));
            responseData.setMessage(this.getSuccessMessageForEventType(requestData.getEventType()));
            LOG.debug("Processed requestData: {} with response: {}", requestData, responseData);
            return ResponseEntity.ok(responseData);
        } catch (EasyCoreException exception) {
            LOG.error("Error occurred while processing the event '{}'!", requestData.getEventType(),
                exception);
            responseData.setEventId(exception.getEventId());
            responseData.setMessage(exception.getMessage());
            return ResponseEntity.internalServerError().body(responseData);
        } catch (ValidationException exception) {
            LOG.error("Validation failed for event '{}'!", requestData.getEventType(), exception);
            responseData.setMessage(exception.getMessage());
            return ResponseEntity.internalServerError().body(responseData);
        } catch (Exception exception) {
            LOG.error("Error occurred while processing the event '{}'!", requestData.getEventType(), exception);
            responseData.setMessage(exception.getMessage());
            return ResponseEntity.internalServerError().body(responseData);
        }
    }

    private String getSuccessMessageForEventType(final EasyEventType eventType) {
        return switch (eventType) {
            case UPDATE_REPOSITORY -> "Repository updated from remote successfully.";
            case INSTALL_EXTENSION -> "Install event for easy extension submitted.";
            case REINSTALL_EXTENSION -> "Reload event for easy extension submitted.";
            case UNINSTALL_EXTENSION -> "Uninstall event for easy extension submitted.";
        };
    }

    private void validateRequest(InstallerRequestWsDto requestData) {
        if (null == requestData.getEventType()) {
            throw new ValidationException("EventType is required");
        }
        if (null == requestData.getRepository()) {
            throw new ValidationException("Repository code is required");
        }

        if (EasyEventType.UPDATE_REPOSITORY != requestData.getEventType() && null == requestData.getExtension()) {
            throw new ValidationException("Extension id is required");
        }
    }

    private String getEventIdForRequest(InstallerRequestWsDto installerRequestData) throws EasyCoreException {
        return switch (installerRequestData.getEventType()) {
            case UPDATE_REPOSITORY -> easyInstaller.updateRepository(installerRequestData.getRepository(), installerRequestData.getRelease(), false);
            case INSTALL_EXTENSION ->
                    easyInstaller.install(installerRequestData.getRepository(), installerRequestData.getExtension(), getInstallConfiguration(installerRequestData.getConfiguration()), true);
            case REINSTALL_EXTENSION ->
                    easyInstaller.reinstall(installerRequestData.getRepository(), installerRequestData.getExtension(), true);
            case UNINSTALL_EXTENSION ->
                    easyInstaller.uninstall(installerRequestData.getRepository(), installerRequestData.getExtension(), true);
        };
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
}
