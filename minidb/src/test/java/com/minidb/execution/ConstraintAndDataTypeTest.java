package com.minidb.execution;

import com.minidb.sql.ast.AST.Statement;
import com.minidb.sql.lexer.Lexer;
import com.minidb.sql.parser.Parser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

class ConstraintAndDataTypeTest {
    private static final String TEST_ROOT = "test_constraints_data";
    private ExecutionEngine engine;

    @BeforeEach
    void setUp() throws Exception {
        deleteDir(new File(TEST_ROOT));
        engine = new ExecutionEngine(TEST_ROOT);
        // Create and use test database
        execute("CREATE DATABASE testdb;");
        execute("USE testdb;");
    }

    @AfterEach
    void tearDown() {
        if (engine != null) {
            engine.close();
        }
        deleteDir(new File(TEST_ROOT));
    }

    private void deleteDir(File dir) {
        if (dir.exists()) {
            File[] files = dir.listFiles();
            if (files != null) {
                for (File f : files) {
                    if (f.isDirectory()) deleteDir(f);
                    else f.delete();
                }
            }
            dir.delete();
        }
    }

    private String execute(String sql) throws Exception {
        Lexer lexer = new Lexer(sql);
        Parser parser = new Parser(lexer);
        Statement stmt = parser.parseStatement();
        return engine.execute(stmt);
    }

    @Test
    void testPrimaryKeyAndNotNullConstraints() throws Exception {
        execute("CREATE TABLE users (id INT PRIMARY KEY, name VARCHAR(255) NOT NULL, active BOOLEAN);");

        // Valid inserts
        execute("INSERT INTO users VALUES (1, 'Alice', TRUE);");
        execute("INSERT INTO users VALUES (2, 'Bob', FALSE);");

        // Duplicate primary key
        RuntimeException pkException = assertThrows(RuntimeException.class, () ->
                execute("INSERT INTO users VALUES (1, 'Charlie', TRUE);"));
        assertTrue(pkException.getMessage().contains("Duplicate entry '1' for key 'PRIMARY'"));

        // NULL in primary key
        RuntimeException nullPkException = assertThrows(RuntimeException.class, () ->
                execute("INSERT INTO users VALUES (NULL, 'Dave', TRUE);"));
        assertTrue(nullPkException.getMessage().contains("Column 'id' cannot be null"));

        // NULL in NOT NULL column
        RuntimeException nullColException = assertThrows(RuntimeException.class, () ->
                execute("INSERT INTO users VALUES (3, NULL, TRUE);"));
        assertTrue(nullColException.getMessage().contains("Column 'name' cannot be null"));
    }

    @Test
    void testMultiplePrimaryKeysRejected() {
        RuntimeException ex = assertThrows(RuntimeException.class, () ->
                execute("CREATE TABLE items (id INT PRIMARY KEY, code VARCHAR(50) PRIMARY KEY);"));
        assertTrue(ex.getMessage().contains("Table can have at most one PRIMARY KEY"));
    }

    @Test
    void testMysqlDataTypesAndLowercase() throws Exception {
        // Test lowercase keywords and MySQL types: varchar, integer, bool, int, text
        execute("create table products (pid integer primary key, title varchar(100) not null, in_stock bool, details text);");
        execute("insert into products values (101, 'Mechanical Keyboard', true, 'RGB backlit');");

        String result = execute("select pid, title, in_stock from products;");
        assertTrue(result.contains("101 | Mechanical Keyboard | true"));
    }

    @Test
    void testConstraintPersistenceAcrossRestart() throws Exception {
        execute("CREATE TABLE inventory (sku INT PRIMARY KEY, tag VARCHAR(50) NOT NULL);");
        execute("INSERT INTO inventory VALUES (999, 'Gadget');");

        // Simulate engine shutdown & reboot
        engine.close();
        engine = new ExecutionEngine(TEST_ROOT);
        execute("USE testdb;");

        // PK uniqueness must still be enforced from disk metadata
        RuntimeException dupEx = assertThrows(RuntimeException.class, () ->
                execute("INSERT INTO inventory VALUES (999, 'Another Gadget');"));
        assertTrue(dupEx.getMessage().contains("Duplicate entry '999' for key 'PRIMARY'"));

        // NOT NULL must still be enforced from disk metadata
        RuntimeException nullEx = assertThrows(RuntimeException.class, () ->
                execute("INSERT INTO inventory VALUES (1000, NULL);"));
        assertTrue(nullEx.getMessage().contains("Column 'tag' cannot be null"));
    }
}
