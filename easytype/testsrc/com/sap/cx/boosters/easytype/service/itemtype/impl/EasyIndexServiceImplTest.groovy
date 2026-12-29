/*
 * Copyright (c) 2026 SAP SE or an SAP affiliate company. All rights reserved.
 */

package com.sap.cx.boosters.easytype.service.itemtype.impl

import com.fasterxml.jackson.databind.ObjectMapper
import com.sap.cx.boosters.easy.core.extension.task.exception.EasyExtensionTaskProcessingException
import com.sap.cx.boosters.easytype.items.data.ItemType
import com.sap.cx.boosters.easytype.persistence.impl.EasySQLGeneratorImpl
import com.sap.cx.boosters.easytype.persistence.utils.impl.EasyPersistenceUtilImpl
import de.hybris.bootstrap.annotations.UnitTest
import de.hybris.bootstrap.ddl.DataBaseProvider
import de.hybris.bootstrap.ddl.DatabaseSettings
import de.hybris.bootstrap.ddl.HybrisDbScriptsExecutor
import de.hybris.bootstrap.ddl.HybrisPlatformFactory
import de.hybris.platform.core.model.type.AtomicTypeModel
import de.hybris.platform.core.model.type.AttributeDescriptorModel
import de.hybris.platform.persistence.property.TypeInfoMap
import de.hybris.platform.servicelayer.exceptions.UnknownIdentifierException
import de.hybris.platform.servicelayer.type.TypeService
import org.apache.ddlutils.Platform
import org.apache.ddlutils.model.Index
import org.hsqldb.jdbc.JDBCDataSource
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.function.Executable
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

import java.sql.Connection
import java.sql.SQLException
import java.sql.Statement
import java.util.concurrent.Callable
import java.util.concurrent.CyclicBarrier
import java.util.concurrent.Executors
import java.util.concurrent.Future

import static org.junit.jupiter.api.Assertions.*
import static org.mockito.ArgumentMatchers.any
import static org.mockito.ArgumentMatchers.anyString
import static org.mockito.Mockito.doAnswer
import static org.mockito.Mockito.doReturn
import static org.mockito.Mockito.mock
import static org.mockito.Mockito.when

/**
 * Unit tests for {@link EasyIndexServiceImpl} with a real database in the memory.
 */
@UnitTest
@DisplayName("EasyIndexServiceImpl Tests")
class EasyIndexServiceImplTest {

    private static final String UNIQUE = "{'name': 'keyIdx', 'unique': 'true', 'keys': [{'attribute': 'code'}, {'attribute': 'owner'}]}"

    private JDBCDataSource dataSource
    private TypeService typeService
    private EasyIndexServiceImpl service
    private TestPersistenceUtil persistenceUtil

    /** Uses the database of the test, everything else is real */
    private static class TestPersistenceUtil extends EasyPersistenceUtilImpl {

        private final JDBCDataSource dataSource
        private final DatabaseSettings settings

        /** Runs between the check and the creation, as a faster node would */
        Runnable beforeStatement = {}

        private TestPersistenceUtil(JDBCDataSource dataSource) {
            this.dataSource = dataSource
            this.settings = new DatabaseSettings(DataBaseProvider.HSQL, dataSource.getUrl(), "org.hsqldb.jdbcDriver", "sa", "", "", ";")
        }

        @Override
        Platform getPlatform() {
            HybrisPlatformFactory.createInstance(settings, dataSource)
        }

        @Override
        DatabaseSettings getDatabaseSettings() {
            settings
        }

        @Override
        HybrisDbScriptsExecutor getDBScriptExecutor() {
            def executor = mock(HybrisDbScriptsExecutor)
            doAnswer(invocation -> {
                beforeStatement.run()
                execute(dataSource, read(invocation.getArgument(0)))
                null
            }).when(executor).executeDDl((Reader) any(Reader))
            executor
        }
    }

    @BeforeEach
    void setUp() {
        dataSource = new JDBCDataSource()
        dataSource.setUrl("jdbc:hsqldb:mem:" + UUID.randomUUID())
        dataSource.setUser("sa")
        execute(dataSource, "CREATE TABLE things (PK BIGINT PRIMARY KEY, p_code VARCHAR(255), p_owner VARCHAR(255), p_date TIMESTAMP)")

        typeService = mock(TypeService)
        when(typeService.getAttributeDescriptor(anyString(), anyString())).thenThrow(new UnknownIdentifierException("missing"))
        attribute("code", "p_code", null)
        attribute("owner", null, "p_owner")

        persistenceUtil = new TestPersistenceUtil(dataSource)
        service = createService(persistenceUtil)
    }

    @AfterEach
    void tearDown() {
        execute(dataSource, "SHUTDOWN")
    }

    private EasyIndexServiceImpl createService(EasyPersistenceUtilImpl util) {
        def persistenceInfo = mock(TypeInfoMap)
        when(persistenceInfo.getItemTableName()).thenReturn("things")
        when(persistenceInfo.getItemTypeCode()).thenReturn(25000)
        def result = new EasyIndexServiceImpl() {
            @Override
            protected TypeInfoMap getPersistenceInfo(String typeCode) {
                persistenceInfo
            }
        }
        def generator = new EasySQLGeneratorImpl()
        generator.setEasyPersistenceUtil(util)
        result.setEasySQLGenerator(generator)
        result.setEasyPersistenceUtil(util)
        result.setTypeService(typeService)
        result
    }

    private AttributeDescriptorModel attribute(String qualifier, String column, String proposedColumn) {
        def descriptor = mock(AttributeDescriptorModel)
        def type = mock(AtomicTypeModel)
        when(type.getCode()).thenReturn("java.lang.String")
        when(descriptor.getAttributeType()).thenReturn(type)
        when(descriptor.getDatabaseColumn()).thenReturn(column)
        when(descriptor.getProposedDatabaseColumn()).thenReturn(proposedColumn)
        doReturn(descriptor).when(typeService).getAttributeDescriptor("Thing", qualifier)
        descriptor
    }

    private static ItemType type(String... indexes) {
        new ObjectMapper().readValue("{'code': 'Thing', 'indexes': [${indexes.join(',')}]}".replace("'", '"'), ItemType)
    }

    private static String read(Reader reader) throws IOException {
        def writer = new StringWriter()
        reader.transferTo(writer)
        writer.toString()
    }

    private static void execute(JDBCDataSource ds, String sql) {
        try (Connection conn = ds.getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(sql)
        } catch (SQLException exception) {
            throw new IllegalStateException(exception)
        }
    }

    private void insert(int pk, String code, String owner) {
        execute(dataSource, "INSERT INTO things (PK, p_code, p_owner) VALUES (${pk}, ${code}, ${owner})")
    }

    private Index find(String name) {
        persistenceUtil.readIndexes("things").stream().filter(index -> index.getName().equalsIgnoreCase(name)).findFirst().orElse(null)
    }

    @Test
    @DisplayName("creates indexes with their columns in order, only once")
    void createsIndexes() {
        def itemType = type(UNIQUE, "{'name': 'ownerIdx', 'keys': [{'attribute': 'owner'}, {'attribute': 'code'}]}")

        service.createIndexes(itemType)
        service.createIndexes(itemType)

        assertTrue(find("keyIdx_25000").isUnique())
        def index = find("ownerIdx_25000")
        assertFalse(index.isUnique())
        assertEquals(List.of("P_OWNER", "P_CODE"), Arrays.stream(index.getColumns()).map(column -> column.getName().toUpperCase()).toList())
        insert(1, "'a'", "'x'")
        insert(2, "'a'", "'y'")
        assertThrows(IllegalStateException) { insert(3, "'a'", "'x'") }
    }

    @Test
    @DisplayName("creates an index that is new in a later version")
    void laterVersion() {
        service.createIndexes(type())
        service.createIndexes(new ItemType())
        assertNull(find("keyIdx_25000"))

        service.createIndexes(type(UNIQUE))

        assertNotNull(find("keyIdx_25000"))
    }

    @Test
    @DisplayName("fails if there are duplicates, without their values in the message, and works after they are removed")
    void duplicates() {
        insert(1, "'secret'", "'x'")
        insert(2, "'secret'", "'x'")
        insert(3, "'empty'", "NULL")
        insert(4, "'empty'", "NULL")

        def exception = assertThrows(EasyExtensionTaskProcessingException) { service.createIndexes(type(UNIQUE)) }

        assertTrue(exception.getMessage().contains("keyIdx_25000") && exception.getMessage().contains("1 value(s)"), exception.getMessage())
        assertFalse(exception.getMessage().contains("secret"), exception.getMessage())
        assertNull(find("keyIdx_25000"))

        execute(dataSource, "DELETE FROM things WHERE PK = 2")
        service.createIndexes(type(UNIQUE))
        assertNotNull(find("keyIdx_25000"))
    }

    @Test
    @DisplayName("fails if the index exists with other columns or another uniqueness")
    void otherDefinition() {
        execute(dataSource, "CREATE INDEX keyIdx_25000 ON things (p_code, p_owner)")
        assertThrows(EasyExtensionTaskProcessingException) { service.createIndexes(type(UNIQUE)) }
        execute(dataSource, "DROP INDEX keyIdx_25000")
        execute(dataSource, "CREATE UNIQUE INDEX keyIdx_25000 ON things (p_owner, p_code)")
        assertThrows(EasyExtensionTaskProcessingException) { service.createIndexes(type(UNIQUE)) }
    }

    @Test
    @DisplayName("another node was faster")
    void anotherNodeWasFaster() {
        def other = createService(new TestPersistenceUtil(dataSource))
        persistenceUtil.beforeStatement = { other.createIndexes(type(UNIQUE)) }

        assertDoesNotThrow({ service.createIndexes(type(UNIQUE)) } as Executable)
        assertTrue(find("keyIdx_25000").isUnique())
    }

    @Test
    @DisplayName("fails if the database refuses the index")
    void refused() {
        persistenceUtil.beforeStatement = { throw new IllegalStateException("refused") }

        def exception = assertThrows(EasyExtensionTaskProcessingException) { service.createIndexes(type(UNIQUE)) }

        assertEquals("refused", exception.getCause().getMessage())
    }

    @Test
    @DisplayName("of two transactions that save the same key at the same time, exactly one succeeds")
    void parallelTransactions() throws Exception {
        service.createIndexes(type(UNIQUE))
        def barrier = new CyclicBarrier(2)
        try (def threads = Executors.newFixedThreadPool(2)) {
            List<Future<Boolean>> results = List.of(1, 2).stream().map(pk -> threads.submit((Callable<Boolean>) () -> {
                barrier.await()
                try {
                    insert(pk, "'same'", "'same'")
                    true
                } catch (IllegalStateException exception) {
                    false
                }
            })).toList()
            assertNotEquals(results.get(0).get(), results.get(1).get())
        }
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource(delimiter = '|', textBlock = """
            localized | {'name': 'i', 'keys': [{'attribute': 'localized'}]}
            no column | {'name': 'i', 'keys': [{'attribute': 'dynamic'}]}
            no column | {'name': 'i', 'keys': [{'attribute': 'props'}]}
            no attribute | {'name': 'i', 'keys': [{'attribute': 'unknown'}]}
            twice | {'name': 'i', 'keys': [{'attribute': 'code'}, {'attribute': 'code'}]}
            no name | {'keys': [{'attribute': 'code'}]}
            no name or no keys | {'name': 'i'}""", quoteCharacter = '#')
    @DisplayName("refuses a wrong definition before it creates another index")
    void mistakes(String message, String definition) {
        when(attribute("localized", "p_localized", null).getLocalized()).thenReturn(true)
        when(attribute("dynamic", "p_dynamic", null).getAttributeHandler()).thenReturn("handler")
        attribute("props", null, null)

        def exception = assertThrows(EasyExtensionTaskProcessingException) { service.createIndexes(type(UNIQUE, definition)) }

        assertTrue(exception.getMessage().contains(message), exception.getMessage())
        assertNull(find("keyIdx_25000"))
    }
}
