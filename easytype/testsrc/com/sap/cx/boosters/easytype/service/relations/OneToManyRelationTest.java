/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.relations;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easytype.persistence.data.DeploymentType;
import com.sap.cx.boosters.easytype.relations.data.Relation;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.platform.jalo.type.CollectionType;
import jakarta.validation.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@UnitTest
class OneToManyRelationTest {

    private static final String ONE = "'qualifier':'team','type':'Team','cardinality':'one'";

    private static final String MANY = "'qualifier':'players','type':'Player','cardinality':'many'";

    @Test
    void defaultsAreThoseOfItemsXml() throws Exception {
        final OneToManyRelation relation = OneToManyRelation.of(relation(ONE, MANY));

        assertTrue(relation.sourceIsOne());
        assertEquals("team", relation.foreignKey());
        assertEquals("p_team", relation.foreignKeyColumn());
        assertEquals("players", relation.collection());
        assertEquals(CollectionType.COLLECTION, relation.typeOfCollection());
        assertEquals(31, relation.foreignKeyModifiers());
        // Nobody can search for a collection without a column
        assertEquals(15, relation.collectionModifiers());
        assertFalse(relation.isOrdered());
        assertFalse(relation.isPartOf());
        assertFalse(relation.isUnique());
        assertNull(relation.orderingAttribute());
        assertNull(relation.conditionQuery());
    }

    @Test
    void theOneItemCanBeTheTarget() throws Exception {
        final OneToManyRelation relation = OneToManyRelation.of(relation(MANY + ",'collectiontype':'set'", ONE + ",'modifiers':{'unique':'true','optional':'false','initial':'true'}"));

        assertFalse(relation.sourceIsOne());
        assertEquals("Team", relation.one().getType());
        assertEquals("Player", relation.many().getType());
        assertEquals(CollectionType.SET, relation.typeOfCollection());
        assertEquals(31 - 8 + 2048, relation.foreignKeyModifiers());
        assertTrue(relation.isUnique());
    }

    @Test
    void anOrderedRelationHasItsOwnPosition() throws Exception {
        final OneToManyRelation relation = OneToManyRelation.of(relation(ONE, MANY + ",'collectiontype':'list','ordered':'true','modifiers':{'partof':'true'}"));

        assertTrue(relation.isOrdered());
        assertTrue(relation.isPartOf());
        assertEquals("teamPOS", relation.orderingAttribute());
        assertTrue(relation.needsPosition());
    }

    @Test
    void customPropertiesAreReadWithAndWithoutQuotes() throws Exception {
        final OneToManyRelation relation = OneToManyRelation.of(relation(ONE + ",'customProperties':{'ordering.attribute':'\\\"number\\\"'}",
                MANY + ",'customProperties':{'condition.query':'{active} = 1'}"));

        assertEquals("number", relation.orderingAttribute());
        assertFalse(relation.needsPosition());
        assertFalse(relation.isOrdered());
        assertEquals("{active} = 1", relation.conditionQuery());
    }

    @Test
    void manyToManyIsNotOneToMany() throws Exception {
        assertFalse(OneToManyRelation.isOneToMany(relation(MANY, MANY)));
        assertFalse(OneToManyRelation.isOneToMany(null));
        assertFalse(OneToManyRelation.isOneToMany(new Relation()));
        assertTrue(OneToManyRelation.isOneToMany(relation(MANY, ONE)));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '#', value = {
            "'qualifier':'a','type':'A','cardinality':'one' | 'qualifier':'b','type':'B','cardinality':'one'                                    | one-to-one is not possible",
            "'qualifier':'a','type':'A','cardinality':'one' | 'qualifier':'b','type':'B'                                                         | targetElement needs the cardinality",
            "'qualifier':'a','type':'A','cardinality':'one' | 'qualifier':'b','type':'B','cardinality':'1'                                       | targetElement needs the cardinality",
            "'qualifier':'a','type':'A','cardinality':'one' | 'type':'B','cardinality':'many'                                                    | targetElement has no qualifier",
            "'qualifier':'a','cardinality':'one'            | 'qualifier':'b','type':'B','cardinality':'many'                                    | sourceElement has no type",
            "'qualifier':'a','type':'A','cardinality':'one' | 'qualifier':'b','type':'B','cardinality':'many','navigable':'false'                | targetElement must be navigable",
            "'qualifier':'a','type':'A','cardinality':'one' | 'qualifier':'b','type':'B','cardinality':'many','collectiontype':'bag'             | targetElement needs the collectiontype",
            "'qualifier':'a','type':'A','cardinality':'one' | 'qualifier':'b','type':'B','cardinality':'many','modifiers':{'unique':'true'}      | its attribute can't be unique",
            "'qualifier':'a','type':'A','cardinality':'one' | 'qualifier':'A','type':'A','cardinality':'many'                                    | need different qualifiers",
            "'qualifier':'a','type':'A','cardinality':'one','customProperties':{'condition.query':'x'} | 'qualifier':'b','type':'B','cardinality':'many' | sourceElement has cardinality 'one'",
            "'qualifier':'a','type':'A','cardinality':'one' | 'qualifier':'b','type':'B','cardinality':'many','customProperties':{'ordering.attribute':'x'} | targetElement has cardinality 'many'"
    })
    void wrongDefinitionIsRefused(final String source, final String target, final String message) throws Exception {
        assertRefused(relation(source, target), message);
    }

    @Test
    void onlyManyToManyHasADeploymentOrIsLocalized() throws Exception {
        final Relation relation = relation(ONE, MANY);
        relation.setDeployment(new DeploymentType());
        assertRefused(relation, "only a many-to-many relation has a deployment");

        relation.setDeployment(null);
        relation.setLocalized(true);
        assertRefused(relation, "only a many-to-many relation can be localized");

        relation.setTargetElement(null);
        assertRefused(relation, "it needs a sourceElement and a targetElement");
    }

    private static void assertRefused(final Relation relation, final String message) {
        final String actual = assertThrows(ValidationException.class, () -> OneToManyRelation.of(relation)).getMessage();
        assertTrue(actual.startsWith("The relation 'Team2Players' can't be created: "), actual);
        assertTrue(actual.contains(message), actual);
    }

    private static Relation relation(final String source, final String target) throws JsonProcessingException {
        return new ObjectMapper().readValue("{'code':'Team2Players','sourceElement':{%s},'targetElement':{%s}}".formatted(source, target).replace('\'', '"'), Relation.class);
    }
}
