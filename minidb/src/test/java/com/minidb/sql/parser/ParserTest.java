package com.minidb.sql.parser;

import com.minidb.sql.ast.AST.*;
import com.minidb.sql.lexer.Lexer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParserTest {

    @Test
    void testParseCreateTable() {
        String input = "CREATE TABLE users (id INT, name TEXT);";
        Parser parser = new Parser(new Lexer(input));
        
        Statement stmt = parser.parseStatement();
        assertTrue(stmt instanceof CreateTableStatement);
        
        CreateTableStatement createTable = (CreateTableStatement) stmt;
        assertEquals("users", createTable.tableName());
        assertEquals(2, createTable.columns().size());
        assertEquals("id", createTable.columns().get(0).name());
        assertEquals("name", createTable.columns().get(1).name());
    }

    @Test
    void testParseInsert() {
        String input = "INSERT INTO users VALUES (42, 'Alice');";
        Parser parser = new Parser(new Lexer(input));
        
        Statement stmt = parser.parseStatement();
        assertTrue(stmt instanceof InsertStatement);
        
        InsertStatement insert = (InsertStatement) stmt;
        assertEquals("users", insert.tableName());
        assertEquals(2, insert.values().size());
        
        LiteralExpression val1 = (LiteralExpression) insert.values().get(0);
        assertEquals(42, val1.value());
        
        LiteralExpression val2 = (LiteralExpression) insert.values().get(1);
        assertEquals("Alice", val2.value());
    }
    
    @Test
    void testParseSelect() {
        String input = "SELECT id FROM users WHERE id = 10;";
        Parser parser = new Parser(new Lexer(input));
        
        Statement stmt = parser.parseStatement();
        assertTrue(stmt instanceof SelectStatement);
        
        SelectStatement select = (SelectStatement) stmt;
        assertEquals("users", select.tableName());
        assertEquals(1, select.columns().size());
        assertEquals("id", select.columns().get(0));
        
        BinaryExpression where = (BinaryExpression) select.whereClause();
        assertEquals("=", where.operator());
        
        IdentifierExpression left = (IdentifierExpression) where.left();
        assertEquals("id", left.name());
        
        LiteralExpression right = (LiteralExpression) where.right();
        assertEquals(10, right.value());
    }
}
