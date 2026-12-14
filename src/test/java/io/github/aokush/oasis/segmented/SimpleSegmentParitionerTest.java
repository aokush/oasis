package io.github.aokush.oasis.segmented;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

public class SimpleSegmentParitionerTest {

    private static final int MODULO_TEN = 10;
    private static final int MODULO_SEVEN = 7;
    private static final int FORTY_TWO = 42;

    /**
     * Test of getSegmentHash with a numeric string.
     */
    @Test
    public void testGetSegmentHashNumericString() {
        SegmentParitioner partitioner = new SimpleSegmentParitioner(MODULO_TEN);

        assertEquals("3", partitioner.getSegmentHash("123"));
    }

    /**
     * Test of getSegmentHash with an integer item.
     */
    @Test
    public void testGetSegmentHashIntegerItem() {
        SegmentParitioner partitioner = new SimpleSegmentParitioner(MODULO_TEN);

        assertEquals("2", partitioner.getSegmentHash(Integer.valueOf(FORTY_TWO)));
    }

    /**
     * Test of getSegmentHash with a larger modulo result.
     */
    @Test
    public void testGetSegmentHashWithSevenModulo() {
        SegmentParitioner partitioner = new SimpleSegmentParitioner(MODULO_SEVEN);

        assertEquals("3", partitioner.getSegmentHash("9999"));
    }
}
