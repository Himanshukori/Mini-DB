package com.minidb.execution;

import com.minidb.catalog.Catalog;
import com.minidb.catalog.TableMetadata;
import com.minidb.record.RecordSerializer;
import com.minidb.record.Tuple;

import java.util.Iterator;
import java.util.List;

/**
 * Reads every single row from a table's HeapFile from beginning to end.
 */
public class SeqScanOperator implements Operator {
    private final Catalog catalog;
    private final String tableName;
    
    private TableMetadata metadata;
    private Iterator<byte[]> recordIterator;

    public SeqScanOperator(Catalog catalog, String tableName) {
        this.catalog = catalog;
        this.tableName = tableName;
    }

    @Override
    public void open() throws Exception {
        this.metadata = catalog.getTable(tableName);
        
        // Read all raw bytes from the heap file.
        // In a highly optimized engine, we wouldn't load everything into memory at once,
        // we would read page by page. But for MiniDB Phase 9, this iterator is fine.
        List<byte[]> allRecords = metadata.getHeapFile().scanAll();
        this.recordIterator = allRecords.iterator();
    }

    @Override
    public Tuple next() throws Exception {
        if (recordIterator != null && recordIterator.hasNext()) {
            byte[] data = recordIterator.next();
            // Convert the raw bytes back into a Java Tuple using the table's schema
            return RecordSerializer.deserialize(data, metadata.getSchema());
        }
        return null; // EOF
    }

    @Override
    public void close() throws Exception {
        recordIterator = null;
    }
}
