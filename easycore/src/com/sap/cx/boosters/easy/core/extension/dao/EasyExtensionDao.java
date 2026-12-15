package com.sap.cx.boosters.easy.core.extension.dao;

import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.platform.servicelayer.internal.dao.GenericDao;

public interface EasyExtensionDao extends GenericDao<EasyExtensionModel> {

    Integer getMaxPriority();

}
