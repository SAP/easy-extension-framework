/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.itemtype;

import com.sap.cx.boosters.easytype.items.data.ItemType;

/**
 * Creates the database indexes that are defined for an item type in <code>easytypes.json</code>.
 */
public interface EasyIndexService {

    /**
     * Creates the indexes that do not exist yet. It can be called again, and by several nodes at the same time.
     *
     * @param type the item type, its attributes must already have their columns
     * @throws com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException if an index
     *                                                                                                      can't be created
     */
    void createIndexes(ItemType type);

}
