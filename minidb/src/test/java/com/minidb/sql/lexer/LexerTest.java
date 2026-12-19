package com.minidb.sql.lexer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LexerTest {

    @Test
    void testNextToken() {
        String input = "SELECT id, name FROM users WHERE id >= 10;";
        Lexer lexer = new Lexer(input);

        Token[] expectedTokens = {
                new Token(TokenType.SELECT, "SELECT"),
                new Token(TokenType.IDENTIFIER, "id"),
                new Token(TokenType.COMMA, ","),
                new Token(TokenType.IDENTIFIER, "name"),
                new Token(TokenType.FROM, "FROM"),
                new Token(TokenType.IDENTIFIER, "users"),
                new Token(TokenType.WHERE, "WHERE"),
                new Token(TokenType.IDENTIFIER, "id"),
                new Token(TokenType.GREATER_EQUAL, ">="),
                new Token(TokenType.INTEGER_LITERAL, "10"),
                new Token(TokenType.SEMICOLON, ";"),
                new Token(TokenType.EOF, "")
        };

        for (Token expected : expectedTokens) {
            Token token = lexer.nextToken();
            assertEquals(expected.type(), token.type());
            assertEquals(expected.literal(), token.literal());
        }
    }
    
    @Test
    void testStringLiterals() {
        String input = "INSERT INTO table VALUES ('Alice');";
        Lexer lexer = new Lexer(input);
        
        lexer.nextToken(); // INSERT
        lexer.nextToken(); // INTO
        lexer.nextToken(); // table
        lexer.nextToken(); // VALUES
        lexer.nextToken(); // (
        Token str = lexer.nextToken();
        
        assertEquals(TokenType.STRING_LITERAL, str.type());
        assertEquals("Alice", str.literal());
    }
}
