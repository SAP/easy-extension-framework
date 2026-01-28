package com.sap.cx.boosters.easytype.service.relations.impl;

import com.sap.cx.boosters.easy.core.exception.EasyCoreException;
import com.sap.cx.boosters.easytype.constants.EasytypeConstants;
import com.sap.cx.boosters.easytype.persistence.data.DeploymentType;
import com.sap.cx.boosters.easytype.persistence.data.LocalizedConfig;
import com.sap.cx.boosters.easytype.relations.data.ElementType;
import com.sap.cx.boosters.easytype.relations.data.Relation;
import com.sap.cx.boosters.easytype.service.EasyTypeService;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.core.model.type.RelationMetaTypeModel;
import de.hybris.platform.servicelayer.ServicelayerTest;
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException;
import de.hybris.platform.servicelayer.model.ModelService;
import de.hybris.platform.servicelayer.type.TypeService;
import de.hybris.platform.servicelayer.user.UserService;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import jakarta.annotation.Resource;
import java.util.Set;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;

@IntegrationTest
public class EasyRelationServiceImplTest extends ServicelayerTest {

    @Resource
    private EasyTypeService<Relation, RelationMetaTypeModel> easyRelationService;

    @Resource
    private TypeService typeService;

    @Resource
    private ModelService modelService;

    private Relation relation;

    @Resource
    private UserService userService;

    @Before
    public void setUp() throws Exception {
        createCoreData();
        relation = null;
        userService.setCurrentUser(userService.getAdminUser());
    }

    @Test
    public void createOrUpdate_AlreadyExists() throws EasyCoreException {
        relation = new Relation();

        relation.setCode("CategoryProductRelation");
        relation.setLocalized(false);
        var config = new LocalizedConfig();
        config.setLang("en");
        config.setValue("Customer Product Relation");
        relation.setName(Set.of(config));

        var sourceElement = new ElementType();
        sourceElement.setQualifier("supercategories");
        sourceElement.setCardinality("many");
        sourceElement.setType("Category");
        sourceElement.setCollectiontype("list");
        relation.setSourceElement(sourceElement);

        var targetElement = new ElementType();
        targetElement.setQualifier("products");
        targetElement.setCardinality("many");
        targetElement.setType("Product");
        targetElement.setCollectiontype("list");
        relation.setSourceElement(targetElement);
        RelationMetaTypeModel relationMetaType = easyRelationService.createOrUpdate(relation);
        assertNotNull(relationMetaType);
    }

    @Test
    public void createOrUpdate_MayTo_Many() throws EasyCoreException {
        relation = new Relation();

        relation.setCode("CustomerProductRelation");
        relation.setLocalized(false);
        var config = new LocalizedConfig();
        config.setLang("en");
        config.setValue("Customer Product Relation");
        relation.setName(Set.of(config));
        DeploymentType deployment = new DeploymentType();
        deployment.setTypecode(29015);
        deployment.setTable("custprodrel");
        relation.setDeployment(deployment);

        var sourceElement = new ElementType();
        sourceElement.setQualifier("customers");
        sourceElement.setCardinality("many");
        sourceElement.setType("Customer");
        sourceElement.setCollectiontype("list");
        relation.setSourceElement(sourceElement);

        var targetElement = new ElementType();
        targetElement.setQualifier("products");
        targetElement.setCardinality("many");
        targetElement.setType("Product");
        targetElement.setCollectiontype("list");
        relation.setTargetElement(targetElement);
        RelationMetaTypeModel relationMetaType = easyRelationService.createOrUpdate(relation);
        assertNotNull(relationMetaType);
    }

    @Test
    public void createOrUpdate_ManyToOne() {
        relation = new Relation();

        relation.setCode("CustomerBaseSiteRelation");
        relation.setLocalized(false);
        var config = new LocalizedConfig();
        config.setLang("en");
        config.setValue("Customer Base Site Relation");
        relation.setName(Set.of(config));

        var sourceElement = new ElementType();
        sourceElement.setQualifier("customers");
        sourceElement.setCardinality("many");
        sourceElement.setType("Customer");
        sourceElement.setCollectiontype("list");
        relation.setSourceElement(sourceElement);

        var targetElement = new ElementType();
        targetElement.setQualifier("defaultBaseSite");
        targetElement.setCardinality("one");
        targetElement.setType("BaseSite");
        relation.setTargetElement(targetElement);
        assertThrows(UnsupportedOperationException.class, () -> easyRelationService.createOrUpdate(relation));
    }

    @After
    public void tearDown() {
        try {
            if (null != relation) {
                var relationType = (RelationMetaTypeModel) typeService.getTypeForCode(relation.getCode());
                if (EasytypeConstants.EXTENSIONNAME.equals(relationType.getExtensionName())) {
                    modelService.remove(relationType);
                }
            }
        } catch (UnknownIdentifierException ignored) {
            // This exception is expected if the relation was not created successfully
        }
    }

}
