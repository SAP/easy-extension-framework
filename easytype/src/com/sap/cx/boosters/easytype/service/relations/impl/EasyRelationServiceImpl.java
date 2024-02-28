/*
 * Copyright (c) 2022. SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.relations.impl;

import com.sap.cx.boosters.easytype.relations.data.Relation;
import com.sap.cx.boosters.easytype.service.AbstractEasyTypeService;
import de.hybris.platform.core.model.type.RelationMetaTypeModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class EasyRelationServiceImpl extends AbstractEasyTypeService<Relation, RelationMetaTypeModel> {
    private static final Logger LOG = LoggerFactory.getLogger(EasyRelationServiceImpl.class);

    @Override
    public RelationMetaTypeModel createOrUpdate(Relation relation) {
        LOG.debug("Not supported yet.");
        return null;
    }
}
