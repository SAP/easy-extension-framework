package de.hybris.platform.hac.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.administration.EasyAdministrationService;
import com.sap.cx.boosters.easy.core.enums.EasyEventType;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.exception.EasyProblemsException;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.security.EasyConsoleRoles;
import de.hybris.platform.hac.data.InstallerRequestWsDto;
import de.hybris.platform.hac.data.InstallerResponseWsDto;
import org.apache.commons.collections4.MapUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.annotation.Resource;
import jakarta.validation.ValidationException;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * The controller implementation responsible for processing an installer event.
 */
@RestController
@RequestMapping(value = "/easyhac/installer")
@Secured({EasyConsoleRoles.ADMIN, EasyConsoleRoles.EASY_ADMIN, EasyConsoleRoles.EASY_MANAGER})
public class EasyInstallerController {

    /**
     * The logger for {@link EasyInstallerController}
     */
    private static final Logger LOG = LoggerFactory.getLogger(EasyInstallerController.class);

    private static final Set<EasyEventType> EXTENSION_EVENT_TYPES = EnumSet.of(EasyEventType.INSTALL_EXTENSION, EasyEventType.REINSTALL_EXTENSION, EasyEventType.UNINSTALL_EXTENSION);

    /**
     * The instance of {@link EasyInstaller}
     */
    @Resource
    private EasyInstaller easyInstaller;

    /**
     * The instance of {@link EasyAdministrationService}
     */
    @Resource
    private EasyAdministrationService easyAdministrationService;

    /**
     * rest endpoint for SAP Commerce Administration Console (HAC) to process an installer event.
     *
     * @param requestData the installer request data provided in body
     * @return the result of repository update with event id (if available) and message to the user
     */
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
        } catch (EasyProblemsException exception) {
            LOG.warn("Event '{}' was refused: {}", requestData.getEventType(), exception.getMessage());
            responseData.setMessage(exception.getMessage());
            responseData.setProblems(exception.getProblems());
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
            case INSTALL_REPOSITORY -> "Install event for all easy extensions of the repository submitted.";
            case REINSTALL_REPOSITORY -> "Reload event for all easy extensions of the repository submitted.";
            case UNINSTALL_REPOSITORY -> "Uninstall event for all easy extensions of the repository submitted.";
        };
    }

    private void validateRequest(InstallerRequestWsDto requestData) {
        if (null == requestData.getEventType()) {
            throw new ValidationException("EventType is required");
        }
        if (null == requestData.getRepository()) {
            throw new ValidationException("Repository code is required");
        }

        if (EXTENSION_EVENT_TYPES.contains(requestData.getEventType()) && null == requestData.getExtension()) {
            throw new ValidationException("Extension id is required");
        }
    }

    private String getEventIdForRequest(InstallerRequestWsDto installerRequestData) throws EasyCoreException {
        return switch (installerRequestData.getEventType()) {
            case UPDATE_REPOSITORY -> easyInstaller.updateRepository(installerRequestData.getRepository(), installerRequestData.getRelease(), false);
            case INSTALL_EXTENSION ->
                    easyAdministrationService.installExtension(installerRequestData.getRepository(), installerRequestData.getExtension(), getInstallConfiguration(installerRequestData.getConfiguration()), installerRequestData.getKeptSettings());
            case REINSTALL_EXTENSION ->
                    easyInstaller.reinstall(installerRequestData.getRepository(), installerRequestData.getExtension(), true);
            case UNINSTALL_EXTENSION ->
                    easyAdministrationService.uninstallExtension(installerRequestData.getRepository(), installerRequestData.getExtension());
            case INSTALL_REPOSITORY ->
                    easyInstaller.installRepository(installerRequestData.getRepository(), getInstallConfigurations(installerRequestData.getConfiguration()), installerRequestData.getExcludedExtensions(), true);
            case REINSTALL_REPOSITORY -> easyInstaller.reinstallRepository(installerRequestData.getRepository(), true);
            case UNINSTALL_REPOSITORY -> easyInstaller.uninstallRepository(installerRequestData.getRepository(), true);
        };
    }

    /**
     * For all extensions of a repository, the configuration has one object for each extension id.
     */
    private static Map<String, Map<String, Object>> getInstallConfigurations(final String sConfiguration) throws EasyCoreException {
        final Map<String, Map<String, Object>> configurations = new LinkedHashMap<>();
        for (final Map.Entry<String, Object> entry : MapUtils.emptyIfNull(getInstallConfiguration(sConfiguration)).entrySet()) {
            if (!(entry.getValue() instanceof Map<?, ?> values)) {
                throw new EasyCoreException("The configuration of extension '" + entry.getKey() + "' must be an object.");
            }
            final Map<String, Object> configuration = new LinkedHashMap<>();
            values.forEach((key, value) -> configuration.put(key.toString(), value));
            configurations.put(entry.getKey(), configuration);
        }
        return configurations;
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
