package com.minidb.storage.table;

import com.minidb.storage.disk.Pager;
import com.minidb.storage.page.RID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HeapFileTest {
    private static final String TEST_DB = "test_heap.db";
    private Pager pager;
    private HeapFile heapFile;

    @BeforeEach
    void setUp() throws IOException {
        new File(TEST_DB).delete();
        pager = new Pager(TEST_DB);
        heapFile = new HeapFile(pager);
    }

    @AfterEach
    void tearDown() throws IOException {
        pager.close();
        new File(TEST_DB).delete();
    }

    @Test
    void testInsertAndRead() throws IOException {
        byte[] data1 = "Heap Record 1".getBytes();
        byte[] data2 = "Heap Record 2".getBytes();

        RID rid1 = heapFile.insertRecord(data1);
        RID rid2 = heapFile.insertRecord(data2);

        assertArrayEquals(data1, heapFile.readRecord(rid1));
        assertArrayEquals(data2, heapFile.readRecord(rid2));
    }
    
    @Test
    void testCrossPageInsertion() throws IOException {
        // Insert a very large record to fill up the page quickly
        // Page size is 4096. A 2000 byte record means only 2 can fit on a page.
        byte[] largeData = new byte[2000];
        
        RID rid1 = heapFile.insertRecord(largeData);
        assertEquals(0, rid1.pageId().pageNumber(), "Should be on page 0");
        
        RID rid2 = heapFile.insertRecord(largeData);
        assertEquals(0, rid2.pageId().pageNumber(), "Should fit on page 0");
        
        // This third record will overflow page 0 and trigger a new page allocation
        RID rid3 = heapFile.insertRecord(largeData);
        assertEquals(1, rid3.pageId().pageNumber(), "Should trigger allocation of page 1");
        
        assertEquals(2, pager.getNumPages());
    }

    @Test
    void testDeleteAndScan() throws IOException {
        heapFile.insertRecord("A".getBytes());
        RID ridB = heapFile.insertRecord("B".getBytes());
        heapFile.insertRecord("C".getBytes());
        
        // Scan should return A, B, C
        List<byte[]> allRecords = heapFile.scanAll();
        assertEquals(3, allRecords.size());

        // Delete B
        heapFile.deleteRecord(ridB);

        // Scan should now return A, C
        List<byte[]> remainingRecords = heapFile.scanAll();
        assertEquals(2, remainingRecords.size());
        assertEquals("A", new String(remainingRecords.get(0)));
        assertEquals("C", new String(remainingRecords.get(1)));
    }
    
    @Test
    void testUpdate() throws IOException {
        RID rid = heapFile.insertRecord("OldData".getBytes());
        
        boolean success = heapFile.updateRecord(rid, "NewData".getBytes());
        assertTrue(success);
        
        assertArrayEquals("NewData".getBytes(), heapFile.readRecord(rid));
    }
}
