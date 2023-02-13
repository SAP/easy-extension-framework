package com.sap.cx.boosters.easy.core.cloudstorage.impl;

import com.microsoft.azure.storage.CloudStorageAccount;
import com.microsoft.azure.storage.blob.*;
import de.hybris.bootstrap.annotations.UnitTest;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.*;

@UnitTest
public class EasyAzureBlobStorageSynchronizerTest {

    private static final Logger LOG = LoggerFactory.getLogger(EasyAzureBlobStorageSynchronizerTest.class);
    private static final String CONNECTIONSTRING = "DefaultEndpointsProtocol=http;AccountName=devstoreaccount1;AccountKey=Eby8vdM02xNOcqFlqUwJPLlmEtlCDXJ1OUzFT50uSRZ6IFsuFq2UVErCz4I6tq/K1SZFPTOtr/KBHBeksoGMGw==;BlobEndpoint=http://127.0.0.1:10000/devstoreaccount1";

    @Test
    public void testDirectoriesFromBlob() throws Exception{
        CloudStorageAccount account = CloudStorageAccount.parse(CONNECTIONSTRING);
        CloudBlobClient blobClient = account.createCloudBlobClient();
        String containerName = "sys-master-easy";
        final CloudBlobContainer container = blobClient.getContainerReference(containerName);
        printBlob(container, "");
    }

    private void printBlob(CloudBlobContainer container, String prefix) throws Exception{

        for (ListBlobItem blobItem : container.listBlobs(prefix)) {
            String blobItemPath = blobItem.getUri().getPath();
            System.out.println(blobItemPath.substring(blobItemPath.indexOf(container.getName()) + container.getName().length() + 1));
            if (blobItem instanceof CloudBlobDirectory) {
                CloudBlobDirectory directory = (CloudBlobDirectory) blobItem;
                String newPrefix = directory.getPrefix();
                printBlob(container, newPrefix);
            }
        }
    }

}