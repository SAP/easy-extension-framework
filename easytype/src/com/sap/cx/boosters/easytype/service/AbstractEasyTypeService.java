package com.sap.cx.boosters.easytype.service;

import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.persistence.EasySQLGenerator;
import com.sap.cx.boosters.easytype.persistence.EasyTypePersistenceService;
import com.sap.cx.boosters.easytype.persistence.data.AbstractEasyType;
import com.sap.cx.boosters.easytype.persistence.data.DeploymentType;
import com.sap.cx.boosters.easytype.persistence.utils.EasyPersistenceUtil;
import com.sap.cx.boosters.easytype.registry.EasyTypesRegistry;
import com.sap.cx.boosters.easytype.relations.data.Relation;
import de.hybris.platform.core.Registry;
import de.hybris.platform.core.model.type.AttributeDescriptorModel;
import de.hybris.platform.core.model.type.TypeModel;
import de.hybris.platform.persistence.property.TypeInfoMap;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.type.TypeService;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.ddlutils.model.Column;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.StringReader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.sap.cx.boosters.easytype.constants.EasytypeConstants.*;

public abstract class AbstractEasyTypeService<T extends AbstractEasyType, M extends TypeModel> implements EasyTypeService<T, M> {

    private final Logger logger = LoggerFactory.getLogger(getClass());

    protected EasyPersistenceUtil easyPersistenceUtil;

    protected EasySQLGenerator easySQLGenerator;

    protected EasyTypePersistenceService easyTypePersistenceService;

    protected TypeService typeService;

    protected ModelService modelService;

    protected EasyTypesRegistry easyTypesRegistry;

    protected void createDeployment(T typeDefinition) {
        String yDeploymentSQL = prepareYDeploymentSQL(typeDefinition);
        if (null != yDeploymentSQL) {
            logger.debug("Adding ydeployments entry...");
            easyPersistenceUtil.getDBScriptExecutor().executeDml(new StringReader(yDeploymentSQL));
            logger.debug("ydeployments entry added.");
        }
        String tablesDDLSQL = prepareDDLForType(typeDefinition);
        if (null != tablesDDLSQL) {
            logger.debug("Creating deployment Tables using ddl: {}", tablesDDLSQL);
            easyPersistenceUtil.getDBScriptExecutor().executeDDl(new StringReader(tablesDDLSQL));
            logger.debug("Deployment Tables created.");
        }

    }

    protected String prepareDDLForType(T typeDefinition) {
        DeploymentType deploymentType = typeDefinition.getDeployment();

        String tableProperty = deploymentType.getTable();
        String deploymentTypeCode = String.valueOf(deploymentType.getTypecode());
        String propsTable = deploymentType.getPropertytable();
        String superType = typeDefinition.getSuperType();

        if (typeDefinition instanceof Relation) {
            return easySQLGenerator.generateDDLForRelation(tableProperty, deploymentTypeCode);
        } else {
            return easySQLGenerator.generateDDLForType(tableProperty, deploymentTypeCode, superType == null ? GENERIC_ITEM : superType, propsTable == null ? "props" : propsTable);
        }
    }

    protected String prepareYDeploymentSQL(T typeDefinition) {

        Map<String, String> valuesMap = new HashMap<>();
        String tableName = typeDefinition.getDeployment().getTable();
        valuesMap.put(TABLENAME, tableName);
        valuesMap.put(TYPECODE_COLUMN, String.valueOf(typeDefinition.getDeployment().getTypecode()));
        valuesMap.put(NAME_COLUMN, String.format("%s_%s", EasytypeConstants.EXTENSIONNAME, typeDefinition.getCode()));
        valuesMap.put(PROPSTABLENAME, Objects.requireNonNullElse(typeDefinition.getDeployment().getPropertytable(), "props"));
        if (typeDefinition instanceof Relation) {
            valuesMap.put(PACKAGENAME, EasytypeConstants.LINK_PERSISTENCE_PACKAGE);
            valuesMap.put(SUPERNAME, LINK_PERSISTENCE_CLASS);
        }else{
            valuesMap.put(PACKAGENAME, EasytypeConstants.DEFAULT_PERSISTENCE_PACKAGE);
            valuesMap.put(SUPERNAME, GENERIC_ITEM_PERSISTENCE_CLASS);
        }
        return easySQLGenerator.generateYDeploymentsInsertSQL(valuesMap);
    }

    protected String prepareDDLForAttribute(String type, List<Column> columns, List<Column> localizedColumns) {

        TypeInfoMap persistenceInfo = Registry.getPersistenceManager().getPersistenceInfo(type);
        String lpTableName = persistenceInfo.getTableName(true);
        String itemTableName = persistenceInfo.getItemTableName();

        return easySQLGenerator.generateDDLForAttribute(itemTableName, lpTableName, columns, localizedColumns);
    }

    protected void associateTypeCodeAndTable(T definition) {
        String composedTypeUpdateSQL = prepareComposedTypeUpdateSQL(definition);
        if (null != composedTypeUpdateSQL) {
            logger.debug("Associating JNDIName and typecode to composed type...");
            easyPersistenceUtil.getDBScriptExecutor().executeDml(new StringReader(composedTypeUpdateSQL));
            logger.debug("JNDIName and typecode are associated to composed type...");
        }
    }

    private String prepareComposedTypeUpdateSQL(T definition) {

        Map<String, String> valuesMap = new HashMap<>();
        if (definition instanceof Relation) {
            valuesMap.put("ItemJNDIName", String.format("%s.%s_%s", EasytypeConstants.LINK_PERSISTENCE_PACKAGE, EasytypeConstants.EXTENSIONNAME, definition.getCode()));
        } else {
            valuesMap.put("ItemJNDIName", String.format("%s.%s_%s", EasytypeConstants.DEFAULT_PERSISTENCE_PACKAGE, EasytypeConstants.EXTENSIONNAME, definition.getCode()));
        }
        valuesMap.put("ItemTypeCode", String.valueOf(definition.getDeployment().getTypecode()));
        valuesMap.put("InternalCode", definition.getCode());

        return easySQLGenerator.generateComposedTypeUpdateSQL(valuesMap);
    }

    protected void updatePersistenceInfo(T definition) {
        if (null != definition.getDeployment()) {
            // Update persistence info if deployment table is defined for the type
            int deploymentTypeCode = definition.getDeployment().getTypecode();
            easyTypePersistenceService.updatePersistenceInfo(definition.getCode(), deploymentTypeCode);
        }
    }

    protected void addColumns(String typeCode, List<Column> columns, List<Column> localizedColumns) {
        if (!(columns.isEmpty() && localizedColumns.isEmpty())) {
            String alterTableSQL = prepareDDLForAttribute(typeCode, columns, localizedColumns);
            if (StringUtils.isNotEmpty(alterTableSQL)) {
                logger.debug("Adding columns to table...");
                easyPersistenceUtil.getDBScriptExecutor().executeDDl(new StringReader(alterTableSQL));
                logger.debug("Added columns to table...");
            }
        }
    }

    protected void addColumnForAttribute(AttributeDescriptorModel attributeDescriptor, List<Column> columns, List<Column> localizedColumns) {
        String databaseColumnName = attributeDescriptor.getDatabaseColumn() == null ? attributeDescriptor.getProposedDatabaseColumn() : attributeDescriptor.getDatabaseColumn();
        if(StringUtils.isEmpty(databaseColumnName)){
            databaseColumnName = String.format("p_%s", attributeDescriptor.getQualifier());
        }
        if (BooleanUtils.isTrue(attributeDescriptor.getLocalized())) {
            localizedColumns.add(easyPersistenceUtil.createColumn(databaseColumnName, easyPersistenceUtil.getColumnTypeForAttributeType(attributeDescriptor.getAttributeType()), true, false));
        } else {
            columns.add(easyPersistenceUtil.createColumn(databaseColumnName, easyPersistenceUtil.getColumnTypeForAttributeType(attributeDescriptor.getAttributeType()), true, false));
        }
    }

    /**
     * Sets easy persistence util.
     *
     * @param easyPersistenceUtil the easy persistence util
     */
    public void setEasyPersistenceUtil(EasyPersistenceUtil easyPersistenceUtil) {
        this.easyPersistenceUtil = easyPersistenceUtil;
    }

    /**
     * Sets easy sql generator.
     *
     * @param easySQLGenerator the easy sql generator
     */
    public void setEasySQLGenerator(EasySQLGenerator easySQLGenerator) {
        this.easySQLGenerator = easySQLGenerator;
    }

    /**
     * Sets model service.
     *
     * @param modelService the model service
     */
    public void setModelService(ModelService modelService) {
        this.modelService = modelService;
    }

    /**
     * Sets type service.
     *
     * @param typeService the type service
     */
    public void setTypeService(TypeService typeService) {
        this.typeService = typeService;
    }

    /**
     * Sets easy types registry.
     *
     * @param easyTypesRegistry the easy types registry
     */
    public void setEasyTypesRegistry(EasyTypesRegistry easyTypesRegistry) {
        this.easyTypesRegistry = easyTypesRegistry;
    }

    /**
     * Sets easy type persistence service.
     *
     * @param easyTypePersistenceService the easy type persistence service
     */
    public void setEasyTypePersistenceService(EasyTypePersistenceService easyTypePersistenceService) {
        this.easyTypePersistenceService = easyTypePersistenceService;
    }

}
