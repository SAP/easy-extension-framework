/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 *
 */
package com.sap.cx.boosters.easyrest.util.impex;

import com.sap.cx.boosters.easyrest.model.EasyRestGroupModel;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.platform.core.model.security.PrincipalModel;

import java.util.Collection;
import java.util.stream.Collectors;

public class EasyRestImpexGenerator {

    private static final String SEPARATOR = "; ";
    private static final String NEWLINE ="\n";
    private static final String DOUBLE_QUOTES = "\"";
    private static final String HEADER_EASYRESTGROUP = "INSERT_UPDATE EasyRestGroup ; Name[unique=true] ; allowedAuthorities(uid) ;\n";
    private static final String HEADER_EASYREST = "INSERT_UPDATE EasyRest; Name[unique = true]; Path; SSL; CSRF; Method(code); Format(code); ContentType(code); AuthenticationMethod(code); Secret; SpringBean; Script; CacheControl(code); CacheControlMaxAge; CacheControlConfiguration; SwaggerSummary; SwaggerParameters; SwaggerRequestBody; SwaggerResponses ;\n";
    private StringBuilder impexContent;

    public EasyRestImpexGenerator() {
        impexContent = new StringBuilder();
    }

    public String generateImpex(final Collection<EasyRestGroupModel> easyRestGroups) {
        impexContent.append(HEADER_EASYRESTGROUP);
        for (EasyRestGroupModel easyRestGroup : easyRestGroups) {
            impexContent.append(SEPARATOR).append(easyRestGroup.getName()).append(SEPARATOR);
            if(easyRestGroup.getAllowedAuthorities() != null)
            {
                impexContent.append(easyRestGroup.getAllowedAuthorities()
                      .stream().map(PrincipalModel::getUid).collect(Collectors.joining(","))).append(SEPARATOR);
            }
            impexContent.append(NEWLINE);
        }
        impexContent.append(NEWLINE).append(NEWLINE).append(NEWLINE);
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
                impexContent.append(sanitize(easyRest.getScript())).append(SEPARATOR);
                impexContent.append(easyRest.getCacheControl() != null ? easyRest.getCacheControl().getCode() : "").append(SEPARATOR);
                impexContent.append(easyRest.getCacheControlMaxAge()).append(SEPARATOR);
                impexContent.append(easyRest.getCacheControlConfiguration()).append(SEPARATOR);
                impexContent.append(easyRest.getCacheTTL()).append(SEPARATOR);
                impexContent.append(easyRest.getSwaggerSummary()).append(SEPARATOR);
                impexContent.append(sanitize(easyRest.getSwaggerParameters())).append(SEPARATOR);
                impexContent.append(sanitize(easyRest.getSwaggerRequestBody())).append(SEPARATOR);
                impexContent.append(sanitize(easyRest.getSwaggerResponses())).append(NEWLINE);
            }
        }

        return impexContent.toString();
    }

    private String sanitize(final String text) {
        String sanitizedText = text;

        if(text != null && (text.contains(NEWLINE) || text.contains(DOUBLE_QUOTES))) {
            sanitizedText = text.replace(DOUBLE_QUOTES, "\"\"");
            sanitizedText = DOUBLE_QUOTES + sanitizedText + DOUBLE_QUOTES;
        }

        return sanitizedText;
    }
}
