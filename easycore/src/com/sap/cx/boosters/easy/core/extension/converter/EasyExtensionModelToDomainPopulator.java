/*
 * Copyright (c) 2023 SAP SE or an SAP affiliate company. All rights reserved.
 */
package com.sap.cx.boosters.easy.core.extension.converter;

import com.sap.cx.boosters.easy.core.data.EasyExtension;
import com.sap.cx.boosters.easy.core.model.EasyExtensionModel;
import de.hybris.platform.converters.Populator;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;
import de.hybris.platform.servicelayer.util.ServicesUtil;
import org.apache.commons.lang3.BooleanUtils;

import java.util.ArrayList;
import java.util.Collections;


/**
 * This implementation class populates the attributed of {@link EasyExtension} domain from {@link EasyExtensionModel}
 */
public class EasyExtensionModelToDomainPopulator implements Populator<EasyExtensionModel, EasyExtension> {

    @Override
    public void populate(final EasyExtensionModel source, final EasyExtension prototype) throws ConversionException {
        ServicesUtil.validateParameterNotNullStandardMessage("source", source);
        prototype.withId(source.getId()).withAvailableVersion(source.getAvailableVersion())
                .withInstalledVersion(source.getInstalledVersion()).withName(source.getName())
                .withThumbnail(source.getIcon()).withDescription(source.getDescription())
                .withInstalled(BooleanUtils.isTrue(source.getInstalled()))
                .withGroovyMainPath(source.getGroovyMainPath()).withGroovyTestPath(source.getGroovyTestPath())
                .withInit(source.getInit()).withPath(source.getPath()).withRepoCode(source.getRepository().getCode())
                .withOrphaned(BooleanUtils.isTrue(source.getOrphaned())).withDocumentation(source.getDocumentation())
                .withVendor(source.getVendor());
        populateRequiredEasyExtensions(source, prototype);
        populateRequiredCommerceExtensions(source, prototype);
        populateTags(source, prototype);
        populateAuthors(source, prototype);
        setIcon(prototype);
    }

    private void populateAuthors(EasyExtensionModel source, EasyExtension prototype) {
        if(null== source.getAuthors()){
            prototype.withAuthors(Collections.emptyList());
        }else{
            prototype.withAuthors(new ArrayList<>(source.getAuthors()));
        }
    }

    private void populateTags(EasyExtensionModel source, EasyExtension prototype) {
        if(null== source.getTags()){
            prototype.withTags(Collections.emptyList());
        }else{
            prototype.withTags(new ArrayList<>(source.getTags()));
        }
    }

    private void populateRequiredCommerceExtensions(EasyExtensionModel source, EasyExtension prototype) {
        if(null== source.getRequiredCommerceExtensions()){
            prototype.withRequiresCommerceExtensions(Collections.emptyList());
        }else{
            prototype.withRequiresCommerceExtensions(new ArrayList<>(source.getRequiredCommerceExtensions()));
        }
    }

    private void populateRequiredEasyExtensions(EasyExtensionModel source, EasyExtension prototype) {
        if(null== source.getRequiredEasyExtensions()){
            prototype.withRequiresEasyExtensions(Collections.emptyList());
        }else{
            prototype.withRequiresEasyExtensions(new ArrayList<>(source.getRequiredEasyExtensions()));
        }
    }

    /**
     *
     * @deprecated (since easy version 0.2, Replaced with thumbnail and kept for backward compatibility, Use thumbnail instead)
     */
    @Deprecated(forRemoval = true, since = "0.2")
    private void setIcon(EasyExtension prototype) {
        prototype.withIcon(prototype.getThumbnail());
    }

}
