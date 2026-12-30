/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.git.impl;

import com.sap.cx.boosters.easy.core.constants.EasyCoreConstants.GIT_STATUS;
import com.sap.cx.boosters.easy.core.helper.EasyConfigurationHelper;
import com.sap.cx.boosters.easy.core.model.EasyGitRepositoryModel;
import de.hybris.bootstrap.annotations.UnitTest;
import org.apache.commons.io.FileUtils;
import org.eclipse.jgit.api.Git;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Uses real Git repositories in a temporary directory. */
@UnitTest
class DefaultEasyGitServiceTest {

    private static final String FILE = "easy.json";

    @TempDir
    Path directory;

    private final DefaultEasyGitService service = new DefaultEasyGitService();
    private final EasyGitRepositoryModel repository = mock(EasyGitRepositoryModel.class);
    private Path remote;
    private Path checkout;

    @BeforeEach
    void setUp() throws Exception {
        remote = directory.resolve("remote");
        checkout = directory.resolve("checkouts/shop");
        final EasyConfigurationHelper configuration = mock(EasyConfigurationHelper.class);
        when(configuration.getRepositoryBaseDirectory()).thenReturn(directory.resolve("checkouts").toString());
        service.setEasyConfigurationHelper(configuration);
        when(repository.getUrl()).thenReturn(remote.toUri().toString());
        when(repository.getBranch()).thenReturn("main");
        when(repository.getLocation()).thenReturn("shop");
        newRemote("first");
        assertEquals(GIT_STATUS.DONE, service.pullRepo(repository));
    }

    @Test
    void newCommitIsPulled() throws Exception {
        try (Git git = Git.open(remote.toFile())) {
            commit(git, "second");
        }

        assertEquals(GIT_STATUS.DONE, service.pullRepo(repository));
        assertEquals("second", Files.readString(checkout.resolve(FILE)));
    }

    @Test
    void rewrittenHistoryReplacesTheCheckout() throws Exception {
        try (Git git = Git.open(remote.toFile())) {
            Files.writeString(remote.resolve(FILE), "rewritten");
            git.add().addFilepattern(".").call();
            git.commit().setAmend(true).setMessage("rewritten").setSign(false).call();
        }

        assertEquals(GIT_STATUS.DONE, service.pullRepo(repository));
        assertEquals("rewritten", Files.readString(checkout.resolve(FILE)));
        assertEquals(headOfRemote(), service.getCommitId("shop"));
    }

    @Test
    void otherRepositoryAtTheSameAddressReplacesTheCheckout() throws Exception {
        // Another node of the cluster keeps its checkout when a repository is removed and added again
        FileUtils.deleteDirectory(remote.toFile());
        newRemote("other");

        assertEquals(GIT_STATUS.DONE, service.pullRepo(repository));
        assertEquals("other", Files.readString(checkout.resolve(FILE)));
    }

    @Test
    void localChangeIsDiscardedAndRemovedFileIsGone() throws Exception {
        Files.writeString(checkout.resolve(FILE), "changed");
        try (Git git = Git.open(remote.toFile())) {
            git.rm().addFilepattern("old.txt").call();
            git.commit().setMessage("removed").setSign(false).call();
        }

        assertEquals(GIT_STATUS.DONE, service.pullRepo(repository));
        assertEquals("first", Files.readString(checkout.resolve(FILE)));
        assertFalse(Files.exists(checkout.resolve("old.txt")));
    }

    @Test
    void branchCanBeChangedAndChangedBack() throws Exception {
        try (Git git = Git.open(remote.toFile())) {
            git.checkout().setCreateBranch(true).setName("next").call();
            commit(git, "next");
            git.checkout().setName("main").call();
            commit(git, "second");
        }

        when(repository.getBranch()).thenReturn("next");
        assertEquals(GIT_STATUS.DONE, service.pullRepo(repository));
        assertEquals("next", Files.readString(checkout.resolve(FILE)));

        when(repository.getBranch()).thenReturn("main");
        assertEquals(GIT_STATUS.DONE, service.pullRepo(repository));
        assertEquals("second", Files.readString(checkout.resolve(FILE)));
        assertEquals(headOfRemote(), service.getCommitId("shop"));
    }

    @Test
    void branchReplacesARelease() throws Exception {
        try (Git git = Git.open(remote.toFile())) {
            git.tag().setName("v1").setAnnotated(false).call();
            commit(git, "second");
        }
        assertEquals(GIT_STATUS.DONE, service.pullRelease(remote.toUri().toString(), "v1", "shop", null, null));
        assertEquals("first", Files.readString(checkout.resolve(FILE)));

        assertEquals(GIT_STATUS.DONE, service.pullRepo(repository));
        assertEquals("second", Files.readString(checkout.resolve(FILE)));
    }

    @Test
    void newAddressIsUsedAlsoWhenTheOldOneIsGone() throws Exception {
        FileUtils.deleteDirectory(remote.toFile());
        remote = directory.resolve("moved");
        newRemote("moved");
        try (Git git = Git.open(remote.toFile())) {
            git.branchRename().setNewName("next").call();
        }
        when(repository.getUrl()).thenReturn(remote.toUri().toString());
        when(repository.getBranch()).thenReturn("next");

        assertEquals(GIT_STATUS.DONE, service.pullRepo(repository));
        assertEquals("moved", Files.readString(checkout.resolve(FILE)));
    }

    @Test
    void missingBranchIsReported() throws Exception {
        try (Git git = Git.open(remote.toFile())) {
            git.branchRename().setNewName("renamed").call();
        }

        assertEquals(GIT_STATUS.BRANCH_NOT_FOUND, service.pullRepo(repository));
    }

    private void newRemote(final String content) throws Exception {
        try (Git git = Git.init().setDirectory(remote.toFile()).setInitialBranch("main").call()) {
            Files.writeString(remote.resolve("old.txt"), "old");
            commit(git, content);
        }
    }

    private void commit(final Git git, final String content) throws Exception {
        Files.writeString(remote.resolve(FILE), content);
        git.add().addFilepattern(".").call();
        git.commit().setMessage(content).setAuthor("Test", "test@example.com").setCommitter("Test", "test@example.com").setSign(false).call();
    }

    private String headOfRemote() throws Exception {
        try (Git git = Git.open(remote.toFile())) {
            return git.getRepository().resolve("HEAD").abbreviate(7).name();
        }
    }
}
