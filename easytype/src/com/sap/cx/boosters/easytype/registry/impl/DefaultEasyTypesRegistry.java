/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.registry.impl;

import com.sap.cx.boosters.easy.core.registry.EasyClassesRegistry;
import com.sap.cx.boosters.easytype.model.converter.EasyRelationItemModelConverter;
import com.sap.cx.boosters.easytype.model.converter.EasyTypeItemModelConverter;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.platform.core.HybrisEnumValue;
import de.hybris.platform.core.model.ItemModel;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.directpersistence.selfhealing.SelfHealingService;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import de.hybris.platform.servicelayer.i18n.I18NService;
import de.hybris.platform.servicelayer.internal.converter.ConverterRegistry;
import de.hybris.platform.servicelayer.internal.converter.ModelConverter;
import de.hybris.platform.servicelayer.internal.converter.impl.DefaultModelConverterRegistry;
import de.hybris.platform.servicelayer.internal.converter.impl.EnumValueModelConverter;
import de.hybris.platform.servicelayer.internal.converter.impl.ItemModelConverter;
import de.hybris.platform.servicelayer.internal.model.impl.SourceTransformer;
import de.hybris.platform.servicelayer.model.AbstractItemModel;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.model.strategies.SerializationStrategy;
import de.hybris.platform.jalo.JaloItemNotFoundException;
import de.hybris.platform.servicelayer.type.TypeService;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

/**
 * The type Default easy type registry.
 */
public class DefaultEasyTypesRegistry implements EasyTypesRegistry {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyTypesRegistry.class);

    private static final String MODEL_CLASS_PROPERTY = "easytype.%s.modelClass";

    private static final String MODEL_CLASS_CAN_HANDLE_PROPERTY = "%s.canHandle";

    private static final String TRUE = "true";

    /** SAP Commerce has no method to remove the converter of a class from these */
    private static final List<String> CONVERTERS_BY_MODEL_CLASS = List.of("modelToConverterMap", "modelToConverterCache");

    private final Map<String,String> easyTypes = new ConcurrentHashMap<>();

    private ConverterRegistry converterRegistry;

    private TypeService typeService;

    private ModelService modelService;

    private I18NService i18nService;

    private CommonI18NService commonI18NService;

    private SerializationStrategy serializationStrategy;

    private SourceTransformer sourceTransformer;

    private SelfHealingService selfHealingService;

    private ConfigurationService configurationService;

    private EasyClassesRegistry easyClassesRegistry;

    private final Map<String,String> groovyModelClassRegistry = new HashMap<>();

    // The class that is in use for each name
    private final Map<String,Class<?>> modelClasses = new ConcurrentHashMap<>();

    @Override
    public Class<?> loadClass(String type, final ClassLoader loader) {
        try {
            return loader.loadClass(type);
        } catch (final ClassNotFoundException exception) {
            try {
                return easyClassesRegistry.getGroovyClassLoader().loadClass(type);
            } catch (final ClassNotFoundException classNotFoundException) {
                if (LOG.isDebugEnabled()) {
                    LOG.debug("Could not resolve type: {}", type, classNotFoundException);
                } else {
                    LOG.warn("Could not resolve type: {}", type);
                }
            }
        }
        return null;
    }

    @Override
    public void registerEasyType(String type) {

        LOG.info("Registering the easy type '{}'", type);
        String modelClassNameString = this.getOwnModelClassName(type);

        ModelConverter existingModelConverter = null;
        if (converterRegistry.hasModelConverterForSourceType(type)) {
            existingModelConverter = converterRegistry.getModelConverterBySourceType(type);
        }

        if (StringUtils.isEmpty(modelClassNameString)) {

            if (existingModelConverter instanceof ItemModelConverter itemModelConverter) {
                LOG.warn("Model class is not defined for the easy type '{}'. Existing or parent's model class will be used", type);
                EasyTypeItemModelConverter converter = new EasyTypeItemModelConverter(modelService, i18nService, commonI18NService, type, itemModelConverter.getModelClass(), serializationStrategy, sourceTransformer, selfHealingService, typeService);
                ((DefaultModelConverterRegistry) converterRegistry).registerModelConverter(type, itemModelConverter.getModelClass(), converter);
                modelClassNameString = converter.getModelClass().getName();
            } else if (existingModelConverter != null) {
                // An enumeration of SAP Commerce, to which an extension adds values. Its own class stays in use, also after an uninstallation.
                LOG.info("Type '{}' keeps its existing model class", type);
                return;
            } else {
                throw new IllegalStateException(String.format("The type '%s' has no model class. Set the property '%s' in the file easy.properties of the extension.",
                        type, String.format(MODEL_CLASS_PROPERTY, type)));
            }

        } else {

            converterRegistry.removeModelConverterBySourceType(type);

            Class<?> modelClass = loadClass(modelClassNameString, easyClassesRegistry.getGroovyClassLoader());
            if (modelClass != null) {
                configurationService.getConfiguration().setProperty(String.format(MODEL_CLASS_CAN_HANDLE_PROPERTY, modelClassNameString), TRUE);
                ((DefaultModelConverterRegistry) converterRegistry).registerModelConverter(type, modelClass, createConverter(type, modelClass));
                this.forgetOldModelClasses(modelClass);
            } else {
                LOG.warn("Unable to load model class defined for the easy type '{}'. Existing or parent's model class will be used", type);
            }

        }

        easyTypes.put(type,modelClassNameString);
        LOG.info("Registered the easy type '{}'", type);

    }

    private ModelConverter createConverter(final String type, final Class<?> modelClass) {
        if (HybrisEnumValue.class.isAssignableFrom(modelClass)) {
            return new EnumValueModelConverter(modelClass, sourceTransformer);
        }
        return new EasyRelationItemModelConverter(modelService, i18nService, commonI18NService, type, modelClass.asSubclass(AbstractItemModel.class),
                serializationStrategy, sourceTransformer, selfHealingService);
    }

    @Override
    public boolean hasOwnModelClass(final String type) {
        return StringUtils.isNotEmpty(this.getOwnModelClassName(type));
    }

    private String getOwnModelClassName(final String type) {
        final String modelClassName = configurationService.getConfiguration().getString(String.format(MODEL_CLASS_PROPERTY, type));
        return StringUtils.isEmpty(modelClassName) ? groovyModelClassRegistry.get(type) : modelClassName;
    }

    /**
     * Unregister easy type.
     *
     * @param type the type
     */
    @Override
    public void unregisterEasyType(String type) {
        LOG.info("Unregistering the easy type '{}'", type);
        converterRegistry.removeModelConverterBySourceType(type);
        easyTypes.remove(type);
        LOG.info("Unregistered the easy type '{}'", type);
    }

    @Override
    public void registerEasyType(String type, Class<? extends ItemModel> modelClass) {

        ((DefaultModelConverterRegistry) converterRegistry).registerModelConverter(type, modelClass, createConverter(type, modelClass));
        this.forgetOldModelClasses(modelClass);
        easyTypes.put(type,modelClass.getName());

    }

    /**
     * Each installation compiles new model classes. SAP Commerce keeps the converter of each class that it ever got, also
     * when the converter of the type is removed. The old classes could then not be unloaded, and the metaspace would grow
     * with each installation. The class before this one is kept, because objects of it can still be in use.
     */
    private void forgetOldModelClasses(final Class<?> modelClass) {
        final Class<?> previous = modelClasses.put(modelClass.getName(), modelClass);
        if (previous == modelClass || !(converterRegistry instanceof DefaultModelConverterRegistry)) {
            return;
        }
        for (final String name : CONVERTERS_BY_MODEL_CLASS) {
            final Field field = ReflectionUtils.findField(DefaultModelConverterRegistry.class, name);
            if (field == null) {
                LOG.warn("SAP Commerce has no field '{}' any more. Old model classes of '{}' may stay in memory until a restart.", name, modelClass.getName());
                continue;
            }
            ReflectionUtils.makeAccessible(field);
            if (ReflectionUtils.getField(field, converterRegistry) instanceof Map<?, ?> converters) {
                converters.keySet().removeIf(key -> key instanceof Class<?> old && old != modelClass && old != previous && old.getName().equals(modelClass.getName()));
            }
        }
    }

    @Override
    public void registerGroovyModelClass(String type, String modelClassName) {
        groovyModelClassRegistry.put(type,modelClassName);
    }

    @Override
    public void unregisterGroovyModelClass(String type) {
        groovyModelClassRegistry.remove(type);
    }

    @Override
    public Map<String,String> getEasyTypes() {
        return this.easyTypes;
    }

    public void setConverterRegistry(ConverterRegistry converterRegistry) {
        this.converterRegistry = converterRegistry;
    }

    @Override
    public Class<? extends AbstractItemModel> getModelClass(String type) {
        try {
            var converter = this.converterRegistry.getModelConverterBySourceType(type);
            if (converter == null) return null;
            if (converter instanceof ItemModelConverter) {
                return ((ItemModelConverter) converter).getModelClass();
            } else {
                return null;
            }
        } catch (JaloItemNotFoundException e) {
            LOG.debug("No composed type found for code '{}', returning null", type);
            return null;
        }
    }

    @Override
    public void refreshAttributes(final String type) {
        final ComposedTypeModel composedType;
        try {
            composedType = typeService.getComposedTypeForCode(type);
        } catch (final UnknownIdentifierException exception) {
            LOG.debug("The type '{}' does not exist, so it has no attributes to read again.", type);
            return;
        }
        Stream.concat(Stream.of(composedType), composedType.getAllSubTypes().stream()).map(ComposedTypeModel::getCode)
                .filter(converterRegistry::hasModelConverterForSourceType).map(converterRegistry::getModelConverterBySourceType)
                .filter(ItemModelConverter.class::isInstance).map(ItemModelConverter.class::cast).forEach(ItemModelConverter::typeSystemChanged);
    }

    public EasyClassesRegistry getEasyClassesRegistry() {
        return easyClassesRegistry;
    }

    public void setTypeService(TypeService typeService) {
        this.typeService = typeService;
    }

    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    public void setI18nService(I18NService i18nService) {
        this.i18nService = i18nService;
    }

    public void setCommonI18NService(CommonI18NService commonI18NService) {
        this.commonI18NService = commonI18NService;
    }

    public void setSerializationStrategy(SerializationStrategy serializationStrategy) {
        this.serializationStrategy = serializationStrategy;
    }

    public void setSourceTransformer(SourceTransformer sourceTransformer) {
        this.sourceTransformer = sourceTransformer;
    }

    public void setSelfHealingService(SelfHealingService selfHealingService) {
        this.selfHealingService = selfHealingService;
    }

    public void setConfigurationService(ConfigurationService configurationService) {
        this.configurationService = configurationService;
    }

    public void setEasyClassesRegistry(EasyClassesRegistry easyClassesRegistry) {
        this.easyClassesRegistry = easyClassesRegistry;
    }

}
