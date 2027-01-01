package com.sap.cx.boosters.easy.core.extension.converter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.enums.ExtensionVersionType;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.catalog.model.CatalogUnawareMediaModel;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.media.MediaService;
import de.hybris.platform.servicelayer.model.ModelService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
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

    @ParameterizedTest(name = "installOnInit {1} in a repository of {0} becomes {2}")
    @CsvSource({
            "com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel, true, true",
            "com.sap.cx.boosters.easy.core.model.EasySystemGitRepositoryModel, false, false",
            "com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel, true, false",
            "com.sap.cx.boosters.easy.core.model.EasyLocalRepositoryModel, true, false"})
    void installOnInitIsOnlyForSystemRepositories(final Class<? extends EasyRepositoryModel> type, final boolean flag, final boolean expected) {
        final EasyExtension source = new EasyExtension();
        source.setId("refunds");
        source.setRepoCode("repository");
        source.setInstallOnInit(flag);
        final EasyExtensionModel model = mock(EasyExtensionModel.class);
        final EasyRepositoryModel repository = mock(type);
        when(model.getRepository()).thenReturn(repository);
        when(model.getIcon()).thenReturn(mock(CatalogUnawareMediaModel.class));
        when(model.getHash()).thenReturn(new EnumMap<>(ExtensionVersionType.class));
        final EasyExtensionDomainToModelPopulator populator = new EasyExtensionDomainToModelPopulator();
        populator.setEasyCoreHelper(mock(EasyCoreHelper.class));

        populator.populate(source, model);

        verify(model).setInstallOnInit(expected);
    }

    @ParameterizedTest(name = "in a repository with release {0} the extension has {1}")
    @CsvSource(nullValues = "null", value = {"v2, '{AVAILABLE=v2, INSTALLED=v1}'", "null, '{INSTALLED=v1}'"})
    void installedReleaseIsKeptWhenTheRepositoryMoves(final String repositoryRelease, final String expected) {
        final EasyExtension source = new EasyExtension();
        source.setId("refunds");
        source.setRepoCode("repository");
        source.setRevision("r2");
        final EasyExtensionModel model = mock(EasyExtensionModel.class);
        final EasySystemGitRepositoryModel repository = mock(EasySystemGitRepositoryModel.class);
        when(repository.getRelease()).thenReturn(repositoryRelease);
        when(model.getRepository()).thenReturn(repository);
        when(model.getIcon()).thenReturn(mock(CatalogUnawareMediaModel.class));
        when(model.getHash()).thenReturn(new EnumMap<>(ExtensionVersionType.class));
        when(model.getRevision()).thenReturn(new EnumMap<>(ExtensionVersionType.class));
        when(model.getRelease()).thenReturn(Map.of(ExtensionVersionType.INSTALLED, "v1", ExtensionVersionType.AVAILABLE, "v1"));
        final EasyExtensionDomainToModelPopulator populator = new EasyExtensionDomainToModelPopulator();
        populator.setEasyCoreHelper(mock(EasyCoreHelper.class));

        populator.populate(source, model);

        verify(model).setRelease(argThat(release -> expected.equals(new TreeMap<>(release.entrySet().stream()
                .collect(Collectors.toMap(entry -> entry.getKey().getCode(), Map.Entry::getValue))).toString())));
    }

    @Test
    void iconThatExistsIsUsedAgain(@TempDir final Path directory) throws Exception {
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
        final GenericDao<CatalogUnawareMediaModel> icons = mock(GenericDao.class);
        when(icons.find(Map.of("code", "repository_refunds_icon"))).thenReturn(List.of(icon));
        final ModelService modelService = mock(ModelService.class);
        final MediaService mediaService = mock(MediaService.class);
        final EasyExtensionDomainToModelPopulator populator = new EasyExtensionDomainToModelPopulator();
        populator.setEasyCoreHelper(helper);
        populator.setEasyIconGenericDao(icons);
        populator.setModelService(modelService);
        populator.setMediaService(mediaService);

        populator.populate(source, model);

        verify(modelService, never()).create(CatalogUnawareMediaModel.class);
        verify(mediaService).setStreamForMedia(eq(icon), any(), eq("thumbnail.png"), eq("image/png"));
        verify(model).setIcon(icon);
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
        populator.setEasyIconGenericDao(mock(GenericDao.class));
        populator.setModelService(modelService);
        populator.setMediaService(mediaService);

        populator.populate(source, model);

        verify(icon).setCode("repository_refunds_icon");
        verify(mediaService).setStreamForMedia(eq(icon), any(), eq("thumbnail.png"), eq("image/png"));
        verify(model).setIcon(icon);
    }
}
