/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.persistence.impl;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.persistence.EasySQLGenerator;
import com.sap.cx.boosters.easytype.persistence.utils.EasyPersistenceUtil;
import de.hybris.bootstrap.ddl.DDLGeneratorUtils;
import de.hybris.bootstrap.ddl.jdbc.JdbcType;
import de.hybris.platform.core.model.type.AttributeDescriptorModel;
import de.hybris.platform.servicelayer.type.TypeService;
import org.apache.commons.beanutils.DynaBean;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.text.TextStringBuilder;
import org.apache.ddlutils.Platform;
import org.apache.ddlutils.model.Column;
import org.apache.ddlutils.model.Database;
import org.apache.ddlutils.model.Table;
import org.apache.ddlutils.platform.SqlBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.util.*;

/**
 * The type Easy sql generator.
 */
public class EasySQLGeneratorImpl implements EasySQLGenerator {

    private static final Logger LOG = LoggerFactory.getLogger(EasySQLGeneratorImpl.class);

    /**
     * The constant TYPECODE.
     */
    public static final String TYPECODE = "Typecode";

    /**
     * The constant TABLENAME.
     */
    public static final String TABLENAME = "TableName";

    /**
     * The constant PROPSTABLENAME.
     */
    public static final String PROPSTABLENAME = "PropsTableName";

    /**
     * The constant NAME.
     */
    public static final String NAME = "Name";

    /**
     * The constant PACKAGENAME.
     */
    public static final String PACKAGENAME = "PackageName";

    /**
     * The constant SUPERNAME.
     */
    public static final String SUPERNAME = "SuperName";

    /**
     * The constant EXTENSIONNAME.
     */
    public static final String EXTENSIONNAME = "ExtensionName";

    /**
     * The constant MODIFIERS.
     */
    public static final String MODIFIERS = "Modifiers";

    /**
     * The constant TYPESYSTEMNAME.
     */
    public static final String TYPESYSTEMNAME = "TypeSystemName";

    /**
     * The constant AUDITTABLENAME.
     */
    public static final String AUDITTABLENAME = "AuditTableName";
    private static final String JAVA_LANG_STRING = "java.lang.String";
    private static final String ITEM_JNDI_NAME = "ItemJNDIName";
    private static final String ITEM_TYPE_CODE = "ItemTypeCode";
    private static final String INTERNAL_CODE = "InternalCode";

    private EasyPersistenceUtil easyPersistenceUtil;

    private TypeService typeService;

    private Map<String, String> baseItemTableColumns;

    private List<String> easyItemBaseColumns;

    @Override
    public synchronized String generateDDLForType(String tableName, String deploymentTypeCode, String superType,
                                                  String propsTableName) {
        Database database = new Database();

        addItemTable(database, tableName, superType);

        addLpTable(database, tableName, superType);

        if (null != propsTableName) {
            addPropsTable(database, propsTableName);
        }

        addAuditTable(database, tableName, deploymentTypeCode);

        String sql = null;
        Platform platform = easyPersistenceUtil.getPlatform();
        final boolean commentsBefore = platform.isSqlCommentsOn();
        try(StringWriter buffer = new StringWriter()) {
            platform.setSqlCommentsOn(false);
            final SqlBuilder sqlBuilder = platform.getSqlBuilder();
            sqlBuilder.setWriter(buffer);
            sqlBuilder.createTables(database, true);
            sql = buffer.toString();
        } catch (IOException exception) {
            LOG.error("Error occurred while generating DDL statements", exception);
        } finally {
            platform.setSqlCommentsOn(commentsBefore);
        }

        return sql;


    }

    @Override
    public String generateYDeploymentsInsertSQL(Map<String, String> valuesMap) {

        Database database = new Database();

        Table ydeployments = new Table();
        ydeployments.setName(sanitizeTableName("ydeployments"));
        database.addTable(ydeployments);
        ydeployments.addColumn(easyPersistenceUtil.createColumn(TYPECODE,
                easyPersistenceUtil.getColumnTypeForPersistenceType("int"), false, false));
        ydeployments.addColumn(easyPersistenceUtil.createColumn(TABLENAME,
                easyPersistenceUtil.getColumnTypeForPersistenceType(JAVA_LANG_STRING), true, false));
        ydeployments.addColumn(easyPersistenceUtil.createColumn(PROPSTABLENAME,
                easyPersistenceUtil.getColumnTypeForPersistenceType(JAVA_LANG_STRING), true, false));
        ydeployments.addColumn(easyPersistenceUtil.createColumn(NAME,
                easyPersistenceUtil.getColumnTypeForPersistenceType(JAVA_LANG_STRING), false, true));
        ydeployments.addColumn(easyPersistenceUtil.createColumn(PACKAGENAME,
                easyPersistenceUtil.getColumnTypeForPersistenceType(JAVA_LANG_STRING), false, false));
        ydeployments.addColumn(easyPersistenceUtil.createColumn(SUPERNAME,
                easyPersistenceUtil.getColumnTypeForPersistenceType(JAVA_LANG_STRING), true, false));
        ydeployments.addColumn(easyPersistenceUtil.createColumn(EXTENSIONNAME,
                easyPersistenceUtil.getColumnTypeForPersistenceType(JAVA_LANG_STRING), false, false));
        ydeployments.addColumn(easyPersistenceUtil.createColumn(MODIFIERS,
                easyPersistenceUtil.getColumnTypeForPersistenceType("int"), false, false));
        ydeployments.addColumn(easyPersistenceUtil.createColumn(TYPESYSTEMNAME,
                easyPersistenceUtil.getColumnTypeForPersistenceType(JAVA_LANG_STRING), false, true));
        ydeployments.addColumn(easyPersistenceUtil.createColumn(AUDITTABLENAME,
                easyPersistenceUtil.getColumnTypeForPersistenceType(JAVA_LANG_STRING), true, false));

        DynaBean dynaBean = database.createDynaBeanFor(database.findTable(ydeployments.getName()));

        dynaBean.set(TYPECODE, valuesMap.get(TYPECODE));
        dynaBean.set(TABLENAME, valuesMap.get(TABLENAME));
        if (valuesMap.containsKey(PROPSTABLENAME)) {
            dynaBean.set(PROPSTABLENAME, valuesMap.get(PROPSTABLENAME));
        } else {
            dynaBean.set(PROPSTABLENAME, "props");
        }
        dynaBean.set(NAME, valuesMap.get(NAME));
        dynaBean.set(PACKAGENAME, EasytypeConstants.DEFAULT_PERSISTENCE_PACKAGE);
        dynaBean.set(SUPERNAME, EasytypeConstants.GENERIC_ITEM_PERSISTENCE_CLASS);
        dynaBean.set(EXTENSIONNAME, EasytypeConstants.EXTENSIONNAME);
        dynaBean.set(MODIFIERS, 2);
        dynaBean.set(TYPESYSTEMNAME, easyPersistenceUtil.getDatabaseSettings().getTypeSystemName());
        dynaBean.set(AUDITTABLENAME, sanitizeAuditTableName(valuesMap.get(TABLENAME), valuesMap.get(TYPECODE), false));
        TextStringBuilder builder = new TextStringBuilder();
        builder.append(easyPersistenceUtil.getPlatform().getDeleteSql(database, dynaBean))
                .append(easyPersistenceUtil.getPlatform().getSqlBuilder().getPlatformInfo().getSqlCommandDelimiter())
                .appendNewLine()
                .append(easyPersistenceUtil.getPlatform().getInsertSql(database, dynaBean))
                .append(easyPersistenceUtil.getPlatform().getSqlBuilder().getPlatformInfo().getSqlCommandDelimiter());
        return builder.toString();
    }

    @Override
    public String generateComposedTypeUpdateSQL(Map<String, String> valuesMap) {

        Database database = new Database();

        Table composedtypes = new Table();
        composedtypes.setName(sanitizeTableName("composedtypes"));
        database.addTable(composedtypes);
        composedtypes.addColumn(easyPersistenceUtil.createColumn(ITEM_JNDI_NAME,
                easyPersistenceUtil.getColumnTypeForPersistenceType(JAVA_LANG_STRING), true, false));
        composedtypes.addColumn(easyPersistenceUtil.createColumn(ITEM_TYPE_CODE,
                easyPersistenceUtil.getColumnTypeForPersistenceType("int"), true, false));
        composedtypes.addColumn(easyPersistenceUtil.createColumn(INTERNAL_CODE,
                easyPersistenceUtil.getColumnTypeForPersistenceType(JAVA_LANG_STRING), false, true));

        DynaBean dynaBean = database.createDynaBeanFor(database.findTable(composedtypes.getName()));

        dynaBean.set(ITEM_JNDI_NAME, valuesMap.get(ITEM_JNDI_NAME));
        dynaBean.set(ITEM_TYPE_CODE, valuesMap.get(ITEM_TYPE_CODE));

        dynaBean.set(INTERNAL_CODE, valuesMap.get(INTERNAL_CODE));

        return easyPersistenceUtil.getPlatform().getUpdateSql(database, dynaBean) + easyPersistenceUtil.getPlatform().getSqlBuilder().getPlatformInfo().getSqlCommandDelimiter();

    }

    @Override
    public String generateDDLForAttribute(String itemTableName, String lpTableName, List<Column> columns, List<Column> localizedColumns) {

        var oldDatabase = new Database();
        var newDatabase = new Database();

        var t0 = System.currentTimeMillis();
        var database = easyPersistenceUtil.getPlatform().readModelFromDatabase(null);
        LOG.debug("db model read in {} ms",System.currentTimeMillis()-t0);

        var table = Arrays.stream(database.getTables()).filter(it -> itemTableName.equalsIgnoreCase(it.getName())).findAny();
        var lpTable = Arrays.stream(database.getTables()).filter(it -> lpTableName.equalsIgnoreCase(it.getName())).findAny();

        if (table.isPresent()) {
            oldDatabase.addTable(table.get());
            newDatabase.addTable(buildNewTable(table.get(), columns));
        }

        if (lpTable.isPresent()) {
            oldDatabase.addTable(lpTable.get());
            newDatabase.addTable(buildNewTable(lpTable.get(), localizedColumns));
        }

        var sqlBuilder = easyPersistenceUtil.getPlatform().getSqlBuilder();

        String ddlSQLStatement;
        try (Writer writer = new StringWriter()) {
            sqlBuilder.setWriter(writer);
            sqlBuilder.alterDatabase(oldDatabase, newDatabase, null);
            ddlSQLStatement = writer.toString();
        } catch (IOException exception) {
            ddlSQLStatement = null;
        } finally {
            sqlBuilder.setWriter(null);
        }

        return ddlSQLStatement;

    }

    private static Table buildNewTable(Table oldItemTable, List<Column> columns) {
        Table newItemTable = new Table();
        newItemTable.setName(oldItemTable.getName());
        newItemTable.addColumns(Arrays.stream(oldItemTable.getColumns()).toList());
        newItemTable.addIndices(Arrays.stream(oldItemTable.getIndices()).toList());
        newItemTable.addForeignKeys(Arrays.asList(oldItemTable.getForeignKeys()));
        newItemTable.addColumns(columns);
        return newItemTable;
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
        String databaseColumnName = attributeDescriptor.getDatabaseColumn() == null ? attributeDescriptor.getProposedDatabaseColumn() : attributeDescriptor.getDatabaseColumn();

        if (null == attributeDescriptor.getAttributeHandler() && null != databaseColumnName && localized == BooleanUtils.isTrue(attributeDescriptor.getLocalized())) {
            Column column;
            String columnName = this.sanitizeColumnName(databaseColumnName);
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

    /**
     * Sets easy persistence util.
     *
     * @param easyPersistenceUtil the easy persistence util
     */
    public void setEasyPersistenceUtil(EasyPersistenceUtil easyPersistenceUtil) {
        this.easyPersistenceUtil = easyPersistenceUtil;
    }

    /**
     * Sets type service.
     *
     * @param typeService the type service
     */
    public void setTypeService(TypeService typeService) {
        this.typeService = typeService;
    }

    /**
     * Sets base item table columns.
     *
     * @param baseItemTableColumns the base item table columns
     */
    public void setBaseItemTableColumns(Map<String, String> baseItemTableColumns) {
        this.baseItemTableColumns = baseItemTableColumns;
    }

    /**
     * Sets easy item base columns.
     *
     * @param easyItemBaseColumns the easy item base columns
     */
    public void setEasyItemBaseColumns(List<String> easyItemBaseColumns) {
        this.easyItemBaseColumns = easyItemBaseColumns;
    }
}
