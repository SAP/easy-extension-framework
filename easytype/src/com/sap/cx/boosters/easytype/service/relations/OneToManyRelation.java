/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.relations;

import com.sap.cx.boosters.easytype.persistence.data.ModifiersType;
import com.sap.cx.boosters.easytype.relations.data.ElementType;
import com.sap.cx.boosters.easytype.relations.data.Relation;
import de.hybris.platform.jalo.type.AttributeDescriptor;
import de.hybris.platform.jalo.type.CollectionType;
import jakarta.validation.ValidationException;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * A relation of an <code>easytypes.json</code> with one item on one end and many on the other, with the defaults and rules
 * of <code>items.xml</code>. As there, an element describes the attribute that the type of the other element gets.
 *
 * @param code        the code of the relation
 * @param source      the source element
 * @param target      the target element
 * @param sourceIsOne whether there is one source item with many target items
 */
public record OneToManyRelation(String code, ElementType source, ElementType target, boolean sourceIsOne) {

    private static final String ONE = "one";

    private static final String MANY = "many";

    private static final String POSITION_SUFFIX = "POS";

    private static final String ORDERING_ATTRIBUTE = "ordering.attribute";

    private static final String CONDITION_QUERY = "condition.query";

    private static final Map<String, Integer> COLLECTION_TYPES = Map.of("collection", CollectionType.COLLECTION, "set", CollectionType.SET, "list", CollectionType.LIST);

    /** Hidden, as the attribute that SAP Commerce creates for the position */
    public static final int POSITION_MODIFIERS = AttributeDescriptor.READ_FLAG | AttributeDescriptor.WRITE_FLAG | AttributeDescriptor.OPTIONAL_FLAG
            | AttributeDescriptor.SEARCH_FLAG | AttributeDescriptor.PRIVATE_FLAG;

    /**
     * @param relation the definition of a relation
     * @return whether it is not a relation from many to many
     */
    public static boolean isOneToMany(final Relation relation) {
        return relation != null && (isOne(relation.getSourceElement()) || isOne(relation.getTargetElement()));
    }

    /**
     * @param relation the definition of a relation with one item on one end
     * @return the relation
     * @throws ValidationException if the definition is wrong
     */
    public static OneToManyRelation of(final Relation relation) {
        final List<String> problems = findProblems(relation);
        if (!problems.isEmpty()) {
            throw new ValidationException(String.format("The relation '%s' can't be created: %s.", relation.getCode(), String.join("; ", problems)));
        }
        return new OneToManyRelation(relation.getCode(), relation.getSourceElement(), relation.getTargetElement(), isOne(relation.getSourceElement()));
    }

    /**
     * @param relation the definition of a relation with one item on one end
     * @return what is wrong in it, empty if it can be created
     */
    public static List<String> findProblems(final Relation relation) {
        final ElementType source = relation.getSourceElement();
        final ElementType target = relation.getTargetElement();
        if (source == null || target == null) {
            return List.of("it needs a sourceElement and a targetElement");
        }
        final List<String> problems = new ArrayList<>();
        if (StringUtils.isBlank(relation.getCode())) {
            problems.add("it has no code");
        }
        if (isOne(source) && isOne(target)) {
            problems.add("one-to-one is not possible, use an attribute");
        }
        if (source.getQualifier() != null && source.getQualifier().equalsIgnoreCase(target.getQualifier()) && Objects.equals(source.getType(), target.getType())) {
            problems.add("both elements have the same type, so they need different qualifiers");
        }
        if (relation.isLocalized()) {
            problems.add("only a many-to-many relation can be localized");
        }
        if (relation.getDeployment() != null) {
            problems.add("only a many-to-many relation has a deployment, this one is stored in the table of the type with cardinality 'many'");
        }
        problems.addAll(findProblems("sourceElement", source));
        problems.addAll(findProblems("targetElement", target));
        return problems;
    }

    private static List<String> findProblems(final String name, final ElementType element) {
        final List<String> problems = new ArrayList<>();
        if (StringUtils.isBlank(element.getType())) {
            problems.add(name + " has no type");
        }
        if (StringUtils.isBlank(element.getQualifier())) {
            problems.add(name + " has no qualifier");
        }
        if (BooleanUtils.isFalse(element.getNavigable())) {
            problems.add(name + " must be navigable, only a many-to-many relation can have an end that is not");
        }
        if (isOne(element)) {
            if (hasProperty(element, CONDITION_QUERY)) {
                problems.add(String.format("%s has cardinality 'one', only the other element can have the custom property '%s'", name, CONDITION_QUERY));
            }
            return problems;
        }
        if (!MANY.equalsIgnoreCase(element.getCardinality())) {
            problems.add(name + " needs the cardinality 'one' or 'many'");
        }
        if (element.getCollectiontype() != null && !COLLECTION_TYPES.containsKey(element.getCollectiontype().toLowerCase(Locale.ROOT))) {
            problems.add(name + " needs the collectiontype 'collection', 'set' or 'list'");
        }
        if (element.getModifiers() != null && BooleanUtils.isTrue(element.getModifiers().getUnique())) {
            problems.add(name + " has many items, so its attribute can't be unique");
        }
        if (hasProperty(element, ORDERING_ATTRIBUTE)) {
            problems.add(String.format("%s has cardinality 'many', only the other element can have the custom property '%s'", name, ORDERING_ATTRIBUTE));
        }
        return problems;
    }

    private static boolean isOne(final ElementType element) {
        return element != null && ONE.equalsIgnoreCase(element.getCardinality());
    }

    private static boolean hasProperty(final ElementType element, final String name) {
        return element.getCustomProperties() != null && StringUtils.isNotBlank(element.getCustomProperties().get(name));
    }

    /**
     * @return the element with cardinality one. It describes the attribute with the foreign key
     */
    public ElementType one() {
        return sourceIsOne ? source : target;
    }

    /**
     * @return the element with cardinality many. It describes the attribute with the collection
     */
    public ElementType many() {
        return sourceIsOne ? target : source;
    }

    /**
     * @return the qualifier of the attribute with the foreign key, the type of {@link #many()} has it
     */
    public String foreignKey() {
        return one().getQualifier();
    }

    /**
     * @return the qualifier of the attribute with the collection, the type of {@link #one()} has it
     */
    public String collection() {
        return many().getQualifier();
    }

    /**
     * @return the column of the foreign key
     */
    public String foreignKeyColumn() {
        final String column = one().getPersistence() == null ? null : one().getPersistence().getColumn();
        return StringUtils.defaultIfBlank(column, "p_" + foreignKey());
    }

    /**
     * @return whether the items keep the order in which they are in the collection
     */
    public boolean isOrdered() {
        return BooleanUtils.isTrue(many().getOrdered());
    }

    /**
     * @return the qualifier of the attribute that sorts the items, null if there is none
     */
    public String orderingAttribute() {
        final String custom = getProperty(one(), ORDERING_ATTRIBUTE);
        return custom == null && isOrdered() ? foreignKey() + POSITION_SUFFIX : custom;
    }

    /**
     * @return whether the relation needs an attribute of its own for the position
     */
    public boolean needsPosition() {
        return isPosition(orderingAttribute());
    }

    /**
     * @param qualifier the qualifier of an attribute
     * @return whether it is the attribute that is created for the position
     */
    public boolean isPosition(final String qualifier) {
        return (foreignKey() + POSITION_SUFFIX).equals(qualifier);
    }

    /**
     * @return a condition of a flexible search that the items in the collection meet, null if there is none
     */
    public String conditionQuery() {
        return getProperty(many(), CONDITION_QUERY);
    }

    /**
     * In <code>items.xml</code> these values are strings of Java with quotes
     */
    private static String getProperty(final ElementType element, final String name) {
        if (!hasProperty(element, name)) {
            return null;
        }
        final String value = element.getCustomProperties().get(name).trim();
        return value.length() > 1 && value.startsWith("\"") && value.endsWith("\"") ? value.substring(1, value.length() - 1) : value;
    }

    /**
     * @return the type of the collection, one of the constants of {@link CollectionType}
     */
    public int typeOfCollection() {
        final String type = Objects.requireNonNullElse(many().getCollectiontype(), "collection");
        return COLLECTION_TYPES.get(type.toLowerCase(Locale.ROOT));
    }

    /**
     * @return whether the items are a part of the one item and are removed with it
     */
    public boolean isPartOf() {
        return many().getModifiers() != null && BooleanUtils.isTrue(many().getModifiers().getPartof());
    }

    /**
     * @return whether the attribute with the foreign key is a part of the key of an item
     */
    public boolean isUnique() {
        return one().getModifiers() != null && BooleanUtils.isTrue(one().getModifiers().getUnique());
    }

    /**
     * @return the modifiers of the attribute with the foreign key
     */
    public int foreignKeyModifiers() {
        return toFlags(one().getModifiers());
    }

    /**
     * @return the modifiers of the attribute with the collection. It has no column, so nobody can search for it
     */
    public int collectionModifiers() {
        return toFlags(many().getModifiers()) & ~AttributeDescriptor.SEARCH_FLAG;
    }

    private static int toFlags(final ModifiersType definition) {
        final ModifiersType modifiers = definition == null ? new ModifiersType() : definition;
        int flags = 0;
        flags |= BooleanUtils.isNotFalse(modifiers.getRead()) ? AttributeDescriptor.READ_FLAG : 0;
        flags |= BooleanUtils.isNotFalse(modifiers.getWrite()) ? AttributeDescriptor.WRITE_FLAG : 0;
        flags |= BooleanUtils.isNotFalse(modifiers.getRemovable()) ? AttributeDescriptor.REMOVE_FLAG : 0;
        flags |= BooleanUtils.isNotFalse(modifiers.getOptional()) ? AttributeDescriptor.OPTIONAL_FLAG : 0;
        flags |= BooleanUtils.isNotFalse(modifiers.getSearch()) ? AttributeDescriptor.SEARCH_FLAG : 0;
        flags |= BooleanUtils.isTrue(modifiers.getPartof()) ? AttributeDescriptor.PARTOF_FLAG : 0;
        flags |= BooleanUtils.isTrue(modifiers.getInitial()) ? AttributeDescriptor.INITIAL_FLAG : 0;
        return flags;
    }
}
