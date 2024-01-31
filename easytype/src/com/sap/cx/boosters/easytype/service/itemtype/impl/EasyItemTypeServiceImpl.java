/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.itemtype.impl;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.persistence.EasySQLGenerator;
import com.sap.cx.boosters.easytype.persistence.EasyTypePersistenceService;
import com.sap.cx.boosters.easytype.persistence.impl.EasySQLGeneratorImpl;
import com.sap.cx.boosters.easytype.persistence.utils.EasyPersistenceUtil;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import com.sap.cx.boosters.easytype.service.EasyTypeService;
import de.hybris.bootstrap.annotations.Accessor;
import de.hybris.bootstrap.codegenerator.ClassWriter;
import de.hybris.bootstrap.typesystem.YAttributeDescriptor;
import de.hybris.bootstrap.typesystem.dto.AttributeDTO;
import de.hybris.bootstrap.typesystem.dto.AttributeModifierDTO;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.model.ItemModel;
import de.hybris.platform.core.model.type.*;
import de.hybris.platform.persistence.property.TypeInfoMap;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import de.hybris.platform.servicelayer.model.AbstractItemModel;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.type.TypeService;
import javassist.*;
import javassist.bytecode.AnnotationsAttribute;
import javassist.bytecode.MethodInfo;
import javassist.bytecode.annotation.Annotation;
import javassist.bytecode.annotation.EnumMemberValue;
import javassist.bytecode.annotation.StringMemberValue;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.ddlutils.model.Column;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.StringReader;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static com.sap.cx.boosters.easytype.constants.EasytypeConstants.DEPLOYMENT;
import static com.sap.cx.boosters.easytype.constants.EasytypeConstants.GENERIC_ITEM;

/**
 * The composedTypeCode Easy item composedTypeCode service.
 */
public class EasyItemTypeServiceImpl implements EasyTypeService {

    private static final Logger LOG = LoggerFactory.getLogger(EasyItemTypeServiceImpl.class);

    public static final String LOCALIZED_TYPE_PREFIX = "localized:";

    private ModelService modelService;

    private TypeService typeService;

    private CommonI18NService commonI18NService;

    private EasyTypesRegistry easyTypesRegistry;

    private EasyTypePersistenceService easyTypePersistenceService;

    private EasyPersistenceUtil easyPersistenceUtil;

    private EasySQLGenerator easySQLGenerator;

    private Map<String, Class<? extends AbstractItemModel>> initialModels = new HashMap<>();

    Class<? extends AbstractItemModel> getInitialClassModel(String type) {
        return initialModels.computeIfAbsent(type,key -> easyTypesRegistry.getModelClass(key));
    }

    void assignNames(TypeManagerManagedModel model, JSONArray names) {

        names.forEach(nameObject -> {
            JSONObject nameJSONObject = (JSONObject) nameObject;
            model.setName(nameJSONObject.get(EasytypeConstants.VALUE).toString(), commonI18NService.getLocaleForIsoCode(nameJSONObject.get(EasytypeConstants.LANG).toString()));
            if (model instanceof TypeModel) {
                ((TypeModel)model).setDescription(nameJSONObject.get(EasytypeConstants.VALUE).toString(), commonI18NService.getLocaleForIsoCode(nameJSONObject.get(EasytypeConstants.LANG).toString()));
            } else if (model instanceof AttributeDescriptorModel) {
                ((AttributeDescriptorModel)model).setDescription(nameJSONObject.get(EasytypeConstants.VALUE).toString(), commonI18NService.getLocaleForIsoCode(nameJSONObject.get(EasytypeConstants.LANG).toString()));
            }
        });

    }

    @Override
    public void createOrUpdate(Object object) {

        JSONObject itemTypeJSON = (JSONObject) object;

        final String itemTypeCode = itemTypeJSON.get(TypeModel.CODE).toString();

        try {

            // NOTE: I don't know here if it's install or re-install event

            final ComposedTypeModel typeModel = typeService.getComposedTypeForCode(itemTypeCode);

            LOG.info("An Item composedTypeCode with code '{}' already exists, ignoring creation...", itemTypeCode);

            final Class<? extends AbstractItemModel> initialModelClass = getInitialClassModel(itemTypeCode);
            LOG.info("type: {} initialModelClass: {}",itemTypeCode,initialModelClass != null ? initialModelClass.getName() : "-");

            if (initialModelClass == null || initialModelClass == ItemModel.class) {

                // easy types
                easyTypesRegistry.registerEasyType(itemTypeCode);

            } else {

                // OOTB types
                JSONArray attributesJSONArray = (JSONArray) itemTypeJSON.get("attributes");

                // NOTE: I don't have easy extensionName here, not strictly required
                final Stream<AttributeDTO> stream = attributesJSONArray.stream().map(it -> this.parseAttributeDescriptor("", itemTypeCode, (JSONObject) it));
                final List<AttributeDTO> attributes = stream.collect(Collectors.toList());

                updateEasyTypeRegistry(typeModel.getCode(), attributes);

                // cascading on subTypes
                for (final ComposedTypeModel subType : typeModel.getAllSubTypes()) {
                    updateEasyTypeRegistry(subType.getCode(), attributes);
                }

            }

        } catch (UnknownIdentifierException exception) {

            LOG.info("No existing Item composedTypeCode found with code '{}', creating new ...", itemTypeCode);
            final ComposedTypeModel itemType = modelService.create(ComposedTypeModel.class);
            itemType.setCode(itemTypeCode);

            assignNames(itemType, (JSONArray)itemTypeJSON.get(TypeManagerManagedModel.NAME));

            itemType.setAutocreate(getModifierValue(itemTypeJSON.get(TypeManagerManagedModel.AUTOCREATE), false));
            itemType.setGenerate(getModifierValue(itemTypeJSON.get(TypeManagerManagedModel.GENERATE), false));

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
                // Update persistence info if deployment table is defined for the composedTypeCode
                JSONObject deploymentJSON = (JSONObject) itemTypeJSON.get(DEPLOYMENT);
                int deploymentTypeCode = Integer.parseInt(deploymentJSON.get(EasytypeConstants.TYPECODE).toString());
                easyTypePersistenceService.updatePersistenceInfo(itemTypeCode, deploymentTypeCode);
            }

            easyTypesRegistry.registerEasyType(itemTypeCode);

            LOG.info("Item composedTypeCode '{}'  created...", itemTypeCode);

        } catch (NotFoundException | CannotCompileException e) {
            throw new EasyExtensionTaskProcessingException(e.getMessage(),e);
        }

        LOG.debug("Creating attribute descriptors for item composedTypeCode '{}' ...", itemTypeCode);
        createAttributes(itemTypeCode, itemTypeJSON);
        easyTypePersistenceService.clearComposedType(itemTypeCode);
        LOG.debug("Type Info after creation of attributes: {}", Registry.getPersistenceManager().getPersistenceInfo(itemTypeCode));
        LOG.debug("Non existing attribute descriptors (if any) for composedTypeCode '{}' created ...", itemTypeCode);

    }

    private void associateTypeCodeAndTable(JSONObject itemTypeJSON) {
        String composedTypeUpdateSQL = prepareComposedTypeUpdateSQL(itemTypeJSON);
        if (null != composedTypeUpdateSQL) {
            LOG.debug("Associating JNDIName and typecode to composed composedTypeCode...");
            easyPersistenceUtil.getDBScriptExecutor().executeDml(new StringReader(composedTypeUpdateSQL));
            LOG.debug("JNDIName and typecode are associated to composed composedTypeCode...");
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
        if (null != attributesJSONArray) {
            List<Column> columns = new ArrayList<>();
            List<Column> localizedColumns = new ArrayList<>();
            attributesJSONArray.forEach(object -> this.createAttribute(itemTypeCode, object, columns, localizedColumns));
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

    private void createAttribute(String itemTypeCode, Object attributeObject, List<Column> columns, List<Column> localizedColumns) {

        JSONObject attributeJSON = (JSONObject) attributeObject;

        String qualifier = attributeJSON.get(DescriptorModel.QUALIFIER).toString();

        try {

            typeService.getAttributeDescriptor(itemTypeCode, qualifier);
            LOG.info("An attribute with qualifier '{}' for item composedTypeCode '{}' already exists, ignoring creation...", qualifier, itemTypeCode);

        } catch (UnknownIdentifierException exception) {

            LOG.debug("No existing attribute with qualifier '{}' for item composedTypeCode '{}' found, creating new...", qualifier, itemTypeCode);
            AttributeDescriptorModel attributeDescriptor = modelService.create(AttributeDescriptorModel.class);
            attributeDescriptor.setQualifier(qualifier);
            attributeDescriptor.setEnclosingType(typeService.getComposedTypeForCode(itemTypeCode));
            attributeDescriptor.setExtensionName(EasytypeConstants.EXTENSIONNAME);
            attributeDescriptor.setAttributeType(typeService.getTypeForCode(attributeJSON.get(EasytypeConstants.TYPE).toString()));

            assignNames(attributeDescriptor, (JSONArray)attributeJSON.get(TypeManagerManagedModel.NAME));

            JSONObject persistenceJSON = (JSONObject) attributeJSON.get("persistence");

            final String persistenceType;

            if (null != persistenceJSON) {
                persistenceType = persistenceJSON.get("type").toString();
                if (EasytypeConstants.PERSISTENCE_TYPE_PROPERTY.equals(persistenceType)) {
                    attributeDescriptor.setProperty(true);
                    Object column = persistenceJSON.get("column");
                    if (null != column) {
                        attributeDescriptor.setDatabaseColumn(column.toString());
                    }
                } else if (EasytypeConstants.PERSISTENCE_TYPE_DYNAMIC.equals(persistenceType)) {
                    attributeDescriptor.setProperty(false);
                    attributeDescriptor.setAttributeHandler(persistenceJSON.get(AttributeDescriptorModel.ATTRIBUTEHANDLER).toString());
                }
            } else {
                persistenceType = EasytypeConstants.PERSISTENCE_TYPE_PROPERTY;
                attributeDescriptor.setProperty(true);
            }

            JSONObject modifiersJSON = (JSONObject) attributeJSON.get("modifiers");

            attributeDescriptor.setUnique(getModifierValue(modifiersJSON.get(AttributeDescriptorModel.UNIQUE), false));
            attributeDescriptor.setInitial(getModifierValue(modifiersJSON.get(AttributeDescriptorModel.INITIAL), false));
            attributeDescriptor.setOptional(getModifierValue(modifiersJSON.get(AttributeDescriptorModel.OPTIONAL), true));
            attributeDescriptor.setWritable(getModifierValue(modifiersJSON.get("write"), true));
            attributeDescriptor.setPartOf(getModifierValue(modifiersJSON.get("partof"), false));
            attributeDescriptor.setEncrypted(getModifierValue(modifiersJSON.get(AttributeDescriptorModel.ENCRYPTED), false));
            attributeDescriptor.setAutocreate(true);
            attributeDescriptor.setGenerate(true);

            modelService.save(attributeDescriptor);
            if (EasytypeConstants.PERSISTENCE_TYPE_PROPERTY.equals(persistenceType)) {
                addColumnForAttribute(attributeDescriptor, columns, localizedColumns);
            }

            LOG.info("Attribute with qualifier '{}' created for item composedTypeCode '{}'...", qualifier, itemTypeCode);

        }

    }

    private boolean getModifierValue(Object object, boolean defaultValue) {
        if (null == object) {
            return defaultValue;
        } else {
            return Boolean.parseBoolean(object.toString());
        }
    }

    private void addColumnForAttribute(AttributeDescriptorModel attributeDescriptor, List<Column> columns,
                                       List<Column> localizedColumns) {
        String databaseColumnName = attributeDescriptor.getDatabaseColumn() == null ? attributeDescriptor.getProposedDatabaseColumn() : attributeDescriptor.getDatabaseColumn();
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

    private String prepareYDeploymentSQL(JSONObject itemTypeJSON) {

        JSONObject deploymentJSON = (JSONObject) itemTypeJSON.get(DEPLOYMENT);

        Map<String, String> valuesMap = new HashMap<>();
        String tableName = deploymentJSON.get("table").toString();
        valuesMap.put(EasySQLGeneratorImpl.TABLENAME, tableName);
        valuesMap.put(EasySQLGeneratorImpl.TYPECODE, deploymentJSON.get(EasytypeConstants.TYPECODE).toString());
        valuesMap.put(EasySQLGeneratorImpl.NAME, String.format("%s_%s", EasytypeConstants.EXTENSIONNAME,
                itemTypeJSON.get(TypeModel.CODE).toString()));
        valuesMap.put(EasySQLGeneratorImpl.PROPSTABLENAME, Objects.requireNonNullElse(deploymentJSON.get("propstable"), "props").toString());

        return easySQLGenerator.generateYDeploymentsInsertSQL(valuesMap);
    }

    protected AttributeDTO parseAttributeDescriptor(String extensionName, String enclosingType, JSONObject attributeJSON) {

        // when items.xml is parsed objects in de.hybris.bootstrap.typesystem.dto.* are created
        // for AttributeDescriptors:
        //   - de.hybris.bootstrap.typesystem.dto.AttributeDTO
        //   - de.hybris.bootstrap.typesystem.dto.AttributeModifierDTO
        // then a de.hybris.bootstrap.typesystem.YAttributeDescriptor is created

        String qualifier = (String)attributeJSON.get(DescriptorModel.QUALIFIER);
        String type = attributeJSON.get(EasytypeConstants.TYPE_CLASS) != null ? (String)attributeJSON.get(EasytypeConstants.TYPE_CLASS) : (String)attributeJSON.get(EasytypeConstants.TYPE);

        JSONObject modifiersJSON = (JSONObject) attributeJSON.get("modifiers");
        // NOTE: ModifiersTagListener is not public
        // de.hybris.bootstrap.typesystem.xml.ModifiersTagListener.DEFAULT_MODIFIERS
        int modifiers = YAttributeDescriptor.READ_FLAG + YAttributeDescriptor.WRITE_FLAG + YAttributeDescriptor.OPTIONAL_FLAG + YAttributeDescriptor.SEARCH_FLAG + YAttributeDescriptor.REMOVE_FLAG;
        if (getModifierValue(modifiersJSON.get("read"), true)) modifiers = modifiers | YAttributeDescriptor.READ_FLAG;
        if (getModifierValue(modifiersJSON.get("write"), true)) modifiers = modifiers | YAttributeDescriptor.WRITE_FLAG;

        // REVIEWME just first 5 fields are used now
        // this completely contains what you can configure in items.xml
        var attributeDescriptor = new AttributeDTO(
                extensionName,
                enclosingType,
                qualifier,
                type,
                new AttributeModifierDTO(modifiers),
                false,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                true,
                true,
                null,
                false,
                null);

        return attributeDescriptor;

    }

    protected AttributeDTO attributeDescriptorConverter(String composedTypeCode, AttributeDescriptorModel attributeDescriptorModel) {

        return new AttributeDTO(
                "",
                composedTypeCode,
                attributeDescriptorModel.getQualifier(),
                attributeDescriptorModel.getAttributeType().getCode(),
                new AttributeModifierDTO(attributeDescriptorModel.getModifiers()),
                false,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                true,
                true,
                null,
                false,
                null);

    }

    protected void updateEasyTypeRegistry(String composedTypeCode, List<AttributeDTO> attributes) throws NotFoundException, CannotCompileException {

        var classPool = easyTypesRegistry.getEasyClassesRegistry().getClassPool();
        var registeredModel = easyTypesRegistry.getModelClass(composedTypeCode);
        var registeredModelCtClass = classPool.get(registeredModel.getName());
        var initialClassName = getInitialClassModel(composedTypeCode).getName();

        // REVIEWME: here we are addin an onheritance level for each modification of the model
        // logic can be changed to always restart from base classa and re-adding from scratch

        var newModelCtClass = classPool.makeClass(String.format("%s_%d",getInitialClassModel(composedTypeCode).getName(),System.currentTimeMillis()), registeredModelCtClass);

        // var newModelCtClass = classPool.makeClass(String.format("%s_%d",getInitialClassModel(composedTypeCode).getName(),System.currentTimeMillis()), registeredModelCtClass);
        // var newModelCtClass = classPool.makeClass(String.format("%s_%d",getInitialClassModel(composedTypeCode).getName(),System.currentTimeMillis()), classPool.get(initialClassName));
        //
        // if (!initialClassName.equals(registeredModelCtClass.getName()) && initialClassName.equals(registeredModelCtClass.getSuperclass().getName())) {
        //
        //     // restarting from initial class name
        //     // re-reading attributes from typeService
        //
        //     typeService.getComposedTypeForCode(composedTypeCode).getDeclaredattributedescriptors()
        //             .forEach(it -> attributes.add(0,attributeDescriptorConverter(composedTypeCode,it)));
        //
        // } else if (!initialClassName.equals(registeredModelCtClass.getName()) && !initialClassName.equals(registeredModelCtClass.getSuperclass().getName())) {
        //
        //     throw new EasyExtensionTaskProcessingException("Unexpected Hierarchy for class " + registeredModel.getName());
        //
        // }

        // REVIEWME generate constructors (not strictly required)

        boolean modified = false;

        for (AttributeDTO attribute : attributes) {
            var added = addAttribute(newModelCtClass, attribute);
            if (modified == false && added == true) modified = true;
        }

        if (modified) {
            LOG.info("updating model class for type {} to {}",composedTypeCode,newModelCtClass.getName());
            Class<? extends ItemModel> clazz = (Class<? extends ItemModel>) newModelCtClass.toClass(easyTypesRegistry.getEasyClassesRegistry().getGroovyClassLoader(), null);

            easyTypesRegistry.registerEasyType(composedTypeCode,clazz);
        }

    }

    protected boolean addAttribute(CtClass modelCtClass, AttributeDTO attributeDescriptor) throws CannotCompileException {

        // field name
        var attributeFieldName = attributeDescriptor.getQualifier().toUpperCase();

        // REVIEWME just checking if the field exists, so I'm supposing attributes are always added not modified
        // for example we are not considering a scenario where an attribute non localized is changed in localized
        // or the scenario when an attribute changes composedTypeCode

        try {
            modelCtClass.getField(attributeFieldName);
            return false;
        } catch (NotFoundException e) {
            LOG.debug("adding attribute {} to {}",attributeDescriptor,modelCtClass);
        }

        var attributeFieldSource = String.format("public static final String %s = \"%s\";",attributeFieldName,attributeDescriptor.getQualifier());
        var attributeField = CtField.make(attributeFieldSource, modelCtClass);
        modelCtClass.addField(attributeField);

        var isLocalized = attributeDescriptor.getType().startsWith(LOCALIZED_TYPE_PREFIX);
        var attributeType = isLocalized ? attributeDescriptor.getType().substring(LOCALIZED_TYPE_PREFIX.length()) : attributeDescriptor.getType();

        // REVIEWME shall we check here for duplicated methods?

        // force the type to be loaded on the classloader
        try {
            easyTypesRegistry.getEasyClassesRegistry().getGroovyClassLoader().loadClass(attributeType);
        } catch (ClassNotFoundException e) {
            throw new CannotCompileException(e.getMessage(),e);
        }

        // getter

        // NOTE isReadable is available on de.hybris.bootstrap.typesystem.YAttributeDescriptor
        if ((attributeDescriptor.getModifiers().asInt() & YAttributeDescriptor.READ_FLAG) == YAttributeDescriptor.READ_FLAG) {

            // NOTE
            // from json I'm always supposed to get the FQN also for Atomic Types: java.lang.String, java.lang.Boolean, ....
            // primitive types boolean, int, ... seems not supported in easytype.json

            var getterMethodName = (Boolean.class.getName().equals(attributeType) ? "is" : "get") + ClassWriter.firstLetterUpperCase(attributeDescriptor.getQualifier());

            if (isLocalized) {

                var getterSourceLoc = String.format("public %s %s(java.util.Locale loc){ return (%s) getPersistenceContext().getLocalizedValue(%s, loc); }", attributeType, getterMethodName, attributeType, attributeFieldName);
                var getterMethodLoc = CtNewMethod.make(getterSourceLoc, modelCtClass);
                addAccessorAnnotation(getterMethodLoc.getMethodInfo(), attributeDescriptor.getQualifier(), Accessor.Type.GETTER);
                modelCtClass.addMethod(getterMethodLoc);

                var getterSource = String.format("public %s %s(){ return (%s) %s(null); }", attributeType, getterMethodName, attributeType, getterMethodName);
                var getterMethod = CtNewMethod.make(getterSource, modelCtClass);
                addAccessorAnnotation(getterMethod.getMethodInfo(), attributeDescriptor.getQualifier(), Accessor.Type.GETTER);
                modelCtClass.addMethod(getterMethod);

            } else {

                var getterSource = String.format("public %s %s(){ return (%s) getPersistenceContext().getPropertyValue(%s); }", attributeType, getterMethodName, attributeType, attributeFieldName);
                var getterMethod = CtNewMethod.make(getterSource, modelCtClass);
                addAccessorAnnotation(getterMethod.getMethodInfo(), attributeDescriptor.getQualifier(), Accessor.Type.GETTER);
                modelCtClass.addMethod(getterMethod);

            }

        }

        // setter
        // NOTE isWritable is available on de.hybris.bootstrap.typesystem.YAttributeDescriptor
        if ((attributeDescriptor.getModifiers().asInt() & YAttributeDescriptor.WRITE_FLAG) == YAttributeDescriptor.WRITE_FLAG) {

            var setterMethodName = "set" + ClassWriter.firstLetterUpperCase(attributeDescriptor.getQualifier());

            if (isLocalized) {

                var setterSourceLoc = String.format("public void %s(%s value, java.util.Locale loc) { getPersistenceContext().setLocalizedValue(%s, loc, value); }", setterMethodName, attributeType, attributeFieldName);
                var setterMethodLoc = CtNewMethod.make(setterSourceLoc, modelCtClass);
                addAccessorAnnotation(setterMethodLoc.getMethodInfo(), attributeDescriptor.getQualifier(), Accessor.Type.SETTER);
                modelCtClass.addMethod(setterMethodLoc);

                var setterSource = String.format("public void %s(%s value) { %s(value, null); }", setterMethodName, attributeType, setterMethodName);
                var setterMethod = CtNewMethod.make(setterSource, modelCtClass);
                addAccessorAnnotation(setterMethod.getMethodInfo(), attributeDescriptor.getQualifier(), Accessor.Type.SETTER);
                modelCtClass.addMethod(setterMethod);

            } else {

                var setterSource = String.format("public void %s(%s value) { getPersistenceContext().setPropertyValue(%s, value); }", setterMethodName, attributeType, attributeFieldName);
                var setterMethod = CtNewMethod.make(setterSource, modelCtClass);
                addAccessorAnnotation(setterMethod.getMethodInfo(), attributeDescriptor.getQualifier(), Accessor.Type.SETTER);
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
     * Sets model service.
     *
     * @param modelService the model service
     */
    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    /**
     * Sets composedTypeCode service.
     *
     * @param typeService the composedTypeCode service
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
