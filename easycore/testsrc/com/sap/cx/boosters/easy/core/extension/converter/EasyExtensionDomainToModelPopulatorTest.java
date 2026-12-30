package com.sap.cx.boosters.easy.core.extension.converter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.catalog.model.CatalogUnawareMediaModel;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.media.MediaService;
import de.hybris.platform.servicelayer.model.ModelService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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

    @Test
    void iconIsStoredWithoutTheFolderForImages(@TempDir final Path directory) throws Exception {
        Files.write(directory.resolve("thumbnail.png"), new byte[]{1});
        final EasyExtension source = new EasyExtension();
        source.setId("refunds");
        source.setRepoCode("repository");
        final EasyExtensionModel model = mock(EasyExtensionModel.class);
        when(model.getRepository()).thenReturn(mock(EasyRepositoryModel.class));
        when(model.getHash()).thenReturn(new EnumMap<>(ExtensionVersionType.class));
        final EasyCoreHelper helper = mock(EasyCoreHelper.class);
        when(helper.getRepositoryDirectory(model)).thenReturn(directory.toString());
        final CatalogUnawareMediaModel icon = mock(CatalogUnawareMediaModel.class);
        final ModelService modelService = mock(ModelService.class);
        when(modelService.create(CatalogUnawareMediaModel.class)).thenReturn(icon);
        final MediaService mediaService = mock(MediaService.class);
        when(mediaService.getFolder("images")).thenThrow(new UnknownIdentifierException("no folder"));
        final EasyExtensionDomainToModelPopulator populator = new EasyExtensionDomainToModelPopulator();
        populator.setEasyCoreHelper(helper);
        populator.setModelService(modelService);
        populator.setMediaService(mediaService);

        populator.populate(source, model);

        verify(mediaService).setStreamForMedia(eq(icon), any(), eq("thumbnail.png"), eq("image/png"));
        verify(model).setIcon(icon);
    }
}
