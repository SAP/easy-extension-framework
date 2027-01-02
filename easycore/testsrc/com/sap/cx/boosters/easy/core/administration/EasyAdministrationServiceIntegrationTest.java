package com.sap.cx.boosters.easy.core.administration;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.data.EasyExtensionOperationPlanData;
import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionDependencyType;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.exception.EasyProblemsException;
import com.sap.cx.boosters.easy.core.extension.EasyExtensionService;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.ClasspathImpExResource;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.user.UserService;
import de.hybris.platform.testframework.Transactional;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What the administration console asks before an action, with the real beans and the database.
 */
@IntegrationTest
@Transactional
class EasyAdministrationServiceIntegrationTest extends ServicelayerJUnit5BaseTest {

    private static final String IMPEX_SETUP = "/easycore/test/extension/service/easyextensionservice-integration-test.impex";
    private static final String IMPEX_CLEANUP = "/easycore/test/extension/service/easyextensionservice-integration-test-cleanup.impex";
    private static final String REPOSITORY = "it-ext-svc-repo";
    private static final String EXTENSION = "it-demo";

    @Resource
    private EasyAdministrationService easyAdministrationService;

    @Resource
    private EasyExtensionService easyExtensionService;

    @Resource
    private EasyRepositoryService easyRepositoryService;

    @Resource
    private ImportService importService;

    @Resource
    private ModelService modelService;

    @Resource
    private UserService userService;

    @BeforeEach
    void setUp() {
        importService.importData(new ClasspathImpExResource(IMPEX_SETUP, "utf-8"));
    }

    @AfterEach
    void tearDown() {
        importService.importData(new ClasspathImpExResource(IMPEX_CLEANUP, "utf-8"));
    }

    @Test
    void uninstallation_isPossibleWithoutDependents() {
        final EasyExtensionOperationPlanData plan = easyAdministrationService.getExtensionPlan(REPOSITORY, EXTENSION, EasyEventTypeEnum.UNINSTALL_EXTENSION);

        assertEquals(List.of(), plan.getProblems());
        assertEquals(List.of(), plan.getDependents());
        assertTrue(plan.getNodes() >= 1);
        assertNull(plan.getUninstallScripts(), "this node does not have the files of the extension");
    }

    @Test
    void uninstallation_isRefusedAtOnceWhileAnotherExtensionRequiresIt() {
        this.installDependent();

        final EasyExtensionOperationPlanData plan = easyAdministrationService.getExtensionPlan(REPOSITORY, EXTENSION, EasyEventTypeEnum.UNINSTALL_EXTENSION);
        assertEquals(List.of("it-dependent"), plan.getDependents().stream().map(dependent -> dependent.getId()).toList());
        assertEquals("1.0.1", plan.getDependents().getFirst().getInstalledVersion());
        assertEquals(1, plan.getProblems().size());

        final EasyProblemsException refused = assertThrows(EasyProblemsException.class, () -> easyAdministrationService.uninstallExtension(REPOSITORY, EXTENSION));
        assertEquals(plan.getProblems(), refused.getProblems());
        final EasyExtensionModel extension = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(REPOSITORY, EXTENSION);
        modelService.refresh(extension);
        assertTrue(extension.getEvents().isEmpty(), "no event was started");
    }

    @Test
    void reload_namesTheExtensionsThatAreReloadedToo() {
        this.installDependent();

        final EasyExtensionOperationPlanData plan = easyAdministrationService.getExtensionPlan(REPOSITORY, EXTENSION, EasyEventTypeEnum.REINSTALL_EXTENSION);

        assertEquals(List.of("it-dependent"), plan.getDependents().stream().map(dependent -> dependent.getId()).toList());
        assertEquals(List.of(), plan.getProblems());
    }

    @Test
    void extensionThatIsNotInstalled_hasNothingToUninstallOrReload() {
        final EasyExtensionModel extension = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(REPOSITORY, EXTENSION);
        extension.setInstalled(Boolean.FALSE);
        modelService.save(extension);

        for (final EasyEventTypeEnum type : List.of(EasyEventTypeEnum.UNINSTALL_EXTENSION, EasyEventTypeEnum.REINSTALL_EXTENSION)) {
            assertEquals(List.of("Extension 'it-demo' is not installed."), easyAdministrationService.getExtensionPlan(REPOSITORY, EXTENSION, type).getProblems());
        }
    }

    @Test
    void repository_tellsThatItsLastUpdateHasFailed() {
        assertNull(this.readRepository().getLastUpdateStatus());

        final EasyEventModel event = modelService.create(EasyEventModel.class);
        event.setCode("it-failed-update");
        event.setType(EasyEventTypeEnum.UPDATE_REPOSITORY);
        event.setStart(new Date());
        event.setUser(userService.getCurrentUser());
        event.setRepository(easyRepositoryService.getRepositoryByCode(REPOSITORY));
        modelService.save(event);
        final EasyLocalEventModel localEvent = modelService.create(EasyLocalEventModel.class);
        localEvent.setCode("it-failed-update-0");
        localEvent.setGlobalEvent(event);
        localEvent.setLogs("{\"UPDATEREPOSITORY\": {\"status\": \"FAILED\"}}");
        localEvent.setStart(new Date());
        modelService.save(localEvent);
        modelService.refresh(event);
        modelService.refresh(event.getRepository());

        final EasyRepository repository = this.readRepository();
        assertEquals("FAILED", repository.getLastUpdateStatus());
        assertEquals("it-failed-update", repository.getLastUpdateEventId());
    }

    @Test
    void extension_hasItsStoredSettings() {
        final EasyExtension extension = easyExtensionService.getExtensionByRepositoryCodeAndExtensionId(REPOSITORY, EXTENSION);

        assertEquals("existingValue", extension.getConfiguration().get("existingKey"));
    }

    private EasyRepository readRepository() {
        return easyRepositoryService.getRepositories().stream().filter(repository -> REPOSITORY.equals(repository.getCode())).findFirst().orElseThrow();
    }

    private void installDependent() {
        final EasyExtensionModel dependent = modelService.create(EasyExtensionModel.class);
        dependent.setId("it-dependent");
        dependent.setName("IT Dependent");
        dependent.setRepository(easyRepositoryService.getRepositoryByCode(REPOSITORY));
        dependent.setInit("Init.groovy");
        dependent.setInstalled(Boolean.TRUE);
        dependent.setVersion(Map.of(ExtensionVersionType.INSTALLED, "1.0.1", ExtensionVersionType.AVAILABLE, "1.0.1"));
        dependent.setRequires(Map.of(ExtensionDependencyType.EASY, Set.of(EXTENSION)));
        modelService.save(dependent);
    }
}
