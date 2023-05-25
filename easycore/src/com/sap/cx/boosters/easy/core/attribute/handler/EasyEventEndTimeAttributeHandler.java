package com.sap.cx.boosters.easy.core.attribute.handler;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.springframework.util.CollectionUtils;

import java.util.Collection;
import java.util.Date;
import java.util.Optional;

public class EasyEventEndTimeAttributeHandler implements DynamicAttributeHandler<Date, EasyEventModel> {
    @Override
    public Date get(EasyEventModel model) {
        Collection<EasyLocalEventModel> localEvents = model.getLocalEvents();
        if (!CollectionUtils.isEmpty(localEvents) && model.getStatus() != EasyEventStatusType.RUNNING) {
            Optional<EasyLocalEventModel> lastLocalEventOptional = localEvents.stream().max((event1, event2) -> {
                if (event1.getEnd() == null || event2.getEnd() == null)
                    return 0;
                return event1.getEnd().compareTo(event2.getEnd());
            });

            if (lastLocalEventOptional.isPresent()) {
                return lastLocalEventOptional.get().getEnd();
            }
        }
        return null;
    }

    @Override
    public void set(EasyEventModel model, Date endTime) {
        throw new UnsupportedOperationException("End time is a read only attribute");
    }
}
