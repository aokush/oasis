package io.github.aokush.oasis.segmented;

import java.io.Serializable;
import java.util.Objects;

/**
 * An instance of this class wraps an instance of OasisCollection to provide
 * additional management features when needed.
 *
 * @author AKuseju
 * @param <K> the type of the wrapped data
 */
class SegmentContext<K> implements Serializable {

    private K data;
    private boolean isDirty;

    SegmentContext() {
    }

    SegmentContext(K data) {
        this.data = data;
    }

    public boolean isDirty() {
        return isDirty;
    }

    public void markDirty() {
        isDirty = true;
    }

    public K getData() {
        return data;
    }

    public void setData(K data) {
        this.data = data;
    }

    @Override
    public int hashCode() {
        int hash = 5;
        return hash;
    }

    // The getClass() guard below ensures obj is a SegmentContext; the
    // cast to SegmentContext<K> is unchecked only because K is erased.
    @SuppressWarnings("unchecked")
    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }
        final SegmentContext<K> other = (SegmentContext) obj;
        if (!Objects.equals(this.data, other.data)) {
            return false;
        }
        return true;
    }
}
