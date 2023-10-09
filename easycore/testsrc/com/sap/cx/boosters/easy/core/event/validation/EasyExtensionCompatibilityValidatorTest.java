package com.sap.cx.boosters.easy.core.event.validation;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.validation.impl.EasyExtensionCompatibilityValidator;
import com.sap.cx.boosters.easy.core.helper.EasyConfigurationHelper;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.bootstrap.annotations.UnitTest;
import org.apache.commons.io.FileUtils;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.validation.ValidationException;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.mockito.Mockito.*;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class EasyExtensionCompatibilityValidatorTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyExtensionCompatibilityValidatorTest.class);

    private static final String TEMP_DIRECTORY_PATH = FileUtils.getTempDirectory().getAbsolutePath();

    @InjectMocks
    private EasyEventValidator validator;

    @Mock
    private EasyConfigurationHelper easyConfigurationHelper;

    @Mock
    private EasyRepositoryService easyRepositoryService;

    @Before
    public void setUp() throws Exception {
        validator = new EasyExtensionCompatibilityValidator();
        openMocks(this).close();
    }

    @Test(expected = IllegalArgumentException.class)
    public void validateNullEvent() {
        validator.validate(null);
    }

    @Test(expected = ValidationException.class)
    public void validateEasyDisabled() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(false).when(easyConfigurationHelper).easyEnabled();
        validator.validate(event);
    }

    @Test(expected = UnsupportedOperationException.class)
    public void validateUnsupportedRepositoryType() {
        EasyEventModel event = mock(EasyEventModel.class);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(extension).when(event).getExtension();
        doReturn(true).when(easyConfigurationHelper).easyEnabled();
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn("UnknownRepositoryType").when(repository).getItemtype();
        doThrow(UnsupportedOperationException.class).when(easyRepositoryService).getRepositoryProvider("UnknownRepositoryType");

        validator.validate(event);
    }

    @Test(expected = ValidationException.class)
    public void validateInvalidRepositoryHash() {
        EasyEventModel event = mock(EasyEventModel.class);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(extension).when(event).getExtension();
        doReturn(true).when(easyConfigurationHelper).easyEnabled();
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn(EasyRepositoryModel._TYPECODE).when(repository).getItemtype();
        EasyRepositoryProvider provider = mock(EasyRepositoryProvider.class);
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyRepositoryModel._TYPECODE);
        doReturn(false).when(provider).isRepositoryHashValid(repository);

        validator.validate(event);
    }

    @Test(expected = ValidationException.class)
    public void validateRepositoryNotCheckedOutForInstallation() throws IOException {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(true).when(easyConfigurationHelper).easyEnabled();
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(event).getType();
        doReturn("/test-repository").when(repository).getLocation();
        doReturn(TEMP_DIRECTORY_PATH).when(easyConfigurationHelper).getRepositoryBaseDirectory();
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(extension).when(event).getExtension();
        doReturn(EasyRepositoryModel._TYPECODE).when(repository).getItemtype();
        EasyRepositoryProvider provider = mock(EasyRepositoryProvider.class);
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyRepositoryModel._TYPECODE);
        doReturn(true).when(provider).isRepositoryHashValid(repository);

        File repositoryDirectory = this.getRepositoryDirectory(repository.getLocation());
        LOG.info("Deleted repository directory if exists? {}", Files.deleteIfExists(repositoryDirectory.toPath()));

        validator.validate(event);
    }

    @Test
    public void validateForReInstallation() throws IOException {
        EasyEventModel event = mock(EasyEventModel.class);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(extension).when(event).getExtension();
        doReturn(true).when(easyConfigurationHelper).easyEnabled();
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn("/test-repository").when(repository).getLocation();
        doReturn(EasyEventTypeEnum.REINSTALL_EXTENSION).when(event).getType();
        doReturn(EasyRepositoryModel._TYPECODE).when(repository).getItemtype();
        EasyRepositoryProvider provider = mock(EasyRepositoryProvider.class);
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyRepositoryModel._TYPECODE);
        doReturn(true).when(provider).isRepositoryHashValid(repository);

        doReturn(TEMP_DIRECTORY_PATH).when(easyConfigurationHelper).getRepositoryBaseDirectory();
        File repositoryDirectory = this.getRepositoryDirectory(repository.getLocation());
        LOG.info("Deleted repository directory if exists? {}", Files.deleteIfExists(repositoryDirectory.toPath()));

        validator.validate(event);
        verify(easyConfigurationHelper, never()).isSupportedEasyVersion(any());
    }

    @Test
    public void validateForUnInstallation() {
        EasyEventModel event = mock(EasyEventModel.class);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(extension).when(event).getExtension();
        doReturn(true).when(easyConfigurationHelper).easyEnabled();
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn(EasyEventTypeEnum.UNINSTALL_EXTENSION).when(event).getType();
        doReturn(EasyRepositoryModel._TYPECODE).when(repository).getItemtype();
        EasyRepositoryProvider provider = mock(EasyRepositoryProvider.class);
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyRepositoryModel._TYPECODE);
        doReturn(true).when(provider).isRepositoryHashValid(repository);

        validator.validate(event);
        verify(easyConfigurationHelper, never()).isSupportedEasyVersion(any());
    }

    @Test(expected = ValidationException.class)
    public void validateIncompatibleEasyVersionForInstallation() throws IOException {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(true).when(easyConfigurationHelper).easyEnabled();
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        doReturn("/test-repository").when(repository).getLocation();
        doReturn(repository).when(event).getRepository();
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(event).getType();
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(extension).when(event).getExtension();
        doReturn(EasyRepositoryModel._TYPECODE).when(repository).getItemtype();
        EasyRepositoryProvider provider = mock(EasyRepositoryProvider.class);
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyRepositoryModel._TYPECODE);
        doReturn(true).when(provider).isRepositoryHashValid(repository);


        doReturn(TEMP_DIRECTORY_PATH).when(easyConfigurationHelper).getRepositoryBaseDirectory();
        File repositoryDirectory = this.getRepositoryDirectory(repository.getLocation());
        if (!repositoryDirectory.exists()) {
            LOG.info("Created repository directory path: {}", Files.createDirectories(repositoryDirectory.toPath()));
        }

        doReturn(false).when(easyConfigurationHelper).isSupportedEasyVersion(any());

        validator.validate(event);
    }

    @Test
    public void validate() throws IOException {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(true).when(easyConfigurationHelper).easyEnabled();
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn("/test-repository").when(repository).getLocation();
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(event).getType();

        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(extension).when(event).getExtension();

        doReturn(EasyRepositoryModel._TYPECODE).when(repository).getItemtype();
        EasyRepositoryProvider provider = mock(EasyRepositoryProvider.class);
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyRepositoryModel._TYPECODE);
        doReturn(true).when(provider).isRepositoryHashValid(repository);

        doReturn(TEMP_DIRECTORY_PATH).when(easyConfigurationHelper).getRepositoryBaseDirectory();
        File repositoryDirectory = this.getRepositoryDirectory(repository.getLocation());
        if (!repositoryDirectory.exists()) {
            LOG.info("Created repository directory path: {}", Files.createDirectories(repositoryDirectory.toPath()));
        }
        doReturn(true).when(easyConfigurationHelper).isSupportedEasyVersion(any());

        validator.validate(event);
        verify(easyConfigurationHelper, atMostOnce()).isSupportedEasyVersion(any());
    }

    private File getRepositoryDirectory(String location) {
        return Path.of(TEMP_DIRECTORY_PATH, location).toFile();
    }

    @After
    public void tearDown() {
        File someBaseDirectory = this.getRepositoryDirectory("test-repository");
        if (someBaseDirectory.exists()) {
            LOG.info("test repository directory deleted? {}", someBaseDirectory.delete());
        }
    }

}