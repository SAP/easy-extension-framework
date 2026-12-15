package com.sap.cx.boosters.easy.core.extension.dao.impl;

import com.sap.cx.boosters.easy.core.extension.dao.EasyExtensionDao;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.platform.servicelayer.internal.dao.DefaultGenericDao;
import de.hybris.platform.servicelayer.search.FlexibleSearchQuery;
import de.hybris.platform.servicelayer.search.SearchResult;

import java.util.List;
import java.util.Objects;

public class DefaultEasyExtensionDao extends DefaultGenericDao<EasyExtensionModel> implements EasyExtensionDao {

    public DefaultEasyExtensionDao() {
        super(EasyExtensionModel._TYPECODE);
    }

    @Override
    public Integer getMaxPriority() {
        final FlexibleSearchQuery query = new FlexibleSearchQuery("SELECT MAX({" + EasyExtensionModel.PRIORITY + "}) FROM {" + EasyExtensionModel._TYPECODE + "}");
        query.setResultClassList(List.of(Integer.class));
        final SearchResult<Integer> result = getFlexibleSearchService().search(query);
        final Integer maxPriority = result.getResult().stream().filter(Objects::nonNull).findAny().orElse(-1);

        if (maxPriority < 0) {
            return 0;
        } else {
            return maxPriority;
        }
    }
}
