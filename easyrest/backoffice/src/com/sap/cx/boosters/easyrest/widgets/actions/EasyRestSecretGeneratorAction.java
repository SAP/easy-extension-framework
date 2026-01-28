/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 *
 */
package com.sap.cx.boosters.easyrest.widgets.actions;

import com.hybris.cockpitng.actions.ActionContext;
import com.hybris.cockpitng.actions.ActionResult;
import com.hybris.cockpitng.actions.CockpitAction;
import com.hybris.cockpitng.engine.impl.AbstractComponentWidgetAdapterAware;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.platform.servicelayer.model.ModelService;
import org.apache.commons.text.RandomStringGenerator;

import jakarta.annotation.Resource;

public class EasyRestSecretGeneratorAction extends AbstractComponentWidgetAdapterAware implements CockpitAction<EasyRestModel, Object> {
    @Resource
    private ModelService modelService;

    @Override
    public ActionResult<Object> perform(final ActionContext<EasyRestModel> actionContext) {
        final EasyRestModel easyRest = actionContext.getData();
        RandomStringGenerator generator = new RandomStringGenerator.Builder()
                .withinRange('0', 'z')
                .filteredBy(Character::isLetterOrDigit)
                .get();
        easyRest.setSecret(generator.generate(30));
        easyRest.setSsl(true);
        modelService.save(easyRest);

        this.sendOutput("objectSaved", easyRest);

        return new ActionResult<>(ActionResult.SUCCESS);
    }
}
