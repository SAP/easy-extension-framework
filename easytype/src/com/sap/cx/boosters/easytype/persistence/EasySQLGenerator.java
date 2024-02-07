/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.persistence;

import org.apache.ddlutils.model.Column;

import java.util.List;
import java.util.Map;

/**
 * The interface Easy sql generator.
 */
public interface EasySQLGenerator {

    /**
     * Generate ddl for type string.
     *
     * @param tableName          the table name
     * @param deploymentTypeCode the deployment type code
     * @param superType          the super type
     * @param propsTableName     the props table name
     *
     * @return the string
     */
    String generateDDLForType(String tableName, String deploymentTypeCode, String superType, String propsTableName);

    String generateDDLForRelation(String tableName, String deploymentTypeCode);

    /**
     * Generate y deployments insert sql string.
     *
     * @param valuesMap the values map
     *
     * @return the string
     */
    String generateYDeploymentsInsertSQL(Map<String, String> valuesMap);

    /**
     * Generate composed type update sql string.
     *
     * @param valuesMap the values map
     *
     * @return the string
     */
    String generateComposedTypeUpdateSQL(Map<String, String> valuesMap);

    /**
     * Generate ddl for attribute string.
     *
     * @param tableName        the table name
     * @param lpTableName      the lp table name
     * @param columns          the columns
     * @param localizedColumns the localized columns
     *
     * @return the string
     */
    String generateDDLForAttribute(String tableName, String lpTableName, List<Column> columns,
                                   List<Column> localizedColumns);
}
