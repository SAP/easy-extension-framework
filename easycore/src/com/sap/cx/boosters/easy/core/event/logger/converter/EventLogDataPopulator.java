package com.sap.cx.boosters.easy.core.event.logger.converter;

import com.sap.cx.boosters.easy.core.event.log.EasyEventLogData;
import com.sap.cx.boosters.easy.core.event.log.EasyLocalEventLogData;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.converters.Populator;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;
import org.apache.commons.lang3.time.DateFormatUtils;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.TimeZone;

public class EventLogDataPopulator implements Populator<EasyEventModel, EasyEventLogData> {
    @Override
    public void populate(EasyEventModel source, EasyEventLogData target) throws ConversionException {
        target.setEventId(source.getCode());
        target.setType(source.getType().getCode());
        target.setUserId(source.getUser().getUid());
        target.setStatus(source.getStatus().getCode());
        target.setStartedAt(DateFormatUtils.format(source.getStart(), "DD-MM-yyyy HH:mm:ss 'Z'", TimeZone.getDefault()));
        target.setFinishedAt(DateFormatUtils.format(source.getEnd(), "DD-MM-yyyy HH:mm:ss 'Z'", TimeZone.getDefault()));
        populateClusterEventLogData(source, target);
    }

    private void populateClusterEventLogData(EasyEventModel source, EasyEventLogData target) {
        Collection<EasyLocalEventModel> localEvents = source.getLocalEvents();
        if (!CollectionUtils.isEmpty(localEvents)) {
            List<EasyLocalEventLogData> localEventLogs = target.getClusterLogData();
            if (CollectionUtils.isEmpty(localEventLogs)) {
                localEventLogs = new ArrayList<>();
                target.setClusterLogData(localEventLogs);
            }
            for (EasyLocalEventModel event : localEvents) {
                localEventLogs.add(populateLogEvent(event));
            }

        }
    }

    private EasyLocalEventLogData populateLogEvent(EasyLocalEventModel event) {
        EasyLocalEventLogData data = new EasyLocalEventLogData();
        data.setLocalEventId(event.getCode());
        data.setNodeId(event.getNodeId());
        data.setStartedAt(DateFormatUtils.format(event.getStart(), "DD-MM-yyyy HH:mm:ss 'Z'", TimeZone.getDefault()));
        data.setFinishedAt(DateFormatUtils.format(event.getEnd(), "DD-MM-yyyy HH:mm:ss 'Z'", TimeZone.getDefault()));
        data.setStatus(event.getStatus().getCode());
        data.setLogs(event.getLogs());
        return data;
    }

}
