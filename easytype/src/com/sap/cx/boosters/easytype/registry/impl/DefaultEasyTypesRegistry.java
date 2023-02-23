/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.registry.impl;

import com.sap.cx.boosters.easytype.model.converter.EasyTypeItemModelConverter;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.platform.core.HybrisEnumValue;
import de.hybris.platform.core.model.ItemModel;
import de.hybris.platform.directpersistence.selfhealing.SelfHealingService;
import de.hybris.platform.regioncache.ConcurrentHashSet;
import de.hybris.platform.servicelayer.config.ConfigurationService;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import de.hybris.platform.servicelayer.i18n.I18NService;
import de.hybris.platform.servicelayer.internal.converter.ConverterRegistry;
import de.hybris.platform.servicelayer.internal.converter.ModelConverter;
import de.hybris.platform.servicelayer.internal.converter.impl.DefaultModelConverterRegistry;
import de.hybris.platform.servicelayer.internal.converter.impl.EnumValueModelConverter;
import de.hybris.platform.servicelayer.internal.converter.impl.ItemModelConverter;
import de.hybris.platform.servicelayer.internal.model.impl.SourceTransformer;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.model.strategies.SerializationStrategy;
import de.hybris.platform.servicelayer.type.TypeService;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The type Default easy types registry.
 */
public class DefaultEasyTypesRegistry implements EasyTypesRegistry {

    private static final Logger LOG = LoggerFactory.getLogger(DefaultEasyTypesRegistry.class);

    private static final String MODEL_CLASS_PROPERTY = "easytype.%s.modelClass";

    private static final String MODEL_CLASS_CAN_HANDLE_PROPERTY = "%s.canHandle";

    private static final String TRUE = "true";

    private final Map<String, Class> easyClasses = new ConcurrentHashMap<>();

    private final Set<String> easyTypes = new ConcurrentHashSet<>();

    private ConverterRegistry converterRegistry;

    private TypeService typeService;

    private ModelService modelService;

    private I18NService i18nService;

    private CommonI18NService commonI18NService;

    private SerializationStrategy serializationStrategy;

    private SourceTransformer sourceTransformer;

    private SelfHealingService selfHealingService;

    private ConfigurationService configurationService;

    @Override
    public Class<?> loadClass(String type, final ClassLoader loader) {
        try {
            if (easyClasses.containsKey(type)) {
                return easyClasses.get(type);
            }
            return loader.loadClass(type);
        } catch (final ClassNotFoundException exception) {
            if (LOG.isDebugEnabled()) {
                LOG.debug("Could not resolve type: {}", type, exception);
            } else {
                LOG.warn("Could not resolve type: {}", type);
            }
        }
        return null;
    }

    @Override
    public void registerClass(String type, String easyClass) {
        easyClasses.putIfAbsent(type, easyClasses.get(easyClass));
    }

    @Override
    public void registerClass(Class easyClass) {
        easyClasses.putIfAbsent(easyClass.getName(), easyClass);
    }

    /**
     * @param type the type
     */
    @Override
    public void unregisterClass(String type) {
        easyClasses.remove(type);
    }

    @Override
    public void registerEasyType(String type) {
        LOG.info("Registering the eay type '{}'", type);
        String modelClassNameString = configurationService.getConfiguration().getString(String.format(MODEL_CLASS_PROPERTY, type));

        ModelConverter existingModelConverter=null;
        if (converterRegistry.hasModelConverterForSourceType(type)){
            existingModelConverter = converterRegistry.getModelConverterBySourceType(type);
        }

        if(StringUtils.isEmpty(modelClassNameString)){
            if(existingModelConverter instanceof ItemModelConverter itemModelConverter){
                ModelConverter converter = new EasyTypeItemModelConverter(modelService, i18nService, commonI18NService, type, itemModelConverter.getModelClass(), serializationStrategy, sourceTransformer, selfHealingService, typeService);
                ((DefaultModelConverterRegistry) converterRegistry).registerModelConverter(type, itemModelConverter.getModelClass(), converter);
                modelClassNameString = itemModelConverter.getModelClass().getName();
            }
        }else {
            if (easyClasses.containsKey(modelClassNameString)) {
                easyClasses.put(type, easyClasses.get(modelClassNameString));
            }
            Class modelClass;
            if (easyClasses.containsKey(type)) {
                modelClass = easyClasses.get(type);
                ModelConverter converter = null;
                if (HybrisEnumValue.class.isAssignableFrom(modelClass)) {
                    converter = new EnumValueModelConverter(modelClass, sourceTransformer);
                }

                ((DefaultModelConverterRegistry) converterRegistry).registerModelConverter(type, modelClass, converter);
            } else {
                LOG.warn("Model class is not defined for the easy type '{}'. Existing or parent's model class will be used", type);
            }
        }
        configurationService.getConfiguration().setProperty(String.format(MODEL_CLASS_CAN_HANDLE_PROPERTY, modelClassNameString), TRUE);
        easyTypes.add(type);
        LOG.info("Registered the eay type '{}'", type);
    }

    /**
     * @param type the type
     */
    @Override
    public void unregisterEasyType(String type) {
        easyTypes.remove(type);
    }

    @Override
    public Set<String> getEasyTypes() {
        return this.easyTypes;
    }

    public void setConverterRegistry(ConverterRegistry converterRegistry) {
        this.converterRegistry = converterRegistry;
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
}
