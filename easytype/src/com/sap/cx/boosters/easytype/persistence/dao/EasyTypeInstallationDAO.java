package com.sap.cx.boosters.easytype.persistence.dao;

import com.sap.cx.boosters.easytype.model.EasyTypeInstallationModel;

import java.util.Optional;

public interface EasyTypeInstallationDAO {

    Optional<EasyTypeInstallationModel> getEasyTypeInstallation();
}
