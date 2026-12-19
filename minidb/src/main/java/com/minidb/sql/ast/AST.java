package com.minidb.sql.ast;

import com.minidb.record.DataType;
import java.util.List;

/**
 * Contains the Abstract Syntax Tree (AST) node definitions using Java 17 records.
 */
public interface AST {

    sealed interface Statement extends AST 
        permits SelectStatement, InsertStatement, UpdateStatement, DeleteStatement, 
                CreateTableStatement, CreateIndexStatement, ExplainStatement, TraceStatement,
                CreateDatabaseStatement, ShowDatabasesStatement, UseDatabaseStatement {}

    sealed interface Expression extends AST 
        permits BinaryExpression, IdentifierExpression, LiteralExpression {}

    // Multi-Database Statements
    record CreateDatabaseStatement(String dbName) implements Statement {}
    record ShowDatabasesStatement() implements Statement {}
    record UseDatabaseStatement(String dbName) implements Statement {}

    // Statements
    record SelectStatement(List<String> columns, String tableName, Expression whereClause) implements Statement {}
    
    record InsertStatement(String tableName, List<Expression> values) implements Statement {}
    
    record UpdateStatement(String tableName, String columnName, Expression value, Expression whereClause) implements Statement {}
    
    record DeleteStatement(String tableName, Expression whereClause) implements Statement {}
    
    record ColumnDefinition(String name, DataType type, boolean isPrimaryKey, boolean isNotNull) {
        public ColumnDefinition(String name, DataType type) {
            this(name, type, false, false);
        }
    }
    record CreateTableStatement(String tableName, List<ColumnDefinition> columns) implements Statement {}
    
    record CreateIndexStatement(String indexName, String tableName, String columnName) implements Statement {}
    
    record ExplainStatement(Statement statement) implements Statement {}
    
    record TraceStatement(boolean on) implements Statement {}

    // Expressions
    record BinaryExpression(Expression left, String operator, Expression right) implements Expression {}
    record IdentifierExpression(String name) implements Expression {}
    record LiteralExpression(Object value, DataType type) implements Expression {}
}
