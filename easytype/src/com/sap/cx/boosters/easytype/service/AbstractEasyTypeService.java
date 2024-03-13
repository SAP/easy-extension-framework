package com.sap.cx.boosters.easytype.service;

import com.sap.cx.boosters.easytype.persistence.data.AbstractBaseEasyType;
import com.sap.cx.boosters.easytype.persistence.data.AbstractEasyType;
import com.sap.cx.boosters.easytype.persistence.data.AbstractPersistentEasyType;
import com.sap.cx.boosters.easytype.persistence.data.LocalizedConfig;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import de.hybris.platform.core.model.type.TypeManagerManagedModel;
import de.hybris.platform.core.model.type.TypeModel;
import de.hybris.platform.servicelayer.i18n.CommonI18NService;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.type.TypeService;
import org.apache.commons.collections4.CollectionUtils;

import java.util.Set;

public abstract class AbstractEasyTypeService<T extends AbstractEasyType, M extends TypeModel> implements EasyTypeService<T, M> {

    protected ModelService modelService;

    protected TypeService typeService;

    protected CommonI18NService commonI18NService;

    protected EasyTypesRegistry easyTypesRegistry;

    protected void updateNameAndDescription(T type, M model, String defaultName) {
        if (CollectionUtils.isEmpty(type.getName())) {
            model.setName(defaultName);
        } else {
            type.getName().forEach(it -> model.setName(it.getValue(), commonI18NService.getLocaleForIsoCode(it.getLang())));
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
     * Sets composedTypeCode service.
     *
     * @param typeService the composedTypeCode service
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

    /**
     * Sets easy types registry.
     *
     * @param easyTypesRegistry the easy types registry
     */
    public void setEasyTypesRegistry(EasyTypesRegistry easyTypesRegistry) {
        this.easyTypesRegistry = easyTypesRegistry;
    }

}
