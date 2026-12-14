package io.github.aokush.oasis;

import java.io.Serializable;
import java.util.Map;

/**
 * OasisMap interface. Requires Java 21 or later.
 *
 * @author AKuseju
 * @param <K> the type of keys
 * @param <V> the type of values
 */
public interface OasisMap<K extends Serializable, V extends Serializable> extends Map<K, V>, OasisCollection {

}
