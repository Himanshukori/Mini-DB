package com.minidb.cli;

import com.minidb.execution.ExecutionEngine;
import com.minidb.sql.ast.AST.Statement;
import com.minidb.sql.lexer.Lexer;
import com.minidb.sql.parser.Parser;

import java.util.Scanner;

public class CliShell {
    private final ExecutionEngine engine;

    public CliShell() {
        this(new ExecutionEngine("data"));
    }

    public CliShell(ExecutionEngine engine) {
        this.engine = engine;
    }

    public String getPrompt() {
        String db = engine.getCurrentDbName();
        if (db == null || db.isEmpty()) {
            return "MiniDB> ";
        }
        return "MiniDB>" + db + " ";
    }

    public void start() {
        Scanner scanner = new Scanner(System.in);
        System.out.println("Welcome to MiniDB CLI. Type '.exit' to quit.");

        while (true) {
            System.out.print(getPrompt());
            if (!scanner.hasNextLine()) break;

            String input = scanner.nextLine().trim();
            if (input.isEmpty()) continue;

            if (input.equalsIgnoreCase(".exit") || input.equalsIgnoreCase("exit")) {
                System.out.println("Goodbye!");
                break;
            }

            try {
                // 1. Lexing & Parsing
                Lexer lexer = new Lexer(input);
                Parser parser = new Parser(lexer);
                Statement statement = parser.parseStatement();
                
                // 2. Execution
                String result = engine.execute(statement);
                System.out.println(result);
                
            } catch (Exception e) {
                System.err.println("Error: " + e.getMessage());
            }
        }
        scanner.close();
    }
}
