package com.minidb.storage.disk;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class PagerTest {

    private static final String TEST_DB = "test_pager.db";
    private Pager pager;

    @BeforeEach
    void setUp() throws IOException {
        // Ensure clean state before each test
        new File(TEST_DB).delete();
        pager = new Pager(TEST_DB);
    }

    @AfterEach
    void tearDown() throws IOException {
        pager.close();
        new File(TEST_DB).delete();
    }

    @Test
    void testAllocateAndReadPage() throws IOException {
        Page page0 = pager.allocatePage();
        assertEquals(0, page0.getPageId().pageNumber());
        assertEquals(1, pager.getNumPages());

        // Modify the page data in memory
        page0.getData().putInt(0, 42); 
        
        // Write the changes to disk
        pager.writePage(page0);

        // Read it back into a new object
        Page readPage = pager.readPage(new PageId(0));
        assertEquals(42, readPage.getData().getInt(0));
    }

    @Test
    void testMultiplePagesMapping() throws IOException {
        Page p0 = pager.allocatePage();
        Page p1 = pager.allocatePage();
        Page p2 = pager.allocatePage();

        p0.getData().put(0, (byte) 100);
        p1.getData().put(0, (byte) 101);
        p2.getData().put(0, (byte) 102);

        pager.writePage(p0);
        pager.writePage(p1);
        pager.writePage(p2);

        // Ensure page 1 reads exactly page 1's data (offset 4096)
        assertEquals(101, pager.readPage(new PageId(1)).getData().get(0));
        assertEquals(3, pager.getNumPages());
    }
    
    @Test
    void testPersistenceAcrossRestarts() throws IOException {
        Page p0 = pager.allocatePage();
        // Write integer 999 at offset 100 inside the 4KB block
        p0.getData().putInt(100, 999);
        pager.writePage(p0);
        
        // Close the pager (simulating database shutdown)
        pager.close();
        
        // Reopen the pager (simulating database restart)
        Pager reopenedPager = new Pager(TEST_DB);
        assertEquals(1, reopenedPager.getNumPages(), "Num pages should be detected based on file size");
        
        Page reopenedPage = reopenedPager.readPage(new PageId(0));
        assertEquals(999, reopenedPage.getData().getInt(100), "Data should persist on disk");
        
        reopenedPager.close();
    }
}
