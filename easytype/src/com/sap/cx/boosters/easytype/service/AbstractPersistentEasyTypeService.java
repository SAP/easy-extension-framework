package com.sap.cx.boosters.easytype.service;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.items.data.ItemType;
import com.sap.cx.boosters.easytype.persistence.EasySQLGenerator;
import com.sap.cx.boosters.easytype.persistence.EasyTypePersistenceService;
import com.sap.cx.boosters.easytype.persistence.data.*;
import com.sap.cx.boosters.easytype.persistence.utils.EasyPersistenceUtil;
import de.hybris.bootstrap.annotations.Accessor;
import de.hybris.bootstrap.codegenerator.ClassWriter;
import de.hybris.bootstrap.ddl.jdbc.JdbcType;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.model.ItemModel;
import de.hybris.platform.core.model.type.AttributeDescriptorModel;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.core.model.type.TypeModel;
import de.hybris.platform.persistence.property.TypeInfoMap;
import de.hybris.platform.servicelayer.model.AbstractItemModel;
import javassist.*;
import javassist.bytecode.AnnotationsAttribute;
import javassist.bytecode.MethodInfo;
import javassist.bytecode.annotation.Annotation;
import javassist.bytecode.annotation.EnumMemberValue;
import javassist.bytecode.annotation.StringMemberValue;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.ddlutils.model.Column;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.StringReader;
import java.util.*;

public abstract class AbstractPersistentEasyTypeService<T extends AbstractPersistentEasyType, M extends TypeModel> extends AbstractEasyTypeService<T, M> {

    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    protected EasySQLGenerator easySQLGenerator;

    protected EasyPersistenceUtil easyPersistenceUtil;

    protected EasyTypePersistenceService easyTypePersistenceService;

    public static final String LOCALIZED_TYPE_PREFIX = "localized:";

    private final Map<String, Class<? extends AbstractItemModel>> initialModels = new HashMap<>();

    Class<? extends AbstractItemModel> getInitialClassModel(String type) {
        return initialModels.computeIfAbsent(type, key -> easyTypesRegistry.getModelClass(key));
    }

    protected Short getDeploymentTypeCode(T type) {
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

    protected void updateAttributeNameAndDescription(AttributeType attribute, AttributeDescriptorModel attributeDescriptor) {
        if (CollectionUtils.isEmpty(attribute.getName())) {
            attributeDescriptor.setName(attribute.getQualifier());
        } else {
            attribute.getName().forEach(it -> attributeDescriptor.setName(it.getValue(), commonI18NService.getLocaleForIsoCode(it.getLang())));
        }

        if (CollectionUtils.isEmpty(attribute.getDescription())) {
            attributeDescriptor.setDescription(attributeDescriptor.getName());
        } else {
            attribute.getDescription().forEach(it -> attributeDescriptor.setDescription(it.getValue(), commonI18NService.getLocaleForIsoCode(it.getLang())));
        }
    }

    protected void createDeployment(T type, String deploymentTypeCode) {

        final String yDeploymentSQL = prepareYDeploymentSQL(type, deploymentTypeCode);
        if (null != yDeploymentSQL) {
            logger.debug("Adding ydeployments entry...");
            logger.debug("ydeployment sql is: {}", yDeploymentSQL);
            easyPersistenceUtil.getDBScriptExecutor().executeDml(new StringReader(yDeploymentSQL));
            logger.debug("ydeployments entry added.");
        }
        final String tablesDDLSQL = prepareDDLForType(type, deploymentTypeCode);
        if (null != tablesDDLSQL) {
            logger.debug("Creating deployment Tables using ddl: {}", tablesDDLSQL);
            easyPersistenceUtil.getDBScriptExecutor().executeDDl(new StringReader(tablesDDLSQL));
            logger.debug("Deployment Tables created.");
        }

    }

    protected void updateExistingItemType(ItemType type, ComposedTypeModel itemType) throws NotFoundException, CannotCompileException {
        String itemTypeCode = type.getCode();
        logger.info("An Item composedTypeCode with code '{}' already exists, ignoring creation...", itemTypeCode);

        final Class<? extends AbstractItemModel> initialModelClass = getInitialClassModel(itemTypeCode);
        logger.info("type: {} initialModelClass: {}", itemTypeCode, initialModelClass != null ? initialModelClass.getName() : "-");

        if (itemType.getExtensionName().equals("easytype") || initialModelClass == null || initialModelClass == ItemModel.class) {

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
            logger.info("updating model class for type {} to {}", composedTypeCode, newModelCtClass.getName());
            Class<? extends ItemModel> clazz = (Class<? extends ItemModel>) newModelCtClass.toClass(easyTypesRegistry.getEasyClassesRegistry().getGroovyClassLoader(), null);

            easyTypesRegistry.registerEasyType(composedTypeCode, clazz);
        }

    }

    @Override
    protected void updateNameAndDescription(T type, M model, String defaultName) {
        super.updateNameAndDescription(type, model, defaultName);
        if (CollectionUtils.isEmpty(type.getDescription())) {
            model.setDescription(model.getName());
        } else {
            type.getName().forEach(it -> model.setDescription(it.getValue(), commonI18NService.getLocaleForIsoCode(it.getLang())));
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
            logger.debug("adding attribute {} to {}", attribute, modelCtClass);
        }

        var attributeFieldSource = String.format("public static final String %s = \"%s\";", attributeFieldName, attribute.getQualifier());
        var attributeField = CtField.make(attributeFieldSource, modelCtClass);
        modelCtClass.addField(attributeField);

        var isLocalized = attribute.getType().startsWith(LOCALIZED_TYPE_PREFIX);
        String attributeType;
        if (attribute.getTypeClass() == null) {
            if (isLocalized) {
                attributeType = attribute.getType().substring(LOCALIZED_TYPE_PREFIX.length());
            } else {
                attributeType = attribute.getType();
            }
        } else {
            attributeType = attribute.getTypeClass();
        }

        // REVIEWME shall we check here for duplicated methods?

        // force the type to be loaded on the classloader
        try {
            easyTypesRegistry.getEasyClassesRegistry().getGroovyClassLoader().loadClass(attributeType);
        } catch (ClassNotFoundException e) {
            throw new CannotCompileException(e.getMessage(), e);
        }

        if (BooleanUtils.isNotFalse(attribute.getModifiers().getRead())) {

            var getterMethodName = "get" + ClassWriter.firstLetterUpperCase(attribute.getQualifier());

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

    protected abstract String prepareDDLForType(T type, String deploymentTypeCode);

    protected void associateTypeCodeAndTable(String typeCode, String deploymentTypeCode) {
        final String composedTypeUpdateSQL = prepareTypeUpdateSQL(typeCode, deploymentTypeCode);
        if (null != composedTypeUpdateSQL) {
            logger.debug("Associating JNDIName and typecode to composed composedTypeCode...");
            logger.debug("DML statement is: {}", composedTypeUpdateSQL);
            easyPersistenceUtil.getDBScriptExecutor().executeDml(new StringReader(composedTypeUpdateSQL));
            logger.debug("JNDIName and typecode are associated to composed composedTypeCode...");
        }
    }

    protected String prepareTypeUpdateSQL(String typeCode, String deploymentTypeCode) {
        final Map<String, String> valuesMap = new HashMap<>();
        valuesMap.put("ItemTypeCode", deploymentTypeCode);
        valuesMap.put("InternalCode", typeCode);
        this.updateJNDIName(valuesMap, typeCode);
        return easySQLGenerator.generateTypeUpdateSQL(valuesMap);
    }

    protected abstract void updateJNDIName(Map<String, String> valuesMap, String typeCode);

    protected String prepareYDeploymentSQL(T type, String deploymentTypeCode) {

        final Map<String, String> valuesMap = new HashMap<>();
        final String tableName = type.getDeployment().getTable();
        valuesMap.put(EasySQLGenerator.TABLENAME, tableName);
        valuesMap.put(EasySQLGenerator.TYPECODE, deploymentTypeCode);
        valuesMap.put(EasySQLGenerator.NAME, String.format("%s_%s", EasytypeConstants.EXTENSIONNAME,
                type.getCode()));

        valuesMap.put(EasySQLGenerator.PROPSTABLENAME, Objects.requireNonNullElse(type.getDeployment().getPropstable(), "props"));
        this.updatePackageAndSuperName(valuesMap);
        return easySQLGenerator.generateYDeploymentsInsertSQL(valuesMap);
    }

    protected abstract void updatePackageAndSuperName(Map<String, String> valuesMap);

    protected void addColumnForAttribute(AttributeDescriptorModel attributeDescriptor, String columnType, List<Column> columns,
                                         List<Column> localizedColumns) {
        String databaseColumnName = attributeDescriptor.getDatabaseColumn() == null ? attributeDescriptor.getProposedDatabaseColumn() : attributeDescriptor.getDatabaseColumn();
        if (StringUtils.isEmpty(databaseColumnName)) {
            databaseColumnName = String.format("p_%s", attributeDescriptor.getQualifier());
        }
        var column = easyPersistenceUtil.createColumn(databaseColumnName, this.getJdbcColumnTypeForAttribute(attributeDescriptor.getAttributeType(), columnType), true, false);
        if (BooleanUtils.isTrue(attributeDescriptor.getLocalized())) {
            localizedColumns.add(column);
        } else {
            columns.add(column);
        }
    }

    private JdbcType getJdbcColumnTypeForAttribute(TypeModel attributeType, String columnType) {
        if (StringUtils.isEmpty(columnType)) {
            return easyPersistenceUtil.getColumnTypeForAttributeType(attributeType);
        } else {
            return easyPersistenceUtil.getColumnTypeForPersistenceType(columnType);
        }
    }

    protected String prepareDDLForAttribute(String type, List<Column> columns, List<Column> localizedColumns) {
        final TypeInfoMap persistenceInfo = Registry.getPersistenceManager().getPersistenceInfo(type);
        final String lpTableName = persistenceInfo.getTableName(true);
        final String itemTableName = persistenceInfo.getItemTableName();

        return easySQLGenerator.generateDDLForAttribute(itemTableName, lpTableName, columns, localizedColumns);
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
     * Sets easy persistence util.
     *
     * @param easyPersistenceUtil the easy persistence util
     */
    public void setEasyPersistenceUtil(EasyPersistenceUtil easyPersistenceUtil) {
        this.easyPersistenceUtil = easyPersistenceUtil;
    }

    /**
     * Sets easy composedTypeCode persistence service.
     *
     * @param easyTypePersistenceService the easy composedTypeCode persistence service
     */
    public void setEasyTypePersistenceService(EasyTypePersistenceService easyTypePersistenceService) {
        this.easyTypePersistenceService = easyTypePersistenceService;
    }
}
