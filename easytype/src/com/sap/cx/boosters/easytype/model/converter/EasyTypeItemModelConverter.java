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
import org.apache.commons.lang3.Strings;

import java.lang.reflect.InvocationTargetException;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public class EasyTypeItemModelConverter extends ItemModelConverter {

    /**
     * Unique identifier for this converter instance.
     * <p>
     * Each {@code EasyTypeItemModelConverter} instance is intentionally assigned a random UUID so that
     * two converter instances created for the same type are never considered equal. This allows safe
     * replacement of a previously registered converter in the {@link de.hybris.platform.servicelayer.internal.converter.ConverterRegistry}
     * (which uses {@code equals} / {@code hashCode} internally) without inadvertently colliding with the
     * old converter object that may still be referenced elsewhere.
     * </p>
     */
    private final UUID uuid = UUID.randomUUID();

    private final TypeService typeService;

    private volatile boolean hasOneToManyRelation;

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
        if (model instanceof AbstractItemModel itemModel) {
            AttributeDescriptorModel attributeDescriptor = typeService.getAttributeDescriptor(itemModel.getItemtype(), attributeQualifier);
            if (Strings.CS.equals(EasytypeConstants.EXTENSIONNAME, attributeDescriptor.getExtensionName())) {
                ItemModelInternalContext context = (ItemModelInternalContext) ModelContextUtils.getItemModelContext(itemModel);
                if (!isDynamic(attributeDescriptor)) {
                    return context.getPropertyValue(attributeQualifier);
                }
                return isLocalized(attributeDescriptor)
                        ? context.getLocalizedDynamicValue(itemModel, attributeQualifier, null)
                        : context.getDynamicValue(itemModel, attributeQualifier);
            } else {
                return super.getAttributeValue(model, attributeQualifier);
            }
        } else {
            return super.getAttributeValue(model, attributeQualifier);
        }
    }

    @Override
    public Object getLocalizedAttributeValue(Object model, String attributeQualifier, Locale locale) {
        if (model instanceof AbstractItemModel itemModel) {
            AttributeDescriptorModel attributeDescriptor = typeService.getAttributeDescriptor(itemModel.getItemtype(), attributeQualifier);
            if (Strings.CS.equals(EasytypeConstants.EXTENSIONNAME, attributeDescriptor.getExtensionName())) {
                ItemModelInternalContext context = (ItemModelInternalContext) ModelContextUtils.getItemModelContext(itemModel);
                return isDynamic(attributeDescriptor)
                        ? context.getLocalizedDynamicValue(itemModel, attributeQualifier, locale)
                        : context.getLocalizedValue(attributeQualifier, locale);
            } else {
                return super.getLocalizedAttributeValue(model, attributeQualifier, locale);
            }
        } else {
            return super.getLocalizedAttributeValue(model, attributeQualifier, locale);
        }
    }

    @Override
    public void setAttributeValue(Object model, String attributeQualifier, Object value) {
        if (model instanceof AbstractItemModel itemModel) {
            AttributeDescriptorModel attributeDescriptor = typeService.getAttributeDescriptor(itemModel.getItemtype(), attributeQualifier);
            if (Strings.CS.equals(EasytypeConstants.EXTENSIONNAME, attributeDescriptor.getExtensionName())) {
                ItemModelInternalContext context = (ItemModelInternalContext) ModelContextUtils.getItemModelContext(itemModel);
                if (isLocalized(attributeDescriptor) && isCombinedLocalizedValues(value)) {
                    setLocalizedAttributeToContext(itemModel, attributeDescriptor, context, (Map<?, ?>) value);
                } else if (isDynamic(attributeDescriptor)) {
                    if (isLocalized(attributeDescriptor)) {
                        context.setLocalizedDynamicValue(itemModel, attributeQualifier, null, value);
                    } else {
                        context.setDynamicValue(itemModel, attributeQualifier, value);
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

    /** A dynamic attribute has no column, only its handler can read and write it. */
    private static boolean isDynamic(final AttributeDescriptorModel attributeDescriptor) {
        return StringUtils.isNotBlank(attributeDescriptor.getAttributeHandler());
    }

    private static boolean isLocalized(final AttributeDescriptorModel attributeDescriptor) {
        return BooleanUtils.isTrue(attributeDescriptor.getLocalized());
    }

    private void setLocalizedAttributeToContext(AbstractItemModel itemModel, AttributeDescriptorModel attributeDescriptor,
                                                ItemModelInternalContext context, Map<?, ?> locValueMap) {
        final String attributeQualifier = attributeDescriptor.getQualifier();
        for (final Map.Entry<?, ?> mapEntry : locValueMap.entrySet()) {
            final Object key = mapEntry.getKey();
            final Object locValue = mapEntry.getValue();
            final Locale locale = key instanceof Locale loc ? loc : getCommonI18NService().getLocaleForLanguage((LanguageModel) key);
            if (isDynamic(attributeDescriptor)) {
                context.setLocalizedDynamicValue(itemModel, attributeQualifier, locale, locValue);
            } else {
                context.setLocalizedValue(attributeQualifier, locale, locValue);
            }
        }
    }

    private boolean isCombinedLocalizedValues(final Object value) {
        if (!(value instanceof Map<?,?> map) || map.isEmpty()) {
            return false;
        }
        for (final Map.Entry<?, ?> e : map.entrySet()) {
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
            return super.getModelClass().getDeclaredConstructor(ItemModelContext.class).newInstance(ctx);
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException |
                 NoSuchMethodException e) {
            return super.createModelInstance(ctx);
        }
    }

    @Override
    protected Collection<TypeAttributeInfo> calculateTypeAttributeInfos(ComposedType ct) {
        Collection<TypeAttributeInfo> typeAttributeInfos =  super.calculateTypeAttributeInfos(ct);
        typeAttributeInfos.stream().filter(info -> EasytypeConstants.EXTENSIONNAME.equals(info.getExtensionName())).forEach(info -> info.setRuntime(true));
        hasOneToManyRelation = EasyRelationItemModelConverter.hasOneToManyRelation(typeAttributeInfos);
        return typeAttributeInfos;
    }

    @Override
    public boolean isConfiguredForLegacyPersistence() {
        // First, because it reads the attributes
        return super.isConfiguredForLegacyPersistence() || hasOneToManyRelation;
    }

    @Override
    public boolean equals(final Object o)
    {
        if (this == o)
        {
            return true;
        }
        if (o == null)
        {
            return false;
        }
        if (getClass() != o.getClass())
        {
            return false;
        }

        final EasyTypeItemModelConverter that = (EasyTypeItemModelConverter) o;

        return uuid.equals(that.uuid);
    }

    @Override
    public int hashCode()
    {
        return uuid.hashCode();
    }
}
