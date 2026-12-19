package com.minidb.storage.disk;

/**
 * Uniquely identifies a page in a database file.
 * 
 * In this project, an ID is just a sequential page number starting from 0.
 */
public record PageId(int pageNumber) {
}
