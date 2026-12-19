package com.minidb;

import com.minidb.cli.CliShell;

/**
 * Main entry point for the MiniDB executable.
 */
public class MiniDbApplication {
    public static void main(String[] args) {
        System.out.println("Starting MiniDB...");
        
        // In the future, parse args for the database file path
        String dbPath = args.length > 0 ? args[0] : "default.db";
        
        CliShell shell = new CliShell();
        shell.start();
    }
}
