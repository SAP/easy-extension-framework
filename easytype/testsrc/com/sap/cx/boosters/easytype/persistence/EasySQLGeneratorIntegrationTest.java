package com.sap.cx.boosters.easytype.persistence;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.persistence.utils.EasyPersistenceUtil;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.bootstrap.ddl.DDLGeneratorUtils;
import de.hybris.bootstrap.ddl.model.YRecord;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.model.type.TypeModel;
import de.hybris.platform.servicelayer.ServicelayerBaseTest;
import org.apache.commons.beanutils.DynaBean;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.ddlutils.dynabean.SqlDynaBean;
import org.apache.ddlutils.model.Column;
import org.apache.ddlutils.model.Database;
import org.apache.ddlutils.model.Table;
import org.apache.ddlutils.platform.SqlBuilder;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Resource;
import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static com.sap.cx.boosters.easytype.constants.EasytypeConstants.TABLE_NAME;
import static org.hibernate.validator.internal.util.Contracts.assertNotEmpty;
import static org.junit.Assert.assertNotNull;

/**
 * The type Easy sql generator integration test.
 */
@IntegrationTest
public class EasySQLGeneratorIntegrationTest extends ServicelayerBaseTest {

    private static final Logger LOG = LoggerFactory.getLogger("EasySQLGeneratorIntegrationTest");

    private static final String TYPECODE = "Typecode";

    private static final String TABLENAME = "TableName";

    private static final String PROPSTABLENAME = "PropsTableName";

    private static final String NAME = "Name";

    private static final String PACKAGENAME = "PackageName";

    private static final String SUPERNAME = "SuperName";

    private static final String EXTENSIONNAME = "ExtensionName";

    private static final String MODIFIERS = "Modifiers";

    private static final String TYPESYSTEMNAME = "TypeSystemName";

    private static final String AUDITTABLENAME = "AuditTableName";

    @Resource
    private EasySQLGenerator easySQLGenerator;

    @Resource
    private EasyPersistenceUtil easyPersistenceUtil;

    /**
     * Test generate create table sql with basic attributes.
     */
    @Test
    public void testGenerateCreateTableSQLWithBasicAttributes(){
        String sqlStatement = easySQLGenerator.generateDDLForType("testTable", "24000","GenericItem", "testTableProps");

        LOG.info("####################################");
        LOG.info("DDL Statement is : {}", sqlStatement);
        LOG.info("####################################");
        assertNotNull(sqlStatement);
    }

    /**
     * Test generate composed type update sql.
     */
    @Test
    public void testGenerateComposedTypeUpdateSQL(){
        Map<String, String> valuesMap = new HashMap<>();
        valuesMap.put("ItemJNDIName", EasytypeConstants.DEFAULT_PERSISTENCE_PACKAGE);
        valuesMap.put("ItemTypeCode", String.format("%s_%s", EasytypeConstants.EXTENSIONNAME,
                "TestItem"));
        valuesMap.put("InternalCode", "24000");

        String sqlStatement =  easySQLGenerator.generateComposedTypeUpdateSQL(valuesMap);
        LOG.info("####################################");
        LOG.info("ComposedTypes Update SQL Statement is : {}", sqlStatement);
        LOG.info("####################################");
        assertNotNull(sqlStatement);
    }

    /**
     * Test generate ddl for attribute.
     */
    @Test
    public void testExtractMetadata(){
        var database = easyPersistenceUtil.getPlatform().readModelFromDatabase(null);
        var tables = Arrays.stream(database.getTables()).toList();
        LOG.info("####################################");
        LOG.info("Table List:");
        tables.forEach(t -> System.out.println(t.getName()));
        LOG.info("####################################");
        assertNotNull(tables);
    }

    /**
     * Test generate ddl for attribute.
     */
    @Test
    public void testGenerateDDLForAttribute(){

        Column column = easyPersistenceUtil.createColumn("testColumn",
                easyPersistenceUtil.getColumnTypeForPersistenceType("HYBRIS.PK"), true, false);
        Column localizedColumn = easyPersistenceUtil.createColumn("testLocalizedColumn",
                easyPersistenceUtil.getColumnTypeForPersistenceType("HYBRIS.PK"), true, false);

        String sqlStatement =  easySQLGenerator.generateDDLForAttribute("junit_products", "junit_productslp",
                Collections.singletonList(column), Collections.singletonList(localizedColumn));
        LOG.info("####################################");
        LOG.info("Alter Table DDL SQL Statement is : {}", sqlStatement);
        LOG.info("####################################");
        assertNotNull(sqlStatement);
    }

    /**
     * Test insert y deployment.
     */
    @Test
    public void testInsertYDeployment(){

        Map<String, String> valuesMap = new HashMap<>();

        valuesMap.put(TYPECODE, "24000");
        valuesMap.put(TABLENAME, "testitems");
        valuesMap.put(NAME, "easytype_TestItem");
        valuesMap.put(EXTENSIONNAME, "easytype");
        valuesMap.put(AUDITTABLENAME, "testitems24000sn");

        String sqlStatement = easySQLGenerator.generateYDeploymentsInsertSQL(valuesMap);

        LOG.info("####################################");
        LOG.info("ydeployments insert SQL Statement is : {}", sqlStatement);
        LOG.info("####################################");
        assertNotNull(sqlStatement);
    }
}
