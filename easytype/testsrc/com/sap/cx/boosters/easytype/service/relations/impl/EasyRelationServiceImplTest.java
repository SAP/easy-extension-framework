package com.sap.cx.boosters.easytype.service.relations.impl;

import com.sap.cx.boosters.easytype.persistence.data.LocalizedConfig;
import com.sap.cx.boosters.easytype.relations.data.ElementType;
import com.sap.cx.boosters.easytype.relations.data.Relation;
import com.sap.cx.boosters.easytype.service.EasyTypeService;
import de.hybris.bootstrap.annotations.IntegrationTest;
import de.hybris.platform.core.model.type.RelationMetaTypeModel;
import de.hybris.platform.servicelayer.ServicelayerTransactionalTest;
import org.junit.Test;

import javax.annotation.Resource;
import java.util.Set;

import static org.junit.Assert.assertNull;

@IntegrationTest
public class EasyRelationServiceImplTest extends ServicelayerTransactionalTest {

    @Resource
    private EasyTypeService<Relation, RelationMetaTypeModel> easyRelationService;

    @Test
    public void createOrUpdate() {
        RelationMetaTypeModel relationMetaType = easyRelationService.createOrUpdate(getTestOneToManyRelation());
        assertNull(relationMetaType);
    }

    private Relation getTestOneToManyRelation(){
        Relation relation = new Relation();

        relation.setCode("CustomerProductRelation");
        relation.setLocalized(false);
        var config = new LocalizedConfig();
        config.setLang("en");
        config.setLang("Customer Product Relation");
        relation.setName(Set.of(config));

        var sourceElement = new ElementType();
        sourceElement.setQualifier("customer");
        sourceElement.setCardinality("one");
        sourceElement.setType("Customer");
        relation.setSourceElement(sourceElement);

        var targetElement = new ElementType();
        targetElement.setQualifier("products");
        targetElement.setCardinality("many");
        targetElement.setType("Product");
        relation.setSourceElement(targetElement);

        return relation;
    }

}
