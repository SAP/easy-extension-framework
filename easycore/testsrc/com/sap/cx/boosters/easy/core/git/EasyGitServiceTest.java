package com.sap.cx.boosters.easy.core.git;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.helper.EasyConfigurationHelper;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.Status;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.transport.UsernamePasswordCredentialsProvider;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.springframework.util.FileSystemUtils;

import javax.annotation.Resource;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

@IntegrationTest
public class EasyGitServiceTest extends ServicelayerTransactionalTest {

    @Resource
    private EasyGitService easyGitService;

    @Resource
    private EasyConfigurationHelper easyConfigurationHelper;

    private EasyGitRepositoryModel repository;

    @Before
    public void setUp() throws Exception {
        repository = new EasyGitRepositoryModel();
        repository.setCode("test-easy-extension-samples");
        repository.setName("Samples");
        repository.setUrl("https://github.com/SAP-samples/easy-extension-samples.git");
        repository.setLocation("/testeasyextensionsamples");
    }

    @After
    public void tearDown() throws Exception {
        var repositoryPath = Path.of(easyConfigurationHelper.getRepositoryBaseDirectory(), repository.getLocation());
        if (repositoryPath.toFile().exists()) {
            FileSystemUtils.deleteRecursively(repositoryPath);
        }
    }

    @Test
    public void pullRepo() throws EasyCoreException {
        GIT_STATUS gitStatus = easyGitService.pullRepo(repository);
        assertNotNull(gitStatus);
        assertEquals(GIT_STATUS.DONE, gitStatus);
    }

    @Test
    public void getRepo() throws EasyCoreException, GitAPIException {
        GIT_STATUS gitStatus = easyGitService.pullRepo(repository);
        assertNotNull(gitStatus);
        assertEquals(GIT_STATUS.DONE, gitStatus);

        String destinationFolder = Path.of(easyConfigurationHelper.getRepositoryBaseDirectory(), repository.getLocation()).toString();
        var authentication = new UsernamePasswordCredentialsProvider(StringUtils.EMPTY, StringUtils.EMPTY);
        Git git = easyGitService.getRepo(repository.getUrl(), "main", destinationFolder, authentication);

        assertNotNull(git);
        Status status = git.status().call();
        assertNotNull(status);
    }

    @Test
    public void getCommitId() throws EasyCoreException {
        GIT_STATUS gitStatus = easyGitService.pullRepo(repository);
        assertNotNull(gitStatus);
        assertEquals(GIT_STATUS.DONE, gitStatus);
        String commitId = easyGitService.getCommitId(repository.getLocation());
        assertNotNull(commitId);
    }

    @Test
    public void validate() {
        GIT_STATUS gitStatus = easyGitService.validate(repository.getUrl(), "main", StringUtils.EMPTY, StringUtils.EMPTY);
        assertNotNull(gitStatus);
        assertEquals(GIT_STATUS.DONE, gitStatus);
    }
}