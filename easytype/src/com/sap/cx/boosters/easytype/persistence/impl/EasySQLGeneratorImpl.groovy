/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.persistence.impl

import com.sap.cx.boosters.easytype.constants.EasytypeConstants
import com.sap.cx.boosters.easytype.persistence.EasySQLGenerator
import com.sap.cx.boosters.easytype.persistence.utils.EasyPersistenceUtil
import de.hybris.bootstrap.ddl.DDLGeneratorUtils
import de.hybris.bootstrap.ddl.jdbc.JdbcType
import de.hybris.platform.core.model.type.AttributeDescriptorModel
import de.hybris.platform.servicelayer.type.TypeService
import org.apache.commons.collections4.CollectionUtils
import org.apache.commons.lang3.BooleanUtils
import org.apache.commons.lang3.Strings
import org.apache.commons.text.TextStringBuilder
import org.apache.ddlutils.Platform
import org.apache.ddlutils.model.Column
import org.apache.ddlutils.model.Database
import org.apache.ddlutils.model.Index
import org.apache.ddlutils.model.Table
import org.apache.ddlutils.platform.DatabaseMetaDataWrapper
import org.apache.ddlutils.platform.SqlBuilder
import org.apache.ddlutils.platform.mssql.MSSqlPlatform
import org.slf4j.Logger
import org.slf4j.LoggerFactory

import java.sql.SQLException

/**
 * The type Easy sql generator.
 */
class EasySQLGeneratorImpl implements EasySQLGenerator {

    private static final Logger LOG = LoggerFactory.getLogger(EasySQLGeneratorImpl.class)

    private EasyPersistenceUtil easyPersistenceUtil

    private TypeService typeService

    private Map<String, String> baseItemTableColumns

    private List<String> easyItemBaseColumns

    @Override
    synchronized String generateDDLForType(String tableName, String deploymentTypeCode, String superType,
                                               String propsTableName, boolean createLpTable) {
        Database database = new Database()

        addItemTable(database, tableName, superType)

        if(createLpTable){
            addLpTable(database, tableName, superType)
        }

        if (null != propsTableName) {
            addPropsTable(database, propsTableName)
        }

        addAuditTable(database, tableName, deploymentTypeCode)

        String sql = null
        Platform platform = easyPersistenceUtil.getPlatform()
        final boolean commentsBefore = platform.isSqlCommentsOn()
        try (StringWriter buffer = new StringWriter()) {
            platform.setSqlCommentsOn(false)
            final SqlBuilder sqlBuilder = platform.getSqlBuilder()
            sqlBuilder.setWriter(buffer)
            sqlBuilder.createTables(database, true)
            sql = buffer.toString()
        } catch (IOException exception) {
            LOG.error("Error occurred while generating DDL statements", exception)
        } finally {
            platform.setSqlCommentsOn(commentsBefore)
        }

        return sql


    }

    @Override
    String generateYDeploymentsInsertSQL(Map<String, String> valuesMap) {

        Database database = new Database()

        Table ydeployments = new Table()
        ydeployments.setName(sanitizeTableName("ydeployments"))
        database.addTable(ydeployments)
        ydeployments.addColumn(easyPersistenceUtil.createColumn(TYPECODE,
                easyPersistenceUtil.getColumnTypeForPersistenceType("int"), false, false))
        ydeployments.addColumn(easyPersistenceUtil.createColumn(TABLENAME,
                easyPersistenceUtil.getColumnTypeForPersistenceType(JAVA_LANG_STRING), true, false))
        ydeployments.addColumn(easyPersistenceUtil.createColumn(PROPSTABLENAME,
                easyPersistenceUtil.getColumnTypeForPersistenceType(JAVA_LANG_STRING), true, false))
        ydeployments.addColumn(easyPersistenceUtil.createColumn(NAME,
                easyPersistenceUtil.getColumnTypeForPersistenceType(JAVA_LANG_STRING), false, true))
        ydeployments.addColumn(easyPersistenceUtil.createColumn(PACKAGENAME,
                easyPersistenceUtil.getColumnTypeForPersistenceType(JAVA_LANG_STRING), false, false))
        ydeployments.addColumn(easyPersistenceUtil.createColumn(SUPERNAME,
                easyPersistenceUtil.getColumnTypeForPersistenceType(JAVA_LANG_STRING), true, false))
        ydeployments.addColumn(easyPersistenceUtil.createColumn(EXTENSIONNAME,
                easyPersistenceUtil.getColumnTypeForPersistenceType(JAVA_LANG_STRING), false, false))
        ydeployments.addColumn(easyPersistenceUtil.createColumn(MODIFIERS,
                easyPersistenceUtil.getColumnTypeForPersistenceType("int"), false, false))
        ydeployments.addColumn(easyPersistenceUtil.createColumn(TYPESYSTEMNAME,
                easyPersistenceUtil.getColumnTypeForPersistenceType(JAVA_LANG_STRING), false, true))
        ydeployments.addColumn(easyPersistenceUtil.createColumn(AUDITTABLENAME,
                easyPersistenceUtil.getColumnTypeForPersistenceType(JAVA_LANG_STRING), true, false))

        def dynaBean = database.createDynaBeanFor(database.findTable(ydeployments.getName()))

        dynaBean.set(TYPECODE, valuesMap.get(TYPECODE))
        dynaBean.set(TABLENAME, valuesMap.get(TABLENAME))
        dynaBean.set(PROPSTABLENAME, valuesMap.getOrDefault(PROPSTABLENAME, "props"))
        dynaBean.set(NAME, valuesMap.get(NAME))
        dynaBean.set(PACKAGENAME, valuesMap.get(PACKAGENAME))
        dynaBean.set(SUPERNAME, valuesMap.get(SUPERNAME))
        dynaBean.set(EXTENSIONNAME, EasytypeConstants.EXTENSIONNAME)
        dynaBean.set(MODIFIERS, 2)
        dynaBean.set(TYPESYSTEMNAME, easyPersistenceUtil.getDatabaseSettings().getTypeSystemName())
        dynaBean.set(AUDITTABLENAME, sanitizeAuditTableName(valuesMap.get(TABLENAME), valuesMap.get(TYPECODE), false))
        TextStringBuilder builder = new TextStringBuilder()
        builder.append(easyPersistenceUtil.getPlatform().getDeleteSql(database, dynaBean))
                .append(easyPersistenceUtil.getPlatform().getSqlBuilder().getPlatformInfo().getSqlCommandDelimiter())
                .appendNewLine()
                .append(easyPersistenceUtil.getPlatform().getInsertSql(database, dynaBean))
                .append(easyPersistenceUtil.getPlatform().getSqlBuilder().getPlatformInfo().getSqlCommandDelimiter())
        return builder.toString()
    }

    @Override
    String generateTypeUpdateSQL(Map<String, String> valuesMap) {

        Database database = new Database()

        Table composedtypes = new Table()
        composedtypes.setName(sanitizeTableName("composedtypes"))
        database.addTable(composedtypes)
        composedtypes.addColumn(easyPersistenceUtil.createColumn(ITEM_JNDI_NAME,
                easyPersistenceUtil.getColumnTypeForPersistenceType(JAVA_LANG_STRING), true, false))
        composedtypes.addColumn(easyPersistenceUtil.createColumn(ITEM_TYPE_CODE,
                easyPersistenceUtil.getColumnTypeForPersistenceType("int"), true, false))
        composedtypes.addColumn(easyPersistenceUtil.createColumn(INTERNAL_CODE,
                easyPersistenceUtil.getColumnTypeForPersistenceType(JAVA_LANG_STRING), false, true))

        def dynaBean = database.createDynaBeanFor(database.findTable(composedtypes.getName()))

        dynaBean.set(ITEM_JNDI_NAME, valuesMap.get(ITEM_JNDI_NAME))
        dynaBean.set(ITEM_TYPE_CODE, valuesMap.get(ITEM_TYPE_CODE))

        dynaBean.set(INTERNAL_CODE, valuesMap.get(INTERNAL_CODE))

        return easyPersistenceUtil.getPlatform().getUpdateSql(database, dynaBean) + easyPersistenceUtil.getPlatform().getSqlBuilder().getPlatformInfo().getSqlCommandDelimiter()

    }

    @Override
    String generateDDLForAttribute(String itemTableName, String lpTableName, List<Column> columns,
                                   List<Column> localizedColumns) {
        LOG.debug("Generating the DDL for attributes ...")
        Database oldDatabase = new Database()
        Database newDatabase = new Database()

        Platform platform = easyPersistenceUtil.getPlatform()

        updateColumnsForTable(itemTableName, platform, columns, oldDatabase, newDatabase)
        updateColumnsForTable(lpTableName, platform, localizedColumns, oldDatabase, newDatabase)

        SqlBuilder sqlBuilder = platform.getSqlBuilder()

        String ddlSQLStatement = null
        try (Writer writer = new StringWriter()) {
            sqlBuilder.setWriter(writer)
            sqlBuilder.alterDatabase(oldDatabase, newDatabase, null)
            ddlSQLStatement = writer.toString()
        } catch (IOException exception) {
            LOG.error("SQL error occurred while generating sql", exception)
        } finally {
            sqlBuilder.setWriter(null)
        }

        LOG.debug("Generated the DDL for attributes ...")

        return ddlSQLStatement
    }

    @Override
    String generateDDLForIndex(String tableName, Index index) {
        SqlBuilder sqlBuilder = easyPersistenceUtil.getPlatform().getSqlBuilder()
        // The index is the only difference between both, so nothing else is changed
        try (Writer writer = new StringWriter()) {
            sqlBuilder.setWriter(writer)
            sqlBuilder.alterDatabase(createDatabaseForIndex(tableName, index, false), createDatabaseForIndex(tableName, index, true), null)
            return writer.toString()
        } finally {
            sqlBuilder.setWriter(null)
        }
    }

    private static Database createDatabaseForIndex(String tableName, Index index, boolean withIndex) {
        Database database = new Database()
        updateDatabase(database, tableName, index.columns*.column)
        if (withIndex) {
            database.getTable(0).addIndex(index)
        }
        return database
    }

    private void updateColumnsForTable(String table, Platform platform, List<Column> columns, Database oldDatabase, Database newDatabase) {
        if (null != table) {
            List<Column> existingColumns = new ArrayList<>()
            if (platform.getName() != MSSqlPlatform.DATABASENAME) {
                existingColumns = getExistingColumns(platform, table)
            }
            updateDatabase(oldDatabase, table, existingColumns)
            // Not added to the list of the caller, who uses it for other tables too
            updateDatabase(newDatabase, table, existingColumns + columns)
        }
    }

    private List<Column> getExistingColumns(Platform platform, String table) {
        String tableName = sanitizeTableName(table)
        var connection = platform.borrowConnection()
        var reader = platform.getModelReader()
        List<Column> existingColumns = new ArrayList<>()
        try {
            var metaData = new DatabaseMetaDataWrapper()
            metaData.setMetaData(connection.getMetaData())
            metaData.setCatalog(reader.getDefaultCatalogPattern())
            metaData.setSchemaPattern(reader.getDefaultSchemaPattern())
            metaData.setTableTypes(reader.getDefaultTableTypes())

            existingColumns.addAll(reader.readColumns(metaData, tableName.toUpperCase()))
            if (CollectionUtils.isEmpty(existingColumns)) {
                existingColumns.addAll(reader.readColumns(metaData, tableName))
            }
        } catch (SQLException exception) {
            LOG.error("SQL error occurred while retrieving the list of columns from existing table", exception)
        } finally {
            platform.returnConnection(connection)
        }
        return existingColumns
    }

    private static void updateDatabase(Database database, String itemTableName, List<Column> columns) {

        Table table = new Table()
        table.setName(itemTableName)
        database.addTable(table)
        if (CollectionUtils.isNotEmpty(columns)) {
            table.addColumns(columns)
        }
    }

    private void addItemTable(Database database, String tableName, String superType) {
        Table table = new Table()
        table.setName(sanitizeTableName(tableName))
        Map<String, Column> columns = new HashMap<>()
        addBaseItemDeploymentColumns(columns)
        addSuperTypeColumns(columns, superType, false)

        easyItemBaseColumns.forEach(columnName -> {
            table.addColumn(columns.get(columnName))
            columns.remove(columnName)
        })

        if (!columns.isEmpty()) {
            columns.values().forEach(table::addColumn)
        }

        database.addTable(table)
    }


    private void addLpTable(Database database, String tableName, String superType) {

        Table table = new Table()
        table.setName(sanitizeTableName(tableName + "lp"))
        easyPersistenceUtil.addInternalColumnsToLPTable(table)
        Map<String, Column> columns = new HashMap<>()
        addSuperTypeColumns(columns, superType, true)
        if (!columns.isEmpty()) {
            columns.values().forEach(table::addColumn)
        }
        database.addTable(table)
    }

    private void addPropsTable(Database database, String tableName) {

        Table table = new Table()
        table.setName(sanitizeTableName(tableName))
        easyPersistenceUtil.addInternalColumnsToPropsTable(table)
        database.addTable(table)
    }

    private void addAuditTable(Database database, String tableName, String deploymentTypeCode) {

        Table table = new Table()
        table.setName(sanitizeAuditTableName(tableName, deploymentTypeCode, true))
        easyPersistenceUtil.addInternalColumnsToAuditTable(table)
        database.addTable(table)
    }

    private String sanitizeAuditTableName(String tableName, String deploymentTypeCode, boolean addPrefix) {
        String auditTableNamePostfix = String.format("%s%s", deploymentTypeCode, "sn")

        if (addPrefix) {
            tableName = easyPersistenceUtil.getDatabaseSettings().getTablePrefix() + tableName
        }

        int maxPrefixLength = easyPersistenceUtil.getPlatform().getSqlBuilder().getMaxTableNameLength() - auditTableNamePostfix.length()
        if (maxPrefixLength > 0 && tableName.length() > maxPrefixLength) {
            tableName = tableName.substring(0, maxPrefixLength - 1)
        }

        return tableName + auditTableNamePostfix
    }

    private void addSuperTypeColumns(Map<String, Column> columns, String superType, boolean localized) {
        Set<AttributeDescriptorModel> attributeDescriptors = typeService.getAttributeDescriptorsForType(typeService.getComposedTypeForCode(superType))
        attributeDescriptors.forEach(descriptor -> addColumnForAttributeDescriptor(columns, descriptor, localized))
    }

    private void addColumnForAttributeDescriptor(Map<String, Column> columns,
                                                 AttributeDescriptorModel attributeDescriptor, boolean localized) {
        String databaseColumnName = attributeDescriptor.getDatabaseColumn() == null ? attributeDescriptor.getProposedDatabaseColumn() : attributeDescriptor.getDatabaseColumn()

        if (null == attributeDescriptor.getAttributeHandler() && null != databaseColumnName && localized == BooleanUtils.isTrue(attributeDescriptor.getLocalized())) {
            Column column
            String columnName = this.sanitizeColumnName(databaseColumnName)
            JdbcType jdbcType =
                    easyPersistenceUtil.getColumnTypeForAttributeType(attributeDescriptor.getAttributeType())

            if (Strings.CI.equals("PK", columnName)) {
                column = easyPersistenceUtil.createColumn(columnName, jdbcType, false, true)
            } else {
                column = easyPersistenceUtil.createColumn(columnName, jdbcType, true, false)
            }

            LOG.debug("Attribute: {}, Column name: {}, ColumnType: {}",
                    attributeDescriptor.getQualifier(), column.getName(), column.getType())

            columns.put(column.getName(), column)
        }
    }

    private void addBaseItemDeploymentColumns(Map<String, Column> columns) {
        baseItemTableColumns.forEach((key, value) -> {
            JdbcType jdbcType =
                    easyPersistenceUtil.getColumnTypeForPersistenceType(value)
            Column column = easyPersistenceUtil.createColumn(key, jdbcType, true, false)
            LOG.debug("Column name: {}, ColumnType: {}", column.getName(), column.getType())
            columns.put(column.getName(), column)
        })
    }

    private String sanitizeTableName(String tableName) {
        Table table = new Table()
        table.setName(tableName)
        return DDLGeneratorUtils.getTableName(table, easyPersistenceUtil.getPlatform().getSqlBuilder(),
                easyPersistenceUtil.getDatabaseSettings(), true)
    }

    private String sanitizeColumnName(String columnName) {
        Column column = new Column()
        column.setName(columnName)
        return DDLGeneratorUtils.getColumnName(column, easyPersistenceUtil.getPlatform().getSqlBuilder())
    }

    /**
     * Sets easy persistence util.
     *
     * @param easyPersistenceUtil the easy persistence util
     */
    void setEasyPersistenceUtil(EasyPersistenceUtil easyPersistenceUtil) {
        this.easyPersistenceUtil = easyPersistenceUtil
    }

    /**
     * Sets type service.
     *
     * @param typeService the type service
     */
    void setTypeService(TypeService typeService) {
        this.typeService = typeService
    }

    /**
     * Sets base item table columns.
     *
     * @param baseItemTableColumns the base item table columns
     */
    void setBaseItemTableColumns(Map<String, String> baseItemTableColumns) {
        this.baseItemTableColumns = baseItemTableColumns
    }

    /**
     * Sets easy item base columns.
     *
     * @param easyItemBaseColumns the easy item base columns
     */
    void setEasyItemBaseColumns(List<String> easyItemBaseColumns) {
        this.easyItemBaseColumns = easyItemBaseColumns
    }
}
