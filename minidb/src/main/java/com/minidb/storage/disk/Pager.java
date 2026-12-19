package com.minidb.storage.disk;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;

/**
 * The Pager acts as the bridge between memory (Pages) and disk (Files).
 * 
 * It manages allocating new pages, reading pages from disk into memory,
 * and flushing modified pages back to disk.
 */
public class Pager implements AutoCloseable {
    private final RandomAccessFile file;
    private final FileChannel fileChannel;
    private int numPages;

    public Pager(String fileName) throws IOException {
        // "rw" mode allows both reading and writing. 
        // If the file doesn't exist, RandomAccessFile creates it.
        this.file = new RandomAccessFile(fileName, "rw");
        this.fileChannel = file.getChannel();
        
        // Calculate the number of pages currently in the file based on file length
        long fileLength = file.length();
        this.numPages = (int) (fileLength / Page.PAGE_SIZE);
        
        if (fileLength % Page.PAGE_SIZE != 0) {
            throw new IOException("Database file is corrupted. Length is not a multiple of " + Page.PAGE_SIZE);
        }
    }

    /**
     * Reads a 4096-byte block from disk into a Page object in memory.
     */
    public Page readPage(PageId pageId) throws IOException {
        if (pageId.pageNumber() >= numPages) {
            throw new IllegalArgumentException("Page " + pageId.pageNumber() + " does not exist in the file.");
        }

        // Calculate exact byte offset (e.g., page 2 starts at byte 8192)
        long offset = (long) pageId.pageNumber() * Page.PAGE_SIZE;
        fileChannel.position(offset);

        byte[] rawData = new byte[Page.PAGE_SIZE];
        ByteBuffer buffer = ByteBuffer.wrap(rawData);
        
        // Read 4096 bytes from the FileChannel into the ByteBuffer
        int bytesRead = 0;
        while (bytesRead < Page.PAGE_SIZE) {
            int read = fileChannel.read(buffer);
            if (read == -1) break; // EOF reached prematurely
            bytesRead += read;
        }
        
        return new Page(pageId, rawData);
    }

    /**
     * Writes a modified Page back to its corresponding 4096-byte block on disk.
     */
    public void writePage(Page page) throws IOException {
        long offset = (long) page.getPageId().pageNumber() * Page.PAGE_SIZE;
        fileChannel.position(offset);

        // We wrap the raw byte array in a fresh ByteBuffer to ensure position=0 and limit=4096
        ByteBuffer buffer = ByteBuffer.wrap(page.getRawData());
        
        while (buffer.hasRemaining()) {
            fileChannel.write(buffer);
        }
        
        // The page is now safely on disk, so it's no longer "dirty"
        page.setDirty(false);
    }

    /**
     * Appends a new 4096-byte empty block to the end of the database file.
     */
    public Page allocatePage() throws IOException {
        PageId newPageId = new PageId(numPages);
        Page newPage = new Page(newPageId);
        
        // Increment the total number of pages
        numPages++;
        
        // Instantly write this empty page to disk to physically reserve the space
        writePage(newPage);
        
        return newPage;
    }
    
    public int getNumPages() {
        return numPages;
    }

    @Override
    public void close() throws IOException {
        fileChannel.close();
        file.close();
    }
}
