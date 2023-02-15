/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.persistence.utils.impl;

import com.sap.cx.boosters.easytype.persistence.utils.EasyPersistenceUtil;
import de.hybris.bootstrap.config.ConfigUtil;
import de.hybris.bootstrap.config.PlatformConfig;
import de.hybris.bootstrap.ddl.DataSourceCreator;
import de.hybris.bootstrap.ddl.DatabaseSettings;
import de.hybris.bootstrap.ddl.HybrisDatabaseSettingsFactory;
import de.hybris.bootstrap.ddl.HybrisDbScriptsExecutor;
import de.hybris.bootstrap.ddl.HybrisDbScriptsExecutorFactory;
import de.hybris.bootstrap.ddl.HybrisPlatformFactory;
import de.hybris.bootstrap.ddl.PropertiesLoader;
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
import org.apache.commons.lang3.StringUtils;
import org.apache.ddlutils.Platform;
import org.apache.ddlutils.model.Column;
import org.apache.ddlutils.model.IndexColumn;
import org.apache.ddlutils.model.NonUniqueIndex;
import org.apache.ddlutils.model.Table;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Properties;

/**
 * The type Easy persistence util.
 */
public class EasyPersistenceUtilImpl implements EasyPersistenceUtil {

    private static final Logger LOG = LoggerFactory.getLogger(EasyPersistenceUtilImpl.class);

    private static final String MYSQL_WORKAROUND_LANGPK = "mysql.workaround.index.langpk";
    /**
     * The constant ITEMPK.
     */
    public static final String ITEMPK = "ITEMPK";
    /**
     * The constant ITEMTYPEPK.
     */
    public static final String ITEMTYPEPK = "ITEMTYPEPK";
    /**
     * The constant LANGPK.
     */
    public static final String LANGPK = "LANGPK";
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
     * The constant TRUE.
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
        if (lpTable.findColumn(ITEMPK) == null) {
            lpTable.addColumn(0, createColumn(ITEMPK, getJdbcProvider().getMapping(HYBRIS_PK), false, true));
        }
        if (lpTable.findColumn(ITEMTYPEPK) == null) {
            lpTable.addColumn(1, createColumn(ITEMTYPEPK, getJdbcProvider().getMapping(HYBRIS_PK), false, false));
        }
        if (lpTable.findColumn(LANGPK) == null) {
            lpTable.addColumn(2, createColumn(LANGPK, getJdbcProvider().getMapping(HYBRIS_PK), false, true));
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
        if (props.findColumn(ITEMPK) == null) {
            props.addColumn(1, createColumn(ITEMPK, getJdbcProvider().getMapping(HYBRIS_PK), false, true));
        }
        if (props.findColumn(ITEMTYPEPK) == null) {
            props.addColumn(2, createColumn(ITEMTYPEPK, getJdbcProvider().getMapping(HYBRIS_PK), true, false));
        }
        if (props.findColumn(NAME) == null) {
            props.addColumn(3, createColumn(NAME, getJdbcProvider().getMapping(String.class.getName()), false, true));
        }
        if (props.findColumn(LANGPK) == null) {
            props.addColumn(4, createColumn(LANGPK, getJdbcProvider().getMapping(HYBRIS_PK), false, true));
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
        PlatformJDBCMappingProvider jdbcProvider = this.getDatabaseSettings().getDataBaseProvider().getJdbcProvider();

        return jdbcProvider;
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
        if (auditTable.findColumn(ITEMPK) == null) {
            auditTable.addColumn(1, createColumn(ITEMPK, getJdbcProvider().getMapping(HYBRIS_PK), false, false));
        }
        if (auditTable.findColumn(ITEMTYPEPK) == null) {
            auditTable.addColumn(2, createColumn(ITEMTYPEPK, getJdbcProvider().getMapping(HYBRIS_PK), false, false));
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

        final String mysqlWorkaroundForLang = properties.getProperty(MYSQL_WORKAROUND_LANGPK);
        if (mysqlWorkaroundForLang == null) {
            return;
        }

        final String trimmedProperty = mysqlWorkaroundForLang.trim();

        // Mysql < 5.7 hangs on certain big queries - putting index on LangPK column fixes this situation
        if (trimmedProperty.equalsIgnoreCase(TRUE)) {
            final Column pkColumn = lpTable.findColumn(LANGPK);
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
        if (attributeType instanceof AtomicTypeModel) {
            persistenceType = attributeType.getCode();
        } else if (attributeType instanceof CollectionTypeModel) {
            persistenceType = HYBRIS_COMMA_SEPARATED_PKS;
        } else if (attributeType instanceof MapTypeModel) {
            if(StringUtils.equals(((MapTypeModel) attributeType).getArgumentType().getCode(), LanguageModel._TYPECODE)){
                return getPersistenceTypeForAttribute(((MapTypeModel) attributeType).getReturntype());
            }else{
                persistenceType = JAVA_IO_SERIALIZABLE;
            }
        } else {
            persistenceType = HYBRIS_PK;
        }

        if (StringUtils.equals(persistenceType, PK)) {
            persistenceType = HYBRIS_PK;
        }

        LOG.debug("Attribute type: {}, Persistence Type: {}", attributeType.getCode(), persistenceType);

        return persistenceType;
    }

}
