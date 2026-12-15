package com.sap.cx.boosters.easy.core.extension.task.converter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.log.EasyTaskLogData;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import de.hybris.platform.converters.Populator;
import de.hybris.platform.servicelayer.dto.converter.ConversionException;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.time.FastDateFormat;

import java.util.Date;
import java.util.LinkedList;

public class EasyExtensionTaskLogDataPopulator implements Populator<EasyExtensionTaskModel, EasyTaskLogData> {

    private static final FastDateFormat DATE_FORMAT = FastDateFormat.getInstance("yyyy-MM-dd'T'HH:mm:ss.SSSZZ");

    /**
     * populates the task logs data from the easy extension task
     *
     * @param source the easy extension task
     * @param target the task log data
     */
    @Override
    public void populate(final EasyExtensionTaskModel source, final EasyTaskLogData target) throws ConversionException {
        final EasyExtensionTaskType sourceType = source.getType();
        if (null == sourceType) {
            target.setStatus("UNKNOWN");
        } else {
            target.setStatus(sourceType.getCode());
        }
        final EasyEventStatusType sourceStatus = source.getStatus();
        if (null == sourceStatus) {
            target.setStatus("CREATED");
        } else {
            target.setStatus(sourceStatus.getCode());
        }
        final Date startTime = source.getStartTime();
        if (null != startTime) {
            target.setStartedAt(DATE_FORMAT.format(startTime));
        }
        final Date endTime = source.getEndTime();
        if (null != endTime) {
            target.setFinishedAt(DATE_FORMAT.format(endTime));
            assert startTime != null;
            target.setDuration(String.format("%s ms", Math.abs(endTime.getTime() - startTime.getTime())));
        }

        if (StringUtils.isNotEmpty(source.getLogs())) {
            try {
                final ObjectMapper mapper = new ObjectMapper();
                target.setLogs(new ObjectMapper().readValue(source.getLogs(), mapper.getTypeFactory().constructParametricType(LinkedList.class, String.class)));
            } catch (JsonProcessingException exception) {
                throw new ConversionException("Failed to process logs json.", exception);
            }
        }
    }
}
