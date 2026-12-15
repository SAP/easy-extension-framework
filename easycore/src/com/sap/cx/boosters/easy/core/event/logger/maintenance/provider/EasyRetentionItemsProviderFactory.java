package com.sap.cx.boosters.easy.core.event.logger.maintenance.provider;

import com.sap.cx.boosters.easy.core.event.logger.maintenance.EasyEventRetentionItemsProvider;
import com.sap.cx.boosters.easy.core.model.EasyEventRetentionRuleModel;
import de.hybris.platform.processing.model.AbstractRetentionRuleModel;
import de.hybris.platform.retention.RetentionItemsProvider;
import de.hybris.platform.retention.RetentionItemsProviderFactory;
import de.hybris.platform.retention.RetentionRequestParams;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;

public class EasyRetentionItemsProviderFactory extends RetentionItemsProviderFactory {

    private FlexibleSearchService flexibleSearchService;

    @Override
    public RetentionItemsProvider create(final RetentionRequestParams request) {
        final AbstractRetentionRuleModel rule = request.getRetentionRule();
        if(rule instanceof EasyEventRetentionRuleModel easyRetentionRule){
            final EasyEventRetentionItemsProvider provider = new EasyEventRetentionItemsProvider(easyRetentionRule);
            provider.setFlexibleSearchService(this.flexibleSearchService);
            provider.setBatchSize(request.getBatchSize());
            return provider;
        }else {
            return super.create(request);
        }
    }

    @Override
    public void setFlexibleSearchService(final FlexibleSearchService flexibleSearchService) {
        this.flexibleSearchService = flexibleSearchService;
        super.setFlexibleSearchService(flexibleSearchService);
    }
}
