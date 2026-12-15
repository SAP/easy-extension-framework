package com.sap.cx.boosters.easy.core.attribute.handler;

import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.apache.commons.collections4.CollectionUtils;

import java.util.Collection;
import java.util.Collections;

public class EasyEventApplicableTasksHandler implements DynamicAttributeHandler<Collection<String>, EasyLocalEventModel> {

    @Override
    public Collection<String> get(final EasyLocalEventModel model) {
        final Collection<EasyExtensionTaskModel> tasks = model.getTasks();
        if (CollectionUtils.isEmpty(tasks)) {
            return Collections.emptyList();
        } else {
            return tasks.stream().map(EasyExtensionTaskModel::getType).map(EasyExtensionTaskType::getCode).toList();
        }
    }

    @Override
    public void set(final EasyLocalEventModel model, final Collection<String> tasks) {
        throw new UnsupportedOperationException("Read only attribute is not allowed to edit.");
    }
}
