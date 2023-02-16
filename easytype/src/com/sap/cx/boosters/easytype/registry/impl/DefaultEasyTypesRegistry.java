/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.registry.impl;

import com.sap.cx.boosters.easytype.model.converter.EasyTypeItemModelConverter;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.core.model.type.TypeModel;
import de.hybris.platform.directpersistence.selfhealing.SelfHealingService;
import de.hybris.platform.regioncache.ConcurrentHashSet;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import de.hybris.platform.servicelayer.i18n.I18NService;
import de.hybris.platform.servicelayer.internal.converter.ConverterRegistry;
import de.hybris.platform.servicelayer.internal.converter.impl.DefaultModelConverterRegistry;
import de.hybris.platform.servicelayer.internal.converter.impl.ItemModelConverter;
import de.hybris.platform.servicelayer.internal.model.impl.SourceTransformer;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.model.strategies.SerializationStrategy;
import de.hybris.platform.servicelayer.type.TypeService;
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

    private final Map<String, Class<?>> easyClasses = new ConcurrentHashMap<>();

    private final Set<String> easyTypes = new ConcurrentHashSet<>();

    private ConverterRegistry converterRegistry;

    private TypeService typeService;

    private ModelService modelService;

    private I18NService i18nService;

    private CommonI18NService commonI18NService;

    private SerializationStrategy serializationStrategy;

    private SourceTransformer sourceTransformer;

    private SelfHealingService selfHealingService;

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
    public void registerClass(String type, Class easyClass) {
        easyClasses.putIfAbsent(type, easyClass);
        easyClasses.putIfAbsent(easyClass.getName(), easyClass);
        LOG.info("Registering the model converter for {}", type);
        ItemModelConverter modelConverter = new EasyTypeItemModelConverter(modelService, i18nService, commonI18NService, type, easyClass, serializationStrategy, sourceTransformer, selfHealingService, typeService);
        ((DefaultModelConverterRegistry) converterRegistry).registerModelConverter(type, easyClass, modelConverter);
        LOG.info("Registering the model converter for {}", type);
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
        TypeModel typeModel = typeService.getTypeForCode(type);
        if (typeModel instanceof ComposedTypeModel && converterRegistry.hasModelConverterForSourceType(type)) {
            registerClass(type, ((ItemModelConverter) converterRegistry.getModelConverterBySourceType(type)).getModelClass());
        }

        easyTypes.add(type);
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
}
