/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.relations.impl;

import com.sap.cx.boosters.easytype.service.relations.EasyRelationAccessRegistry;
import com.sap.cx.boosters.easytype.service.relations.OneToManyRelation;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.jalo.ExtensibleItem;
import de.hybris.platform.jalo.Item;
import de.hybris.platform.jalo.JaloBusinessException;
import de.hybris.platform.jalo.JaloItemNotFoundException;
import de.hybris.platform.jalo.SessionContext;
import de.hybris.platform.jalo.type.AttributeAccess;
import de.hybris.platform.jalo.type.AttributeDescriptor;
import de.hybris.platform.jalo.type.ComposedType;
import de.hybris.platform.jalo.type.TypeManager;
import de.hybris.platform.servicelayer.internal.model.impl.SourceTransformer;
import de.hybris.platform.util.BidirectionalOneToManyHandler;
import de.hybris.platform.util.OneToManyHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The implementation of {@link EasyRelationAccessRegistry}
 */
public class EasyRelationAccessRegistryImpl implements EasyRelationAccessRegistry {

    private static final Logger LOG = LoggerFactory.getLogger(EasyRelationAccessRegistryImpl.class);

    /** SAP Commerce has no method to remove an access from this map */
    private static final String ACCESS_MAP_METHOD = "getFeatureAccessMap";

    private final Map<String, OneToManyRelation> relations = new LinkedHashMap<>();

    private final Set<String> keys = new HashSet<>();

    private SourceTransformer sourceTransformer;

    @Override
    public synchronized void register(final OneToManyRelation relation) {
        relations.put(relation.code(), relation);
        refresh();
    }

    @Override
    public synchronized void unregister(final String relationCode) {
        if (relations.remove(relationCode) != null) {
            refresh();
        }
    }

    @Override
    public synchronized void refresh() {
        final Set<String> current = new HashSet<>();
        relations.values().forEach(relation -> {
            try {
                apply(relation, current);
            } catch (final JaloItemNotFoundException exception) {
                LOG.warn("The relation '{}' has a type or an attribute that does not exist any more.", relation.code(), exception);
            }
        });
        // Not before, because a request in between would get the access of the platform
        keys.removeAll(current);
        if (!keys.isEmpty()) {
            forget(keys);
        }
        keys.clear();
        keys.addAll(current);
        // It remembers which types use the older persistence, see EasyRelationItemModelConverter
        sourceTransformer.resetCache();
    }

    private void apply(final OneToManyRelation relation, final Set<String> current) {
        final String manyType = relation.many().getType();
        final String foreignKey = relation.foreignKey();
        final String order = relation.orderingAttribute();
        // The same arguments as in the classes that SAP Commerce generates
        final OneToManyHandler<Item> collection = new OneToManyHandler<>(manyType, relation.isPartOf(), foreignKey, order, relation.isOrdered(), true,
                relation.typeOfCollection(), relation.conditionQuery());
        final BidirectionalOneToManyHandler<ExtensibleItem> link = new BidirectionalOneToManyHandler<>(manyType, false, foreignKey, order, relation.isOrdered(), true,
                relation.typeOfCollection(), relation.conditionQuery());
        apply(relation.one().getType(), relation.collection(), new CollectionAccess(collection), current);
        apply(manyType, foreignKey, new ForeignKeyAccess(foreignKey, link), current);
    }

    private void apply(final String typeCode, final String qualifier, final AttributeAccess access, final Set<String> current) {
        final ComposedType type = TypeManager.getInstance().getComposedType(typeCode);
        apply(type, qualifier, access, current);
        // The platform asks for the exact type of an item
        type.getAllSubTypes().forEach(subType -> apply(subType, qualifier, access, current));
    }

    private void apply(final ComposedType type, final String qualifier, final AttributeAccess access, final Set<String> current) {
        ItemAccess.register(getTenant(), type.getAttributeDescriptorIncludingPrivate(qualifier), access);
        current.add((type.getCode() + "." + qualifier).toLowerCase(Locale.ROOT));
    }

    /**
     * A later attribute with the same name would still be read and written as the relation.
     */
    private void forget(final Set<String> oldKeys) {
        final Method method = ReflectionUtils.findMethod(Item.class, ACCESS_MAP_METHOD, Tenant.class);
        if (method == null) {
            LOG.warn("SAP Commerce has no method '{}' any more. New attributes with the names of the old ones {} need a restart.", ACCESS_MAP_METHOD, oldKeys);
            return;
        }
        ReflectionUtils.makeAccessible(method);
        if (ReflectionUtils.invokeMethod(method, null, getTenant()) instanceof final Map<?, ?> accesses) {
            accesses.keySet().removeAll(oldKeys);
        }
    }

    public void setSourceTransformer(final SourceTransformer sourceTransformer) {
        this.sourceTransformer = sourceTransformer;
    }

    protected Tenant getTenant() {
        return Registry.getCurrentTenantNoFallback();
    }

    private record CollectionAccess(OneToManyHandler<Item> handler) implements AttributeAccess {

        @Override
        public Object getValue(final SessionContext ctx, final Item item) {
            return handler.getValues(ctx, item);
        }

        @Override
        @SuppressWarnings("unchecked")
        public void setValue(final SessionContext ctx, final Item item, final Object value) {
            handler.setValues(ctx, item, (Collection<Item>) value);
        }
    }

    private record ForeignKeyAccess(String qualifier, BidirectionalOneToManyHandler<ExtensibleItem> handler) implements AttributeAccess {

        @Override
        public Object getValue(final SessionContext ctx, final Item item) {
            return ((ExtensibleItem) item).getProperty(ctx, qualifier);
        }

        @Override
        public void setValue(final SessionContext ctx, final Item item, final Object value) throws JaloBusinessException {
            // Also gives the item its position
            handler.addValue(ctx, (Item) value, (ExtensibleItem) item);
        }
    }

    /**
     * Never created, only a sub class of {@link Item} can call the method.
     */
    private abstract static class ItemAccess extends Item {

        private static void register(final Tenant tenant, final AttributeDescriptor attribute, final AttributeAccess access) {
            internal_registerNonClassAccessorFor(tenant, attribute, access);
        }
    }
}
