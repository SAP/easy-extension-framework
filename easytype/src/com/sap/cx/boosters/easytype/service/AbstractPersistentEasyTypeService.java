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
import groovy.lang.GroovyObject;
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
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public abstract class AbstractPersistentEasyTypeService<T extends AbstractPersistentEasyType, M extends TypeModel> extends AbstractEasyTypeService<T, M> {

    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    protected EasySQLGenerator easySQLGenerator;

    protected EasyPersistenceUtil easyPersistenceUtil;

    protected EasyTypePersistenceService easyTypePersistenceService;

    public static final String LOCALIZED_TYPE_PREFIX = "localized:";

    private final Map<String, Class<? extends AbstractItemModel>> initialModels = new HashMap<>();

    /**
     * Accumulates all attributes that have been contributed by easy extensions for each type code.
     * Keyed by type code → (qualifier → AttributeType).  Using a qualifier-keyed inner map ensures
     * that re-installations of the same easy extension replace (rather than duplicate) its attribute definitions.
     * The services for item types and relations share it, or the model class of one would not have the attributes of the other.
     */
    private Map<String, Map<String, AttributeType>> accumulatedAttributes = new HashMap<>();

    /**
     * Monotonically increasing counter used to generate unique dynamic class names.
     * Using a counter instead of {@code System.currentTimeMillis()} prevents duplicate-class-definition
     * errors that can occur when two consecutive calls happen within the same millisecond (common in
     * fast test runs where multiple easy extensions update the same platform type in rapid succession).
     */
    private static final AtomicLong CLASS_NAME_COUNTER = new AtomicLong(0);

    protected Class<? extends AbstractItemModel> getInitialClassModel(String type) {
        // Check the cache first, but only trust it if the cached value is not a dynamically-
        // generated class.  A stale cache entry from a previous test run (or a JVM-startup
        // processing pass) could hold a dynamic subclass, which would cause Javassist makeClass
        // to fail or build on the wrong base when running the full test suite.
        Class<? extends AbstractItemModel> cached = initialModels.get(type);
        if (cached != null && !isDynamicallyGenerated(cached)) {
            return cached;
        }
        Class<? extends AbstractItemModel> resolved = resolveInitialModelClass(type);
        // Only a class of SAP Commerce for exactly this type stays the same. The class of an easy extension changes with each
        // installation, and before the first one, the class of the super type is found.
        if (resolved != null && !isWrittenInGroovy(resolved) && isClassOf(resolved, type)) {
            initialModels.put(type, resolved);
        }
        return resolved;
    }

    /**
     * Resolves the initial (platform-generated) model class for a type code.
     * <p>
     * If the currently registered model class is one of our own dynamically-generated subclasses
     * (its simple name ends with {@code _<digits>}), we walk up the superclass chain to find the
     * first non-generated class.  This prevents stale in-memory state from a previous test run
     * (or a JVM-startup processing pass) from being mistaken for the authoritative initial class.
     * </p>
     */
    @SuppressWarnings("unchecked")
    private Class<? extends AbstractItemModel> resolveInitialModelClass(String type) {
        Class<? extends AbstractItemModel> candidate = easyTypesRegistry.getModelClass(type);
        if (candidate == null) {
            return null;
        }
        // Walk up the hierarchy until we reach a class whose simple name does NOT end in _<digits>
        // (i.e. it is a platform-generated class, not one of our dynamically-generated subclasses).
        while (isDynamicallyGenerated(candidate) && candidate.getSuperclass() != null
                && AbstractItemModel.class.isAssignableFrom(candidate.getSuperclass())) {
            candidate = (Class<? extends AbstractItemModel>) candidate.getSuperclass();
        }
        return candidate;
    }

    /**
     * Returns {@code true} when the class name ends with {@code _<digits>}, which is the naming
     * convention used by {@link #updateEasyTypeRegistry} when generating dynamic model subclasses.
     */
    private static boolean isDynamicallyGenerated(Class<?> clazz) {
        return clazz.getName().matches(".*_\\d+$");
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

        if (itemType.getExtensionName().equals("easytype") || initialModelClass == null || initialModelClass == ItemModel.class
                || isWrittenInGroovy(initialModelClass)
                || !isClassOf(initialModelClass, itemTypeCode) && easyTypesRegistry.hasOwnModelClass(itemTypeCode)) {

            // easy types, also those that an extension in Java has created before it was replaced by an easy extension
            easyTypesRegistry.registerEasyType(itemTypeCode);

        } else {

            // The easy extension name is not directly available at this point in the update flow;
            // the registry update is applied to both the composed type itself and all its subtypes
            // so all existing model classes receive the new attributes.

            updateEasyTypeRegistry(itemType.getCode(), type.getAttributes());

            // cascading on subTypes
            for (final ComposedTypeModel subType : itemType.getAllSubTypes()) {
                // A type of an easy extension keeps its own class: only classes of SAP Commerce can be extended here
                final Class<? extends AbstractItemModel> subTypeModelClass = getInitialClassModel(subType.getCode());
                if (subTypeModelClass != null && !isWrittenInGroovy(subTypeModelClass)) {
                    updateEasyTypeRegistry(subType.getCode(), type.getAttributes());
                }
            }

        }
    }

    private static boolean isWrittenInGroovy(final Class<?> modelClass) {
        return GroovyObject.class.isAssignableFrom(modelClass);
    }

    /**
     * A type without a class in SAP Commerce gets the one of its super type.
     */
    private static boolean isClassOf(final Class<? extends AbstractItemModel> modelClass, final String itemTypeCode) {
        try {
            return itemTypeCode.equals(modelClass.getField("_TYPECODE").get(null));
        } catch (final ReflectiveOperationException exception) {
            return true;
        }
    }

    protected void updateEasyTypeRegistry(String composedTypeCode, Set<AttributeType> attributes) throws NotFoundException, CannotCompileException {

        // Merge the incoming attributes into the accumulated set for this type code.
        // Using qualifier as the key ensures that re-installing the same easy extension replaces
        // (rather than duplicates) its attribute definitions, while attributes contributed by
        // previously processed easy extensions are preserved.
        Map<String, AttributeType> accumulated = accumulatedAttributes.computeIfAbsent(composedTypeCode, k -> new LinkedHashMap<>());
        if (attributes != null) {
            for (AttributeType attribute : attributes) {
                accumulated.put(attribute.getQualifier(), attribute);
            }
        }

        var classPool = easyTypesRegistry.getEasyClassesRegistry().getClassPool();

        // Always root the new class in the *initial* (platform-generated) model class, not in whatever
        // generated subclass was registered by a previous call. This keeps the inheritance chain flat
        // (one level deep) and prevents stale accessor methods from accumulating across re-installations.
        var initialModelClass = getInitialClassModel(composedTypeCode);
        var baseCtClass = classPool.get(initialModelClass.getName());

        // Detach any previously generated CtClass for this type so the pool does not keep stale
        // bytecode around and makeClass below can reuse the same name pattern without conflicts.
        var currentModelClass = easyTypesRegistry.getModelClass(composedTypeCode);
        if (currentModelClass != null && !currentModelClass.getName().equals(initialModelClass.getName())) {
            try {
                var staleCtClass = classPool.get(currentModelClass.getName());
                staleCtClass.detach();
            } catch (NotFoundException ignored) {
                // already gone from the pool – nothing to do
            }
        }

        var newModelCtClass = classPool.makeClass(
                String.format("%s_%d", initialModelClass.getName(), CLASS_NAME_COUNTER.incrementAndGet()),
                baseCtClass);

        // Generate a constructor matching the SAP Commerce ItemModelContext convention so that
        // EasyTypeItemModelConverter.createModelInstance() can instantiate the class via
        // getDeclaredConstructor(ItemModelContext.class) instead of falling back to the default.
        // Avoid embedding the generated class name (which ends in a counter suffix) in the Javassist
        // source string: Javassist's parser misreads trailing digits as a numeric literal,
        // causing a CannotCompileException. Use the parameter/body overload so no class name
        // appears in the source.
        final String itemModelContextClassName = "de.hybris.platform.servicelayer.model.ItemModelContext";
        var ctxClass = classPool.get(itemModelContextClassName);
        var constructor = CtNewConstructor.make(
                new CtClass[]{ctxClass},
                new CtClass[0],
                "{ super($1); }",
                newModelCtClass);
        newModelCtClass.addConstructor(constructor);

        // SAP Commerce also creates models without a context. For example, its CMS does it with each component of a page, to read
        // the types of the attributes. Javassist adds this constructor only to a class that has no other one.
        newModelCtClass.addConstructor(CtNewConstructor.make(new CtClass[0], new CtClass[0], newModelCtClass));

        boolean modified = false;

        // Build the new class using the *full* accumulated set of attributes from all easy extensions,
        // not just the current extension's attributes.  This ensures that attributes contributed by
        // previously processed easy extensions are not lost when a subsequent extension updates the
        // same type (e.g. productupdate1 adds marketingCategory, productupdate2 adds technicalCategory).
        for (AttributeType attribute : accumulated.values()) {
            var added = addAttribute(newModelCtClass, attribute);
            if (!modified && added) {
                modified = true;
            }
        }

        if (modified) {
            logger.info("updating model class for type {} to {}", composedTypeCode, newModelCtClass.getName());
            @SuppressWarnings("unchecked") // Safe: Javassist guarantees the compiled class extends ItemModel at this point
            Class<? extends ItemModel> clazz = (Class<? extends ItemModel>) newModelCtClass.toClass(easyTypesRegistry.getEasyClassesRegistry().getGroovyClassLoader(), null);

            easyTypesRegistry.registerEasyType(composedTypeCode, clazz);
        }

    }

    /**
     * The next model classes of the type and its sub types do not have this attribute any more.
     *
     * @param composedType the type that had the attribute
     * @param qualifier    the qualifier of the attribute
     */
    protected void forgetAttribute(final ComposedTypeModel composedType, final String qualifier) {
        Stream.concat(Stream.of(composedType), composedType.getAllSubTypes().stream()).map(ComposedTypeModel::getCode)
                .map(accumulatedAttributes::get).filter(Objects::nonNull).forEach(attributes -> attributes.remove(qualifier));
    }

    @Override
    protected void updateNameAndDescription(T type, M model, String defaultName) {
        super.updateNameAndDescription(type, model, defaultName);
        if (CollectionUtils.isEmpty(type.getDescription())) {
            model.setDescription(model.getName());
        } else {
            // Iterate the description configs (not name) to correctly populate localized descriptions
            type.getDescription().forEach(it -> model.setDescription(it.getValue(), commonI18NService.getLocaleForIsoCode(it.getLang())));
        }
    }

    protected boolean addAttribute(CtClass modelCtClass, AttributeType attribute) throws CannotCompileException {

        // field name
        var attributeFieldName = attribute.getQualifier().toUpperCase();

        var isLocalized = attribute.getType().startsWith(LOCALIZED_TYPE_PREFIX);
        // Only the handler of a dynamic attribute can read and write it, and it needs the model
        var isDynamic = attribute.getPersistence() != null
                && EasytypeConstants.PERSISTENCE_TYPE_DYNAMIC.equals(attribute.getPersistence().getType());
        var propertyCall = isDynamic ? "DynamicValue(this, " : "PropertyValue(";
        var localizedCall = isDynamic ? "LocalizedDynamicValue(this, " : "LocalizedValue(";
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

        // Check whether the field already exists in the class hierarchy.
        // If it does, also verify that the locality convention (localized vs. non-localized) has not
        // changed: a localized attribute delegates to getLocalizedValue/setLocalizedValue, whereas a
        // non-localized one delegates to getPropertyValue/setPropertyValue.  When the locality changes
        // the existing accessors use the wrong persistence call, so we must remove them and re-add them.
        try {
            modelCtClass.getField(attributeFieldName);
            // Field found — check if the getter signature matches the expected locality.
            // The localized getter accepts a Locale parameter; the non-localized getter does not.
            var getterMethodName = "get" + ClassWriter.firstLetterUpperCase(attribute.getQualifier());
            boolean hasLocalizedGetter = false;
            boolean hasNonLocalizedGetter = false;
            try {
                modelCtClass.getMethod(getterMethodName,
                        String.format("(%s)%s", "Ljava/util/Locale;", toDescriptor(attributeType)));
                hasLocalizedGetter = true;
            } catch (NotFoundException ignored) { /* not present */ }
            try {
                modelCtClass.getMethod(getterMethodName, String.format("()%s", toDescriptor(attributeType)));
                hasNonLocalizedGetter = true;
            } catch (NotFoundException ignored) { /* not present */ }

            boolean localityMatches = (isLocalized && hasLocalizedGetter) || (!isLocalized && hasNonLocalizedGetter && !hasLocalizedGetter);
            if (localityMatches) {
                // Structure unchanged — nothing to do.
                return false;
            }
            // Locality has changed: remove the stale field and accessor methods so they can be
            // re-added below with the correct delegation (getLocalizedValue vs. getPropertyValue).
            logger.debug("attribute {} locality changed for {}, removing stale members before re-adding", attribute.getQualifier(), modelCtClass.getName());
            try { modelCtClass.removeField(modelCtClass.getDeclaredField(attributeFieldName)); } catch (NotFoundException ignored) { /* inherited – cannot remove */ }
            var setterMethodName = "set" + ClassWriter.firstLetterUpperCase(attribute.getQualifier());
            for (var m : List.copyOf(List.of(modelCtClass.getDeclaredMethods()))) {
                if (m.getName().equals(getterMethodName) || m.getName().equals(setterMethodName)) {
                    modelCtClass.removeMethod(m);
                }
            }
        } catch (NotFoundException e) {
            logger.debug("adding attribute {} to {}", attribute, modelCtClass);
        }

        var attributeFieldSource = String.format("public static final String %s = \"%s\";", attributeFieldName, attribute.getQualifier());
        var attributeField = CtField.make(attributeFieldSource, modelCtClass);
        modelCtClass.addField(attributeField);

        // force the type to be loaded on the classloader
        try {
            easyTypesRegistry.getEasyClassesRegistry().getGroovyClassLoader().loadClass(attributeType);
        } catch (ClassNotFoundException e) {
            throw new CannotCompileException(e.getMessage(), e);
        }

        if (BooleanUtils.isNotFalse(attribute.getModifiers().getRead())) {

            var getterMethodName = "get" + ClassWriter.firstLetterUpperCase(attribute.getQualifier());

            if (isLocalized) {

                var getterSourceLoc = String.format("public %s %s(java.util.Locale loc){ return (%s) getPersistenceContext().get%s%s, loc); }", attributeType, getterMethodName, attributeType, localizedCall, attributeFieldName);
                var getterMethodLoc = CtNewMethod.make(getterSourceLoc, modelCtClass);
                addAccessorAnnotation(getterMethodLoc.getMethodInfo(), attribute.getQualifier(), Accessor.Type.GETTER);
                addMethodIfAbsent(modelCtClass, getterMethodLoc);

                var getterSource = String.format("public %s %s(){ return (%s) %s(null); }", attributeType, getterMethodName, attributeType, getterMethodName);
                var getterMethod = CtNewMethod.make(getterSource, modelCtClass);
                addAccessorAnnotation(getterMethod.getMethodInfo(), attribute.getQualifier(), Accessor.Type.GETTER);
                addMethodIfAbsent(modelCtClass, getterMethod);

            } else {

                var getterSource = String.format("public %s %s(){ return (%s) getPersistenceContext().get%s%s); }", attributeType, getterMethodName, attributeType, propertyCall, attributeFieldName);
                var getterMethod = CtNewMethod.make(getterSource, modelCtClass);
                addAccessorAnnotation(getterMethod.getMethodInfo(), attribute.getQualifier(), Accessor.Type.GETTER);
                addMethodIfAbsent(modelCtClass, getterMethod);

            }

        }

        // setter
        if (BooleanUtils.isNotFalse(attribute.getModifiers().getWrite())) {

            var setterMethodName = "set" + ClassWriter.firstLetterUpperCase(attribute.getQualifier());

            if (isLocalized) {

                var setterSourceLoc = String.format("public void %s(%s value, java.util.Locale loc) { getPersistenceContext().set%s%s, loc, value); }", setterMethodName, attributeType, localizedCall, attributeFieldName);
                var setterMethodLoc = CtNewMethod.make(setterSourceLoc, modelCtClass);
                addAccessorAnnotation(setterMethodLoc.getMethodInfo(), attribute.getQualifier(), Accessor.Type.SETTER);
                addMethodIfAbsent(modelCtClass, setterMethodLoc);

                var setterSource = String.format("public void %s(%s value) { %s(value, null); }", setterMethodName, attributeType, setterMethodName);
                var setterMethod = CtNewMethod.make(setterSource, modelCtClass);
                addAccessorAnnotation(setterMethod.getMethodInfo(), attribute.getQualifier(), Accessor.Type.SETTER);
                addMethodIfAbsent(modelCtClass, setterMethod);

            } else {

                var setterSource = String.format("public void %s(%s value) { getPersistenceContext().set%s%s, value); }", setterMethodName, attributeType, propertyCall, attributeFieldName);
                var setterMethod = CtNewMethod.make(setterSource, modelCtClass);
                addAccessorAnnotation(setterMethod.getMethodInfo(), attribute.getQualifier(), Accessor.Type.SETTER);
                addMethodIfAbsent(modelCtClass, setterMethod);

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
     * Adds {@code method} to {@code ctClass} only if no method with the same name and descriptor
     * already exists (declared or inherited). This prevents a {@link CannotCompileException} when an
     * attribute's accessor was already contributed by a parent type that is being re-processed.
     */
    private void addMethodIfAbsent(CtClass ctClass, CtMethod method) throws CannotCompileException {
        try {
            ctClass.getMethod(method.getName(), method.getSignature());
            logger.debug("skipping duplicate method {}{} on {}", method.getName(), method.getSignature(), ctClass.getName());
        } catch (NotFoundException e) {
            ctClass.addMethod(method);
        }
    }

    /**
     * Converts a binary class name (e.g. {@code java.lang.String}) to a JVM field descriptor
     * (e.g. {@code Ljava/lang/String;}), handling primitive types.
     */
    private static String toDescriptor(String className) {
        return switch (className) {
            case "boolean" -> "Z";
            case "byte"    -> "B";
            case "char"    -> "C";
            case "double"  -> "D";
            case "float"   -> "F";
            case "int"     -> "I";
            case "long"    -> "J";
            case "short"   -> "S";
            case "void"    -> "V";
            default        -> "L" + className.replace('.', '/') + ";";
        };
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

    /**
     * Adds the columns of new attributes to all tables with items of the type.
     *
     * @param typeCode         the type with the attributes
     * @param columns          the columns, those that already exist are skipped
     * @param localizedColumns the columns of localized attributes
     */
    protected void addMissingColumns(final String typeCode, final List<Column> columns, final List<Column> localizedColumns) {
        if (columns.isEmpty() && localizedColumns.isEmpty()) {
            return;
        }
        getTables(typeCode).forEach(tables -> addColumns(tables,
                withoutExisting(tables.items(), columns),
                withoutExisting(tables.localized(), localizedColumns)));
    }

    /**
     * The table of the type and those of its sub types. An abstract type such as AbstractOrderEntry has no table itself,
     * and a sub type can have its own one. The items of all of them have the new attribute.
     */
    private Set<ItemTables> getTables(final String typeCode) {
        final ComposedTypeModel composedType = typeService.getComposedTypeForCode(typeCode);
        final Stream<String> subTypeCodes = composedType.getAllSubTypes().stream().map(ComposedTypeModel::getCode);
        return Stream.concat(Stream.of(typeCode), subTypeCodes)
                .map(this::getPersistenceInfo)
                .filter(info -> info.getItemTableName() != null)
                .map(info -> new ItemTables(info.getItemTableName(), info.getTableName(true)))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    protected TypeInfoMap getPersistenceInfo(final String typeCode) {
        return Registry.getPersistenceManager().getPersistenceInfo(typeCode);
    }

    private List<Column> withoutExisting(final String tableName, final List<Column> columns) {
        if (columns.isEmpty()) {
            return columns;
        }
        // Only this table: to read the whole database takes seconds
        final Set<String> existing = easyPersistenceUtil.readColumnNames(tableName);
        return columns.stream().filter(column -> !existing.contains(column.getName().toLowerCase(Locale.ROOT))).toList();
    }

    private void addColumns(final ItemTables tables, final List<Column> columns, final List<Column> localizedColumns) {
        if (columns.isEmpty() && localizedColumns.isEmpty()) {
            return;
        }
        final String alterTableSQL = easySQLGenerator.generateDDLForAttribute(tables.items(), tables.localized(), columns, localizedColumns);
        logger.debug("Alter table SQL for adding columns is: {}", alterTableSQL);
        if (StringUtils.isNotEmpty(alterTableSQL)) {
            logger.debug("Adding columns to table '{}'...", tables.items());
            easyPersistenceUtil.getDBScriptExecutor().executeDDl(new StringReader(alterTableSQL));
            logger.debug("Added columns to table '{}'...", tables.items());
        }
    }

    private record ItemTables(String items, String localized) {
    }

    private JdbcType getJdbcColumnTypeForAttribute(TypeModel attributeType, String columnType) {
        if (StringUtils.isEmpty(columnType)) {
            return easyPersistenceUtil.getColumnTypeForAttributeType(attributeType);
        } else {
            return easyPersistenceUtil.getColumnTypeForPersistenceType(columnType);
        }
    }

    /**
     * Sets the attributes that easy extensions have added to each type.
     *
     * @param accumulatedAttributes the map that all services share
     */
    public void setAccumulatedAttributes(final Map<String, Map<String, AttributeType>> accumulatedAttributes) {
        this.accumulatedAttributes = accumulatedAttributes;
    }

    /**
     * Sets easy SQL generator.
     *
     * @param easySQLGenerator the easy SQL generator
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
