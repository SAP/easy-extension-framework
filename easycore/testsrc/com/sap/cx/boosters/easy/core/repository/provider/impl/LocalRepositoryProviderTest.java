package com.sap.cx.boosters.easy.core.repository.provider.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyLocalRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.bootstrap.config.ConfigUtil;
import de.hybris.bootstrap.config.ExtensionInfo;
import de.hybris.platform.core.Registry;
import de.hybris.platform.servicelayer.ServicelayerBaseTest;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.collections4.CollectionUtils;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import jakarta.annotation.Resource;
import java.io.File;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.Assert.*;

@IntegrationTest
public class LocalRepositoryProviderTest extends ServicelayerBaseTest {

    @Resource
    private EasyRepositoryProvider<EasyLocalRepositoryModel> easyLocalRepositoryProvider;

    @Resource
    private ModelService modelService;

    @Resource
    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    @Before
    public void setup() {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "local-test-repository"));
        if (CollectionUtils.isEmpty(repositories)) {
            EasyLocalRepositoryModel localRepository = modelService.create(EasyLocalRepositoryModel.class);
            localRepository.setCode("local-test-repository");
            localRepository.setName("Local Test Repository");

            localRepository.setSourceLocation(getLocalTestRepoPath());

            modelService.save(localRepository);
        }
    }

    @Test
    public void getLatestFromRepository() throws EasyCoreException {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "local-test-repository"));
        assertNotNull(repositories);
        assertFalse(repositories.isEmpty());
        assertEquals(1, repositories.size());
        EasyLocalRepositoryModel localRepository = (EasyLocalRepositoryModel) repositories.getFirst();

        easyLocalRepositoryProvider.getLatestFromRepository(localRepository);

        assertNotNull(localRepository.getExtensions());
    }

    private static String getLocalTestRepoPath() {
        Optional<String> extensionPath = ConfigUtil.getPlatformConfig(Registry.class).getExtensionInfosInBuildOrder()
                .stream().filter(extensionInfo -> EasyCoreConstants.EXTENSIONNAME.equals(extensionInfo.getName()))
                .map(ExtensionInfo::getExtensionDirectory).map(File::getAbsolutePath).findFirst();
        if (extensionPath.isPresent()) {
            return String.format("%s/%s", extensionPath.get(), "resources/easycore/test/repository/providers/local/localrepository");
        } else {
            throw new UnknownIdentifierException("Extension path doesn't exist.");
        }
    }

    @Test
    public void validateRepository() throws EasyCoreException {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "local-test-repository"));
        assertNotNull(repositories);
        assertFalse(repositories.isEmpty());
        assertEquals(1, repositories.size());
        easyLocalRepositoryProvider.repositoryExists((EasyLocalRepositoryModel) repositories.getFirst());
    }

    @Test
    public void getRepositoryVersion() throws EasyCoreException {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "local-test-repository"));
        assertNotNull(repositories);
        assertFalse(repositories.isEmpty());
        assertEquals(1, repositories.size());
        EasyLocalRepositoryModel localRepository = (EasyLocalRepositoryModel) repositories.getFirst();
        easyLocalRepositoryProvider.getLatestFromRepository(localRepository);
        assertNotNull(easyLocalRepositoryProvider.getRepositoryVersion(localRepository));
    }

    @Test
    public void getRepositoryVersion_AfterModification() throws EasyCoreException {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "local-test-repository"));
        assertNotNull(repositories);
        assertFalse(repositories.isEmpty());
        assertEquals(1, repositories.size());
        EasyLocalRepositoryModel localRepository = (EasyLocalRepositoryModel) repositories.getFirst();
        String version = easyLocalRepositoryProvider.getRepositoryVersion(localRepository);
        easyLocalRepositoryProvider.getLatestFromRepository(localRepository);
        // should always be same version as it refers to the same source
        assertEquals(version, easyLocalRepositoryProvider.getRepositoryVersion(localRepository));
    }

    @After
    public void tearDown() {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "local-test-repository"));
        if (CollectionUtils.isNotEmpty(repositories)) {
            modelService.removeAll(repositories);
        }
    }
}
