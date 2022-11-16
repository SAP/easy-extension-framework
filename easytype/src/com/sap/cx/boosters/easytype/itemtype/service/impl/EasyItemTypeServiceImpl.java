/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.itemtype.service.impl;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.itemtype.service.EasyItemTypeService;
import com.sap.cx.boosters.easytype.persistence.EasyTypePersistenceService;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.bootstrap.ddl.DataSourceCreator;
import de.hybris.bootstrap.ddl.DatabaseSettings;
import de.hybris.bootstrap.ddl.HybrisDatabaseSettingsFactory;
import de.hybris.bootstrap.ddl.HybrisDbScriptsExecutor;
import de.hybris.bootstrap.ddl.HybrisDbScriptsExecutorFactory;
import de.hybris.bootstrap.ddl.HybrisPlatformFactory;
import de.hybris.bootstrap.ddl.PropertiesLoader;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.Tenant;
import de.hybris.platform.core.TenantPropertiesLoader;
import de.hybris.platform.core.model.type.AtomicTypeModel;
import de.hybris.platform.core.model.type.AttributeDescriptorModel;
import de.hybris.platform.core.model.type.CollectionTypeModel;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.core.model.type.DescriptorModel;
import de.hybris.platform.core.model.type.MapTypeModel;
import de.hybris.platform.core.model.type.TypeManagerManagedModel;
import de.hybris.platform.core.model.type.TypeModel;
import de.hybris.platform.persistence.property.DBPersistenceManager;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.type.TypeService;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.text.StringSubstitutor;
import org.apache.ddlutils.Platform;
import org.apache.velocity.runtime.resource.loader.ClasspathResourceLoader;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.FileCopyUtils;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathExpressionException;
import javax.xml.xpath.XPathFactory;
import java.io.IOException;
import java.io.StringReader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EasyItemTypeServiceImpl implements EasyItemTypeService {

    private static final Logger LOG = LoggerFactory.getLogger(EasyItemTypeServiceImpl.class);
    private static final String TABLE_NAME = "tableName";
    public static final String GENERIC_ITEM = "GenericItem";
    public static final String DEPLOYMENT = "deployment";

    private ModelService modelService;

    private TypeService typeService;

    private CommonI18NService commonI18NService;

    private EasyTypesRegistry easyTypesRegistry;

    private EasyTypePersistenceService easyTypePersistenceService;

    private List<String> baseColumnsForEasyTypes;

    @Override
    public void createOrUpdate(Object object) {
        JSONObject itemTypeJSON = (JSONObject) object;

        String itemTypeCode = itemTypeJSON.get(TypeModel.CODE).toString();

        try {
            typeService.getComposedTypeForCode(itemTypeCode);
            LOG.debug("An Item type with code '{}' already exists, ignoring creation...", itemTypeCode);
        } catch (UnknownIdentifierException exception) {
            LOG.debug("No existing Item type found with code '{}', creating new ...", itemTypeCode);
            final ComposedTypeModel itemType = modelService.create(ComposedTypeModel.class);
            itemType.setCode(itemTypeCode);
            JSONArray names = (JSONArray) itemTypeJSON.get(TypeManagerManagedModel.NAME);
            names.forEach(nameObject -> {
                JSONObject nameJSONObject = (JSONObject) nameObject;
                itemType.setName(nameJSONObject.get(EasytypeConstants.VALUE).toString(),
                        commonI18NService.getLocaleForIsoCode(nameJSONObject.get(EasytypeConstants.LANG).toString()));
                itemType.setDescription(nameJSONObject.get(EasytypeConstants.VALUE).toString(),
                        commonI18NService.getLocaleForIsoCode(nameJSONObject.get(EasytypeConstants.LANG).toString()));
            });

            itemType.setAutocreate(Boolean.valueOf(itemTypeJSON.get(TypeManagerManagedModel.AUTOCREATE).toString()));
            itemType.setGenerate(Boolean.valueOf(itemTypeJSON.get(TypeManagerManagedModel.GENERATE).toString()));

            Object superTypeProperty = itemTypeJSON.get(ComposedTypeModel.SUPERTYPE);
            String superTypeCode = GENERIC_ITEM;
            if (null != superTypeProperty) {
                superTypeCode = superTypeProperty.toString();
            }
            itemType.setSuperType(typeService.getComposedTypeForCode(superTypeCode));
            itemType.setSingleton(false);
            itemType.setCatalogItemType(false);
            itemType.setExtensionName(EasytypeConstants.EXTENSIONNAME);

            if (GENERIC_ITEM.equals(superTypeCode)) {
                createDeployment(itemTypeJSON);
            }

            modelService.save(itemType);
            if (GENERIC_ITEM.equals(superTypeCode)) {
                associateTypeCodeAndTable(itemTypeJSON);
            }

            if(itemTypeJSON.containsKey(DEPLOYMENT)) {
                // Update persistence info if deployment table is defined for the type
                JSONObject deploymentJSON = (JSONObject) itemTypeJSON.get(DEPLOYMENT);
                int deploymentTypeCode = Integer.parseInt(deploymentJSON.get(EasytypeConstants.TYPECODE).toString());
                easyTypePersistenceService.updatePersistenceInfo(itemTypeCode, deploymentTypeCode);
            }

            LOG.debug("Item type '{}'  created...", itemTypeCode);
        }

        LOG.debug("Creating attribute descriptors for item type '{}' ...", itemTypeCode);
        createAttributes(itemTypeCode, itemTypeJSON);
        easyTypePersistenceService.clearComposedType(itemTypeCode);
        LOG.debug("Type Info after creation of attributes: {}", Registry.getPersistenceManager().getPersistenceInfo(
                itemTypeCode));
        LOG.debug("Non existing attribute descriptors (if any) for type '{}' created ...", itemTypeCode);
        easyTypesRegistry.registerEasyType(itemTypeCode);
    }

    private void associateTypeCodeAndTable(JSONObject itemTypeJSON) {
        String composedTypeUpdateSQL = prepareComposedTypeUpdateSQL(itemTypeJSON);
        if (null != composedTypeUpdateSQL) {
            LOG.debug("Associating JNDIName and typecode to composed type...");
            getDBScriptExecutor().executeDml(new StringReader(composedTypeUpdateSQL));
            LOG.debug("JNDIName and typecode are associated to composed type...");
        }
    }

    private String prepareComposedTypeUpdateSQL(JSONObject itemTypeJSON) {
        JSONObject deploymentJSON = (JSONObject) itemTypeJSON.get(DEPLOYMENT);

        Map<String, String> valuesMap = new HashMap<>();
        valuesMap.put(EasytypeConstants.TABLE_PREFIX, getDatabaseSettings().getTablePrefix());
        valuesMap.put(EasytypeConstants.PACKAGE_NAME, EasytypeConstants.DEFAULT_PERSISTENCE_PACKAGE);
        valuesMap.put(EasytypeConstants.NAME, String.format("%s_%s", EasytypeConstants.EXTENSIONNAME,
                itemTypeJSON.get(TypeModel.CODE).toString()));
        valuesMap.put(EasytypeConstants.TYPE, itemTypeJSON.get(TypeModel.CODE).toString());
        valuesMap.put(EasytypeConstants.TYPE_CODE, deploymentJSON.get(EasytypeConstants.TYPECODE).toString());

        StringSubstitutor substitutor = new StringSubstitutor(valuesMap);
        try {
            String composedTypeUpdateSQLTemplate =
                    FileCopyUtils.copyToString(new ClasspathResourceLoader().getResourceReader(
                            "easytype/scripts/composedtype.sql.template", EasytypeConstants.ENCODING));
            LOG.debug("Composed type SQL Template is {}", composedTypeUpdateSQLTemplate);
            String composedTypeUpdateSQL = substitutor.replace(composedTypeUpdateSQLTemplate);
            LOG.debug("Resolved Composed type SQL is {}", composedTypeUpdateSQL);
            return composedTypeUpdateSQL;
        } catch (IOException exception) {
            LOG.debug("Error preparing deployment script to update composed types.", exception);
        }
        return null;
    }

    private void createAttributes(String itemTypeCode, JSONObject itemTypeJSON) {

        JSONArray attributesJSONArray = (JSONArray) itemTypeJSON.get("attributes");

        attributesJSONArray.forEach(object -> this.createAttribute(itemTypeCode, object));

    }

    private void createAttribute(String itemTypeCode, Object attributeObject) {
        JSONObject attributeJSON = (JSONObject) attributeObject;

        String qualifier = attributeJSON.get(DescriptorModel.QUALIFIER).toString();

        try {
            typeService.getAttributeDescriptor(itemTypeCode, qualifier);
            LOG.debug("An attribute with qualifier '{}' for item type '{}' already exists, ignoring creation...",
                    qualifier, itemTypeCode);
        } catch (UnknownIdentifierException exception) {
            LOG.debug("No existing attribute with qualifier '{}' for item type '{}' found, creating new...",
                    qualifier, itemTypeCode);
            AttributeDescriptorModel attributeDescriptor = modelService.create(AttributeDescriptorModel.class);
            attributeDescriptor.setQualifier(qualifier);
            attributeDescriptor.setEnclosingType(typeService.getComposedTypeForCode(itemTypeCode));
            attributeDescriptor.setAttributeType(typeService.getTypeForCode(attributeJSON.get(EasytypeConstants.TYPE).toString()));
            JSONArray names = (JSONArray) attributeJSON.get(TypeManagerManagedModel.NAME);
            names.forEach(nameObject -> {
                JSONObject nameJSONObject = (JSONObject) nameObject;
                attributeDescriptor.setName(nameJSONObject.get(EasytypeConstants.VALUE).toString(),
                        commonI18NService.getLocaleForIsoCode(nameJSONObject.get(EasytypeConstants.LANG).toString()));
                attributeDescriptor.setDescription(nameJSONObject.get(EasytypeConstants.VALUE).toString(),
                        commonI18NService.getLocaleForIsoCode(nameJSONObject.get(EasytypeConstants.LANG).toString()));
            });
            JSONObject persistenceJSON = (JSONObject) attributeJSON.get("persistence");
            attributeDescriptor.setDatabaseColumn(persistenceJSON.get("column").toString());
            JSONObject modifiersJSON = (JSONObject) attributeJSON.get("modifiers");
            attributeDescriptor.setUnique(Boolean.valueOf(modifiersJSON.get(AttributeDescriptorModel.UNIQUE).toString()));
            attributeDescriptor.setInitial(Boolean.valueOf(modifiersJSON.get(AttributeDescriptorModel.INITIAL).toString()));
            attributeDescriptor.setOptional(Boolean.valueOf(modifiersJSON.get(AttributeDescriptorModel.OPTIONAL).toString()));
            attributeDescriptor.setWritable(Boolean.valueOf(modifiersJSON.get("write").toString()));
            attributeDescriptor.setPartOf(Boolean.valueOf(modifiersJSON.get("partof").toString()));
            attributeDescriptor.setAutocreate(true);
            attributeDescriptor.setGenerate(true);

            modelService.save(attributeDescriptor);
            addColumnForAttribute(attributeDescriptor);
            LOG.debug("Attribute with qualifier '{}' created for item type '{}'...", qualifier, itemTypeCode);
        }

    }

    private void addColumnForAttribute(AttributeDescriptorModel attributeDescriptor) {
        String columnSQL = prepareDDLForAttribute(attributeDescriptor);
        if (null != columnSQL) {
            LOG.debug("Adding column ...");
            getDBScriptExecutor().executeDml(new StringReader(columnSQL));
            LOG.debug("Column added.");
        }
    }

    private static String getColumnType(String attributeType) {
        var currentTenant = Registry.getCurrentTenantNoFallback();
        var propertiesLoader = new TenantPropertiesLoader(currentTenant);
        var databaseSettings = new HybrisDatabaseSettingsFactory(propertiesLoader).createDatabaseSettings();
        var dbName = databaseSettings.getDataBaseProvider().getDbName();
        try {
            var factory = DocumentBuilderFactory.newInstance();
            var builder = factory.newDocumentBuilder();
            var doc = builder.parse(new ClassPathResource("core-advanced-deployment.xml").getInputStream());

            String expression = "string(/model/database-schema[@database=\"" + dbName + "\"]/type-mapping[@type=\"" + attributeType + "\"]/@persistence-type)";
            XPath xPath = XPathFactory.newInstance().newXPath();

            return (String) xPath.compile(expression).evaluate(doc, XPathConstants.STRING);

        } catch (ParserConfigurationException | XPathExpressionException | IOException | SAXException e) {
            LOG.debug("Error occurred", e);
        }

        return null;
    }

    private String getTypeForAttribute(TypeModel attributeType) {
        if (attributeType instanceof AtomicTypeModel) {
            return attributeType.getCode();
        } else if (attributeType instanceof CollectionTypeModel) {
            return "HYBRIS.COMMA_SEPARATED_PKS";
        } else if (attributeType instanceof MapTypeModel) {
            return getTypeForAttribute(((MapTypeModel) attributeType).getReturntype());
        } else {
            return "HYBRIS.PK";
        }
    }

    private String prepareDDLForAttribute(AttributeDescriptorModel attributeDescriptor) {
        Map<String, String> valuesMap = new HashMap<>();
        // Prefix not added explicitly because it comes already added from type info
        if (BooleanUtils.isTrue(attributeDescriptor.getLocalized())) {
            valuesMap.put(TABLE_NAME,
                    Registry.getPersistenceManager().getPersistenceInfo(attributeDescriptor.getEnclosingType().getCode()).getTableName(true));
        } else {
            valuesMap.put(TABLE_NAME, Registry.getPersistenceManager().getPersistenceInfo(attributeDescriptor.getEnclosingType().getCode()).getItemTableName());
        }

        valuesMap.put("columnName", attributeDescriptor.getDatabaseColumn());
        valuesMap.put("columnType", getColumnType(getTypeForAttribute(attributeDescriptor.getAttributeType())));


        StringSubstitutor substitutor = new StringSubstitutor(valuesMap);
        try {
            String columnDDLSQLTemplate = FileCopyUtils.copyToString(new ClasspathResourceLoader().getResourceReader(
                    "easytype/scripts/column.sql.template", EasytypeConstants.ENCODING));
            LOG.debug("Column DDL Template is {}", columnDDLSQLTemplate);
            String columnDDLSQL = substitutor.replace(columnDDLSQLTemplate);
            LOG.debug("Resolved Column DDL SQL is {}", columnDDLSQL);
            return columnDDLSQL;
        } catch (IOException exception) {
            LOG.debug("Error preparing column ddl deployment script.", exception);
        }
        return null;
    }


    private void createDeployment(JSONObject itemTypeJSON) {
        String yDeploymentSQL = prepareYDeploymentSQL(itemTypeJSON);
        if (null != yDeploymentSQL) {
            LOG.debug("Adding ydeployments entry...");
            getDBScriptExecutor().executeDml(new StringReader(yDeploymentSQL));
            LOG.debug("ydeployments entry added.");
        }
        String tablesDDLSQL = prepareDDLForItemType(itemTypeJSON);
        if (null != tablesDDLSQL) {
            LOG.debug("Creating deployment Tables...");
            getDBScriptExecutor().executeDDl(new StringReader(tablesDDLSQL));
            LOG.debug("Deployment Tables created.");
        }

    }

    private String prepareDDLForItemType(JSONObject itemTypeJSON) {
        JSONObject deploymentJSON = (JSONObject) itemTypeJSON.get(DEPLOYMENT);

        Map<String, String> valuesMap = new HashMap<>();
        valuesMap.put(EasytypeConstants.TABLE_PREFIX, getDatabaseSettings().getTablePrefix());
        String tableName = deploymentJSON.get("table").toString();
        valuesMap.put(TABLE_NAME, tableName);
        valuesMap.put(EasytypeConstants.TYPE_CODE, deploymentJSON.get(EasytypeConstants.TYPECODE).toString());
        valuesMap.put("propsTableName", deploymentJSON.get("propstable").toString());
        int maxTableNameLength = createConnectedDDLUtilsPlatform().getSqlBuilder().getMaxTableNameLength();
        String auditTableNamePostfix = String.format("%s%s", deploymentJSON.get(EasytypeConstants.TYPECODE).toString(), "sn");
        int maxPrefixLength = maxTableNameLength - auditTableNamePostfix.length();
        String auditTableNamePrefix = tableName;
        if (maxTableNameLength>auditTableNamePrefix.length() && auditTableNamePrefix.length() > maxPrefixLength) {
            auditTableNamePrefix = auditTableNamePrefix.substring(0, maxPrefixLength - 1);
        }
        valuesMap.put("auditTableName", String.format("%s%s", auditTableNamePrefix, auditTableNamePostfix));

        baseColumnsForEasyTypes.forEach(persistentType -> valuesMap.put(persistentType, getColumnType(persistentType)));

        StringSubstitutor substitutor = new StringSubstitutor(valuesMap);
        try {
            String deploymentTableSQLTemplate =
                    FileCopyUtils.copyToString(new ClasspathResourceLoader().getResourceReader(
                            "easytype/scripts/deploymenttable.sql.template", EasytypeConstants.ENCODING));
            LOG.debug("Template is {}", deploymentTableSQLTemplate);
            String deploymentTableSQL = substitutor.replace(deploymentTableSQLTemplate);
            LOG.debug("Resolved SQL is {}", deploymentTableSQL);
            return deploymentTableSQL;
        } catch (IOException exception) {
            LOG.debug("Error preparing deployment script.", exception);
        }
        return null;
    }

    @Override
    public String prepareYDeploymentSQL(JSONObject itemTypeJSON) {
        JSONObject deploymentJSON = (JSONObject) itemTypeJSON.get(DEPLOYMENT);

        Map<String, String> valuesMap = new HashMap<>();
        valuesMap.put(EasytypeConstants.TABLE_PREFIX, getDatabaseSettings().getTablePrefix());
        String tableName = deploymentJSON.get("table").toString();
        valuesMap.put(TABLE_NAME, tableName);
        valuesMap.put(EasytypeConstants.TYPE_CODE, deploymentJSON.get(EasytypeConstants.TYPECODE).toString());
        valuesMap.put(EasytypeConstants.NAME, String.format("%s_%s", EasytypeConstants.EXTENSIONNAME, itemTypeJSON.get("code").toString()));
        valuesMap.put("propsTableName", deploymentJSON.get("propstable").toString());
        valuesMap.put(EasytypeConstants.PACKAGE_NAME, EasytypeConstants.DEFAULT_PERSISTENCE_PACKAGE);

        valuesMap.put("supername", EasytypeConstants.GENERIC_ITEM_PERSISTENCE_CLASS);
        valuesMap.put("extensionName", EasytypeConstants.EXTENSIONNAME);
        valuesMap.put("typeSystemName", getDatabaseSettings().getTypeSystemName());
        String auditTableNamePostfix = String.format("%s%s", deploymentJSON.get(EasytypeConstants.TYPECODE).toString(), "sn");
        int maxPrefixLength = createConnectedDDLUtilsPlatform().getSqlBuilder().getMaxTableNameLength() - auditTableNamePostfix.length();
        String auditTableNamePrefix = tableName;
        if (auditTableNamePrefix.length() > maxPrefixLength) {
            auditTableNamePrefix = auditTableNamePrefix.substring(0, maxPrefixLength - 1);
        }
        valuesMap.put("auditTableName", String.format("%s%s", auditTableNamePrefix, auditTableNamePostfix));

        StringSubstitutor substitutor = new StringSubstitutor(valuesMap);
        try {
            String yDeploymentsSQLTemplate = FileCopyUtils.copyToString(new ClasspathResourceLoader().getResourceReader(
                    "easytype/scripts/ydeployemnts.sql.template", EasytypeConstants.ENCODING));
            LOG.debug("Template is {}", yDeploymentsSQLTemplate);
            String yDeploymentSQL = substitutor.replace(yDeploymentsSQLTemplate);
            LOG.debug("Resolved SQL is {}", yDeploymentSQL);
            return yDeploymentSQL;
        } catch (IOException exception) {
            LOG.debug("Error preparing deployment script.", exception);
        }
        return null;
    }


    private DatabaseSettings getDatabaseSettings() {
        Tenant currentTenant = Registry.getCurrentTenantNoFallback();
        PropertiesLoader propertiesLoader = new TenantPropertiesLoader(currentTenant);

        return new HybrisDatabaseSettingsFactory(propertiesLoader).createDatabaseSettings();
    }

    protected Platform createConnectedDDLUtilsPlatform() {
        DatabaseSettings databaseSettings = getDatabaseSettings();
        return HybrisPlatformFactory.createInstance(databaseSettings, getDataSourceCreator(Registry.getCurrentTenantNoFallback()).createDataSource(databaseSettings));
    }

    private HybrisDbScriptsExecutor getDBScriptExecutor() {
        Tenant currentTenant = Registry.getCurrentTenantNoFallback();
        return HybrisDbScriptsExecutorFactory.getExecutor(getDataSourceCreator(currentTenant)
                , getDatabaseSettings(), new TenantPropertiesLoader(currentTenant),
                false);
    }

    private DataSourceCreator getDataSourceCreator(final Tenant tenant) {
        return databaseSettings -> tenant.getMasterDataSource();
    }

    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    public void setTypeService(TypeService typeService) {
        this.typeService = typeService;
    }

    public void setCommonI18NService(CommonI18NService commonI18NService) {
        this.commonI18NService = commonI18NService;
    }

    public void setEasyTypesRegistry(EasyTypesRegistry easyTypesRegistry) {
        this.easyTypesRegistry = easyTypesRegistry;
    }

    public void setEasyTypePersistenceService(EasyTypePersistenceService easyTypePersistenceService) {
        this.easyTypePersistenceService = easyTypePersistenceService;
    }

    public void setBaseColumnsForEasyTypes(List<String> baseColumnsForEasyTypes) {
        this.baseColumnsForEasyTypes = baseColumnsForEasyTypes;
    }
}
