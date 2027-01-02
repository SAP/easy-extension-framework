/*
 * Copyright (c) 2027 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.adminapi;

import com.sap.cx.boosters.easy.core.administration.EasyAdministrationService;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.data.EasyRepositoryOperationPlanData;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.event.log.EasyLocalEventLogData;
import com.sap.cx.boosters.easy.core.event.log.EasyTaskLogData;
import com.sap.cx.boosters.easy.core.event.logger.EasyLogger;
import com.sap.cx.boosters.easy.core.event.service.EasyEventService;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.installer.EasyInstaller;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.locking.ItemLockedForProcessingException;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.exceptions.ModelSavingException;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.interceptor.InterceptorException;
import jakarta.validation.ValidationException;
import org.apache.commons.configuration2.Configuration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.util.ReflectionUtils;
import org.springframework.web.bind.annotation.RequestMapping;

import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@UnitTest
class EasyAdminApiControllersTest {

    private static final String HIDDEN = "hidden-value";
    private static final String ADMIN = "ROLE_ADMINGROUP";
    private static final String READ = "SCOPE_easy_viewer";
    private static final String CHANGE = "SCOPE_easy_admin";

    private final Configuration configuration = mock(Configuration.class);
    private final EasyRepositoryService easyRepositoryService = mock(EasyRepositoryService.class);
    private final EasyExtensionService easyExtensionService = mock(EasyExtensionService.class);
    private final EasyAdministrationService easyAdministrationService = mock(EasyAdministrationService.class);
    private final EasyInstaller easyInstaller = mock(EasyInstaller.class);
    private final EasyEventService easyEventService = mock(EasyEventService.class);
    private final EasyLogger easyLogger = mock(EasyLogger.class);

    private MockMvc mockMvc;

    /**
     * All operations of the API. {@link #operations_areAllTested()} fails if one is missing.
     */
    static Stream<Arguments> operations() {
        return Stream.of(
                Arguments.of("GET", "/easy/repositories"),
                Arguments.of("GET", "/easy/repositories/repo"),
                Arguments.of("GET", "/easy/repositories/repo/releases"),
                Arguments.of("GET", "/easy/repositories/repo/plan?action=install"),
                Arguments.of("POST", "/easy/repositories/repo/update"),
                Arguments.of("POST", "/easy/repositories/repo/install"),
                Arguments.of("POST", "/easy/repositories/repo/reload"),
                Arguments.of("POST", "/easy/repositories/repo/uninstall"),
                Arguments.of("GET", "/easy/repositories/repo/extensions"),
                Arguments.of("GET", "/easy/repositories/repo/extensions/shop"),
                Arguments.of("GET", "/easy/repositories/repo/extensions/shop/events/latest"),
                Arguments.of("GET", "/easy/repositories/repo/extensions/shop/nodes"),
                Arguments.of("POST", "/easy/repositories/repo/extensions/shop/install"),
                Arguments.of("POST", "/easy/repositories/repo/extensions/shop/reload"),
                Arguments.of("POST", "/easy/repositories/repo/extensions/shop/uninstall"),
                Arguments.of("GET", "/easy/events/event"));
    }

    @BeforeEach
    void setUp() throws Exception {
        final ConfigurationService configurationService = mock(ConfigurationService.class);
        when(configurationService.getConfiguration()).thenReturn(configuration);
        when(configuration.getBoolean(AbstractEasyAdminApiController.ENABLED, false)).thenReturn(true);

        final EasyExtension extension = extension("shop");
        final EasyRepository repository = repository("repo", List.of(extension));
        when(easyRepositoryService.getRepositories()).thenReturn(List.of(repository));
        when(easyRepositoryService.getRepositoryForCode("repo")).thenReturn(repository);
        when(easyRepositoryService.getAvailableReleases("repo")).thenReturn(List.of("v2"));
        when(easyExtensionService.getExtensionByRepositoryCodeAndExtensionId("repo", "shop")).thenReturn(extension);
        when(easyLogger.getLogsForEvent("event")).thenReturn(new EasyEventLogData());
        when(easyLogger.getLatestEventDetails("repo", "shop")).thenReturn(new EasyEventLogData());
        when(easyAdministrationService.getPlan(any(), any(), any())).thenReturn(new EasyRepositoryOperationPlanData());
        when(easyAdministrationService.installExtension(any(), any(), any())).thenReturn("event");
        when(easyInstaller.updateRepository(any(), any(), anyBoolean())).thenReturn("event");
        when(easyInstaller.installRepository(any(), any(), any(), anyBoolean())).thenReturn("event");
        when(easyInstaller.reinstallRepository(any(), anyBoolean())).thenReturn("event");
        when(easyInstaller.uninstallRepository(any(), anyBoolean())).thenReturn("event");
        when(easyInstaller.reinstall(any(), any(), anyBoolean())).thenReturn("event");
        when(easyAdministrationService.uninstallExtension(any(), any())).thenReturn("event");

        final EasyEventLogSecrets secrets = new EasyEventLogSecrets();
        ReflectionTestUtils.setField(secrets, "easyRepositoryService", easyRepositoryService);
        ReflectionTestUtils.setField(secrets, "easyExtensionService", easyExtensionService);
        final Map<String, Object> beans = Map.of("configurationService", configurationService, "easyRepositoryService", easyRepositoryService,
                "easyExtensionService", easyExtensionService, "easyAdministrationService", easyAdministrationService, "easyInstaller", easyInstaller,
                "easyEventService", easyEventService, "easyLogger", easyLogger, "easyEventLogSecrets", secrets);
        final Object[] controllers = {new EasyRepositoryAdminApiController(), new EasyExtensionAdminApiController(), new EasyEventAdminApiController()};
        for (final Object controller : controllers) {
            beans.forEach((name, bean) -> {
                if (null != ReflectionUtils.findField(controller.getClass(), name)) {
                    ReflectionTestUtils.setField(controller, name, bean);
                }
            });
        }
        mockMvc = MockMvcBuilders.standaloneSetup(controllers).build();
        signIn(ADMIN, CHANGE);
    }

    @AfterEach
    void signOut() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void operations_areAllTested() {
        final long methods = Stream.of(EasyRepositoryAdminApiController.class, EasyExtensionAdminApiController.class, EasyEventAdminApiController.class)
                .flatMap(controller -> Arrays.stream(controller.getDeclaredMethods()))
                .filter(method -> AnnotatedElementUtils.hasAnnotation(method, RequestMapping.class)).count();

        assertEquals(methods, operations().count());
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("operations")
    void operation_withoutAuthentication_isRefused(final String method, final String path) throws Exception {
        SecurityContextHolder.clearContext();
        assertRefused(method, path);
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("operations")
    void operation_ofAdministratorWithoutScope_isRefused(final String method, final String path) throws Exception {
        signIn(ADMIN, "SCOPE_extended", "ROLE_HAC_CONSOLE_EASY_ADMIN");
        assertRefused(method, path);
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("operations")
    void operation_withScopeButNoAdministrator_isRefused(final String method, final String path) throws Exception {
        signIn(READ, CHANGE, "ROLE_EMPLOYEEGROUP");
        assertRefused(method, path);
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("operations")
    void operation_ifSwitchedOff_isRefused(final String method, final String path) throws Exception {
        when(configuration.getBoolean(AbstractEasyAdminApiController.ENABLED, false)).thenReturn(false);
        assertRefused(method, path);
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("operations")
    void operation_withTheScopeToRead_onlyReads(final String method, final String path) throws Exception {
        signIn(ADMIN, READ);
        if ("GET".equals(method)) {
            call(method, path, null).andExpect(status().isOk());
        } else {
            assertRefused(method, path);
        }
    }

    @ParameterizedTest(name = "{0} {1}")
    @MethodSource("operations")
    void operation_withTheScopeToChange_isAllowed(final String method, final String path) throws Exception {
        if ("GET".equals(method)) {
            call(method, path, null).andExpect(status().isOk());
        } else {
            call(method, path, null).andExpect(status().isAccepted()).andExpect(header().string("Location", "/easy/events/event"))
                    .andExpect(jsonPath("$.eventId").value("event")).andExpect(jsonPath("$.status").value("RUNNING"));
        }
    }

    @Test
    void actions_useTheServicesOfTheConsole() throws Exception {
        call("POST", "/easy/repositories/repo/update", "{\"release\": \"v2612.0.0.2\"}").andExpect(status().isAccepted());
        call("POST", "/easy/repositories/repo/install", "{\"exclude\": [\"demo\"], \"configurations\": {\"shop\": {\"site\": \"a\"}}}").andExpect(status().isAccepted());
        call("POST", "/easy/repositories/repo/reload", null).andExpect(status().isAccepted());
        call("POST", "/easy/repositories/repo/uninstall", null).andExpect(status().isAccepted());
        call("POST", "/easy/repositories/repo/extensions/shop/install", "{\"configuration\": {\"site\": \"a\"}}").andExpect(status().isAccepted());
        call("POST", "/easy/repositories/repo/extensions/shop/reload", null).andExpect(status().isAccepted());
        call("POST", "/easy/repositories/repo/extensions/shop/uninstall", null).andExpect(status().isAccepted());

        verify(easyInstaller).updateRepository("repo", "v2612.0.0.2", true);
        verify(easyInstaller).installRepository("repo", Map.of("shop", Map.of("site", "a")), Set.of("demo"), true);
        verify(easyInstaller).reinstallRepository("repo", true);
        verify(easyInstaller).uninstallRepository("repo", true);
        verify(easyAdministrationService).installExtension("repo", "shop", Map.of("site", "a"));
        verify(easyInstaller).reinstall("repo", "shop", true);
        verify(easyAdministrationService).uninstallExtension("repo", "shop");
    }

    @ParameterizedTest
    @CsvSource({"install, INSTALL_REPOSITORY", "reload, REINSTALL_REPOSITORY", "uninstall, UNINSTALL_REPOSITORY"})
    void getPlan_passesTheAction(final String action, final EasyEventTypeEnum type) throws Exception {
        call("GET", "/easy/repositories/repo/plan?exclude=a,b&action=" + action, null).andExpect(status().isOk());

        verify(easyAdministrationService).getPlan("repo", type, Set.of("a", "b"));
    }

    @Test
    void getRepository_hasNoLoginAndSecret() throws Exception {
        call("GET", "/easy/repositories/repo", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("repo"))
                .andExpect(jsonPath("$.url").value("https://host/repo.git"))
                .andExpect(jsonPath("$.extensionCount").value(1))
                .andExpect(jsonPath("$.login").doesNotExist())
                .andExpect(content().string(not(containsString(HIDDEN))));
        call("GET", "/easy/repositories", null).andExpect(status().isOk()).andExpect(content().string(not(containsString(HIDDEN))));
    }

    @Test
    void getExtension_namesSecretSettingsWithoutTheirValues() throws Exception {
        call("GET", "/easy/repositories/repo/extensions/shop", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.configuration.site").value("electronics"))
                .andExpect(jsonPath("$.hiddenSettings[0]").value("apiKey"))
                .andExpect(content().string(not(containsString(HIDDEN))));
        call("GET", "/easy/repositories/repo/extensions", null).andExpect(status().isOk()).andExpect(content().string(not(containsString(HIDDEN))));
    }

    @ParameterizedTest
    @CsvSource({"/easy/events/event", "/easy/repositories/repo/extensions/shop/events/latest"})
    void getEvent_hasNoSecretsInItsLogs(final String path) throws Exception {
        final EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        when(repository.getSecret()).thenReturn("git-hidden");
        when(easyRepositoryService.getRepositoryByCode("repo")).thenReturn(repository);
        final EasyEventLogData event = event("shop", "No access to https://me:" + HIDDEN + "@host/repo.git", "Key " + HIDDEN + " and git-hidden", "Done");
        when(easyLogger.getLogsForEvent("event")).thenReturn(event);
        when(easyLogger.getLatestEventDetails("repo", "shop")).thenReturn(event);

        call("GET", path, null).andExpect(status().isOk())
                .andExpect(content().string(containsString("Done")))
                .andExpect(content().string(containsString("Key *** and ***")))
                .andExpect(content().string(not(containsString(HIDDEN))))
                .andExpect(content().string(not(containsString("git-hidden"))));
    }

    @Test
    void getEvent_forAllExtensions_hasNoSecretsOfAnyExtension() throws Exception {
        when(easyLogger.getLogsForEvent("event")).thenReturn(event(null, "Key " + HIDDEN));

        call("GET", "/easy/events/event", null).andExpect(status().isOk()).andExpect(content().string(not(containsString(HIDDEN))));
    }

    @Test
    void getLatestEvent_withoutAnEvent_isNotFound() throws Exception {
        when(easyLogger.getLatestEventDetails("repo", "shop")).thenReturn(null);

        assertError(call("GET", "/easy/repositories/repo/extensions/shop/events/latest", null), 404, "NotFoundError", "Extension 'shop' has no event yet.");
    }

    @Test
    void lists_haveSortedPages() throws Exception {
        final List<EasyExtension> extensions = IntStream.of(3, 1, 5, 2, 4).mapToObj(number -> extension("x" + number)).toList();
        when(easyRepositoryService.getRepositoryForCode("repo")).thenReturn(repository("repo", extensions));

        final String list = "/easy/repositories/repo/extensions?pageSize=2&page=";
        call("GET", list + 1, null).andExpect(status().isOk())
                .andExpect(jsonPath("$.extensions[0].id").value("x3")).andExpect(jsonPath("$.extensions[1].id").value("x4"))
                .andExpect(jsonPath("$.pagination.page").value(1)).andExpect(jsonPath("$.pagination.pageSize").value(2))
                .andExpect(jsonPath("$.pagination.totalResults").value(5)).andExpect(jsonPath("$.pagination.totalPages").value(3));
        call("GET", list + 2, null).andExpect(jsonPath("$.extensions", hasSize(1)));
        call("GET", list + Integer.MAX_VALUE, null).andExpect(status().isOk()).andExpect(jsonPath("$.extensions", hasSize(0)));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', nullValues = "-", value = {
            "GET | /easy/repositories?page=-1 | -",
            "GET | /easy/repositories?pageSize=0 | -",
            "GET | /easy/repositories/repo/extensions?pageSize=101 | -",
            "GET | /easy/repositories?page=x | -",
            "GET | /easy/repositories/repo/plan | -",
            "GET | /easy/repositories/repo/plan?action=delete | -",
            "GET | /easy/repositories/repo%0Aother | -",
            "GET | /easy/repositories/repo/plan?action=install&exclude=a%0Ab | -",
            "POST | /easy/repositories/repo/update | {\"release\": \"--upload-pack=x\"}",
            "POST | /easy/repositories/repo/update | {\"release\": \"../main\"}",
            "POST | /easy/repositories/repo/update | {\"release\": \"\"}",
            "POST | /easy/repositories/repo/update | {\"tag\": \"hidden-value\"}",
            "POST | /easy/repositories/repo/update | {\"release\": hidden-value}",
            "POST | /easy/repositories/repo/install | {\"configurations\": {\"shop\": null}}",
            "POST | /easy/repositories/repo/install | {\"configurations\": {\"shop\": \"hidden-value\"}}",
            "POST | /easy/repositories/repo/install | {\"exclude\": [\"\"]}",
            "POST | /easy/repositories/repo/extensions/shop/install | {\"configuration\": \"hidden-value\"}",
            "POST | /easy/repositories/repo/extensions/shop/install | {\"settings\": {\"apiKey\": \"hidden-value\"}}"
    })
    void wrongInput_isRefusedWithoutItsValue(final String method, final String path, final String body) throws Exception {
        call(method, URI.create(path), body).andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors[0].type").value("BadRequestError"))
                .andExpect(jsonPath("$.errors[0].message").isNotEmpty()).andExpect(content().string(not(containsString(HIDDEN))));
        verifyNoInteractions(easyInstaller, easyAdministrationService);
    }

    @Test
    void otherContentType_isRefused() throws Exception {
        final ResultActions result = mockMvc.perform(request(HttpMethod.POST, "/easy/repositories/repo/extensions/shop/install")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED).content("configuration=x"));

        assertError(result, 415, "UnsupportedMediaTypeError", "The body must have the content type 'application/json'.");
        verifyNoInteractions(easyAdministrationService);
    }

    static Stream<Arguments> failures() {
        return Stream.of(
                Arguments.of(new UnknownIdentifierException("No repository"), 404, "NotFoundError", "No repository"),
                Arguments.of(new ModelSavingException("x", new InterceptorException("No release 'v9'")), 422, "ValidationError", "No release 'v9'"),
                Arguments.of(new EasyCoreException("Not allowed"), 422, "ValidationError", "Not allowed"),
                Arguments.of(new EasyCoreException("No access to https://me:" + HIDDEN + "@host/repo.git"), 422, "ValidationError", "No access to https://host/repo.git"),
                Arguments.of(new ValidationException("Needs c"), 422, "ValidationError", "Needs c"),
                Arguments.of(new ModelSavingException(HIDDEN), 500, "SystemError", "An unexpected error has occurred. The reason is in the log of the server."),
                Arguments.of(new IllegalStateException(HIDDEN), 500, "SystemError", "An unexpected error has occurred. The reason is in the log of the server."));
    }

    @ParameterizedTest(name = "{1} {2}")
    @MethodSource("failures")
    void failures_haveOneFormat(final Exception failure, final int status, final String type, final String message) throws Exception {
        when(easyInstaller.updateRepository(eq("repo"), any(), eq(true))).thenThrow(failure);

        assertError(call("POST", "/easy/repositories/repo/update", null), status, type, message);
    }

    @Test
    void runningEvent_isAConflict() throws Exception {
        when(easyAdministrationService.uninstallExtension("repo", "shop")).thenThrow(new ItemLockedForProcessingException("An event is running"));

        assertError(call("POST", "/easy/repositories/repo/extensions/shop/uninstall", null), 409, "ConflictError", "An event is running");
    }

    private void assertRefused(final String method, final String path) throws Exception {
        call(method, path, null).andExpect(status().isForbidden()).andExpect(jsonPath("$.errors[0].type").value("ForbiddenError"));
        verifyNoInteractions(easyRepositoryService, easyExtensionService, easyAdministrationService, easyInstaller, easyEventService, easyLogger);
    }

    private static void assertError(final ResultActions result, final int status, final String type, final String message) throws Exception {
        result.andExpect(status().is(status)).andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.errors", hasSize(1)))
                .andExpect(jsonPath("$.errors[0].type").value(type)).andExpect(jsonPath("$.errors[0].message").value(message));
    }

    private ResultActions call(final String method, final String path, final String body) throws Exception {
        return this.call(method, URI.create(path), body);
    }

    private ResultActions call(final String method, final URI path, final String body) throws Exception {
        final MockHttpServletRequestBuilder request = request(HttpMethod.valueOf(method), path);
        return mockMvc.perform(null == body ? request : request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static void signIn(final String... authorities) {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("client", null, authorities));
    }

    private static EasyRepository repository(final String code, final List<EasyExtension> extensions) {
        final EasyRepository repository = new EasyRepository();
        repository.setCode(code);
        repository.setUrl("https://me:" + HIDDEN + "@host/repo.git");
        repository.setLogin(HIDDEN);
        repository.setExtensions(extensions);
        return repository;
    }

    private static EasyExtension extension(final String id) {
        final EasyExtension extension = new EasyExtension();
        extension.setId(id);
        extension.setConfigurationSchema(Map.of("properties", Map.of("apiKey", Map.of("type", "string", "default", HIDDEN))));
        extension.setConfiguration(Map.of("site", "electronics", "apiKey", HIDDEN));
        return extension;
    }

    private static EasyEventLogData event(final String extensionId, final String... lines) {
        final EasyTaskLogData task = new EasyTaskLogData();
        task.setLogs(List.of(lines));
        final EasyLocalEventLogData node = new EasyLocalEventLogData();
        node.setLogs(Map.of(EasyExtensionTaskType.values()[0], task));
        final EasyEventLogData event = new EasyEventLogData();
        event.setEventId("event");
        event.setRepository("repo");
        event.setExtensionId(extensionId);
        event.setClusterLogData(Map.of("0", List.of(node)));
        return event;
    }
}
