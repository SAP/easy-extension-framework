package com.sap.cx.boosters.easy.core.repository.provider.impl;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.helper.EasyCoreHelper;
import com.sap.cx.boosters.easy.core.helper.impl.DefaultEasyCoreHelper;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerBaseTest;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.collections4.CollectionUtils;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import jakarta.annotation.Resource;
import jakarta.validation.ValidationException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.*;

@IntegrationTest
public class EasyGitRepositoryProviderTest extends ServicelayerBaseTest {

    private static final String REPO_URL = "https://github.com/YannickRobin/easy_extensions_demo";

    private static final String REPO_BRANCH = "main";

    @Resource
    private EasyRepositoryProvider<EasyGitRepositoryModel> easyGitRepositoryProvider;

    @Resource
    private ModelService modelService;

    @Resource
    private GenericDao<EasyRepositoryModel> repositoryGenericDao;

    @Resource
    private EasyCoreHelper easyCoreHelper;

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

        List<EasyRepositoryModel> repositories2 = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "git-test-repository2"));
        if (CollectionUtils.isEmpty(repositories2)) {
            EasyGitRepositoryModel gitRepository = modelService.create(EasyGitRepositoryModel.class);
            gitRepository.setCode("git-test-repository2");
            gitRepository.setName("Git Test Repository2");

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

        List<EasyRepositoryModel> repositories2 = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "git-test-repository2"));
        if (CollectionUtils.isNotEmpty(repositories2)) {
            modelService.removeAll(repositories2);
        }
    }

    @Test
    public void getLatestFromRepository() throws EasyCoreException {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "git-test-repository"));
        assertNotNull(repositories);
        assertFalse(repositories.isEmpty());
        assertEquals(1, repositories.size());
        EasyGitRepositoryModel gitRepository = (EasyGitRepositoryModel) repositories.getFirst();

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
        easyGitRepositoryProvider.repositoryExists((EasyGitRepositoryModel) repositories.getFirst());
    }

    @Test
    public void getRepositoryVersion() throws EasyCoreException {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "git-test-repository"));
        assertNotNull(repositories);
        assertFalse(repositories.isEmpty());
        assertEquals(1, repositories.size());
        EasyGitRepositoryModel gitRepository = (EasyGitRepositoryModel) repositories.getFirst();
        easyGitRepositoryProvider.getLatestFromRepository(gitRepository);
        assertNotNull(easyGitRepositoryProvider.getRepositoryVersion(gitRepository));
    }

    @Test
    public void calculateRepositoryHash() throws EasyCoreException {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "git-test-repository"));
        assertNotNull(repositories);
        assertFalse(repositories.isEmpty());
        assertEquals(1, repositories.size());
        EasyGitRepositoryModel gitRepository = (EasyGitRepositoryModel) repositories.getFirst();
        easyGitRepositoryProvider.getLatestFromRepository(gitRepository);
        setCheckHashValidation(true);
        assertNotNull(easyGitRepositoryProvider.calculateRepositoryHash(gitRepository));
    }

    private void setCheckHashValidation(boolean flag) {
        DefaultEasyCoreHelper defaultEasyCoreHelper = (DefaultEasyCoreHelper) easyCoreHelper;
        defaultEasyCoreHelper.setEasyRepositoryCheckHashEnabled(flag);
    }

    @Test
    public void validateRepositoryHashValid_HashDisabled() throws EasyCoreException {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "git-test-repository"));
        assertNotNull(repositories);
        assertFalse(repositories.isEmpty());
        assertEquals(1, repositories.size());
        EasyGitRepositoryModel gitRepository = (EasyGitRepositoryModel) repositories.getFirst();
        easyGitRepositoryProvider.getLatestFromRepository(gitRepository);

        setCheckHashValidation(false);
        easyGitRepositoryProvider.validateRepositoryHash(gitRepository);
    }

    @Test(expected = ValidationException.class)
    public void validateRepositoryHashValid_InvalidHash() throws EasyCoreException {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "git-test-repository2"));
        assertNotNull(repositories);
        assertFalse(repositories.isEmpty());
        assertEquals(1, repositories.size());
        EasyGitRepositoryModel gitRepository = (EasyGitRepositoryModel) repositories.getFirst();
        easyGitRepositoryProvider.getLatestFromRepository(gitRepository);

        setCheckHashValidation(true);

        easyGitRepositoryProvider.validateRepositoryHash(gitRepository);
    }

    @Test
    public void validateRepositoryHash() throws EasyCoreException {
        List<EasyRepositoryModel> repositories = repositoryGenericDao.find(Collections.singletonMap(EasyRepositoryModel.CODE, "git-test-repository"));
        assertNotNull(repositories);
        assertFalse(repositories.isEmpty());
        assertEquals(1, repositories.size());
        EasyGitRepositoryModel gitRepository = (EasyGitRepositoryModel) repositories.getFirst();
        easyGitRepositoryProvider.getLatestFromRepository(gitRepository);

        setCheckHashValidation(true);

        easyGitRepositoryProvider.validateRepositoryHash(gitRepository);
    }
}
