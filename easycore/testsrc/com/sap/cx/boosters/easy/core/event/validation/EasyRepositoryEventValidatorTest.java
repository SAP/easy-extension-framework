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
import jakarta.validation.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@UnitTest
class EasyRepositoryEventValidatorTest {

    @InjectMocks
    private EasyEventValidator validator;

    @Mock
    private EasyCoreHelper easyCoreHelper;
    @Mock
    private EasyRepositoryService easyRepositoryService;

    @BeforeEach
    void setUp() throws Exception {
        validator = new EasyRepositoryHashValidator();
        MockitoAnnotations.openMocks(this).close();
    }

    @Test
    void validate_nullEvent_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> validator.validate(null));
    }

    @Test
    void validate_easyDisabled_throwsValidationException() {
        EasyEventModel event = mock(EasyEventModel.class);
        when(easyCoreHelper.easyEnabled()).thenReturn(false);
        assertThrows(ValidationException.class, () -> validator.validate(event));
    }

    @Test
    void validate_unsupportedRepositoryType_throwsUnsupportedOperation() {
        EasyEventModel event = buildEvent("UnknownRepositoryType", EasyEventTypeEnum.UPDATE_REPOSITORY);
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        doThrow(UnsupportedOperationException.class).when(easyRepositoryService)
                .getRepositoryProvider("UnknownRepositoryType");
        assertThrows(UnsupportedOperationException.class, () -> validator.validate(event));
    }

    @Test
    void validate_invalidRepositoryHash_throwsValidationException() {
        EasyEventModel event = buildEvent(EasyGitRepositoryModel._TYPECODE, EasyEventTypeEnum.UPDATE_REPOSITORY);
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        EasyRepositoryProvider<EasyGitRepositoryModel> provider = mock(EasyGitRepositoryProvider.class);
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyGitRepositoryModel._TYPECODE);
        doThrow(ValidationException.class).when(provider).validateRepositoryHash(any());
        assertThrows(ValidationException.class, () -> validator.validate(event));
    }

    @ParameterizedTest(name = "event type {0} passes repository hash validation successfully")
    @EnumSource(value = EasyEventTypeEnum.class)
    void validate_validHashForAllEventTypes_doesNotThrow(EasyEventTypeEnum type) {
        EasyEventModel event = buildEvent(EasyGitRepositoryModel._TYPECODE, type);
        when(easyCoreHelper.easyEnabled()).thenReturn(true);
        EasyRepositoryProvider<EasyGitRepositoryModel> provider = mock(EasyGitRepositoryProvider.class);
        doReturn(provider).when(easyRepositoryService).getRepositoryProvider(EasyGitRepositoryModel._TYPECODE);
        doNothing().when(provider).validateRepositoryHash(any());

        validator.validate(event);

        verify(easyCoreHelper, never()).isSupportedEasyVersion(any());
    }

    // ── helper ────────────────────────────────────────────────────────────

    private EasyEventModel buildEvent(String repoItemtype, EasyEventTypeEnum type) {
        EasyEventModel event = mock(EasyEventModel.class);
        EasyRepositoryModel repository = mock(EasyGitRepositoryModel.class);
        when(event.getRepository()).thenReturn(repository);
        when(event.getType()).thenReturn(type);
        when(repository.getItemtype()).thenReturn(repoItemtype);
        when(repository.getLocation()).thenReturn("/test-repo");
        EasyExtensionModel extension = mock(EasyExtensionModel.class);
        when(event.getExtension()).thenReturn(extension);
        return event;
    }
}
