package io.github.aokush.oasis;

import java.io.Serializable;
import java.util.Map;

/**
 * OasisMap interface.
 *
 * @author AKuseju
 * @param <K>
 * @param <V>
 */
public interface OasisMap<K extends Serializable, V extends Serializable> extends Map<K, V>, OasisCollection {

}
