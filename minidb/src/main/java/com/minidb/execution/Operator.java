package com.minidb.execution;

import com.minidb.record.Tuple;

/**
 * The Operator interface defines the standard Iterator Model (Volcano Model) 
 * for executing database queries.
 * 
 * Every node in a physical query plan implements this interface.
 * Data flows upwards through the tree one Tuple at a time by calling next().
 */
public interface Operator {
    
    /**
     * Initializes the operator (e.g., opens a file, prepares iterators).
     */
    void open() throws Exception;
    
    /**
     * Pulls the next Tuple from the operator.
     * @return The next Tuple, or null if there are no more tuples (EOF).
     */
    Tuple next() throws Exception;
    
    /**
     * Cleans up resources.
     */
    void close() throws Exception;
}
