package io.github.aokush.oasis;

import java.io.Serializable;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;

public interface OasisList<E extends Serializable> extends List<E>, OasisCollection {
    @Override
    Iterator<E> iterator();

    @Override
    ListIterator<E> listIterator();
}
