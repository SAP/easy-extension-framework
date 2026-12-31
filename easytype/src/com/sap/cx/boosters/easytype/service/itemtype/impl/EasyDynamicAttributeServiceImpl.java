/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.itemtype.impl;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.persistence.data.EasyTypeDefinition;
import com.sap.cx.boosters.easytype.items.data.ItemType;
import com.sap.cx.boosters.easytype.persistence.EasyTypePersistenceService;
import com.sap.cx.boosters.easytype.persistence.data.AttributeType;
import com.sap.cx.boosters.easytype.service.itemtype.EasyDynamicAttributeService;
import de.hybris.platform.core.model.type.AttributeDescriptorModel;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.type.TypeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The default implementation of {@link EasyDynamicAttributeService}
 */
public class EasyDynamicAttributeServiceImpl implements EasyDynamicAttributeService {

    private static final Logger LOG = LoggerFactory.getLogger(EasyDynamicAttributeServiceImpl.class);

    private TypeService typeService;

    private ModelService modelService;

    private EasyTypePersistenceService easyTypePersistenceService;

    @Override
    public void removeUnused(final EasyTypeDefinition installed, final EasyTypeDefinition next) {
        final Set<String> stillUsed = getDynamicAttributes(next).map(DynamicAttribute::name).collect(Collectors.toSet());
        getDynamicAttributes(installed).filter(attribute -> !stillUsed.contains(attribute.name())).forEach(this::remove);
    }

    private static Stream<DynamicAttribute> getDynamicAttributes(final EasyTypeDefinition definition) {
        if (definition == null || definition.getItemtypes() == null) {
            return Stream.empty();
        }
        return definition.getItemtypes().stream().filter(type -> type.getAttributes() != null).flatMap(EasyDynamicAttributeServiceImpl::getDynamicAttributes);
    }

    private static Stream<DynamicAttribute> getDynamicAttributes(final ItemType type) {
        return type.getAttributes().stream().filter(EasyDynamicAttributeServiceImpl::isDynamic)
                .map(attribute -> new DynamicAttribute(type.getCode(), attribute.getQualifier(), attribute.getPersistence().getAttributeHandler()));
    }

    private static boolean isDynamic(final AttributeType attribute) {
        return attribute.getPersistence() != null && EasytypeConstants.PERSISTENCE_TYPE_DYNAMIC.equals(attribute.getPersistence().getType());
    }

    private void remove(final DynamicAttribute attribute) {
        final AttributeDescriptorModel descriptor;
        try {
            descriptor = typeService.getAttributeDescriptor(attribute.typeCode(), attribute.qualifier());
        } catch (final UnknownIdentifierException exception) {
            LOG.debug("The dynamic attribute '{}.{}' does not exist, another node has removed it.", attribute.typeCode(), attribute.qualifier());
            return;
        }
        // Somebody else can have an attribute with this name, then the one of the extension was never created
        if (!EasytypeConstants.EXTENSIONNAME.equals(descriptor.getExtensionName()) || !Objects.equals(attribute.handler(), descriptor.getAttributeHandler())) {
            LOG.info("The attribute '{}.{}' stays, it does not have the handler '{}' of the extension.", attribute.typeCode(), attribute.qualifier(), attribute.handler());
            return;
        }
        // The sub types lose it too
        modelService.remove(descriptor);
        easyTypePersistenceService.clearComposedType(attribute.typeCode());
        LOG.info("Removed the dynamic attribute '{}.{}' with the handler '{}'.", attribute.typeCode(), attribute.qualifier(), attribute.handler());
    }

    private record DynamicAttribute(String typeCode, String qualifier, String handler) {

        private String name() {
            return "%s.%s".formatted(typeCode, qualifier);
        }
    }

    public void setTypeService(final TypeService typeService) {
        this.typeService = typeService;
    }

    public void setModelService(final ModelService modelService) {
        this.modelService = modelService;
    }

    public void setEasyTypePersistenceService(final EasyTypePersistenceService easyTypePersistenceService) {
        this.easyTypePersistenceService = easyTypePersistenceService;
    }
}
