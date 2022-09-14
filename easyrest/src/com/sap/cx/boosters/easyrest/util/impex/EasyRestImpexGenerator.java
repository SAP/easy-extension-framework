/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 *
 */
package com.sap.cx.boosters.easyrest.util.impex;

import com.sap.cx.boosters.easyrest.model.EasyRestGroupModel;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.platform.core.model.security.PrincipalModel;
import org.apache.commons.lang3.StringUtils;

import java.util.Collection;
import java.util.stream.Collectors;

public class EasyRestImpexGenerator {

    private static final String SEPARATOR = "; ";
    private static final String NEWLINE ="\n";
    private static final String DOUBLE_QUOTES = "\"";
    private static final String HEADER_EASYRESTGROUP = "INSERT_UPDATE EasyRestGroup ; Name[unique=true] ; allowedAuthorities(uid) ;\n";
    private static final String HEADER_EASYREST = "INSERT_UPDATE EasyRest; Name[unique = true]; Path; SSL; CSRF; Method(code); Format(code); ContentType(code); AuthenticationMethod(code); Secret; SpringBean; Script; CacheControl(code); CacheControlMaxAge; CacheControlConfiguration; CacheTTL; SwaggerSummary; SwaggerParameters; SwaggerRequestBody; SwaggerResponses ;\n";
    private static final String HEADER_EASYRESTREL = "UPDATE EasyRest ; Name[unique=true] ; easyRestGroup(Name) ;\n";

    public static String generateImpex(final Collection<Object> data) {
        final Collection<EasyRestGroupModel> easyRestGroups = extractData(data, EasyRestGroupModel.class);
        final Collection<EasyRestModel> easyRests = extractData(data, EasyRestModel.class);
        easyRests.addAll(fetchEasyRests(easyRestGroups));

        final StringBuilder impexContent = new StringBuilder();
        impexContent.append(generateEasyRestGroupImpex(easyRestGroups));
        impexContent.append(generateEasyRestImpex(easyRests));
        if(!easyRestGroups.isEmpty() && !easyRests.isEmpty()) {
            impexContent.append(generateEasyRestRelImpex(easyRests));
        }

        return impexContent.toString();
    }

    private EasyRestImpexGenerator() {}

    private static <T> Collection<T> extractData(final Collection<Object> data, final Class<T> clazz) {
        return data.stream().filter(object -> object.getClass() == clazz).map(object -> (T) object).collect(Collectors.toSet());
    }

    private static Collection<EasyRestModel> fetchEasyRests(final Collection<EasyRestGroupModel> easyRestGroups) {
        return easyRestGroups.stream().map(EasyRestGroupModel::getEasyRestServices)
              .flatMap(Collection::stream).collect(Collectors.toSet());
    }

    private static String generateEasyRestGroupImpex(final Collection<EasyRestGroupModel> easyRestGroups) {
        if(easyRestGroups.isEmpty()) {
            return StringUtils.EMPTY;
        }

        final StringBuilder impexContent = new StringBuilder();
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

        return impexContent.toString();
    }

    private static String generateEasyRestImpex(final Collection<EasyRestModel> easyRests) {
        if(easyRests.isEmpty()) {
            return StringUtils.EMPTY;
        }

        final StringBuilder impexContent = new StringBuilder();
        impexContent.append(HEADER_EASYREST);
        for(EasyRestModel easyRest: easyRests) {
            impexContent.append(SEPARATOR).append(easyRest.getName()).append(SEPARATOR);
            impexContent.append(sanitize(easyRest.getPath())).append(SEPARATOR);
            impexContent.append(easyRest.isSSL()).append(SEPARATOR);
            impexContent.append(easyRest.isCSRF()).append(SEPARATOR);
            impexContent.append(easyRest.getMethod() != null ?
                  sanitize(easyRest.getMethod().getCode()) : StringUtils.EMPTY).append(SEPARATOR);
            impexContent.append(easyRest.getFormat() != null ?
                  sanitize(easyRest.getFormat().getCode()) : StringUtils.EMPTY).append(SEPARATOR);
            impexContent.append(easyRest.getContentType() != null ?
                  sanitize(easyRest.getContentType().getCode()) : StringUtils.EMPTY).append(SEPARATOR);
            impexContent.append(easyRest.getAuthenticationMethod() != null ?
                  sanitize(easyRest.getAuthenticationMethod().getCode()) : StringUtils.EMPTY).append(SEPARATOR);
            impexContent.append(sanitize(easyRest.getSecret())).append(SEPARATOR);
            impexContent.append(sanitize(easyRest.getSpringBean())).append(SEPARATOR);
            impexContent.append(sanitize(easyRest.getScript())).append(SEPARATOR);
            impexContent.append(easyRest.getCacheControl() != null
                  ? sanitize(easyRest.getCacheControl().getCode()) : StringUtils.EMPTY).append(SEPARATOR);
            impexContent.append(easyRest.getCacheControlMaxAge() != null
                  ? easyRest.getCacheControlMaxAge() : StringUtils.EMPTY).append(SEPARATOR);
            impexContent.append(sanitize(easyRest.getCacheControlConfiguration())).append(SEPARATOR);
            impexContent.append(easyRest.getCacheTTL() != null ? easyRest.getCacheTTL() : StringUtils.EMPTY).append(SEPARATOR);
            impexContent.append(sanitize(easyRest.getSwaggerSummary())).append(SEPARATOR);
            impexContent.append(sanitize(easyRest.getSwaggerParameters())).append(SEPARATOR);
            impexContent.append(sanitize(easyRest.getSwaggerRequestBody())).append(SEPARATOR);
            impexContent.append(sanitize(easyRest.getSwaggerResponses())).append(SEPARATOR).append(NEWLINE);
        }
        impexContent.append(NEWLINE).append(NEWLINE).append(NEWLINE);

        return impexContent.toString();
    }

    private static String generateEasyRestRelImpex(final Collection<EasyRestModel> easyRests) {
        final StringBuilder impexContent = new StringBuilder();
        impexContent.append(HEADER_EASYRESTREL);
        for(EasyRestModel easyRest: easyRests) {
            impexContent.append(SEPARATOR).append(easyRest.getName()).append(SEPARATOR);
            impexContent.append(easyRest.getEasyRestGroup().getName()).append(SEPARATOR).append(NEWLINE);
        }
        impexContent.append(NEWLINE);

        return impexContent.toString();
    }

    private static String sanitize(final String text) {
        String sanitizedText;
        if(text != null) {
            sanitizedText = text;
        } else {
            sanitizedText = StringUtils.EMPTY;
        }

        if((sanitizedText.contains(NEWLINE) || sanitizedText.contains(DOUBLE_QUOTES))) {
            sanitizedText = text.replace(DOUBLE_QUOTES, "\"\"");
            sanitizedText = DOUBLE_QUOTES + sanitizedText + DOUBLE_QUOTES;
        }

        return sanitizedText;
    }
}
