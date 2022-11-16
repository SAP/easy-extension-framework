/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

import com.sap.cx.boosters.easytype.constants.EasytypeConstants
import de.hybris.platform.core.model.enumeration.EnumerationMetaTypeModel
import de.hybris.platform.core.model.enumeration.EnumerationValueModel
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException

String enumTypeCode = "AuthMethodsEnum";


EnumerationMetaTypeModel enumerationType;
try {
    enumerationType = typeService.getEnumerationTypeForCode(enumTypeCode);
}catch (UnknownIdentifierException exception) {
    enumerationType = modelService.create(EnumerationMetaTypeModel.class);
    enumerationType.setCode(enumTypeCode);

    enumerationType.setName("Authentication Method",commonI18NService.getLocaleForIsoCode("en"));
    enumerationType.setDescription("Authentication Method Enum",commonI18NService.getLocaleForIsoCode("en"));
    enumerationType.setCatalogItemType(false);
    enumerationType.setGenerate(true);
    enumerationType.setAutocreate(true);
    enumerationType.setSingleton(false);
    enumerationType.setExtensionName(EasytypeConstants.EXTENSIONNAME);

    enumerationType.setValueType(typeService.getComposedTypeForCode(EnumerationValueModel._TYPECODE));
    modelService.save(enumerationType);
}

String enumValueCode = "PAN_ONLY";
try {
    EnumerationMetaTypeModel enumValue = typeService.getEnumerationValue(enumTypeCode, enumValueCode);
}catch (UnknownIdentifierException exception) {
    EnumerationValueModel enumValue = modelService.create(enumTypeCode);
    enumValue.setCode(enumValueCode);
    enumValue.setName("PAN Only", commonI18NService.getLocaleForIsoCode("en"));
    enumValue.setExtensionName(EasytypeConstants.EXTENSIONNAME);
    enumValue.setCodeLowerCase(enumValueCode.toLowerCase());
    modelService.save(enumValue);
}

