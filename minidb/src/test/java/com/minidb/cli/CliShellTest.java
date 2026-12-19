package com.minidb.cli;

import com.minidb.execution.ExecutionEngine;
import com.minidb.sql.ast.AST.CreateDatabaseStatement;
import com.minidb.sql.ast.AST.UseDatabaseStatement;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CliShellTest {
    private static final String TEST_ROOT = "test_cli_data";
    private ExecutionEngine engine;
    private CliShell cliShell;

    @BeforeEach
    void setUp() {
        deleteDir(new File(TEST_ROOT));
        engine = new ExecutionEngine(TEST_ROOT);
        cliShell = new CliShell(engine);
    }

    @AfterEach
    void tearDown() {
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

    @Test
    void testPromptWithoutDatabase() {
        assertEquals("MiniDB> ", cliShell.getPrompt());
    }

    @Test
    void testPromptWithActiveDatabase() throws Exception {
        engine.execute(new CreateDatabaseStatement("testdb"));
        engine.execute(new UseDatabaseStatement("testdb"));

        assertEquals("MiniDB>testdb ", cliShell.getPrompt());

        // Switch to another database
        engine.execute(new CreateDatabaseStatement("production"));
        engine.execute(new UseDatabaseStatement("production"));

        assertEquals("MiniDB>production ", cliShell.getPrompt());
    }

    @Test
    void testPromptRetainedOnFailedUse() throws Exception {
        engine.execute(new CreateDatabaseStatement("mydb"));
        engine.execute(new UseDatabaseStatement("mydb"));
        assertEquals("MiniDB>mydb ", cliShell.getPrompt());

        assertThrows(RuntimeException.class, () -> engine.execute(new UseDatabaseStatement("ghostdb")));
        assertEquals("MiniDB>mydb ", cliShell.getPrompt());
    }
}
