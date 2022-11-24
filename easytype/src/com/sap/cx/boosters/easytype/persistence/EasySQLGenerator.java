package com.sap.cx.boosters.easytype.persistence;

import org.apache.ddlutils.model.Column;

import java.util.List;
import java.util.Map;

public interface EasySQLGenerator {

    String generateDDLForType(String tableName, String deploymentTypeCode, String superType, String propsTableName);

    String generateYDeploymentsInsertSQL(Map<String, String> valuesMap);

    String generateComposedTypeUpdateSQL(Map<String, String> valuesMap);

    String generateDDLForAttribute(String tableName, String lpTableName, List<Column> columns,
                                   List<Column> localizedColumns);
}