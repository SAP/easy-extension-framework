/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.itemtype.impl;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.items.data.ItemType;
import com.sap.cx.boosters.easytype.persistence.data.AttributeType;
import com.sap.cx.boosters.easytype.persistence.data.ModifiersType;
import com.sap.cx.boosters.easytype.service.AbstractEasyTypeService;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.model.type.AttributeDescriptorModel;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.ddlutils.model.Column;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static com.sap.cx.boosters.easytype.constants.EasytypeConstants.GENERIC_ITEM;

/**
 * The type Easy item type service.
 */
public class EasyItemTypeServiceImpl extends AbstractEasyTypeService<ItemType, ComposedTypeModel> {

    private static final Logger LOG = LoggerFactory.getLogger(EasyItemTypeServiceImpl.class);

    private CommonI18NService commonI18NService;

    @Override
    public ComposedTypeModel createOrUpdate(ItemType definition) {

        String itemTypeCode = definition.getCode();
        ComposedTypeModel composedType;
        try {
            composedType = typeService.getComposedTypeForCode(itemTypeCode);
            LOG.info("An Item type with code '{}' already exists, ignoring creation...", itemTypeCode);
        } catch (UnknownIdentifierException exception) {
            LOG.info("No existing Item type found with code '{}', creating new ...", itemTypeCode);
            final ComposedTypeModel itemType = modelService.create(ComposedTypeModel.class);
            itemType.setCode(itemTypeCode);
            if (CollectionUtils.isNotEmpty(definition.getName())) {
                definition.getName().forEach(config -> {
                    itemType.setName(config.getValue(), commonI18NService.getLocaleForIsoCode(config.getLang()));
                    itemType.setDescription(config.getValue(), commonI18NService.getLocaleForIsoCode(config.getLang()));
                });
            }
            itemType.setAutocreate(getModifierValue(definition.getAutocreate(), false));
            itemType.setGenerate(getModifierValue(definition.getGenerate(), false));

            Object superTypeProperty = definition.getSuperType();
            String superTypeCode = GENERIC_ITEM;
            if (null != superTypeProperty) {
                superTypeCode = superTypeProperty.toString();
            }
            itemType.setSuperType(typeService.getComposedTypeForCode(superTypeCode));
            itemType.setSingleton(false);
            itemType.setCatalogItemType(false);
            itemType.setExtensionName(EasytypeConstants.EXTENSIONNAME);

            if (GENERIC_ITEM.equals(superTypeCode)) {
                createDeployment(definition);
            }

            modelService.save(itemType);

            if (GENERIC_ITEM.equals(superTypeCode)) {
                associateTypeCodeAndTable(definition);
            }

            updatePersistenceInfo(definition);
            composedType = itemType;
            LOG.info("Item type '{}'  created...", itemTypeCode);
        }

        LOG.debug("Creating attribute descriptors for item type '{}' ...", itemTypeCode);
        createAttributes(itemTypeCode, definition);
        easyTypePersistenceService.clearComposedType(itemTypeCode);
        LOG.debug("Type Info after creation of attributes: {}", Registry.getPersistenceManager().getPersistenceInfo(itemTypeCode));
        LOG.debug("Non existing attribute descriptors (if any) for type '{}' created ...", itemTypeCode);
        easyTypesRegistry.registerEasyType(itemTypeCode);
        return composedType;
    }

    private void createAttributes(String itemTypeCode, ItemType itemTypeDefinition) {

        Set<AttributeType> attributes = itemTypeDefinition.getAttributes();
        if (null != attributes) {
            List<Column> columns = new ArrayList<>();
            List<Column> localizedColumns = new ArrayList<>();
            attributes.forEach(attributeDefinition -> this.createAttribute(itemTypeCode, attributeDefinition, columns, localizedColumns));
            addColumns(itemTypeCode, columns, localizedColumns);
        }
    }

    private void createAttribute(String itemTypeCode, AttributeType attributeDefinition, List<Column> columns, List<Column> localizedColumns) {

        String qualifier = attributeDefinition.getQualifier();

        try {
            typeService.getAttributeDescriptor(itemTypeCode, qualifier);
            LOG.info("An attribute with qualifier '{}' for item type '{}' already exists, ignoring creation...", qualifier, itemTypeCode);
        } catch (UnknownIdentifierException exception) {
            LOG.debug("No existing attribute with qualifier '{}' for item type '{}' found, creating new...", qualifier, itemTypeCode);
            AttributeDescriptorModel attributeDescriptor = modelService.create(AttributeDescriptorModel.class);
            attributeDescriptor.setQualifier(qualifier);
            attributeDescriptor.setEnclosingType(typeService.getComposedTypeForCode(itemTypeCode));
            attributeDescriptor.setExtensionName(EasytypeConstants.EXTENSIONNAME);
            attributeDescriptor.setAttributeType(typeService.getTypeForCode(attributeDefinition.getType()));
            attributeDefinition.getName().forEach(config -> {
                attributeDescriptor.setName(config.getValue(), commonI18NService.getLocaleForIsoCode(config.getLang()));
                attributeDescriptor.setDescription(config.getValue(), commonI18NService.getLocaleForIsoCode(config.getLang()));
            });
            if ("property".equals(attributeDefinition.getPersistence().getType())) {
                attributeDescriptor.setProperty(true);
                if (null != attributeDefinition.getPersistence().getColumn()) {
                    attributeDescriptor.setDatabaseColumn(attributeDefinition.getPersistence().getColumn());
                }
            } else if ("dynamic".equals(attributeDefinition.getPersistence().getType())) {
                attributeDescriptor.setProperty(false);
                attributeDescriptor.setAttributeHandler(attributeDefinition.getPersistence().getAttributeHandler());
            }


            ModifiersType modifiers = attributeDefinition.getModifiers();
            attributeDescriptor.setUnique(getModifierValue(modifiers.getUnique(), false));
            attributeDescriptor.setInitial(getModifierValue(modifiers.getInitial(), false));
            attributeDescriptor.setOptional(getModifierValue(modifiers.getOptional(), true));
            attributeDescriptor.setWritable(getModifierValue(modifiers.getWrite(), true));
            attributeDescriptor.setPartOf(getModifierValue(modifiers.getPartof(), false));
            attributeDescriptor.setEncrypted(getModifierValue(modifiers.getEncrypted(), false));
            attributeDescriptor.setAutocreate(true);
            attributeDescriptor.setGenerate(true);

            modelService.save(attributeDescriptor);
            if ("property".equals(attributeDefinition.getPersistence().getType())) {
                addColumnForAttribute(attributeDescriptor, columns, localizedColumns);
            }
            LOG.info("Attribute with qualifier '{}' created for item type '{}'...", qualifier, itemTypeCode);
        }

    }

    private boolean getModifierValue(Boolean object, boolean defaultValue) {
        if (null == object) {
            return defaultValue;
        } else {
            return Boolean.parseBoolean(object.toString());
        }
    }

    /**
     * Sets common i 18 n service.
     *
     * @param commonI18NService the common i 18 n service
     */
    public void setCommonI18NService(CommonI18NService commonI18NService) {
        this.commonI18NService = commonI18NService;
    }

}
