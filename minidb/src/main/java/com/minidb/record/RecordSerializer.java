package com.minidb.record;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Converts a Java Tuple into a raw byte array (for storage in a SlottedPage)
 * and vice-versa.
 */
public class RecordSerializer {
    
    /**
     * Serializes a Tuple into a byte array according to the given Schema.
     */
    public static byte[] serialize(Tuple tuple, Schema schema) {
        List<Object> values = tuple.getValues();
        List<Column> columns = schema.getColumns();
        
        if (values.size() != columns.size()) {
            throw new IllegalArgumentException("Tuple values count (" + values.size() + 
                    ") does not match schema columns count (" + columns.size() + ").");
        }
        
        // Pass 1: Calculate total exact size needed for the byte array
        int totalSize = 0;
        for (int i = 0; i < columns.size(); i++) {
            DataType type = columns.get(i).type();
            Object value = values.get(i);
            
            if (value == null) {
                // For simplicity in Phase 5, we do not implement NULL bitmap handling.
                throw new UnsupportedOperationException("NULL values are not supported yet.");
            }
            
            switch (type) {
                case INT:
                    totalSize += 4; // 4 bytes for an integer
                    break;
                case BOOLEAN:
                    totalSize += 1; // 1 byte for a boolean
                    break;
                case TEXT:
                case VARCHAR:
                    String str = (String) value;
                    byte[] strBytes = str.getBytes(StandardCharsets.UTF_8);
                    totalSize += 4; // 4 bytes to store the length prefix of the string
                    totalSize += strBytes.length; // the actual string bytes
                    break;
            }
        }
        
        // Pass 2: Allocate buffer and write the data
        ByteBuffer buffer = ByteBuffer.allocate(totalSize);
        for (int i = 0; i < columns.size(); i++) {
            DataType type = columns.get(i).type();
            Object value = values.get(i);
            
            switch (type) {
                case INT:
                    buffer.putInt((Integer) value);
                    break;
                case BOOLEAN:
                    // Store boolean as a single byte (1 for true, 0 for false)
                    buffer.put((byte) ((Boolean) value ? 1 : 0));
                    break;
                case TEXT:
                case VARCHAR:
                    byte[] strBytes = ((String) value).getBytes(StandardCharsets.UTF_8);
                    buffer.putInt(strBytes.length); // Write length prefix first
                    buffer.put(strBytes);           // Write actual string bytes
                    break;
            }
        }
        
        return buffer.array();
    }
    
    /**
     * Deserializes a raw byte array back into a Java Tuple.
     */
    public static Tuple deserialize(byte[] data, Schema schema) {
        ByteBuffer buffer = ByteBuffer.wrap(data);
        List<Object> values = new ArrayList<>();
        
        for (Column column : schema.getColumns()) {
            switch (column.type()) {
                case INT:
                    values.add(buffer.getInt());
                    break;
                case BOOLEAN:
                    values.add(buffer.get() == 1);
                    break;
                case TEXT:
                case VARCHAR:
                    // Read length prefix first
                    int length = buffer.getInt();
                    byte[] strBytes = new byte[length];
                    // Read the exact string bytes
                    buffer.get(strBytes);
                    values.add(new String(strBytes, StandardCharsets.UTF_8));
                    break;
            }
        }
        
        return new Tuple(values);
    }
}
