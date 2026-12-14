package io.github.aokush.oasis.segmented;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import org.apache.fory.Fory;
import org.apache.fory.ThreadSafeFory;
import org.apache.fory.exception.DeserializationException;

/**
 * Internal codec for persisted segment payloads.
 *
 * <p>Writes the ForyV1 framing (magic bytes, format version, then the Fory
 * serialized payload). Brand-new segment files are written directly;
 * replacing an existing file (overwrites and legacy migration rewrites) goes
 * via a temporary file followed by an atomic move, so the previous content
 * survives until the replacement is complete. This class is package-private
 * and its format is an internal storage detail; it must never be used to
 * decode externally supplied payloads.</p>
 */
final class SegmentSerializer {

    private static final byte[] MAGIC = {'O', 'A', 'S', 'F'};
    private static final byte FORMAT_VERSION = 1;
    private static final int VERSION_OFFSET = MAGIC.length;
    private static final int HEADER_SIZE = MAGIC.length + 1;
    private static final String TEMP_PREFIX = "oasis-segment-";
    private static final String TEMP_SUFFIX = ".tmp";

    private static final ThreadSafeFory FORY = Fory.builder()
            .withXlang(false)
            .requireClassRegistration(false)
            .buildThreadSafeFory();

    private SegmentSerializer() {
    }

    /**
     * Serializes a segment payload to Fory bytes.
     *
     * @param payload the payload object to serialize
     * @return the Fory bytes for the payload
     */
    static byte[] serializePayload(Object payload) {
        return FORY.execute(fory -> fory.serialize(payload));
    }

    /**
     * Deserializes a segment payload from Fory bytes.
     *
     * @param bytes the Fory bytes to deserialize
     * @return the deserialized payload object
     */
    static Object deserializePayload(byte[] bytes) {
        return FORY.execute(fory -> fory.deserialize(bytes));
    }

    /**
     * Writes a segment payload to the given file in ForyV1 framing. When the
     * file already exists it is replaced via a temporary file followed by an
     * atomic move, leaving the previous content untouched on failure and no
     * temporary files behind; a brand-new file is written directly.
     *
     * @param payload the payload object to write
     * @param file the destination segment file
     * @throws IOException if writing or moving the segment file fails
     */
    static void writeSegment(Object payload, Path file) throws IOException {
        byte[] payloadBytes = serializePayload(payload);
        if (Files.exists(file)) {
            writeAtomically(file, payloadBytes);
        } else {
            writeFramed(file, payloadBytes);
        }
    }

    private static void writeAtomically(Path file, byte[] payloadBytes) throws IOException {
        Path absoluteFile = file.toAbsolutePath();
        Path tempFile = Files.createTempFile(absoluteFile.getParent(), TEMP_PREFIX, TEMP_SUFFIX);
        try {
            writeFramed(tempFile, payloadBytes);
            Files.move(tempFile, absoluteFile, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            tempFile.toFile().delete();
            throw exception;
        }
    }

    /**
     * Reads a segment payload written in ForyV1 framing.
     *
     * @param file the segment file to read
     * @return the deserialized payload object
     * @throws IOException if the file is not a readable ForyV1 segment
     */
    static Object readSegment(Path file) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        if (!hasMagic(bytes)) {
            return readLegacyAndMigrate(file, bytes);
        }
        if (bytes.length < HEADER_SIZE || bytes[VERSION_OFFSET] != FORMAT_VERSION) {
            throw new IOException("Unsupported segment format version in " + file);
        }
        byte[] payloadBytes = Arrays.copyOfRange(bytes, HEADER_SIZE, bytes.length);
        try {
            return deserializePayload(payloadBytes);
        } catch (DeserializationException | IllegalArgumentException exception) {
            throw new IOException("Corrupt segment data in " + file, exception);
        }
    }

    private static Object readLegacyAndMigrate(Path file, byte[] bytes) throws IOException {
        Object payload;
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
            payload = in.readObject();
        } catch (IOException | ClassNotFoundException exception) {
            throw new IOException("Corrupt legacy segment data in " + file, exception);
        }
        writeSegment(payload, file);
        return payload;
    }

    private static void writeFramed(Path file, byte[] payloadBytes) throws IOException {
        byte[] framed = new byte[HEADER_SIZE + payloadBytes.length];
        System.arraycopy(MAGIC, 0, framed, 0, MAGIC.length);
        framed[VERSION_OFFSET] = FORMAT_VERSION;
        System.arraycopy(payloadBytes, 0, framed, HEADER_SIZE, payloadBytes.length);
        Files.write(file, framed);
    }

    private static boolean hasMagic(byte[] bytes) {
        return Arrays.equals(Arrays.copyOf(bytes, MAGIC.length), MAGIC);
    }
}
