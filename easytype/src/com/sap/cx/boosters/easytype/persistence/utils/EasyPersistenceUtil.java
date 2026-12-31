/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.persistence.utils;

import de.hybris.bootstrap.config.PlatformConfig;
import de.hybris.bootstrap.ddl.DataSourceCreator;
import de.hybris.bootstrap.ddl.DatabaseSettings;
import de.hybris.bootstrap.ddl.HybrisDbScriptsExecutor;
import de.hybris.bootstrap.ddl.jdbc.JdbcType;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.core.model.type.TypeModel;
import org.apache.ddlutils.Platform;
import org.apache.ddlutils.model.Column;
import org.apache.ddlutils.model.Index;
import org.apache.ddlutils.model.NonUniqueIndex;
import org.apache.ddlutils.model.Table;

import java.util.List;
import java.util.Set;


/**
 * The interface Easy persistence util.
 */
public interface EasyPersistenceUtil {

    /**
     * Gets platform.
     *
     * @return the platform
     */
    Platform getPlatform();

    /**
     * Gets data source creator.
     *
     * @param tenant the tenant
     *
     * @return the data source creator
     */
    DataSourceCreator getDataSourceCreator(final Tenant tenant);

    /**
     * Gets database settings.
     *
     * @return the database settings
     */
    DatabaseSettings getDatabaseSettings();

    /**
     * Gets db script executor.
     *
     * @return the db script executor
     */
    HybrisDbScriptsExecutor getDBScriptExecutor();

    /**
     * Gets column type for attribute type.
     *
     * @param attributeType the attribute type
     *
     * @return the column type for attribute type
     */
    JdbcType getColumnTypeForAttributeType(TypeModel attributeType);

    /**
     * Gets column type for persistence type.
     *
     * @param persistenceType the persistence type
     *
     * @return the column type for persistence type
     */
    JdbcType getColumnTypeForPersistenceType(String persistenceType);

    /**
     * Add internal columns to lp table.
     *
     * @param lpTable the lp table
     */
    void addInternalColumnsToLPTable(Table lpTable);

    /**
     * Add internal columns to props table.
     *
     * @param lpTable the lp table
     */
    void addInternalColumnsToPropsTable(Table lpTable);

    /**
     * Add internal columns to audit table.
     *
     * @param auditTable the audit table
     */
    void addInternalColumnsToAuditTable(Table auditTable);

    /**
     * Add indexes to lp table.
     *
     * @param lpTable        the lp table
     * @param dbName         the db name
     * @param platformConfig the platform config
     */
    void addIndexesToLPTable(Table lpTable, String dbName, final PlatformConfig platformConfig);

    /**
     * Apply workaround for lang p ks.
     *
     * @param lpTable        the lp table
     * @param platformConfig the platform config
     */
    void applyWorkaroundForLangPKs(Table lpTable, final PlatformConfig platformConfig);

    /**
     * Create index for column non unique index.
     *
     * @param pkColumn the pk column
     * @param name     the name
     *
     * @return the non unique index
     */
    NonUniqueIndex createIndexForColumn(Column pkColumn, String name);

    /**
     * Create column column.
     *
     * @param colName       the col name
     * @param columnDetails the column details
     * @param optional      the optional
     * @param primaryKey    the primary key
     *
     * @return the column
     */
    Column createColumn(String colName, JdbcType columnDetails, boolean optional,
                        boolean primaryKey);

    /**
     * Creates the description of an index, not the index itself.
     *
     * @param name    the name of the index
     * @param unique  if the index is unique
     * @param columns the columns in their order
     * @return the index
     */
    Index createIndex(String name, boolean unique, List<Column> columns);

    /**
     * Reads the indexes of one table from the database.
     *
     * @param tableName the name of the table, upper and lower case do not matter
     * @return the indexes with their columns
     */
    List<Index> readIndexes(String tableName);

    /**
     * Reads the names of the columns of one table from the database.
     *
     * @param tableName the name of the table, upper and lower case do not matter
     * @return the names in lower case, empty if there is no such table
     */
    Set<String> readColumnNames(String tableName);

    /**
     * Counts the values that would violate a unique index.
     *
     * @param tableName the name of the table
     * @param columns   the names of the columns
     * @return the number of values that exist more than once
     */
    long countDuplicates(String tableName, List<String> columns);
}
