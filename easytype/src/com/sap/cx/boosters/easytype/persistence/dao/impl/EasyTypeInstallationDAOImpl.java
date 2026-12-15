package com.sap.cx.boosters.easytype.persistence.dao.impl;

import com.sap.cx.boosters.easytype.model.EasyTypeInstallationModel;
import com.sap.cx.boosters.easytype.persistence.dao.EasyTypeInstallationDAO;
import de.hybris.platform.servicelayer.exceptions.ModelNotFoundException;
import de.hybris.platform.servicelayer.search.FlexibleSearchQuery;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;

import java.util.Optional;

public class EasyTypeInstallationDAOImpl implements EasyTypeInstallationDAO {

    protected static final String SEARCH_EASY_TYPE_INSTALLATION = "SELECT {" + EasyTypeInstallationModel.PK + "} " +
            "FROM {" + EasyTypeInstallationModel._TYPECODE + "}";

    private final FlexibleSearchService flexibleSearchService;

    public EasyTypeInstallationDAOImpl(FlexibleSearchService flexibleSearchService) {
        this.flexibleSearchService = flexibleSearchService;
    }

    protected FlexibleSearchService getFlexibleSearchService() {
        return flexibleSearchService;
    }

    @Override
    public Optional<EasyTypeInstallationModel> getEasyTypeInstallation() {
        Optional<EasyTypeInstallationModel> result;
        try {
            result = Optional.of(getFlexibleSearchService().searchUnique(new FlexibleSearchQuery(SEARCH_EASY_TYPE_INSTALLATION)));
        } catch (ModelNotFoundException e) {
            result = Optional.empty();
        }

        return result;
    }
}
