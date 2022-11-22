package com.sap.cx.boosters.easytype.persistence;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.persistence.utils.EasyPersistenceUtil;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.model.type.TypeModel;
import de.hybris.platform.servicelayer.ServicelayerBaseTest;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.ddlutils.model.Column;
import org.junit.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;

import static com.sap.cx.boosters.easytype.constants.EasytypeConstants.TABLE_NAME;
import static org.junit.Assert.assertNotNull;

@IntegrationTest
public class EasySQLGeneratorIntegrationTest extends ServicelayerBaseTest {

    private static final Logger LOG = LoggerFactory.getLogger("EasySQLGeneratorIntegrationTest");

    @Resource
    private EasySQLGenerator easySQLGenerator;

    @Resource
    private EasyPersistenceUtil easyPersistenceUtil;

    @Test
    public void testGenerateCreateTableSQLWithBasicAttributes(){

        String sqlStatement = easySQLGenerator.generateDDLForType("testTable", "24000","GenericItem", "testTableProps");
        LOG.info("####################################");
        LOG.info("DDL Statement is : {}", sqlStatement);
        LOG.info("####################################");
        assertNotNull(sqlStatement);
    }

    @Test
    public void testGenerateYDeploymentsInsertSQL(){
        Map<String, String> valuesMap = new HashMap<>();
        valuesMap.put(EasytypeConstants.TABLE_PREFIX, easyPersistenceUtil.getDatabaseSettings().getTablePrefix());
        String tableName = "testTable";
        valuesMap.put(TABLE_NAME, tableName);
        valuesMap.put(EasytypeConstants.TYPE_CODE, "24000");
        valuesMap.put(EasytypeConstants.NAME, String.format("%s_%s", EasytypeConstants.EXTENSIONNAME, "TestItem"));

        String sqlStatement = easySQLGenerator.generateYDeploymentsInsertSQL(valuesMap);
        LOG.info("####################################");
        LOG.info("YDeployments SQL Insert Statement is : {}", sqlStatement);
        LOG.info("####################################");
        assertNotNull(sqlStatement);
    }

    @Test
    public void testGenerateComposedTypeUpdateSQL(){
        Map<String, String> valuesMap = new HashMap<>();
        valuesMap.put(EasytypeConstants.PACKAGE_NAME, EasytypeConstants.DEFAULT_PERSISTENCE_PACKAGE);
        valuesMap.put(EasytypeConstants.NAME, String.format("%s_%s", EasytypeConstants.EXTENSIONNAME,
                "TestItem"));
        valuesMap.put(EasytypeConstants.TYPE, "TestItem");
        valuesMap.put(EasytypeConstants.TYPE_CODE, "24000");

        String sqlStatement =  easySQLGenerator.generateComposedTypeUpdateSQL(valuesMap);
        LOG.info("####################################");
        LOG.info("ComposedTypes Update SQL Statement is : {}", sqlStatement);
        LOG.info("####################################");
        assertNotNull(sqlStatement);
    }

    @Test
    public void testGenerateDDLForAttribute(){
        Map<String, String> valuesMap = new HashMap<>();
            valuesMap.put(TABLE_NAME, "junit_testTable");

        Column column = easyPersistenceUtil.createColumn("testColumn",
                easyPersistenceUtil.getColumnTypeForPersistenceType("String"), true, false);

        valuesMap.put("columnName", column.getName());
        valuesMap.put("columnType", column.getType());

        String sqlStatement =  easySQLGenerator.generateDDLForAttribute(valuesMap);
        LOG.info("####################################");
        LOG.info("ALter Table DDL SQL Statement is : {}", sqlStatement);
        LOG.info("####################################");
        assertNotNull(sqlStatement);
    }
}
