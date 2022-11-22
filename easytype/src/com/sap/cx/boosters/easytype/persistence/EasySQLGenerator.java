package com.sap.cx.boosters.easytype.persistence;

import java.util.Map;

public interface EasySQLGenerator {

    String generateDDLForType(String tableName, String deploymentTypeCode, String superType, String propsTableName);

    String generateYDeploymentsInsertSQL(Map<String, String> valuesMap);

    String generateComposedTypeUpdateSQL(Map<String, String> valuesMap);

    String generateDDLForAttribute(Map<String, String> valuesMap);
}