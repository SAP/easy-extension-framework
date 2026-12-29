/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.persistence;

import org.apache.ddlutils.model.Column;
import org.apache.ddlutils.model.Index;

import java.util.List;
import java.util.Map;

/**
 * The interface Easy sql generator.
 */
public interface EasySQLGenerator {

    /**
     * The constant TYPECODE.
     */
    String TYPECODE = "Typecode";

    /**
     * The constant TABLENAME.
     */
    String TABLENAME = "TableName";

    /**
     * The constant PROPSTABLENAME.
     */
    String PROPSTABLENAME = "PropsTableName";

    /**
     * The constant NAME.
     */
    String NAME = "Name";

    /**
     * The constant PACKAGENAME.
     */
    String PACKAGENAME = "PackageName";

    /**
     * The constant SUPERNAME.
     */
    String SUPERNAME = "SuperName";

    /**
     * The constant EXTENSIONNAME.
     */
    String EXTENSIONNAME = "ExtensionName";

    /**
     * The constant MODIFIERS.
     */
    String MODIFIERS = "Modifiers";

    /**
     * The constant TYPESYSTEMNAME.
     */
    String TYPESYSTEMNAME = "TypeSystemName";

    /**
     * The constant AUDITTABLENAME.
     */
    String AUDITTABLENAME = "AuditTableName";

    /**
     * The constant JAVA_LANG_STRING.
     */
    String JAVA_LANG_STRING = "java.lang.String";

    /**
     * The constant ITEM_JNDI_NAME.
     */
    String ITEM_JNDI_NAME = "ItemJNDIName";

    /**
     * The constant ITEM_TYPE_CODE.
     */
    String ITEM_TYPE_CODE = "ItemTypeCode";

    /**
     * The constant INTERNAL_CODE.
     */
    String INTERNAL_CODE = "InternalCode";


    /**
     * Generate ddl for type string.
     *
     * @param tableName          the table name
     * @param deploymentTypeCode the deployment type code
     * @param superType          the super type
     * @param propsTableName     the props table name
     * @param createLpTable      should the lp table be created
     * @return the string
     */
    String generateDDLForType(String tableName, String deploymentTypeCode, String superType, String propsTableName, boolean createLpTable);

    /**
     * Generate y deployments insert sql string.
     *
     * @param valuesMap the values map
     * @return the string
     */
    String generateYDeploymentsInsertSQL(Map<String, String> valuesMap);

    /**
     * Generate composed type update sql string.
     *
     * @param valuesMap the values map
     * @return the string
     */
    String generateTypeUpdateSQL(Map<String, String> valuesMap);

    /**
     * Generate ddl for attribute string.
     *
     * @param tableName        the table name
     * @param lpTableName      the lp table name
     * @param columns          the columns
     * @param localizedColumns the localized columns
     * @return the string
     */
    String generateDDLForAttribute(String tableName, String lpTableName, List<Column> columns,
                                   List<Column> localizedColumns);

    /**
     * Generates the statement that creates an index.
     *
     * @param tableName the name of the table
     * @param index     the index
     * @return the statement for the database in use
     */
    String generateDDLForIndex(String tableName, Index index);
}
