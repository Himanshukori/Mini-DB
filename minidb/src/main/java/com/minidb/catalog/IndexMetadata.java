package com.minidb.catalog;

import java.util.List;

/**
 * Stores the metadata for an index created on a table.
 */
public class IndexMetadata {
    private final String indexName;
    private final String tableName;
    private final List<String> indexedColumns;

    public IndexMetadata(String indexName, String tableName, List<String> indexedColumns) {
        this.indexName = indexName;
        this.tableName = tableName;
        this.indexedColumns = indexedColumns;
    }

    public String getIndexName() {
        return indexName;
    }

    public String getTableName() {
        return tableName;
    }

    public List<String> getIndexedColumns() {
        return indexedColumns;
    }
}
