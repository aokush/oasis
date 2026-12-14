package io.github.aokush.oasis.segmented;

/**
 * Generates a value that determines the segment where an entry should be stored.
 *
 * @author AKuseju
 */
public interface SegmentParitioner {

    /**
     * Returns the segment hash for the given item.
     *
     * @param item the item to hash
     * @return the segment hash
     */
    String getSegmentHash(Object item);

}
