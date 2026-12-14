package io.github.aokush.oasis.util;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class UtilitiesTest {

    @TempDir
    private File tempRoot;

    /**
     * Test of the implicit constructor.
     */
    @Test
    public void testConstructor() {
        Utilities utilities = new Utilities();

        assertNotNull(utilities);
    }

    /**
     * Test of rmdir on a missing path.
     */
    @Test
    public void testRmdirOnMissingPath() {
        File missing = new File(tempRoot, "missing");

        Utilities.rmdir(missing);

        assertFalse(missing.exists());
    }

    /**
     * Test of rmdir on a regular file.
     */
    @Test
    public void testRmdirOnRegularFile() throws IOException {
        File file = new File(tempRoot, "plain.txt");
        assertTrue(file.createNewFile());

        Utilities.rmdir(file);

        assertTrue(file.exists());
    }

    /**
     * Test of rmdir on an unreadable directory.
     */
    @Test
    public void testRmdirOnUnreadableDirectory() {
        File locked = new File(tempRoot, "locked");
        assertTrue(locked.mkdir());

        locked.setReadable(false);
        try {
            Utilities.rmdir(locked);
        } finally {
            locked.setReadable(true);
        }

        assertFalse(locked.exists());
    }

    /**
     * Test of rmdir when a subdirectory cannot be written to.
     */
    @Test
    public void testRmdirWithNonWritableSubdirectory() throws IOException {
        File root = new File(tempRoot, "root");
        File sub = new File(root, "sub");
        assertTrue(sub.mkdirs());

        File child = new File(sub, "child.txt");
        assertTrue(child.createNewFile());

        sub.setWritable(false);
        try {
            Utilities.rmdir(root);

            assertTrue(child.exists());
        } finally {
            sub.setWritable(true);
            Utilities.rmdir(root);
        }
    }

    /**
     * Test of deleteSegFiles removing an existing file.
     */
    @Test
    public void testDeleteSegFilesExistingFile() throws IOException {
        File present = new File(tempRoot, "present-segment");
        assertTrue(present.createNewFile());

        Utilities.deleteSegFiles(List.of(present.getAbsolutePath()));

        assertFalse(present.exists());
    }

    /**
     * Test of deleteSegFiles with a missing file.
     */
    @Test
    public void testDeleteSegFilesMissingFile() {
        File missing = new File(tempRoot, "missing-segment");

        Utilities.deleteSegFiles(List.of(missing.getAbsolutePath()));

        assertFalse(missing.exists());
    }
}
