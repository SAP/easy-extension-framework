package com.sap.cx.boosters.easy.core.cloudstorage;

import java.io.File;

public interface CloudStorageSynchronizer {

    void synchronizeToBlobStorage(File source);

    void cleanUpEasyBlobContainer();

    void synchronizeFromBlobStorage(File target);

}
