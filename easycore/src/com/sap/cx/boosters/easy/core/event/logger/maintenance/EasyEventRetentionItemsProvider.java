package com.sap.cx.boosters.easy.core.event.logger.maintenance;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyEventRetentionRuleModel;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import com.sap.cx.boosters.easy.core.model.EasyRepositoryModel;
import de.hybris.platform.core.PK;
import de.hybris.platform.core.model.ItemModel;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.retention.ItemToCleanup;
import de.hybris.platform.retention.impl.AbstractCleanupItemsProvider;
import de.hybris.platform.servicelayer.search.FlexibleSearchQuery;
import de.hybris.platform.servicelayer.search.SearchResult;
import org.apache.commons.collections4.CollectionUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class EasyEventRetentionItemsProvider extends AbstractCleanupItemsProvider {

    private static final String WHERE = "} WHERE {";

    private static final String EXTENSION_FROM_EVENTS_QUERY = "SELECT DISTINCT({" + EasyEventModel.EXTENSION + "}) FROM {"
            + EasyEventModel._TYPECODE + WHERE + EasyEventModel.EXTENSION + "} IS NOT NULL";

    private static final String REPOSITORY_FROM_EVENTS_QUERY = "SELECT DISTINCT({" + EasyEventModel.REPOSITORY + "}) FROM {"
            + EasyEventModel._TYPECODE + WHERE + EasyEventModel.EXTENSION + "} IS NULL";


    private static final String EXTENSION_EASY_EVENTS_QUERY = "SELECT {" + ItemModel.PK + "}, {"
            + ItemModel.ITEMTYPE + "} FROM {" + EasyEventModel._TYPECODE + WHERE
            + EasyEventModel.EXTENSION + "} = ?" + EasyEventModel.EXTENSION + " ORDER BY {" + ItemModel.CREATIONTIME + "} DESC";

    private static final String REPOSITORY_EASY_EVENTS_QUERY = "SELECT {" + ItemModel.PK + "}, {"
            + ItemModel.ITEMTYPE + "} FROM {" + EasyEventModel._TYPECODE + WHERE
            + EasyEventModel.EXTENSION + "} IS NULL AND {" + EasyEventModel.REPOSITORY + "} = ?" + EasyEventModel.REPOSITORY + " ORDER BY {" + ItemModel.CREATIONTIME + "} DESC";

    private final EasyEventRetentionRuleModel retentionRule;

    private List<ItemToCleanup> itemsToRetention = null;
    private int currentIndex = 0;

    public EasyEventRetentionItemsProvider(final EasyEventRetentionRuleModel retentionRule) {
        this.retentionRule = retentionRule;
    }

    @Override
    public List<ItemToCleanup> nextItemsForCleanup() {

        if (itemsToRetention == null) {
            validateProviderParams();
            itemsToRetention = new ArrayList<>();
            addItemsToRetentionForExtensions();
            addItemsToRetentionForRepositories();
        }

        int endIndex = currentIndex + batchSize;
        if (endIndex > itemsToRetention.size()) {
            endIndex = itemsToRetention.size();
        }
        if (currentIndex > itemsToRetention.size()) {
            currentIndex = itemsToRetention.size();
        }

        final List<ItemToCleanup> returnList = ImmutableList.copyOf(itemsToRetention.subList(currentIndex, endIndex));
        currentIndex += batchSize;
        return returnList;
    }

    private void addItemsToRetentionForExtensions() {
        final List<EasyExtensionModel> extensions = flexibleSearchService.<EasyExtensionModel>search(EXTENSION_FROM_EVENTS_QUERY).getResult();
        if (CollectionUtils.isNotEmpty(extensions)) {
            for (final EasyExtensionModel extension : extensions) {
                final FlexibleSearchQuery searchQuery = new FlexibleSearchQuery(EXTENSION_EASY_EVENTS_QUERY);
                searchQuery.setResultClassList(Arrays.asList(PK.class, ComposedTypeModel.class));
                searchQuery.addQueryParameter(EasyEventModel.EXTENSION, extension);
                addItemsToCleanups(searchQuery);
            }
        }
    }

    private void addItemsToRetentionForRepositories() {
        final List<EasyRepositoryModel> repositories = flexibleSearchService.<EasyRepositoryModel>search(REPOSITORY_FROM_EVENTS_QUERY).getResult();
        if (CollectionUtils.isNotEmpty(repositories)) {
            for (final EasyRepositoryModel repository : repositories) {
                final FlexibleSearchQuery searchQuery = new FlexibleSearchQuery(REPOSITORY_EASY_EVENTS_QUERY);
                searchQuery.setResultClassList(Arrays.asList(PK.class, ComposedTypeModel.class));
                searchQuery.addQueryParameter(EasyEventModel.REPOSITORY, repository);
                addItemsToCleanups(searchQuery);
            }
        }
    }

    private void addItemsToCleanups(final FlexibleSearchQuery searchQuery) {
        final SearchResult<List<Object>> queryResult = flexibleSearchService.search(searchQuery);
        final List<List<Object>> resultList = queryResult.getResult();
        if (CollectionUtils.isNotEmpty(resultList) && resultList.size() > retentionRule.getItemsToRetain()) {
            itemsToRetention.addAll(resultList.subList(retentionRule.getItemsToRetain(), resultList.size()).stream().map(this::extractItemsFromResult).toList());
        }
    }

    private void validateProviderParams() {
        Preconditions.checkArgument(batchSize != null, "Missing required argument batchSize");
        Preconditions.checkArgument(retentionRule.getItemsToRetain() != null, "Missing required argument itemsToRetain");
        Preconditions.checkArgument(batchSize > 0, "Argument batchSize must be greater than 0");
        Preconditions.checkArgument(retentionRule.getItemsToRetain() > 0, "Argument itemsToRetain must be greater than 0");
    }

}
