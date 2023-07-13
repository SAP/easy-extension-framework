package com.sap.cx.boosters.easy.core.attribute.handler;

import com.sap.cx.boosters.easy.core.enums.EasyEventStatusType;
import com.sap.cx.boosters.easy.core.model.EasyEventModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.platform.cluster.PingBroadcastHandler;
import de.hybris.platform.servicelayer.cluster.ClusterService;
import de.hybris.platform.servicelayer.model.attribute.DynamicAttributeHandler;
import org.apache.commons.collections4.CollectionUtils;

import java.util.Collection;

public class EasyEventStatusAttributeHandler implements DynamicAttributeHandler<EasyEventStatusType, EasyEventModel> {

    private ClusterService clusterService;

    @Override
    public EasyEventStatusType get(EasyEventModel model) {
        Collection<EasyLocalEventModel> localEvents = model.getLocalEvents();
        if (CollectionUtils.isEmpty(localEvents)) {
            return EasyEventStatusType.RUNNING;
        }

        if (clusterService.isClusteringEnabled()) {
            var pingHandler = PingBroadcastHandler.getInstance();
            var nodes = pingHandler.getNodes();
            if (CollectionUtils.size(nodes) != localEvents.size()) {
                return EasyEventStatusType.RUNNING;
            }
        }

        if (localEvents.stream().anyMatch(localEvent -> localEvent.getStatus() == EasyEventStatusType.RUNNING)) {
            return EasyEventStatusType.RUNNING;
        }
        if (localEvents.stream().anyMatch(localEvent -> localEvent.getStatus() == EasyEventStatusType.FAILED)) {
            return EasyEventStatusType.FAILED;
        }
        return EasyEventStatusType.SUCCESS;
    }

    @Override
    public void set(EasyEventModel model, EasyEventStatusType easyEventStatusType) {
        throw new UnsupportedOperationException("Status is a read only attribute");
    }

    public void setClusterService(ClusterService clusterService) {
        this.clusterService = clusterService;
    }
}
