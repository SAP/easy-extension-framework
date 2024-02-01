/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.itemtype.impl;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.items.data.ItemType;
import com.sap.cx.boosters.easytype.persistence.EasySQLGenerator;
import com.sap.cx.boosters.easytype.persistence.EasyTypePersistenceService;
import com.sap.cx.boosters.easytype.persistence.data.AttributeType;
import com.sap.cx.boosters.easytype.persistence.data.DeploymentType;
import com.sap.cx.boosters.easytype.persistence.data.ModifiersType;
import com.sap.cx.boosters.easytype.persistence.impl.EasySQLGeneratorImpl;
import com.sap.cx.boosters.easytype.persistence.utils.EasyPersistenceUtil;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import com.sap.cx.boosters.easytype.service.EasyTypeService;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.model.type.AttributeDescriptorModel;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.persistence.property.TypeInfoMap;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.type.TypeService;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.ddlutils.model.Column;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.StringReader;
import java.util.*;

import static com.sap.cx.boosters.easytype.constants.EasytypeConstants.GENERIC_ITEM;

/**
 * The type Easy item type service.
 */
public class EasyItemTypeServiceImpl implements EasyTypeService<ItemType, ComposedTypeModel> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyItemTypeServiceImpl.class);

    private ModelService modelService;

    private TypeService typeService;

    private CommonI18NService commonI18NService;

    private EasyTypesRegistry easyTypesRegistry;

    private EasyTypePersistenceService easyTypePersistenceService;

    private EasyPersistenceUtil easyPersistenceUtil;

    private EasySQLGenerator easySQLGenerator;

    @Override
    public ComposedTypeModel createOrUpdate(ItemType itemTypeDefinition) {

        String itemTypeCode = itemTypeDefinition.getCode();
        ComposedTypeModel composedType;
        try {
            composedType = typeService.getComposedTypeForCode(itemTypeCode);
            LOG.info("An Item type with code '{}' already exists, ignoring creation...", itemTypeCode);
        } catch (UnknownIdentifierException exception) {
            LOG.info("No existing Item type found with code '{}', creating new ...", itemTypeCode);
            final ComposedTypeModel itemType = modelService.create(ComposedTypeModel.class);
            itemType.setCode(itemTypeCode);
            itemTypeDefinition.getName().forEach(config -> {
                itemType.setName(config.getValue(), commonI18NService.getLocaleForIsoCode(config.getLang()));
                itemType.setDescription(config.getValue(), commonI18NService.getLocaleForIsoCode(config.getLang()));
            });

            itemType.setAutocreate(getModifierValue(itemTypeDefinition.getAutocreate(), false));
            itemType.setGenerate(getModifierValue(itemTypeDefinition.getGenerate(), false));

            Object superTypeProperty = itemTypeDefinition.getSuperType();
            String superTypeCode = GENERIC_ITEM;
            if (null != superTypeProperty) {
                superTypeCode = superTypeProperty.toString();
            }
            itemType.setSuperType(typeService.getComposedTypeForCode(superTypeCode));
            itemType.setSingleton(false);
            itemType.setCatalogItemType(false);
            itemType.setExtensionName(EasytypeConstants.EXTENSIONNAME);

            if (GENERIC_ITEM.equals(superTypeCode)) {
                createDeployment(itemTypeDefinition);
            }

            modelService.save(itemType);

            if (GENERIC_ITEM.equals(superTypeCode)) {
                associateTypeCodeAndTable(itemTypeDefinition);
            }

            if (null != itemTypeDefinition.getDeployment()) {
                // Update persistence info if deployment table is defined for the type
                int deploymentTypeCode = itemTypeDefinition.getDeployment().getTypecode();
                easyTypePersistenceService.updatePersistenceInfo(itemTypeCode, deploymentTypeCode);
            }
            composedType = itemType;
            LOG.info("Item type '{}'  created...", itemTypeCode);
        }

        LOG.debug("Creating attribute descriptors for item type '{}' ...", itemTypeCode);
        createAttributes(itemTypeCode, itemTypeDefinition);
        easyTypePersistenceService.clearComposedType(itemTypeCode);
        LOG.debug("Type Info after creation of attributes: {}", Registry.getPersistenceManager().getPersistenceInfo(itemTypeCode));
        LOG.debug("Non existing attribute descriptors (if any) for type '{}' created ...", itemTypeCode);
        easyTypesRegistry.registerEasyType(itemTypeCode);
        return composedType;
    }

    private void associateTypeCodeAndTable(ItemType itemTypeDefinition) {
        String composedTypeUpdateSQL = prepareComposedTypeUpdateSQL(itemTypeDefinition);
        if (null != composedTypeUpdateSQL) {
            LOG.debug("Associating JNDIName and typecode to composed type...");
            easyPersistenceUtil.getDBScriptExecutor().executeDml(new StringReader(composedTypeUpdateSQL));
            LOG.debug("JNDIName and typecode are associated to composed type...");
        }
    }

    private String prepareComposedTypeUpdateSQL(ItemType itemTypeDefinition) {

        Map<String, String> valuesMap = new HashMap<>();
        valuesMap.put("ItemJNDIName", String.format("%s.%s_%s", EasytypeConstants.DEFAULT_PERSISTENCE_PACKAGE, EasytypeConstants.EXTENSIONNAME, itemTypeDefinition.getCode()));
        valuesMap.put("ItemTypeCode", String.valueOf(itemTypeDefinition.getDeployment().getTypecode()));
        valuesMap.put("InternalCode", itemTypeDefinition.getCode());

        return easySQLGenerator.generateComposedTypeUpdateSQL(valuesMap);
    }

    private void createAttributes(String itemTypeCode, ItemType itemTypeDefinition) {

        Set<AttributeType> attributes = itemTypeDefinition.getAttributes();
        if (null != attributes) {
            List<Column> columns = new ArrayList<>();
            List<Column> localizedColumns = new ArrayList<>();
            attributes.forEach(attributeDefinition -> this.createAttribute(itemTypeCode, attributeDefinition, columns, localizedColumns));
            if (!(columns.isEmpty() && localizedColumns.isEmpty())) {
                String alterTableSQL = prepareDDLForAttribute(itemTypeCode, columns, localizedColumns);
                if (StringUtils.isNotEmpty(alterTableSQL)) {
                    LOG.debug("Adding columns to table...");
                    easyPersistenceUtil.getDBScriptExecutor().executeDDl(new StringReader(alterTableSQL));
                    LOG.debug("Added columns to table...");
                }
            }
        }
    }

    private void createAttribute(String itemTypeCode, AttributeType attributeDefinition, List<Column> columns, List<Column> localizedColumns) {

        String qualifier = attributeDefinition.getQualifier();

        try {
            typeService.getAttributeDescriptor(itemTypeCode, qualifier);
            LOG.info("An attribute with qualifier '{}' for item type '{}' already exists, ignoring creation...", qualifier, itemTypeCode);
        } catch (UnknownIdentifierException exception) {
            LOG.debug("No existing attribute with qualifier '{}' for item type '{}' found, creating new...", qualifier, itemTypeCode);
            AttributeDescriptorModel attributeDescriptor = modelService.create(AttributeDescriptorModel.class);
            attributeDescriptor.setQualifier(qualifier);
            attributeDescriptor.setEnclosingType(typeService.getComposedTypeForCode(itemTypeCode));
            attributeDescriptor.setExtensionName(EasytypeConstants.EXTENSIONNAME);
            attributeDescriptor.setAttributeType(typeService.getTypeForCode(attributeDefinition.getType()));
            attributeDefinition.getName().forEach(config -> {
                attributeDescriptor.setName(config.getValue(), commonI18NService.getLocaleForIsoCode(config.getLang()));
                attributeDescriptor.setDescription(config.getValue(), commonI18NService.getLocaleForIsoCode(config.getLang()));
            });
            if ("property".equals(attributeDefinition.getPersistence().getType())) {
                attributeDescriptor.setProperty(true);
                if (null != attributeDefinition.getPersistence().getColumn()) {
                    attributeDescriptor.setDatabaseColumn(attributeDefinition.getPersistence().getColumn());
                }
            } else if ("dynamic".equals(attributeDefinition.getPersistence().getType())) {
                attributeDescriptor.setProperty(false);
                attributeDescriptor.setAttributeHandler(attributeDefinition.getPersistence().getAttributeHandler());
            }


            ModifiersType modifiers = attributeDefinition.getModifiers();
            attributeDescriptor.setUnique(getModifierValue(modifiers.getUnique(), false));
            attributeDescriptor.setInitial(getModifierValue(modifiers.getInitial(), false));
            attributeDescriptor.setOptional(getModifierValue(modifiers.getOptional(), true));
            attributeDescriptor.setWritable(getModifierValue(modifiers.getWrite(), true));
            attributeDescriptor.setPartOf(getModifierValue(modifiers.getPartof(), false));
            attributeDescriptor.setEncrypted(getModifierValue(modifiers.getEncrypted(), false));
            attributeDescriptor.setAutocreate(true);
            attributeDescriptor.setGenerate(true);

            modelService.save(attributeDescriptor);
            if ("property".equals(attributeDefinition.getPersistence().getType())) {
                addColumnForAttribute(attributeDescriptor, columns, localizedColumns);
            }
            LOG.info("Attribute with qualifier '{}' created for item type '{}'...", qualifier, itemTypeCode);
        }

    }

    private boolean getModifierValue(Boolean object, boolean defaultValue) {
        if (null == object) {
            return defaultValue;
        } else {
            return Boolean.parseBoolean(object.toString());
        }
    }

    private void addColumnForAttribute(AttributeDescriptorModel attributeDescriptor, List<Column> columns, List<Column> localizedColumns) {
        String databaseColumnName = attributeDescriptor.getDatabaseColumn() == null ? attributeDescriptor.getProposedDatabaseColumn() : attributeDescriptor.getDatabaseColumn();
        if (BooleanUtils.isTrue(attributeDescriptor.getLocalized())) {
            localizedColumns.add(easyPersistenceUtil.createColumn(databaseColumnName, easyPersistenceUtil.getColumnTypeForAttributeType(attributeDescriptor.getAttributeType()), true, false));
        } else {
            columns.add(easyPersistenceUtil.createColumn(databaseColumnName, easyPersistenceUtil.getColumnTypeForAttributeType(attributeDescriptor.getAttributeType()), true, false));
        }
    }

    private String prepareDDLForAttribute(String type, List<Column> columns, List<Column> localizedColumns) {

        TypeInfoMap persistenceInfo = Registry.getPersistenceManager().getPersistenceInfo(type);
        String lpTableName = persistenceInfo.getTableName(true);
        String itemTableName = persistenceInfo.getItemTableName();

        return easySQLGenerator.generateDDLForAttribute(itemTableName, lpTableName, columns, localizedColumns);
    }


    private void createDeployment(ItemType itemTypeDefinition) {
        String yDeploymentSQL = prepareYDeploymentSQL(itemTypeDefinition);
        if (null != yDeploymentSQL) {
            LOG.debug("Adding ydeployments entry...");
            easyPersistenceUtil.getDBScriptExecutor().executeDml(new StringReader(yDeploymentSQL));
            LOG.debug("ydeployments entry added.");
        }
        String tablesDDLSQL = prepareDDLForItemType(itemTypeDefinition);
        if (null != tablesDDLSQL) {
            LOG.debug("Creating deployment Tables using ddl: {}", tablesDDLSQL);
            easyPersistenceUtil.getDBScriptExecutor().executeDDl(new StringReader(tablesDDLSQL));
            LOG.debug("Deployment Tables created.");
        }

    }

    private String prepareDDLForItemType(ItemType itemTypeDefinition) {
        DeploymentType deploymentType = itemTypeDefinition.getDeployment();

        String tableProperty = deploymentType.getTable();
        String deploymentTypeCode = String.valueOf(deploymentType.getTypecode());
        String propsTable = deploymentType.getPropertytable();
        String superType = itemTypeDefinition.getSuperType();

        return easySQLGenerator.generateDDLForType(tableProperty, deploymentTypeCode, superType == null ? GENERIC_ITEM : superType, propsTable == null ? "props" : propsTable);

    }

    private String prepareYDeploymentSQL(ItemType itemTypeDefinition) {

        Map<String, String> valuesMap = new HashMap<>();
        String tableName = itemTypeDefinition.getDeployment().getTable();
        valuesMap.put(EasySQLGeneratorImpl.TABLENAME, tableName);
        valuesMap.put(EasySQLGeneratorImpl.TYPECODE, String.valueOf(itemTypeDefinition.getDeployment().getTypecode()));
        valuesMap.put(EasySQLGeneratorImpl.NAME, String.format("%s_%s", EasytypeConstants.EXTENSIONNAME, itemTypeDefinition.getCode()));
        valuesMap.put(EasySQLGeneratorImpl.PROPSTABLENAME, Objects.requireNonNullElse(itemTypeDefinition.getDeployment().getPropertytable(), "props"));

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

}
