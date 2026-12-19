package com.minidb.execution;

import com.minidb.catalog.Catalog;
import com.minidb.record.Schema;
import com.minidb.record.Tuple;
import com.minidb.sql.ast.AST.*;

import java.io.File;

/**
 * Takes an AST Statement, builds the physical operator pipeline,
 * and executes it to return a formatted string result.
 */
public class ExecutionEngine {
    private final String rootDataPath;
    private Catalog currentCatalog;
    private String currentDbName;

    public ExecutionEngine(String rootDataPath) {
        this.rootDataPath = rootDataPath;
        File rootDir = new File(rootDataPath);
        if (!rootDir.exists()) {
            rootDir.mkdirs();
        }
    }

    private Catalog getActiveCatalog() {
        if (currentCatalog == null) {
            throw new RuntimeException("No database selected");
        }
        return currentCatalog;
    }

    public String getCurrentDbName() {
        return currentDbName;
    }

    public String execute(Statement statement) throws Exception {
        if (statement instanceof CreateDatabaseStatement createDb) {
            File dbDir = new File(rootDataPath, createDb.dbName());
            if (dbDir.exists()) {
                throw new RuntimeException("Database '" + createDb.dbName() + "' already exists.");
            }
            dbDir.mkdirs();
            return "Database '" + createDb.dbName() + "' created.";
            
        } else if (statement instanceof ShowDatabasesStatement) {
            File rootDir = new File(rootDataPath);
            File[] files = rootDir.listFiles();
            StringBuilder sb = new StringBuilder("Databases\n---------\n");
            int count = 0;
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        sb.append(file.getName()).append("\n");
                        count++;
                    }
                }
            }
            sb.append("(").append(count).append(" rows)");
            return sb.toString();
            
        } else if (statement instanceof UseDatabaseStatement useDb) {
            File dbDir = new File(rootDataPath, useDb.dbName());
            if (!dbDir.exists() || !dbDir.isDirectory()) {
                throw new RuntimeException("Database '" + useDb.dbName() + "' does not exist.");
            }
            if (currentCatalog != null) {
                currentCatalog.close();
            }
            currentDbName = useDb.dbName();
            currentCatalog = new Catalog(dbDir.getAbsolutePath());
            return "Using database '" + useDb.dbName() + "'.";
            
        } else if (statement instanceof CreateTableStatement create) {
            Catalog catalog = getActiveCatalog();
            long pkCount = create.columns().stream().filter(ColumnDefinition::isPrimaryKey).count();
            if (pkCount > 1) {
                throw new RuntimeException("Table can have at most one PRIMARY KEY");
            }
            Schema schema = new Schema(create.columns().stream()
                    .map(c -> new com.minidb.record.Column(c.name(), c.type(), c.isPrimaryKey(), c.isNotNull()))
                    .toList());
            catalog.createTable(create.tableName(), schema);
            return "Table '" + create.tableName() + "' created.";
            
        } else if (statement instanceof InsertStatement insert) {
            Catalog catalog = getActiveCatalog();
            if (catalog.getTable(insert.tableName()) == null) {
                throw new RuntimeException("No such table exists");
            }
            InsertOperator insertOp = new InsertOperator(catalog, insert.tableName(), insert.values());
            insertOp.open();
            Tuple result = insertOp.next();
            insertOp.close();
            return result.getValues().get(0) + " row(s) inserted.";
            
        } else if (statement instanceof SelectStatement select) {
            Catalog catalog = getActiveCatalog();
            if (catalog.getTable(select.tableName()) == null) {
                throw new RuntimeException("No such table exists");
            }
            Schema tableSchema = catalog.getTable(select.tableName()).getSchema();
            
            // Step 1: Scan
            Operator current = new SeqScanOperator(catalog, select.tableName());
            
            // Step 2: Filter (if WHERE clause exists)
            if (select.whereClause() != null) {
                current = new FilterOperator(current, select.whereClause(), tableSchema);
            }
            
            // Step 3: Projection
            if (select.columns() != null && !select.columns().isEmpty()) {
                current = new ProjectionOperator(current, select.columns(), tableSchema);
            }
            
            // Formatting output
            StringBuilder sb = new StringBuilder();
            
            // Header
            if (select.columns().size() == 1 && select.columns().get(0).equals("*")) {
                for (com.minidb.record.Column c : tableSchema.getColumns()) {
                    sb.append(c.name()).append(" | ");
                }
            } else {
                for (String c : select.columns()) {
                    sb.append(c).append(" | ");
                }
            }
            if (sb.length() > 0) sb.setLength(sb.length() - 3); // trim last " | "
            sb.append("\n");
            
            // Separator
            int lineLen = sb.length() - 1;
            for (int i = 0; i < lineLen; i++) sb.append("-");
            sb.append("\n");
            
            // Data Execution
            current.open();
            int rowCount = 0;
            while (true) {
                Tuple tuple = current.next();
                if (tuple == null) break;
                rowCount++;
                
                for (int i = 0; i < tuple.getValues().size(); i++) {
                    sb.append(tuple.getValues().get(i));
                    if (i < tuple.getValues().size() - 1) {
                        sb.append(" | ");
                    }
                }
                sb.append("\n");
            }
            current.close();
            
            sb.append("(").append(rowCount).append(" rows)");
            return sb.toString();
        } else {
            return "Unsupported statement type for execution.";
        }
    }

    public void close() {
        if (currentCatalog != null) {
            currentCatalog.close();
            currentCatalog = null;
        }
    }
}
