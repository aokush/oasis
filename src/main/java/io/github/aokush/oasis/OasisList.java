package io.github.aokush.oasis;

import java.io.Serializable;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;

/**
 * A list that can persist its contents in segments on disk. Requires Java 21 or later.
 *
 * @param <E> the type of elements
 */
public interface OasisList<E extends Serializable> extends List<E>, OasisCollection {
    @Override
    Iterator<E> iterator();

    @Override
    ListIterator<E> listIterator();
}
