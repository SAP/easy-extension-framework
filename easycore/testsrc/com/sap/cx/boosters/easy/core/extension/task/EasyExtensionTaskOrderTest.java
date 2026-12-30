package com.sap.cx.boosters.easy.core.extension.task;

import com.sap.cx.boosters.easy.core.enums.EasyExtensionTaskType;
import com.sap.cx.boosters.easy.core.event.service.EasyLocalEventService;
import com.sap.cx.boosters.easy.core.model.EasyExtensionTaskModel;
import com.sap.cx.boosters.easy.core.model.EasyLocalEventModel;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.servicelayer.ServicelayerJUnit5BaseTest;
import de.hybris.platform.servicelayer.impex.ImportService;
import de.hybris.platform.servicelayer.impex.impl.ClasspathImpExResource;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.testframework.Transactional;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@IntegrationTest
@Transactional
@DisplayName("Order of the tasks of an event")
class EasyExtensionTaskOrderTest extends ServicelayerJUnit5BaseTest {

    private static final String IMPEX = "/easycore/test/extension/task/processors/install/versionupdate/easyextensionversionupdatetaskprocessortest.impex";

    private static final List<EasyExtensionTaskType> TYPES = List.of(EasyExtensionTaskType.LOADPROPERTIES, EasyExtensionTaskType.LOADBEANS,
            EasyExtensionTaskType.IMPEXIMPORT, EasyExtensionTaskType.INITSCRIPT, EasyExtensionTaskType.VERSIONUPDATE);

    @Resource
    private EasyLocalEventService easyLocalEventService;

    @Resource
    private ModelService modelService;

    @Resource
    private ImportService importService;

    private EasyLocalEventModel event;

    @BeforeEach
    void setUp() throws Exception {
        importService.importData(new ClasspathImpExResource(IMPEX, "utf-8"));
        event = easyLocalEventService.getEventForCode("T00001-0");
        modelService.removeAll(event.getTasks());
        modelService.refresh(event);
    }

    @Test
    @DisplayName("the tasks stay in the order in which they were created, whatever their creation time says")
    void theCreationTimeDoesNotDecide() {
        // Tasks from the same millisecond came in any order. A clock that goes back shows the same defect, but each time
        final long now = System.currentTimeMillis();
        for (int index = 0; index < TYPES.size(); index++) {
            final EasyExtensionTaskModel task = modelService.create(EasyExtensionTaskModel.class);
            task.setType(TYPES.get(index));
            task.setLocalEvent(event);
            task.setCreationtime(new Date(now - index * 1000L));
            modelService.save(task);
        }
        modelService.refresh(event);

        assertEquals(TYPES, event.getTasks().stream().map(EasyExtensionTaskModel::getType).toList());
    }

    @Test
    @DisplayName("the tasks of a list that is saved with the event stay in the order of the list")
    void theOrderOfTheListIsKept() {
        event.setTasks(TYPES.stream().map(type -> {
            final EasyExtensionTaskModel task = modelService.create(EasyExtensionTaskModel.class);
            task.setType(type);
            task.setLocalEvent(event);
            return task;
        }).toList());
        modelService.save(event);
        modelService.refresh(event);

        assertEquals(TYPES, event.getTasks().stream().map(EasyExtensionTaskModel::getType).toList());
    }

}
