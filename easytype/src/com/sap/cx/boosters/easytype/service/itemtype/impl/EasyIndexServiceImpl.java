/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.itemtype.impl;

import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException;
import com.sap.cx.boosters.easytype.items.data.ItemType;
import com.sap.cx.boosters.easytype.persistence.EasySQLGenerator;
import com.sap.cx.boosters.easytype.persistence.data.IndexKeyType;
import com.sap.cx.boosters.easytype.persistence.data.IndexType;
import com.sap.cx.boosters.easytype.persistence.utils.EasyPersistenceUtil;
import com.sap.cx.boosters.easytype.service.itemtype.EasyIndexService;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.model.type.AttributeDescriptorModel;
import de.hybris.platform.persistence.property.TypeInfoMap;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.type.TypeService;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.ddlutils.model.Column;
import org.apache.ddlutils.model.Index;
import org.apache.ddlutils.model.IndexColumn;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * The implementation of {@link EasyIndexService}.
 */
public class EasyIndexServiceImpl implements EasyIndexService {

    private static final Logger LOG = LoggerFactory.getLogger(EasyIndexServiceImpl.class);

    private TypeService typeService;

    private EasySQLGenerator easySQLGenerator;

    private EasyPersistenceUtil easyPersistenceUtil;

    @Override
    public void createIndexes(final ItemType type) {
        if (CollectionUtils.isEmpty(type.getIndexes())) {
            return;
        }
        final TypeInfoMap persistenceInfo = this.getPersistenceInfo(type.getCode());
        final String tableName = persistenceInfo.getItemTableName();
        if (StringUtils.isEmpty(tableName)) {
            throw new EasyExtensionTaskProcessingException(String.format("The indexes of type '%s' can't be created, because it has no table.", type.getCode()));
        }

        // All definitions are checked before the first index is created
        final List<Index> indexes = type.getIndexes().stream().map(index -> this.toIndex(type.getCode(), persistenceInfo.getItemTypeCode(), index)).toList();
        indexes.forEach(index -> this.createIndex(type.getCode(), tableName, index));
    }

    private void createIndex(final String typeCode, final String tableName, final Index index) {
        if (this.exists(typeCode, tableName, index)) {
            LOG.debug("Index '{}' of type '{}' already exists.", index.getName(), typeCode);
            return;
        }
        if (index.isUnique()) {
            final long duplicates = easyPersistenceUtil.countDuplicates(tableName, getColumnNames(index));
            if (duplicates > 0) {
                // No values in the message, they can be personal data
                throw new EasyExtensionTaskProcessingException(String.format("The unique index '%s' of type '%s' can't be created, because %d value(s) of %s exist more than once in table '%s'. Remove the duplicates and install the extension again.",
                        index.getName(), typeCode, duplicates, getColumnNames(index), tableName));
            }
        }
        final String sql = easySQLGenerator.generateDDLForIndex(tableName, index);
        LOG.info("Creating index '{}' of type '{}': {}", index.getName(), typeCode, sql.trim());
        RuntimeException failure = null;
        try {
            easyPersistenceUtil.getDBScriptExecutor().executeDDl(new StringReader(sql));
        } catch (final RuntimeException exception) {
            failure = exception;
        }
        // Another node can have been faster, then the statement has failed, but the index is there
        if (!this.exists(typeCode, tableName, index)) {
            throw new EasyExtensionTaskProcessingException(String.format("Index '%s' of type '%s' could not be created in table '%s'.", index.getName(), typeCode, tableName), failure);
        }
        LOG.info("Index '{}' of type '{}' exists now.", index.getName(), typeCode);
    }

    private boolean exists(final String typeCode, final String tableName, final Index index) {
        final Optional<Index> existing = easyPersistenceUtil.readIndexes(tableName).stream()
                .filter(candidate -> StringUtils.equalsIgnoreCase(candidate.getName(), index.getName())).findFirst();
        existing.ifPresent(found -> {
            final List<String> wanted = getColumnNames(index);
            final List<String> columns = getColumnNames(found);
            final boolean same = columns.size() == wanted.size() && String.join(",", columns).equalsIgnoreCase(String.join(",", wanted));
            if (!same || found.isUnique() != index.isUnique()) {
                throw new EasyExtensionTaskProcessingException(String.format("Index '%s' of type '%s' already exists, but with other columns or not with the same uniqueness: %s%s instead of %s%s. An existing index is not changed. Use another name, or drop the index first.",
                        index.getName(), typeCode, columns, found.isUnique() ? " unique" : "", wanted, index.isUnique() ? " unique" : ""));
            }
        });
        return existing.isPresent();
    }

    private Index toIndex(final String typeCode, final int itemTypeCode, final IndexType definition) {
        if (StringUtils.isBlank(definition.getName()) || CollectionUtils.isEmpty(definition.getKeys())) {
            throw new EasyExtensionTaskProcessingException(String.format("An index of type '%s' has no name or no keys.", typeCode));
        }
        final List<Column> columns = new ArrayList<>();
        for (final IndexKeyType key : definition.getKeys()) {
            final Column column = this.toColumn(typeCode, definition.getName(), key.getAttribute());
            if (columns.stream().anyMatch(other -> other.getName().equalsIgnoreCase(column.getName()))) {
                throw new EasyExtensionTaskProcessingException(String.format("Index '%s' of type '%s' has the attribute '%s' twice.", definition.getName(), typeCode, key.getAttribute()));
            }
            columns.add(column);
        }
        // The same names as the platform uses. Some databases need a name that no other table has.
        return easyPersistenceUtil.createIndex(String.format("%s_%d", definition.getName().trim(), itemTypeCode), BooleanUtils.isTrue(definition.getUnique()), columns);
    }

    private Column toColumn(final String typeCode, final String indexName, final String attribute) {
        final AttributeDescriptorModel descriptor;
        try {
            descriptor = typeService.getAttributeDescriptor(typeCode, attribute);
        } catch (final UnknownIdentifierException exception) {
            throw new EasyExtensionTaskProcessingException(String.format("Index '%s': type '%s' has no attribute '%s'.", indexName, typeCode, attribute), exception);
        }
        if (BooleanUtils.isTrue(descriptor.getLocalized())) {
            throw new EasyExtensionTaskProcessingException(String.format("Index '%s': attribute '%s.%s' is localized, its values are in another table.", indexName, typeCode, attribute));
        }
        final String columnName = StringUtils.firstNonBlank(descriptor.getDatabaseColumn(), descriptor.getProposedDatabaseColumn());
        if (StringUtils.isNotEmpty(descriptor.getAttributeHandler()) || columnName == null) {
            throw new EasyExtensionTaskProcessingException(String.format("Index '%s': attribute '%s.%s' has no column of its own in the database.", indexName, typeCode, attribute));
        }
        return easyPersistenceUtil.createColumn(columnName, easyPersistenceUtil.getColumnTypeForAttributeType(descriptor.getAttributeType()), true, false);
    }

    private static List<String> getColumnNames(final Index index) {
        return Arrays.stream(index.getColumns()).map(IndexColumn::getName).toList();
    }

    protected TypeInfoMap getPersistenceInfo(final String typeCode) {
        return Registry.getPersistenceManager().getPersistenceInfo(typeCode);
    }

    public void setTypeService(final TypeService typeService) {
        this.typeService = typeService;
    }

    public void setEasySQLGenerator(final EasySQLGenerator easySQLGenerator) {
        this.easySQLGenerator = easySQLGenerator;
    }

    public void setEasyPersistenceUtil(final EasyPersistenceUtil easyPersistenceUtil) {
        this.easyPersistenceUtil = easyPersistenceUtil;
    }

}
