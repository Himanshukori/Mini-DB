package com.minidb.record;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RecordSerializerTest {

    @Test
    void testSerializeDeserialize() {
        Schema schema = new Schema(List.of(
                new Column("id", DataType.INT),
                new Column("name", DataType.TEXT),
                new Column("is_active", DataType.BOOLEAN)
        ));

        Tuple originalTuple = new Tuple(List.of(42, "Alice", true));

        // Serialize
        byte[] bytes = RecordSerializer.serialize(originalTuple, schema);
        
        /* 
         * Size breakdown:
         * INT(42) = 4 bytes
         * TEXT("Alice") = 4 bytes (length prefix) + 5 bytes (ASCII) = 9 bytes
         * BOOLEAN(true) = 1 byte
         * Total = 14 bytes
         */
        assertEquals(14, bytes.length);

        // Deserialize
        Tuple deserializedTuple = RecordSerializer.deserialize(bytes, schema);

        assertEquals(42, deserializedTuple.getValues().get(0));
        assertEquals("Alice", deserializedTuple.getValues().get(1));
        assertEquals(true, deserializedTuple.getValues().get(2));
    }
}
