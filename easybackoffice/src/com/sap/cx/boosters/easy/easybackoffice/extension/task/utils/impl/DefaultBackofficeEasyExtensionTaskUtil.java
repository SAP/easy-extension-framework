package com.sap.cx.boosters.easy.easybackoffice.extension.task.utils.impl;

import com.hybris.backoffice.constants.BackofficeConstants;
import com.sap.cx.boosters.easy.easybackoffice.extension.task.utils.BackofficeEasyExtensionTaskUtil;
import de.hybris.platform.hac.facade.HacExtensionsFacade;
import org.apache.commons.lang3.Strings;

public class DefaultBackofficeEasyExtensionTaskUtil implements BackofficeEasyExtensionTaskUtil {

    private final HacExtensionsFacade hacExtensionsFacade;

    public DefaultBackofficeEasyExtensionTaskUtil(HacExtensionsFacade hacExtensionsFacade) {
        this.hacExtensionsFacade = hacExtensionsFacade;
    }

    @Override
    public boolean isBackofficeContextAvailable() {
        return hacExtensionsFacade.getTenantSpecificExtensions().stream()
                .filter(extension -> extension.getName().equals(BackofficeConstants.EXTENSIONNAME))
                .noneMatch(extension -> Strings.CI.equals("<disabled>", hacExtensionsFacade.getWebrootForExtension(extension)));
    }

}
