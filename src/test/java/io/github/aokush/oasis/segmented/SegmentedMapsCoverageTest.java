package io.github.aokush.oasis.segmented;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.aokush.oasis.OasisMap;
import io.github.aokush.oasis.util.Utilities;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.attribute.PosixFilePermission;
import java.util.AbstractMap.SimpleEntry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Branch-coverage tests for {@link SegmentedOasisMap} and
 * {@link SegmentedHashOasisMap} paths not exercised by the legacy suites:
 * overflow-segment lookups, overwrite fallback, compaction variants, cache
 * toggles, and lifecycle failure handling. The two implementations share
 * this battery because their segment logic is identical; each scenario runs
 * against both classes. Characterization tests pin current behavior
 * (including known quirks) without changing it.
 */
public class SegmentedMapsCoverageTest {

    private static final int MEM = 2;
    private static final int SEG = 2;
    private static final int THREE = 3;
    private static final int FOUR = 4;
    private static final int FIVE = 5;
    private static final int SIX = 6;
    private static final int SEVEN = 7;
    private static final int EIGHT = 8;
    private static final int NINE = 9;
    private static final int TEN = 10;
    private static final int TWENTY = 20;
    private static final int TWENTY_TWO = 22;
    private static final int THIRTY = 30;
    private static final int FORTY = 40;
    private static final int FIFTY = 50;
    private static final int SIXTY = 60;
    private static final int SEVENTY = 70;
    private static final int NINETY = 90;
    private static final int NINETY_NINE = 99;
    private static final int FORTY_TWO = 42;
    private static final int OVERWRITE = 999;

    private final List<SegmentedOasisCollection> created = new ArrayList<>();

    private SegmentedOasisMap<Integer, Integer> newImpl() {
        return newImpl(MEM, SEG);
    }

    private SegmentedOasisMap<Integer, Integer> newImpl(int mem, int seg) {
        SegmentedOasisMap<Integer, Integer> map = new SegmentedOasisMap<>(mem, seg);
        created.add(map);
        return map;
    }

    private SegmentedHashOasisMap<Integer, Integer> newHash() {
        return newHash(MEM, SEG);
    }

    private SegmentedHashOasisMap<Integer, Integer> newHash(int mem, int seg) {
        SegmentedHashOasisMap<Integer, Integer> map = new SegmentedHashOasisMap<>(mem, seg);
        created.add(map);
        return map;
    }

    private void putRange(Map<Integer, Integer> map, int count) {
        for (int i = 0; i < count; i++) {
            map.put(Integer.valueOf(i), Integer.valueOf(i * TEN));
        }
    }

    @AfterEach
    public void tearDown() {
        for (SegmentedOasisCollection collection : created) {
            collection.destroy();
        }
        created.clear();
    }

    /**
     * Test of the single-argument (memory capacity) constructor.
     */
    @Test
    public void testOneArgConstructorImpl() {
        SegmentedOasisMap<Integer, Integer> map = new SegmentedOasisMap<>(THREE);
        created.add(map);
        map.put(0, 0);

        assertEquals(1, map.size());
    }

    /**
     * Test of the single-argument (memory capacity) constructor.
     */
    @Test
    public void testOneArgConstructorHash() {
        SegmentedHashOasisMap<Integer, Integer> map = new SegmentedHashOasisMap<>(THREE);
        created.add(map);
        map.put(0, 0);

        assertEquals(1, map.size());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioContainsWrongType(
            M map) {
        putRange(map, THREE);

        assertFalse(map.containsKey(new Object()));
        assertFalse(map.containsKey("not-an-integer"));
        assertFalse(map.containsValue(new Object()));
        assertFalse(map.containsValue("not-an-integer"));
    }

    /**
     * Test of containsKey/containsValue with incompatible argument types.
     */
    @Test
    public void testContainsWrongTypeImpl() {
        scenarioContainsWrongType(newImpl());
    }

    /**
     * Test of containsKey/containsValue with incompatible argument types.
     */
    @Test
    public void testContainsWrongTypeHash() {
        scenarioContainsWrongType(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioContainsKeyWithEmptyMemory(
            M map) {
        putRange(map, THREE);

        assertTrue(map.containsKey(0));
        assertTrue(map.containsKey(2));
        assertFalse(map.containsKey(NINETY_NINE));
    }

    /**
     * Test of containsKey when the memory store is empty (zero capacity).
     */
    @Test
    public void testContainsKeyWithEmptyMemoryImpl() {
        scenarioContainsKeyWithEmptyMemory(newImpl(0, SEG));
    }

    /**
     * Test of containsKey when the memory store is empty (zero capacity).
     */
    @Test
    public void testContainsKeyWithEmptyMemoryHash() {
        scenarioContainsKeyWithEmptyMemory(newHash(0, SEG));
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioContainsValueInSegments(
            M map) {
        putRange(map, FIVE);

        assertTrue(map.containsValue(0));
        assertTrue(map.containsValue(TWENTY));
        assertTrue(map.containsValue(FORTY));
        assertFalse(map.containsValue(NINETY_NINE));
    }

    /**
     * Test of containsValue locating values in each store.
     */
    @Test
    public void testContainsValueInSegmentsImpl() {
        scenarioContainsValueInSegments(newImpl());
    }

    /**
     * Test of containsValue locating values in each store.
     */
    @Test
    public void testContainsValueInSegmentsHash() {
        scenarioContainsValueInSegments(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioContainsNullValue(
            M map) {
        putRange(map, 2);
        map.put(NINE, null);

        assertTrue(map.containsValue(null));
        assertNull(map.get(NINE));
    }

    /**
     * Test of a stored null value being found by containsValue.
     */
    @Test
    public void testContainsNullValueImpl() {
        scenarioContainsNullValue(newImpl());
    }

    /**
     * Test of a stored null value being found by containsValue.
     */
    @Test
    public void testContainsNullValueHash() {
        scenarioContainsNullValue(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioContainsKeySkipsEmptySegment(
            M map) {
        putRange(map, SEVEN);
        map.remove(2);
        map.remove(THREE);

        assertTrue(map.containsKey(FIVE));
        assertFalse(map.containsKey(2));
    }

    /**
     * Test of containsKey skipping an emptied persisted segment.
     */
    @Test
    public void testContainsKeySkipsEmptySegmentImpl() {
        scenarioContainsKeySkipsEmptySegment(newImpl());
    }

    /**
     * Test of containsKey skipping an emptied persisted segment.
     */
    @Test
    public void testContainsKeySkipsEmptySegmentHash() {
        scenarioContainsKeySkipsEmptySegment(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioGetAbsentAndNullStoredValue(
            M map) {
        putRange(map, FIVE);
        map.put(2, null);

        assertNull(map.get(2));
        assertNull(map.get(NINETY_NINE));
    }

    /**
     * Test of get for an absent key and a null-valued persisted entry.
     */
    @Test
    public void testGetAbsentAndNullStoredValueImpl() {
        scenarioGetAbsentAndNullStoredValue(newImpl());
    }

    /**
     * Test of get for an absent key and a null-valued persisted entry.
     */
    @Test
    public void testGetAbsentAndNullStoredValueHash() {
        scenarioGetAbsentAndNullStoredValue(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioPutOverwritePersistedKey(
            M map) {
        putRange(map, FIVE);

        assertEquals(Integer.valueOf(TWENTY), map.put(2, OVERWRITE));
        assertEquals(Integer.valueOf(OVERWRITE), map.get(2));
        assertEquals(FIVE, map.size());
    }

    /**
     * Test of put overwriting a key persisted on disk.
     */
    @Test
    public void testPutOverwritePersistedKeyImpl() {
        scenarioPutOverwritePersistedKey(newImpl());
    }

    /**
     * Test of put overwriting a key persisted on disk.
     */
    @Test
    public void testPutOverwritePersistedKeyHash() {
        scenarioPutOverwritePersistedKey(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioPutOverwriteNewSegmentKey(
            M map) {
        putRange(map, FOUR);
        map.put(FOUR, FORTY);

        assertEquals(Integer.valueOf(FORTY), map.put(FOUR, OVERWRITE));
        assertEquals(Integer.valueOf(OVERWRITE), map.get(FOUR));
        assertEquals(FIVE, map.size());
    }

    /**
     * Test of put overwriting a key in the open segment while disk entries exist.
     */
    @Test
    public void testPutOverwriteNewSegmentKeyImpl() {
        scenarioPutOverwriteNewSegmentKey(newImpl());
    }

    /**
     * Test of put overwriting a key in the open segment while disk entries exist.
     */
    @Test
    public void testPutOverwriteNewSegmentKeyHash() {
        scenarioPutOverwriteNewSegmentKey(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioPutNewKeyWhenMemoryHasRoom(
            M map) {
        putRange(map, FOUR);
        map.remove(0);
        map.put(NINE, NINETY);

        assertEquals(Integer.valueOf(NINETY), map.get(NINE));
        assertEquals(FOUR, map.size());
    }

    /**
     * Test of put filling a freed memory slot while disk entries exist.
     */
    @Test
    public void testPutNewKeyWhenMemoryHasRoomImpl() {
        scenarioPutNewKeyWhenMemoryHasRoom(newImpl());
    }

    /**
     * Test of put filling a freed memory slot while disk entries exist.
     */
    @Test
    public void testPutNewKeyWhenMemoryHasRoomHash() {
        scenarioPutNewKeyWhenMemoryHasRoom(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioPutFallbackFlushesSegment(
            M map) {
        putRange(map, SEVEN);

        assertEquals(SEVEN, map.size());
        assertEquals(2, map.persistedSegmentCount());
        assertEquals(Integer.valueOf(FORTY), map.get(FOUR));
        assertEquals(Integer.valueOf(SIXTY), map.get(SIX));
    }

    /**
     * Test of put flushing the open segment from the fallback path.
     */
    @Test
    public void testPutFallbackFlushesSegmentImpl() {
        scenarioPutFallbackFlushesSegment(newImpl());
    }

    /**
     * Test of put flushing the open segment from the fallback path.
     */
    @Test
    public void testPutFallbackFlushesSegmentHash() {
        scenarioPutFallbackFlushesSegment(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioPutNewKeySkipsEmptySegment(
            M map) {
        putRange(map, FOUR);
        map.remove(2);
        map.remove(THREE);
        map.put(NINE, NINETY);

        assertEquals(THREE, map.size());
        assertEquals(Integer.valueOf(NINETY), map.get(NINE));
    }

    /**
     * Test of put searching past an emptied persisted segment for a new key.
     */
    @Test
    public void testPutNewKeySkipsEmptySegmentImpl() {
        scenarioPutNewKeySkipsEmptySegment(newImpl());
    }

    /**
     * Test of put searching past an emptied persisted segment for a new key.
     */
    @Test
    public void testPutNewKeySkipsEmptySegmentHash() {
        scenarioPutNewKeySkipsEmptySegment(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioPutAll(M map) {
        Map<Integer, Integer> input = new LinkedHashMap<>();
        putRange(input, FIVE);

        map.putAll(input);

        assertEquals(FIVE, map.size());
        assertEquals(Integer.valueOf(FORTY), map.get(FOUR));
    }

    /**
     * Test of putAll with the cache initially disabled.
     */
    @Test
    public void testPutAllCacheOffImpl() {
        SegmentedOasisMap<Integer, Integer> map = newImpl();
        scenarioPutAll(map);
        assertFalse(map.isCacheEnabled());
    }

    /**
     * Test of putAll with the cache initially disabled.
     */
    @Test
    public void testPutAllCacheOffHash() {
        SegmentedHashOasisMap<Integer, Integer> map = newHash();
        scenarioPutAll(map);
        assertFalse(map.isCacheEnabled());
    }

    /**
     * Test of putAll leaving an externally enabled cache enabled.
     */
    @Test
    public void testPutAllCacheOnImpl() {
        SegmentedOasisMap<Integer, Integer> map = newImpl();
        map.enableCache();
        scenarioPutAll(map);
        assertTrue(map.isCacheEnabled());
    }

    /**
     * Test of putAll leaving an externally enabled cache enabled.
     */
    @Test
    public void testPutAllCacheOnHash() {
        SegmentedHashOasisMap<Integer, Integer> map = newHash();
        map.enableCache();
        scenarioPutAll(map);
        assertTrue(map.isCacheEnabled());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioRemoveVariants(M map) {
        putRange(map, SEVEN);

        assertEquals(Integer.valueOf(TWENTY), map.remove(2));
        assertEquals(Integer.valueOf(SIXTY), map.remove(SIX));
        assertNull(map.remove(NINETY_NINE));
        assertNull(map.remove(new Object()));
        assertEquals(FIVE, map.size());

        map.put(NINE, null);
        assertNull(map.remove(NINE));
        assertEquals(FIVE, map.size());
    }

    /**
     * Test of remove across stores, absent keys, wrong types, and null values.
     */
    @Test
    public void testRemoveVariantsImpl() {
        scenarioRemoveVariants(newImpl());
    }

    /**
     * Test of remove across stores, absent keys, wrong types, and null values.
     */
    @Test
    public void testRemoveVariantsHash() {
        scenarioRemoveVariants(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioClearWithCache(M map) {
        map.enableCache();
        putRange(map, FIVE);

        map.clear();

        assertEquals(0, map.size());
        assertEquals(0, map.persistedSegmentCount());
        assertTrue(map.isEmpty());
    }

    /**
     * Test of clear with the cache enabled.
     */
    @Test
    public void testClearWithCacheImpl() {
        scenarioClearWithCache(newImpl());
    }

    /**
     * Test of clear with the cache enabled.
     */
    @Test
    public void testClearWithCacheHash() {
        scenarioClearWithCache(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioClearEmpty(M map) {
        map.clear();

        assertEquals(0, map.size());
    }

    /**
     * Test of clear on an empty map.
     */
    @Test
    public void testClearEmptyImpl() {
        scenarioClearEmpty(newImpl());
    }

    /**
     * Test of clear on an empty map.
     */
    @Test
    public void testClearEmptyHash() {
        scenarioClearEmpty(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioClearMemoryOnly(M map) {
        putRange(map, 2);

        map.clear();

        assertEquals(0, map.size());
        assertTrue(map.isEmpty());
    }

    /**
     * Test of clear on a memory-only map.
     */
    @Test
    public void testClearMemoryOnlyImpl() {
        scenarioClearMemoryOnly(newImpl());
    }

    /**
     * Test of clear on a memory-only map.
     */
    @Test
    public void testClearMemoryOnlyHash() {
        scenarioClearMemoryOnly(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioClearUndeletableSegment(
            M map) throws Exception {
        putRange(map, FOUR);
        File segment = new File(map.instanceStore(), "segment-0");
        Files.delete(segment.toPath());
        Files.createDirectory(segment.toPath());
        Files.writeString(segment.toPath().resolve("inner.txt"), "x");

        map.clear();

        assertEquals(0, map.size());
        assertEquals(0, map.persistedSegmentCount());
    }

    /**
     * Test of clear logging and continuing when a segment file cannot be
     * deleted (replaced by a non-empty directory).
     */
    @Test
    public void testClearUndeletableSegmentImpl() throws Exception {
        scenarioClearUndeletableSegment(newImpl());
    }

    /**
     * Test of clear logging and continuing when a segment file cannot be
     * deleted (replaced by a non-empty directory).
     */
    @Test
    public void testClearUndeletableSegmentHash() throws Exception {
        scenarioClearUndeletableSegment(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioViewsSkipEmptySegment(
            M map) {
        putRange(map, SEVEN);
        map.remove(2);
        map.remove(THREE);

        assertEquals(new HashSet<>(Arrays.asList(0, 1, FOUR, FIVE, SIX)), map.keySet());
        assertEquals(FIVE, map.values().size());
        assertTrue(map.values().containsAll(Arrays.asList(0, TEN, FORTY, FIFTY, SIXTY)));
        assertEquals(FIVE, map.entrySet().size());
        assertTrue(map.entrySet().contains(new SimpleEntry<>(FOUR, FORTY)));
    }

    /**
     * Test of keySet/values/entrySet skipping an emptied segment.
     */
    @Test
    public void testViewsSkipEmptySegmentImpl() {
        scenarioViewsSkipEmptySegment(newImpl());
    }

    /**
     * Test of keySet/values/entrySet skipping an emptied segment.
     */
    @Test
    public void testViewsSkipEmptySegmentHash() {
        scenarioViewsSkipEmptySegment(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioEmptyMapOperations(
            M map) {
        assertTrue(map.isEmpty());
        assertEquals(0, map.size());
        assertFalse(map.containsKey(1));
        assertFalse(map.containsValue(TEN));
        assertNull(map.get(1));
        assertTrue(map.keySet().isEmpty());
        assertTrue(map.values().isEmpty());
        assertTrue(map.entrySet().isEmpty());
        assertNull(map.remove(1));
    }

    /**
     * Test of read operations on an empty map.
     */
    @Test
    public void testEmptyMapOperationsImpl() {
        scenarioEmptyMapOperations(newImpl());
    }

    /**
     * Test of read operations on an empty map.
     */
    @Test
    public void testEmptyMapOperationsHash() {
        scenarioEmptyMapOperations(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioNullKey(M map) {
        map.put(null, Integer.valueOf(FORTY_TWO));

        assertEquals(1, map.size());
        assertEquals(Integer.valueOf(FORTY_TWO), map.get(null));
        assertTrue(map.containsKey(null));
    }

    /**
     * Test of storing and reading a null key in memory.
     */
    @Test
    public void testNullKeyImpl() {
        scenarioNullKey(newImpl());
    }

    /**
     * Test of storing and reading a null key in memory.
     */
    @Test
    public void testNullKeyHash() {
        scenarioNullKey(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioDestroyLifecycle(M map) {
        putRange(map, THREE);

        map.destroy();

        assertThrows(IllegalStateException.class, () -> map.put(NINE, NINETY));
        assertThrows(IllegalStateException.class, () -> map.get(0));
        map.destroy();
    }

    /**
     * Test of destroy lifecycle: operations fail afterwards, second destroy
     * is a no-op.
     */
    @Test
    public void testDestroyLifecycleImpl() {
        scenarioDestroyLifecycle(newImpl());
    }

    /**
     * Test of destroy lifecycle: operations fail afterwards, second destroy
     * is a no-op.
     */
    @Test
    public void testDestroyLifecycleHash() {
        scenarioDestroyLifecycle(newHash());
    }

    /** Test double whose finalize always fails to prove destroy resilience. */
    private static final class ExplodingImplMap extends SegmentedOasisMap<Integer, Integer> {

        @Override
        @SuppressWarnings("removal")
        protected void finalize() {
            throw new IllegalStateException("Simulated finalize failure");
        }
    }

    /**
     * Test of destroy completing when finalize throws (SegmentedOasisMap).
     */
    @Test
    public void testDestroyWhenFinalizeThrowsImpl() {
        ExplodingImplMap map = new ExplodingImplMap();
        map.put(0, 0);

        map.destroy();

        assertThrows(IllegalStateException.class, () -> map.put(1, TEN));
    }

    /** Test double whose finalize always fails to prove destroy resilience. */
    private static final class ExplodingHashMap extends SegmentedHashOasisMap<Integer, Integer> {

        @Override
        @SuppressWarnings("removal")
        protected void finalize() {
            throw new IllegalStateException("Simulated finalize failure");
        }
    }

    /**
     * Test of destroy completing when finalize throws (SegmentedHashOasisMap).
     */
    @Test
    public void testDestroyWhenFinalizeThrowsHash() {
        ExplodingHashMap map = new ExplodingHashMap();
        map.put(0, 0);

        map.destroy();

        assertThrows(IllegalStateException.class, () -> map.put(1, TEN));
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioGetWithMissingSegmentFile(
            M map) throws Exception {
        putRange(map, FOUR);
        Files.delete(new File(map.instanceStore(), "segment-0").toPath());

        assertThrows(NullPointerException.class, () -> map.get(2));
    }

    /**
     * Test of reading with a missing segment file fails (current behavior:
     * the store read is logged and a null segment propagates as NPE).
     */
    @Test
    public void testGetWithMissingSegmentFileImpl() throws Exception {
        scenarioGetWithMissingSegmentFile(newImpl());
    }

    /**
     * Test of reading with a missing segment file fails (current behavior:
     * the store read is logged and a null segment propagates as NPE).
     */
    @Test
    public void testGetWithMissingSegmentFileHash() throws Exception {
        scenarioGetWithMissingSegmentFile(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioWriteSegmentFailure(
            M map) {
        putRange(map, 2);
        Utilities.rmdir(new File(map.instanceStore()));

        map.put(2, TWENTY);
        map.put(THREE, THIRTY);

        assertEquals(FOUR, map.size());
    }

    /**
     * Test of segment writes failing silently (logged) when the store
     * directory has been removed.
     */
    @Test
    public void testWriteSegmentFailureImpl() {
        scenarioWriteSegmentFailure(newImpl());
    }

    /**
     * Test of segment writes failing silently (logged) when the store
     * directory has been removed.
     */
    @Test
    public void testWriteSegmentFailureHash() {
        scenarioWriteSegmentFailure(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCacheTransitions(
            M map) {
        assertFalse(map.isCacheEnabled());
        map.disableCache();
        assertFalse(map.isCacheEnabled());
        map.enableCache();
        assertTrue(map.isCacheEnabled());
        map.enableCache();
        assertTrue(map.isCacheEnabled());
        map.disableCache();
        assertFalse(map.isCacheEnabled());
    }

    /**
     * Test of cache enable/disable state transitions.
     */
    @Test
    public void testCacheTransitionsImpl() {
        scenarioCacheTransitions(newImpl());
    }

    /**
     * Test of cache enable/disable state transitions.
     */
    @Test
    public void testCacheTransitionsHash() {
        scenarioCacheTransitions(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCacheLoadsSegmentOnDemand(
            M map) {
        putRange(map, FIVE);
        map.enableCache();

        assertEquals(Integer.valueOf(TWENTY), map.get(2));
        assertEquals(Integer.valueOf(THIRTY), map.get(THREE));

        map.disableCache();
        assertEquals(Integer.valueOf(TWENTY), map.get(2));
    }

    /**
     * Test of reading a persisted segment through the cache loads it on demand.
     */
    @Test
    public void testCacheLoadsSegmentOnDemandImpl() {
        scenarioCacheLoadsSegmentOnDemand(newImpl());
    }

    /**
     * Test of reading a persisted segment through the cache loads it on demand.
     */
    @Test
    public void testCacheLoadsSegmentOnDemandHash() {
        scenarioCacheLoadsSegmentOnDemand(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCompactMemoryOnly(
            M map) {
        putRange(map, 2);

        map.compact();

        assertEquals(2, map.size());
        assertEquals(Integer.valueOf(TEN), map.get(1));
        assertEquals(0, map.persistedSegmentCount());
    }

    /**
     * Test of compact on a memory-only map.
     */
    @Test
    public void testCompactMemoryOnlyImpl() {
        scenarioCompactMemoryOnly(newImpl());
    }

    /**
     * Test of compact on a memory-only map.
     */
    @Test
    public void testCompactMemoryOnlyHash() {
        scenarioCompactMemoryOnly(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCompactMovesSegments(
            M map) {
        putRange(map, SIX);
        map.remove(0);
        map.remove(1);

        map.compact();

        assertEquals(FOUR, map.size());
        assertEquals(1, map.persistedSegmentCount());
        assertEquals(Integer.valueOf(TWENTY), map.get(2));
        assertEquals(Integer.valueOf(FORTY), map.get(FOUR));
    }

    /**
     * Test of compact rebalancing segments and removing emptied ones.
     */
    @Test
    public void testCompactMovesSegmentsImpl() {
        scenarioCompactMovesSegments(newImpl());
    }

    /**
     * Test of compact rebalancing segments and removing emptied ones.
     */
    @Test
    public void testCompactMovesSegmentsHash() {
        scenarioCompactMovesSegments(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCompactPartialCacheSkips(
            M map) {
        putRange(map, SEVEN);
        map.enableCache();
        assertEquals(Integer.valueOf(TWENTY), map.get(2));

        map.compact();

        assertEquals(SEVEN, map.size());
        assertEquals(Integer.valueOf(FIFTY), map.get(FIVE));
    }

    /**
     * Test of compact skipping work when the cache is only partly loaded.
     */
    @Test
    public void testCompactPartialCacheSkipsImpl() {
        scenarioCompactPartialCacheSkips(newImpl());
    }

    /**
     * Test of compact skipping work when the cache is only partly loaded.
     */
    @Test
    public void testCompactPartialCacheSkipsHash() {
        scenarioCompactPartialCacheSkips(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCompactWithCacheEnabled(
            M map) {
        putRange(map, FOUR);
        map.enableCache();
        assertEquals(Integer.valueOf(TWENTY), map.get(2));
        map.remove(0);

        map.compact();

        assertEquals(THREE, map.size());
        assertEquals(1, map.persistedSegmentCount());
        assertEquals(Integer.valueOf(TWENTY), map.get(2));
        assertEquals(Integer.valueOf(THIRTY), map.get(THREE));
    }

    /**
     * Test of compact with a fully loaded cache partially moving a segment.
     */
    @Test
    public void testCompactWithCacheEnabledImpl() {
        scenarioCompactWithCacheEnabled(newImpl());
    }

    /**
     * Test of compact with a fully loaded cache partially moving a segment.
     */
    @Test
    public void testCompactWithCacheEnabledHash() {
        scenarioCompactWithCacheEnabled(newHash());
    }

    private <M extends OasisMap<Integer, Integer>
            & SegmentedOasisCollection> void scenarioCompactRemoveEmptySegmentsUndeletable(
            M map) throws Exception {
        putRange(map, SEVEN);
        map.remove(SIX);
        map.remove(0);
        map.remove(1);
        File store = new File(map.instanceStore());
        Set<PosixFilePermission> before = Files.getPosixFilePermissions(store.toPath());
        try {
            Files.setPosixFilePermissions(store.toPath(),
                    EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_EXECUTE));

            map.compact();

            assertEquals(1, map.persistedSegmentCount());
            assertEquals(FOUR, map.size());
        } finally {
            Files.setPosixFilePermissions(store.toPath(), before);
        }
    }

    /**
     * Test of compact logging and continuing when an emptied segment file
     * cannot be deleted (read-only store directory).
     */
    @Test
    public void testCompactRemoveEmptySegmentsUndeletableImpl() throws Exception {
        scenarioCompactRemoveEmptySegmentsUndeletable(newImpl());
    }

    /**
     * Test of compact logging and continuing when an emptied segment file
     * cannot be deleted (read-only store directory).
     */
    @Test
    public void testCompactRemoveEmptySegmentsUndeletableHash() throws Exception {
        scenarioCompactRemoveEmptySegmentsUndeletable(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCompactFastWholeSegment(
            M map) {
        putRange(map, FOUR);
        map.remove(0);
        map.remove(1);

        map.compactFast();

        assertEquals(2, map.size());
        assertEquals(Integer.valueOf(TWENTY), map.get(2));
        assertEquals(Integer.valueOf(THIRTY), map.get(THREE));
        assertEquals(0, map.persistedSegmentCount());
    }

    /**
     * Test of compactFast moving a whole segment into memory.
     */
    @Test
    public void testCompactFastWholeSegmentImpl() {
        scenarioCompactFastWholeSegment(newImpl());
    }

    /**
     * Test of compactFast moving a whole segment into memory.
     */
    @Test
    public void testCompactFastWholeSegmentHash() {
        scenarioCompactFastWholeSegment(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCompactFastPartialSegment(
            M map) {
        putRange(map, FOUR);
        map.remove(0);

        map.compactFast();

        assertEquals(THREE, map.size());
        assertEquals(Integer.valueOf(TWENTY), map.get(2));
        assertEquals(1, map.persistedSegmentCount());
    }

    /**
     * Test of compactFast moving part of a segment into memory.
     */
    @Test
    public void testCompactFastPartialSegmentImpl() {
        scenarioCompactFastPartialSegment(newImpl());
    }

    /**
     * Test of compactFast moving part of a segment into memory.
     */
    @Test
    public void testCompactFastPartialSegmentHash() {
        scenarioCompactFastPartialSegment(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCompactFastWholeNewSegment(
            M map) {
        putRange(map, FIVE);
        map.remove(0);
        map.remove(1);

        map.compactFast();

        assertEquals(THREE, map.size());
        assertEquals(Integer.valueOf(FORTY), map.get(FOUR));
    }

    /**
     * Test of compactFast pulling everything from the open segment into memory.
     */
    @Test
    public void testCompactFastWholeNewSegmentImpl() {
        scenarioCompactFastWholeNewSegment(newImpl(THREE, FOUR));
    }

    /**
     * Test of compactFast pulling everything from the open segment into memory.
     */
    @Test
    public void testCompactFastWholeNewSegmentHash() {
        scenarioCompactFastWholeNewSegment(newHash(THREE, FOUR));
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCompactFastPartialNewSegment(
            M map) {
        putRange(map, SEVEN);
        map.remove(0);

        map.compactFast();

        assertEquals(SIX, map.size());
        assertEquals(Integer.valueOf(THIRTY), map.get(THREE));
        assertEquals(Integer.valueOf(SIXTY), map.get(SIX));
    }

    /**
     * Test of compactFast pulling part of the open segment into memory.
     */
    @Test
    public void testCompactFastPartialNewSegmentImpl() {
        scenarioCompactFastPartialNewSegment(newImpl(THREE, FIVE));
    }

    /**
     * Test of compactFast pulling part of the open segment into memory.
     */
    @Test
    public void testCompactFastPartialNewSegmentHash() {
        scenarioCompactFastPartialNewSegment(newHash(THREE, FIVE));
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCompactFastSkipsEmptySegment(
            M map) {
        putRange(map, SEVEN);
        map.remove(2);
        map.remove(THREE);
        map.remove(0);

        map.compactFast();

        assertEquals(FOUR, map.size());
        assertEquals(Integer.valueOf(FORTY), map.get(FOUR));
    }

    /**
     * Test of compactFast skipping an emptied segment in its tracker.
     */
    @Test
    public void testCompactFastSkipsEmptySegmentImpl() {
        scenarioCompactFastSkipsEmptySegment(newImpl());
    }

    /**
     * Test of compactFast skipping an emptied segment in its tracker.
     */
    @Test
    public void testCompactFastSkipsEmptySegmentHash() {
        scenarioCompactFastSkipsEmptySegment(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCompactFastEmpty(M map) {
        map.compactFast();

        assertEquals(0, map.size());
    }

    /**
     * Test of compactFast on an empty map.
     */
    @Test
    public void testCompactFastEmptyImpl() {
        scenarioCompactFastEmpty(newImpl());
    }

    /**
     * Test of compactFast on an empty map.
     */
    @Test
    public void testCompactFastEmptyHash() {
        scenarioCompactFastEmpty(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCompactFastFullMemory(
            M map) {
        putRange(map, FIVE);

        map.compactFast();

        assertEquals(FIVE, map.size());
        assertEquals(1, map.persistedSegmentCount());
    }

    /**
     * Test of compactFast with a full memory store.
     */
    @Test
    public void testCompactFastFullMemoryImpl() {
        scenarioCompactFastFullMemory(newImpl());
    }

    /**
     * Test of compactFast with a full memory store.
     */
    @Test
    public void testCompactFastFullMemoryHash() {
        scenarioCompactFastFullMemory(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCompactFastCacheEnabled(
            M map) {
        putRange(map, FIVE);
        map.remove(0);
        map.enableCache();

        map.compactFast();

        assertEquals(FOUR, map.size());
        assertEquals(1, map.persistedSegmentCount());
        assertEquals(Integer.valueOf(TWENTY), map.get(2));
    }

    /**
     * Test of compactFast being a no-op while the cache is enabled.
     */
    @Test
    public void testCompactFastCacheEnabledImpl() {
        scenarioCompactFastCacheEnabled(newImpl());
    }

    /**
     * Test of compactFast being a no-op while the cache is enabled.
     */
    @Test
    public void testCompactFastCacheEnabledHash() {
        scenarioCompactFastCacheEnabled(newHash());
    }

    private <M extends OasisMap<Integer, Integer>
            & SegmentedOasisCollection> void scenarioPutIntoMemoryAfterEmptiedSegment(
            M map) {
        putRange(map, FOUR);
        map.remove(2);
        map.remove(THREE);
        map.remove(0);

        map.put(NINE, NINETY);

        assertEquals(2, map.size());
        assertEquals(Integer.valueOf(NINETY), map.get(NINE));
        assertEquals(1, map.persistedSegmentCount());
    }

    /**
     * Test of put filling freed memory after the only segment was emptied
     * (the internal cache-disable compaction moves nothing).
     */
    @Test
    public void testPutIntoMemoryAfterEmptiedSegmentImpl() {
        scenarioPutIntoMemoryAfterEmptiedSegment(newImpl());
    }

    /**
     * Test of put filling freed memory after the only segment was emptied
     * (the internal cache-disable compaction moves nothing).
     */
    @Test
    public void testPutIntoMemoryAfterEmptiedSegmentHash() {
        scenarioPutIntoMemoryAfterEmptiedSegment(newHash());
    }

    /**
     * Test of the cache segment lookup returning null while the cache is
     * disabled. Invoked by reflection because the public segment lookup
     * only delegates to it while cached.
     */
    @Test
    public void testGetSegmentFromCacheWhenNotCachedImpl() throws Exception {
        SegmentedOasisMap<Integer, Integer> map = newImpl();
        java.lang.reflect.Method method = SegmentedOasisMap.class.getDeclaredMethod(
                "getSegmentFromCache", String.class);
        method.setAccessible(true);

        assertNull(method.invoke(map, "segment-0"));
    }

    /**
     * Test of the cache segment lookup returning null while the cache is
     * disabled. Invoked by reflection because the public segment lookup
     * only delegates to it while cached.
     */
    @Test
    public void testGetSegmentFromCacheWhenNotCachedHash() throws Exception {
        SegmentedHashOasisMap<Integer, Integer> map = newHash();
        java.lang.reflect.Method method = SegmentedHashOasisMap.class.getDeclaredMethod(
                "getSegmentFromCache", String.class);
        method.setAccessible(true);

        assertNull(method.invoke(map, "segment-0"));
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioEmptyNewSegmentQueries(
            M map) {
        putRange(map, 2);
        map.put(2, TWENTY);
        map.remove(2);

        assertFalse(map.containsKey(2));
        assertFalse(map.containsValue(TWENTY));
        assertTrue(map.containsValue(0));
        assertNull(map.get(2));
        assertEquals(new java.util.HashSet<>(Arrays.asList(0, 1)), new java.util.HashSet<>(map.keySet()));
        assertEquals(2, map.values().size());
        assertEquals(2, map.entrySet().size());
    }

    /**
     * Test of queries with an existing but empty new segment.
     */
    @Test
    public void testEmptyNewSegmentQueriesImpl() {
        scenarioEmptyNewSegmentQueries(newImpl());
    }

    /**
     * Test of queries with an existing but empty new segment.
     */
    @Test
    public void testEmptyNewSegmentQueriesHash() {
        scenarioEmptyNewSegmentQueries(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioEmptyMemoryQueries(
            M map) {
        putRange(map, FOUR);
        map.remove(0);
        map.remove(1);

        assertEquals(2, map.size());
        assertEquals(Integer.valueOf(TWENTY), map.get(2));
        assertTrue(map.containsKey(2));
        assertFalse(map.containsKey(0));
        assertTrue(map.containsValue(TWENTY));
        assertFalse(map.containsValue(0));
        assertEquals(new java.util.HashSet<>(Arrays.asList(2, THREE)), new java.util.HashSet<>(map.keySet()));
        assertEquals(2, map.values().size());
        assertEquals(2, map.entrySet().size());
        assertNull(map.remove(NINETY_NINE));
        assertEquals(Integer.valueOf(TWENTY), map.remove(2));
        assertEquals(1, map.size());
        assertEquals(Integer.valueOf(THIRTY), map.get(THREE));
    }

    /**
     * Test of queries and removal with an empty memory store.
     */
    @Test
    public void testEmptyMemoryQueriesImpl() {
        scenarioEmptyMemoryQueries(newImpl());
    }

    /**
     * Test of queries and removal with an empty memory store.
     */
    @Test
    public void testEmptyMemoryQueriesHash() {
        scenarioEmptyMemoryQueries(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioEmptyPersistedSegmentQueries(
            M map) {
        putRange(map, EIGHT);
        map.remove(2);
        map.remove(THREE);

        assertEquals(Integer.valueOf(FORTY), map.get(FOUR));
        assertTrue(map.containsValue(FORTY));
        assertTrue(map.containsKey(FOUR));
        assertFalse(map.containsKey(2));

        assertEquals(Integer.valueOf(FIFTY), map.remove(FIVE));
        assertEquals(FIVE, map.size());

        map.put(FOUR, FORTY_TWO);
        assertEquals(Integer.valueOf(FORTY_TWO), map.get(FOUR));

        map.put(NINE, NINETY);
        assertEquals(Integer.valueOf(NINETY), map.get(NINE));
        assertEquals(Integer.valueOf(SIXTY), map.get(SIX));
        assertEquals(SIX, map.size());
    }

    /**
     * Test of queries scanning past an emptied persisted segment.
     */
    @Test
    public void testEmptyPersistedSegmentQueriesImpl() {
        scenarioEmptyPersistedSegmentQueries(newImpl());
    }

    /**
     * Test of queries scanning past an emptied persisted segment.
     */
    @Test
    public void testEmptyPersistedSegmentQueriesHash() {
        scenarioEmptyPersistedSegmentQueries(newHash());
    }

    private <M extends OasisMap<Integer, Integer>
            & SegmentedOasisCollection> void scenarioPutIntoMemoryAfterEmptiedSegmentAndNewSegment(
            M map) {
        putRange(map, EIGHT);
        map.remove(2);
        map.remove(THREE);
        map.remove(0);

        map.put(NINE, NINETY);

        assertEquals(SIX, map.size());
        assertEquals(Integer.valueOf(NINETY), map.get(NINE));
        assertEquals(Integer.valueOf(TEN), map.get(1));
        assertEquals(Integer.valueOf(FORTY), map.get(FOUR));
        assertEquals(Integer.valueOf(SEVENTY), map.get(SEVEN));
        assertEquals(2, map.persistedSegmentCount());
    }

    /**
     * Test of put filling freed memory after scanning an emptied segment
     * while a new segment is open.
     */
    @Test
    public void testPutIntoMemoryAfterEmptiedSegmentAndNewSegmentImpl() {
        scenarioPutIntoMemoryAfterEmptiedSegmentAndNewSegment(newImpl());
    }

    /**
     * Test of put filling freed memory after scanning an emptied segment
     * while a new segment is open.
     */
    @Test
    public void testPutIntoMemoryAfterEmptiedSegmentAndNewSegmentHash() {
        scenarioPutIntoMemoryAfterEmptiedSegmentAndNewSegment(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioPutAbsentWithNullNewSegment(
            M map) {
        putRange(map, FOUR);

        map.put(NINE, NINETY);

        assertEquals(FIVE, map.size());
        assertEquals(Integer.valueOf(NINETY), map.get(NINE));
        assertEquals(Integer.valueOf(TWENTY), map.get(2));
    }

    /**
     * Test of put of an absent key when no new segment is open and memory
     * is full.
     */
    @Test
    public void testPutAbsentWithNullNewSegmentImpl() {
        scenarioPutAbsentWithNullNewSegment(newImpl());
    }

    /**
     * Test of put of an absent key when no new segment is open and memory
     * is full.
     */
    @Test
    public void testPutAbsentWithNullNewSegmentHash() {
        scenarioPutAbsentWithNullNewSegment(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioPutOverwriteInNewSegment(
            M map) {
        putRange(map, 2);
        map.put(2, TWENTY);
        map.put(2, TWENTY_TWO);

        assertEquals(Integer.valueOf(TWENTY_TWO), map.get(2));
        assertEquals(THREE, map.size());
    }

    /**
     * Test of put overwriting a key held in the new segment.
     */
    @Test
    public void testPutOverwriteInNewSegmentImpl() {
        scenarioPutOverwriteInNewSegment(newImpl());
    }

    /**
     * Test of put overwriting a key held in the new segment.
     */
    @Test
    public void testPutOverwriteInNewSegmentHash() {
        scenarioPutOverwriteInNewSegment(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCompactUncachedThenCached(
            M map) {
        putRange(map, FIVE);

        map.compact();

        assertEquals(FIVE, map.size());
        assertEquals(Integer.valueOf(FORTY), map.get(FOUR));

        map.enableCache();
        map.compact();

        assertEquals(FIVE, map.size());
        assertEquals(Integer.valueOf(TWENTY), map.get(2));
    }

    /**
     * Test of compact without and with the cache enabled.
     */
    @Test
    public void testCompactUncachedThenCachedImpl() {
        scenarioCompactUncachedThenCached(newImpl());
    }

    /**
     * Test of compact without and with the cache enabled.
     */
    @Test
    public void testCompactUncachedThenCachedHash() {
        scenarioCompactUncachedThenCached(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCompactWithEmptiedSegment(
            M map) {
        putRange(map, SIX);
        map.remove(2);
        map.remove(THREE);
        map.remove(0);

        map.compact();

        assertEquals(THREE, map.size());
        assertEquals(Integer.valueOf(TEN), map.get(1));
        assertEquals(Integer.valueOf(FORTY), map.get(FOUR));
    }

    /**
     * Test of compact with an emptied persisted segment.
     */
    @Test
    public void testCompactWithEmptiedSegmentImpl() {
        scenarioCompactWithEmptiedSegment(newImpl());
    }

    /**
     * Test of compact with an emptied persisted segment.
     */
    @Test
    public void testCompactWithEmptiedSegmentHash() {
        scenarioCompactWithEmptiedSegment(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCompactFastMemoryOnly(
            M map) {
        putRange(map, 2);

        map.compactFast();

        assertEquals(2, map.size());
        assertEquals(Integer.valueOf(TEN), map.get(1));
    }

    /**
     * Test of compactFast on a memory-only map.
     */
    @Test
    public void testCompactFastMemoryOnlyImpl() {
        scenarioCompactFastMemoryOnly(newImpl());
    }

    /**
     * Test of compactFast on a memory-only map.
     */
    @Test
    public void testCompactFastMemoryOnlyHash() {
        scenarioCompactFastMemoryOnly(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCompactFastTrackerNonEmpty(
            M map) {
        putRange(map, FIVE);
        map.remove(0);

        map.compactFast();

        assertEquals(FOUR, map.size());
        assertEquals(Integer.valueOf(TWENTY), map.get(2));
        assertEquals(Integer.valueOf(THIRTY), map.get(THREE));
    }

    /**
     * Test of compactFast with persisted segments present.
     */
    @Test
    public void testCompactFastTrackerNonEmptyImpl() {
        scenarioCompactFastTrackerNonEmpty(newImpl());
    }

    /**
     * Test of compactFast with persisted segments present.
     */
    @Test
    public void testCompactFastTrackerNonEmptyHash() {
        scenarioCompactFastTrackerNonEmpty(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCompactFastNewSegmentEmpty(
            M map) {
        putRange(map, 2);
        map.put(2, TWENTY);
        map.remove(2);
        map.remove(0);

        map.compactFast();

        assertEquals(1, map.size());
        assertEquals(Integer.valueOf(TEN), map.get(1));
    }

    /**
     * Test of compactFast with an existing but empty new segment.
     */
    @Test
    public void testCompactFastNewSegmentEmptyImpl() {
        scenarioCompactFastNewSegmentEmpty(newImpl());
    }

    /**
     * Test of compactFast with an existing but empty new segment.
     */
    @Test
    public void testCompactFastNewSegmentEmptyHash() {
        scenarioCompactFastNewSegmentEmpty(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCompactDeletableEmptySegment(
            M map) {
        putRange(map, SEVEN);
        map.remove(SIX);
        map.remove(0);
        map.remove(1);

        map.compact();

        assertEquals(FOUR, map.size());
        assertEquals(Integer.valueOf(TWENTY), map.get(2));
        assertEquals(Integer.valueOf(FIFTY), map.get(FIVE));
        assertEquals(1, map.persistedSegmentCount());
    }

    /**
     * Test of compact deleting an emptied segment file when the store
     * directory is writable.
     */
    @Test
    public void testCompactDeletableEmptySegmentImpl() {
        scenarioCompactDeletableEmptySegment(newImpl());
    }

    /**
     * Test of compact deleting an emptied segment file when the store
     * directory is writable.
     */
    @Test
    public void testCompactDeletableEmptySegmentHash() {
        scenarioCompactDeletableEmptySegment(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCompactOnEmpty(
            M map) {
        map.compact();
        map.compactFast();

        assertEquals(0, map.size());
        assertTrue(map.isEmpty());
    }

    /**
     * Test of compact and compactFast on an empty map.
     */
    @Test
    public void testCompactOnEmptyImpl() {
        scenarioCompactOnEmpty(newImpl());
    }

    /**
     * Test of compact and compactFast on an empty map.
     */
    @Test
    public void testCompactOnEmptyHash() {
        scenarioCompactOnEmpty(newHash());
    }

    /**
     * Test of put reaching the insertion fallback with an empty segment
     * tracker. The tracker-empty state with entries beyond memory and the
     * new segment is not reachable through the public API (persisted
     * entries imply tracked segments), so the size field is inflated by
     * reflection to enter the fallback directly.
     */
    @Test
    public void testPutWithEmptyTrackerAfterSizeInflationImpl() throws Exception {
        SegmentedOasisMap<Integer, Integer> map = newImpl();
        putRange(map, 2);
        java.lang.reflect.Field field = SegmentedOasisMap.class.getDeclaredField("size");
        field.setAccessible(true);
        field.setInt(map, FIVE);

        map.put(NINE, NINETY);

        assertEquals(Integer.valueOf(NINETY), map.get(NINE));
        assertEquals(Integer.valueOf(0), map.get(0));
    }

    /**
     * Test of put reaching the insertion fallback with an empty segment
     * tracker. The tracker-empty state with entries beyond memory and the
     * new segment is not reachable through the public API (persisted
     * entries imply tracked segments), so the size field is inflated by
     * reflection to enter the fallback directly.
     */
    @Test
    public void testPutWithEmptyTrackerAfterSizeInflationHash() throws Exception {
        SegmentedHashOasisMap<Integer, Integer> map = newHash();
        putRange(map, 2);
        java.lang.reflect.Field field = SegmentedHashOasisMap.class.getDeclaredField("size");
        field.setAccessible(true);
        field.setInt(map, FIVE);

        map.put(NINE, NINETY);

        assertEquals(Integer.valueOf(NINETY), map.get(NINE));
        assertEquals(Integer.valueOf(0), map.get(0));
    }

    private <M extends OasisMap<Integer, Integer>
            & SegmentedOasisCollection> void scenarioCompactFastWithEmptyPersistedSegment(
            M map) {
        putRange(map, SIX);
        map.remove(2);
        map.remove(THREE);
        map.remove(0);

        map.compactFast();

        assertEquals(THREE, map.size());
        assertEquals(Integer.valueOf(FORTY), map.get(FOUR));
        assertEquals(Integer.valueOf(TEN), map.get(1));
    }

    /**
     * Test of compactFast when a persisted segment is empty, so the
     * tracker stays non-empty while memory has room.
     */
    @Test
    public void testCompactFastWithEmptyPersistedSegmentImpl() {
        scenarioCompactFastWithEmptyPersistedSegment(newImpl());
    }

    /**
     * Test of compactFast when a persisted segment is empty, so the
     * tracker stays non-empty while memory has room.
     */
    @Test
    public void testCompactFastWithEmptyPersistedSegmentHash() {
        scenarioCompactFastWithEmptyPersistedSegment(newHash());
    }

    private <M extends OasisMap<Integer, Integer> & SegmentedOasisCollection> void scenarioCompactFastPartialMemory(
            M map) {
        putRange(map, 1);

        map.compactFast();

        assertEquals(1, map.size());
        assertEquals(Integer.valueOf(0), map.get(0));
    }

    /**
     * Test of compactFast with room in memory and no open segment.
     */
    @Test
    public void testCompactFastPartialMemoryImpl() {
        scenarioCompactFastPartialMemory(newImpl());
    }

    /**
     * Test of compactFast with room in memory and no open segment.
     */
    @Test
    public void testCompactFastPartialMemoryHash() {
        scenarioCompactFastPartialMemory(newHash());
    }

    /**
     * Test of the shutdown-hook cleanup removing registered directories
     * (invoked directly so coverage does not depend on JVM-exit timing).
     */
    @Test
    @SuppressWarnings("unchecked")
    public void testCleanupDirectoriesOnExitImpl() throws Exception {
        java.lang.reflect.Field field = SegmentedOasisMap.class.getDeclaredField("DIRECTORIES_TO_CLEAN");
        field.setAccessible(true);
        java.util.Queue<String> queue = (java.util.Queue<String>) field.get(null);
        queue.clear();
        java.nio.file.Path dir = Files.createTempDirectory("oasis-cleanup-");
        Files.writeString(dir.resolve("inner.txt"), "x");
        queue.add(dir.toAbsolutePath().toString());

        SegmentedOasisMap.cleanupDirectoriesOnExit();

        assertFalse(Files.exists(dir));

        java.nio.file.Path dir2 = Files.createTempDirectory("oasis-hook-");
        queue.add(dir2.toAbsolutePath().toString());
        SegmentedOasisMap.SHUTDOWN_HOOK.run();
        assertFalse(Files.exists(dir2));
    }

    /**
     * Test of the shutdown-hook cleanup removing registered directories
     * (hash flavor).
     */
    @Test
    @SuppressWarnings("unchecked")
    public void testCleanupDirectoriesOnExitHash() throws Exception {
        java.lang.reflect.Field field = SegmentedHashOasisMap.class.getDeclaredField("DIRECTORIES_TO_CLEAN");
        field.setAccessible(true);
        java.util.Queue<String> queue = (java.util.Queue<String>) field.get(null);
        queue.clear();
        java.nio.file.Path dir = Files.createTempDirectory("oasis-cleanup-");
        Files.writeString(dir.resolve("inner.txt"), "x");
        queue.add(dir.toAbsolutePath().toString());

        SegmentedHashOasisMap.cleanupDirectoriesOnExit();

        assertFalse(Files.exists(dir));

        java.nio.file.Path dir2 = Files.createTempDirectory("oasis-hook-");
        queue.add(dir2.toAbsolutePath().toString());
        SegmentedHashOasisMap.SHUTDOWN_HOOK.run();
        assertFalse(Files.exists(dir2));
    }
}
