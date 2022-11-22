package com.sap.cx.boosters.easytype.persistence.impl;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.persistence.EasySQLGenerator;
import com.sap.cx.boosters.easytype.persistence.utils.EasyPersistenceUtil;
import de.hybris.bootstrap.ddl.DDLGeneratorUtils;
import de.hybris.bootstrap.ddl.jdbc.JdbcType;
import de.hybris.platform.core.model.type.AttributeDescriptorModel;
import de.hybris.platform.servicelayer.type.TypeService;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.ddlutils.model.Column;
import org.apache.ddlutils.model.Database;
import org.apache.ddlutils.model.Table;
import org.apache.ddlutils.platform.SqlBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.sap.cx.boosters.easytype.constants.EasytypeConstants.TABLE_NAME;
import static com.sap.cx.boosters.easytype.constants.EasytypeConstants.TYPE_CODE;

public class EasySQLGeneratorImpl implements EasySQLGenerator {

    private static final Logger LOG = LoggerFactory.getLogger(EasySQLGeneratorImpl.class);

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

    private EasyPersistenceUtil easyPersistenceUtil;

    private TypeService typeService;

    private Map<String, String> baseItemTableColumns;

    private List<String> easyItemBaseColumns;

    @Override
    public synchronized String generateDDLForType(String tableName, String deploymentTypeCode, String superType,
                                                  String propsTableName) {
        String ddlSQLStatement;
        SqlBuilder sqlBuilder = easyPersistenceUtil.getPlatform().getSqlBuilder();

        Database database = new Database();

        addItemTable(database, tableName, superType);

        addLpTable(database, tableName, superType);

        if (null != propsTableName) {
            addPropsTable(database, propsTableName);
        }

        addAuditTable(database, tableName, deploymentTypeCode);

        try {

            StringWriter writer = new StringWriter();
            sqlBuilder.setWriter(writer);
            sqlBuilder.createTables(database, true);
            ddlSQLStatement = writer.toString();
        } catch (IOException exception) {
            ddlSQLStatement = null;
        } finally {
            sqlBuilder.setWriter(null);
        }
        return ddlSQLStatement;
    }

    @Override
    public String generateYDeploymentsInsertSQL(Map<String, String> valuesMap) {

        StringBuilder builder = new StringBuilder("INSERT INTO ").append(sanitizeTableName("ydeployments")).append(" (")
                .append(TYPECODE).append(",").append(TABLENAME).append(",").append(PROPSTABLENAME).append(",")
                .append(NAME).append(",").append(PACKAGENAME).append(",").append(SUPERNAME).append(",")
                .append(EXTENSIONNAME).append(",").append(MODIFIERS).append(",").append(TYPESYSTEMNAME).append(",")
                .append(AUDITTABLENAME).append(")  VALUES ('");
        builder.append(valuesMap.get(TYPE_CODE)).append("', '");
        builder.append(valuesMap.get(TABLE_NAME)).append("', '");
        if (valuesMap.containsKey(PROPSTABLENAME)) {
            builder.append(valuesMap.get(PROPSTABLENAME));
        } else {
            builder.append("props");
        }
        builder.append("', '").append(valuesMap.get(EasytypeConstants.NAME)).append("', '");
        builder.append(EasytypeConstants.DEFAULT_PERSISTENCE_PACKAGE).append("', '");
        builder.append(EasytypeConstants.GENERIC_ITEM_PERSISTENCE_CLASS).append("', '");
        builder.append(EasytypeConstants.EXTENSIONNAME).append("', '2', '");
        builder.append(easyPersistenceUtil.getDatabaseSettings().getTypeSystemName()).append("', '");
        builder.append(sanitizeAuditTableName(valuesMap.get(TABLE_NAME), valuesMap.get(TYPE_CODE), false)).append("')");
        builder.append(easyPersistenceUtil.getPlatform().getSqlBuilder().getPlatformInfo().getSqlCommandDelimiter());
        return builder.toString();
    }

    @Override
    public String generateComposedTypeUpdateSQL(Map<String, String> valuesMap) {
        StringBuilder builder = new StringBuilder("UPDATE ").append(sanitizeTableName("composedtypes SET "));
        builder.append("ItemJNDIName = '").append(EasytypeConstants.DEFAULT_PERSISTENCE_PACKAGE).append(".")
                .append(valuesMap.get(EasytypeConstants.NAME)).append("', ");
        builder.append("ItemTypeCode = '").append(valuesMap.get(EasytypeConstants.TYPE_CODE)).append("' ");
        builder.append("WHERE InternalCode= '").append(valuesMap.get(EasytypeConstants.TYPE)).append("' ");
        builder.append(easyPersistenceUtil.getPlatform().getSqlBuilder().getPlatformInfo().getSqlCommandDelimiter());
        return builder.toString();
    }

    @Override
    public String generateDDLForAttribute(Map<String, String> valuesMap) {

        StringBuilder builder = new StringBuilder("ALTER TABLE ");
        builder.append(valuesMap.get(TABLE_NAME));
        builder.append(" ADD COLUMN ");
        builder.append(sanitizeColumnName(valuesMap.get("columnName"))).append(" ");
        builder.append(valuesMap.get("columnType"));
        builder.append(easyPersistenceUtil.getPlatform().getSqlBuilder().getPlatformInfo().getSqlCommandDelimiter());
        return builder.toString();
    }

    private void addItemTable(Database database, String tableName, String superType) {
        Table table = new Table();
        table.setName(sanitizeTableName(tableName));
        Map<String, Column> columns = new HashMap<>();
        addBaseItemDeploymentColumns(columns);
        addSuperTypeColumns(columns, superType, false);

        easyItemBaseColumns.forEach(columnName -> {
            table.addColumn(columns.get(columnName));
            columns.remove(columnName);
        });

        if (!columns.isEmpty()) {
            columns.values().forEach(table::addColumn);
        }

        database.addTable(table);
    }


    private void addLpTable(Database database, String tableName, String superType) {

        Table table = new Table();
        table.setName(sanitizeTableName(tableName + "lp"));
        easyPersistenceUtil.addInternalColumnsToLPTable(table);
        Map<String, Column> columns = new HashMap<>();
        addSuperTypeColumns(columns, superType, true);
        if (!columns.isEmpty()) {
            columns.values().forEach(table::addColumn);
        }
        database.addTable(table);
    }

    private void addPropsTable(Database database, String tableName) {

        Table table = new Table();
        table.setName(sanitizeTableName(tableName));
        easyPersistenceUtil.addInternalColumnsToPropsTable(table);
        database.addTable(table);
    }

    private void addAuditTable(Database database, String tableName, String deploymentTypeCode) {

        Table table = new Table();
        table.setName(sanitizeAuditTableName(tableName, deploymentTypeCode, true));
        easyPersistenceUtil.addInternalColumnsToAuditTable(table);
        database.addTable(table);
    }

    private String sanitizeAuditTableName(String tableName, String deploymentTypeCode, boolean addPrefix) {
        String auditTableNamePostfix = String.format("%s%s", deploymentTypeCode, "sn");

        if (addPrefix) {
            tableName = easyPersistenceUtil.getDatabaseSettings().getTablePrefix() + tableName;
        }

        int maxPrefixLength = easyPersistenceUtil.getPlatform().getSqlBuilder().getMaxTableNameLength() - auditTableNamePostfix.length();
        if (maxPrefixLength > 0 && tableName.length() > maxPrefixLength) {
            tableName = tableName.substring(0, maxPrefixLength - 1);
        }

        return tableName + auditTableNamePostfix;
    }

    private void addSuperTypeColumns(Map<String, Column> columns, String superType, boolean localized) {
        Set<AttributeDescriptorModel> attributeDescriptors = typeService.getAttributeDescriptorsForType(typeService.getComposedTypeForCode(superType));
        attributeDescriptors.forEach(descriptor -> addColumnForAttributeDescriptor(columns, descriptor, localized));
    }

    private void addColumnForAttributeDescriptor(Map<String, Column> columns,
                                                 AttributeDescriptorModel attributeDescriptor, boolean localized) {

        if (null == attributeDescriptor.getAttributeHandler() && null != attributeDescriptor.getDatabaseColumn() && localized == BooleanUtils.isTrue(attributeDescriptor.getLocalized())) {
            Column column;
            String columnName = this.sanitizeColumnName(attributeDescriptor.getDatabaseColumn());
            JdbcType jdbcType =
                    easyPersistenceUtil.getColumnTypeForAttributeType(attributeDescriptor.getAttributeType());

            if (StringUtils.equalsIgnoreCase("PK", columnName)) {
                column = easyPersistenceUtil.createColumn(columnName, jdbcType, false, true);
            } else {
                column = easyPersistenceUtil.createColumn(columnName, jdbcType, true, false);
            }

            LOG.debug("Attribute: {}, Column name: {}, ColumnType: {}",
                    attributeDescriptor.getQualifier(), column.getName(), column.getType());

            columns.put(column.getName(), column);
        }
    }

    private void addBaseItemDeploymentColumns(Map<String, Column> columns) {
        baseItemTableColumns.forEach((key, value) -> {
            JdbcType jdbcType =
                    easyPersistenceUtil.getColumnTypeForPersistenceType(value);
            Column column = easyPersistenceUtil.createColumn(key, jdbcType, true, false);
            LOG.debug("Column name: {}, ColumnType: {}", column.getName(), column.getType());
            columns.put(column.getName(), column);
        });
    }

    private String sanitizeTableName(String tableName) {
        Table table = new Table();
        table.setName(tableName);
        return DDLGeneratorUtils.getTableName(table, easyPersistenceUtil.getPlatform().getSqlBuilder(),
                easyPersistenceUtil.getDatabaseSettings(), true);
    }

    private String sanitizeColumnName(String columnName) {
        Column column = new Column();
        column.setName(columnName);
        return DDLGeneratorUtils.getColumnName(column, easyPersistenceUtil.getPlatform().getSqlBuilder());
    }

    public void setEasyPersistenceUtil(EasyPersistenceUtil easyPersistenceUtil) {
        this.easyPersistenceUtil = easyPersistenceUtil;
    }

    public void setTypeService(TypeService typeService) {
        this.typeService = typeService;
    }

    public void setBaseItemTableColumns(Map<String, String> baseItemTableColumns) {
        this.baseItemTableColumns = baseItemTableColumns;
    }

    public void setEasyItemBaseColumns(List<String> easyItemBaseColumns) {
        this.easyItemBaseColumns = easyItemBaseColumns;
    }
}
