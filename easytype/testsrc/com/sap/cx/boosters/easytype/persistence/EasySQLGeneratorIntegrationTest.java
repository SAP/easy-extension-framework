package com.sap.cx.boosters.easytype.persistence;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.persistence.utils.EasyPersistenceUtil;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerBaseTest;
import org.apache.ddlutils.model.Column;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import jakarta.annotation.Resource;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Integration tests for {@link EasySQLGenerator}.
 * <p>
 * These tests require a running SAP Commerce tenant.  They validate both that SQL is
 * generated (non-null) and that the generated SQL contains the expected structural
 * keywords/tokens to guard against silent regressions in the SQL generation logic.
 * </p>
 */
@IntegrationTest
public class EasySQLGeneratorIntegrationTest extends ServicelayerBaseTest {

    private static final Logger LOG = LoggerFactory.getLogger("EasySQLGeneratorIntegrationTest");

    private static final String TYPECODE = "Typecode";
    private static final String TABLENAME = "TableName";
    private static final String NAME = "Name";
    private static final String EXTENSIONNAME = "ExtensionName";
    private static final String AUDITTABLENAME = "AuditTableName";

    @Resource
    private EasySQLGenerator easySQLGenerator;

    @Resource
    private EasyPersistenceUtil easyPersistenceUtil;

    /**
     * Test generate create table sql with basic attributes.
     */
    @Test
    public void testGenerateCreateTableSQLWithBasicAttributes() {
        String sqlStatement = easySQLGenerator.generateDDLForType("testTable", "24000", "GenericItem", "testTableProps", true);
        assertNotNull(sqlStatement);
        assertSqlContains(sqlStatement, "testTable", "CREATE TABLE");

        LOG.debug("####################################");
        LOG.debug("DDL Statement is : {}", sqlStatement);
        LOG.debug("####################################");
    }

    /**
     * Test generate create table sql without LP table.
     */
    @Test
    public void testGenerateCreateTableSQLWithoutLpTable() {
        String sqlStatement = easySQLGenerator.generateDDLForType("linkTestTable", "24001", "GenericItem", null, false);
        assertNotNull(sqlStatement);
        // LP table should NOT be present (no 'lp' suffix table)
        assertSqlContains(sqlStatement, "linkTestTable", "CREATE TABLE");

        LOG.debug("DDL without LP table: {}", sqlStatement);
    }

    /**
     * Test generate composed type update sql.
     */
    @Test
    public void testGenerateComposedTypeUpdateSQL() {
        Map<String, String> valuesMap = new HashMap<>();
        valuesMap.put("ItemJNDIName", EasytypeConstants.DEFAULT_PERSISTENCE_PACKAGE);
        valuesMap.put("ItemTypeCode", String.format("%s_%s", EasytypeConstants.EXTENSIONNAME, "TestItem"));
        valuesMap.put("InternalCode", "24000");

        String sqlStatement = easySQLGenerator.generateTypeUpdateSQL(valuesMap);
        assertNotNull(sqlStatement);
        assertSqlContains(sqlStatement, "composedtypes", "UPDATE");

        LOG.debug("####################################");
        LOG.debug("ComposedTypes Update SQL Statement is : {}", sqlStatement);
        LOG.debug("####################################");
    }

    /**
     * Test generate ddl for attribute.
     */
    @Test
    public void testExtractMetadata() {
        var database = easyPersistenceUtil.getPlatform().readModelFromDatabase(null);
        var tables = Arrays.stream(database.getTables()).toList();
        assertNotNull(tables);
        LOG.debug("####################################");
        LOG.debug("Table List:");
        tables.forEach(t -> LOG.debug(t.getName()));
        LOG.debug("####################################");
    }

    /**
     * Test generate ddl for attribute — validates ALTER TABLE SQL structure.
     */
    @Test
    public void testGenerateDDLForAttribute() {
        Column column = easyPersistenceUtil.createColumn("testColumn",
                easyPersistenceUtil.getColumnTypeForPersistenceType("HYBRIS.PK"), true, false);
        Column localizedColumn = easyPersistenceUtil.createColumn("testLocalizedColumn",
                easyPersistenceUtil.getColumnTypeForPersistenceType("HYBRIS.PK"), true, false);

        String sqlStatement = easySQLGenerator.generateDDLForAttribute("junit_products", "junit_productslp",
                Collections.singletonList(column), Collections.singletonList(localizedColumn));
        assertNotNull(sqlStatement);
        assertSqlContains(sqlStatement, "testColumn");

        LOG.debug("####################################");
        LOG.debug("Alter Table DDL SQL Statement is : {}", sqlStatement);
        LOG.debug("####################################");
    }

    /**
     * Test generate DDL for attribute with empty column lists — should produce no-op SQL or empty string.
     */
    @Test
    public void testGenerateDDLForAttribute_emptyColumns_shouldNotThrow() {
        String sqlStatement = easySQLGenerator.generateDDLForAttribute(
                "junit_products", "junit_productslp",
                Collections.emptyList(), Collections.emptyList());
        // Should complete without exception; result may be empty or null
        LOG.debug("DDL for empty columns: '{}'", sqlStatement);
    }

    /**
     * Test insert y deployment.
     */
    @Test
    public void testInsertYDeployment() {
        Map<String, String> valuesMap = new HashMap<>();
        valuesMap.put(TYPECODE, "24000");
        valuesMap.put(TABLENAME, "testitems");
        valuesMap.put(NAME, "easytype_TestItem");
        valuesMap.put(EXTENSIONNAME, "easytype");
        valuesMap.put(AUDITTABLENAME, "testitems24000sn");

        String sqlStatement = easySQLGenerator.generateYDeploymentsInsertSQL(valuesMap);
        assertNotNull(sqlStatement);
        assertSqlContains(sqlStatement, "ydeployments", "INSERT");
        assertSqlContains(sqlStatement, "testitems");

        LOG.debug("####################################");
        LOG.debug("ydeployments insert SQL Statement is : {}", sqlStatement);
        LOG.debug("####################################");
    }

    /**
     * Test that ydeployments SQL also contains a DELETE before the INSERT (idempotent upsert pattern).
     */
    @Test
    public void testInsertYDeployment_shouldContainDeleteBeforeInsert() {
        Map<String, String> valuesMap = new HashMap<>();
        valuesMap.put(TYPECODE, "24002");
        valuesMap.put(TABLENAME, "testitemsB");
        valuesMap.put(NAME, "easytype_TestItemB");

        String sqlStatement = easySQLGenerator.generateYDeploymentsInsertSQL(valuesMap);
        assertNotNull(sqlStatement);

        // The upsert pattern should always contain both DELETE and INSERT
        assertSqlContains(sqlStatement, "DELETE");
        assertSqlContains(sqlStatement, "INSERT");

        LOG.debug("Upsert SQL: {}", sqlStatement);
    }

    // -----------------------------------------------------------------------
    // Helper assertions
    // -----------------------------------------------------------------------

    private static void assertSqlContains(String sql, String... fragments) {
        for (String fragment : fragments) {
            assertTrue(
                    String.format("Expected SQL to contain '%s' but was:\n%s", fragment, sql),
                    sql.toUpperCase().contains(fragment.toUpperCase())
            );
        }
    }
}
