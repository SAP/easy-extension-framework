package com.sap.cx.boosters.easy.core.extension;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.extension.dao.EasyExtensionDao;
import com.sap.cx.boosters.easy.core.extension.impl.DefaultEasyExtensionService;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.user.CustomerModel;
import de.hybris.platform.core.model.user.EmployeeModel;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import de.hybris.platform.servicelayer.exceptions.AmbiguousIdentifierException;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.internal.dao.SortParameters;
import de.hybris.platform.servicelayer.user.UserService;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.*;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class EasyExtensionServiceTest {

    @InjectMocks
    private DefaultEasyExtensionService easyExtensionService;

    @Mock
    private EasyCoreHelper easyCoreHelper;

    @Mock
    private UserService userService;

    @Mock
    private CustomerModel anonymousCustomer;

    @Mock
    private EmployeeModel adminUser;

    @Mock
    private EasyExtension extension;

    @Mock
    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    @Mock
    private EasyRepositoryModel repository;

    @Mock
    private EasyExtensionModel extensionModel;

    @Mock
    private EasyExtensionDao easyExtensionGenericDao;

    @Mock
    private Converter<EasyExtensionModel, EasyExtension> extensionModelToEntityConverter;

    @Before
    public void setUp() throws Exception {
        easyExtensionService = new DefaultEasyExtensionService();
        openMocks(this).close();
        doNothing().when(userService).setCurrentUser(any());
        when(userService.getUserForUID("anonymous")).thenReturn(anonymousCustomer);
        when(userService.getUserForUID("admin")).thenReturn(adminUser);
        when(userService.isAnonymousUser(anonymousCustomer)).thenReturn(true);
        when(userService.isAnonymousUser(adminUser)).thenReturn(false);
        doNothing().when(userService).setCurrentUser(any());
        when(extension.getId()).thenReturn("demo");
        when(extension.getName()).thenReturn("Demo");
        when(extension.getRepoCode()).thenReturn("local-test-repository");

        when(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, extension.getRepoCode()))).thenReturn(Collections.singletonList(repository));

        Map<String, Object> params = new HashMap<>();
        params.put(EasyExtensionModel.REPOSITORY, repository);
        params.put(EasyExtensionModel.ID, extension.getId());

        when(easyExtensionGenericDao.find(params)).thenReturn(Collections.singletonList(extensionModel));

        when(extensionModelToEntityConverter.convert(extensionModel)).thenReturn(extension);

        when(easyCoreHelper.isDeployedOnModelT()).thenReturn(false);
        when(easyCoreHelper.isEasyRepositoryCheckHashEnabled()).thenReturn(true);
        when(easyCoreHelper.isEasyExtensionCheckHashEnabled()).thenReturn(true);
    }

    @Test
    public void getExtensionByRepositoryCodeNullAndExtensionIdNull() {
        assertThrows(IllegalArgumentException.class, () -> easyExtensionService.getExtensionByRepositoryCodeAndExtensionId(null, null));
    }

    @Test
    public void getExtensionForRepositoryCodeNullAndExtensionIdNull() {
        assertThrows(IllegalArgumentException.class, () -> easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(null, null));
    }

    @Test
    public void getExtensionByRepositoryCodeAndExtensionIdNull() {
        assertThrows(IllegalArgumentException.class, () -> easyExtensionService.getExtensionByRepositoryCodeAndExtensionId("test-repository", null));
    }

    @Test
    public void getExtensionForRepositoryCodeAndExtensionIdNull() {
        assertThrows(IllegalArgumentException.class, () -> easyExtensionService.getExtensionForRepositoryCodeAndExtensionId("test-repository", null));
    }

    @Test
    public void getExtensionByRepositoryCodeNullAndExtensionId() {
        assertThrows(IllegalArgumentException.class, () -> easyExtensionService.getExtensionByRepositoryCodeAndExtensionId(null, "demo"));
    }

    @Test
    public void getExtensionForRepositoryCodeNullAndExtensionId() {
        assertThrows(IllegalArgumentException.class, () -> easyExtensionService.getExtensionForRepositoryCodeAndExtensionId(null, "demo"));
    }

    @Test
    public void getExtensionByRepositoryCodeAndExtensionIdMultipleRepositories() {
        when(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, "test-repository"))).thenReturn(Arrays.asList(repository, repository));
        assertThrows(AmbiguousIdentifierException.class, () -> easyExtensionService.getExtensionByRepositoryCodeAndExtensionId("test-repository", "test"));
    }

    @Test
    public void getExtensionForRepositoryCodeAndExtensionIdMultipleRepositories() {
        when(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, "test-repository"))).thenReturn(Arrays.asList(repository, repository));
        assertThrows(AmbiguousIdentifierException.class, () -> easyExtensionService.getExtensionForRepositoryCodeAndExtensionId("test-repository", "test"));
    }

    @Test
    public void getExtensionByRepositoryCodeAndExtensionIdNoRepositories() {
        when(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, "test-repository"))).thenReturn(Collections.emptyList());
        assertThrows(UnknownIdentifierException.class, () -> easyExtensionService.getExtensionByRepositoryCodeAndExtensionId("test-repository", "test"));
    }

    @Test
    public void getExtensionForRepositoryCodeAndExtensionIdNoRepositories() {
        when(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, "test-repository"))).thenReturn(Collections.emptyList());
        assertThrows(UnknownIdentifierException.class, () -> easyExtensionService.getExtensionForRepositoryCodeAndExtensionId("test-repository", "test"));
    }

    @Test
    public void getExtensionByRepositoryCodeAndExtensionIdNoExtension() {
        when(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, "test-repository"))).thenReturn(Collections.singletonList(repository));
        Map<String, Object> params = new HashMap<>();
        params.put(EasyExtensionModel.REPOSITORY, repository);
        params.put(EasyExtensionModel.ID, "test");
        when(easyExtensionGenericDao.find(params)).thenReturn(Collections.emptyList());
        assertThrows(UnknownIdentifierException.class, () -> easyExtensionService.getExtensionByRepositoryCodeAndExtensionId("test-repository", "test"));
    }

    @Test
    public void getExtensionForRepositoryCodeAndExtensionIdNoExtension() {
        when(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, "test-repository"))).thenReturn(Collections.singletonList(repository));
        Map<String, Object> params = new HashMap<>();
        params.put(EasyExtensionModel.REPOSITORY, repository);
        params.put(EasyExtensionModel.ID, "test");
        when(easyExtensionGenericDao.find(params)).thenReturn(Collections.emptyList());
        assertThrows(UnknownIdentifierException.class, () -> easyExtensionService.getExtensionForRepositoryCodeAndExtensionId("test-repository", "test"));
    }

    @Test
    public void getExtensionByRepositoryCodeAndExtensionIdMultipleExtensions() {
        when(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, "test-repository"))).thenReturn(Collections.singletonList(repository));
        Map<String, Object> params = new HashMap<>();
        params.put(EasyExtensionModel.REPOSITORY, repository);
        params.put(EasyExtensionModel.ID, "test");
        when(easyExtensionGenericDao.find(params)).thenReturn(Arrays.asList(extensionModel, extensionModel));
        assertThrows(AmbiguousIdentifierException.class, () -> easyExtensionService.getExtensionByRepositoryCodeAndExtensionId("test-repository", "test"));
    }

    @Test
    public void getExtensionForRepositoryCodeAndExtensionIdMultipleExtensions() {
        when(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, "test-repository"))).thenReturn(Collections.singletonList(repository));
        Map<String, Object> params = new HashMap<>();
        params.put(EasyExtensionModel.REPOSITORY, repository);
        params.put(EasyExtensionModel.ID, "test");
        when(easyExtensionGenericDao.find(params)).thenReturn(Arrays.asList(extensionModel, extensionModel));
        assertThrows(AmbiguousIdentifierException.class, () -> easyExtensionService.getExtensionForRepositoryCodeAndExtensionId("test-repository", "test"));
    }

    @Test
    public void getExtensionByRepositoryCodeAndExtensionId() {
        when(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, "test-repository"))).thenReturn(Collections.singletonList(repository));
        Map<String, Object> params = new HashMap<>();
        params.put(EasyExtensionModel.REPOSITORY, repository);
        params.put(EasyExtensionModel.ID, "test");
        when(easyExtensionGenericDao.find(params)).thenReturn(Collections.singletonList(extensionModel));
        EasyExtension easyExtension = easyExtensionService.getExtensionByRepositoryCodeAndExtensionId("test-repository", "test");
        assertNotNull(easyExtension);
    }

    @Test
    public void getExtensionForRepositoryCodeAndExtensionId() {
        when(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, "test-repository"))).thenReturn(Collections.singletonList(repository));
        Map<String, Object> params = new HashMap<>();
        params.put(EasyExtensionModel.REPOSITORY, repository);
        params.put(EasyExtensionModel.ID, "test");
        when(easyExtensionGenericDao.find(params)).thenReturn(Collections.singletonList(extensionModel));
        EasyExtensionModel easyExtension = easyExtensionService.getExtensionForRepositoryCodeAndExtensionId("test-repository", "test");
        assertNotNull(easyExtension);
    }

    @Test
    public void getInstalledExtensions() {
        when(easyExtensionGenericDao.find(anyMap(), any(SortParameters.class))).thenReturn(Collections.singletonList(extensionModel));
        List<EasyExtensionModel> installedExtensions = easyExtensionService.getInstalledExtensions();
        assertNotNull(installedExtensions);
        assertFalse(installedExtensions.isEmpty());
        assertEquals(1, installedExtensions.size());
        assertEquals(extensionModel, installedExtensions.get(0));
    }

    @Test
    public void getInstalledExtensionsNoExtensionsFound() {
        when(easyExtensionGenericDao.find(anyMap(), any(SortParameters.class))).thenReturn(Collections.emptyList());
        List<EasyExtensionModel> installedExtensions = easyExtensionService.getInstalledExtensions();
        assertNotNull(installedExtensions);
        assertTrue(installedExtensions.isEmpty());
    }
}
