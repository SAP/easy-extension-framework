package com.sap.cx.boosters.easy.core.extension.dao.impl;

import com.sap.cx.boosters.easy.core.extension.dao.EasyExtensionDao;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.platform.servicelayer.internal.dao.DefaultGenericDao;
import de.hybris.platform.servicelayer.search.FlexibleSearchQuery;
import de.hybris.platform.servicelayer.search.SearchResult;

import java.util.List;

import static de.hybris.platform.servicelayer.util.ServicesUtil.validateIfSingleResult;
import static java.lang.String.format;

public class DefaultEasyExtensionDao extends DefaultGenericDao<EasyExtensionModel> implements EasyExtensionDao {

    public DefaultEasyExtensionDao() {
        super(EasyExtensionModel._TYPECODE);
    }

    @Override
    public Integer getMaxPriority() {
        StringBuilder queryBuilder = new StringBuilder("SELECT MAX({").append(EasyExtensionModel.PRIORITY).append("} FROM {").append(EasyExtensionModel._TYPECODE).append("}");
        FlexibleSearchQuery query = new FlexibleSearchQuery(queryBuilder.toString());
        query.setResultClassList(List.of(Integer.class));
        SearchResult<Integer> result = getFlexibleSearchService().search(query);
        List<Integer> priorities = result.getResult();
        validateIfSingleResult(priorities, "No priorities found.", "Multiple priorities found.");
        Integer maxPriority = priorities.get(0);
        if(maxPriority<0){
            return 0;
        }else{
            return maxPriority;
        }
    }
}
