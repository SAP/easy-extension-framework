package com.sap.cx.boosters.easy.core.extension;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.dao.EasyExtensionDao;
import com.sap.cx.boosters.easy.core.extension.impl.DefaultEasyExtensionService;
import com.sap.cx.boosters.easy.core.extension.task.EasyExtensionTask;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;
import com.sap.cx.boosters.easycore.tasks.EasyExtensionTaskResult;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.core.model.user.CustomerModel;
import de.hybris.platform.core.model.user.EmployeeModel;
import de.hybris.platform.servicelayer.dto.converter.Converter;
import de.hybris.platform.servicelayer.exceptions.AmbiguousIdentifierException;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.internal.dao.SortParameters;
import de.hybris.platform.servicelayer.user.UserService;
import de.hybris.platform.util.Utilities;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.io.IOException;
import java.security.NoSuchAlgorithmException;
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
    private EasyExtensionTask task;

    @Mock
    private UserService userService;

    @Mock
    private CustomerModel anonymousCustomer;

    @Mock
    private EmployeeModel adminUser;

    @Mock
    private EasyExtension extension;

    @Mock
    private EasyExtensionActionParameters parameters;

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
        easyExtensionService.setEasyExtensionInstallationTasks(Collections.singletonList(task));
        easyExtensionService.setEasyExtensionInstallTaskHooks(Collections.emptyList());
        easyExtensionService.setEasyExtensionUninstallTaskHooks(Collections.emptyList());
        easyExtensionService.setEasyExtensionUninstallationTasks(Collections.singletonList(task));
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
        when(easyExtensionGenericDao.find(Map.of(EasyExtensionModel.INSTALLED, Boolean.TRUE))).thenReturn(Collections.singletonList(extensionModel));

        when(extensionModelToEntityConverter.convert(extensionModel)).thenReturn(extension);

        when(easyCoreHelper.isDeployedOnModelT()).thenReturn(false);
        when(easyCoreHelper.isEasyRepositoryCheckHashEnabled()).thenReturn(true);
        when(easyCoreHelper.isEasyExtensionCheckHashEnabled()).thenReturn(true);
    }

    @Test(expected = UnsupportedOperationException.class)
    public void installExtensionsEasyDisabled() {
        EasyExtension extension = mock(EasyExtension.class);
        EasyExtensionActionParameters parameters = mock(EasyExtensionActionParameters.class);
        when(easyCoreHelper.easyEnabled()).thenReturn(false);
        easyExtensionService.installExtensions(Collections.singletonList(extension), parameters);
    }

    @Test(expected = IllegalArgumentException.class)
    public void installExtensionsNullExtensions() {
        when(easyCoreHelper.easyEnabled()).thenReturn(false);
        easyExtensionService.installExtensions(null, parameters);
    }

    @Test(expected = IllegalArgumentException.class)
    public void installExtensionsNullParameters() {
        when(easyCoreHelper.easyEnabled()).thenReturn(false);
        easyExtensionService.installExtensions(Collections.singletonList(extension), null);
    }

    @Test
    public void installExtensionsNoUser() throws IOException, NoSuchAlgorithmException {
        when(parameters.getUserId()).thenReturn(null);
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        validateHashSuccessfully();
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.installExtensions(Collections.singletonList(extension), parameters);
        verify(task, atLeastOnce()).perform(extension, parameters);
        verify(userService, never()).setCurrentUser(any());
    }

    @Test
    public void installExtensionsNoUser_HashValidationFailed() throws IOException, NoSuchAlgorithmException {
        when(parameters.getUserId()).thenReturn(null);
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        failHashValidation();
        easyExtensionService.installExtensions(Collections.singletonList(extension), parameters);
        verifyNoInteractions(task);
    }

    private void validateHashSuccessfully() throws IOException, NoSuchAlgorithmException {
        when(easyCoreHelper.getInstallationDirectory(any())).thenReturn(Utilities.getPlatformConfig().getSystemConfig().getTempDir().getAbsolutePath());
        when(repositoryGenericDao.find(anyMap())).thenReturn(List.of(repository));
        when(easyExtensionGenericDao.find(anyMap())).thenReturn(List.of(extensionModel));
        when(extensionModel.getHash()).thenReturn(Map.of(ExtensionVersionType.INSTALLED, "testHash"));
        when(easyCoreHelper.getHashForDirectory(Utilities.getPlatformConfig().getSystemConfig().getTempDir().getAbsolutePath())).thenReturn("testHash");
    }

    private void failHashValidation() throws IOException, NoSuchAlgorithmException {
        when(easyCoreHelper.getInstallationDirectory(any())).thenReturn(Utilities.getPlatformConfig().getSystemConfig().getTempDir().getAbsolutePath());
        when(repositoryGenericDao.find(anyMap())).thenReturn(List.of(repository));
        when(easyExtensionGenericDao.find(anyMap())).thenReturn(List.of(extensionModel));
        when(extensionModel.getHash()).thenReturn(Map.of(ExtensionVersionType.INSTALLED, "testHash"));
        when(easyCoreHelper.getHashForDirectory(Utilities.getPlatformConfig().getSystemConfig().getTempDir().getAbsolutePath())).thenReturn("someOtherHash");
    }

    @Test
    public void installExtensionsAnonymousUser_HashValidationFailed() throws IOException, NoSuchAlgorithmException {
        when(parameters.getUserId()).thenReturn("anonymous");
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        failHashValidation();
        easyExtensionService.installExtensions(Collections.singletonList(extension), parameters);
        verifyNoInteractions(task);
    }

    @Test
    public void installExtensionsAnonymousUser() throws IOException, NoSuchAlgorithmException {
        when(parameters.getUserId()).thenReturn("anonymous");
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        validateHashSuccessfully();
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.installExtensions(Collections.singletonList(extension), parameters);
        verify(task, atLeastOnce()).perform(extension, parameters);
        verify(userService, never()).setCurrentUser(anonymousCustomer);
    }

    @Test
    public void installExtensionsAdminUser_HashValidationFailed() throws IOException, NoSuchAlgorithmException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(parameters.getUserId()).thenReturn("admin");
        failHashValidation();
        easyExtensionService.installExtensions(Collections.singletonList(extension), parameters);
        verifyNoInteractions(task);
    }

    @Test
    public void installExtensionsAdminUser() throws IOException, NoSuchAlgorithmException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(parameters.getUserId()).thenReturn("admin");
        validateHashSuccessfully();
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.installExtensions(Collections.singletonList(extension), parameters);
        verify(task, atLeastOnce()).perform(extension, parameters);
        verify(userService, atLeastOnce()).setCurrentUser(adminUser);
    }

    @Test
    public void installExtensions_HashValidationFailed() throws IOException, NoSuchAlgorithmException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        failHashValidation();
        easyExtensionService.installExtensions(Collections.singletonList(extension), parameters);
        verifyNoInteractions(task);
    }

    @Test
    public void installExtensions() throws IOException, NoSuchAlgorithmException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        validateHashSuccessfully();
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.installExtensions(Collections.singletonList(extension), parameters);
        verify(task, atLeastOnce()).perform(extension, parameters);
    }


    @Test(expected = UnsupportedOperationException.class)
    public void installExtensionEasyDisabled() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(false);
        easyExtensionService.installExtension(extension, parameters);
    }

    @Test(expected = EasyCoreException.class)
    public void installExtensionInCompatibleEasyVersion() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(false);
        easyExtensionService.installExtension(extension, parameters);
    }

    @Test(expected = IllegalArgumentException.class)
    public void installExtensionNullExtensions() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(false);
        easyExtensionService.installExtension(null, parameters);
    }

    @Test(expected = IllegalArgumentException.class)
    public void installExtensionNullParameters() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(false);
        easyExtensionService.installExtension(extension, null);
    }

    @Test(expected = EasyCoreException.class)
    public void installExtensionInstallationError() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.ERROR);
        easyExtensionService.installExtension(extension, parameters);
    }

    @Test
    public void installExtensionNoUser() throws EasyCoreException {
        when(parameters.getUserId()).thenReturn(null);
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.installExtension(extension, parameters);
        verify(task, atLeastOnce()).perform(extension, parameters);
        verify(userService, never()).setCurrentUser(any());
    }

    @Test
    public void installExtensionAnonymousUser() throws EasyCoreException {
        when(parameters.getUserId()).thenReturn("anonymous");
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.installExtension(extension, parameters);
        verify(task, atLeastOnce()).perform(extension, parameters);
        verify(userService, never()).setCurrentUser(anonymousCustomer);
    }

    @Test
    public void installExtensionAdminUser() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(parameters.getUserId()).thenReturn("admin");
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.installExtension(extension, parameters);
        verify(task, atLeastOnce()).perform(extension, parameters);
        verify(userService, atLeastOnce()).setCurrentUser(adminUser);
    }

    @Test
    public void installExtension() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.installExtension(extension, parameters);
        verify(task, atLeastOnce()).perform(extension, parameters);
    }

    @Test(expected = UnsupportedOperationException.class)
    public void installExtensionRepoCodeIdParametersEasyDisabled() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(false);
        easyExtensionService.installExtension(extension.getRepoCode(), extension.getId(), parameters);
    }

    @Test(expected = IllegalArgumentException.class)
    public void installExtensionRepoCodeIdParametersNullRepoCodeExtensionId() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(false);
        easyExtensionService.installExtension(null, null, parameters);
    }

    @Test(expected = IllegalArgumentException.class)
    public void installExtensionRepoCodeIdParametersNullArguments() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(false);
        easyExtensionService.installExtension(null, null, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void installExtensionRepoCodeIdParametersNUllRepoCode() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(false);
        easyExtensionService.installExtension(null, extension.getId(), parameters);
    }

    @Test(expected = IllegalArgumentException.class)
    public void installExtensionRepoCodeIdParametersNullExtensionIdParameters() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(false);
        easyExtensionService.installExtension(extension.getRepoCode(), null, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void installExtensionRepoCodeIdParametersNullRepoCodeParameters() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(false);
        easyExtensionService.installExtension(null, extension.getId(), null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void installExtensionRepoCodeIdParametersNullExtensionId() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(false);
        easyExtensionService.installExtension(extension.getRepoCode(), null, parameters);
    }

    @Test(expected = IllegalArgumentException.class)
    public void installExtensionRepoCodeIdParametersNullParameters() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(false);
        easyExtensionService.installExtension(extension.getRepoCode(), extension.getId(), null);
    }

    @Test(expected = EasyCoreException.class)
    public void installExtensionRepoCodeWithParametersInstallationError() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.ERROR);
        easyExtensionService.installExtension(extension.getRepoCode(), extension.getId(), parameters);
    }

    @Test
    public void installExtensionRepoCodeWithParametersNoUser() throws EasyCoreException {
        when(parameters.getUserId()).thenReturn(null);
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.installExtension(extension.getRepoCode(), extension.getId(), parameters);
        verify(task, atLeastOnce()).perform(extension, parameters);
        verify(userService, never()).setCurrentUser(any());
    }

    @Test
    public void installExtensionRepoCodeWithParametersAnonymousUser() throws EasyCoreException {
        when(parameters.getUserId()).thenReturn("anonymous");
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.installExtension(extension.getRepoCode(), extension.getId(), parameters);
        verify(task, atLeastOnce()).perform(extension, parameters);
        verify(userService, never()).setCurrentUser(anonymousCustomer);
    }

    @Test
    public void installExtensionRepoCodeWithParametersAdminUser() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(parameters.getUserId()).thenReturn("admin");
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.installExtension(extension.getRepoCode(), extension.getId(), parameters);
        verify(task, atLeastOnce()).perform(extension, parameters);
        verify(userService, atLeastOnce()).setCurrentUser(adminUser);
    }

    @Test
    public void installExtensionRepoCodeWithParameters() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.installExtension(extension.getRepoCode(), extension.getId(), parameters);
        verify(task, atLeastOnce()).perform(extension, parameters);
    }

    @Test(expected = IllegalArgumentException.class)
    public void uninstallExtensionNullExtension() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.uninstallExtension(null, parameters);
    }

    @Test(expected = IllegalArgumentException.class)
    public void uninstallExtensionNullParameters() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.uninstallExtension(null, parameters);
    }

    @Test(expected = IllegalArgumentException.class)
    public void uninstallExtensionNullArguments() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.uninstallExtension(null, null);
    }

    @Test(expected = UnsupportedOperationException.class)
    public void uninstallExtensionEasyDisabled() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(false);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.uninstallExtension(extension, parameters);
    }

    @Test
    public void uninstallExtension() throws EasyCoreException, IOException, NoSuchAlgorithmException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        when(easyExtensionGenericDao.find(anyMap(), any(SortParameters.class))).thenReturn(Collections.emptyList());
        validateHashSuccessfully();
        easyExtensionService.uninstallExtension(extension, parameters);
        verify(task, atLeastOnce()).perform(extension, parameters);
    }

    @Test(expected = IllegalArgumentException.class)
    public void uninstallExtensionWithNullArguments() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.uninstallExtension(null, null, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void uninstallExtensionWithNullRepoCode() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.uninstallExtension(null, extension.getId(), parameters);
    }

    @Test(expected = IllegalArgumentException.class)
    public void uninstallExtensionWithNullRepoCodeAndNullExtensionId() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.uninstallExtension(null, null, parameters);
    }

    @Test(expected = IllegalArgumentException.class)
    public void uninstallExtensionWithNullRepoCodeAndNullParameters() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.uninstallExtension(null, extension.getId(), null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void uninstallExtensionWithNullExtensionIdAndNullParameters() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.uninstallExtension(extension.getRepoCode(), null, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void uninstallExtensionWithNullParameters() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.uninstallExtension(extension.getRepoCode(), extension.getId(), null);
    }

    @Test(expected = UnsupportedOperationException.class)
    public void uninstallExtensionWithRepoCodeExtensionIdAndParametersArgumentsEasyDisabled() throws EasyCoreException {
        when(easyCoreHelper.easyEnabled()).thenReturn(false);
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        easyExtensionService.uninstallExtension(extension.getRepoCode(), extension.getId(), parameters);
    }

    @Test
    public void uninstallExtensionWithRepoCodeExtensionIdAndParametersArguments() throws EasyCoreException, IOException, NoSuchAlgorithmException {
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        when(easyCoreHelper.isExtensionSupportedWithDeployedEasyVersion(any())).thenReturn(true);
        when(task.perform(extension, parameters)).thenReturn(EasyExtensionTaskResult.SUCCESS);
        when(easyExtensionGenericDao.find(anyMap(), any(SortParameters.class))).thenReturn(Collections.emptyList());
        validateHashSuccessfully();
        easyExtensionService.uninstallExtension(extension.getRepoCode(), extension.getId(), parameters);
        verify(task, atLeastOnce()).perform(extension, parameters);
    }

    @Test(expected = IllegalArgumentException.class)
    public void getExtensionByRepositoryCodeNullAndExtensionIdNull() {
        easyExtensionService.getExtensionByRepositoryCodeAndExtensionId(null, null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void getExtensionByRepositoryCodeAndExtensionIdNull() {
        easyExtensionService.getExtensionByRepositoryCodeAndExtensionId("test-repository", null);
    }

    @Test(expected = IllegalArgumentException.class)
    public void getExtensionByRepositoryCodeNullAndExtensionId() {
        easyExtensionService.getExtensionByRepositoryCodeAndExtensionId(null, "demo");
    }

    @Test(expected = AmbiguousIdentifierException.class)
    public void getExtensionByRepositoryCodeAndExtensionIdMultipleRepositories() {
        when(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, "test-repository"))).thenReturn(Arrays.asList(repository, repository));
        easyExtensionService.getExtensionByRepositoryCodeAndExtensionId("test-repository", "test");
    }

    @Test(expected = UnknownIdentifierException.class)
    public void getExtensionByRepositoryCodeAndExtensionIdNoRepositories() {
        when(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, "test-repository"))).thenReturn(Collections.emptyList());
        easyExtensionService.getExtensionByRepositoryCodeAndExtensionId("test-repository", "test");
    }

    @Test(expected = UnknownIdentifierException.class)
    public void getExtensionByRepositoryCodeAndExtensionIdNoExtension() {
        when(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, "test-repository"))).thenReturn(Collections.singletonList(repository));
        Map<String, Object> params = new HashMap<>();
        params.put(EasyExtensionModel.REPOSITORY, repository);
        params.put(EasyExtensionModel.ID, "test");
        when(easyExtensionGenericDao.find(params)).thenReturn(Collections.emptyList());
        easyExtensionService.getExtensionByRepositoryCodeAndExtensionId("test-repository", "test");
    }

    @Test(expected = AmbiguousIdentifierException.class)
    public void getExtensionByRepositoryCodeAndExtensionIdMultipleExtensions() {
        when(repositoryGenericDao.find(Map.of(EasyRepositoryModel.CODE, "test-repository"))).thenReturn(Collections.singletonList(repository));
        Map<String, Object> params = new HashMap<>();
        params.put(EasyExtensionModel.REPOSITORY, repository);
        params.put(EasyExtensionModel.ID, "test");
        when(easyExtensionGenericDao.find(params)).thenReturn(Arrays.asList(extensionModel, extensionModel));
        easyExtensionService.getExtensionByRepositoryCodeAndExtensionId("test-repository", "test");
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
    public void getInstalledExtensions() {
        when(easyExtensionGenericDao.find(anyMap(), any(SortParameters.class))).thenReturn(Collections.singletonList(extensionModel));
        List<EasyExtension> installedExtensions = easyExtensionService.getInstalledExtensions();
        assertNotNull(installedExtensions);
        assertFalse(installedExtensions.isEmpty());
        assertEquals(1, installedExtensions.size());
        assertEquals(extension, installedExtensions.get(0));
    }
}