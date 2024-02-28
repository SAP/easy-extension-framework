/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.itemtype.impl;

import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.items.data.ItemType;
import com.sap.cx.boosters.easytype.persistence.EasySQLGenerator;
import com.sap.cx.boosters.easytype.persistence.EasyTypePersistenceService;
import com.sap.cx.boosters.easytype.persistence.data.AttributeType;
import com.sap.cx.boosters.easytype.persistence.data.DeploymentType;
import com.sap.cx.boosters.easytype.persistence.data.ModifiersType;
import com.sap.cx.boosters.easytype.persistence.impl.EasySQLGeneratorImpl;
import com.sap.cx.boosters.easytype.persistence.utils.EasyPersistenceUtil;
import com.sap.cx.boosters.easytype.service.AbstractEasyTypeService;
import de.hybris.bootstrap.annotations.Accessor;
import de.hybris.bootstrap.codegenerator.ClassWriter;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.model.ItemModel;
import de.hybris.platform.core.model.type.AttributeDescriptorModel;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.persistence.property.TypeInfoMap;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.model.AbstractItemModel;
import javassist.*;
import javassist.bytecode.AnnotationsAttribute;
import javassist.bytecode.MethodInfo;
import javassist.bytecode.annotation.Annotation;
import javassist.bytecode.annotation.EnumMemberValue;
import javassist.bytecode.annotation.StringMemberValue;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.ddlutils.model.Column;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.StringReader;
import java.util.*;

import static com.sap.cx.boosters.easytype.constants.EasytypeConstants.GENERIC_ITEM;

/**
 * The composedTypeCode Easy item composedTypeCode service.
 */
public class EasyItemTypeServiceImpl extends AbstractEasyTypeService<ItemType, ComposedTypeModel> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyItemTypeServiceImpl.class);

    public static final String LOCALIZED_TYPE_PREFIX = "localized:";

    private EasyTypePersistenceService easyTypePersistenceService;

    private EasyPersistenceUtil easyPersistenceUtil;

    private EasySQLGenerator easySQLGenerator;

    private final Map<String, Class<? extends AbstractItemModel>> initialModels = new HashMap<>();

    Class<? extends AbstractItemModel> getInitialClassModel(String type) {
        return initialModels.computeIfAbsent(type, key -> easyTypesRegistry.getModelClass(key));
    }

    @Override
    public ComposedTypeModel createOrUpdate(ItemType type) {

        final String itemTypeCode = type.getCode();
        ComposedTypeModel itemType;
        try {

            // NOTE: I don't know here if it's install or re-install event

            itemType = typeService.getComposedTypeForCode(itemTypeCode);

            updateExistingItemType(type, itemTypeCode, itemType);

        } catch (UnknownIdentifierException exception) {

            LOG.info("No existing Item composedTypeCode found with code '{}', creating new ...", itemTypeCode);
            itemType = modelService.create(ComposedTypeModel.class);
            itemType.setCode(itemTypeCode);

            updateNameAndDescription(type, itemType, type.getCode());

            itemType.setAutocreate(BooleanUtils.isTrue(type.getAutocreate()));
            itemType.setGenerate(BooleanUtils.isTrue(type.getGenerate()));

            String superTypeCode = GENERIC_ITEM;
            if (null != type.getSuperType()) {
                superTypeCode = type.getSuperType();
            }
            itemType.setSuperType(typeService.getComposedTypeForCode(superTypeCode));
            itemType.setSingleton(false);
            itemType.setCatalogItemType(false);
            itemType.setExtensionName(EasytypeConstants.EXTENSIONNAME);

            final Short deploymentTypeCode = getDeploymentTypeCode(type);

            if (GENERIC_ITEM.equals(superTypeCode)) {
                createDeployment(type, deploymentTypeCode.toString());
            }

            modelService.save(itemType);

            if (GENERIC_ITEM.equals(superTypeCode)) {
                associateTypeCodeAndTable(type, deploymentTypeCode.toString());
            }

            if (deploymentTypeCode != null) {
                easyTypePersistenceService.updatePersistenceInfo(itemTypeCode, deploymentTypeCode);
            }

            easyTypesRegistry.registerEasyType(itemTypeCode);

            LOG.info("Item composedTypeCode '{}'  created...", itemTypeCode);

        } catch (NotFoundException | CannotCompileException e) {
            throw new EasyExtensionTaskProcessingException(e.getMessage(), e);
        }

        LOG.debug("Creating attribute descriptors for item composedTypeCode '{}' ...", itemTypeCode);
        createAttributes(type);
        easyTypePersistenceService.clearComposedType(itemTypeCode);
        LOG.debug("Type Info after creation of attributes: {}", Registry.getPersistenceManager().getPersistenceInfo(itemTypeCode));
        LOG.debug("Non existing attribute descriptors (if any) for composedTypeCode '{}' created ...", itemTypeCode);

        return itemType;
    }

    private void updateExistingItemType(ItemType type, String itemTypeCode, ComposedTypeModel itemType) throws NotFoundException, CannotCompileException {
        LOG.info("An Item composedTypeCode with code '{}' already exists, ignoring creation...", itemTypeCode);

        final Class<? extends AbstractItemModel> initialModelClass = getInitialClassModel(itemTypeCode);
        LOG.info("type: {} initialModelClass: {}", itemTypeCode, initialModelClass != null ? initialModelClass.getName() : "-");

        if (initialModelClass == null || initialModelClass == ItemModel.class) {

            // easy types
            easyTypesRegistry.registerEasyType(itemTypeCode);

        } else {

            // NOTE: I don't have easy extensionName here, not strictly required

            updateEasyTypeRegistry(itemType.getCode(), type.getAttributes());

            // cascading on subTypes
            for (final ComposedTypeModel subType : itemType.getAllSubTypes()) {
                updateEasyTypeRegistry(subType.getCode(), type.getAttributes());
            }

        }
    }

    protected Short getDeploymentTypeCode(ItemType type) {
        Short deploymentTypeCode;
        final DeploymentType deployment = type.getDeployment();
        if (null != deployment) {
            if (deployment.getTypecode() == null) {
                deploymentTypeCode = easyTypePersistenceService.getDeploymentTypeCode(type.getCode());
            } else {
                deploymentTypeCode = deployment.getTypecode().shortValue();
            }
        } else {
            deploymentTypeCode = null;
        }
        return deploymentTypeCode;
    }

    protected void associateTypeCodeAndTable(ItemType type, String deploymentTypeCode) {
        final String composedTypeUpdateSQL = prepareComposedTypeUpdateSQL(type, deploymentTypeCode);
        if (null != composedTypeUpdateSQL) {
            LOG.debug("Associating JNDIName and typecode to composed composedTypeCode...");
            easyPersistenceUtil.getDBScriptExecutor().executeDml(new StringReader(composedTypeUpdateSQL));
            LOG.debug("JNDIName and typecode are associated to composed composedTypeCode...");
        }
    }

    protected String prepareComposedTypeUpdateSQL(ItemType type, String deploymentTypeCode) {
        final Map<String, String> valuesMap = new HashMap<>();
        final String itemTypeCode = type.getCode();
        valuesMap.put("ItemJNDIName", easyTypePersistenceService.getItemJNDIName(itemTypeCode));
        valuesMap.put("ItemTypeCode", deploymentTypeCode);
        valuesMap.put("InternalCode", itemTypeCode);

        return easySQLGenerator.generateComposedTypeUpdateSQL(valuesMap);
    }

    protected void createAttributes(ItemType type) {
        if (CollectionUtils.isNotEmpty(type.getAttributes())) {
            final List<Column> columns = new ArrayList<>();
            final List<Column> localizedColumns = new ArrayList<>();
            type.getAttributes().forEach(attribute -> this.createAttribute(type.getCode(), attribute, columns, localizedColumns));
            if (!(columns.isEmpty() && localizedColumns.isEmpty())) {
                final String alterTableSQL = prepareDDLForAttribute(type.getCode(), columns, localizedColumns);
                if (StringUtils.isNotEmpty(alterTableSQL)) {
                    LOG.debug("Adding columns to table...");
                    easyPersistenceUtil.getDBScriptExecutor().executeDDl(new StringReader(alterTableSQL));
                    LOG.debug("Added columns to table...");
                }
            }
        }
    }

    protected void createAttribute(String itemTypeCode, AttributeType attribute, List<Column> columns, List<Column> localizedColumns) {

        final String qualifier = attribute.getQualifier();

        try {

            typeService.getAttributeDescriptor(itemTypeCode, qualifier);
            LOG.info("An attribute with qualifier '{}' for item composedTypeCode '{}' already exists, ignoring creation...", qualifier, itemTypeCode);

        } catch (UnknownIdentifierException exception) {
            LOG.debug("No existing attribute with qualifier '{}' for item composedTypeCode '{}' found, creating new...", qualifier, itemTypeCode);
            AttributeDescriptorModel attributeDescriptor = modelService.create(AttributeDescriptorModel.class);
            attributeDescriptor.setQualifier(qualifier);
            attributeDescriptor.setEnclosingType(typeService.getComposedTypeForCode(itemTypeCode));
            attributeDescriptor.setExtensionName(EasytypeConstants.EXTENSIONNAME);
            attributeDescriptor.setAttributeType(typeService.getTypeForCode(attribute.getType()));

            updateNameAndDescription(attribute, attributeDescriptor, attribute.getQualifier());


            final String persistenceType;

            persistenceType = setPersistenceInfoForAttribute(itemTypeCode, attribute, attributeDescriptor);

            ModifiersType modifiers = attribute.getModifiers();
            attributeDescriptor.setUnique(BooleanUtils.isTrue(modifiers.getUnique()));
            attributeDescriptor.setInitial(BooleanUtils.isTrue(modifiers.getInitial()));
            attributeDescriptor.setOptional(BooleanUtils.isNotFalse(modifiers.getOptional()));
            attributeDescriptor.setWritable(BooleanUtils.isNotFalse(modifiers.getWrite()));
            attributeDescriptor.setPartOf(BooleanUtils.isTrue(modifiers.getPartof()));
            attributeDescriptor.setEncrypted(BooleanUtils.isTrue(modifiers.getEncrypted()));
            attributeDescriptor.setAutocreate(BooleanUtils.isNotFalse(modifiers.getWrite()));
            attributeDescriptor.setGenerate(BooleanUtils.isNotFalse(modifiers.getWrite()));

            modelService.save(attributeDescriptor);
            if (EasytypeConstants.PERSISTENCE_TYPE_PROPERTY.equals(persistenceType)) {
                addColumnForAttribute(attributeDescriptor, columns, localizedColumns);
            }

            LOG.info("Attribute with qualifier '{}' created for item composedTypeCode '{}'...", qualifier, itemTypeCode);

        }

    }

    private String setPersistenceInfoForAttribute(String itemTypeCode, AttributeType attribute, AttributeDescriptorModel attributeDescriptor) {
        final String persistenceType;
        if (null == attribute.getPersistence()) {
            persistenceType = EasytypeConstants.PERSISTENCE_TYPE_PROPERTY;
            attributeDescriptor.setProperty(true);
        } else {
            persistenceType = attribute.getPersistence().getType();
            if (EasytypeConstants.PERSISTENCE_TYPE_PROPERTY.equals(persistenceType)) {
                attributeDescriptor.setProperty(true);
                String column = attribute.getPersistence().getColumn();
                if (null != column) {
                    attributeDescriptor.setDatabaseColumn(column);
                }
            } else if (EasytypeConstants.PERSISTENCE_TYPE_DYNAMIC.equals(persistenceType)) {
                attributeDescriptor.setProperty(false);
                attributeDescriptor.setAttributeHandler(attribute.getPersistence().getAttributeHandler());
            } else {
                throw new UnsupportedOperationException(String.format("Attribute [%s.%s] should either be a persistent property or a dynamic attribute.", itemTypeCode, attribute.getQualifier()));
            }
        }
        return persistenceType;
    }

    protected void addColumnForAttribute(AttributeDescriptorModel attributeDescriptor, List<Column> columns,
                                         List<Column> localizedColumns) {
        final String databaseColumnName = attributeDescriptor.getDatabaseColumn() == null ? attributeDescriptor.getProposedDatabaseColumn() : attributeDescriptor.getDatabaseColumn();
        if (BooleanUtils.isTrue(attributeDescriptor.getLocalized())) {
            localizedColumns.add(easyPersistenceUtil.createColumn(databaseColumnName,
                    easyPersistenceUtil.getColumnTypeForAttributeType(attributeDescriptor.getAttributeType()), true,
                    false));
        } else {
            columns.add(easyPersistenceUtil.createColumn(databaseColumnName,
                    easyPersistenceUtil.getColumnTypeForAttributeType(attributeDescriptor.getAttributeType()), true,
                    false));
        }
    }

    protected String prepareDDLForAttribute(String type, List<Column> columns, List<Column> localizedColumns) {
        final TypeInfoMap persistenceInfo = Registry.getPersistenceManager().getPersistenceInfo(type);
        final String lpTableName = persistenceInfo.getTableName(true);
        final String itemTableName = persistenceInfo.getItemTableName();

        return easySQLGenerator.generateDDLForAttribute(itemTableName, lpTableName, columns, localizedColumns);
    }


    protected void createDeployment(ItemType type, String deploymentTypeCode) {
        final String yDeploymentSQL = prepareYDeploymentSQL(type, deploymentTypeCode);
        if (null != yDeploymentSQL) {
            LOG.debug("Adding ydeployments entry...");
            easyPersistenceUtil.getDBScriptExecutor().executeDml(new StringReader(yDeploymentSQL));
            LOG.debug("ydeployments entry added.");
        }
        final String tablesDDLSQL = prepareDDLForItemType(type, deploymentTypeCode);
        if (null != tablesDDLSQL) {
            LOG.debug("Creating deployment Tables using ddl: {}", tablesDDLSQL);
            easyPersistenceUtil.getDBScriptExecutor().executeDDl(new StringReader(tablesDDLSQL));
            LOG.debug("Deployment Tables created.");
        }

    }

    protected String prepareDDLForItemType(ItemType type, String deploymentTypeCode) {
        DeploymentType deployment = type.getDeployment();
        return easySQLGenerator.generateDDLForType(deployment.getTable(), deploymentTypeCode, type.getSuperType() == null ?
                GENERIC_ITEM :
                type.getSuperType(), deployment.getPropertytable() == null ? null : deployment.getPropertytable());

    }

    protected String prepareYDeploymentSQL(ItemType type, String deploymentTypeCode) {

        final Map<String, String> valuesMap = new HashMap<>();
        final String tableName = type.getDeployment().getTable();
        valuesMap.put(EasySQLGeneratorImpl.TABLENAME, tableName);
        valuesMap.put(EasySQLGeneratorImpl.TYPECODE, deploymentTypeCode);
        valuesMap.put(EasySQLGeneratorImpl.NAME, String.format("%s_%s", EasytypeConstants.EXTENSIONNAME,
                type.getCode()));
        valuesMap.put(EasySQLGeneratorImpl.PROPSTABLENAME, Objects.requireNonNullElse(type.getDeployment().getPropertytable(), "props"));

        return easySQLGenerator.generateYDeploymentsInsertSQL(valuesMap);
    }

    protected void updateEasyTypeRegistry(String composedTypeCode, Set<AttributeType> attributes) throws NotFoundException, CannotCompileException {

        var classPool = easyTypesRegistry.getEasyClassesRegistry().getClassPool();
        var registeredModel = easyTypesRegistry.getModelClass(composedTypeCode);
        var registeredModelCtClass = classPool.get(registeredModel.getName());

        // REVIEWME: here we are addin an onheritance level for each modification of the model
        // logic can be changed to always restart from base classa and re-adding from scratch

        var newModelCtClass = classPool.makeClass(String.format("%s_%d", getInitialClassModel(composedTypeCode).getName(), System.currentTimeMillis()), registeredModelCtClass);

        // REVIEWME generate constructors (not strictly required)

        boolean modified = false;

        for (AttributeType attribute : attributes) {
            var added = addAttribute(newModelCtClass, attribute);
            if (!modified && added) {
                modified = true;
            }
        }

        if (modified) {
            LOG.info("updating model class for type {} to {}", composedTypeCode, newModelCtClass.getName());
            Class<? extends ItemModel> clazz = (Class<? extends ItemModel>) newModelCtClass.toClass(easyTypesRegistry.getEasyClassesRegistry().getGroovyClassLoader(), null);

            easyTypesRegistry.registerEasyType(composedTypeCode, clazz);
        }

    }

    protected boolean addAttribute(CtClass modelCtClass, AttributeType attribute) throws CannotCompileException {

        // field name
        var attributeFieldName = attribute.getQualifier().toUpperCase();

        // REVIEWME just checking if the field exists, so I'm supposing attributes are always added not modified
        // for example we are not considering a scenario where an attribute non localized is changed in localized
        // or the scenario when an attribute changes composedTypeCode

        try {
            modelCtClass.getField(attributeFieldName);
            return false;
        } catch (NotFoundException e) {
            LOG.debug("adding attribute {} to {}", attribute, modelCtClass);
        }

        var attributeFieldSource = String.format("public static final String %s = \"%s\";", attributeFieldName, attribute.getQualifier());
        var attributeField = CtField.make(attributeFieldSource, modelCtClass);
        modelCtClass.addField(attributeField);

        var isLocalized = attribute.getType().startsWith(LOCALIZED_TYPE_PREFIX);
        var attributeType = isLocalized ? attribute.getType().substring(LOCALIZED_TYPE_PREFIX.length()) : attribute.getType();

        // REVIEWME shall we check here for duplicated methods?

        // force the type to be loaded on the classloader
        try {
            easyTypesRegistry.getEasyClassesRegistry().getGroovyClassLoader().loadClass(attributeType);
        } catch (ClassNotFoundException e) {
            throw new CannotCompileException(e.getMessage(), e);
        }

        if (BooleanUtils.isNotFalse(attribute.getModifiers().getRead())) {

            var getterMethodName = (Boolean.class.getName().equals(attributeType) ? "is" : "get") + ClassWriter.firstLetterUpperCase(attribute.getQualifier());

            if (isLocalized) {

                var getterSourceLoc = String.format("public %s %s(java.util.Locale loc){ return (%s) getPersistenceContext().getLocalizedValue(%s, loc); }", attributeType, getterMethodName, attributeType, attributeFieldName);
                var getterMethodLoc = CtNewMethod.make(getterSourceLoc, modelCtClass);
                addAccessorAnnotation(getterMethodLoc.getMethodInfo(), attribute.getQualifier(), Accessor.Type.GETTER);
                modelCtClass.addMethod(getterMethodLoc);

                var getterSource = String.format("public %s %s(){ return (%s) %s(null); }", attributeType, getterMethodName, attributeType, getterMethodName);
                var getterMethod = CtNewMethod.make(getterSource, modelCtClass);
                addAccessorAnnotation(getterMethod.getMethodInfo(), attribute.getQualifier(), Accessor.Type.GETTER);
                modelCtClass.addMethod(getterMethod);

            } else {

                var getterSource = String.format("public %s %s(){ return (%s) getPersistenceContext().getPropertyValue(%s); }", attributeType, getterMethodName, attributeType, attributeFieldName);
                var getterMethod = CtNewMethod.make(getterSource, modelCtClass);
                addAccessorAnnotation(getterMethod.getMethodInfo(), attribute.getQualifier(), Accessor.Type.GETTER);
                modelCtClass.addMethod(getterMethod);

            }

        }

        // setter
        if (BooleanUtils.isNotFalse(attribute.getModifiers().getWrite())) {

            var setterMethodName = "set" + ClassWriter.firstLetterUpperCase(attribute.getQualifier());

            if (isLocalized) {

                var setterSourceLoc = String.format("public void %s(%s value, java.util.Locale loc) { getPersistenceContext().setLocalizedValue(%s, loc, value); }", setterMethodName, attributeType, attributeFieldName);
                var setterMethodLoc = CtNewMethod.make(setterSourceLoc, modelCtClass);
                addAccessorAnnotation(setterMethodLoc.getMethodInfo(), attribute.getQualifier(), Accessor.Type.SETTER);
                modelCtClass.addMethod(setterMethodLoc);

                var setterSource = String.format("public void %s(%s value) { %s(value, null); }", setterMethodName, attributeType, setterMethodName);
                var setterMethod = CtNewMethod.make(setterSource, modelCtClass);
                addAccessorAnnotation(setterMethod.getMethodInfo(), attribute.getQualifier(), Accessor.Type.SETTER);
                modelCtClass.addMethod(setterMethod);

            } else {

                var setterSource = String.format("public void %s(%s value) { getPersistenceContext().setPropertyValue(%s, value); }", setterMethodName, attributeType, attributeFieldName);
                var setterMethod = CtNewMethod.make(setterSource, modelCtClass);
                addAccessorAnnotation(setterMethod.getMethodInfo(), attribute.getQualifier(), Accessor.Type.SETTER);
                modelCtClass.addMethod(setterMethod);

            }

        }

        return true;

    }

    protected void addAccessorAnnotation(MethodInfo methodInfo, String attributeQualifier, Accessor.Type accessorType) {

        var cp = methodInfo.getConstPool();
        var annotation = new Annotation(Accessor.class.getName(), cp);
        annotation.addMemberValue("qualifier", new StringMemberValue(attributeQualifier, cp));
        var accessorTypeValue = new EnumMemberValue(cp);
        accessorTypeValue.setType(Accessor.Type.class.getName());
        accessorTypeValue.setValue(accessorType.name());
        annotation.addMemberValue("type", accessorTypeValue);
        var annotationsAttribute = new AnnotationsAttribute(cp, AnnotationsAttribute.visibleTag);
        annotationsAttribute.setAnnotation(annotation);
        methodInfo.addAttribute(annotationsAttribute);

    }

    /**
     * Sets easy composedTypeCode persistence service.
     *
     * @param easyTypePersistenceService the easy composedTypeCode persistence service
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
