package io.github.aokush.oasis.segmented;

import static org.junit.jupiter.api.Assertions.*;

import io.github.aokush.oasis.OasisList;
import io.github.aokush.oasis.util.Utilities;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.attribute.PosixFilePermission;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Branch-coverage tests for {@link SegmentedOasisList} paths not exercised by
 * the legacy suite: overflow-segment lookups, iterator mutation, compaction
 * variants, cache toggles, and lifecycle failure handling. Characterization
 * tests pin current behavior (including known quirks) without changing it.
 */
public class SegmentedOasisListCoverageTest {

    private static final int MEM = 2;
    private static final int SEG = 2;
    private static final int THREE = 3;
    private static final int FOUR = 4;
    private static final int FIVE = 5;
    private static final int SIX = 6;
    private static final int SEVEN = 7;
    private static final int EIGHT = 8;
    private static final int NINE = 9;
    private static final int EIGHTY_EIGHT = 88;
    private static final int NINETY_NINE = 99;

    private final List<SegmentedOasisList<Integer>> created = new ArrayList<>();

    private SegmentedOasisList<Integer> newList() {
        return newList(MEM, SEG);
    }

    private SegmentedOasisList<Integer> newList(int mem, int seg) {
        SegmentedOasisList<Integer> list = new SegmentedOasisList<>(mem, seg);
        created.add(list);
        return list;
    }

    private void addRange(SegmentedOasisList<Integer> list, int count) {
        for (int i = 0; i < count; i++) {
            list.add(Integer.valueOf(i));
        }
    }

    @AfterEach
    public void tearDown() {
        for (SegmentedOasisList<Integer> list : created) {
            list.destroy();
        }
        created.clear();
    }

    /**
     * Test of contains with an element of an incompatible type.
     */
    @Test
    public void testContainsWrongTypeReturnsFalse() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, THREE);

        assertFalse(list.contains("not-an-integer"));
    }

    /**
     * Test of contains when the memory store is empty (zero in-memory
     * capacity): segments are not consulted (current behavior).
     */
    @Test
    public void testContainsWhenMemoryStoreEmpty() {
        SegmentedOasisList<Integer> list = newList(0, SEG);
        addRange(list, THREE);

        assertFalse(list.contains(Integer.valueOf(1)));
    }

    /**
     * Test of contains locating an element in a persisted segment.
     */
    @Test
    public void testContainsInPersistedSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);

        assertTrue(list.contains(Integer.valueOf(2)));
        assertFalse(list.contains(Integer.valueOf(NINETY_NINE)));
    }

    /**
     * Test of contains when a persisted segment has been emptied.
     */
    @Test
    public void testContainsAfterSegmentEmptied() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);
        list.removeAll(Arrays.asList(Integer.valueOf(2), Integer.valueOf(THREE)));

        assertTrue(list.contains(FOUR));
        assertTrue(list.contains(Integer.valueOf(0)));
        assertFalse(list.contains(Integer.valueOf(NINETY_NINE)));
    }

    /**
     * Test of typed toArray on an empty list returns the argument array.
     */
    @Test
    public void testToArrayTypedEmptyList() {
        SegmentedOasisList<Integer> list = newList();
        Integer[] array = new Integer[0];

        assertSame(array, list.toArray(array));
        assertEquals(0, list.toArray().length);
    }

    /**
     * Test of typed toArray returning list contents.
     */
    @Test
    public void testToArrayTypedNonEmpty() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FOUR);

        Integer[] result = list.toArray(new Integer[0]);
        assertArrayEquals(new Integer[] {0, 1, 2, THREE}, result);
    }

    /**
     * Test of typed toArray with an incompatible array type.
     */
    @Test
    public void testToArrayTypedIncompatibleThrows() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, THREE);

        assertThrows(ArrayStoreException.class, () -> list.toArray(new String[0]));
    }

    /**
     * Test of remove(Object) for an element persisted on disk.
     */
    @Test
    public void testRemoveObjectFromPersistedSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);

        assertTrue(list.remove(Integer.valueOf(2)));
        assertEquals(FOUR, list.size());
        assertFalse(list.contains(Integer.valueOf(2)));
    }

    /**
     * Test of remove(Object) falling through an emptied segment to the
     * in-memory segment.
     */
    @Test
    public void testRemoveObjectFromNewSegmentAfterEmptiedSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);
        list.removeAll(Arrays.asList(Integer.valueOf(2), Integer.valueOf(THREE)));

        assertTrue(list.remove(Integer.valueOf(FOUR)));
        assertFalse(list.contains(FOUR));
    }

    /**
     * Test of remove(Object) with an empty memory store.
     */
    @Test
    public void testRemoveObjectWithEmptyMemoryStore() {
        SegmentedOasisList<Integer> list = newList(0, SEG);
        addRange(list, FOUR);

        assertTrue(list.remove(Integer.valueOf(2)));
        assertEquals(THREE, list.size());
    }

    /**
     * Test of addAll adding every element.
     */
    @Test
    public void testAddAllAddsElements() {
        SegmentedOasisList<Integer> list = newList();

        assertTrue(list.addAll(Arrays.asList(0, 1, 2, THREE)));
        assertEquals(FOUR, list.size());
        assertEquals(2, list.get(2));
    }

    /**
     * Test of removeAll across memory, persisted, and new segments.
     */
    @Test
    public void testRemoveAllAcrossStores() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, EIGHT);

        boolean removed = list.removeAll(Arrays.asList(0, 2, SIX));

        assertTrue(removed);
        assertEquals(FIVE, list.size());
        assertEquals(Arrays.asList(1, THREE, FOUR, FIVE, SEVEN), new ArrayList<>(list));
    }

    /**
     * Test of removeAll with no matching elements returns false.
     */
    @Test
    public void testRemoveAllNoMatchReturnsFalse() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, THREE);

        assertFalse(list.removeAll(Collections.singletonList(NINETY_NINE)));
        assertEquals(THREE, list.size());
    }

    /**
     * Test of removeAll on an empty list returns false.
     */
    @Test
    public void testRemoveAllOnEmptyList() {
        SegmentedOasisList<Integer> list = newList();

        assertFalse(list.removeAll(Collections.singletonList(0)));
    }

    /**
     * Test of retainAll with an empty memory store.
     */
    @Test
    public void testRetainAllWithEmptyMemoryStore() {
        SegmentedOasisList<Integer> list = newList(0, SEG);
        addRange(list, FOUR);

        assertTrue(list.retainAll(Arrays.asList(1, THREE)));
        assertEquals(2, list.size());
    }

    /**
     * Test of retainAll leaving unchanged segments alone.
     */
    @Test
    public void testRetainAllLeavingSegmentsUnchanged() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);

        boolean changed = list.retainAll(Arrays.asList(0, 1, 2, THREE, FOUR, NINETY_NINE));

        assertFalse(changed);
        assertEquals(FIVE, list.size());
    }

    /**
     * Test of clear on a small list without a cache.
     */
    @Test
    public void testClearSmallList() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, 2);

        list.clear();

        assertEquals(0, list.size());
        assertTrue(list.isEmpty());
    }

    /**
     * Test of clear with the cache enabled.
     */
    @Test
    public void testClearWithCacheEnabled() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);
        list.enableCache();

        list.clear();

        assertEquals(0, list.size());
        assertEquals(0, list.persistedSegmentCount());
    }

    /**
     * Test of clear logging and continuing when a segment file cannot be
     * deleted (replaced by a non-empty directory).
     */
    @Test
    public void testClearWithUndeletableSegmentFile() throws Exception {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);
        File segment = new File(list.instanceStore(), "segment-0");
        Files.delete(segment.toPath());
        Files.createDirectory(segment.toPath());
        Files.writeString(segment.toPath().resolve("inner.txt"), "x");

        list.clear();

        assertEquals(0, list.size());
    }

    /**
     * Test of get bounds checking.
     */
    @Test
    public void testGetOutOfBoundsThrows() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, THREE);

        assertThrows(IndexOutOfBoundsException.class, () -> list.get(-1));
        assertThrows(IndexOutOfBoundsException.class, () -> list.get(THREE));
    }

    /**
     * Test of get returning a stored null from the memory store when no
     * segment exists yet.
     */
    @Test
    public void testGetNullElementFromMemory() {
        SegmentedOasisList<Integer> list = newList(MEM, FOUR);
        list.add(null);
        list.add(Integer.valueOf(SEVEN));

        assertNull(list.get(0));
        assertEquals(SEVEN, list.get(1));
    }

    /**
     * Test of get returning a stored null from a persisted segment when the
     * following segment is too small to shadow the index.
     */
    @Test
    public void testGetNullElementInSegment() {
        SegmentedOasisList<Integer> list = newList(MEM, THREE);
        addRange(list, 2);
        list.add(Integer.valueOf(2));
        list.add(Integer.valueOf(THREE));
        list.add(null);
        list.add(FOUR);

        assertNull(list.get(FOUR));
    }

    /**
     * Test of set bounds checking.
     */
    @Test
    public void testSetOutOfBoundsThrows() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, THREE);

        assertThrows(IndexOutOfBoundsException.class, () -> list.set(-1, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> list.set(THREE, 0));
    }

    /**
     * Test of set in the first and second persisted segments.
     */
    @Test
    public void testSetInPersistedSegments() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, SIX);

        assertEquals(THREE, list.set(THREE, NINETY_NINE));
        assertEquals(FIVE, list.set(FIVE, FOUR));
        assertEquals(NINETY_NINE, list.get(THREE));
        assertEquals(FOUR, list.get(FIVE));
        assertEquals(SIX, list.size());
    }

    /**
     * Test of set in the not-yet-persisted segment.
     */
    @Test
    public void testSetInNewSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);

        assertEquals(FOUR, list.set(FOUR, NINETY_NINE));
        assertEquals(NINETY_NINE, list.get(FOUR));
    }

    /**
     * Test of set replacing a stored null in the memory store.
     */
    @Test
    public void testSetNullValuedSlotWithoutSegment() {
        SegmentedOasisList<Integer> list = newList(MEM, FOUR);
        list.add(null);
        list.add(Integer.valueOf(1));

        assertNull(list.set(0, FIVE));
        assertEquals(FIVE, list.get(0));
    }

    /**
     * Test of indexed add in the first and second persisted segments.
     */
    @Test
    public void testAddAtIndexInPersistedSegments() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, SIX);

        list.add(THREE, NINETY_NINE);
        list.add(SIX, EIGHTY_EIGHT);

        assertEquals(EIGHT, list.size());
        assertEquals(NINETY_NINE, list.get(THREE));
        assertEquals(EIGHTY_EIGHT, list.get(SIX));
    }

    /**
     * Test of indexed add into the open segment flushing it to disk.
     */
    @Test
    public void testAddAtIndexInNewSegmentFlushes() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);

        list.add(FOUR, NINETY_NINE);

        assertEquals(SIX, list.size());
        assertEquals(NINETY_NINE, list.get(FOUR));
        assertEquals(FOUR, list.get(FIVE));
        assertEquals(2, list.persistedSegmentCount());
        assertArrayEquals(new Integer[] {0, 1, 2, THREE, NINETY_NINE, FOUR}, list.toArray());
    }

    /**
     * Test of indexed add bounds checking (including append position, which
     * current behavior rejects).
     */
    @Test
    public void testAddAtIndexOutOfBoundsThrows() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, THREE);

        assertThrows(IndexOutOfBoundsException.class, () -> list.add(-1, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> list.add(THREE, 0));
    }

    /**
     * Test of indexed remove bounds checking.
     */
    @Test
    public void testRemoveAtIndexOutOfBoundsThrows() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, THREE);

        assertThrows(IndexOutOfBoundsException.class, () -> list.remove(-1));
        assertThrows(IndexOutOfBoundsException.class, () -> list.remove(THREE));
    }

    /**
     * Test of removing a stored null by index: the element is removed but
     * the reported size is not decremented (current behavior).
     */
    @Test
    public void testRemoveNullElementKeepsSize() {
        SegmentedOasisList<Integer> list = newList(MEM, FOUR);
        list.add(null);
        list.add(Integer.valueOf(1));

        assertNull(list.remove(0));
        assertEquals(2, list.size());
    }

    /**
     * Test of indexed remove from the open segment.
     */
    @Test
    public void testRemoveAtIndexFromNewSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);

        assertEquals(FOUR, list.remove(FOUR));
        assertEquals(FOUR, list.size());
    }

    /**
     * Test of indexOf across the second persisted segment and open segment.
     */
    @Test
    public void testIndexOfInSecondSegmentAndNewSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, SEVEN);

        assertEquals(FIVE, list.indexOf(FIVE));
        assertEquals(SIX, list.indexOf(SIX));
        assertEquals(-1, list.indexOf(NINETY_NINE));
    }

    /**
     * Test of indexOf on an empty list.
     */
    @Test
    public void testIndexOfEmptyList() {
        SegmentedOasisList<Integer> list = newList();

        assertEquals(-1, list.indexOf(0));
    }

    /**
     * Test of lastIndexOf when the last occurrence is in the open segment.
     */
    @Test
    public void testLastIndexOfInNewSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FOUR);
        list.add(Integer.valueOf(2));

        assertEquals(FOUR, list.lastIndexOf(2));
    }

    /**
     * Test of lastIndexOf when the last occurrence is persisted, and on an
     * empty list.
     */
    @Test
    public void testLastIndexOfInPersistedSegmentAndEmpty() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);

        assertEquals(THREE, list.lastIndexOf(THREE));

        SegmentedOasisList<Integer> empty = newList();
        assertEquals(-1, empty.lastIndexOf(0));
        assertEquals(FOUR, list.lastIndexOf(FOUR));
    }

    /**
     * Test of subList within memory and spanning into a persisted segment.
     */
    @Test
    public void testSubListWithinMemoryAndSpanning() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);

        assertEquals(Arrays.asList(0, 1), new ArrayList<>(list.subList(0, 2)));
        assertEquals(Arrays.asList(1, 2, THREE), new ArrayList<>(list.subList(1, FOUR)));
    }

    /**
     * Test of subList entirely inside the second persisted segment.
     */
    @Test
    public void testSubListWithinSecondPersistedSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, SEVEN);

        assertEquals(Arrays.asList(FOUR, FIVE), new ArrayList<>(list.subList(FOUR, SIX)));
    }

    /**
     * Test of subList spanning partial segments into the open segment.
     */
    @Test
    public void testSubListIntoNewSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, NINE);

        assertEquals(Arrays.asList(SIX, SEVEN, EIGHT), new ArrayList<>(list.subList(SIX, NINE)));
        assertEquals(Collections.singletonList(EIGHT), new ArrayList<>(list.subList(EIGHT, NINE)));
    }

    /**
     * Test of subList spanning from the middle of a segment across the next
     * segment: current behavior throws (characterization).
     */
    @Test
    public void testSubListSpanningSegmentsThrows() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, NINE);

        assertThrows(IndexOutOfBoundsException.class, () -> list.subList(FIVE, SEVEN));
    }

    /**
     * Test of subList invalid ranges throwing.
     */
    @Test
    public void testSubListInvalidRangesThrow() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FOUR);

        assertThrows(IndexOutOfBoundsException.class, () -> list.subList(-1, 2));
        assertThrows(IndexOutOfBoundsException.class, () -> list.subList(2, 1));
        assertThrows(IndexOutOfBoundsException.class, () -> list.subList(0, FIVE));
    }

    /**
     * Test of cache enable/disable state transitions.
     */
    @Test
    public void testCacheEnableDisableTransitions() {
        SegmentedOasisList<Integer> list = newList();

        assertFalse(list.isCacheEnabled());
        list.disableCache();
        list.enableCache();
        assertTrue(list.isCacheEnabled());
        list.enableCache();
        list.disableCache();
        assertFalse(list.isCacheEnabled());

        addRange(list, THREE);
        list.enableCache();
        assertTrue(list.isCacheEnabled());
        list.disableCache();
        assertFalse(list.isCacheEnabled());
        assertEquals(THREE, list.size());
    }

    /**
     * Test of compact when a segment grew beyond its capacity via indexed
     * add (rebalancing branch).
     */
    @Test
    public void testCompactWithOversizedSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);
        list.add(2, NINETY_NINE);

        list.compact();

        assertEquals(SIX, list.size());
        assertTrue(list.contains(NINETY_NINE));
    }

    /**
     * Test of compact removing a segment emptied by removeAll; also covers
     * compact on a memory-only list.
     */
    @Test
    public void testCompactRemovesEmptiedSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FOUR);
        list.removeAll(Arrays.asList(2, THREE));
        assertEquals(0, list.persistedSegmentCount());

        list.compact();

        assertEquals(0, list.persistedSegmentCount());
        assertEquals(2, list.size());
    }

    /**
     * Test of compact logging and continuing when an emptied segment file
     * cannot be deleted (read-only store directory).
     */
    @Test
    public void testCompactRemoveEmptySegmentsWithUndeletableFile() throws Exception {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, SEVEN);
        list.remove(SIX);
        list.remove(0);
        list.remove(0);
        File store = new File(list.instanceStore());
        Set<PosixFilePermission> before = Files.getPosixFilePermissions(store.toPath());
        try {
            Files.setPosixFilePermissions(store.toPath(),
                    EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_EXECUTE));

            list.compact();

            assertEquals(1, list.persistedSegmentCount());
            assertEquals(FOUR, list.size());
        } finally {
            Files.setPosixFilePermissions(store.toPath(), before);
        }
    }

    /**
     * Test of compactFast moving a whole segment into memory.
     */
    @Test
    public void testCompactFastMovesWholeSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FOUR);
        list.remove(0);
        list.remove(0);

        list.compactFast();

        assertEquals(2, list.size());
        assertEquals(2, list.get(0));
        assertEquals(0, list.persistedSegmentCount());
    }

    /**
     * Test of compactFast moving part of a segment into memory.
     */
    @Test
    public void testCompactFastMovesPartialSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FOUR);
        list.remove(0);

        list.compactFast();

        assertEquals(THREE, list.size());
        assertEquals(THREE, list.get(2));
        assertEquals(0, list.persistedSegmentCount());
    }

    /**
     * Test of compactFast pulling everything from the open segment into
     * memory.
     */
    @Test
    public void testCompactFastMovesWholeNewSegment() {
        SegmentedOasisList<Integer> list = newList(THREE, FOUR);
        addRange(list, FIVE);
        list.remove(0);

        list.compactFast();

        assertEquals(FOUR, list.size());
        assertEquals(Arrays.asList(1, 2, THREE, FOUR), new ArrayList<>(list));
    }

    /**
     * Test of compactFast pulling part of the open segment into memory.
     */
    @Test
    public void testCompactFastMovesPartialNewSegment() {
        SegmentedOasisList<Integer> list = newList(THREE, FIVE);
        list.add(0);
        list.add(1);
        list.add(2);
        list.add(THREE);
        list.add(FOUR);
        list.add(FIVE);
        list.add(SIX);
        list.remove(0);

        list.compactFast();

        assertEquals(SIX, list.size());
        assertEquals(Arrays.asList(1, 2, THREE, FOUR, FIVE, SIX), new ArrayList<>(list));
    }

    /**
     * Test of compactFast skipping an emptied segment in its tracker.
     */
    @Test
    public void testCompactFastSkipsEmptySegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, SEVEN);
        list.removeAll(Arrays.asList(2, THREE));
        list.remove(0);

        list.compactFast();

        assertEquals(FOUR, list.size());
        assertEquals(FIVE, list.get(2));
    }

    /**
     * Test of compactFast no-op cases: empty list, full memory, cache on.
     */
    @Test
    public void testCompactFastNoOps() {
        SegmentedOasisList<Integer> empty = newList();
        empty.compactFast();
        assertEquals(0, empty.size());

        SegmentedOasisList<Integer> full = newList();
        addRange(full, FIVE);
        full.compactFast();
        assertEquals(FIVE, full.size());
        assertEquals(1, full.persistedSegmentCount());

        full.enableCache();
        full.compactFast();
        assertEquals(FIVE, full.size());
    }

    /**
     * Test of destroy lifecycle: operations fail afterwards, second destroy
     * is a no-op.
     */
    @Test
    public void testDestroyThenOperationsThrow() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, THREE);

        list.destroy();

        assertThrows(IllegalStateException.class, list::size);
        assertThrows(IllegalStateException.class, () -> list.add(0));
        list.destroy();
    }

    private static final class ExplodingFinalizeList extends SegmentedOasisList<Integer> {

        // Simulates a finalize failure to prove destroy() resilience (R-04).
        @Override
        @SuppressWarnings("removal")
        protected void finalize() {
            throw new IllegalStateException("Simulated finalize failure");
        }
    }

    /**
     * Test of destroy completing when finalize throws.
     */
    @Test
    public void testDestroyWhenFinalizeThrows() {
        ExplodingFinalizeList list = new ExplodingFinalizeList();
        list.add(Integer.valueOf(0));

        list.destroy();

        assertThrows(IllegalStateException.class, list::size);
    }

    /**
     * Test of hashCode with and without an open segment.
     */
    @Test
    public void testHashCodeBranches() {
        SegmentedOasisList<Integer> small = newList();
        addRange(small, 2);
        int smallHash = small.hashCode();

        SegmentedOasisList<Integer> big = newList();
        addRange(big, FOUR);
        int bigHash = big.hashCode();

        assertEquals(smallHash, small.hashCode());
        assertNotEquals(smallHash, bigHash);
    }

    /**
     * Test of itemInMem reporting the memory-resident count.
     */
    @Test
    public void testItemInMem() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);

        assertEquals(2, list.itemInMem());
    }

    /**
     * Test of equals across identity, null, type, size, memory, open-segment
     * and fully-equal comparisons.
     */
    @Test
    public void testEqualsVariants() {
        SegmentedOasisList<Integer> list = newList(MEM, FOUR);
        addRange(list, THREE);

        assertTrue(list.equals(list));
        assertFalse(list.equals(null));
        assertFalse(list.equals(new ArrayList<>()));

        SegmentedOasisList<Integer> smaller = newList(MEM, FOUR);
        addRange(smaller, 2);
        assertFalse(list.equals(smaller));

        SegmentedOasisList<Integer> differentMemory = newList(MEM, FOUR);
        differentMemory.add(NINE);
        differentMemory.add(1);
        differentMemory.add(2);
        assertFalse(list.equals(differentMemory));

        SegmentedOasisList<Integer> differentSegment = newList(MEM, FOUR);
        differentSegment.add(0);
        differentSegment.add(1);
        differentSegment.add(NINE);
        assertFalse(list.equals(differentSegment));

        SegmentedOasisList<Integer> equal = newList(MEM, FOUR);
        addRange(equal, THREE);
        assertTrue(list.equals(equal));
        assertTrue(equal.equals(list));
    }

    /**
     * Test of reading a persisted segment through the cache loads it on
     * demand.
     */
    @Test
    public void testGetSegmentFromCacheLoadsOnDemand() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);
        list.enableCache();

        assertEquals(THREE, list.get(THREE));
        assertEquals(2, list.get(2));
    }

    /**
     * Test of reading with a missing segment file fails (current behavior:
     * the store read is logged and a null segment propagates as NPE).
     */
    @Test
    public void testGetWithMissingSegmentFileThrows() throws Exception {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);
        Files.delete(new File(list.instanceStore(), "segment-0").toPath());

        assertThrows(NullPointerException.class, () -> list.get(2));
    }

    /**
     * Test of segment writes failing silently (logged) when the store
     * directory has been removed.
     */
    @Test
    public void testWriteSegmentFailureIsLogged() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, 2);
        Utilities.rmdir(new File(list.instanceStore()));

        list.add(Integer.valueOf(2));
        list.add(Integer.valueOf(THREE));
        list.add(FOUR);

        assertEquals(FIVE, list.size());
    }

    /**
     * Test of iterator remove after previous, and illegal remove states.
     */
    @Test
    public void testIteratorRemoveStates() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FOUR);

        ListIterator<Integer> iterator = list.listIterator();
        assertThrows(IllegalStateException.class, iterator::remove);

        assertEquals(0, iterator.next());
        assertEquals(0, iterator.previous());
        iterator.remove();
        assertEquals(THREE, list.size());
        assertThrows(IllegalStateException.class, iterator::remove);
    }

    /**
     * Test of iterator set after previous.
     */
    @Test
    public void testIteratorSetAfterPrevious() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, THREE);

        ListIterator<Integer> iterator = list.listIterator();
        iterator.next();
        iterator.next();
        assertEquals(1, iterator.previous());
        iterator.set(NINETY_NINE);

        assertEquals(NINETY_NINE, list.get(1));
    }

    /**
     * Test of iterator set wrapping failures from a shrunken backing list.
     */
    @Test
    public void testIteratorSetAfterShrinkWrapsException() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, 2);

        ListIterator<Integer> iterator = list.listIterator();
        iterator.next();
        iterator.next();
        list.remove(Integer.valueOf(0));

        assertThrows(IllegalArgumentException.class, () -> iterator.set(NINETY_NINE));
    }

    /**
     * Test of iterator set after destroy rethrows IllegalStateException.
     */
    @Test
    public void testIteratorSetAfterDestroyRethrows() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, THREE);

        Iterator<Integer> iterator = list.iterator();
        iterator.next();
        list.destroy();

        assertThrows(IllegalStateException.class, () -> iteratorSet(list));
    }

    private void iteratorSet(OasisList<Integer> list) {
        ListIterator<Integer> iterator = list.listIterator();
        iterator.next();
        iterator.set(NINETY_NINE);
    }

    /**
     * Test of iterator add at the end and in the middle.
     */
    @Test
    public void testIteratorAddAtEndAndMiddle() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, 2);

        ListIterator<Integer> iterator = list.listIterator();
        iterator.next();
        iterator.next();
        iterator.add(Integer.valueOf(2));
        assertEquals(2, list.get(2));

        ListIterator<Integer> middle = list.listIterator();
        middle.next();
        middle.add(NINETY_NINE);
        assertEquals(NINETY_NINE, list.get(1));
    }

    /**
     * Test of iterator add after destroy wraps the failure.
     */
    @Test
    public void testIteratorAddAfterDestroyWrapsException() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, THREE);

        ListIterator<Integer> iterator = list.listIterator();
        iterator.next();
        list.destroy();

        assertThrows(IllegalArgumentException.class, () -> iterator.add(NINETY_NINE));
    }

    /**
     * Test of the positioned iterator constructor rejecting bad indexes.
     */
    @Test
    public void testIteratorConstructorRejectsOutOfRangeIndex() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, 2);

        assertThrows(IndexOutOfBoundsException.class,
                () -> new SegmentedOasisList.OasisSegmentedListIterator<Integer>(list, 2));
        assertThrows(IndexOutOfBoundsException.class,
                () -> new SegmentedOasisList.OasisSegmentedListIterator<Integer>(list, -1));
    }

    /**
     * Test of contains with a non-serializable probe (cast failure path).
     */
    @Test
    public void testContainsNonSerializableProbeReturnsFalse() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, THREE);

        assertFalse(list.contains(new Object()));
    }

    /**
     * Test of typed toArray on a memory-only list (no open segment).
     */
    @Test
    public void testToArrayMemoryOnlyList() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, 2);

        assertArrayEquals(new Integer[] {0, 1}, list.toArray(new Integer[0]));
    }

    private static final class RejectingAddList extends SegmentedOasisList<Integer> {

        @Override
        public boolean add(Integer element) {
            return false;
        }
    }

    /**
     * Test of addAll stopping when add reports failure.
     */
    @Test
    public void testAddAllBreaksWhenAddReturnsFalse() {
        RejectingAddList list = new RejectingAddList();

        assertFalse(list.addAll(Arrays.asList(0, 1, 2)));
        assertEquals(0, list.size());
    }

    /**
     * Test of add returning false when the backing memory store rejects the
     * element. The memory store is swapped by reflection because no public
     * path makes ArrayList.add fail.
     */
    @Test
    public void testAddReturnsFalseWhenMemoryStoreRejects() throws Exception {
        SegmentedOasisList<Integer> list = newList();
        java.lang.reflect.Field field = SegmentedOasisList.class.getDeclaredField("memoryStore");
        field.setAccessible(true);
        ArrayList<Integer> rejecting = new ArrayList<Integer>() {
            @Override
            public boolean add(Integer element) {
                return false;
            }
        };
        field.set(list, rejecting);

        assertFalse(list.add(Integer.valueOf(0)));
        assertEquals(0, list.size());
    }

    /**
     * Test of remove(Object) on a memory-only list.
     */
    @Test
    public void testRemoveObjectOnMemoryOnlyList() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, 2);

        assertFalse(list.remove(Integer.valueOf(NINETY_NINE)));
        assertEquals(2, list.size());
        assertTrue(list.remove(Integer.valueOf(0)));
        assertEquals(1, list.size());
    }

    /**
     * Test of set on a stored null in a persisted segment also writing the
     * open segment (current behavior).
     */
    @Test
    public void testSetNullInSegmentClobbersNewSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, 2);
        list.add(null);
        list.add(THREE);
        list.add(FOUR);

        assertEquals(FOUR, list.set(2, NINETY_NINE));
        assertEquals(NINETY_NINE, list.get(2));
        assertEquals(NINETY_NINE, list.get(FOUR));
    }

    /**
     * Test of set on a stored null deep in a persisted segment leaving the
     * open segment untouched (current behavior).
     */
    @Test
    public void testSetNullInSegmentAtOffsetLeavesNewSegment() {
        SegmentedOasisList<Integer> list = newList(MEM, THREE);
        addRange(list, 2);
        list.add(THREE);
        list.add(null);
        list.add(FOUR);
        list.add(FIVE);

        assertNull(list.set(THREE, NINETY_NINE));
        assertEquals(NINETY_NINE, list.get(THREE));
        assertEquals(FOUR, list.get(FOUR));
        assertEquals(FIVE, list.get(FIVE));
    }

    /**
     * Test of indexed add losing the element after a null removal inflated
     * the reported size and the indexed-add flush nulled the open segment
     * (current behavior).
     */
    @Test
    public void testAddAtIndexAfterNullRemovalLosesElement() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FOUR);
        list.add(null);
        list.add(FOUR, NINETY_NINE);

        assertNull(list.remove(FIVE));
        assertEquals(SIX, list.size());

        list.add(FIVE, EIGHTY_EIGHT);

        assertEquals(SEVEN, list.size());
        assertNull(list.get(FIVE));
        assertNull(list.get(SIX));
    }

    /**
     * Test of removing a stored null from a persisted segment also removing
     * from the open segment (current behavior).
     */
    @Test
    public void testRemoveNullInSegmentClobbersNewSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, 2);
        list.add(null);
        list.add(THREE);
        list.add(FOUR);

        assertEquals(FOUR, list.remove(2));
        assertEquals(FOUR, list.size());
        assertEquals(THREE, list.get(2));
    }

    /**
     * Test of removing a stored null at a segment boundary keeping the
     * reported size (current behavior).
     */
    @Test
    public void testRemoveNullInSegmentAtBoundaryKeepsSize() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, 2);
        list.add(2);
        list.add(null);
        list.add(FOUR);

        assertNull(list.remove(THREE));
        assertEquals(FIVE, list.size());
        assertEquals(FOUR, list.get(THREE));
    }

    /**
     * Test of indexOf with the open segment nulled by an indexed-add flush.
     */
    @Test
    public void testIndexOfAbsentAfterIndexedFlushNullsSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);
        list.add(FOUR, NINETY_NINE);

        assertEquals(FOUR, list.indexOf(NINETY_NINE));
        assertEquals(-1, list.indexOf(SIX));
    }

    /**
     * Test of subList from memory spanning past the first segment: middle
     * segments are skipped (current behavior).
     */
    @Test
    public void testSubListFromMemorySpanningSegmentsDropsMiddle() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, NINE);

        assertEquals(Arrays.asList(1, FOUR, EIGHT), new ArrayList<>(list.subList(1, FIVE)));
    }

    /**
     * Test of iterator set after next.
     */
    @Test
    public void testIteratorSetAfterNext() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, THREE);

        ListIterator<Integer> iterator = list.listIterator();
        iterator.next();
        iterator.set(NINETY_NINE);

        assertEquals(NINETY_NINE, list.get(0));
    }

    /**
     * Test of iterator set before any traversal throws.
     */
    @Test
    public void testIteratorSetBeforeNextThrows() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, THREE);

        ListIterator<Integer> iterator = list.listIterator();

        assertThrows(IllegalStateException.class, () -> iterator.set(0));
    }

    /**
     * Test of a second consecutive iterator set throws.
     */
    @Test
    public void testIteratorSetTwiceThrows() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, THREE);

        ListIterator<Integer> iterator = list.listIterator();
        iterator.next();
        iterator.set(0);

        assertThrows(IllegalStateException.class, () -> iterator.set(1));
    }

    /**
     * Test of iterator remove after set throws.
     */
    @Test
    public void testIteratorRemoveAfterSetThrows() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, THREE);

        ListIterator<Integer> iterator = list.listIterator();
        iterator.next();
        iterator.set(0);

        assertThrows(IllegalStateException.class, iterator::remove);
    }

    /**
     * Test of compact with an oversized memory store moving excess back to
     * the first segment (current behavior; memory field keeps the excess).
     */
    @Test
    public void testCompactWithOversizedMemory() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);
        list.remove(2);
        list.add(0, NINETY_NINE);

        list.compact();

        assertEquals(FIVE, list.size());
        assertEquals(NINETY_NINE, list.get(0));
        assertEquals(0, list.get(1));
        assertEquals(1, list.get(2));
        assertEquals(0, list.get(THREE));
        assertEquals(1, list.get(FOUR));
    }

    /**
     * Test of compact skipping work when the cache is only partly loaded.
     */
    @Test
    public void testCompactSkipsWhenCachePartiallyLoaded() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, SEVEN);
        list.enableCache();
        assertEquals(2, list.get(2));

        list.compact();

        assertEquals(SEVEN, list.size());
        assertEquals(FIVE, list.get(FIVE));
    }

    /**
     * Test of compact with an emptied open segment.
     */
    @Test
    public void testCompactWithEmptyNewSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, SIX);
        list.remove(FIVE);
        list.remove(FOUR);

        list.compact();

        assertEquals(FOUR, list.size());
        assertEquals(THREE, list.get(THREE));
    }

    /**
     * Test of compact with the open segment nulled by reflection (state not
     * reachable through the public API after overflow).
     */
    @Test
    public void testCompactWithNullNewSegment() throws Exception {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);
        java.lang.reflect.Field field = SegmentedOasisList.class.getDeclaredField("newSegment");
        field.setAccessible(true);
        field.set(list, null);

        list.compact();

        assertEquals(FIVE, list.size());
        assertEquals(THREE, list.get(THREE));
    }

    /**
     * Test of compactFast on a memory-only list with room in memory.
     */
    @Test
    public void testCompactFastMemoryOnlyWithRoom() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, 1);

        list.compactFast();

        assertEquals(1, list.size());
    }

    /**
     * Test of compactFast draining the only segment while the open segment
     * is empty.
     */
    @Test
    public void testCompactFastDrainsSegmentLeavingEmptyNewSegment() {
        SegmentedOasisList<Integer> list = newList(SIX, SEG);
        addRange(list, NINE);
        list.remove(EIGHT);
        list.remove(0);
        list.remove(0);
        list.remove(0);

        list.compactFast();

        assertEquals(FIVE, list.size());
        assertEquals(SEVEN, list.get(FOUR));
    }

    /**
     * Test of the shutdown-hook cleanup removing registered directories.
     * The registry is swapped by reflection so other instances are not
     * affected.
     */
    @Test
    @SuppressWarnings("unchecked")
    public void testCleanupDirectoriesOnExit() throws Exception {
        java.lang.reflect.Field field = SegmentedOasisList.class.getDeclaredField("DIRECTORIES_TO_CLEAN");
        field.setAccessible(true);
        java.util.Queue<String> queue = (java.util.Queue<String>) field.get(null);
        queue.clear();
        java.nio.file.Path dir = Files.createTempDirectory("oasis-cleanup-");
        Files.writeString(dir.resolve("inner.txt"), "x");
        queue.add(dir.toAbsolutePath().toString());

        SegmentedOasisList.cleanupDirectoriesOnExit();

        assertFalse(Files.exists(dir));

        java.nio.file.Path dir2 = Files.createTempDirectory("oasis-hook-");
        queue.add(dir2.toAbsolutePath().toString());
        SegmentedOasisList.SHUTDOWN_HOOK.run();
        assertFalse(Files.exists(dir2));
    }

    /**
     * Test of repeated reads through the enabled cache.
     */
    @Test
    public void testGetSegmentCacheHit() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);
        list.enableCache();

        assertEquals(2, list.get(2));
        assertEquals(2, list.get(2));
        assertEquals(THREE, list.get(THREE));
    }

    /**
     * Test of remove(Object) finding the element in memory while a new
     * segment is open.
     */
    @Test
    public void testRemoveObjectFoundInMemoryWithNewSegmentOpen() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, THREE);

        assertTrue(list.remove(Integer.valueOf(0)));
        assertEquals(2, list.size());
    }

    /**
     * Test of remove(Object) for an absent element while a new segment is
     * open.
     */
    @Test
    public void testRemoveObjectAbsentWithNewSegmentOpen() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, THREE);

        assertFalse(list.remove(Integer.valueOf(NINETY_NINE)));
        assertEquals(THREE, list.size());
    }

    /**
     * Test of remove(Object) for an absent element after the open segment
     * was flushed.
     */
    @Test
    public void testRemoveObjectAbsentAfterFlush() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FOUR);

        assertFalse(list.remove(Integer.valueOf(NINETY_NINE)));
        assertEquals(FOUR, list.size());
    }

    /**
     * Test of indexed add into memory while a new segment is open.
     */
    @Test
    public void testAddAtIndexInMemoryWithNewSegmentOpen() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, THREE);

        list.add(0, NINETY_NINE);

        assertEquals(NINETY_NINE, list.get(0));
        assertEquals(FOUR, list.size());
    }

    /**
     * Test of the cache segment lookup returning null while the cache is
     * disabled. Invoked by reflection because the public segment lookup
     * only delegates to it while cached.
     */
    @Test
    public void testGetSegmentFromCacheWhenNotCached() throws Exception {
        SegmentedOasisList<Integer> list = newList();
        java.lang.reflect.Method method = SegmentedOasisList.class.getDeclaredMethod(
                "getSegmentFromCache", String.class);
        method.setAccessible(true);

        assertNull(method.invoke(list, "segment-0"));
    }

    /**
     * Test of compactFast with a full memory store and an open segment.
     */
    @Test
    public void testCompactFastWhenMemoryFullWithNewSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, THREE);

        list.compactFast();

        assertEquals(THREE, list.size());
        assertEquals(2, list.get(2));
    }

    /**
     * Test of compactFast with persisted segments and room in memory.
     */
    @Test
    public void testCompactFastWithPersistedSegments() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);
        list.remove(0);

        list.compactFast();

        assertEquals(FOUR, list.size());
    }

    /**
     * Test of compact with a full memory store.
     */
    @Test
    public void testCompactWithFullMemory() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);

        list.compact();

        assertEquals(FIVE, list.size());
        assertEquals(2, list.get(2));
        assertEquals(FOUR, list.get(FOUR));
    }

    /**
     * Test of compact deleting an emptied segment file when the store
     * directory is writable.
     */
    @Test
    public void testCompactWithEmptiedSegmentDeletable() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, SEVEN);
        list.remove(SIX);
        list.remove(0);
        list.remove(0);

        list.compact();

        assertEquals(1, list.persistedSegmentCount());
        assertEquals(FOUR, list.size());
        assertEquals(2, list.get(0));
        assertEquals(FIVE, list.get(THREE));
    }

    /**
     * Test of compact with an oversized memory store and a partly filled
     * segment (current behavior).
     */
    @Test
    public void testCompactOversizedMemoryWithPartialSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FOUR);
        list.remove(2);
        list.add(0, NINETY_NINE);

        list.compact();

        assertEquals(NINETY_NINE, list.get(0));
        assertEquals(FOUR, list.size());
    }

    /**
     * Test of remove(Object) for an absent element with no open segment.
     * The null-segment state is also reachable through the public API
     * (indexed-add flush); reflection is used for determinism.
     */
    @Test
    public void testRemoveObjectAbsentWithNullNewSegment() throws Exception {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);
        java.lang.reflect.Field field = SegmentedOasisList.class.getDeclaredField("newSegment");
        field.setAccessible(true);
        field.set(list, null);

        assertFalse(list.remove(Integer.valueOf(NINETY_NINE)));
        assertEquals(FIVE, list.size());
    }

    /**
     * Test of remove(Object) for an absent element with persisted segments
     * and an open new segment.
     */
    @Test
    public void testRemoveObjectAbsentWithPersistedSegmentAndNewSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);

        assertFalse(list.remove(Integer.valueOf(NINETY_NINE)));
        assertEquals(FIVE, list.size());
    }

    /**
     * Test of indexed add beyond the stored contents after a null removal
     * inflated the reported size (current behavior: element is lost).
     */
    @Test
    public void testAddAtIndexBeyondContentsAfterNullRemoval() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FOUR);
        list.add(null);
        list.remove(FOUR);

        list.add(FOUR, EIGHTY_EIGHT);

        assertEquals(SIX, list.size());
        assertEquals(THREE, list.get(THREE));
        assertNull(list.get(FOUR));
    }

    /**
     * Test of compactFast moving the open segment into memory when memory
     * has room and no segments are persisted.
     */
    @Test
    public void testCompactFastMovesNewSegmentWhenMemoryHasRoom() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, THREE);
        list.remove(0);

        list.compactFast();

        assertEquals(2, list.size());
        assertEquals(1, list.get(0));
        assertEquals(2, list.get(1));
    }

    /**
     * Test of compact with a segment emptied through index removals.
     */
    @Test
    public void testCompactWithEmptiedSegmentInStore() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);
        list.remove(0);
        list.remove(1);
        list.remove(1);

        list.compact();

        assertEquals(2, list.size());
        assertEquals(1, list.get(0));
        assertEquals(FOUR, list.get(1));
        assertEquals(1, list.persistedSegmentCount());
    }

    /**
     * Test of compact with an oversized memory store moving excess entries
     * into a partly filled segment (current behavior).
     */
    @Test
    public void testCompactOversizedMemoryMovesExcessToPartialSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);
        list.remove(FOUR);
        list.remove(2);
        list.add(0, NINETY_NINE);

        list.compact();

        assertEquals(FOUR, list.size());
        assertEquals(NINETY_NINE, list.get(0));
        assertEquals(0, list.get(THREE));
    }

    /**
     * Test of compactFast when the only persisted segment is empty, so the
     * tracker stays non-empty while memory has room.
     */
    @Test
    public void testCompactFastWithEmptyPersistedSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);
        list.remove(2);
        list.remove(2);
        list.remove(0);

        list.compactFast();

        assertEquals(2, list.size());
        assertEquals(1, list.get(0));
        assertEquals(FOUR, list.get(1));
    }

    /**
     * Test of compact with an oversized memory store and a full segment:
     * no entries are moved (current behavior).
     */
    @Test
    public void testCompactOversizedMemoryWithFullSegment() {
        SegmentedOasisList<Integer> list = newList();
        addRange(list, FIVE);
        list.add(0, NINETY_NINE);

        list.compact();

        assertEquals(SIX, list.size());
        assertEquals(NINETY_NINE, list.get(0));
        assertEquals(2, list.get(THREE));
    }
}
