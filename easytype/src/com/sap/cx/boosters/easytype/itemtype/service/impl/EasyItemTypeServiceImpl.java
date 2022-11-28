/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.itemtype.service.impl;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.itemtype.service.EasyItemTypeService;
import com.sap.cx.boosters.easytype.persistence.EasySQLGenerator;
import com.sap.cx.boosters.easytype.persistence.EasyTypePersistenceService;
import com.sap.cx.boosters.easytype.persistence.impl.EasySQLGeneratorImpl;
import com.sap.cx.boosters.easytype.persistence.utils.EasyPersistenceUtil;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.model.type.AttributeDescriptorModel;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.core.model.type.DescriptorModel;
import de.hybris.platform.core.model.type.TypeManagerManagedModel;
import de.hybris.platform.core.model.type.TypeModel;
import de.hybris.platform.persistence.property.TypeInfoMap;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.type.TypeService;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.ddlutils.model.Column;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.sap.cx.boosters.easytype.constants.EasytypeConstants.DEPLOYMENT;
import static com.sap.cx.boosters.easytype.constants.EasytypeConstants.GENERIC_ITEM;

/**
 * The type Easy item type service.
 */
public class EasyItemTypeServiceImpl implements EasyItemTypeService {

    private static final Logger LOG = LoggerFactory.getLogger(EasyItemTypeServiceImpl.class);

    private ModelService modelService;

    private TypeService typeService;

    private CommonI18NService commonI18NService;

    private EasyTypesRegistry easyTypesRegistry;

    private EasyTypePersistenceService easyTypePersistenceService;

    private EasyPersistenceUtil easyPersistenceUtil;

    private EasySQLGenerator easySQLGenerator;

    private boolean compareInDatabase;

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

            if (itemTypeJSON.containsKey(DEPLOYMENT)) {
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
            easyPersistenceUtil.getDBScriptExecutor().executeDml(new StringReader(composedTypeUpdateSQL));
            LOG.debug("JNDIName and typecode are associated to composed type...");
        }
    }

    private String prepareComposedTypeUpdateSQL(JSONObject itemTypeJSON) {
        JSONObject deploymentJSON = (JSONObject) itemTypeJSON.get(DEPLOYMENT);

        Map<String, String> valuesMap = new HashMap<>();
        valuesMap.put("ItemJNDIName", String.format("%s.%s_%s", EasytypeConstants.DEFAULT_PERSISTENCE_PACKAGE,
                EasytypeConstants.EXTENSIONNAME, itemTypeJSON.get(TypeModel.CODE).toString()));
        valuesMap.put("ItemTypeCode", deploymentJSON.get(EasytypeConstants.TYPECODE).toString());
        valuesMap.put("InternalCode", itemTypeJSON.get(TypeModel.CODE).toString());

        return easySQLGenerator.generateComposedTypeUpdateSQL(valuesMap);
    }

    private void createAttributes(String itemTypeCode, JSONObject itemTypeJSON) {

        JSONArray attributesJSONArray = (JSONArray) itemTypeJSON.get("attributes");
        List<Column> columns = new ArrayList<>();
        List<Column> localizedColumns = new ArrayList<>();
        attributesJSONArray.forEach(object -> this.createAttribute(itemTypeCode, object, columns, localizedColumns));
        if (!(columns.isEmpty() && localizedColumns.isEmpty())) {
            String alterTableSQL = prepareDDLForAttribute(itemTypeCode, columns, localizedColumns);
            if (StringUtils.isNotEmpty(alterTableSQL)) {
                LOG.debug("Adding columns to table...");
                easyPersistenceUtil.getDBScriptExecutor().executeDml(new StringReader(alterTableSQL));
                LOG.debug("Added columns to table...");
            }
        }
    }

    private void createAttribute(String itemTypeCode, Object attributeObject, List<Column> columns, List<Column> localizedColumns) {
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

            addColumnForAttribute(attributeDescriptor, columns, localizedColumns);
            LOG.debug("Attribute with qualifier '{}' created for item type '{}'...", qualifier, itemTypeCode);
        }

    }

    private void addColumnForAttribute(AttributeDescriptorModel attributeDescriptor, List<Column> columns,
                                       List<Column> localizedColumns) {
        if (BooleanUtils.isTrue(attributeDescriptor.getLocalized())) {
            localizedColumns.add(easyPersistenceUtil.createColumn(attributeDescriptor.getDatabaseColumn(),
                    easyPersistenceUtil.getColumnTypeForAttributeType(attributeDescriptor.getAttributeType()), true,
                    false));
        } else {
            columns.add(easyPersistenceUtil.createColumn(attributeDescriptor.getDatabaseColumn(),
                    easyPersistenceUtil.getColumnTypeForAttributeType(attributeDescriptor.getAttributeType()), true,
                    false));
        }
    }

    private String prepareDDLForAttribute(String type, List<Column> columns, List<Column> localizedColumns) {

        TypeInfoMap persistenceInfo = Registry.getPersistenceManager().getPersistenceInfo(type);
        String lpTableName = persistenceInfo.getTableName(true);
        String itemTableName = persistenceInfo.getItemTableName();

        return easySQLGenerator.generateDDLForAttribute(itemTableName, lpTableName, columns, localizedColumns);
    }


    private void createDeployment(JSONObject itemTypeJSON) {
        String yDeploymentSQL = prepareYDeploymentSQL(itemTypeJSON);
        if (null != yDeploymentSQL) {
            LOG.debug("Adding ydeployments entry...");
            easyPersistenceUtil.getDBScriptExecutor().executeDml(new StringReader(yDeploymentSQL));
            LOG.debug("ydeployments entry added.");
        }
        String tablesDDLSQL = prepareDDLForItemType(itemTypeJSON);
        if (null != tablesDDLSQL) {
            LOG.debug("Creating deployment Tables using ddl: {}", tablesDDLSQL);
            easyPersistenceUtil.getDBScriptExecutor().executeDDl(new StringReader(tablesDDLSQL));
            LOG.debug("Deployment Tables created.");
        }

    }

    private String prepareDDLForItemType(JSONObject itemTypeJSON) {
        JSONObject deploymentJSON = (JSONObject) itemTypeJSON.get(DEPLOYMENT);

        String tableProperty = deploymentJSON.get("table").toString();
        String deploymentTypeCode = deploymentJSON.get(EasytypeConstants.TYPECODE).toString();
        Object propsTableProperty = deploymentJSON.get("propstable");
        Object superTypeProperty = itemTypeJSON.get(ComposedTypeModel.SUPERTYPE);

        return easySQLGenerator.generateDDLForType(tableProperty, deploymentTypeCode, superTypeProperty == null ?
                GENERIC_ITEM :
                superTypeProperty.toString(), propsTableProperty == null ? null : propsTableProperty.toString());

    }

    @Override
    public String prepareYDeploymentSQL(JSONObject itemTypeJSON) {
        JSONObject deploymentJSON = (JSONObject) itemTypeJSON.get(DEPLOYMENT);

        Map<String, String> valuesMap = new HashMap<>();
        String tableName = deploymentJSON.get("table").toString();
        valuesMap.put(EasySQLGeneratorImpl.TABLENAME, tableName);
        valuesMap.put(EasySQLGeneratorImpl.TYPECODE, deploymentJSON.get(EasytypeConstants.TYPECODE).toString());
        valuesMap.put(EasySQLGeneratorImpl.NAME, String.format("%s_%s", EasytypeConstants.EXTENSIONNAME,
                itemTypeJSON.get(TypeModel.CODE).toString()));
        valuesMap.put(EasySQLGeneratorImpl.PROPSTABLENAME, deploymentJSON.get("propstable").toString());

        return easySQLGenerator.generateYDeploymentsInsertSQL(valuesMap);
    }

    /**
     * Sets model service.
     *
     * @param modelService the model service
     */
    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    /**
     * Sets type service.
     *
     * @param typeService the type service
     */
    public void setTypeService(TypeService typeService) {
        this.typeService = typeService;
    }

    /**
     * Sets common i 18 n service.
     *
     * @param commonI18NService the common i 18 n service
     */
    public void setCommonI18NService(CommonI18NService commonI18NService) {
        this.commonI18NService = commonI18NService;
    }

    /**
     * Sets easy types registry.
     *
     * @param easyTypesRegistry the easy types registry
     */
    public void setEasyTypesRegistry(EasyTypesRegistry easyTypesRegistry) {
        this.easyTypesRegistry = easyTypesRegistry;
    }

    /**
     * Sets easy type persistence service.
     *
     * @param easyTypePersistenceService the easy type persistence service
     */
    public void setEasyTypePersistenceService(EasyTypePersistenceService easyTypePersistenceService) {
        this.easyTypePersistenceService = easyTypePersistenceService;
    }

    /**
     * Sets easy persistence util.
     *
     * @param easyPersistenceUtil the easy persistence util
     */
    public void setEasyPersistenceUtil(EasyPersistenceUtil easyPersistenceUtil) {
        this.easyPersistenceUtil = easyPersistenceUtil;
    }

    /**
     * Sets easy sql generator.
     *
     * @param easySQLGenerator the easy sql generator
     */
    public void setEasySQLGenerator(EasySQLGenerator easySQLGenerator) {
        this.easySQLGenerator = easySQLGenerator;
    }

    /**
     * Sets compare in database.
     *
     * @param compareInDatabase the compare in database
     */
    public void setCompareInDatabase(boolean compareInDatabase) {
        this.compareInDatabase = compareInDatabase;
    }
}
