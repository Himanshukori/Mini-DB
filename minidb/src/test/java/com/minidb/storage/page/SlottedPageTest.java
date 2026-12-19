package com.minidb.storage.page;

import com.minidb.storage.disk.Page;
import com.minidb.storage.disk.PageId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class SlottedPageTest {

    private SlottedPage slottedPage;

    @BeforeEach
    void setUp() {
        Page page = new Page(new PageId(0));
        slottedPage = new SlottedPage(page);
        slottedPage.format();
    }

    @Test
    void testInsertAndReadRecord() {
        byte[] data1 = "Hello MiniDB".getBytes();
        byte[] data2 = "Second Record".getBytes();

        Optional<RID> rid1 = slottedPage.insertRecord(data1);
        assertTrue(rid1.isPresent());
        assertEquals(0, rid1.get().slotId());

        Optional<RID> rid2 = slottedPage.insertRecord(data2);
        assertTrue(rid2.isPresent());
        assertEquals(1, rid2.get().slotId());

        byte[] read1 = slottedPage.readRecord(rid1.get().slotId());
        assertArrayEquals(data1, read1);

        byte[] read2 = slottedPage.readRecord(rid2.get().slotId());
        assertArrayEquals(data2, read2);
    }

    @Test
    void testDeleteAndReuseSlot() {
        byte[] data1 = "Record 1".getBytes();
        byte[] data2 = "Record 2".getBytes();
        byte[] data3 = "Record 3 (Reused)".getBytes();

        RID rid1 = slottedPage.insertRecord(data1).get();
        RID rid2 = slottedPage.insertRecord(data2).get();

        // Delete the first record
        slottedPage.deleteRecord(rid1.slotId());
        
        // Ensure reading deleted record throws exception
        assertThrows(IllegalArgumentException.class, () -> slottedPage.readRecord(rid1.slotId()));

        // Insert a new record
        RID rid3 = slottedPage.insertRecord(data3).get();

        // Should reuse slot 0
        assertEquals(0, rid3.slotId());
        assertArrayEquals(data3, slottedPage.readRecord(rid3.slotId()));
        
        // Slot 1 is still intact
        assertArrayEquals(data2, slottedPage.readRecord(rid2.slotId()));
    }

    @Test
    void testUpdateRecord() {
        byte[] data1 = "Short".getBytes();
        RID rid1 = slottedPage.insertRecord(data1).get();

        // Update in-place (same length)
        byte[] data2 = "ShOrt".getBytes();
        assertTrue(slottedPage.updateRecord(rid1.slotId(), data2));
        assertArrayEquals(data2, slottedPage.readRecord(rid1.slotId()));

        // Update with larger data (requires moving, but RID stays the same)
        byte[] data3 = "A much longer record string".getBytes();
        assertTrue(slottedPage.updateRecord(rid1.slotId(), data3));
        assertArrayEquals(data3, slottedPage.readRecord(rid1.slotId()));
        
        // Let's verify free space pointer moved
        assertTrue(slottedPage.getFreeSpacePointer() < Page.PAGE_SIZE - data1.length);
    }
}
