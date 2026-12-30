package com.sap.cx.boosters.easytype.service.itemtype.impl;

import com.sap.cx.boosters.easytype.items.data.ItemType;
import com.sap.cx.boosters.easytype.persistence.EasySQLGenerator;
import com.sap.cx.boosters.easytype.persistence.data.AttributeType;
import com.sap.cx.boosters.easytype.persistence.utils.EasyPersistenceUtil;
import de.hybris.bootstrap.annotations.UnitTest;
import de.hybris.bootstrap.ddl.HybrisDbScriptsExecutor;
import de.hybris.platform.core.model.type.ComposedTypeModel;
import de.hybris.platform.persistence.property.TypeInfoMap;
import de.hybris.platform.servicelayer.type.TypeService;
import org.apache.ddlutils.Platform;
import org.apache.ddlutils.model.Column;
import org.apache.ddlutils.model.Database;
import org.apache.ddlutils.model.Table;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.Reader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Which tables get the column of a new attribute. The items of all sub types have the attribute, so their tables need it too.
 */
@UnitTest
class EasyItemTypeColumnsTest {

    private final EasySQLGenerator sqlGenerator = mock(EasySQLGenerator.class);
    private final HybrisDbScriptsExecutor executor = mock(HybrisDbScriptsExecutor.class);
    private final TypeService typeService = mock(TypeService.class);
    private final Map<String, TypeInfoMap> tables = new HashMap<>();
    private final Database database = new Database();
    private final EasyItemTypeServiceImpl service = new EasyItemTypeServiceImpl() {
        @Override
        protected TypeInfoMap getPersistenceInfo(final String typeCode) {
            return tables.get(typeCode);
        }

        @Override
        protected void createAttribute(final String typeCode, final AttributeType attribute, final List<Column> columns, final List<Column> localizedColumns) {
            columns.add(column("p_easytest"));
        }
    };

    @BeforeEach
    void setUp() {
        final Platform platform = mock(Platform.class);
        when(platform.readModelFromDatabase(any())).thenReturn(database);
        final EasyPersistenceUtil persistenceUtil = mock(EasyPersistenceUtil.class);
        when(persistenceUtil.getPlatform()).thenReturn(platform);
        when(persistenceUtil.getDBScriptExecutor()).thenReturn(executor);
        when(sqlGenerator.generateDDLForAttribute(any(), any(), anyList(), anyList())).thenReturn("ALTER TABLE");
        service.setEasySQLGenerator(sqlGenerator);
        service.setEasyPersistenceUtil(persistenceUtil);
        service.setTypeService(typeService);
    }

    @Test
    void abstractTypeWithoutTable_columnGoesToTheTablesOfTheSubTypes() {
        type("AbstractOrderEntry", null, type("CartEntry", "cartentries"), type("OrderEntry", "orderentries"));

        service.createAttributes(newAttribute("AbstractOrderEntry"));

        verifyColumn("cartentries");
        verifyColumn("orderentries");
        verify(sqlGenerator, never()).generateDDLForAttribute(isNull(), any(), anyList(), anyList());
        verify(executor, times(2)).executeDDl(any(Reader.class));
    }

    @Test
    void subTypesInTheSameTable_columnIsAddedOnce() {
        type("Product", "products", type("VariantProduct", "products"));

        service.createAttributes(newAttribute("Product"));

        verifyColumn("products");
        verify(executor).executeDDl(any(Reader.class));
    }

    @Test
    void subTypeWithItsOwnTable_getsTheColumnToo() {
        type("EasyItem", "easyitems", type("EasySubItem", "easysubitems"));

        service.createAttributes(newAttribute("EasyItem"));

        verifyColumn("easyitems");
        verifyColumn("easysubitems");
    }

    @Test
    void tableWithTheColumn_isNotChanged() {
        type("AbstractOrderEntry", null, type("CartEntry", "cartentries"), type("OrderEntry", "orderentries"));
        final Table changed = new Table();
        changed.setName("cartentries");
        changed.addColumn(column("p_easytest"));
        database.addTable(changed);

        service.createAttributes(newAttribute("AbstractOrderEntry"));

        verifyColumn("orderentries");
        verify(executor).executeDDl(any(Reader.class));
    }

    private void verifyColumn(final String table) {
        verify(sqlGenerator).generateDDLForAttribute(eq(table), eq(table + "lp"),
                argThat(columns -> columns.size() == 1 && "p_easytest".equals(columns.getFirst().getName())), eq(List.of()));
    }

    private ComposedTypeModel type(final String code, final String table, final ComposedTypeModel... subTypes) {
        final ComposedTypeModel type = mock(ComposedTypeModel.class);
        when(type.getCode()).thenReturn(code);
        when(type.getAllSubTypes()).thenReturn(List.of(subTypes));
        when(typeService.getComposedTypeForCode(code)).thenReturn(type);
        final TypeInfoMap info = mock(TypeInfoMap.class);
        when(info.getItemTableName()).thenReturn(table);
        when(info.getTableName(true)).thenReturn(table == null ? null : table + "lp");
        tables.put(code, info);
        return type;
    }

    private static ItemType newAttribute(final String typeCode) {
        final ItemType type = new ItemType();
        type.setCode(typeCode);
        type.setAttributes(Set.of(new AttributeType()));
        return type;
    }

    private static Column column(final String name) {
        final Column column = new Column();
        column.setName(name);
        return column;
    }
}
