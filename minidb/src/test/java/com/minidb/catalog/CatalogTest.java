package com.minidb.catalog;

import com.minidb.record.Column;
import com.minidb.record.DataType;
import com.minidb.record.Schema;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class CatalogTest {

    private static final String DB_DIR = "test_db_dir";
    private Catalog catalog;

    @BeforeEach
    void setUp() {
        new File(DB_DIR).mkdirs();
        catalog = new Catalog(DB_DIR);
    }

    @AfterEach
    void tearDown() {
        if (catalog != null) {
            catalog.close();
        }
        // Cleanup test directory
        File dir = new File(DB_DIR);
        if (dir.exists()) {
            for (File file : dir.listFiles()) {
                file.delete();
            }
            dir.delete();
        }
    }

    @Test
    void testCatalogPersistence() throws IOException {
        // Create table
        Schema schema = new Schema(List.of(
                new Column("id", DataType.INT),
                new Column("name", DataType.TEXT)
        ));
        catalog.createTable("users", schema);
        
        // Create index
        catalog.createIndex("idx_users_id", "users", List.of("id"));

        // Simulate Database Restart by creating a new Catalog instance
        Catalog restartedCatalog = new Catalog(DB_DIR);

        // Verify Table survived
        TableMetadata usersTable = restartedCatalog.getTable("users");
        assertNotNull(usersTable);
        assertEquals("users", usersTable.getTableName());
        assertEquals(2, usersTable.getSchema().getColumnCount());
        assertEquals("name", usersTable.getSchema().getColumns().get(1).name());

        // Verify Index survived
        IndexMetadata index = restartedCatalog.getIndex("idx_users_id");
        assertNotNull(index);
        assertEquals("idx_users_id", index.getIndexName());
        assertEquals("users", index.getTableName());
        assertEquals("id", index.getIndexedColumns().get(0));
        
        // Verify physical connection survived (HeapFile is not null)
        assertNotNull(usersTable.getHeapFile());
        
        restartedCatalog.close();
    }
}
