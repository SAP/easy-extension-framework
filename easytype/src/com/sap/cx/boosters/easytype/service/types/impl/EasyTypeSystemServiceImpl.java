/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.types.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import com.sap.cx.boosters.easytype.collections.data.Collection;
import com.sap.cx.boosters.easytype.enums.data.EnumType;
import com.sap.cx.boosters.easytype.items.data.ItemType;
import com.sap.cx.boosters.easytype.map.data.MapType;
import com.sap.cx.boosters.easytype.persistence.data.AbstractEasyType;
import com.sap.cx.boosters.easytype.persistence.data.EasyTypeDefinition;
import com.sap.cx.boosters.easytype.persistence.data.IndexType;
import com.sap.cx.boosters.easytype.relations.data.ElementType;
import com.sap.cx.boosters.easytype.relations.data.Relation;
import com.sap.cx.boosters.easytype.service.EasyTypeService;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import com.sap.cx.boosters.easytype.service.itemtype.EasyDynamicAttributeService;
import com.sap.cx.boosters.easytype.service.itemtype.EasyIndexService;
import com.sap.cx.boosters.easytype.service.relations.EasyRelationAccessRegistry;
import com.sap.cx.boosters.easytype.service.relations.EasyRelationService;
import com.sap.cx.boosters.easytype.service.relations.OneToManyRelation;
import com.sap.cx.boosters.easytype.service.types.EasyTypeSystemService;
import de.hybris.platform.core.model.enumeration.EnumerationMetaTypeModel;
import de.hybris.platform.core.model.type.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The type Easy type service.
 */
public class EasyTypeSystemServiceImpl implements EasyTypeSystemService {

    private static final Logger LOG = LoggerFactory.getLogger(EasyTypeSystemServiceImpl.class);

    /**
     * Shared, thread-safe ObjectMapper instance reused across all {@link #getDefinition(Path)} calls.
     * ObjectMapper is thread-safe after initial configuration, so a single static instance is sufficient
     * and avoids allocating a new heavyweight object on every invocation.
     */
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private EasyTypeService<EnumType, EnumerationMetaTypeModel> easyEnumService;

    private EasyTypeService<Collection, CollectionTypeModel> easyCollectionService;

    private EasyTypeService<ItemType, ComposedTypeModel> easyItemTypeService;

    private EasyTypeService<MapType, MapTypeModel> easyMapTypeService;

    private EasyRelationService easyRelationsService;

    private EasyRelationAccessRegistry easyRelationAccessRegistry;

    private EasyIndexService easyIndexService;

    private EasyDynamicAttributeService easyDynamicAttributeService;

    private EasyTypesRegistry easyTypesRegistry;


    @Override
    public void createOrUpdateEasyTypes(Path easyTypesJSONPath) {
        try {
            EasyTypeDefinition definition = getDefinition(easyTypesJSONPath);

            Objects.requireNonNullElse(definition.getEnumtypes(), Collections.<EnumType>emptySet()).forEach(type -> this.processCreateOrUpdate(type, easyEnumService));
            Objects.requireNonNullElse(definition.getCollectiontypes(), Collections.<Collection>emptySet()).forEach(type -> this.processCreateOrUpdate(type, easyCollectionService));
            Objects.requireNonNullElse(definition.getMaptypes(), Collections.<MapType>emptySet()).forEach(type -> this.processCreateOrUpdate(type, easyMapTypeService));
            final List<ItemType> indexesOnRelations = this.takeIndexesOnRelations(definition);
            Objects.requireNonNullElse(definition.getItemtypes(), Collections.<ItemType>emptySet()).forEach(type -> this.processCreateOrUpdate(type, easyItemTypeService));
            Objects.requireNonNullElse(definition.getRelations(), Collections.<Relation>emptySet()).forEach(type -> this.processCreateOrUpdate(type, easyRelationsService));
            indexesOnRelations.forEach(easyIndexService::createIndexes);
        } catch (IOException e) {
            throw new EasySystemException("Error occurred while processing easy types.", e);
        }
    }

    /**
     * The foreign key of a one-to-many relation is an attribute that does not exist before the relation.
     *
     * @return the types with these indexes only, the definition does not have them any more
     */
    private List<ItemType> takeIndexesOnRelations(final EasyTypeDefinition definition) {
        final Set<String> foreignKeys = Objects.requireNonNullElse(definition.getRelations(), Collections.<Relation>emptySet()).stream().filter(OneToManyRelation::isOneToMany)
                .map(OneToManyRelation::of).map(relation -> relation.many().getType() + "." + relation.foreignKey()).collect(Collectors.toSet());
        final List<ItemType> later = new ArrayList<>();
        for (final ItemType type : Objects.requireNonNullElse(definition.getItemtypes(), Collections.<ItemType>emptySet())) {
            final Map<Boolean, List<IndexType>> indexes = Objects.requireNonNullElse(type.getIndexes(), List.<IndexType>of()).stream()
                    .collect(Collectors.partitioningBy(index -> index.getKeys() != null && index.getKeys().stream().anyMatch(key -> foreignKeys.contains(type.getCode() + "." + key.getAttribute()))));
            if (!indexes.get(true).isEmpty()) {
                final ItemType onRelations = new ItemType();
                onRelations.setCode(type.getCode());
                onRelations.setIndexes(indexes.get(true));
                later.add(onRelations);
                type.setIndexes(indexes.get(false));
            }
        }
        return later;
    }

    @Override
    public void removeUnusedRelations(final Path installed, final Path next) {
        try {
            easyRelationsService.removeUnused(getDefinitionIfExists(installed), getDefinitionIfExists(next));
        } catch (final IOException exception) {
            throw new EasySystemException("Error occurred while removing relations.", exception);
        }
    }

    @Override
    public void removeUnusedDynamicAttributes(final Path installed, final Path next) {
        try {
            easyDynamicAttributeService.removeUnused(getDefinitionIfExists(installed), getDefinitionIfExists(next));
        } catch (final IOException exception) {
            throw new EasySystemException("Error occurred while removing dynamic attributes.", exception);
        }
    }

    @Override
    public void refreshAttributes(final Path easyTypesJSONPath) {
        // A type of this extension can be a new sub type of one that has a relation from another extension
        easyRelationAccessRegistry.refresh();
        try {
            final EasyTypeDefinition definition = getDefinitionIfExists(easyTypesJSONPath);
            if (definition != null) {
                getTypesWithAttributes(definition).forEach(easyTypesRegistry::refreshAttributes);
            }
        } catch (final IOException exception) {
            LOG.warn("Can't read '{}'. Models of its types may keep their old attributes on this node until a restart.", easyTypesJSONPath, exception);
        }
    }

    private static Set<String> getTypesWithAttributes(final EasyTypeDefinition definition) {
        final Stream<String> itemTypes = Objects.requireNonNullElse(definition.getItemtypes(), Collections.<ItemType>emptySet()).stream().map(ItemType::getCode);
        final Stream<String> ends = Objects.requireNonNullElse(definition.getRelations(), Collections.<Relation>emptySet()).stream()
                .flatMap(relation -> Stream.of(relation.getSourceElement(), relation.getTargetElement())).filter(Objects::nonNull).map(ElementType::getType);
        return Stream.concat(itemTypes, ends).filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private EasyTypeDefinition getDefinitionIfExists(final Path easyTypesJSONPath) throws IOException {
        return easyTypesJSONPath != null && Files.exists(easyTypesJSONPath) ? getDefinition(easyTypesJSONPath) : null;
    }

    /**
     * Delegates the creation-or-update of a single easy type to the appropriate {@link EasyTypeService}.
     * <p>
     * Failures are logged and swallowed so that one failing type does not block the processing of
     * subsequent types.  A future improvement should introduce a limited-retry queue that re-attempts
     * failed types after all other types have been processed (e.g. to handle forward-reference
     * ordering issues between dependent types).
     * </p>
     *
     * @param type    the easy type definition to process
     * @param service the service responsible for creating / updating this kind of type
     * @param <T>     the concrete easy type bean class
     * @param <M>     the corresponding SAP Commerce {@link TypeModel} subclass
     */
    private <T extends AbstractEasyType, M extends TypeModel> void processCreateOrUpdate(T type, EasyTypeService<T, M> service) {
        try {
            service.createOrUpdate(type);
        } catch (EasyCoreException exception) {
            // Possible Improvement - Introduce a retry queue with a limited number of retries and process after all other types
            LOG.error("Failed to process easy type '{}'", type.getCode(), exception);
        }
    }

    @Override
    public EasyTypeDefinition getDefinition(Path pathToEasyTypesConfig) throws IOException {
        LOG.debug("Serializing the easy type definitions ...");
        return OBJECT_MAPPER.readValue(pathToEasyTypesConfig.toFile(), EasyTypeDefinition.class);
    }

    public void setEasyEnumService(EasyTypeService<EnumType, EnumerationMetaTypeModel> easyEnumService) {
        this.easyEnumService = easyEnumService;
    }

    public void setEasyCollectionService(EasyTypeService<Collection, CollectionTypeModel> easyCollectionService) {
        this.easyCollectionService = easyCollectionService;
    }

    public void setEasyItemTypeService(EasyTypeService<ItemType, ComposedTypeModel> easyItemTypeService) {
        this.easyItemTypeService = easyItemTypeService;
    }

    public void setEasyMapTypeService(EasyTypeService<MapType, MapTypeModel> easyMapTypeService) {
        this.easyMapTypeService = easyMapTypeService;
    }

    public void setEasyDynamicAttributeService(final EasyDynamicAttributeService easyDynamicAttributeService) {
        this.easyDynamicAttributeService = easyDynamicAttributeService;
    }

    public void setEasyTypesRegistry(final EasyTypesRegistry easyTypesRegistry) {
        this.easyTypesRegistry = easyTypesRegistry;
    }

    public void setEasyRelationsService(EasyRelationService easyRelationsService) {
        this.easyRelationsService = easyRelationsService;
    }

    public void setEasyRelationAccessRegistry(final EasyRelationAccessRegistry easyRelationAccessRegistry) {
        this.easyRelationAccessRegistry = easyRelationAccessRegistry;
    }

    public void setEasyIndexService(final EasyIndexService easyIndexService) {
        this.easyIndexService = easyIndexService;
    }
}
