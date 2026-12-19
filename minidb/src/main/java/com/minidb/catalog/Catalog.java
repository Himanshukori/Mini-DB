package com.minidb.catalog;

import com.minidb.record.Column;
import com.minidb.record.DataType;
import com.minidb.record.Schema;
import com.minidb.storage.disk.Pager;
import com.minidb.storage.table.HeapFile;

import java.io.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The Catalog acts as the dictionary of the database.
 * 
 * It tracks all tables, schemas, and indexes. It also manages the instantiation
 * of the physical HeapFiles when a table is accessed.
 */
public class Catalog {
    private final Map<String, TableMetadata> tables;
    private final Map<String, IndexMetadata> indexes;
    private final String dbDirectory;

    public Catalog(String dbDirectory) {
        this.tables = new HashMap<>();
        this.indexes = new HashMap<>();
        this.dbDirectory = dbDirectory;
        new File(dbDirectory).mkdirs();
        loadCatalog();
    }

    /**
     * Creates a new table and initializes its HeapFile on disk.
     */
    public void createTable(String tableName, Schema schema) throws IOException {
        if (tables.containsKey(tableName)) {
            throw new IllegalArgumentException("Table " + tableName + " already exists.");
        }
        
        String filePath = dbDirectory + File.separator + tableName + ".db";
        Pager pager = new Pager(filePath);
        HeapFile heapFile = new HeapFile(pager);
        
        TableMetadata metadata = new TableMetadata(tableName, schema, heapFile);
        tables.put(tableName, metadata);
        
        saveCatalog();
    }
    
    public TableMetadata getTable(String tableName) {
        if (!tables.containsKey(tableName)) {
            throw new IllegalArgumentException("Table " + tableName + " does not exist.");
        }
        return tables.get(tableName);
    }
    
    /**
     * Registers a new index in the catalog.
     */
    public void createIndex(String indexName, String tableName, List<String> columnNames) {
         if (indexes.containsKey(indexName)) {
             throw new IllegalArgumentException("Index " + indexName + " already exists.");
         }
         
         // Verify table exists before indexing
         getTable(tableName); 
         
         IndexMetadata index = new IndexMetadata(indexName, tableName, columnNames);
         indexes.put(indexName, index);
         
         saveCatalog();
    }
    
    public IndexMetadata getIndex(String indexName) {
        return indexes.get(indexName);
    }

    /**
     * Saves the catalog metadata to a simple text file so it persists between restarts.
     */
    private void saveCatalog() {
        File catalogFile = new File(dbDirectory, "catalog.meta");
        try (PrintWriter out = new PrintWriter(new FileWriter(catalogFile))) {
            
            // 1. Write Tables
            out.println(tables.size());
            for (TableMetadata table : tables.values()) {
                out.println(table.getTableName());
                Schema schema = table.getSchema();
                out.println(schema.getColumnCount());
                for (Column col : schema.getColumns()) {
                    out.println(col.name() + " " + col.type().name() + " " + col.isPrimaryKey() + " " + col.isNotNull());
                }
            }
            
            // 2. Write Indexes
            out.println(indexes.size());
            for (IndexMetadata index : indexes.values()) {
                out.println(index.getIndexName());
                out.println(index.getTableName());
                out.println(index.getIndexedColumns().size());
                for (String col : index.getIndexedColumns()) {
                    out.println(col);
                }
            }
            
        } catch (IOException e) {
            throw new RuntimeException("Failed to save catalog", e);
        }
    }

    /**
     * Loads the catalog metadata from disk on startup.
     */
    private void loadCatalog() {
        File catalogFile = new File(dbDirectory, "catalog.meta");
        if (!catalogFile.exists()) return;

        try (BufferedReader in = new BufferedReader(new FileReader(catalogFile))) {
            
            // 1. Read Tables
            String line = in.readLine();
            if (line == null) return; // Empty file
            
            int numTables = Integer.parseInt(line);
            for (int i = 0; i < numTables; i++) {
                String tableName = in.readLine();
                int numCols = Integer.parseInt(in.readLine());
                
                List<Column> columns = new ArrayList<>();
                for (int j = 0; j < numCols; j++) {
                    String[] parts = in.readLine().split(" ");
                    String colName = parts[0];
                    DataType colType = DataType.valueOf(parts[1]);
                    boolean isPk = parts.length > 2 && Boolean.parseBoolean(parts[2]);
                    boolean isNotNull = parts.length > 3 ? Boolean.parseBoolean(parts[3]) : isPk;
                    columns.add(new Column(colName, colType, isPk, isNotNull));
                }
                
                // Re-instantiate the heap file to reconnect the logical table to its physical disk file
                String filePath = dbDirectory + File.separator + tableName + ".db";
                Pager pager = new Pager(filePath);
                HeapFile heapFile = new HeapFile(pager);
                
                tables.put(tableName, new TableMetadata(tableName, new Schema(columns), heapFile));
            }
            
            // 2. Read Indexes
            line = in.readLine();
            if (line == null) return; 
            
            int numIndexes = Integer.parseInt(line);
            for (int i = 0; i < numIndexes; i++) {
                String indexName = in.readLine();
                String tableName = in.readLine();
                int numCols = Integer.parseInt(in.readLine());
                
                List<String> cols = new ArrayList<>();
                for (int j = 0; j < numCols; j++) {
                    cols.add(in.readLine());
                }
                indexes.put(indexName, new IndexMetadata(indexName, tableName, cols));
            }
            
        } catch (IOException e) {
            throw new RuntimeException("Failed to load catalog", e);
        }
    }
    
    /**
     * Closes all open file handles for tables.
     */
    public void close() {
        for (TableMetadata table : tables.values()) {
            try {
                table.getHeapFile().close();
            } catch (Exception e) {
                // Ignore
            }
        }
    }
}
