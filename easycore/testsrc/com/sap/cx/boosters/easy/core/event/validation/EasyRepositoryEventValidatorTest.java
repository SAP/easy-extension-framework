package com.sap.cx.boosters.easy.core.event.validation;

import com.sap.cx.boosters.easy.core.enums.EasyEventTypeEnum;
import com.sap.cx.boosters.easy.core.event.validation.impl.EasyRepositoryHashValidator;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import com.sap.cx.boosters.easy.core.repository.provider.impl.EasyGitRepositoryProvider;
import com.sap.cx.boosters.easy.core.repository.service.EasyRepositoryService;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.Before;
import org.junit.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import jakarta.validation.ValidationException;

import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.mockito.MockitoAnnotations.openMocks;

@UnitTest
public class EasyRepositoryEventValidatorTest {

    @InjectMocks
    private EasyEventValidator validator;

    @Mock
    private EasyCoreHelper easyCoreHelper;

    @Mock
    private EasyRepositoryService easyRepositoryService;

    @Before
    public void setUp() throws Exception {
        validator = new EasyRepositoryHashValidator();
        openMocks(this).close();
    }

    @Test
    public void validateNullEvent() {
        assertThrows(IllegalArgumentException.class, () -> validator.validate(null));
    }

    @Test
    public void validateEasyDisabled() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(false).when(easyCoreHelper).easyEnabled();
        assertThrows(ValidationException.class, () -> validator.validate(event));
    }

    @Test
    public void validateUnsupportedRepositoryType() {
        EasyEventModel event = mock(EasyEventModel.class);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(extension).when(event).getExtension();
        doReturn(true).when(easyCoreHelper).easyEnabled();
        EasyRepositoryModel repository = mock(EasyRepositoryModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn("UnknownRepositoryType").when(repository).getItemtype();
        doThrow(UnsupportedOperationException.class).when(easyRepositoryService).getRepositoryProvider("UnknownRepositoryType");

        assertThrows(UnsupportedOperationException.class, () -> validator.validate(event));
    }

    @Test
    public void validateInvalidRepositoryHash() {
        EasyEventModel event = mock(EasyEventModel.class);
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(extension).when(event).getExtension();
        doReturn(true).when(easyCoreHelper).easyEnabled();
        EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn(EasyGitRepositoryModel._TYPECODE).when(repository).getItemtype();
        EasyRepositoryProvider<EasyGitRepositoryModel> provider = mock(EasyGitRepositoryProvider.class);
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyGitRepositoryModel._TYPECODE);
        doThrow(ValidationException.class).when(provider).validateRepositoryHash(repository);

        assertThrows(ValidationException.class, () -> validator.validate(event));
    }

    @Test
    public void validate() {
        EasyEventModel event = mock(EasyEventModel.class);
        doReturn(true).when(easyCoreHelper).easyEnabled();
        EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        doReturn(repository).when(event).getRepository();
        doReturn("/test-repository").when(repository).getLocation();
        doReturn(EasyEventTypeEnum.INSTALL_EXTENSION).when(event).getType();

        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        doReturn(extension).when(event).getExtension();

        doReturn(EasyGitRepositoryModel._TYPECODE).when(repository).getItemtype();
        EasyRepositoryProvider<EasyGitRepositoryModel> provider = mock(EasyGitRepositoryProvider.class);
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyGitRepositoryModel._TYPECODE);
        doNothing().when(provider).validateRepositoryHash(repository);

        validator.validate(event);
        verify(easyCoreHelper, never()).isSupportedEasyVersion(any());
    }

}
