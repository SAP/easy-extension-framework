package com.sap.cx.boosters.easy.core.repository.provider;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;

public interface EasyRepositoryProvider {
    <T> void getLatestFromRepository(T repository) throws EasyCoreException;

    <T> void validateRepository(T repository) throws EasyCoreException;

    <T> String getRepositoryVersion(String location);
}
