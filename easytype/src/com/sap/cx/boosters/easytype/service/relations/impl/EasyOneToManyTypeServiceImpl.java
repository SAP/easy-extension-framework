/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.relations.impl;

import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.service.relations.EasyOneToManyTypeService;
import com.sap.cx.boosters.easytype.service.relations.OneToManyRelation;
import de.hybris.platform.core.model.type.AttributeDescriptorModel;
import de.hybris.platform.core.model.type.CollectionTypeModel;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.core.model.type.RelationDescriptorModel;
import de.hybris.platform.core.model.type.RelationMetaTypeModel;
import de.hybris.platform.jalo.JaloItemNotFoundException;
import de.hybris.platform.jalo.type.AttributeDescriptor;
import de.hybris.platform.jalo.type.CollectionType;
import de.hybris.platform.jalo.type.RelationDescriptor;
import de.hybris.platform.jalo.type.TypeManager;
import de.hybris.platform.persistence.type.AttributeDescriptorRemote;
import de.hybris.platform.persistence.type.ComposedTypeRemote;
import de.hybris.platform.persistence.type.TypeManagerEJB;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.search.FlexibleSearchQuery;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import de.hybris.platform.servicelayer.type.TypeService;
import de.hybris.platform.tx.Transaction;
import de.hybris.platform.tx.TransactionBody;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * The implementation of {@link EasyOneToManyTypeService}. It creates the same types as a system update of SAP Commerce.
 */
public class EasyOneToManyTypeServiceImpl implements EasyOneToManyTypeService {

    private static final Logger LOG = LoggerFactory.getLogger(EasyOneToManyTypeServiceImpl.class);

    /** The modifiers that a definition can set, the platform adds others */
    private static final int COMPARED_MODIFIERS = AttributeDescriptor.READ_FLAG | AttributeDescriptor.WRITE_FLAG | AttributeDescriptor.REMOVE_FLAG
            | AttributeDescriptor.OPTIONAL_FLAG | AttributeDescriptor.PARTOF_FLAG | AttributeDescriptor.INITIAL_FLAG;

    private TypeService typeService;

    private ModelService modelService;

    private FlexibleSearchService flexibleSearchService;

    @Override
    public Optional<RelationMetaTypeModel> find(final String code) {
        try {
            return typeService.getTypeForCode(code) instanceof final RelationMetaTypeModel relationType && isOneToMany(relationType)
                    && EasytypeConstants.EXTENSIONNAME.equals(relationType.getExtensionName()) ? Optional.of(relationType) : Optional.empty();
        } catch (final UnknownIdentifierException exception) {
            return Optional.empty();
        }
    }

    private static boolean isOneToMany(final RelationMetaTypeModel relationType) {
        // Only the items of a many-to-many relation have a table
        return BooleanUtils.isTrue(relationType.getAbstract());
    }

    @Override
    public boolean matches(final RelationMetaTypeModel relationType, final OneToManyRelation relation) {
        final RelationDescriptorModel foreignKey = relation.sourceIsOne() ? relationType.getTargetAttribute() : relationType.getSourceAttribute();
        final RelationDescriptorModel collection = relation.sourceIsOne() ? relationType.getSourceAttribute() : relationType.getTargetAttribute();
        if (foreignKey == null || collection == null || !(collection.getAttributeType() instanceof final CollectionTypeModel collectionType)) {
            return false;
        }
        final AttributeDescriptorModel ordering = relationType.getOrderingAttribute();
        return isAttribute(foreignKey, relation.many().getType(), relation.foreignKey())
                && relation.one().getType().equals(foreignKey.getAttributeType().getCode())
                && hasModifiers(foreignKey, relation.foreignKeyModifiers(), COMPARED_MODIFIERS | AttributeDescriptor.SEARCH_FLAG)
                && BooleanUtils.isTrue(foreignKey.getUnique()) == relation.isUnique()
                && isAttribute(collection, relation.one().getType(), relation.collection())
                && relation.many().getType().equals(collectionType.getElementType().getCode())
                && hasModifiers(collection, relation.collectionModifiers(), COMPARED_MODIFIERS)
                && toInt(collectionType) == relation.typeOfCollection()
                && BooleanUtils.isTrue(collection.getOrdered()) == relation.isOrdered()
                && Objects.equals(ordering == null ? null : ordering.getQualifier(), relation.orderingAttribute());
    }

    private static boolean isAttribute(final AttributeDescriptorModel descriptor, final String typeCode, final String qualifier) {
        return typeCode.equals(descriptor.getEnclosingType().getCode()) && qualifier.equals(descriptor.getQualifier());
    }

    private static boolean hasModifiers(final AttributeDescriptorModel descriptor, final int modifiers, final int compared) {
        return (descriptor.getModifiers() & compared) == (modifiers & compared);
    }

    private static int toInt(final CollectionTypeModel collectionType) {
        return switch (collectionType.getTypeOfCollection()) {
            case SET -> CollectionType.SET;
            case LIST -> CollectionType.LIST;
            default -> CollectionType.COLLECTION;
        };
    }

    @Override
    public RelationMetaTypeModel create(final OneToManyRelation relation) {
        final List<AttributeDescriptorModel> replaced = findReplacedAttributes(relation);
        final String column = getForeignKeyColumn(relation);
        checkOrderingAttribute(relation);
        try {
            Transaction.current().execute(new TransactionBody() {
                @Override
                public <T> T execute() throws Exception {
                    removeAttributes(replaced);
                    createTypes(relation, column);
                    return null;
                }
            });
        } catch (final Exception exception) {
            throw new EasyExtensionTaskProcessingException(String.format("The relation '%s' can't be created: %s", relation.code(), exception.getMessage()), exception);
        }
        LOG.info("Created the relation '{}' from one {} to many {}.", relation.code(), relation.one().getType(), relation.many().getType());
        return find(relation.code()).orElseThrow(() -> new EasyExtensionTaskProcessingException(String.format("The relation '%s' does not exist after its creation.", relation.code())));
    }

    private static void createTypes(final OneToManyRelation relation, final String column) throws Exception {
        final TypeManagerEJB types = (TypeManagerEJB) TypeManager.getInstance().getRemote();
        final ComposedTypeRemote oneType = types.getComposedType(relation.one().getType());
        final ComposedTypeRemote manyType = types.getComposedType(relation.many().getType());

        final ComposedTypeRemote relationType = types.createRelationType(null, relation.code(), true, true);
        setOwner(relationType::setProperty);

        final AttributeDescriptorRemote foreignKey = types.createPropertyDescriptor(null, manyType, relation.foreignKey(), oneType, relation.foreignKeyModifiers(),
                types.getComposedType("RelationDescriptor"), null, false, column);
        withSubDescriptors(types, foreignKey).forEach(descriptor -> {
            setOwner(descriptor::setProperty);
            descriptor.setProperty(AttributeDescriptor.UNIQUE, relation.isUnique());
        });

        final AttributeDescriptorRemote collection = types.createRelationDescriptor(null, relation.code(), relation.collection(), oneType, manyType,
                relation.collectionModifiers(), false, false, relation.typeOfCollection());
        withSubDescriptors(types, collection).forEach(descriptor -> {
            setOwner(descriptor::setProperty);
            descriptor.setProperty(RelationDescriptor.ORDERED, relation.isOrdered());
        });

        final AttributeDescriptorRemote ordering;
        if (relation.needsPosition()) {
            ordering = types.createPropertyDescriptor(null, manyType, relation.orderingAttribute(), types.getType(Integer.class.getName()), OneToManyRelation.POSITION_MODIFIERS,
                    types.getComposedType("AttributeDescriptor"), null, false, getPositionColumn(relation));
            withSubDescriptors(types, ordering).forEach(descriptor -> setOwner(descriptor::setProperty));
        } else if (relation.orderingAttribute() != null) {
            ordering = types.getEveryAttributeDescriptor(manyType, relation.orderingAttribute());
        } else {
            ordering = null;
        }

        // The attribute of a type is described by the element on the other end
        types.connectRelation(relation.code(), false, relationType, relation.sourceIsOne() ? collection : foreignKey, relation.sourceIsOne() ? foreignKey : collection, ordering, null);
    }

    static String getPositionColumn(final OneToManyRelation relation) {
        return "p_" + relation.orderingAttribute();
    }

    private interface Properties {
        void set(String name, Object value);
    }

    private static void setOwner(final Properties properties) {
        properties.set("extensionName", EasytypeConstants.EXTENSIONNAME);
        properties.set("autocreate", Boolean.TRUE);
        properties.set("generate", Boolean.TRUE);
    }

    @SuppressWarnings("unchecked")
    private static List<AttributeDescriptorRemote> withSubDescriptors(final TypeManagerEJB types, final AttributeDescriptorRemote descriptor) {
        final List<AttributeDescriptorRemote> descriptors = new ArrayList<>();
        descriptors.add(descriptor);
        descriptors.addAll((Collection<AttributeDescriptorRemote>) types.getAllSubAttributeDescriptors(descriptor));
        return descriptors;
    }

    @Override
    public String getForeignKeyColumn(final OneToManyRelation relation) {
        return findAttribute(relation.many().getType(), relation.foreignKey()).map(AttributeDescriptorModel::getDatabaseColumn)
                .filter(StringUtils::isNotBlank).orElseGet(relation::foreignKeyColumn);
    }

    /**
     * Before easy extensions had one-to-many relations, they used an attribute for the foreign key. It has the same column.
     */
    private List<AttributeDescriptorModel> findReplacedAttributes(final OneToManyRelation relation) {
        final List<AttributeDescriptorModel> replaced = new ArrayList<>();
        findAttribute(relation.many().getType(), relation.foreignKey()).ifPresent(attribute -> {
            if (!isForeignKeyOfEasyExtension(attribute, relation)) {
                throw alreadyExists(relation, relation.many().getType(), relation.foreignKey());
            }
            if (StringUtils.isBlank(attribute.getDatabaseColumn())) {
                // The platform then keeps the values in the table of the properties, and the links would be lost
                throw new EasyExtensionTaskProcessingException(String.format("The relation '%s' can't replace the attribute '%s' of the type '%s', because its definition has no column. Use another qualifier and copy the values.",
                        relation.code(), relation.foreignKey(), relation.many().getType()));
            }
            replaced.add(attribute);
        });
        if (replaced.isEmpty()) {
            checkSubTypes(relation, relation.many().getType(), relation.foreignKey());
        }
        if (relation.needsPosition()) {
            findUnusedPosition(relation).ifPresentOrElse(replaced::add, () -> checkUnused(relation, relation.many().getType(), relation.orderingAttribute()));
        }
        checkUnused(relation, relation.one().getType(), relation.collection());
        return replaced;
    }

    private static boolean isForeignKeyOfEasyExtension(final AttributeDescriptorModel attribute, final OneToManyRelation relation) {
        return !(attribute instanceof RelationDescriptorModel) && EasytypeConstants.EXTENSIONNAME.equals(attribute.getExtensionName())
                && BooleanUtils.isTrue(attribute.getProperty()) && relation.one().getType().equals(attribute.getAttributeType().getCode())
                && relation.many().getType().equals(attribute.getDeclaringEnclosingType().getCode());
    }

    /**
     * The hidden position of a relation that does not exist any more. The type service does not find hidden attributes.
     */
    private Optional<AttributeDescriptorModel> findUnusedPosition(final OneToManyRelation relation) {
        try {
            final AttributeDescriptor position = TypeManager.getInstance().getComposedType(relation.many().getType())
                    .getAttributeDescriptorIncludingPrivate(relation.orderingAttribute());
            final AttributeDescriptorModel model = modelService.get(position.getPK());
            if (!position.isPrivate() || !EasytypeConstants.EXTENSIONNAME.equals(model.getExtensionName()) || isUsedByRelation(model)) {
                throw alreadyExists(relation, relation.many().getType(), relation.orderingAttribute());
            }
            return Optional.of(model);
        } catch (final JaloItemNotFoundException exception) {
            return Optional.empty();
        }
    }

    private boolean isUsedByRelation(final AttributeDescriptorModel position) {
        final FlexibleSearchQuery query = new FlexibleSearchQuery("SELECT {pk} FROM {RelationMetaType} WHERE {orderingAttribute} = ?position", Map.of("position", position));
        return flexibleSearchService.search(query).getCount() > 0;
    }

    private void checkUnused(final OneToManyRelation relation, final String typeCode, final String qualifier) {
        if (findAttribute(typeCode, qualifier).isPresent()) {
            throw alreadyExists(relation, typeCode, qualifier);
        }
        checkSubTypes(relation, typeCode, qualifier);
    }

    private void checkSubTypes(final OneToManyRelation relation, final String typeCode, final String qualifier) {
        typeService.getComposedTypeForCode(typeCode).getAllSubTypes().stream().map(ComposedTypeModel::getCode)
                .flatMap(subType -> findAttribute(subType, qualifier).stream()).findFirst().ifPresent(attribute -> {
                    throw alreadyExists(relation, attribute.getDeclaringEnclosingType().getCode(), qualifier);
                });
    }

    private void checkOrderingAttribute(final OneToManyRelation relation) {
        if (relation.orderingAttribute() != null && !relation.needsPosition() && findAttribute(relation.many().getType(), relation.orderingAttribute()).isEmpty()) {
            throw new EasyExtensionTaskProcessingException(String.format("The relation '%s' can't be created, because the type '%s' has no attribute '%s' to sort by.",
                    relation.code(), relation.many().getType(), relation.orderingAttribute()));
        }
    }

    private static EasyExtensionTaskProcessingException alreadyExists(final OneToManyRelation relation, final String typeCode, final String qualifier) {
        return new EasyExtensionTaskProcessingException(String.format("The relation '%s' can't be created, because the type '%s' already has an attribute '%s'. Use another qualifier.",
                relation.code(), typeCode, qualifier));
    }

    private Optional<AttributeDescriptorModel> findAttribute(final String typeCode, final String qualifier) {
        try {
            return Optional.of(typeService.getAttributeDescriptor(typeCode, qualifier));
        } catch (final UnknownIdentifierException exception) {
            return Optional.empty();
        }
    }

    @Override
    public void remove(final RelationMetaTypeModel relationType) {
        final String code = relationType.getCode();
        final AttributeDescriptorModel ordering = relationType.getOrderingAttribute();
        // Both descriptors go with the type, an attribute for the position does not
        final boolean removeOrdering = ordering != null && Stream.of(relationType.getSourceAttribute(), relationType.getTargetAttribute()).filter(Objects::nonNull)
                .anyMatch(descriptor -> ordering.getQualifier().equals(descriptor.getQualifier() + "POS"));
        final List<AttributeDescriptorModel> attributes = Stream.of(relationType.getSourceAttribute(), relationType.getTargetAttribute(), removeOrdering ? ordering : null)
                .filter(Objects::nonNull).toList();
        try {
            // Half a relation would block the next installation
            Transaction.current().execute(new TransactionBody() {
                @Override
                public <T> T execute() {
                    allowRemoval(attributes);
                    modelService.removeAll(removeOrdering ? List.of(relationType, ordering) : List.of(relationType));
                    return null;
                }
            });
        } catch (final Exception exception) {
            throw new EasyExtensionTaskProcessingException(String.format("The relation '%s' can't be removed: %s", code, exception.getMessage()), exception);
        }
        LOG.info("Removed the relation '{}'. The column with its values stays.", code);
    }

    private void removeAttributes(final List<AttributeDescriptorModel> attributes) {
        allowRemoval(attributes);
        modelService.removeAll(attributes);
    }

    /**
     * SAP Commerce refuses to remove an attribute that is not removable, such as a hidden position.
     */
    private void allowRemoval(final List<AttributeDescriptorModel> attributes) {
        attributes.stream().filter(attribute -> !BooleanUtils.isTrue(attribute.getRemovable())).forEach(attribute -> {
            attribute.setRemovable(Boolean.TRUE);
            modelService.save(attribute);
        });
    }

    public void setFlexibleSearchService(final FlexibleSearchService flexibleSearchService) {
        this.flexibleSearchService = flexibleSearchService;
    }

    public void setTypeService(final TypeService typeService) {
        this.typeService = typeService;
    }

    public void setModelService(final ModelService modelService) {
        this.modelService = modelService;
    }
}
