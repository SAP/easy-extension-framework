package com.sap.cx.boosters.easy.core.repository.service;

import com.sap.cx.boosters.easy.core.data.EasyRepository;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import com.sap.cx.boosters.easy.core.repository.provider.EasyRepositoryProvider;
import com.sap.cx.boosters.easycore.data.EasyExtensionActionParameters;

import java.util.List;

public interface EasyRepositoryService {

    /**
     * Updates the repository with details of extensions and location
     *
     * @param code the code
     *
     * @throws EasyCoreException the easy core exception
     */
    void updateRepository(String code) throws EasyCoreException;


    EasyRepositoryProvider getRepositoryProvider(String type);

    String getRepositoryVersion(EasyRepositoryModel repository);

    List<EasyRepository> getRepositories();

    EasyRepository getRepositoryForCode(String code);

    void installExtensions(EasyRepositoryModel repository,
                           EasyExtensionActionParameters parameters, boolean onlyInstalled) throws EasyCoreException;
}
