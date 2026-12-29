/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.types.impl;

import com.sap.cx.boosters.easytype.items.data.ItemType;
import com.sap.cx.boosters.easytype.persistence.EasyTypePersistenceService;
import com.sap.cx.boosters.easytype.persistence.data.AbstractPersistentEasyType;
import com.sap.cx.boosters.easytype.persistence.data.EasyTypeDefinition;
import com.sap.cx.boosters.easytype.relations.data.Relation;
import com.sap.cx.boosters.easytype.service.types.EasyTypeCodeValidator;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.type.TypeService;
import jakarta.validation.ValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

/**
 * The implementation of {@link EasyTypeCodeValidator}.
 */
public class EasyTypeCodeValidatorImpl implements EasyTypeCodeValidator {

    private static final Logger LOG = LoggerFactory.getLogger(EasyTypeCodeValidatorImpl.class);

    /** SAP reserves all codes up to this one */
    static final int LAST_RESERVED = 10000;

    /** The platform keeps type codes as a short */
    static final int HIGHEST = Short.MAX_VALUE;

    /** The list of SAP Commerce, it also has reserved codes above {@link #LAST_RESERVED} */
    static final String RESERVED_TYPE_CODES = "core/unittest/reservedTypecodes.txt";

    private static final String GENERIC_ITEM = "GenericItem";

    private TypeService typeService;

    private EasyTypePersistenceService easyTypePersistenceService;

    @Override
    public void validate(final EasyTypeDefinition definition) {
        // The key is the name that the type gets in the table ydeployments
        final Map<String, AbstractPersistentEasyType> types = new LinkedHashMap<>();
        Objects.requireNonNullElse(definition.getItemtypes(), Collections.<ItemType>emptySet()).stream()
                .filter(type -> hasOwnTypeCode(type) && hasOwnTable(type))
                .forEach(type -> types.put(easyTypePersistenceService.getItemJNDIName(type.getCode()), type));
        Objects.requireNonNullElse(definition.getRelations(), Collections.<Relation>emptySet()).stream()
                .filter(EasyTypeCodeValidatorImpl::hasOwnTypeCode)
                .forEach(relation -> types.put(easyTypePersistenceService.getRelationJNDIName(relation.getCode()), relation));
        if (types.isEmpty()) {
            return;
        }

        final Properties reserved = this.readReservedTypeCodes();
        final Map<Integer, String> used = easyTypePersistenceService.getUsedTypeCodes();
        final Map<Integer, String> inThisFile = new HashMap<>();
        final List<String> problems = new ArrayList<>();
        types.forEach((name, type) -> {
            final int typeCode = type.getDeployment().getTypecode();
            final Integer current = findTypeCode(name, used);
            if (current == null && this.exists(type)) {
                // Not an easy type, its deployment in the file has no effect
                return;
            }
            final String other = inThisFile.putIfAbsent(typeCode, type.getCode());
            final String problem;
            if (current == null) {
                problem = findProblem(typeCode, reserved, used);
            } else {
                problem = current == typeCode ? null : String.format("can't replace its code %d, the type already exists and its code can't be changed", current);
            }
            if (problem != null) {
                problems.add(String.format("%d of type '%s' %s", typeCode, type.getCode(), problem));
            } else if (other != null) {
                problems.add(String.format("%d of type '%s' is also the code of type '%s' in the same file", typeCode, type.getCode(), other));
            }
        });
        if (!problems.isEmpty()) {
            throw new ValidationException(String.format("The extension can't be installed, because these type codes can't be used: %s. New types need a code from %d to %d that SAP has not reserved and that no other type uses.",
                    String.join("; ", problems), LAST_RESERVED + 1, HIGHEST));
        }
    }

    private static Integer findTypeCode(final String name, final Map<Integer, String> used) {
        return used.entrySet().stream().filter(entry -> name.equals(entry.getValue())).map(Map.Entry::getKey).findFirst().orElse(null);
    }

    private static String findProblem(final int typeCode, final Properties reserved, final Map<Integer, String> used) {
        if (typeCode <= LAST_RESERVED) {
            return String.format("is reserved by SAP, as all codes up to %d", LAST_RESERVED);
        }
        if (typeCode > HIGHEST) {
            return String.format("is higher than %d", HIGHEST);
        }
        final String owner = used.get(typeCode);
        if (owner != null) {
            return String.format("is already used by '%s'", owner.substring(owner.lastIndexOf('.') + 1));
        }
        final String reservedFor = reserved.getProperty(String.valueOf(typeCode));
        return reservedFor == null ? null : String.format("is reserved by SAP for '%s'", reservedFor);
    }

    private static boolean hasOwnTypeCode(final AbstractPersistentEasyType type) {
        return type.getDeployment() != null && type.getDeployment().getTypecode() != null;
    }

    /** The items of all other types are in the table of their supertype */
    private static boolean hasOwnTable(final ItemType type) {
        return type.getSuperType() == null || GENERIC_ITEM.equals(type.getSuperType());
    }

    private boolean exists(final AbstractPersistentEasyType type) {
        try {
            typeService.getTypeForCode(type.getCode());
            return true;
        } catch (final UnknownIdentifierException exception) {
            return false;
        }
    }

    protected Properties readReservedTypeCodes() {
        final Properties reserved = new Properties();
        try (InputStream stream = TypeService.class.getClassLoader().getResourceAsStream(RESERVED_TYPE_CODES)) {
            if (stream == null) {
                LOG.warn("SAP Commerce has no file '{}', reserved type codes above {} are not checked.", RESERVED_TYPE_CODES, LAST_RESERVED);
            } else {
                reserved.load(stream);
            }
        } catch (final IOException exception) {
            LOG.warn("The file '{}' can't be read, reserved type codes above {} are not checked.", RESERVED_TYPE_CODES, LAST_RESERVED, exception);
        }
        return reserved;
    }

    public void setTypeService(final TypeService typeService) {
        this.typeService = typeService;
    }

    public void setEasyTypePersistenceService(final EasyTypePersistenceService easyTypePersistenceService) {
        this.easyTypePersistenceService = easyTypePersistenceService;
    }

}
