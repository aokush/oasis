package io.github.aokush.oasis.segmented;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class SegmentSerializerTest {

    private static final int MAGIC_LENGTH = 4;
    private static final int VERSION_INDEX = 4;
    private static final byte[] EXPECTED_MAGIC = {'O', 'A', 'S', 'F'};
    private static final byte[] UNKNOWN_VERSION_BYTES = {'O', 'A', 'S', 'F', 99, 1, 2, 3};
    private static final byte[] CORRUPT_BYTES = {'O', 'A', 'S', 'F', 1, 3, 5, 7, 11, 13};
    private static final byte[] CORRUPT_LEGACY_BYTES = {9, 8, 7, 6, 5, 4};
    private static final int LARGE_ELEMENT_COUNT = 100_000;

    @TempDir
    private Path tempDir;

    /**
     * Test of segment write/read round-trip for a list payload containing nulls.
     *
     * @throws IOException if file IO fails
     */
    @Test
    public void testWriteReadRoundTripsListPayload() throws IOException {
        List<String> payload = new ArrayList<>(Arrays.asList("alpha", null, "gamma"));
        Path file = tempDir.resolve("segment-0");

        SegmentSerializer.writeSegment(payload, file);

        assertEquals(payload, SegmentSerializer.readSegment(file));
    }

    /**
     * Test of segment write/read round-trip for a map payload.
     *
     * @throws IOException if file IO fails
     */
    @Test
    public void testWriteReadRoundTripsMapPayload() throws IOException {
        Map<String, Integer> payload = new HashMap<>();
        payload.put("one", 1);
        payload.put("two", 2);
        Path file = tempDir.resolve("segment-0");

        SegmentSerializer.writeSegment(payload, file);

        assertEquals(payload, SegmentSerializer.readSegment(file));
    }

    /**
     * Test of the ForyV1 header framing written to segment files.
     *
     * @throws IOException if file IO fails
     */
    @Test
    public void testWrittenFileStartsWithMagicAndVersion() throws IOException {
        Path file = tempDir.resolve("segment-0");
        SegmentSerializer.writeSegment(new ArrayList<String>(), file);

        byte[] bytes = Files.readAllBytes(file);

        assertArrayEquals(EXPECTED_MAGIC, Arrays.copyOf(bytes, MAGIC_LENGTH));
        assertEquals((byte) 1, bytes[VERSION_INDEX]);
    }

    /**
     * Test that an unknown format version is rejected with an IOException.
     *
     * @throws IOException if file IO fails
     */
    @Test
    public void testReadUnknownVersionThrows() throws IOException {
        Path file = tempDir.resolve("segment-0");
        Files.write(file, UNKNOWN_VERSION_BYTES);

        assertThrows(IOException.class, () -> SegmentSerializer.readSegment(file));
    }

    /**
     * Test that a truncated header (magic bytes only) is rejected.
     *
     * @throws IOException if file IO fails
     */
    @Test
    public void testReadTruncatedHeaderThrows() throws IOException {
        Path file = tempDir.resolve("segment-0");
        Files.write(file, new byte[] {'O', 'A', 'S', 'F'});

        assertThrows(IOException.class, () -> SegmentSerializer.readSegment(file));
    }

    /**
     * Test that a corrupt Fory payload behind a valid header is rejected and the
     * file is left untouched.
     *
     * @throws IOException if file IO fails
     */
    @Test
    public void testReadCorruptPayloadThrowsAndLeavesFileIntact() throws IOException {
        Path file = tempDir.resolve("segment-0");
        byte[] corrupt = CORRUPT_BYTES.clone();
        Files.write(file, corrupt);

        assertThrows(IOException.class, () -> SegmentSerializer.readSegment(file));
        assertArrayEquals(corrupt, Files.readAllBytes(file));
    }

    /**
     * Test of payload byte[] round-trip used for container embedding.
     */
    @Test
    public void testSerializeDeserializePayloadRoundTrip() {
        List<Integer> payload = new ArrayList<>(Arrays.asList(1, 2));

        byte[] bytes = SegmentSerializer.serializePayload(payload);

        assertEquals(payload, SegmentSerializer.deserializePayload(bytes));
    }

    /**
     * Test that a second write replaces the previous segment content and leaves
     * no temporary files behind.
     *
     * @throws IOException if file IO fails
     */
    @Test
    public void testWriteOverwritesAndLeavesNoTemporaryFiles() throws IOException {
        Path file = tempDir.resolve("segment-0");
        SegmentSerializer.writeSegment(new ArrayList<>(Arrays.asList("old")), file);
        List<String> updated = new ArrayList<>(Arrays.asList("new", "data"));
        SegmentSerializer.writeSegment(updated, file);

        assertEquals(updated, SegmentSerializer.readSegment(file));
        try (Stream<Path> entries = Files.list(tempDir)) {
            assertEquals(1, entries.count());
        }
    }

    /**
     * Test that a failed write (target is a directory) surfaces an IOException
     * and leaves no temporary files behind.
     *
     * @throws IOException if file IO fails
     */
    @Test
    public void testFailedWriteLeavesNoTemporaryFiles() throws IOException {
        Path target = tempDir.resolve("segment-dir");
        Files.createDirectory(target);

        assertThrows(IOException.class,
                () -> SegmentSerializer.writeSegment(new ArrayList<String>(), target));

        try (Stream<Path> entries = Files.list(tempDir)) {
            assertTrue(entries.allMatch(path -> path.equals(target)));
        }
    }

    private byte[] legacyBytes(Object payload) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(baos)) {
            out.writeObject(payload);
        }
        return baos.toByteArray();
    }

    /**
     * Test that a legacy Java-serialized segment migrates to ForyV1 on first
     * read and returns its payload.
     *
     * @throws IOException if file IO fails
     */
    @Test
    public void testLegacySegmentMigratesOnRead() throws IOException {
        Path file = tempDir.resolve("segment-0");
        List<String> payload = new ArrayList<>(Arrays.asList("alpha", "beta"));
        Files.write(file, legacyBytes(payload));

        assertEquals(payload, SegmentSerializer.readSegment(file));

        byte[] migrated = Files.readAllBytes(file);
        assertArrayEquals(EXPECTED_MAGIC, Arrays.copyOf(migrated, MAGIC_LENGTH));
        assertEquals((byte) 1, migrated[VERSION_INDEX]);
        assertEquals(payload, SegmentSerializer.readSegment(file));
    }

    /**
     * Test that corrupt legacy bytes are rejected, the file is left intact,
     * and no temporary files remain.
     *
     * @throws IOException if file IO fails
     */
    @Test
    public void testCorruptLegacyThrowsAndLeavesFileIntact() throws IOException {
        Path file = tempDir.resolve("segment-0");
        byte[] corrupt = CORRUPT_LEGACY_BYTES.clone();
        Files.write(file, corrupt);

        assertThrows(IOException.class, () -> SegmentSerializer.readSegment(file));
        assertArrayEquals(corrupt, Files.readAllBytes(file));

        try (Stream<Path> entries = Files.list(tempDir)) {
            assertEquals(1, entries.count());
        }
    }

    /**
     * Test that truncated legacy bytes are rejected, the file is left intact,
     * and no temporary files remain.
     *
     * @throws IOException if file IO fails
     */
    @Test
    public void testTruncatedLegacyThrowsAndLeavesFileIntact() throws IOException {
        Path file = tempDir.resolve("segment-0");
        byte[] legacy = legacyBytes(new ArrayList<>(Arrays.asList("x", "y")));
        byte[] truncated = Arrays.copyOf(legacy, legacy.length / 2);
        Files.write(file, truncated);

        assertThrows(IOException.class, () -> SegmentSerializer.readSegment(file));
        assertArrayEquals(truncated, Files.readAllBytes(file));

        try (Stream<Path> entries = Files.list(tempDir)) {
            assertEquals(1, entries.count());
        }
    }

    /**
     * Test that a large legacy segment (100,000 elements) migrates to ForyV1
     * on first read with zero element loss.
     *
     * @throws IOException if file IO fails
     */
    @Test
    public void testLargeLegacySegmentMigratesOnRead() throws IOException {
        Path file = tempDir.resolve("segment-0");
        List<String> payload = new ArrayList<>(LARGE_ELEMENT_COUNT);
        for (int i = 0; i < LARGE_ELEMENT_COUNT; i++) {
            payload.add("value-" + i);
        }
        Files.write(file, legacyBytes(payload));

        assertEquals(payload, SegmentSerializer.readSegment(file));

        byte[] migrated = Files.readAllBytes(file);
        assertArrayEquals(EXPECTED_MAGIC, Arrays.copyOf(migrated, MAGIC_LENGTH));
        assertEquals(payload, SegmentSerializer.readSegment(file));

        try (Stream<Path> entries = Files.list(tempDir)) {
            assertEquals(1, entries.count());
        }
    }
}
