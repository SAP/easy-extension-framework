package com.sap.cx.boosters.easy.core.event.configurer;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.configurer.impl.DefaultEasyLocalEventConfigurer;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class EasyLocalEventConfigurerTest {

    @InjectMocks
    private EasyLocalEventConfigurer easyLocalEventConfigurer;

    @Mock
    private UserModel user;

    @Mock
    private ClusterService clusterService;

    @Before
    public void setUp() throws Exception {
        easyLocalEventConfigurer = new DefaultEasyLocalEventConfigurer();
        ((DefaultEasyLocalEventConfigurer) easyLocalEventConfigurer).setMasterNodeGroup("backgroundProcessing");
        openMocks(this).close();

        doReturn("testUser").when(user).getUid();
    }

    @Test(expected = IllegalArgumentException.class)
    public void configureNullEvent() {
        easyLocalEventConfigurer.configure(null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void configureNullEventLocalEventHasNoGlobalEvent() {
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        easyLocalEventConfigurer.configure(localEvent);
    }

    @Test(expected = IllegalArgumentException.class)
    public void configureGlobalEventHasNoMasterNodeAssigned() {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setGlobalEvent(globalEvent);
        easyLocalEventConfigurer.configure(localEvent);
    }

    @Test(expected = IllegalArgumentException.class)
    public void configureGlobalEventHasNoEventTypeAssigned() {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setGlobalEvent(globalEvent);
        doReturn("backgroundProcessing").when(globalEvent).getMasterNodeType();
        easyLocalEventConfigurer.configure(localEvent);
    }

    @Test(expected = UnsupportedOperationException.class)
    public void configureForUnknownEventType() {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        EasyEventTypeEnum type = mock(EasyEventTypeEnum.class);
        localEvent.setGlobalEvent(globalEvent);
        doReturn("local").when(globalEvent).getMasterNodeType();
        doReturn("000001").when(globalEvent).getCode();
        doReturn(type).when(globalEvent).getType();

        doReturn(false).when(clusterService).isClusteringEnabled();

        easyLocalEventConfigurer.configure(localEvent);

    }

    @Test
    public void configureForUpdateRepositoryLocally() {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setGlobalEvent(globalEvent);
        doReturn("local").when(globalEvent).getMasterNodeType();
        doReturn("000001").when(globalEvent).getCode();
        doReturn(EasyEventTypeEnum.UPDATE_REPOSITORY).when(globalEvent).getType();

        doReturn(false).when(clusterService).isClusteringEnabled();

        easyLocalEventConfigurer.configure(localEvent);

        assertEquals("000001-0", localEvent.getCode());
        assertEquals("0", localEvent.getNodeId());
        assertEquals("local", localEvent.getNodeType());

    }

    @Test
    public void configureForInstallationLocally() {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setGlobalEvent(globalEvent);
        doReturn("local").when(globalEvent).getMasterNodeType();

        doReturn("000001").when(globalEvent).getCode();
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(globalEvent).getType();
        doReturn(user).when(globalEvent).getUser();
        doReturn("0").when(globalEvent).getMasterNodeId();

        doReturn(false).when(clusterService).isClusteringEnabled();

        easyLocalEventConfigurer.configure(localEvent);

        assertEquals("000001-0", localEvent.getCode());
        assertEquals("0", localEvent.getNodeId());
        assertEquals("local", localEvent.getNodeType());
        String parametersJSON = "{" +
                "\"pullRepositoryEnabled\":false," +
                "\"initPropertiesEnabled\":true," +
                "\"loadBeansEnabled\":true," +
                "\"initScriptEnabled\":true," +
                "\"initImpexEnabled\":true," +
                "\"globalEventId\":\"000001\"," +
                "\"localEventId\":\"000001-0\"," +
                "\"userId\":\"testUser\"," +
                "\"uninstall\":false," +
                "\"startup\":false," +
                "\"reinstall\":false," +
                "\"disableVersionUpdate\":false" +
                "}";
        assertEquals(parametersJSON, localEvent.getParameters());

    }

    @Test
    public void configureForInstallationClusterMasterNode() {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setGlobalEvent(globalEvent);
        doReturn("backgroundProcessing").when(globalEvent).getMasterNodeType();

        doReturn("000001").when(globalEvent).getCode();
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(globalEvent).getType();
        doReturn(user).when(globalEvent).getUser();
        doReturn("3").when(globalEvent).getMasterNodeId();

        doReturn(true).when(clusterService).isClusteringEnabled();
        doReturn(3).when(clusterService).getClusterId();
        doReturn(List.of("integration", "backgroundProcessing")).when(clusterService).getClusterGroups();

        easyLocalEventConfigurer.configure(localEvent);

        assertEquals("000001-3", localEvent.getCode());
        assertEquals("3", localEvent.getNodeId());
        assertEquals("backgroundProcessing", localEvent.getNodeType());
        String parametersJSON = "{" +
                "\"pullRepositoryEnabled\":false," +
                "\"initPropertiesEnabled\":true," +
                "\"loadBeansEnabled\":true," +
                "\"initScriptEnabled\":true," +
                "\"initImpexEnabled\":true," +
                "\"globalEventId\":\"000001\"," +
                "\"localEventId\":\"000001-3\"," +
                "\"userId\":\"testUser\"," +
                "\"uninstall\":false," +
                "\"startup\":false," +
                "\"reinstall\":false," +
                "\"disableVersionUpdate\":false" +
                "}";
        assertEquals(parametersJSON, localEvent.getParameters());

    }

    @Test
    public void configureForInstallationClusterNonMasterNode() {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setGlobalEvent(globalEvent);
        doReturn("backgroundProcessing").when(globalEvent).getMasterNodeType();

        doReturn("000001").when(globalEvent).getCode();
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(globalEvent).getType();
        doReturn(user).when(globalEvent).getUser();
        doReturn("3").when(globalEvent).getMasterNodeId();

        doReturn(true).when(clusterService).isClusteringEnabled();
        doReturn(1).when(clusterService).getClusterId();
        doReturn(List.of("api")).when(clusterService).getClusterGroups();

        easyLocalEventConfigurer.configure(localEvent);

        assertEquals("000001-1", localEvent.getCode());
        assertEquals("1", localEvent.getNodeId());
        assertEquals("api", localEvent.getNodeType());
        String parametersJSON = "{" +
                "\"pullRepositoryEnabled\":false," +
                "\"initPropertiesEnabled\":true," +
                "\"loadBeansEnabled\":true," +
                "\"initScriptEnabled\":true," +
                "\"initImpexEnabled\":false," +
                "\"globalEventId\":\"000001\"," +
                "\"localEventId\":\"000001-1\"," +
                "\"userId\":\"testUser\"," +
                "\"uninstall\":false," +
                "\"startup\":false," +
                "\"reinstall\":false," +
                "\"disableVersionUpdate\":false" +
                "}";
        assertEquals(parametersJSON, localEvent.getParameters());
    }

    @Test
    public void configureForReInstallationLocally() {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setGlobalEvent(globalEvent);
        doReturn("local").when(globalEvent).getMasterNodeType();

        doReturn("000001").when(globalEvent).getCode();
        doReturn(EasyEventTypeEnum.REINSTALL_EXTENSION).when(globalEvent).getType();
        doReturn(user).when(globalEvent).getUser();
        doReturn("0").when(globalEvent).getMasterNodeId();

        doReturn(false).when(clusterService).isClusteringEnabled();

        easyLocalEventConfigurer.configure(localEvent);

        assertEquals("000001-0", localEvent.getCode());
        assertEquals("0", localEvent.getNodeId());
        assertEquals("local", localEvent.getNodeType());
        String parametersJSON = "{" +
                "\"pullRepositoryEnabled\":false," +
                "\"initPropertiesEnabled\":true," +
                "\"loadBeansEnabled\":true," +
                "\"initScriptEnabled\":true," +
                "\"initImpexEnabled\":false," +
                "\"globalEventId\":\"000001\"," +
                "\"localEventId\":\"000001-0\"," +
                "\"userId\":\"testUser\"," +
                "\"uninstall\":false," +
                "\"startup\":false," +
                "\"reinstall\":true," +
                "\"disableVersionUpdate\":false" +
                "}";
        assertEquals(parametersJSON, localEvent.getParameters());
    }

    @Test
    public void configureForReInstallationClusterMasterNode() {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setGlobalEvent(globalEvent);
        doReturn("backgroundProcessing").when(globalEvent).getMasterNodeType();

        doReturn("000001").when(globalEvent).getCode();
        doReturn(EasyEventTypeEnum.REINSTALL_EXTENSION).when(globalEvent).getType();
        doReturn(user).when(globalEvent).getUser();
        doReturn("3").when(globalEvent).getMasterNodeId();

        doReturn(true).when(clusterService).isClusteringEnabled();
        doReturn(3).when(clusterService).getClusterId();
        doReturn(List.of("integration", "backgroundProcessing")).when(clusterService).getClusterGroups();

        easyLocalEventConfigurer.configure(localEvent);

        assertEquals("000001-3", localEvent.getCode());
        assertEquals("3", localEvent.getNodeId());
        assertEquals("backgroundProcessing", localEvent.getNodeType());
        String parametersJSON = "{" +
                "\"pullRepositoryEnabled\":false," +
                "\"initPropertiesEnabled\":true," +
                "\"loadBeansEnabled\":true," +
                "\"initScriptEnabled\":true," +
                "\"initImpexEnabled\":false," +
                "\"globalEventId\":\"000001\"," +
                "\"localEventId\":\"000001-3\"," +
                "\"userId\":\"testUser\"," +
                "\"uninstall\":false," +
                "\"startup\":false," +
                "\"reinstall\":true," +
                "\"disableVersionUpdate\":false" +
                "}";
        assertEquals(parametersJSON, localEvent.getParameters());
    }

    @Test
    public void configureForReInstallationClusterNonMasterNode() {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setGlobalEvent(globalEvent);
        doReturn("local").when(globalEvent).getMasterNodeType();

        doReturn("000001").when(globalEvent).getCode();
        doReturn(EasyEventTypeEnum.REINSTALL_EXTENSION).when(globalEvent).getType();
        doReturn(user).when(globalEvent).getUser();
        doReturn("3").when(globalEvent).getMasterNodeId();

        doReturn(true).when(clusterService).isClusteringEnabled();
        doReturn(1).when(clusterService).getClusterId();
        doReturn(List.of("api")).when(clusterService).getClusterGroups();

        easyLocalEventConfigurer.configure(localEvent);

        assertEquals("000001-1", localEvent.getCode());
        assertEquals("1", localEvent.getNodeId());
        assertEquals("api", localEvent.getNodeType());
        String parametersJSON = "{" +
                "\"pullRepositoryEnabled\":false," +
                "\"initPropertiesEnabled\":true," +
                "\"loadBeansEnabled\":true," +
                "\"initScriptEnabled\":true," +
                "\"initImpexEnabled\":false," +
                "\"globalEventId\":\"000001\"," +
                "\"localEventId\":\"000001-1\"," +
                "\"userId\":\"testUser\"," +
                "\"uninstall\":false," +
                "\"startup\":false," +
                "\"reinstall\":true," +
                "\"disableVersionUpdate\":false" +
                "}";
        assertEquals(parametersJSON, localEvent.getParameters());
    }

    @Test
    public void configureForUnInstallationLocally() {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setGlobalEvent(globalEvent);
        doReturn("local").when(globalEvent).getMasterNodeType();

        doReturn("000001").when(globalEvent).getCode();
        doReturn(EasyEventTypeEnum.UNINSTALL_EXTENSION).when(globalEvent).getType();
        doReturn(user).when(globalEvent).getUser();
        doReturn("0").when(globalEvent).getMasterNodeId();

        doReturn(false).when(clusterService).isClusteringEnabled();

        easyLocalEventConfigurer.configure(localEvent);

        assertEquals("000001-0", localEvent.getCode());
        assertEquals("0", localEvent.getNodeId());
        assertEquals("local", localEvent.getNodeType());
        String parametersJSON = "{" +
                "\"pullRepositoryEnabled\":false," +
                "\"initPropertiesEnabled\":false," +
                "\"loadBeansEnabled\":false," +
                "\"initScriptEnabled\":false," +
                "\"initImpexEnabled\":true," +
                "\"globalEventId\":\"000001\"," +
                "\"localEventId\":\"000001-0\"," +
                "\"userId\":\"testUser\"," +
                "\"uninstall\":true," +
                "\"startup\":false," +
                "\"reinstall\":false," +
                "\"disableVersionUpdate\":false" +
                "}";
        assertEquals(parametersJSON, localEvent.getParameters());
    }

    @Test
    public void configureForUnInstallationClusterMasterNode() {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setGlobalEvent(globalEvent);
        doReturn("backgroundProcessing").when(globalEvent).getMasterNodeType();

        doReturn("000001").when(globalEvent).getCode();
        doReturn(EasyEventTypeEnum.UNINSTALL_EXTENSION).when(globalEvent).getType();
        doReturn(user).when(globalEvent).getUser();
        doReturn("3").when(globalEvent).getMasterNodeId();

        doReturn(true).when(clusterService).isClusteringEnabled();
        doReturn(3).when(clusterService).getClusterId();
        doReturn(List.of("integration", "backgroundProcessing")).when(clusterService).getClusterGroups();

        easyLocalEventConfigurer.configure(localEvent);

        assertEquals("000001-3", localEvent.getCode());
        assertEquals("3", localEvent.getNodeId());
        assertEquals("backgroundProcessing", localEvent.getNodeType());
        String parametersJSON = "{" +
                "\"pullRepositoryEnabled\":false," +
                "\"initPropertiesEnabled\":false," +
                "\"loadBeansEnabled\":false," +
                "\"initScriptEnabled\":false," +
                "\"initImpexEnabled\":true," +
                "\"globalEventId\":\"000001\"," +
                "\"localEventId\":\"000001-3\"," +
                "\"userId\":\"testUser\"," +
                "\"uninstall\":true," +
                "\"startup\":false," +
                "\"reinstall\":false," +
                "\"disableVersionUpdate\":false" +
                "}";
        assertEquals(parametersJSON, localEvent.getParameters());
    }

    @Test
    public void configureForUnInstallationClusterNonMasterNode() {
        EasyEventModel globalEvent = mock(EasyEventModel.class);
        EasyLocalEventModel localEvent = new EasyLocalEventModel();
        localEvent.setGlobalEvent(globalEvent);
        doReturn("backgroundProcessing").when(globalEvent).getMasterNodeType();

        doReturn("000001").when(globalEvent).getCode();
        doReturn(EasyEventTypeEnum.UNINSTALL_EXTENSION).when(globalEvent).getType();
        doReturn(user).when(globalEvent).getUser();
        doReturn("3").when(globalEvent).getMasterNodeId();

        doReturn(true).when(clusterService).isClusteringEnabled();
        doReturn(1).when(clusterService).getClusterId();
        doReturn(List.of("api")).when(clusterService).getClusterGroups();

        easyLocalEventConfigurer.configure(localEvent);

        assertEquals("000001-1", localEvent.getCode());
        assertEquals("1", localEvent.getNodeId());
        assertEquals("api", localEvent.getNodeType());
        String parametersJSON = "{" +
                "\"pullRepositoryEnabled\":false," +
                "\"initPropertiesEnabled\":false," +
                "\"loadBeansEnabled\":false," +
                "\"initScriptEnabled\":false," +
                "\"initImpexEnabled\":false," +
                "\"globalEventId\":\"000001\"," +
                "\"localEventId\":\"000001-1\"," +
                "\"userId\":\"testUser\"," +
                "\"uninstall\":true," +
                "\"startup\":false," +
                "\"reinstall\":false," +
                "\"disableVersionUpdate\":false" +
                "}";
        assertEquals(parametersJSON, localEvent.getParameters());
    }
}