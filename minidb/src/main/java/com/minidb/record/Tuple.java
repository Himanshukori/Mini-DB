package com.minidb.record;

import java.util.List;

/**
 * A Tuple represents a single row (or record) of data in a table.
 */
public class Tuple {
    private final List<Object> values;

    public Tuple(List<Object> values) {
        this.values = values;
    }

    public List<Object> getValues() {
        return values;
    }
    
    @Override
    public String toString() {
        return values.toString();
    }
}
