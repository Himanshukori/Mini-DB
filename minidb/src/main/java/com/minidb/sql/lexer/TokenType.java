package com.minidb.sql.lexer;

public enum TokenType {
    // Keywords
    SELECT, FROM, WHERE, INSERT, INTO, VALUES, UPDATE, SET, DELETE, 
    CREATE, TABLE, INDEX, ON, EXPLAIN, TRACE, OFF,
    DATABASE, DATABASES, SHOW, USE,
    PRIMARY, KEY, NOT,
    
    // Data Types
    INT, INTEGER, TEXT, BOOLEAN, BOOL, VARCHAR,
    TRUE, FALSE, NULL,
    
    // Identifiers and Literals
    IDENTIFIER, 
    INTEGER_LITERAL, 
    STRING_LITERAL,
    
    // Operators
    EQUALS,         // =
    NOT_EQUALS,     // !=
    LESS_THAN,      // <
    LESS_EQUAL,     // <=
    GREATER_THAN,   // >
    GREATER_EQUAL,  // >=
    
    // Punctuation
    COMMA,          // ,
    SEMICOLON,      // ;
    LEFT_PAREN,     // (
    RIGHT_PAREN,    // )
    ASTERISK,       // *
    
    EOF,
    ILLEGAL
}
