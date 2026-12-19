package com.minidb.storage.page;

import com.minidb.storage.disk.PageId;

/**
 * Record ID (RID).
 * Uniquely identifies a record in the database using its physical location.
 */
public record RID(PageId pageId, int slotId) {
}
