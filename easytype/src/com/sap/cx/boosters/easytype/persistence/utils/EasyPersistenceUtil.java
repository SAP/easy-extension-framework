package com.sap.cx.boosters.easytype.persistence.utils;

import de.hybris.bootstrap.config.PlatformConfig;
import de.hybris.bootstrap.ddl.DataSourceCreator;
import de.hybris.bootstrap.ddl.DatabaseSettings;
import de.hybris.bootstrap.ddl.HybrisDbScriptsExecutor;
import de.hybris.bootstrap.ddl.jdbc.JdbcType;
import de.hybris.bootstrap.ddl.jdbc.PlatformJDBCMappingProvider;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.core.model.type.TypeModel;
import org.apache.ddlutils.Platform;
import org.apache.ddlutils.model.Column;
import org.apache.ddlutils.model.NonUniqueIndex;
import org.apache.ddlutils.model.Table;


public interface EasyPersistenceUtil {

    Platform getPlatform();

    DataSourceCreator getDataSourceCreator(final Tenant tenant);

    DatabaseSettings getDatabaseSettings();

    HybrisDbScriptsExecutor getDBScriptExecutor();

    JdbcType getColumnTypeForAttributeType(TypeModel attributeType);

    JdbcType getColumnTypeForPersistenceType(String persistenceType);

    void addInternalColumnsToLPTable(Table lpTable);

    void addInternalColumnsToPropsTable(Table lpTable);

    void addInternalColumnsToAuditTable(Table auditTable);

    void addIndexesToLPTable(Table lpTable, String dbName, final PlatformConfig platformConfig);

    void applyWorkaroundForLangPKs(Table lpTable, final PlatformConfig platformConfig);

    NonUniqueIndex createIndexForColumn(Column pkColumn, String name);

    Column createColumn(String colName, JdbcType columnDetails, boolean optional,
                        boolean primaryKey);
}
