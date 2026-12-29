package com.sap.cx.boosters.easy.core.extension.converter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.catalog.model.CatalogUnawareMediaModel;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.EnumMap;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@UnitTest
class EasyExtensionDomainToModelPopulatorTest {

    @ParameterizedTest(name = "easy.json with {0} is required for the startup: {1}")
    @CsvSource(delimiter = '|', value = {"'{\"id\":\"refunds\",\"requiredForStartup\":true}'|true", "'{\"id\":\"refunds\"}'|false"})
    void requiredForStartup(final String json, final boolean required) throws Exception {
        final EasyExtension source = new ObjectMapper().readValue(json, EasyExtension.class);
        source.setRepoCode("repository");
        final EasyExtensionModel model = mock(EasyExtensionModel.class);
        when(model.getRepository()).thenReturn(mock(EasyRepositoryModel.class));
        when(model.getIcon()).thenReturn(mock(CatalogUnawareMediaModel.class));
        when(model.getHash()).thenReturn(new EnumMap<>(ExtensionVersionType.class));
        final EasyExtensionDomainToModelPopulator populator = new EasyExtensionDomainToModelPopulator();
        populator.setEasyCoreHelper(mock(EasyCoreHelper.class));

        populator.populate(source, model);

        verify(model).setRequiredForStartup(required);
    }
}
