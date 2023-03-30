package com.sap.cx.boosters.easy.core.repository.provider.impl;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerBaseTest;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.collections.CollectionUtils;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import javax.annotation.Resource;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

@IntegrationTest
public class EasyGitRepositoryProviderTest extends ServicelayerBaseTest {

    private static final String REPO_URL = "https://github.com/YannickRobin/easy_extensions_demo";

    private static final String REPO_BRANCH = "main";

    @Resource
    private EasyRepositoryProvider easyGitRepositoryProvider;

    @Resource
    private ModelService modelService;

    @Resource
    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    @Resource
    private EasyCoreHelper easyCoreHelper;

    @Resource
    private ConfigurationService configurationService;

    @Before
    public void setUp() throws Exception {

        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "git-test-repository"));
        if (CollectionUtils.isEmpty(repositories)) {
            EasyGitRepositoryModel gitRepository = modelService.create(EasyGitRepositoryModel.class);
            gitRepository.setCode("git-test-repository");
            gitRepository.setName("Git Test Repository");
            gitRepository.setUrl(REPO_URL);
            gitRepository.setBranch(REPO_BRANCH);

            modelService.save(gitRepository);
        }
    }

    @After
    public void tearDown() {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "git-test-repository"));
        if (CollectionUtils.isNotEmpty(repositories)) {
            modelService.removeAll(repositories);
        }
    }

    @Test
    public void getLatestFromRepository() throws EasyCoreException {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "git-test-repository"));
        assertNotNull(repositories);
        assertFalse(repositories.isEmpty());
        assertEquals(1, repositories.size());
        EasyGitRepositoryModel gitRepository = (EasyGitRepositoryModel) repositories.get(0);

        easyGitRepositoryProvider.getLatestFromRepository(gitRepository);

        Path repositoryPath = Path.of(easyCoreHelper.getRepositoryBaseDirectory(), easyCoreHelper.sanitize("git-test-repository"));
        assertTrue(repositoryPath.toFile().exists());
    }

    @Test
    public void validateRepository() throws EasyCoreException {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "git-test-repository"));
        assertNotNull(repositories);
        assertFalse(repositories.isEmpty());
        assertEquals(1, repositories.size());
        easyGitRepositoryProvider.validateRepository(repositories.get(0));
    }

    @Test
    public void getRepositoryVersion() throws EasyCoreException {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "git-test-repository"));
        assertNotNull(repositories);
        assertFalse(repositories.isEmpty());
        assertEquals(1, repositories.size());
        EasyGitRepositoryModel gitRepository = (EasyGitRepositoryModel) repositories.get(0);
        easyGitRepositoryProvider.getLatestFromRepository(gitRepository);
        assertNotNull(easyGitRepositoryProvider.getRepositoryVersion(gitRepository.getLocation()));
    }

    @Test(expected = EasyCoreException.class)
    public void calculateRepositoryHash_UnknownLocation() throws EasyCoreException {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "git-test-repository"));
        EasyGitRepositoryModel gitRepository = (EasyGitRepositoryModel) repositories.get(0);
        easyGitRepositoryProvider.getLatestFromRepository(gitRepository);
        gitRepository.setLocation("unknown");
        easyGitRepositoryProvider.calculateRepositoryHash(gitRepository);
    }

    @Test
    public void calculateRepositoryHash() throws EasyCoreException {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "git-test-repository"));
        assertNotNull(repositories);
        assertFalse(repositories.isEmpty());
        assertEquals(1, repositories.size());
        EasyGitRepositoryModel gitRepository = (EasyGitRepositoryModel) repositories.get(0);
        easyGitRepositoryProvider.getLatestFromRepository(gitRepository);
        assertNotNull(easyGitRepositoryProvider.calculateRepositoryHash(gitRepository));
    }

    @Test
    public void isRepositoryHashValid_HashDisabled() throws EasyCoreException {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "git-test-repository"));
        assertNotNull(repositories);
        assertFalse(repositories.isEmpty());
        assertEquals(1, repositories.size());
        EasyGitRepositoryModel gitRepository = (EasyGitRepositoryModel) repositories.get(0);
        easyGitRepositoryProvider.getLatestFromRepository(gitRepository);

        configurationService.getConfiguration().setProperty(EasyGitRepositoryProvider.REPOSITORY_CHECKHASH_ENABLED, "false");

        assertTrue(easyGitRepositoryProvider.isRepositoryHashValid(gitRepository));
    }

    @Test
    public void isRepositoryHashValid_InvalidHash() throws EasyCoreException {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "git-test-repository"));
        assertNotNull(repositories);
        assertFalse(repositories.isEmpty());
        assertEquals(1, repositories.size());
        EasyGitRepositoryModel gitRepository = (EasyGitRepositoryModel) repositories.get(0);
        easyGitRepositoryProvider.getLatestFromRepository(gitRepository);

        configurationService.getConfiguration().setProperty(String.format(EasyGitRepositoryProvider.REPOSITORY_HASH_PROPERTY_KEY_PATTERN, gitRepository.getCode()), "unknown");
        configurationService.getConfiguration().setProperty(EasyGitRepositoryProvider.REPOSITORY_CHECKHASH_ENABLED, "true");

        assertFalse(easyGitRepositoryProvider.isRepositoryHashValid(gitRepository));
    }

    @Test
    public void isRepositoryHashValid() throws EasyCoreException {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "git-test-repository"));
        assertNotNull(repositories);
        assertFalse(repositories.isEmpty());
        assertEquals(1, repositories.size());
        EasyGitRepositoryModel gitRepository = (EasyGitRepositoryModel) repositories.get(0);
        easyGitRepositoryProvider.getLatestFromRepository(gitRepository);

        String calculatedHash = easyGitRepositoryProvider.calculateRepositoryHash(gitRepository);

        configurationService.getConfiguration().setProperty(String.format(EasyGitRepositoryProvider.REPOSITORY_HASH_PROPERTY_KEY_PATTERN, gitRepository.getCode()), calculatedHash);
        configurationService.getConfiguration().setProperty(EasyGitRepositoryProvider.REPOSITORY_CHECKHASH_ENABLED, "true");

        assertTrue(easyGitRepositoryProvider.isRepositoryHashValid(gitRepository));
    }
}