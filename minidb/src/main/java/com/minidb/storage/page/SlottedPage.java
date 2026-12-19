package com.minidb.storage.page;

import com.minidb.storage.disk.Page;
import com.minidb.storage.disk.PageId;

import java.nio.ByteBuffer;
import java.util.Optional;

/**
 * Slotted Page layout implementation over a 4096-byte Page.
 * 
 * Layout:
 * [Header (8 bytes): SlotCount (4), FreeSpacePointer (4)]
 * [Slot Directory: (Offset (4), Length (4)) * SlotCount]
 * [ ... Free Space ... ]
 * [Records Data (grows downwards from the end of the page)]
 */
public class SlottedPage {
    private static final int HEADER_SIZE = 8;
    private static final int SLOT_SIZE = 8;
    
    private final Page page;
    private final ByteBuffer buffer;
    
    public SlottedPage(Page page) {
        this.page = page;
        this.buffer = page.getData();
    }
    
    /**
     * Initializes a brand new slotted page.
     */
    public void format() {
        setSlotCount(0);
        setFreeSpacePointer(Page.PAGE_SIZE);
    }
    
    public int getSlotCount() {
        return buffer.getInt(0);
    }
    
    private void setSlotCount(int count) {
        buffer.putInt(0, count);
        page.setDirty(true);
    }
    
    public int getFreeSpacePointer() {
        return buffer.getInt(4);
    }
    
    private void setFreeSpacePointer(int pointer) {
        buffer.putInt(4, pointer);
        page.setDirty(true);
    }
    
    private int getSlotOffset(int slotId) {
        return HEADER_SIZE + (slotId * SLOT_SIZE);
    }
    
    private int getRecordOffset(int slotId) {
        return buffer.getInt(getSlotOffset(slotId));
    }
    
    private void setRecordOffset(int slotId, int offset) {
        buffer.putInt(getSlotOffset(slotId), offset);
        page.setDirty(true);
    }
    
    private int getRecordLength(int slotId) {
        return buffer.getInt(getSlotOffset(slotId) + 4);
    }
    
    private void setRecordLength(int slotId, int length) {
        buffer.putInt(getSlotOffset(slotId) + 4, length);
        page.setDirty(true);
    }
    
    public int getFreeSpace() {
        return getFreeSpacePointer() - (HEADER_SIZE + getSlotCount() * SLOT_SIZE);
    }
    
    /**
     * Inserts a record. Returns an empty Optional if there is not enough space.
     */
    public Optional<RID> insertRecord(byte[] data) {
        int length = data.length;
        int slotId = -1;
        
        // 1. Try to find a deleted slot to reuse
        int slotCount = getSlotCount();
        for (int i = 0; i < slotCount; i++) {
            if (getRecordLength(i) == 0) {
                slotId = i;
                break;
            }
        }
        
        // 2. Calculate needed space
        int requiredSpace = length;
        if (slotId == -1) {
            requiredSpace += SLOT_SIZE; // Need space for a new slot directory entry
        }
        
        // 3. Check for free space
        if (getFreeSpace() < requiredSpace) {
            return Optional.empty(); 
        }
        
        // 4. Allocate slot if no reusable one was found
        if (slotId == -1) {
            slotId = slotCount;
            setSlotCount(slotCount + 1);
        }
        
        // 5. Write the data at the new free space pointer (growing backwards)
        int newFreeSpacePtr = getFreeSpacePointer() - length;
        setFreeSpacePointer(newFreeSpacePtr);
        
        buffer.position(newFreeSpacePtr);
        buffer.put(data);
        
        // 6. Update the slot directory entry
        setRecordOffset(slotId, newFreeSpacePtr);
        setRecordLength(slotId, length);
        
        return Optional.of(new RID(page.getPageId(), slotId));
    }
    
    /**
     * Reads a record by its slot ID.
     */
    public byte[] readRecord(int slotId) {
        if (slotId >= getSlotCount() || getRecordLength(slotId) == 0) {
            throw new IllegalArgumentException("Record does not exist");
        }
        
        int offset = getRecordOffset(slotId);
        int length = getRecordLength(slotId);
        
        byte[] data = new byte[length];
        buffer.position(offset);
        buffer.get(data);
        return data;
    }
    
    /**
     * Deletes a record by setting its length to 0 in the slot directory.
     */
    public void deleteRecord(int slotId) {
        if (slotId >= getSlotCount() || getRecordLength(slotId) == 0) {
            throw new IllegalArgumentException("Record does not exist");
        }
        setRecordLength(slotId, 0);
        setRecordOffset(slotId, 0);
    }
    
    /**
     * Checks if a slot is deleted or empty.
     */
    public boolean isDeleted(int slotId) {
        return slotId >= getSlotCount() || getRecordLength(slotId) == 0;
    }
    
    /**
     * Updates an existing record. If the new data is larger, it moves the record.
     */
    public boolean updateRecord(int slotId, byte[] data) {
        if (slotId >= getSlotCount() || getRecordLength(slotId) == 0) {
            throw new IllegalArgumentException("Record does not exist");
        }
        
        int oldLength = getRecordLength(slotId);
        int newLength = data.length;
        
        if (newLength <= oldLength) {
            // Update in place (doesn't move)
            int offset = getRecordOffset(slotId);
            buffer.position(offset);
            buffer.put(data);
            setRecordLength(slotId, newLength);
            return true;
        } else {
            // New record is larger. We must append it in the free space.
            if (getFreeSpace() < newLength) {
                return false; 
            }
            
            int newFreeSpacePtr = getFreeSpacePointer() - newLength;
            setFreeSpacePointer(newFreeSpacePtr);
            
            buffer.position(newFreeSpacePtr);
            buffer.put(data);
            
            // Note how we update the offset, but the slotId (and thus RID) stays the SAME!
            setRecordOffset(slotId, newFreeSpacePtr);
            setRecordLength(slotId, newLength);
            return true;
        }
    }
}
