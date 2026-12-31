/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.relations.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easytype.items.data.ItemType;
import com.sap.cx.boosters.easytype.persistence.data.EasyTypeDefinition;
import com.sap.cx.boosters.easytype.relations.data.Relation;
import com.sap.cx.boosters.easytype.service.EasyTypeService;
import com.sap.cx.boosters.easytype.service.relations.EasyRelationService;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.core.PK;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.enums.RelationEndCardinalityEnum;
import de.hybris.platform.core.model.ItemModel;
import de.hybris.platform.core.model.order.price.TaxModel;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.core.model.type.RelationMetaTypeModel;
import de.hybris.platform.core.model.user.CustomerModel;
import de.hybris.platform.core.model.user.EmployeeModel;
import de.hybris.platform.core.model.user.TitleModel;
import de.hybris.platform.core.model.user.UserModel;
import de.hybris.platform.jdbcwrapper.HybrisDataSource;
import de.hybris.platform.jdbcwrapper.JDBCConnectionPool;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.ServicelayerTestLogic;
import de.hybris.platform.servicelayer.exceptions.ModelSavingException;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.search.FlexibleSearchService;
import de.hybris.platform.servicelayer.type.TypeService;
import de.hybris.platform.servicelayer.user.UserService;
import de.hybris.platform.util.persistence.PersistenceUtils;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * One title with many users. User is a type with sub types, and its items are in the table of a type of SAP Commerce.
 * Not in a transaction: its rollback would also remove the new column, which the caches of the platform then still expect.
 */
@IntegrationTest
class EasyOneToManyRelationIntegrationTest extends ServicelayerJUnit5BaseTest {

    private static final String CODE = "EasyTitle2Users";

    private static final String BOSS = "'qualifier':'easyBoss','type':'Title','cardinality':'one'";

    private static final String STAFF = "'qualifier':'easyStaff','type':'User','cardinality':'many'";

    private static final String ORDERED = STAFF + ",'collectiontype':'list','ordered':'true'";

    @Resource
    private EasyRelationService easyRelationService;

    @Resource
    private EasyTypeService<ItemType, ComposedTypeModel> easyItemTypeService;

    @Resource
    private TypeService typeService;

    @Resource
    private ModelService modelService;

    @Resource
    private FlexibleSearchService flexibleSearchService;

    @Resource
    private UserService userService;

    private Relation relation;

    private TitleModel boss;

    @BeforeEach
    void setUp() throws Exception {
        ServicelayerTestLogic.createCoreData();
        userService.setCurrentUser(userService.getAdminUser());
        boss = title("easy-boss");
    }

    /** The types are not items that the base class removes. */
    @AfterEach
    void removeRelation() {
        if (relation != null) {
            easyRelationService.removeUnused(definition(relation), null);
        }
    }

    @Test
    void relationLooksLikeOneOfSapCommerce() throws Exception {
        final RelationMetaTypeModel type = create(BOSS, ORDERED + ",'modifiers':{'partof':'true'}");

        assertTrue(type.getAbstract());
        assertEquals(RelationEndCardinalityEnum.ONE, type.getSourceTypeCardinality());
        assertEquals(RelationEndCardinalityEnum.MANY, type.getTargetTypeCardinality());
        assertEquals("Title", type.getSourceType().getCode());
        assertEquals("easyBoss", type.getSourceTypeRole());
        assertEquals("easyStaff", type.getSourceAttribute().getQualifier());
        assertTrue(type.getSourceAttribute().getPartOf());
        assertTrue(type.getSourceAttribute().getOrdered());
        assertEquals("easyBoss", type.getTargetAttribute().getQualifier());
        assertTrue(type.getTargetAttribute().getProperty());
        assertEquals("easyBossPOS", type.getOrderingAttribute().getQualifier());
        // Each sub type has the attribute too
        assertEquals("Title", typeService.getAttributeDescriptor("Employee", "easyBoss").getAttributeType().getCode());
        assertEquals("easytype", typeService.getAttributeDescriptor("Employee", "easyBoss").getExtensionName());
    }

    @Test
    void bothEndsAreReadAndWritten() throws Exception {
        create(BOSS, STAFF + ",'collectiontype':'set'");
        final CustomerModel customer = user(CustomerModel.class, "easy-1", null);
        final EmployeeModel employee = user(EmployeeModel.class, "easy-2", boss);

        assertEquals(Set.of(employee), staff());
        write(boss, "easyStaff", Set.of(customer, employee));
        assertEquals(Set.of(customer, employee), staff());
        assertEquals(boss, read(customer, "easyBoss"));

        write(customer, "easyBoss", null);
        assertEquals(Set.of(employee), staff());
        write(boss, "easyStaff", Set.of());
        assertNull(read(employee, "easyBoss"));
    }

    @Test
    void theOneItemCanBeTheTarget() throws Exception {
        final RelationMetaTypeModel type = create(STAFF, BOSS);
        final UserModel user = user(CustomerModel.class, "easy-1", boss);

        assertEquals(RelationEndCardinalityEnum.ONE, type.getTargetTypeCardinality());
        assertEquals(List.of(user), List.copyOf(staff()));
    }

    @Test
    void searchJoinsOverTheRelation() throws Exception {
        create(BOSS, STAFF);
        final UserModel user = user(CustomerModel.class, "easy-1", boss);
        user(CustomerModel.class, "easy-2", null);

        assertEquals(List.of(user), flexibleSearchService.search("SELECT {u.pk} FROM {User AS u JOIN Title AS t ON {u.easyBoss} = {t.pk}} WHERE {t.code} = ?code",
                Map.of("code", boss.getCode())).getResult());
        assertEquals(List.of(user), flexibleSearchService.search("SELECT {pk} FROM {Customer} WHERE {easyBoss} = ?boss", Map.of("boss", boss)).getResult());
    }

    @Test
    void orderIsKept() throws Exception {
        create(BOSS, ORDERED);
        final UserModel c = user(CustomerModel.class, "easy-c", boss);
        final UserModel a = user(CustomerModel.class, "easy-a", boss);
        final UserModel b = user(EmployeeModel.class, "easy-b", boss);

        assertEquals(List.of(c, a, b), staff());
        write(boss, "easyStaff", List.of(b, c, a));
        assertEquals(List.of(b, c, a), staff());
        final UserModel last = user(CustomerModel.class, "easy-0", boss);
        assertEquals(List.of(b, c, a, last), staff());
    }

    @Test
    void customOrderAndConditionAreUsed() throws Exception {
        create(BOSS + ",'customProperties':{'ordering.attribute':'\\\"uid\\\"'}", STAFF + ",'collectiontype':'list','customProperties':{'condition.query':'{name} IS NULL'}");
        final UserModel b = user(CustomerModel.class, "easy-b", boss);
        final UserModel a = user(CustomerModel.class, "easy-a", boss);
        final UserModel hidden = user(CustomerModel.class, "easy-c", boss);
        hidden.setName("Hidden");
        modelService.save(hidden);

        assertEquals(List.of(a, b), staff());
        assertThrows(UnknownIdentifierException.class, () -> typeService.getAttributeDescriptor("User", "easyBossPOS"));
    }

    @Test
    void partsAreRemovedWithTheirItem() throws Exception {
        create(BOSS, ORDERED + ",'modifiers':{'partof':'true'}");
        final UserModel first = user(CustomerModel.class, "easy-1", boss);
        final UserModel second = user(CustomerModel.class, "easy-2", boss);

        write(boss, "easyStaff", List.of(second));
        assertTrue(modelService.isRemoved(first) || !exists("easy-1"));

        modelService.remove(load(boss));
        assertFalse(exists("easy-2"));
    }

    @Test
    void itemsThatAreNoPartsStay() throws Exception {
        create(BOSS, STAFF);
        user(CustomerModel.class, "easy-1", boss);

        modelService.remove(load(boss));

        assertTrue(exists("easy-1"));
    }

    @Test
    void mandatoryForeignKeyIsChecked() throws Exception {
        create(BOSS + ",'modifiers':{'optional':'false'}", STAFF);

        assertThrows(ModelSavingException.class, () -> user(CustomerModel.class, "easy-1", null));
        modelService.detachAll();
        assertTrue(modelService.isUpToDate(user(CustomerModel.class, "easy-2", boss)));
    }

    /** The platform keeps the uniqueness outside of the modifiers. */
    @Test
    void uniqueForeignKeyIsAKey() throws Exception {
        create(BOSS + ",'modifiers':{'unique':'true'}", STAFF);

        assertTrue(typeService.getUniqueAttributes("User").contains("easyBoss"));
        assertTrue(typeService.getUniqueAttributes("Customer").contains("easyBoss"));
    }

    @Test
    void typeIsRelatedToItself() throws Exception {
        create("'qualifier':'easyBoss','type':'User','cardinality':'one'", STAFF);
        final UserModel top = user(EmployeeModel.class, "easy-top", null);
        final UserModel user = user(CustomerModel.class, "easy-1", top);

        assertEquals(List.of(user), List.copyOf(this.<Collection<UserModel>>read(top, "easyStaff")));
        assertEquals(top, read(user, "easyBoss"));
        assertNull(read(top, "easyBoss"));
    }

    @Test
    void unchangedDefinitionKeepsTheRelation() throws Exception {
        final RelationMetaTypeModel type = create(BOSS, ORDERED);

        assertEquals(type.getPk(), easyRelationService.createOrUpdate(relation).getPk());
    }

    @Test
    void changedDefinitionKeepsTheLinks() throws Exception {
        final RelationMetaTypeModel old = create(BOSS, STAFF);
        final UserModel user = user(CustomerModel.class, "easy-1", boss);

        final RelationMetaTypeModel changed = create(BOSS, "'qualifier':'easyTeam','type':'User','cardinality':'many','collectiontype':'list','ordered':'true'");

        assertNotEquals(old.getPk(), changed.getPk());
        modelService.detachAll();
        assertEquals(List.of(user.getPk()), this.<List<UserModel>>read(modelService.get(boss.getPk()), "easyTeam").stream().map(UserModel::getPk).toList());
        assertThrows(UnknownIdentifierException.class, () -> typeService.getAttributeDescriptor("Title", "easyStaff"));
    }

    @Test
    void removedRelationLeavesNothingButTheColumn() throws Exception {
        create(BOSS, ORDERED);
        final UserModel user = user(CustomerModel.class, "easy-1", boss);

        easyRelationService.removeUnused(definition(relation), null);

        for (final String attribute : List.of("User.easyBoss", "User.easyBossPOS", "Customer.easyBoss", "Customer.easyBossPOS", "Title.easyStaff")) {
            final String[] parts = attribute.split("\\.");
            assertThrows(UnknownIdentifierException.class, () -> typeService.getAttributeDescriptor(parts[0], parts[1]), attribute);
        }
        assertThrows(UnknownIdentifierException.class, () -> typeService.getTypeForCode(CODE));
        assertTrue(modelService.isUpToDate(user(CustomerModel.class, "easy-2", null)));

        // On another node, nothing is left to do
        easyRelationService.removeUnused(definition(relation), null);

        create(BOSS, ORDERED);
        assertEquals(boss, read(user, "easyBoss"));
    }

    /** SAP Commerce looks for the handler of a relation in a generated class then, which an easy relation does not have. */
    @Test
    void relationWorksWithDirectPersistence() throws Exception {
        create(BOSS, ORDERED);
        PersistenceUtils.doWithSLDPersistence(() -> {
            final UserModel b = user(CustomerModel.class, "easy-b", boss);
            final UserModel a = user(CustomerModel.class, "easy-a", boss);
            modelService.detachAll();
            final TitleModel fresh = modelService.get(boss.getPk());
            assertEquals(List.of(b.getPk(), a.getPk()), keys(modelService.getAttributeValue(fresh, "easyStaff")));

            modelService.setAttributeValue(fresh, "easyStaff", List.of(modelService.get(a.getPk()), modelService.get(b.getPk())));
            modelService.save(fresh);
            modelService.detachAll();
            assertEquals(List.of(a.getPk(), b.getPk()), keys(modelService.getAttributeValue(modelService.get(boss.getPk()), "easyStaff")));
            assertEquals(boss.getPk(), modelService.<TitleModel>getAttributeValue(modelService.get(a.getPk()), "easyBoss").getPk());
            return null;
        });
    }

    /** Left by a removal that has failed. */
    @Test
    void unusedPositionDoesNotBlockTheRelation() throws Exception {
        final RelationMetaTypeModel type = create(BOSS, ORDERED);
        modelService.remove(type);
        easyRelationService.removeUnused(definition(relation), null);

        assertEquals("easyBossPOS", create(BOSS, ORDERED).getOrderingAttribute().getQualifier());
    }

    /** The access to the relation must not stay when another attribute gets its name. */
    @Test
    void nameOfARemovedRelationIsFree() throws Exception {
        create("'qualifier':'easyBoss','type':'Tax','cardinality':'one'", ORDERED);
        easyRelationService.removeUnused(definition(relation), null);

        addAttribute("Tax", "easyStaff", "java.lang.String", "'persistence':{'type':'property','column':'p_easystaff'},");
        try {
            final TaxModel tax = modelService.create(modelService.getModelType(TaxModel.class));
            tax.setCode("easy-tax");
            final Object text = "a text";
            modelService.setAttributeValue(tax, "easyStaff", text);
            modelService.save(tax);
            assertEquals("a text", read(tax, "easyStaff"));
        } finally {
            modelService.remove(typeService.getAttributeDescriptor("Tax", "easyStaff"));
        }
    }

    @Test
    void newVersionWithoutTheRelationRemovesIt() throws Exception {
        create(BOSS, STAFF);

        easyRelationService.removeUnused(definition(relation), definition(relation));
        assertEquals(CODE, typeService.getTypeForCode(CODE).getCode());

        easyRelationService.removeUnused(definition(relation), new EasyTypeDefinition());
        assertThrows(UnknownIdentifierException.class, () -> typeService.getTypeForCode(CODE));
    }

    /** The guide of the framework told to do this before it had one-to-many relations. */
    @Test
    void attributeForTheForeignKeyBecomesTheRelation() throws Exception {
        addAttribute("User", "easyBoss", "Title", "'persistence':{'type':'property','column':'p_easyoldboss'},");
        final UserModel user = user(CustomerModel.class, "easy-1", boss);

        create(BOSS, STAFF);

        modelService.detachAll();
        assertEquals(List.of(user.getPk()), this.<Collection<UserModel>>read(modelService.get(boss.getPk()), "easyStaff").stream().map(UserModel::getPk).toList());
    }

    /** The platform keeps its values in the table of the properties. */
    @Test
    void attributeWithoutAColumnIsNotReplaced() throws Exception {
        addAttribute("User", "easyBoss", "Title", "");
        try {
            assertRefused("its definition has no column", BOSS, STAFF);
            assertEquals("Title", typeService.getAttributeDescriptor("User", "easyBoss").getAttributeType().getCode());
        } finally {
            modelService.remove(typeService.getAttributeDescriptor("User", "easyBoss"));
        }
    }

    @Test
    void otherAttributeIsNotReplaced() throws Exception {
        assertRefused("the type 'User' already has an attribute 'name'", "'qualifier':'name','type':'Title','cardinality':'one'", STAFF);
        assertRefused("the type 'Title' already has an attribute 'code'", BOSS, "'qualifier':'code','type':'User','cardinality':'many'");
        // Only a sub type has it
        assertRefused("the type 'Customer' already has an attribute 'customerID'", "'qualifier':'customerID','type':'Title','cardinality':'one'", STAFF);
        assertRefused("has no attribute 'missing' to sort by", BOSS + ",'customProperties':{'ordering.attribute':'missing'}", STAFF);
        assertRefused("the type 'Missing' does not exist", BOSS, "'qualifier':'easyStaff','type':'Missing','cardinality':'many'");
        assertEquals("java.lang.String", typeService.getAttributeDescriptor("User", "name").getAttributeType().getCode());
    }

    @Test
    void codeOfAnotherTypeIsRefused() throws Exception {
        relation = null;
        final Relation wrong = parse(BOSS, STAFF);
        wrong.setCode("Title");

        assertThrows(EasyExtensionTaskProcessingException.class, () -> easyRelationService.createOrUpdate(wrong));
        assertEquals("Title", typeService.getComposedTypeForCode("Title").getCode());
    }

    private void assertRefused(final String message, final String source, final String target) throws Exception {
        final Relation wrong = parse(source, target);
        final String actual = assertThrows(EasyExtensionTaskProcessingException.class, () -> easyRelationService.createOrUpdate(wrong)).getMessage();
        assertTrue(actual.contains(message), actual);
        assertThrows(UnknownIdentifierException.class, () -> typeService.getTypeForCode(CODE));
    }

    private void addAttribute(final String typeCode, final String qualifier, final String type, final String persistence) throws Exception {
        easyItemTypeService.createOrUpdate(json("{'code':'%s','attributes':[{'qualifier':'%s','type':'%s','typeClass':'%s',%s'modifiers':{}}]}"
                .formatted(typeCode, qualifier, type, "Title".equals(type) ? TitleModel.class.getName() : type, persistence), ItemType.class));
        renewConnections();
    }

    private RelationMetaTypeModel create(final String source, final String target) throws Exception {
        relation = parse(source, target);
        final RelationMetaTypeModel type = easyRelationService.createOrUpdate(relation);
        renewConnections();
        modelService.refresh(type);
        return type;
    }

    /**
     * After a table has a new column, PostgreSQL refuses the statements that a connection has prepared before, if it is in a transaction.
     */
    private static void renewConnections() throws Exception {
        final JDBCConnectionPool pool = ((HybrisDataSource) Registry.getCurrentTenantNoFallback().getDataSource()).getConnectionPool();
        final List<Connection> idle = new ArrayList<>();
        for (int remaining = pool.getNumIdle(); remaining > 0; remaining--) {
            idle.add(pool.borrowConnection());
        }
        idle.forEach(pool::invalidateConnection);
    }

    private static Relation parse(final String source, final String target) throws Exception {
        return json("{'code':'%s','sourceElement':{%s},'targetElement':{%s}}".formatted(CODE, source, target), Relation.class);
    }

    private static <T> T json(final String json, final Class<T> type) throws Exception {
        return new ObjectMapper().readValue(json.replace('\'', '"'), type);
    }

    private static EasyTypeDefinition definition(final Relation... relations) {
        final EasyTypeDefinition definition = new EasyTypeDefinition();
        definition.setRelations(Set.copyOf(Arrays.asList(relations)));
        return definition;
    }

    private static List<PK> keys(final Collection<UserModel> users) {
        return users.stream().map(UserModel::getPk).toList();
    }

    private Collection<UserModel> staff() {
        return read(boss, "easyStaff");
    }

    /** A model that was loaded before the relation has a class without its attributes. */
    private <T extends ItemModel> T load(final T item) {
        modelService.detachAll();
        return modelService.get(item.getPk());
    }

    private <T> T read(final ItemModel item, final String attribute) {
        return modelService.getAttributeValue(load(item), attribute);
    }

    private void write(final ItemModel item, final String attribute, final Object value) {
        final ItemModel loaded = load(item);
        modelService.setAttributeValue(loaded, attribute, value);
        modelService.save(loaded);
    }

    private TitleModel title(final String code) {
        final TitleModel title = modelService.create(TitleModel.class);
        title.setCode(code);
        modelService.save(title);
        return title;
    }

    private <T extends UserModel> T user(final Class<T> type, final String uid, final ItemModel itsBoss) {
        final T user = modelService.create(modelService.getModelType(type));
        user.setUid(uid);
        if (itsBoss != null) {
            final ItemModel loaded = modelService.get(itsBoss.getPk());
            modelService.setAttributeValue(user, "easyBoss", loaded);
        }
        modelService.save(user);
        return user;
    }

    private boolean exists(final String uid) {
        return userService.isUserExisting(uid);
    }
}
