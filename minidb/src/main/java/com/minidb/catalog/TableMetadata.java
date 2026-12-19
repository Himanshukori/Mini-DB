package com.minidb.catalog;

import com.minidb.record.Schema;
import com.minidb.storage.table.HeapFile;

/**
 * Stores the metadata for a single table, including its schema and a reference
 * to the physical HeapFile where its data is stored.
 */
public class TableMetadata {
    private final String tableName;
    private final Schema schema;
    private final HeapFile heapFile;

    public TableMetadata(String tableName, Schema schema, HeapFile heapFile) {
        this.tableName = tableName;
        this.schema = schema;
        this.heapFile = heapFile;
    }

    public String getTableName() {
        return tableName;
    }

    public Schema getSchema() {
        return schema;
    }

    public HeapFile getHeapFile() {
        return heapFile;
    }
}
