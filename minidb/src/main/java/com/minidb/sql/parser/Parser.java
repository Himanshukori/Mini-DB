package com.minidb.sql.parser;

import com.minidb.record.DataType;
import com.minidb.sql.ast.AST.*;
import com.minidb.sql.lexer.Lexer;
import com.minidb.sql.lexer.Token;
import com.minidb.sql.lexer.TokenType;

import java.util.ArrayList;
import java.util.List;

/**
 * A hand-written recursive-descent SQL Parser.
 */
public class Parser {
    private final Lexer lexer;
    private Token currentToken;
    private Token peekToken;

    public Parser(Lexer lexer) {
        this.lexer = lexer;
        // Load the first two tokens
        nextToken();
        nextToken();
    }

    private void nextToken() {
        currentToken = peekToken;
        peekToken = lexer.nextToken();
    }

    private boolean currentTokenIs(TokenType type) {
        return currentToken.type() == type;
    }

    private boolean peekTokenIs(TokenType type) {
        return peekToken.type() == type;
    }

    private boolean expectPeek(TokenType type) {
        if (peekTokenIs(type)) {
            nextToken();
            return true;
        } else {
            throw new IllegalArgumentException("Expected next token to be " + type + ", got " + peekToken.type());
        }
    }

    public Statement parseStatement() {
        switch (currentToken.type()) {
            case CREATE:
                return parseCreateStatement();
            case SHOW:
                return parseShowStatement();
            case USE:
                return parseUseStatement();
            case INSERT:
                return parseInsertStatement();
            case SELECT:
                return parseSelectStatement();
            case UPDATE:
                return parseUpdateStatement();
            case DELETE:
                return parseDeleteStatement();
            case EXPLAIN:
                return parseExplainStatement();
            case TRACE:
                return parseTraceStatement();
            default:
                throw new IllegalArgumentException("Unsupported statement starting with: " + currentToken.type());
        }
    }

    private Statement parseShowStatement() {
        expectPeek(TokenType.DATABASES);
        if (peekTokenIs(TokenType.SEMICOLON)) nextToken();
        return new ShowDatabasesStatement();
    }

    private Statement parseUseStatement() {
        if (peekTokenIs(TokenType.DATABASE)) {
            nextToken();
        }
        expectPeek(TokenType.IDENTIFIER);
        String dbName = currentToken.literal();
        if (peekTokenIs(TokenType.SEMICOLON)) nextToken();
        return new UseDatabaseStatement(dbName);
    }

    private Statement parseCreateStatement() {
        if (peekTokenIs(TokenType.DATABASE)) {
            return parseCreateDatabaseStatement();
        } else if (peekTokenIs(TokenType.TABLE)) {
            return parseCreateTableStatement();
        } else if (peekTokenIs(TokenType.INDEX)) {
            return parseCreateIndexStatement();
        }
        throw new IllegalArgumentException("Expected DATABASE, TABLE or INDEX after CREATE");
    }

    private Statement parseCreateDatabaseStatement() {
        expectPeek(TokenType.DATABASE);
        expectPeek(TokenType.IDENTIFIER);
        String dbName = currentToken.literal();
        if (peekTokenIs(TokenType.SEMICOLON)) nextToken();
        return new CreateDatabaseStatement(dbName);
    }

    private Statement parseCreateTableStatement() {
        expectPeek(TokenType.TABLE);
        expectPeek(TokenType.IDENTIFIER);
        String tableName = currentToken.literal();
        
        expectPeek(TokenType.LEFT_PAREN);
        
        List<ColumnDefinition> columns = new ArrayList<>();
        
        while (!peekTokenIs(TokenType.RIGHT_PAREN)) {
            expectPeek(TokenType.IDENTIFIER);
            String columnName = currentToken.literal();
            
            nextToken(); // Should be INT, INTEGER, VARCHAR, TEXT, BOOLEAN, or BOOL
            DataType type;
            if (currentTokenIs(TokenType.INT) || currentTokenIs(TokenType.INTEGER)) {
                type = DataType.INT;
                if (peekTokenIs(TokenType.LEFT_PAREN)) {
                    nextToken(); // consume '('
                    expectPeek(TokenType.INTEGER_LITERAL);
                    expectPeek(TokenType.RIGHT_PAREN);
                }
            } else if (currentTokenIs(TokenType.VARCHAR)) {
                type = DataType.VARCHAR;
                if (peekTokenIs(TokenType.LEFT_PAREN)) {
                    nextToken(); // consume '('
                    expectPeek(TokenType.INTEGER_LITERAL);
                    expectPeek(TokenType.RIGHT_PAREN);
                }
            } else if (currentTokenIs(TokenType.TEXT)) {
                type = DataType.TEXT;
            } else if (currentTokenIs(TokenType.BOOLEAN) || currentTokenIs(TokenType.BOOL)) {
                type = DataType.BOOLEAN;
            } else {
                throw new IllegalArgumentException("Unsupported data type: " + currentToken.literal());
            }
            
            boolean isPk = false;
            boolean isNotNull = false;
            
            while (peekTokenIs(TokenType.PRIMARY) || peekTokenIs(TokenType.NOT)) {
                if (peekTokenIs(TokenType.PRIMARY)) {
                    nextToken(); // consume PRIMARY
                    expectPeek(TokenType.KEY);
                    isPk = true;
                    isNotNull = true; // PRIMARY KEY implies NOT NULL
                } else if (peekTokenIs(TokenType.NOT)) {
                    nextToken(); // consume NOT
                    expectPeek(TokenType.NULL);
                    isNotNull = true;
                }
            }
            
            columns.add(new ColumnDefinition(columnName, type, isPk, isNotNull));
            
            if (peekTokenIs(TokenType.COMMA)) {
                nextToken();
            }
        }
        
        expectPeek(TokenType.RIGHT_PAREN);
        
        if (peekTokenIs(TokenType.SEMICOLON)) {
            nextToken();
        }
        
        return new CreateTableStatement(tableName, columns);
    }
    
    private Statement parseCreateIndexStatement() {
        expectPeek(TokenType.INDEX);
        expectPeek(TokenType.IDENTIFIER);
        String indexName = currentToken.literal();
        
        expectPeek(TokenType.ON);
        expectPeek(TokenType.IDENTIFIER);
        String tableName = currentToken.literal();
        
        expectPeek(TokenType.LEFT_PAREN);
        expectPeek(TokenType.IDENTIFIER);
        String columnName = currentToken.literal();
        expectPeek(TokenType.RIGHT_PAREN);
        
        if (peekTokenIs(TokenType.SEMICOLON)) {
            nextToken();
        }
        
        return new CreateIndexStatement(indexName, tableName, columnName);
    }

    private Statement parseInsertStatement() {
        expectPeek(TokenType.INTO);
        expectPeek(TokenType.IDENTIFIER);
        String tableName = currentToken.literal();
        
        expectPeek(TokenType.VALUES);
        expectPeek(TokenType.LEFT_PAREN);
        
        List<Expression> values = new ArrayList<>();
        
        while (!peekTokenIs(TokenType.RIGHT_PAREN)) {
            nextToken();
            values.add(parseExpression());
            
            if (peekTokenIs(TokenType.COMMA)) {
                nextToken();
            }
        }
        
        expectPeek(TokenType.RIGHT_PAREN);
        
        if (peekTokenIs(TokenType.SEMICOLON)) {
            nextToken();
        }
        
        return new InsertStatement(tableName, values);
    }

    private Statement parseSelectStatement() {
        List<String> columns = new ArrayList<>();
        
        nextToken();
        
        if (currentTokenIs(TokenType.ASTERISK)) {
            columns.add("*");
        } else {
            while (!currentTokenIs(TokenType.FROM)) {
                if (currentTokenIs(TokenType.IDENTIFIER)) {
                    columns.add(currentToken.literal());
                }
                if (peekTokenIs(TokenType.COMMA)) {
                    nextToken();
                } else if (peekTokenIs(TokenType.FROM)) {
                    // done
                }
                nextToken();
            }
            // back track 1 because loop ended on FROM but next expectPeek needs it.
            // Wait, we consumed it.
            // Let's rewrite this part simply:
        }
        
        if (!currentTokenIs(TokenType.FROM)) {
             expectPeek(TokenType.FROM);
        }
        
        expectPeek(TokenType.IDENTIFIER);
        String tableName = currentToken.literal();
        
        Expression whereClause = null;
        if (peekTokenIs(TokenType.WHERE)) {
            nextToken(); // WHERE
            nextToken(); // start of expr
            whereClause = parseBinaryExpression();
        }
        
        if (peekTokenIs(TokenType.SEMICOLON)) {
            nextToken();
        }
        
        return new SelectStatement(columns, tableName, whereClause);
    }
    
    private Statement parseUpdateStatement() {
        expectPeek(TokenType.IDENTIFIER);
        String tableName = currentToken.literal();
        
        expectPeek(TokenType.SET);
        expectPeek(TokenType.IDENTIFIER);
        String colName = currentToken.literal();
        
        expectPeek(TokenType.EQUALS);
        nextToken();
        Expression value = parseExpression();
        
        Expression whereClause = null;
        if (peekTokenIs(TokenType.WHERE)) {
            nextToken(); // WHERE
            nextToken(); // start of expr
            whereClause = parseBinaryExpression();
        }
        
        if (peekTokenIs(TokenType.SEMICOLON)) {
            nextToken();
        }
        
        return new UpdateStatement(tableName, colName, value, whereClause);
    }
    
    private Statement parseDeleteStatement() {
        expectPeek(TokenType.FROM);
        expectPeek(TokenType.IDENTIFIER);
        String tableName = currentToken.literal();
        
        Expression whereClause = null;
        if (peekTokenIs(TokenType.WHERE)) {
            nextToken(); // WHERE
            nextToken(); // start of expr
            whereClause = parseBinaryExpression();
        }
        
        if (peekTokenIs(TokenType.SEMICOLON)) {
            nextToken();
        }
        
        return new DeleteStatement(tableName, whereClause);
    }
    
    private Statement parseExplainStatement() {
        nextToken();
        Statement stmt = parseStatement();
        return new ExplainStatement(stmt);
    }
    
    private Statement parseTraceStatement() {
        if (peekTokenIs(TokenType.ON)) {
            nextToken();
            if (peekTokenIs(TokenType.SEMICOLON)) nextToken();
            return new TraceStatement(true);
        } else if (peekTokenIs(TokenType.OFF)) {
            nextToken();
            if (peekTokenIs(TokenType.SEMICOLON)) nextToken();
            return new TraceStatement(false);
        }
        throw new IllegalArgumentException("Expected ON or OFF after TRACE");
    }
    
    // Very simple expression parser for basic conditions: `id = 10`
    private Expression parseBinaryExpression() {
        Expression left = parseExpression();
        nextToken();
        String operator = currentToken.literal();
        nextToken();
        Expression right = parseExpression();
        return new BinaryExpression(left, operator, right);
    }
    
    private Expression parseExpression() {
        switch (currentToken.type()) {
            case IDENTIFIER:
                return new IdentifierExpression(currentToken.literal());
            case INTEGER_LITERAL:
                return new LiteralExpression(Integer.parseInt(currentToken.literal()), DataType.INT);
            case STRING_LITERAL:
                return new LiteralExpression(currentToken.literal(), DataType.TEXT);
            case TRUE:
                return new LiteralExpression(true, DataType.BOOLEAN);
            case FALSE:
                return new LiteralExpression(false, DataType.BOOLEAN);
            case NULL:
                return new LiteralExpression(null, null);
            default:
                throw new IllegalArgumentException("Unexpected token in expression: " + currentToken.type());
        }
    }
}
