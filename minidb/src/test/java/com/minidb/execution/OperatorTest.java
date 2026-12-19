package com.minidb.execution;

import com.minidb.catalog.Catalog;
import com.minidb.record.Column;
import com.minidb.record.DataType;
import com.minidb.record.Schema;
import com.minidb.record.Tuple;
import com.minidb.sql.ast.AST.BinaryExpression;
import com.minidb.sql.ast.AST.IdentifierExpression;
import com.minidb.sql.ast.AST.LiteralExpression;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class OperatorTest {
    private static final String DB_DIR = "test_exec_dir";
    private Catalog catalog;

    @BeforeEach
    void setUp() throws Exception {
        new File(DB_DIR).mkdirs();
        catalog = new Catalog(DB_DIR);
        
        Schema schema = new Schema(List.of(
                new Column("id", DataType.INT),
                new Column("name", DataType.TEXT)
        ));
        catalog.createTable("users", schema);
    }

    @AfterEach
    void tearDown() {
        if (catalog != null) {
            catalog.close();
        }
        File dir = new File(DB_DIR);
        if (dir.exists()) {
            for (File file : dir.listFiles()) file.delete();
            dir.delete();
        }
    }

    @Test
    void testExecutionPipeline() throws Exception {
        // --- 1. INSERT DATA ---
        InsertOperator insert1 = new InsertOperator(catalog, "users", List.of(
                new LiteralExpression(10, DataType.INT),
                new LiteralExpression("Alice", DataType.TEXT)
        ));
        insert1.open();
        assertEquals(1, insert1.next().getValues().get(0)); // 1 row affected
        insert1.close();

        InsertOperator insert2 = new InsertOperator(catalog, "users", List.of(
                new LiteralExpression(20, DataType.INT),
                new LiteralExpression("Bob", DataType.TEXT)
        ));
        insert2.open();
        insert2.next();
        insert2.close();

        // --- 2. EXECUTE QUERY: SELECT name FROM users WHERE id = 20; ---
        
        Schema usersSchema = catalog.getTable("users").getSchema();
        
        // Step 1: Scan the table
        Operator scan = new SeqScanOperator(catalog, "users");
        
        // Step 2: Filter the tuples (id = 20)
        BinaryExpression filterExpr = new BinaryExpression(
                new IdentifierExpression("id"),
                "=",
                new LiteralExpression(20, DataType.INT)
        );
        Operator filter = new FilterOperator(scan, filterExpr, usersSchema);
        
        // Step 3: Project the result (keep only 'name')
        Operator projection = new ProjectionOperator(filter, List.of("name"), usersSchema);
        
        // Run the pipeline!
        projection.open();
        
        // The first Tuple we get should be Bob
        Tuple result = projection.next();
        assertEquals("Bob", result.getValues().get(0));
        
        // The pipeline should now be empty
        assertNull(projection.next()); 
        
        projection.close();
    }
}
