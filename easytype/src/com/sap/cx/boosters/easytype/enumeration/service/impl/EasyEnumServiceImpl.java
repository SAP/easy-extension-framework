package com.sap.cx.boosters.easytype.enumeration.service.impl;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.enumeration.service.EasyEnumService;
import de.hybris.platform.core.model.enumeration.EnumerationMetaTypeModel;
import de.hybris.platform.core.model.enumeration.EnumerationValueModel;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.type.TypeService;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The type Easy enum service.
 */
public class EasyEnumServiceImpl implements EasyEnumService {

    private static final Logger LOG = LoggerFactory.getLogger(EasyEnumServiceImpl.class);

    private ModelService modelService;

    private TypeService typeService;

    private CommonI18NService commonI18NService;

    @Override
    public void createEnumType(Object object) {
        JSONObject enumType = (JSONObject) object;
        String enumTypeCode = enumType.get(EnumerationMetaTypeModel.CODE).toString();
        try {
            EnumerationMetaTypeModel enumerationType = typeService.getEnumerationTypeForCode(enumTypeCode);
        }catch (UnknownIdentifierException exception) {
            EnumerationMetaTypeModel enumerationType = modelService.create(EnumerationMetaTypeModel.class);
            enumerationType.setCode(enumTypeCode);
            JSONArray names = (JSONArray) enumType.get(EnumerationMetaTypeModel.NAME);
            names.forEach(nameObject -> {
                JSONObject name = (JSONObject) nameObject;
                enumerationType.setName(name.get(EasytypeConstants.VALUE).toString(),
                        commonI18NService.getLocaleForIsoCode(name.get(EasytypeConstants.LANG).toString()));
            });

            enumerationType.setCatalogItemType(false);
            enumerationType.setGenerate(true);
            enumerationType.setAutocreate(true);
            enumerationType.setSingleton(false);
            enumerationType.setExtensionName(EasytypeConstants.EXTENSIONNAME);

            enumerationType.setValueType(typeService.getComposedTypeForCode(EnumerationValueModel._TYPECODE));
            modelService.save(enumerationType);
        }

        // Create enum values for enumeration
        JSONArray enumValues = (JSONArray) enumType.get("values");
        enumValues.forEach(enumValue -> createEnumValue(enumTypeCode, enumValue));
    }

    @Override
    public void createEnumValue(String enumTypeCode, Object object) {
        JSONObject enumValueJSON = (JSONObject) object;
        String enumValueCode = enumValueJSON.get(EnumerationValueModel.CODE).toString();
        try {
            EnumerationValueModel enumerationValue = typeService.getEnumerationValue(enumTypeCode, enumValueCode);
        }catch (UnknownIdentifierException exception) {
            EnumerationValueModel enumerationValue = modelService.create(enumTypeCode);
            enumerationValue.setCode(enumValueCode);
            enumerationValue.setCodeLowerCase(enumValueCode.toLowerCase());
            JSONArray names = (JSONArray) enumValueJSON.get(EnumerationMetaTypeModel.NAME);
            names.forEach(nameObject -> {
                JSONObject name = (JSONObject) nameObject;
                enumerationValue.setName(name.get(EasytypeConstants.VALUE).toString(),
                        commonI18NService.getLocaleForIsoCode(name.get(EasytypeConstants.LANG).toString()));
            });

            enumerationValue.setExtensionName(EasytypeConstants.EXTENSIONNAME);

            modelService.save(enumerationValue);
        }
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
     * Sets type service.
     *
     * @param typeService the type service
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
}
