/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 *
 */
package com.sap.cx.boosters.easyrest.util.impex;

import com.sap.cx.boosters.easyrest.model.EasyRestGroupModel;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;

import java.util.Collection;

public class EasyRestImpexGenerator {

    private static String SEPARATOR = "; ";
    private static String HEADER_EASYREST = "INSERT_UPDATE EasyRest; Name[unique = true]; Path; SSL; CSRF; Method(code); Format(code); ContentType(code); AuthenticationMethod(code); Secret; SpringBean; Script; CacheControl(code); CacheControlMaxAge; CacheControlConfiguration; SwaggerSummary; SwaggerParameters; SwaggerRequestBody; SwaggerResponses;\n";
    private StringBuilder impexContent;

    public EasyRestImpexGenerator() {
        impexContent = new StringBuilder();
    }

    public String generateImpex(final Collection<EasyRestGroupModel> easyRestGroups) {
        impexContent.append(HEADER_EASYREST);

        for (EasyRestGroupModel easyRestGroup : easyRestGroups) {
            for(EasyRestModel easyRest: easyRestGroup.getEasyRestServices()) {
                impexContent.append(SEPARATOR).append(easyRest.getName()).append(SEPARATOR);
                impexContent.append(easyRest.getPath()).append(SEPARATOR);
                impexContent.append(easyRest.isSSL()).append(SEPARATOR);
                impexContent.append(easyRest.isCSRF()).append(SEPARATOR);
                impexContent.append(easyRest.getMethod() != null ? easyRest.getMethod().getCode() : "").append(SEPARATOR);
                impexContent.append(easyRest.getMethod() != null ? easyRest.getFormat().getCode() : "").append(SEPARATOR);
                impexContent.append(easyRest.getFormatText()).append(SEPARATOR);
                impexContent.append(easyRest.getContentType() != null ? easyRest.getContentType().getCode() : "").append(SEPARATOR);
                impexContent.append(easyRest.getAuthenticationMethod() != null ? easyRest.getAuthenticationMethod().getCode() : "").append(SEPARATOR);
                impexContent.append(easyRest.getSecret()).append(SEPARATOR);
                impexContent.append(easyRest.getSpringBean()).append(SEPARATOR);
                impexContent.append(easyRest.getScript()).append(SEPARATOR);
                impexContent.append(easyRest.getCacheControl() != null ? easyRest.getCacheControl().getCode() : "").append(SEPARATOR);
                impexContent.append(easyRest.getCacheControlMaxAge()).append(SEPARATOR);
                impexContent.append(easyRest.getCacheControlConfiguration()).append(SEPARATOR);
                impexContent.append(easyRest.getCacheTTL()).append(SEPARATOR);
                impexContent.append(easyRest.getSwaggerSummary()).append(SEPARATOR);
                impexContent.append(easyRest.getSwaggerParameters()).append(SEPARATOR);
                impexContent.append(easyRest.getSwaggerRequestBody()).append(SEPARATOR);
                impexContent.append(easyRest.getSwaggerResponses()).append("\n");
            }
        }

        return impexContent.toString();
    }
}
