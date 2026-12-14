package io.github.aokush.oasis.segmented;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

public class SegmentContextTest {

    private static final int EXPECTED_HASH = 5;

    /**
     * Test of data accessors and dirty flag.
     */
    @Test
    public void testAccessorsAndDirtyFlag() {
        SegmentContext<String> context = new SegmentContext<>();

        assertNull(context.getData());
        assertFalse(context.isDirty());

        context.setData("segment");
        assertEquals("segment", context.getData());

        context.markDirty();
        assertTrue(context.isDirty());
    }

    /**
     * Test of hashCode.
     */
    @Test
    public void testHashCode() {
        SegmentContext<String> context = new SegmentContext<>("segment");

        assertEquals(EXPECTED_HASH, context.hashCode());
    }

    /**
     * Test of equals with the same instance.
     */
    @Test
    public void testEqualsSameInstance() {
        SegmentContext<String> context = new SegmentContext<>("segment");

        assertTrue(context.equals(context));
    }

    /**
     * Test of equals with null.
     */
    @Test
    public void testEqualsNull() {
        SegmentContext<String> context = new SegmentContext<>("segment");

        assertFalse(context.equals(null));
    }

    /**
     * Test of equals with a different type.
     */
    @Test
    public void testEqualsDifferentType() {
        SegmentContext<String> context = new SegmentContext<>("segment");

        assertFalse(context.equals("segment"));
    }

    /**
     * Test of equals with different data.
     */
    @Test
    public void testEqualsDifferentData() {
        SegmentContext<String> context = new SegmentContext<>("segment");
        SegmentContext<String> other = new SegmentContext<>("other");

        assertFalse(context.equals(other));
    }

    /**
     * Test of equals with null data on one side.
     */
    @Test
    public void testEqualsOneNullData() {
        SegmentContext<String> context = new SegmentContext<>();
        SegmentContext<String> other = new SegmentContext<>("segment");

        assertFalse(context.equals(other));
    }

    /**
     * Test of equals with equal data.
     */
    @Test
    public void testEqualsEqualData() {
        SegmentContext<String> context = new SegmentContext<>("segment");
        SegmentContext<String> other = new SegmentContext<>("segment");

        assertTrue(context.equals(other));
    }

    /**
     * Test of equals with null data on both sides.
     */
    @Test
    public void testEqualsBothNullData() {
        SegmentContext<String> context = new SegmentContext<>();
        SegmentContext<String> other = new SegmentContext<>();

        assertTrue(context.equals(other));
    }
}
