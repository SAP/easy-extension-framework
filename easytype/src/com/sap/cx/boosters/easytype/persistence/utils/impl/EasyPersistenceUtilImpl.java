/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.persistence.utils.impl;

import com.sap.cx.boosters.easy.core.exception.EasySystemException;
import com.sap.cx.boosters.easytype.persistence.utils.EasyPersistenceUtil;
import de.hybris.bootstrap.config.ConfigUtil;
import de.hybris.bootstrap.config.PlatformConfig;
import de.hybris.bootstrap.ddl.*;
import de.hybris.bootstrap.ddl.jdbc.JdbcType;
import de.hybris.bootstrap.ddl.jdbc.PlatformJDBCMappingProvider;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.core.TenantPropertiesLoader;
import de.hybris.platform.core.model.c2l.LanguageModel;
import de.hybris.platform.core.model.type.AtomicTypeModel;
import de.hybris.platform.core.model.type.CollectionTypeModel;
import de.hybris.platform.core.model.type.MapTypeModel;
import de.hybris.platform.core.model.type.TypeModel;
import org.apache.commons.lang3.Strings;
import org.apache.ddlutils.Platform;
import org.apache.ddlutils.model.Column;
import org.apache.ddlutils.model.Index;
import org.apache.ddlutils.model.IndexColumn;
import org.apache.ddlutils.model.NonUniqueIndex;
import org.apache.ddlutils.model.Table;
import org.apache.ddlutils.model.UniqueIndex;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * The type Easy persistence util.
 */
public class EasyPersistenceUtilImpl implements EasyPersistenceUtil {

    private static final Logger LOG = LoggerFactory.getLogger(EasyPersistenceUtilImpl.class);

    private static final String MYSQL_WORKAROUND_LANG_PK = "mysql.workaround.index.langpk";
    /**
     * The constant ITEM PK.
     */
    public static final String ITEM_PK = "ITEMPK";
    /**
     * The constant ITEM TYPE PK.
     */
    public static final String ITEM_TYPE_PK = "ITEMTYPEPK";
    /**
     * The constant LANG PK.
     */
    public static final String LANGUAGE_PK = "LANGPK";
    /**
     * The constant HJMP_TS.
     */
    public static final String HJMP_TS = "hjmpTS";
    /**
     * The constant HYBRIS_PK.
     */
    public static final String HYBRIS_PK = "HYBRIS.PK";
    /**
     * The constant JAVA_LANG_LONG.
     */
    public static final String JAVA_LANG_LONG = "java.lang.Long";
    /**
     * The constant NAME.
     */
    public static final String NAME = "NAME";
    /**
     * The constant STRING.
     */
    public static final String STRING = "String";
    /**
     * The constant REALNAME.
     */
    public static final String REALNAME = "REALNAME";
    /**
     * The constant TYPE_1.
     */
    public static final String TYPE_1 = "TYPE1";
    /**
     * The constant VALUESTRING_1.
     */
    public static final String VALUESTRING_1 = "VALUESTRING1";
    /**
     * The constant INT.
     */
    public static final String INT = "int";
    /**
     * The constant HYBRIS_LONG_STRING.
     */
    public static final String HYBRIS_LONG_STRING = "HYBRIS.LONG_STRING";
    /**
     * The constant VALUE_1.
     */
    public static final String VALUE_1 = "VALUE1";
    /**
     * The constant JAVA_IO_SERIALIZABLE.
     */
    public static final String JAVA_IO_SERIALIZABLE = "java.io.Serializable";
    /**
     * The constant ID.
     */
    public static final String ID = "ID";
    /**
     * The constant TIMESTAMP.
     */
    public static final String TIMESTAMP = "timestamp";
    /**
     * The constant JAVA_UTIL_DATE.
     */
    public static final String JAVA_UTIL_DATE = "java.util.Date";
    /**
     * The constant CURRENTTIMESTAMP.
     */
    public static final String CURRENTTIMESTAMP = "currenttimestamp";
    /**
     * The constant MYSQL.
     */
    public static final String MYSQL = "mysql";
    /**
     * The constant TRUTH.
     */
    public static final String TRUE = "true";
    /**
     * The constant IDX.
     */
    public static final String IDX = "Idx";
    /**
     * The constant LANG_PK.
     */
    public static final String LANG_PK = "LangPk";
    /**
     * The constant HYBRIS_COMMA_SEPARATED_PKS.
     */
    public static final String HYBRIS_COMMA_SEPARATED_PKS = "HYBRIS.COMMA_SEPARATED_PKS";
    /**
     * The constant PK.
     */
    public static final String PK = "de.hybris.platform.core.PK";

    @Override
    public Platform getPlatform() {
        DatabaseSettings databaseSettings = this.getDatabaseSettings();
        return HybrisPlatformFactory.createInstance(databaseSettings,
                this.getDataSourceCreator(Registry.getCurrentTenantNoFallback()).createDataSource(databaseSettings));
    }

    @Override
    public DataSourceCreator getDataSourceCreator(Tenant tenant) {
        return databaseSettings -> tenant.getMasterDataSource();
    }

    @Override
    public DatabaseSettings getDatabaseSettings() {
        Tenant currentTenant = Registry.getCurrentTenantNoFallback();
        PropertiesLoader propertiesLoader = new TenantPropertiesLoader(currentTenant);

        return new HybrisDatabaseSettingsFactory(propertiesLoader).createDatabaseSettings();
    }

    @Override
    public HybrisDbScriptsExecutor getDBScriptExecutor() {
        Tenant currentTenant = Registry.getCurrentTenantNoFallback();
        return HybrisDbScriptsExecutorFactory.getExecutor(this.getDataSourceCreator(currentTenant)
                , this.getDatabaseSettings(), new TenantPropertiesLoader(currentTenant),
                false);
    }

    @Override
    public JdbcType getColumnTypeForAttributeType(TypeModel attributeType) {

        return this.getColumnTypeForPersistenceType(this.getPersistenceTypeForAttribute(attributeType));
    }

    @Override
    public JdbcType getColumnTypeForPersistenceType(String persistenceType) {
        return getJdbcProvider().getMapping(persistenceType);
    }

    @Override
    public void addInternalColumnsToLPTable(final Table lpTable) {
        if (lpTable == null) {
            return;
        }
        if (lpTable.findColumn(ITEM_PK) == null) {
            lpTable.addColumn(0, createColumn(ITEM_PK, getJdbcProvider().getMapping(HYBRIS_PK), false, true));
        }
        if (lpTable.findColumn(ITEM_TYPE_PK) == null) {
            lpTable.addColumn(1, createColumn(ITEM_TYPE_PK, getJdbcProvider().getMapping(HYBRIS_PK), false, false));
        }
        if (lpTable.findColumn(LANGUAGE_PK) == null) {
            lpTable.addColumn(2, createColumn(LANGUAGE_PK, getJdbcProvider().getMapping(HYBRIS_PK), false, true));
        }
    }

    @Override
    public void addInternalColumnsToPropsTable(final Table props) {
        if (props == null) {
            return;
        }
        if (props.findColumn(HJMP_TS) == null) {
            props.addColumn(0, createColumn(HJMP_TS, getJdbcProvider().getMapping(JAVA_LANG_LONG), true, false));
        }
        if (props.findColumn(ITEM_PK) == null) {
            props.addColumn(1, createColumn(ITEM_PK, getJdbcProvider().getMapping(HYBRIS_PK), false, true));
        }
        if (props.findColumn(ITEM_TYPE_PK) == null) {
            props.addColumn(2, createColumn(ITEM_TYPE_PK, getJdbcProvider().getMapping(HYBRIS_PK), true, false));
        }
        if (props.findColumn(NAME) == null) {
            props.addColumn(3, createColumn(NAME, getJdbcProvider().getMapping(String.class.getName()), false, true));
        }
        if (props.findColumn(LANGUAGE_PK) == null) {
            props.addColumn(4, createColumn(LANGUAGE_PK, getJdbcProvider().getMapping(HYBRIS_PK), false, true));
        }
        if (props.findColumn(REALNAME) == null) {
            props.addColumn(5, createColumn(REALNAME, getJdbcProvider().getMapping(STRING), true, false));
        }
        if (props.findColumn(TYPE_1) == null) {
            props.addColumn(6, createColumn(TYPE_1, getJdbcProvider().getMapping(INT), true, false));
        }
        if (props.findColumn(VALUESTRING_1) == null) {
            props.addColumn(7, createColumn(VALUESTRING_1, getJdbcProvider().getMapping(HYBRIS_LONG_STRING), true,
                    false));
        }
        if (props.findColumn(VALUE_1) == null) {
            props.addColumn(8, createColumn(VALUE_1, getJdbcProvider().getMapping(JAVA_IO_SERIALIZABLE), true,
                    false));
        }
    }

    private PlatformJDBCMappingProvider getJdbcProvider() {
        return this.getDatabaseSettings().getDataBaseProvider().getJdbcProvider();
    }

    @Override
    public void addInternalColumnsToAuditTable(final Table auditTable) {
        if (auditTable == null) {
            return;
        }
        if (auditTable.findColumn(ID) == null) {
            final Column idColumn = createColumn(ID, getJdbcProvider().getMapping(JAVA_LANG_LONG), false, true);
            idColumn.setAutoIncrement(true);
            auditTable.addColumn(0, idColumn);
        }
        if (auditTable.findColumn(ITEM_PK) == null) {
            auditTable.addColumn(1, createColumn(ITEM_PK, getJdbcProvider().getMapping(HYBRIS_PK), false, false));
        }
        if (auditTable.findColumn(ITEM_TYPE_PK) == null) {
            auditTable.addColumn(2, createColumn(ITEM_TYPE_PK, getJdbcProvider().getMapping(HYBRIS_PK), false, false));
        }
        if (auditTable.findColumn(TIMESTAMP) == null) {
            auditTable.addColumn(3, createColumn(TIMESTAMP, getJdbcProvider().getMapping(JAVA_UTIL_DATE), false, false));
        }
        if (auditTable.findColumn(CURRENTTIMESTAMP) == null) {
            auditTable.addColumn(4, createColumn(CURRENTTIMESTAMP, getJdbcProvider().getMapping(JAVA_UTIL_DATE), false, false));
        }
    }

    @Override
    public void addIndexesToLPTable(final Table lpTable, final String dbName, final PlatformConfig platformConfig) {
        if (MYSQL.equalsIgnoreCase(dbName)) {
            applyWorkaroundForLangPKs(lpTable, platformConfig);
        }
    }

    @Override
    public void applyWorkaroundForLangPKs(final Table lpTable, final PlatformConfig platformConfig) {
        final Properties properties = new Properties();

        ConfigUtil.loadRuntimeProperties(properties, platformConfig);

        final String mysqlWorkaroundForLang = properties.getProperty(MYSQL_WORKAROUND_LANG_PK);
        if (mysqlWorkaroundForLang == null) {
            return;
        }

        final String trimmedProperty = mysqlWorkaroundForLang.trim();

        // Mysql < 5.7 hangs on certain big queries - putting index on LangPK column fixes this situation
        if (trimmedProperty.equalsIgnoreCase(TRUE)) {
            final Column pkColumn = lpTable.findColumn(LANGUAGE_PK);
            lpTable.addIndex(createIndexForColumn(pkColumn, IDX + lpTable.getName() + LANG_PK));
        }
    }

    @Override
    public NonUniqueIndex createIndexForColumn(final Column pkColumn, final String name) {
        final IndexColumn indexColumn = new IndexColumn();
        indexColumn.setColumn(pkColumn);
        indexColumn.setSize(pkColumn.getSize());

        final NonUniqueIndex nonUniqueIndex = new NonUniqueIndex();
        nonUniqueIndex.setName(name);
        nonUniqueIndex.addColumn(indexColumn);

        return nonUniqueIndex;
    }

    @Override
    public Index createIndex(final String name, final boolean unique, final List<Column> columns) {
        final Index index = unique ? new UniqueIndex() : new NonUniqueIndex();
        index.setName(name);
        for (final Column column : columns) {
            final IndexColumn indexColumn = new IndexColumn(column);
            indexColumn.setSize(column.getSize());
            index.addColumn(indexColumn);
        }
        return index;
    }

    private static String toStoredName(final DatabaseMetaData metaData, final String tableName) throws SQLException {
        if (metaData.storesUpperCaseIdentifiers()) {
            return tableName.toUpperCase(Locale.ROOT);
        }
        return metaData.storesLowerCaseIdentifiers() ? tableName.toLowerCase(Locale.ROOT) : tableName;
    }

    @Override
    public Set<String> readColumnNames(final String tableName) {
        final Platform platform = this.getPlatform();
        final Connection connection = platform.borrowConnection();
        try {
            final DatabaseMetaData metaData = connection.getMetaData();
            final Set<String> columns = new HashSet<>();
            try (ResultSet result = metaData.getColumns(platform.getModelReader().getDefaultCatalogPattern(), platform.getModelReader().getDefaultSchemaPattern(),
                    toStoredName(metaData, tableName), null)) {
                while (result.next()) {
                    // The name is a pattern, in which an underscore stands for any character
                    if (tableName.equalsIgnoreCase(result.getString("TABLE_NAME"))) {
                        columns.add(result.getString("COLUMN_NAME").toLowerCase(Locale.ROOT));
                    }
                }
            }
            return columns;
        } catch (final SQLException exception) {
            throw new EasySystemException("The columns of table '" + tableName + "' could not be read.", exception);
        } finally {
            platform.returnConnection(connection);
        }
    }

    @Override
    public List<Index> readIndexes(final String tableName) {
        final Platform platform = this.getPlatform();
        final Connection connection = platform.borrowConnection();
        try {
            final DatabaseMetaData metaData = connection.getMetaData();
            final String storedName = toStoredName(metaData, tableName);
            final Map<String, SortedMap<Integer, String>> columns = new LinkedHashMap<>();
            final Map<String, Boolean> unique = new HashMap<>();
            try (ResultSet result = metaData.getIndexInfo(platform.getModelReader().getDefaultCatalogPattern(), platform.getModelReader().getDefaultSchemaPattern(), storedName, false, true)) {
                while (result.next()) {
                    final String name = result.getString("INDEX_NAME");
                    final String column = result.getString("COLUMN_NAME");
                    // Some databases also return statistics of the table, without a name
                    if (name != null && column != null) {
                        unique.put(name, !result.getBoolean("NON_UNIQUE"));
                        columns.computeIfAbsent(name, key -> new TreeMap<>()).put(result.getInt("ORDINAL_POSITION"), column);
                    }
                }
            }
            return columns.entrySet().stream().map(entry -> {
                final Index index = unique.get(entry.getKey()) ? new UniqueIndex() : new NonUniqueIndex();
                index.setName(entry.getKey());
                entry.getValue().values().forEach(column -> index.addColumn(new IndexColumn(column)));
                return index;
            }).toList();
        } catch (final SQLException exception) {
            throw new EasySystemException("The indexes of table '" + tableName + "' could not be read.", exception);
        } finally {
            platform.returnConnection(connection);
        }
    }

    @Override
    public long countDuplicates(final String tableName, final List<String> columns) {
        final String names = String.join(", ", columns);
        // For SQL Server an empty value is a value as any other. Elsewhere, rows with an empty value are never duplicates.
        final String condition = this.getDatabaseSettings().getDataBaseProvider() == DataBaseProvider.MSSQL ? ""
                : columns.stream().map(column -> column + " IS NOT NULL").collect(Collectors.joining(" AND ", " WHERE ", ""));
        final String sql = String.format("SELECT COUNT(*) FROM (SELECT %s FROM %s%s GROUP BY %s HAVING COUNT(*) > 1) duplicates", names, tableName, condition, names);
        final Platform platform = this.getPlatform();
        final Connection connection = platform.borrowConnection();
        // The names come from the type system, not from a request
        try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery(sql)) {
            result.next();
            return result.getLong(1);
        } catch (final SQLException exception) {
            throw new EasySystemException("The values of table '" + tableName + "' could not be checked.", exception);
        } finally {
            platform.returnConnection(connection);
        }
    }

    @Override
    public Column createColumn(final String colName, final JdbcType columnDetails, final boolean optional,
                               final boolean primaryKey) {
        final Column col = new Column();
        col.setName(colName);

        col.setRequired(!optional);
        col.setPrimaryKey(primaryKey);

        col.setTypeCode(columnDetails.getJdbcType());

        if (columnDetails.getSize() != null) {
            col.setSize(columnDetails.getSize());
        }
        if (columnDetails.getScale() > 0) {
            col.setScale(columnDetails.getScale());
        }

        col.setDefaultValue(columnDetails.getDefaultValue());

        return col;
    }

    private String getPersistenceTypeForAttribute(TypeModel attributeType) {
        String persistenceType;
        switch (attributeType) {
            case AtomicTypeModel ignored -> persistenceType = attributeType.getCode();
            case CollectionTypeModel ignored -> persistenceType = HYBRIS_COMMA_SEPARATED_PKS;
            case MapTypeModel mapType -> {
                if (Strings.CS.equals(mapType.getArgumentType().getCode(), LanguageModel._TYPECODE)) {
                    return getPersistenceTypeForAttribute(((MapTypeModel) attributeType).getReturntype());
                } else {
                    persistenceType = JAVA_IO_SERIALIZABLE;
                }
            }
            case null, default -> persistenceType = HYBRIS_PK;
        }

        if (Strings.CS.equals(persistenceType, PK)) {
            persistenceType = HYBRIS_PK;
        }

        LOG.debug("Attribute type: {}, Persistence Type: {}", null == attributeType ? null : attributeType.getCode(), persistenceType);

        return persistenceType;
    }

}
