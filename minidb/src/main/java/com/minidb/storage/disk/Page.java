package com.minidb.storage.disk;

import java.nio.ByteBuffer;

/**
 * Represents a 4KB chunk of memory that mirrors a block on disk.
 * 
 * A page is the fundamental unit of storage in our database. We do not write
 * individual integers or strings to disk; we read and write entire 4096-byte pages.
 */
public class Page {
    public static final int PAGE_SIZE = 4096;
    
    private final PageId pageId;
    private final ByteBuffer data;
    
    // Tracks if this page has been modified in memory and needs to be flushed to disk
    private boolean isDirty;

    /**
     * Create a Page wrapping existing data (used when reading from disk).
     */
    public Page(PageId pageId, byte[] rawData) {
        if (rawData.length != PAGE_SIZE) {
            throw new IllegalArgumentException("Page data must be exactly " + PAGE_SIZE + " bytes.");
        }
        this.pageId = pageId;
        this.data = ByteBuffer.wrap(rawData);
        this.isDirty = false;
    }
    
    /**
     * Create a new, empty Page (used when allocating new space).
     */
    public Page(PageId pageId) {
        this.pageId = pageId;
        this.data = ByteBuffer.allocate(PAGE_SIZE);
        this.isDirty = false;
    }

    public PageId getPageId() {
        return pageId;
    }
    
    /**
     * Returns the ByteBuffer for reading and writing primitive data types.
     */
    public ByteBuffer getData() {
        return data;
    }
    
    /**
     * Returns the raw underlying byte array.
     */
    public byte[] getRawData() {
        return data.array();
    }
    
    public boolean isDirty() {
        return isDirty;
    }
    
    public void setDirty(boolean dirty) {
        this.isDirty = dirty;
    }
}
