package com.minidb.storage.table;

import com.minidb.storage.disk.Page;
import com.minidb.storage.disk.PageId;
import com.minidb.storage.disk.Pager;
import com.minidb.storage.page.RID;
import com.minidb.storage.page.SlottedPage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * A HeapFile is an unordered collection of records spanning multiple pages.
 * 
 * It manages allocating new pages via the Pager when the current page is full,
 * and iterating through all pages to perform full table scans.
 */
public class HeapFile {
    private final Pager pager;

    public HeapFile(Pager pager) {
        this.pager = pager;
    }

    /**
     * Inserts a record into the Heap File.
     * It attempts to insert into the last page. If it's full, it allocates a new page.
     * 
     * @param data The raw bytes of the record to insert.
     * @return The RID (PageId + SlotId) where the record was inserted.
     */
    public RID insertRecord(byte[] data) throws IOException {
        int numPages = pager.getNumPages();
        
        // 1. Try to insert in the last page first
        if (numPages > 0) {
            PageId lastPageId = new PageId(numPages - 1);
            Page lastPage = pager.readPage(lastPageId);
            SlottedPage slottedPage = new SlottedPage(lastPage);
            
            Optional<RID> rid = slottedPage.insertRecord(data);
            if (rid.isPresent()) {
                pager.writePage(lastPage);
                return rid.get();
            }
        }
        
        // 2. If there are no pages, or the last page is completely full, allocate a new one
        Page newPage = pager.allocatePage();
        SlottedPage slottedPage = new SlottedPage(newPage);
        slottedPage.format();
        
        Optional<RID> rid = slottedPage.insertRecord(data);
        if (rid.isEmpty()) {
            throw new IllegalArgumentException("Record is too large to fit in a 4KB page.");
        }
        
        pager.writePage(newPage);
        return rid.get();
    }
    
    /**
     * Fetches a specific record by its RID.
     */
    public byte[] readRecord(RID rid) throws IOException {
        Page page = pager.readPage(rid.pageId());
        SlottedPage slottedPage = new SlottedPage(page);
        return slottedPage.readRecord(rid.slotId());
    }
    
    /**
     * Updates an existing record.
     * 
     * @return true if successful, false if the record grew too large for its current page.
     */
    public boolean updateRecord(RID rid, byte[] data) throws IOException {
        Page page = pager.readPage(rid.pageId());
        SlottedPage slottedPage = new SlottedPage(page);
        
        boolean success = slottedPage.updateRecord(rid.slotId(), data);
        if (success) {
            pager.writePage(page);
            return true;
        }
        
        /*
         * Note on trade-offs:
         * If a record grows so large that it no longer fits in its ORIGINAL page,
         * a true database uses "forwarding pointers" (Tombstones) to leave a marker
         * pointing to the new page. This is because we CANNOT change the RID, otherwise
         * all B+ Tree indexes pointing to it break.
         * 
         * To keep MiniDB simple for Phase 4, we just return false if it overflows.
         */
        return false; 
    }
    
    /**
     * Deletes a record by its RID.
     */
    public void deleteRecord(RID rid) throws IOException {
        Page page = pager.readPage(rid.pageId());
        SlottedPage slottedPage = new SlottedPage(page);
        slottedPage.deleteRecord(rid.slotId());
        pager.writePage(page);
    }
    
    /**
     * Performs a full table scan.
     * Iterates through every page, and every slot in that page.
     */
    public List<byte[]> scanAll() throws IOException {
        List<byte[]> records = new ArrayList<>();
        int numPages = pager.getNumPages();
        
        for (int i = 0; i < numPages; i++) {
            Page page = pager.readPage(new PageId(i));
            SlottedPage slottedPage = new SlottedPage(page);
            
            int slotCount = slottedPage.getSlotCount();
            for (int slot = 0; slot < slotCount; slot++) {
                if (!slottedPage.isDeleted(slot)) {
                    records.add(slottedPage.readRecord(slot));
                }
            }
        }
        return records;
    }
    
    /**
     * Closes the underlying pager.
     */
    public void close() throws IOException {
        pager.close();
    }
}
