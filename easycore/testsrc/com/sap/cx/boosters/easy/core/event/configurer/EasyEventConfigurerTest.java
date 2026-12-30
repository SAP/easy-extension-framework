package com.sap.cx.boosters.easy.core.event.configurer;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.event.configurer.impl.DefaultEasyEventConfigurer;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.cluster.PingBroadcastHandler;
import de.hybris.platform.core.model.user.EmployeeModel;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.keygenerator.KeyGenerator;
import de.hybris.platform.servicelayer.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.Mockito.*;

@UnitTest
@ExtendWith(MockitoExtension.class)
class EasyEventConfigurerTest {

    private boolean initializing;

    @InjectMocks
    private DefaultEasyEventConfigurer easyEventConfigurer = new DefaultEasyEventConfigurer() {
        @Override
        protected boolean isInitializing() {
            return initializing;
        }
    };

    @Mock
    private ClusterService clusterService;

    @Mock
    private UserService userService;

    @Mock
    private KeyGenerator easyEventIdGenerator;

    @Mock
    private EasyRepositoryModel repository;

    @Mock
    private EasyExtensionModel extension;

    @Mock
    private EmployeeModel user;

    @BeforeEach
    void setUp() {
        easyEventConfigurer.setMasterNodeGroup("backgroundProcessing");
    }

    // -----------------------------------------------------------------------
    // Validation guards – parameterized over the three null-argument branches
    // -----------------------------------------------------------------------

    static Stream<Arguments> invalidEventCases() {
        EasyEventModel noType       = mock(EasyEventModel.class); // getType()       == null
        EasyEventModel noRepository = mock(EasyEventModel.class); // getRepository() == null
        doReturn(EasyEventTypeEnum.UPDATE_REPOSITORY).when(noRepository).getType();
        // noType: getType() returns null by default (Mockito default for Object)
        return Stream.of(
                arguments("null event",              null),
                arguments("event without type",      noType),
                arguments("event without repository", noRepository)
        );
    }

    @ParameterizedTest(name = "configure({0}) throws IllegalArgumentException")
    @MethodSource("invalidEventCases")
    void configure_invalidInput_throwsIllegalArgumentException(String description, EasyEventModel event) {
        assertThrows(IllegalArgumentException.class, () -> easyEventConfigurer.configure(event));
    }

    // -----------------------------------------------------------------------
    // UPDATE_REPOSITORY – local vs. clustered
    // -----------------------------------------------------------------------

    static Stream<Arguments> updateRepositoryClusterCases() {
        return Stream.of(
                arguments("local",       false, "0",  EasyCoreConstants.LOCAL,      -1),
                arguments("cluster(4)",  true,  "3",  "backgroundProcessing",        4)
        );
    }

    @ParameterizedTest(name = "configureForUpdateRepository [{0}]")
    @MethodSource("updateRepositoryClusterCases")
    void configureForUpdateRepository(
            String description,
            boolean clusteringEnabled,
            String expectedNodeId,
            String expectedNodeType,
            int expectedClusterSize) {

        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn(EasyEventTypeEnum.UPDATE_REPOSITORY).when(event).getType();
        doReturn(user).when(userService).getCurrentUser();
        doReturn(clusteringEnabled).when(clusterService).isClusteringEnabled();
        doReturn("0000001").when(easyEventIdGenerator).generate();

        if (clusteringEnabled) {
            PingBroadcastHandler mockHandler = mock(PingBroadcastHandler.class);
            doReturn(List.of(
                    mock(PingBroadcastHandler.NodeInfo.class),
                    mock(PingBroadcastHandler.NodeInfo.class),
                    mock(PingBroadcastHandler.NodeInfo.class),
                    mock(PingBroadcastHandler.NodeInfo.class)
            )).when(mockHandler).getNodes();

            try (MockedStatic<PingBroadcastHandler> staticMock = mockStatic(PingBroadcastHandler.class)) {
                staticMock.when(PingBroadcastHandler::getInstance).thenReturn(mockHandler);
                easyEventConfigurer.configure(event);
            }
        } else {
            easyEventConfigurer.configure(event);
        }

        verify(event, atMostOnce()).setCode("0000001");
        verify(event, atMostOnce()).setMasterNodeId(expectedNodeId);
        verify(event, atMostOnce()).setMasterNodeType(expectedNodeType);
        verify(event, atMostOnce()).setStart(any(Date.class));
        verify(event, atMostOnce()).setUser(user);
        if (expectedClusterSize > 0) {
            verify(event, atMostOnce()).setClusterSizeOnEventCreation(expectedClusterSize);
        }
    }

    // -----------------------------------------------------------------------
    // Extension event types (INSTALL / REINSTALL / UNINSTALL) × local / clustered
    // -----------------------------------------------------------------------

    /**
     * For INSTALL: revision and version come from AVAILABLE key.
     * For REINSTALL / UNINSTALL: revision and version come from INSTALLED key.
     */
    static Stream<Arguments> extensionEventCases() {
        return Stream.of(
                // (description, eventType, clustered, revisionKey, expectedRevision, expectedVersion)
                arguments("INSTALL local",        EasyEventTypeEnum.INSTALL_EXTENSION,   false, ExtensionVersionType.AVAILABLE, "rev-avail", "0.0.2"),
                arguments("INSTALL cluster(4)",   EasyEventTypeEnum.INSTALL_EXTENSION,   true,  ExtensionVersionType.AVAILABLE, "rev-avail", "0.0.2"),
                arguments("REINSTALL local",      EasyEventTypeEnum.REINSTALL_EXTENSION, false, ExtensionVersionType.INSTALLED, "rev-inst",  "0.0.1"),
                arguments("REINSTALL cluster(4)", EasyEventTypeEnum.REINSTALL_EXTENSION, true,  ExtensionVersionType.INSTALLED, "rev-inst",  "0.0.1"),
                arguments("UNINSTALL local",      EasyEventTypeEnum.UNINSTALL_EXTENSION, false, ExtensionVersionType.INSTALLED, "rev-inst",  "0.0.1"),
                arguments("UNINSTALL cluster(4)", EasyEventTypeEnum.UNINSTALL_EXTENSION, true,  ExtensionVersionType.INSTALLED, "rev-inst",  "0.0.1")
        );
    }

    @ParameterizedTest(name = "configureForExtensionEvent [{0}]")
    @MethodSource("extensionEventCases")
    void configureForExtensionEvent(
            String description,
            EasyEventTypeEnum eventType,
            boolean clusteringEnabled,
            ExtensionVersionType versionKey,
            String expectedRevision,
            String expectedVersion) {

        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn(extension).when(event).getExtension();
        doReturn(eventType).when(event).getType();

        doReturn(Map.of(versionKey, expectedRevision)).when(extension).getRevision();
        doReturn(Map.of(versionKey, expectedVersion)).when(extension).getVersion();

        doReturn(user).when(userService).getCurrentUser();
        doReturn(clusteringEnabled).when(clusterService).isClusteringEnabled();
        doReturn("0000001").when(easyEventIdGenerator).generate();

        if (clusteringEnabled) {
            PingBroadcastHandler mockHandler = mock(PingBroadcastHandler.class);
            doReturn(List.of(
                    mock(PingBroadcastHandler.NodeInfo.class),
                    mock(PingBroadcastHandler.NodeInfo.class),
                    mock(PingBroadcastHandler.NodeInfo.class),
                    mock(PingBroadcastHandler.NodeInfo.class)
            )).when(mockHandler).getNodes();

            try (MockedStatic<PingBroadcastHandler> staticMock = mockStatic(PingBroadcastHandler.class)) {
                staticMock.when(PingBroadcastHandler::getInstance).thenReturn(mockHandler);
                easyEventConfigurer.configure(event);
            }
        } else {
            easyEventConfigurer.configure(event);
        }

        verify(event, atMostOnce()).setCode("0000001");
        verify(event, atMostOnce()).setStart(any(Date.class));
        verify(event, atMostOnce()).setUser(user);
        verify(event, atMostOnce()).setRepositoryRevision(expectedRevision);
        verify(event, atMostOnce()).setExtensionVersion(expectedVersion);

        if (clusteringEnabled) {
            verify(event, atMostOnce()).setMasterNodeId("3");
            verify(event, atMostOnce()).setMasterNodeType("backgroundProcessing");
            verify(event, atMostOnce()).setClusterSizeOnEventCreation(4);
        } else {
            verify(event, atMostOnce()).setMasterNodeId("0");
            verify(event, atMostOnce()).setMasterNodeType(EasyCoreConstants.LOCAL);
        }
    }

    @Test
    void configureDuringInitialization_expectsNoOtherNode() {
        initializing = true;
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn(EasyEventTypeEnum.UPDATE_REPOSITORY).when(event).getType();
        doReturn(true).when(clusterService).isClusteringEnabled();
        doReturn("0000001").when(easyEventIdGenerator).generate();

        easyEventConfigurer.configure(event);

        verify(event, never()).setClusterSizeOnEventCreation(any());
    }

    // -----------------------------------------------------------------------
    // The phase that the extension loses when it is uninstalled
    // -----------------------------------------------------------------------

    @ParameterizedTest(name = "phase [{0}] → {1}")
    @CsvSource({"flip,flip", "flop,flop", ",rev-inst"})
    void configureForUninstall_keepsInstalledPhase(String currentPhase, String expectedPhase) {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn(extension).when(event).getExtension();
        doReturn(EasyEventTypeEnum.UNINSTALL_EXTENSION).when(event).getType();
        doReturn(currentPhase).when(extension).getCurrentPhase();
        doReturn(Map.of(ExtensionVersionType.INSTALLED, "rev-inst")).when(extension).getRevision();
        doReturn(Map.of(ExtensionVersionType.INSTALLED, "0.0.1")).when(extension).getVersion();
        doReturn("0000001").when(easyEventIdGenerator).generate();

        easyEventConfigurer.configure(event);

        verify(event).setInstalledPhase(expectedPhase);
    }

    @ParameterizedTest(name = "phase [{0}]")
    @CsvSource({"flip", "flop", ","})
    void configureForInstall_keepsPhaseOfOldVersion(String currentPhase) {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn(extension).when(event).getExtension();
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(event).getType();
        doReturn(currentPhase).when(extension).getCurrentPhase();
        doReturn(Map.of(ExtensionVersionType.AVAILABLE, "rev-avail")).when(extension).getRevision();
        doReturn(Map.of(ExtensionVersionType.AVAILABLE, "0.0.2")).when(extension).getVersion();
        doReturn("0000001").when(easyEventIdGenerator).generate();

        easyEventConfigurer.configure(event);

        verify(event).setInstalledPhase(currentPhase);
    }
}
