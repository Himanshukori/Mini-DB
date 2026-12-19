package com.minidb.sql.lexer;

import java.util.HashMap;
import java.util.Map;

/**
 * The Lexer converts a raw SQL string into a stream of Tokens.
 */
public class Lexer {
    private final String input;
    private int position; // current position in input (points to current char)
    private int readPosition; // current reading position in input (after current char)
    private char ch; // current char under examination

    private static final Map<String, TokenType> KEYWORDS = new HashMap<>();
    
    static {
        KEYWORDS.put("SELECT", TokenType.SELECT);
        KEYWORDS.put("FROM", TokenType.FROM);
        KEYWORDS.put("WHERE", TokenType.WHERE);
        KEYWORDS.put("INSERT", TokenType.INSERT);
        KEYWORDS.put("INTO", TokenType.INTO);
        KEYWORDS.put("VALUES", TokenType.VALUES);
        KEYWORDS.put("UPDATE", TokenType.UPDATE);
        KEYWORDS.put("SET", TokenType.SET);
        KEYWORDS.put("DELETE", TokenType.DELETE);
        KEYWORDS.put("CREATE", TokenType.CREATE);
        KEYWORDS.put("TABLE", TokenType.TABLE);
        KEYWORDS.put("INDEX", TokenType.INDEX);
        KEYWORDS.put("ON", TokenType.ON);
        KEYWORDS.put("EXPLAIN", TokenType.EXPLAIN);
        KEYWORDS.put("TRACE", TokenType.TRACE);
        KEYWORDS.put("OFF", TokenType.OFF);
        KEYWORDS.put("INT", TokenType.INT);
        KEYWORDS.put("TEXT", TokenType.TEXT);
        KEYWORDS.put("BOOLEAN", TokenType.BOOLEAN);
        KEYWORDS.put("TRUE", TokenType.TRUE);
        KEYWORDS.put("FALSE", TokenType.FALSE);
        KEYWORDS.put("DATABASE", TokenType.DATABASE);
        KEYWORDS.put("DATABASES", TokenType.DATABASES);
        KEYWORDS.put("SHOW", TokenType.SHOW);
        KEYWORDS.put("USE", TokenType.USE);
        KEYWORDS.put("PRIMARY", TokenType.PRIMARY);
        KEYWORDS.put("KEY", TokenType.KEY);
        KEYWORDS.put("NOT", TokenType.NOT);
        KEYWORDS.put("NULL", TokenType.NULL);
        KEYWORDS.put("VARCHAR", TokenType.VARCHAR);
        KEYWORDS.put("INTEGER", TokenType.INTEGER);
        KEYWORDS.put("BOOL", TokenType.BOOL);
    }

    public Lexer(String input) {
        this.input = input;
        readChar();
    }

    private void readChar() {
        if (readPosition >= input.length()) {
            ch = 0; // EOF
        } else {
            ch = input.charAt(readPosition);
        }
        position = readPosition;
        readPosition++;
    }

    private char peekChar() {
        if (readPosition >= input.length()) {
            return 0;
        }
        return input.charAt(readPosition);
    }

    public Token nextToken() {
        skipWhitespace();
        
        Token tok;
        switch (ch) {
            case '=':
                tok = new Token(TokenType.EQUALS, "=");
                break;
            case '!':
                if (peekChar() == '=') {
                    readChar();
                    tok = new Token(TokenType.NOT_EQUALS, "!=");
                } else {
                    tok = new Token(TokenType.ILLEGAL, String.valueOf(ch));
                }
                break;
            case '<':
                if (peekChar() == '=') {
                    readChar();
                    tok = new Token(TokenType.LESS_EQUAL, "<=");
                } else {
                    tok = new Token(TokenType.LESS_THAN, "<");
                }
                break;
            case '>':
                if (peekChar() == '=') {
                    readChar();
                    tok = new Token(TokenType.GREATER_EQUAL, ">=");
                } else {
                    tok = new Token(TokenType.GREATER_THAN, ">");
                }
                break;
            case ';':
                tok = new Token(TokenType.SEMICOLON, ";");
                break;
            case ',':
                tok = new Token(TokenType.COMMA, ",");
                break;
            case '(':
                tok = new Token(TokenType.LEFT_PAREN, "(");
                break;
            case ')':
                tok = new Token(TokenType.RIGHT_PAREN, ")");
                break;
            case '*':
                tok = new Token(TokenType.ASTERISK, "*");
                break;
            case '\'':
                tok = new Token(TokenType.STRING_LITERAL, readString());
                break;
            case 0:
                tok = new Token(TokenType.EOF, "");
                break;
            default:
                if (isLetter(ch)) {
                    String literal = readIdentifier();
                    TokenType type = TokenType.IDENTIFIER;
                    // Only recognize keywords if they are strictly ALL UPPERCASE or strictly all lowercase
                    if (literal.equals(literal.toUpperCase()) || literal.equals(literal.toLowerCase())) {
                        type = KEYWORDS.getOrDefault(literal.toUpperCase(), TokenType.IDENTIFIER);
                    }
                    return new Token(type, literal); // Return directly to avoid double readChar
                } else if (isDigit(ch)) {
                    return new Token(TokenType.INTEGER_LITERAL, readNumber());
                } else {
                    tok = new Token(TokenType.ILLEGAL, String.valueOf(ch));
                }
        }

        readChar();
        return tok;
    }

    private void skipWhitespace() {
        while (ch == ' ' || ch == '\t' || ch == '\n' || ch == '\r') {
            readChar();
        }
    }

    private String readIdentifier() {
        int start = position;
        while (isLetter(ch) || isDigit(ch) || ch == '_') {
            readChar();
        }
        return input.substring(start, position);
    }

    private String readNumber() {
        int start = position;
        while (isDigit(ch)) {
            readChar();
        }
        return input.substring(start, position);
    }

    private String readString() {
        readChar(); // consume opening quote
        int start = position;
        while (ch != '\'' && ch != 0) {
            readChar();
        }
        String str = input.substring(start, position);
        // We do NOT readChar() here because nextToken() handles it for standard tokens, 
        // wait, we DO need to consume the closing quote because nextToken will readChar() right after the switch.
        // The switch break causes readChar() to be called. So ch will become the char AFTER the quote. This is correct.
        return str;
    }

    private boolean isLetter(char c) {
        return ('a' <= c && c <= 'z') || ('A' <= c && c <= 'Z');
    }

    private boolean isDigit(char c) {
        return '0' <= c && c <= '9';
    }
}
