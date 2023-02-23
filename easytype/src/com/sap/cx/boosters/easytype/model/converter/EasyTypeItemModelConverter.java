package com.sap.cx.boosters.easytype.model.converter;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import de.hybris.platform.core.model.c2l.LanguageModel;
import de.hybris.platform.core.model.type.AttributeDescriptorModel;
import de.hybris.platform.directpersistence.selfhealing.SelfHealingService;
import de.hybris.platform.jalo.type.ComposedType;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import de.hybris.platform.servicelayer.i18n.I18NService;
import de.hybris.platform.servicelayer.internal.converter.impl.ItemModelConverter;
import de.hybris.platform.servicelayer.internal.model.impl.SourceTransformer;
import de.hybris.platform.servicelayer.model.*;
import de.hybris.platform.servicelayer.model.strategies.SerializationStrategy;
import de.hybris.platform.servicelayer.type.TypeService;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;

import java.lang.reflect.InvocationTargetException;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;

public class EasyTypeItemModelConverter extends ItemModelConverter {

    private TypeService typeService;

    public EasyTypeItemModelConverter(final ModelService modelService, final I18NService i18nService,
                                      final CommonI18NService commonI18NService, final String type,
                                      final Class<? extends AbstractItemModel> modelClass,
                                      final SerializationStrategy serializationStrategy,
                                      final SourceTransformer sourceTransformer,
                                      final SelfHealingService selfHealingService,
                                      final TypeService typeService) {
        super(modelService, i18nService, commonI18NService, type, modelClass, serializationStrategy, sourceTransformer,
                selfHealingService);
        this.typeService = typeService;
    }

    @Override
    public Object getAttributeValue(Object model, String attributeQualifier) {
        if (model instanceof AbstractItemModel) {
            AbstractItemModel itemModel = (AbstractItemModel) model;
            AttributeDescriptorModel attributeDescriptor = typeService.getAttributeDescriptor(itemModel.getItemtype(), attributeQualifier);
            if (StringUtils.equals(EasytypeConstants.EXTENSIONNAME, attributeDescriptor.getExtensionName())) {
                ItemModelInternalContext context = (ItemModelInternalContext) ModelContextUtils.getItemModelContext(itemModel);
                return context.getPropertyValue(attributeQualifier);
            } else {
                return super.getAttributeValue(model, attributeQualifier);
            }
        } else {
            return super.getAttributeValue(model, attributeQualifier);
        }
    }

    @Override
    public Object getLocalizedAttributeValue(Object model, String attributeQualifier, Locale locale) {
        if (model instanceof AbstractItemModel) {
            AbstractItemModel itemModel = (AbstractItemModel) model;
            AttributeDescriptorModel attributeDescriptor = typeService.getAttributeDescriptor(itemModel.getItemtype(), attributeQualifier);
            if (StringUtils.equals(EasytypeConstants.EXTENSIONNAME, attributeDescriptor.getExtensionName())) {
                ItemModelInternalContext context = (ItemModelInternalContext) ModelContextUtils.getItemModelContext(itemModel);
                return context.getLocalizedValue(attributeQualifier, locale);
            } else {
                return super.getLocalizedAttributeValue(model, attributeQualifier, locale);
            }
        } else {
            return super.getLocalizedAttributeValue(model, attributeQualifier, locale);
        }
    }

    @Override
    public void setAttributeValue(Object model, String attributeQualifier, Object value) {
        if (model instanceof AbstractItemModel) {
            AbstractItemModel itemModel = (AbstractItemModel) model;
            AttributeDescriptorModel attributeDescriptor = typeService.getAttributeDescriptor(itemModel.getItemtype(), attributeQualifier);
            if (StringUtils.equals(EasytypeConstants.EXTENSIONNAME, attributeDescriptor.getExtensionName())) {
                ItemModelInternalContext context = (ItemModelInternalContext) ModelContextUtils.getItemModelContext(itemModel);
                if (BooleanUtils.isTrue(attributeDescriptor.getLocalized()) && isCombinedLocalizedValuesMap(value)) {
                    final Map<Object, Object> locValueMap = (Map<Object, Object>) value;

                    for (final Map.Entry<Object, Object> mapEntry : locValueMap.entrySet()) {
                        final Object key = mapEntry.getKey();
                        final Object locValue = mapEntry.getValue();
                        final Locale loc;
                        if (key instanceof Locale) {
                            loc = (Locale) key;
                        } else {
                            loc = getCommonI18NService().getLocaleForLanguage((LanguageModel) key);
                        }
                        context.setLocalizedValue(attributeQualifier, loc, locValue);
                    }
                } else {
                    context.setPropertyValue(attributeQualifier, value);
                }
            } else {
                super.setAttributeValue(model, attributeQualifier, value);
            }
        } else {
            super.setAttributeValue(model, attributeQualifier, value);
        }
    }

    private boolean isCombinedLocalizedValuesMap(final Object value) {
        if (!(value instanceof Map) || ((Map) value).isEmpty()) {
            return false;
        }
        final Map<Object, Object> map = (Map<Object, Object>) value;
        for (final Map.Entry<Object, Object> e : map.entrySet()) {
            final Object key = e.getKey();
            if (!(key instanceof Locale || key instanceof LanguageModel)) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected AbstractItemModel createModelInstance(ItemModelInternalContext ctx) {
        try {
            return super.getModelClass().getDeclaredConstructor(new Class[]{ItemModelContext.class}).newInstance(ctx);
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException |
                 NoSuchMethodException e) {
            return super.createModelInstance(ctx);
        }
    }

    @Override
    protected Collection<TypeAttributeInfo> calculateTypeAttributeInfos(ComposedType ct) {
        Collection<TypeAttributeInfo> typeAttributeInfos =  super.calculateTypeAttributeInfos(ct);
        typeAttributeInfos.stream().filter(info -> EasytypeConstants.EXTENSIONNAME.equals(info.getExtensionName())).forEach(info -> info.setRuntime(true));
        return typeAttributeInfos;
    }
}
