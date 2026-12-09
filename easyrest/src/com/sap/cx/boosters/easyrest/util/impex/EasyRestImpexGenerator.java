/*
 * Copyright (c) 2022 SAP SE or an SAP affiliate company. All rights reserved.
 *
 */
package com.sap.cx.boosters.easyrest.util.impex;

import com.sap.cx.boosters.easyrest.model.EasyRestGroupModel;
import com.sap.cx.boosters.easyrest.model.EasyRestModel;
import de.hybris.platform.core.HybrisEnumValue;
import de.hybris.platform.core.model.security.PrincipalModel;
import org.apache.commons.lang3.StringUtils;

import java.util.Collection;
import java.util.Objects;
import java.util.stream.Collectors;

public final class EasyRestImpexGenerator {

    private static final String SEPARATOR = "; ";
    private static final String NEWLINE = "\n";
    private static final String DOUBLE_QUOTES = "\"";
    private static final String HEADER_EASY_REST_GROUP = "INSERT_UPDATE EasyRestGroup; Name[unique=true]; allowedAuthorities(uid);\n";
    private static final String HEADER_EASY_REST = "INSERT_UPDATE EasyRest; Name[unique = true]; Path; SSL; CSRF; Method(code); Format(code); ContentType(code); AuthenticationMethod(code); Secret; SpringBean; Script; CacheControl(code); CacheControlMaxAge; CacheTTL; SwaggerSummary; SwaggerParameters; SwaggerRequestBody; SwaggerResponses;\n";
    private static final String HEADER_EASY_REST_REL = "UPDATE EasyRest; Name[unique=true]; easyRestGroup(Name);\n";

    private EasyRestImpexGenerator() {
    }

    public static String generateImpex(final Collection<Object> data) {
        final Collection<EasyRestGroupModel> easyRestGroups = extractData(data, EasyRestGroupModel.class);
        final Collection<EasyRestModel> easyRests = extractData(data, EasyRestModel.class);
        easyRests.addAll(fetchEasyRests(easyRestGroups));

        final var impexContent = new StringBuilder();
        impexContent.append(generateEasyRestGroupImpex(easyRestGroups));
        impexContent.append(generateEasyRestImpex(easyRests));
        final Collection<EasyRestModel> easyRestsWithGroup = easyRests.stream()
                .filter(r -> r.getEasyRestGroup() != null)
                .collect(Collectors.toSet());
        if (!easyRestsWithGroup.isEmpty()) {
            impexContent.append(generateEasyRestRelImpex(easyRestsWithGroup));
        }

        return impexContent.toString();
    }

    private static <T> Collection<T> extractData(Collection<?> data, Class<T> clazz) {
        return data.stream()
                .filter(clazz::isInstance)
                .map(clazz::cast)
                .collect(Collectors.toSet());
    }

    private static Collection<EasyRestModel> fetchEasyRests(final Collection<EasyRestGroupModel> easyRestGroups) {
        return easyRestGroups.stream().map(EasyRestGroupModel::getEasyRestServices)
                .flatMap(Collection::stream).collect(Collectors.toSet());
    }

    private static String generateEasyRestGroupImpex(final Collection<EasyRestGroupModel> easyRestGroups) {
        if (easyRestGroups.isEmpty()) {
            return StringUtils.EMPTY;
        }

        final var impexContent = new StringBuilder();
        impexContent.append(HEADER_EASY_REST_GROUP);
        for (EasyRestGroupModel easyRestGroup : easyRestGroups) {
            impexContent.append(SEPARATOR).append(easyRestGroup.getName()).append(SEPARATOR);
            if (easyRestGroup.getAllowedAuthorities() != null) {
                impexContent.append(easyRestGroup.getAllowedAuthorities()
                        .stream().map(PrincipalModel::getUid).collect(Collectors.joining(","))).append(SEPARATOR);
            }
            impexContent.append(NEWLINE);
        }
        impexContent.append(NEWLINE).append(NEWLINE).append(NEWLINE);

        return impexContent.toString();
    }

    private static String generateEasyRestImpex(final Collection<EasyRestModel> easyRests) {
        if (easyRests.isEmpty()) {
            return StringUtils.EMPTY;
        }

        final var impexContent = new StringBuilder();
        impexContent.append(HEADER_EASY_REST);
        for (EasyRestModel easyRest : easyRests) {
            impexContent.append(SEPARATOR).append(easyRest.getName()).append(SEPARATOR);
            impexContent.append(sanitize(easyRest.getPath())).append(SEPARATOR);
            impexContent.append(easyRest.isSsl()).append(SEPARATOR);
            impexContent.append(easyRest.isCsrf()).append(SEPARATOR);
            impexContent.append(getSanitizedValueForEnum(easyRest.getMethod())).append(SEPARATOR);
            impexContent.append(getSanitizedValueForEnum(easyRest.getFormat())).append(SEPARATOR);
            impexContent.append(getSanitizedValueForEnum(easyRest.getContentType())).append(SEPARATOR);
            impexContent.append(getSanitizedValueForEnum(easyRest.getAuthenticationMethod())).append(SEPARATOR);
            impexContent.append(sanitize(easyRest.getSecret())).append(SEPARATOR);
            impexContent.append(sanitize(easyRest.getSpringBean())).append(SEPARATOR);
            impexContent.append(sanitize(easyRest.getScript())).append(SEPARATOR);
            impexContent.append(getSanitizedValueForEnum(easyRest.getCacheControl())).append(SEPARATOR);
            impexContent.append(Objects.requireNonNullElse(easyRest.getCacheControlMaxAge(), StringUtils.EMPTY)).append(SEPARATOR);
            impexContent.append(Objects.requireNonNullElse(easyRest.getCacheTTL(), StringUtils.EMPTY)).append(SEPARATOR);
            impexContent.append(sanitize(easyRest.getSwaggerSummary())).append(SEPARATOR);
            impexContent.append(sanitize(easyRest.getSwaggerParameters())).append(SEPARATOR);
            impexContent.append(sanitize(easyRest.getSwaggerRequestBody())).append(SEPARATOR);
            impexContent.append(sanitize(easyRest.getSwaggerResponses())).append(SEPARATOR).append(NEWLINE);
        }
        impexContent.append(NEWLINE).append(NEWLINE).append(NEWLINE);

        return impexContent.toString();
    }

    private static String getSanitizedValueForEnum(HybrisEnumValue enumValue) {
        return enumValue == null ? StringUtils.EMPTY : sanitize(enumValue.getCode());
    }

    private static String generateEasyRestRelImpex(final Collection<EasyRestModel> easyRests) {
        final var impexContent = new StringBuilder();
        impexContent.append(HEADER_EASY_REST_REL);
        for (EasyRestModel easyRest : easyRests) {
            if (easyRest.getEasyRestGroup() == null) {
                continue;
            }
            impexContent.append(SEPARATOR).append(easyRest.getName()).append(SEPARATOR);
            impexContent.append(easyRest.getEasyRestGroup().getName()).append(SEPARATOR).append(NEWLINE);
        }
        impexContent.append(NEWLINE);

        return impexContent.toString();
    }

    private static String sanitize(final String text) {
        String sanitizedText = Objects.requireNonNullElse(text, StringUtils.EMPTY);

        if ((sanitizedText.contains(NEWLINE) || sanitizedText.contains(DOUBLE_QUOTES))) {
            sanitizedText = sanitizedText.replace(DOUBLE_QUOTES, "\"\"");
            sanitizedText = DOUBLE_QUOTES + sanitizedText + DOUBLE_QUOTES;
        }

        return sanitizedText;
    }
}
