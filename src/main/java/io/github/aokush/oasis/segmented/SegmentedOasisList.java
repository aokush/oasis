package io.github.aokush.oasis.segmented;

import io.github.aokush.oasis.OasisList;
import io.github.aokush.oasis.util.Utilities;
import java.io.File;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.Serializable;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * An instance of SegmentedOasisList provides an implementation of
 * {@link java.util.List List} interface with the ability to overflow to disk
 * after a pre-determined number of items have been stored in memory.
 *
 * The disk overflow is divided into segments. The number of items in each
 * segment is configurable using a constructor argument; otherwise, a default
 * value is used. The default location for the disk overflow store is the
 * {java.io.tmdir}.oasis-collection
 *
 * An instance of this class is not thread-safe.
 *
 * @author AKuseju
 * @param <E> the type of elements
 */
public class SegmentedOasisList<E extends Serializable>
        implements OasisList<E>, SegmentedOasisCollection, Serializable {

    /**
     * Prefix of the directory names under which list segments are persisted.
     */
    public static final String PERSISTED_SEGMENT_STORE_PREFIX = "oasis-lists-";
    /**
     * The shutdown hook removing registered directories at JVM exit.
     * Held in a field so tests can invoke it deterministically instead of
     * depending on hook execution racing coverage-agent exit dumps.
     */
    static final Thread SHUTDOWN_HOOK = new Thread() {

        @Override
        public void run() {
            cleanupDirectoriesOnExit();
        }
    };

    /**
     * Marker written first in container streams produced by this version;
     * distinguishes Fory-embedded segment payloads from legacy streams whose
     * first int is the in-memory item count.
     */
    private static final int SEGMENT_STREAM_MAGIC = 0x4F415346;

    private static final Logger LOGGER = Logger.getLogger(SegmentedOasisList.class.getName());

    /**
     * A shared store for all instances in the same process.
     */
    private static final File STORE;

    /**
     * Holds a Queue of directories to remove when the jvm exists.
     */
    private static final ConcurrentLinkedQueue<String> DIRECTORIES_TO_CLEAN = new ConcurrentLinkedQueue<>();

    /**
     * The number of items stored in this instance.
     */
    private int size;

    /**
     * The path to store for this instance.
     */
    private String storagePath;

    /**
     * Max number of item to be stored in primary memory store.
     */
    private int itemsStoredInMemory;

    /**
     * Max number of item to be stored in each segment.
     */
    private int itemsStoredIneachSegment;

    /**
     * primary memory store.
     */
    private List<E> memoryStore = new ArrayList<>();

    /**
     * Segment store.
     */
    private SegmentContext<List<E>> newSegment;

    /**
     * A list for tracking the file names of the persisted segments.
     */
    private List<String> persistedSegTracker = new ArrayList<>();

    /**
     * A numerical id appended to segment file name to create a unique file.
     */
    private int numberId;

    /**
     * Is the cache enabled.
     */
    private boolean isCached;

    /**
     * Has this instance been marked for destruction.
     */
    private boolean isDestroyed;

    /**
     * A simple cache for tracking persisted segments loaded into memory.
     */
    private Map<String, SegmentContext> cache;

    static {
        DateFormat fmt = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.FULL);
        STORE = new File(BASE_STORE_NAME + PERSISTED_SEGMENT_STORE_PREFIX
                + Utilities.replaceSpecialChars(fmt.format(new Date())));
        STORE.getParentFile().deleteOnExit();
        STORE.deleteOnExit();
    }

    // A shutdown hook to remove all created directories and files
    // for all instances of SegmentedOasisList when the jvm is exiting
    static {
        Runtime.getRuntime().addShutdownHook(SHUTDOWN_HOOK);
    }

    /**
     * Creates an instance with
     * {@link io.github.aokush.oasis.segmented.SegmentedOasisCollection#OJBECT_COUNT_IN_MEMORY
     * 200000} items in memory and
     * {@link io.github.aokush.oasis.segmented.SegmentedOasisCollection#SEGMENT_SIZE 50000}
     * segment size.
     */
    public SegmentedOasisList() {
        this(OJBECT_COUNT_IN_MEMORY, SEGMENT_SIZE);
    }

    /**
     * Creates an instance with a custom number for items in memory and
     * {@link io.github.aokush.oasis.segmented.SegmentedOasisCollection#SEGMENT_SIZE 50000}
     * segment size.
     *
     * @param itemsStoredInMemory the maximum number of items stored in memory
     */
    public SegmentedOasisList(int itemsStoredInMemory) {
        this(itemsStoredInMemory, SEGMENT_SIZE);
    }

    /**
     * Creates an instance with a custom number for items in memory and segment size.
     *
     * @param itemsStoredInMemory the maximum number of items stored in memory
     * @param segmentSize the maximum number of items stored in each segment
     */
    public SegmentedOasisList(int itemsStoredInMemory, int segmentSize) {
        this.itemsStoredInMemory = itemsStoredInMemory;
        this.itemsStoredIneachSegment = segmentSize;

        storagePath = prepareStorage(STORE.getAbsolutePath());
    }

    /**
     * Creates an instance with a default number for items in memory and segment
     * size. Segments are stored in the location provided as arguments.
     *
     * @param diskStorePath the path of the directory used to store persisted segments
     */
    public SegmentedOasisList(String diskStorePath) {
        this(OJBECT_COUNT_IN_MEMORY, SEGMENT_SIZE, diskStorePath);
    }

    /**
     * Creates an instance with a default number for items in memory and segment
     * size. Segments are stored in the location provided as arguments.
     *
     * @param diskStorePath the path of the directory used to store persisted segments
     */
    public SegmentedOasisList(File diskStorePath) {
        this(OJBECT_COUNT_IN_MEMORY, SEGMENT_SIZE, diskStorePath.getAbsolutePath());
    }

    /**
     * Creates an instance with a custom number for items in memory, segment size
     * and stored ocation provided as arguments.
     *
     * @param itemsStoredInMemory the maximum number of items stored in memory
     * @param segmentSize the maximum number of items stored in each segment
     * @param diskStorePath the path of the directory used to store persisted segments
     */
    public SegmentedOasisList(int itemsStoredInMemory, int segmentSize, File diskStorePath) {
        this(itemsStoredInMemory, segmentSize, diskStorePath.getAbsolutePath());
    }

    /**
     * Creates an instance with a custom number for items in memory, segment size
     * and stored ocation provided as arguments.
     *
     * @param itemsStoredInMemory the maximum number of items stored in memory
     * @param segmentSize the maximum number of items stored in each segment
     * @param diskStorePath the path of the directory used to store persisted segments
     */
    public SegmentedOasisList(int itemsStoredInMemory, int segmentSize, String diskStorePath) {
        this.itemsStoredInMemory = itemsStoredInMemory;
        this.itemsStoredIneachSegment = segmentSize;
        memoryStore = new ArrayList<>();
        storagePath = prepareStorage(diskStorePath);
    }

    private String prepareStorage(String customPath) {
        File instanceStore = null;

        String uniqueDir = File.separator + UUID.randomUUID().toString();
        // Using default persisted segment store
        if (customPath.equals(STORE.getAbsolutePath())) {
            instanceStore = new File(customPath + uniqueDir);
        } else {
            // construct directory structure similar to the default except
            // that the base location is different

            // extract the oasis collection directory in order to create a similar
            // structure in the custom
            // location provided
            String dirStruc = STORE.getAbsolutePath().substring(System.getProperty("java.io.tmpdir").length());
            instanceStore = new File(customPath + dirStruc + uniqueDir);

            instanceStore.getParentFile().deleteOnExit();
        }

        instanceStore.mkdirs();
        instanceStore.deleteOnExit();
        DIRECTORIES_TO_CLEAN.add(instanceStore.getAbsolutePath());

        return instanceStore.getAbsolutePath();
    }

    /**
     * Returns the number of elements in this list.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public int size() {
        checkIfDestroyed();
        return size;
    }

    /**
     * Returns whether this list contains no elements.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public boolean isEmpty() {
        checkIfDestroyed();
        return size == 0;
    }

    /**
     * Returns whether this list contains the specified element.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public boolean contains(Object o) {
        checkIfDestroyed();
        boolean found = false;
        try {

            E castElement = (E) o;
            if (!memoryStore.isEmpty()) {
                found = memoryStore.contains(o);
            }

            if (!found && !memoryStore.isEmpty()) {

                if (newSegment != null) {
                    found = newSegment.getData().contains(o);
                }
                if (!found) {

                    for (String fileName : persistedSegTracker) {

                        SegmentContext<List<E>> read = getSegment(fileName);
                        if (!read.getData().isEmpty()) {
                            found = read.getData().contains(o);
                        }
                        if (found) {
                            break;
                        }
                    }
                }
            }

        } catch (ClassCastException cce) {

        }

        return found;
    }

    /**
     * Returns an array containing the elements in this list.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public Iterator<E> iterator() {
        checkIfDestroyed();
        return new OasisSegmentedListIterator(this);
    }

    /**
     * Returns an array containing the elements in this list.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public Object[] toArray() {

        checkIfDestroyed();
        List<E> elems = new ArrayList<>(size);

        if (!isEmpty()) {
            elems.addAll(memoryStore);

            for (String fileName : persistedSegTracker) {
                elems.addAll(getSegment(fileName).getData());
            }

            if (newSegment != null) {
                elems.addAll(newSegment.getData());
            }

        }

        return elems.toArray();
    }

    /**
     * Returns an array containing the elements in this list.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     * @return T[]
     */
    @Override
    public <T> T[] toArray(T[] a) {
        checkIfDestroyed();
        List<E> elems = null;

        // The former ClassCastException catch here was unreachable: the only
        // cast in the try block was of a null reference, and the element
        // copies perform no casts. ArrayStoreException for an incompatible
        // array argument still propagates from Collection.toArray below.
        if (!isEmpty()) {
            elems = new ArrayList<>(size);
            elems.addAll(memoryStore);

            for (String fileName : persistedSegTracker) {
                elems.addAll(getSegment(fileName).getData());
            }

            if (newSegment != null) {
                elems.addAll(newSegment.getData());
            }

        }

        return elems != null ? elems.toArray(a) : a;
    }

    /**
     * Appends the specified element to the end of this list.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public boolean add(E e) {
        checkIfDestroyed();
        boolean isAdded = false;

        int originalSize = memoryStore.size();
        if (originalSize < this.itemsStoredInMemory && originalSize == size) {
            isAdded = memoryStore.add(e);
        } else {
            if (newSegment == null) {
                newSegment = new SegmentContext(new ArrayList<>());
            }

            if (newSegment.getData().size() == itemsStoredIneachSegment) {
                String fileName = getNextSegmentName();
                newSegment.markDirty();
                writeSegment(newSegment, fileName);
                persistedSegTracker.add(fileName);
                newSegment = new SegmentContext(new ArrayList<>());
            }

            isAdded = newSegment.getData().add(e);

        }

        if (isAdded) {
            ++size;
        }

        return isAdded;
    }

    /**
     * Removes the first occurrence of the specified element from this list.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public boolean remove(Object o) {
        checkIfDestroyed();
        boolean isRemoved = false;

        if (!memoryStore.isEmpty()) {
            isRemoved = memoryStore.remove(o);
        }

        if (!isRemoved && !persistedSegTracker.isEmpty()) {

            String fileName;
            for (int i = 0; i < persistedSegTracker.size(); i++) {

                fileName = persistedSegTracker.get(i);

                SegmentContext<List<E>> read = getSegment(fileName);
                if (!read.getData().isEmpty()) {
                    isRemoved = read.getData().remove(o);
                }
                if (isRemoved) {
                    read.markDirty();
                    writeSegment(read, fileName);
                    break;
                }
            }

            if (!isRemoved && newSegment != null) {
                isRemoved = newSegment.getData().remove(o);
            }

        }

        if (isRemoved) {
            --size;
        }

        return isRemoved;
    }

    /**
     * Returns whether this list contains all elements of the specified collection.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public boolean containsAll(Collection<?> c) {
        checkIfDestroyed();
        boolean containsAll = true;

        for (Object item : c) {
            containsAll = contains(item);
            if (!containsAll) {
                break;
            }
        }

        return containsAll;
    }

    /**
     * Adds all elements of the specified collection to this list.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public boolean addAll(Collection<? extends E> c) {
        checkIfDestroyed();
        boolean allAdded = true;

        for (E item : c) {
            allAdded = add(item);
            if (!allAdded) {
                break;
            }
        }

        return allAdded;
    }

    /**
     * Adds all elements of the specified collection to this list.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public boolean addAll(int index, Collection<? extends E> c) {

        checkIfDestroyed();
        int currentIndex = index;
        for (E item : c) {
            add(currentIndex++, item);
        }

        return true;
    }

    /**
     * Removes all elements contained in the specified collection.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public boolean removeAll(Collection<?> c) {

        checkIfDestroyed();
        int totalStartSize = size;

        int startSize;
        if (!memoryStore.isEmpty()) {
            startSize = memoryStore.size();
            memoryStore.removeAll(c);

            size += memoryStore.size() - startSize;
        }

        if (!persistedSegTracker.isEmpty()) {

            String fileName;
            SegmentContext<List<E>> read;
            for (int i = 0; i < persistedSegTracker.size(); i++) {
                fileName = persistedSegTracker.get(i);
                read = getSegment(fileName);

                startSize = read.getData().size();
                read.getData().removeAll(c);

                if (startSize != read.getData().size()) {
                    read.markDirty();
                    writeSegment(read, fileName);
                    size += read.getData().size() - startSize;
                }

            }

        }

        if (newSegment != null) {
            startSize = newSegment.getData().size();
            newSegment.getData().removeAll(c);
            size += newSegment.getData().size() - startSize;
        }

        return totalStartSize > size;
    }

    /**
     * Retains only elements contained in the specified collection.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public boolean retainAll(Collection<?> c) {
        checkIfDestroyed();
        int totalStartSize = size;

        int startSize;
        if (!memoryStore.isEmpty()) {
            startSize = memoryStore.size();
            memoryStore.retainAll(c);

            size += memoryStore.size() - startSize;
        }

        if (!persistedSegTracker.isEmpty()) {

            String fileName;
            SegmentContext<List<E>> read;
            for (int i = 0; i < persistedSegTracker.size(); i++) {
                fileName = persistedSegTracker.get(i);
                read = getSegment(fileName);

                startSize = read.getData().size();
                read.getData().retainAll(c);
                if (startSize != read.getData().size()) {
                    read.markDirty();
                    writeSegment(read, fileName);
                    size += read.getData().size() - startSize;
                }

            }

        }

        if (newSegment != null) {
            startSize = newSegment.getData().size();
            newSegment.getData().retainAll(c);
            size += newSegment.getData().size() - startSize;
        }

        return totalStartSize > size;
    }

    /**
     * Removes all elements from this list.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public void clear() {

        checkIfDestroyed();
        memoryStore.clear();
        if (size > itemsStoredInMemory) {
            if (newSegment != null) {
                newSegment.getData().clear();
            }

            for (String f : persistedSegTracker) {
                File file = new File(f);
                try {
                    Files.deleteIfExists(file.toPath());
                } catch (IOException ex) {
                    LOGGER.log(Level.WARNING,
                            String.format("Unable to delete %s. Will try to delete on program termination ",
                                    file.getAbsolutePath()));
                }
            }

        }

        if (cache != null) {
            cache.clear();
        }

        persistedSegTracker.clear();
        size = 0;
    }

    /**
     * Returns the element at the specified position in this list.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public E get(int index) {
        checkIfDestroyed();
        E e = null;

        int itemCount;
        if (index >= 0 && index < size) {

            itemCount = memoryStore.size();

            if (index < itemCount) {
                e = memoryStore.get(index);
            } else {

                for (String f : persistedSegTracker) {
                    SegmentContext<List<E>> segCtx = getSegment(f);

                    if (index < (itemCount + segCtx.getData().size())) {
                        e = segCtx.getData().get(index - itemCount);
                        break;
                    }

                    itemCount += segCtx.getData().size();
                }
            }

            if (e == null && newSegment != null && index < itemCount + newSegment.getData().size()) {
                e = newSegment.getData().get(index - itemCount);
            }

        } else {
            throw new IndexOutOfBoundsException(String.format("Index %s is invalid", index));
        }

        return e;
    }

    /**
     * Replaces the element at the specified position with the specified element.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public E set(int index, E element) {
        checkIfDestroyed();
        E previous = null;

        int itemCount;
        if (index >= 0 && index < size) {

            itemCount = memoryStore.size();

            if (index < itemCount) {
                previous = memoryStore.set(index, element);
            } else {

                for (String f : persistedSegTracker) {
                    SegmentContext<List<E>> segCtx = getSegment(f);

                    if (index < (itemCount + segCtx.getData().size())) {
                        previous = segCtx.getData().set(index - itemCount, element);
                        segCtx.markDirty();
                        writeSegment(segCtx, f);
                        break;
                    }

                    itemCount += segCtx.getData().size();
                }
            }

            if (previous == null && newSegment != null && index < itemCount + newSegment.getData().size()) {
                previous = newSegment.getData().set(index - itemCount, element);
            }

        } else {
            throw new IndexOutOfBoundsException(String.format("Index %s is invalid", index));
        }

        return previous;
    }

    /**
     * Appends the specified element to the end of this list.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public void add(int index, E element) {
        checkIfDestroyed();
        boolean isAdded = false;
        int itemCount;
        if (index >= 0 && index < size) {

            itemCount = memoryStore.size();

            if (index < itemCount) {
                memoryStore.add(index, element);
                isAdded = true;
            } else {

                for (String f : persistedSegTracker) {
                    SegmentContext<List<E>> segCtx = getSegment(f);

                    if (index < (itemCount + segCtx.getData().size())) {
                        segCtx.getData().add(index - itemCount, element);
                        segCtx.markDirty();
                        writeSegment(segCtx, f);
                        isAdded = true;
                        break;
                    }

                    itemCount += segCtx.getData().size();
                }
            }

            if (!isAdded && newSegment != null && index < itemCount + newSegment.getData().size()) {
                newSegment.getData().add(index - itemCount, element);

                if (newSegment.getData().size() == itemsStoredIneachSegment) {
                    String fileName = getNextSegmentName();
                    newSegment.markDirty();
                    persistedSegTracker.add(fileName);
                    writeSegment(newSegment, fileName);
                    newSegment = null;
                }
            }

            ++size;

        } else {
            throw new IndexOutOfBoundsException(String.format("Index %s is invalid", index));
        }
    }

    /**
     * Removes the element at the specified position from this list.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public E remove(int index) {
        checkIfDestroyed();
        E previous = null;

        int itemCount;
        if (index >= 0 && index < size) {

            itemCount = memoryStore.size();

            if (index < itemCount) {
                previous = memoryStore.remove(index);
            } else {

                for (String f : persistedSegTracker) {
                    SegmentContext<List<E>> segCtx = getSegment(f);

                    if (index < (itemCount + segCtx.getData().size())) {
                        previous = segCtx.getData().remove(index - itemCount);
                        segCtx.markDirty();
                        writeSegment(segCtx, f);

                        break;
                    }

                    itemCount += segCtx.getData().size();
                }
            }

            if (previous == null && newSegment != null && index < itemCount + newSegment.getData().size()) {
                previous = newSegment.getData().remove(index - itemCount);
            }

            if (previous != null) {
                --size;
            }

        } else {
            throw new IndexOutOfBoundsException(String.format("Index %s is invalid", index));
        }

        return previous;
    }

    /**
     * Returns the index of the first occurrence of the specified element.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public int indexOf(Object o) {
        checkIfDestroyed();
        int index = -1;

        int itemCount = 0;
        if (size > 0) {

            index = memoryStore.indexOf(o);
            if (index < 0) {

                itemCount = memoryStore.size();
                SegmentContext<List<E>> segCtx;

                for (String f : persistedSegTracker) {
                    segCtx = getSegment(f);

                    index = segCtx.getData().indexOf(o);
                    if (index >= 0) {
                        index = itemCount + index;
                        break;
                    }

                    itemCount += segCtx.getData().size();
                }

            }

            if (index < 0 && newSegment != null) {
                index = newSegment.getData().indexOf(o);
                if (index >= 0) {
                    index = itemCount + index;

                }
            }

        }

        return index;
    }

    /**
     * Returns the index of the last occurrence of the specified element.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public int lastIndexOf(Object o) {
        checkIfDestroyed();
        int index = -1;

        int itemCount = 0;
        if (size > 0) {

            if (newSegment != null) {
                index = newSegment.getData().lastIndexOf(o);
                itemCount = newSegment.getData().size();

                if (index >= 0) {
                    index = (size - itemCount) + index;
                }

            }

            if (index < 0) {
                SegmentContext<List<E>> segCtx;

                for (int i = persistedSegTracker.size() - 1; i >= 0; i--) {
                    segCtx = getSegment(persistedSegTracker.get(i));
                    itemCount += segCtx.getData().size();
                    index = segCtx.getData().lastIndexOf(o);

                    if (index >= 0) {
                        index = (size - itemCount) + index;
                        break;
                    }
                }
            }

            if (index < 0) {
                index = memoryStore.lastIndexOf(o);
            }

        }

        return index;
    }

    /**
     * Returns a list iterator over the elements in this list.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public ListIterator<E> listIterator() {
        checkIfDestroyed();
        return new OasisSegmentedListIterator(this);
    }

    /**
     * Returns a list iterator over the elements in this list.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public ListIterator<E> listIterator(int index) {
        checkIfDestroyed();
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException("Index out of range");
        }

        return new OasisSegmentedListIterator(this, index);
    }

    /**
     * Returns a view of the portion of this list between the specified indexes.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public List<E> subList(int fromIndex, int toIndex) {
        checkIfDestroyed();
        List<E> previous;

        int itemCount;
        if (toIndex >= fromIndex && fromIndex >= 0 && toIndex <= size) {

            previous = new SegmentedOasisList<>(toIndex - fromIndex);
            itemCount = memoryStore.size();

            if (fromIndex < itemCount) {

                if (toIndex <= itemCount) {
                    previous.addAll(memoryStore.subList(fromIndex, toIndex));
                } else {
                    previous.addAll(memoryStore.subList(fromIndex, itemCount));

                    SegmentContext<List<E>> segCtx;

                    for (String f : persistedSegTracker) {
                        segCtx = getSegment(f);

                        if (toIndex <= (itemCount + segCtx.getData().size())) {
                            previous.addAll(segCtx.getData().subList(0, toIndex - itemCount));
                            break;
                        }

                        itemCount += segCtx.getData().size();
                    }
                }

            } else {

                SegmentContext<List<E>> segCtx;
                for (String f : persistedSegTracker) {
                    segCtx = getSegment(f);

                    if (fromIndex < (itemCount + segCtx.getData().size())) {

                        if (toIndex <= (itemCount + segCtx.getData().size())) {
                            previous.addAll(segCtx.getData().subList(fromIndex - itemCount, toIndex - itemCount));
                            break;
                        } else {
                            previous.addAll(segCtx.getData().subList(fromIndex - itemCount, segCtx.getData().size()));
                        }

                    }

                    itemCount += segCtx.getData().size();
                }
            }

            if (newSegment != null && previous.size() < toIndex - fromIndex) {

                if (!previous.isEmpty()) {
                    previous.addAll(newSegment.getData().subList(0, toIndex - itemCount));
                } else {
                    previous.addAll(newSegment.getData().subList(fromIndex - itemCount, toIndex - itemCount));
                }
            }

        } else {
            throw new IndexOutOfBoundsException(
                    String.format("Index range %d to %s is invalid", fromIndex, toIndex));
        }

        return previous;
    }

    // R-04: finalize() retained intentionally; migration to Cleaner deferred to follow-up PR.
    @SuppressWarnings("removal")
    @Override
    protected void finalize() throws Throwable {
        cleanup();
        super.finalize();

    }

    /**
     * Enables the cache associated with this collection.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public void enableCache() {

        checkIfDestroyed();
        if (!isCached) {
            isCached = true;
            cache = new HashMap<>();
        }
    }

    /**
     * Disables the cache associated with this collection.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public void disableCache() {
        checkIfDestroyed();
        if (isCached && !isEmpty()) {
            compact();
            isCached = false;
            cache.forEach((k, v) -> {
                writeSegment(v, k);
            });
        }

        isCached = false;
        cache = null;

    }

    /**
     * Returns whether the cache is enabled.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public boolean isCacheEnabled() {
        checkIfDestroyed();
        return isCached;
    }

    /**
     * Removes the backing directories of all live instances. Invoked by the
     * JVM shutdown hook; extracted so tests can exercise the cleanup without
     * exiting the JVM. Behavior is unchanged.
     */
    static void cleanupDirectoriesOnExit() {
        for (String dir : DIRECTORIES_TO_CLEAN) {
            Utilities.rmdir(new File(dir));
        }
    }

    /**
     * {@link io.github.aokush.oasis.segmented.SegmentedOasisCollection#destroy()
     * SegmentedOasisCollection.destroy()}.
     */
    @Override
    public void destroy() {

        // don't do anything destroy has been called on this instance already
        if (!isDestroyed) {
            clear();
            try {
                finalize();
            } catch (Throwable ex) {
                LOGGER.log(Level.SEVERE, null, ex);
            }
            isDestroyed = true;
        }
    }

    private void checkIfDestroyed() {
        if (isDestroyed) {
            throw new IllegalStateException("Destroy has already been called on this instance");
        }
    }

    /**
     * Writes this instance to the given stream (serialization hook).
     *
     * @param stream the stream to write to
     * @throws IOException if writing fails
     */
    private void writeObject(java.io.ObjectOutputStream stream) throws IOException {

        stream.writeInt(SEGMENT_STREAM_MAGIC);
        stream.writeInt(itemsStoredInMemory);
        stream.writeInt(itemsStoredIneachSegment);
        stream.writeInt(size);
        stream.writeUTF(storagePath);
        stream.writeObject(memoryStore);
        stream.writeObject(newSegment);
        stream.writeObject(persistedSegTracker);

        for (String fileName : persistedSegTracker) {
            byte[] payloadBytes = SegmentSerializer.serializePayload(getSegment(fileName).getData());
            stream.writeInt(payloadBytes.length);
            stream.write(payloadBytes);
        }

    }

    /**
     * Restores this instance from the given stream (deserialization hook).
     *
     * @param stream the stream to read from
     * @throws IOException if reading fails
     * @throws ClassNotFoundException if a serialized class cannot be found
     */
    private void readObject(ObjectInputStream stream) throws IOException, ClassNotFoundException {

        int firstInt = stream.readInt();
        boolean foryContainer = firstInt == SEGMENT_STREAM_MAGIC;
        itemsStoredInMemory = foryContainer ? stream.readInt() : firstInt;
        itemsStoredIneachSegment = stream.readInt();
        size = stream.readInt();
        storagePath = stream.readUTF();
        memoryStore = (List<E>) stream.readObject();
        newSegment = (SegmentContext) stream.readObject();

        persistedSegTracker = (List<String>) stream.readObject();

        // Ensure directory structure is recreated in case
        // it had been removed
        File file = new File(storagePath);
        file.mkdirs();

        if (!persistedSegTracker.isEmpty()) {

            SegmentContext<List<E>> segCtx = new SegmentContext<>();
            for (String fileName : persistedSegTracker) {
                if (foryContainer) {
                    int payloadLength = stream.readInt();
                    byte[] payloadBytes = new byte[payloadLength];
                    stream.readFully(payloadBytes);
                    segCtx.setData((List<E>) SegmentSerializer.deserializePayload(payloadBytes));
                } else {
                    segCtx.setData((List<E>) stream.readObject());
                }
                segCtx.markDirty();
                writeSegment(segCtx, fileName);
            }

        }
    }

    private SegmentContext<List<E>> getSegment(String fileName) {

        SegmentContext<List<E>> read = null;

        if (isCached) {
            read = getSegmentFromCache(fileName);
        } else {
            read = getSegmentFromStore(fileName);
        }

        return read;
    }

    private SegmentContext getSegmentFromCache(String fileName) {

        SegmentContext read = null;

        if (isCached) {
            read = cache.get(fileName);

            if (read == null) {
                read = getSegmentFromStore(fileName);
                cache.put(fileName, read);
            }
        }

        return read;
    }

    private SegmentContext getSegmentFromStore(String fileName) {

        SegmentContext read = null;

        try {
            read = new SegmentContext((List<E>) SegmentSerializer.readSegment(Path.of(fileName)));

        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, null, ex);
        }

        return read;

    }

    private void writeSegment(SegmentContext sgtCtx, String fileName) {

        if (sgtCtx.isDirty()) {
            if (isCached) {
                cache.put(fileName, sgtCtx);
            } else {

                try {
                    SegmentSerializer.writeSegment(sgtCtx.getData(), Path.of(fileName));

                } catch (Exception ex) {
                    LOGGER.log(Level.SEVERE, null, ex);
                }

            }

        }
    }

    private String getNextSegmentName() {
        return storagePath + File.separator + "segment-" + numberId++;
    }

    /**
     * Returns the store location for this collection.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public String instanceStore() {
        checkIfDestroyed();
        return storagePath;
    }

    /**
     * Returns the number of segments persisted for this collection.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public int persistedSegmentCount() {
        checkIfDestroyed();
        return persistedSegTracker.size();
    }

    private void cleanup() {
        Utilities.rmdir(new File(storagePath));
    }

    /**
     * Compacts this collection to reduce the number of persisted segments.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public void compact() {

        checkIfDestroyed();
        if (!isCached) {
            initCache();
            persistedSegTracker.forEach(it -> {
                cache.put(it, getSegment(it));
            });
        }

        try {
            // In mots cases persistedMapTracker and cache should have the same size,
            // however,
            // if the cache is partly loaded as it it loaded onh demand, then their sizes
            // will be different; therefore, skip compacting to avoid expensive I/O
            if (!persistedSegTracker.isEmpty() && persistedSegTracker.size() == cache.size()) {
                compact(new SegmentContext(memoryStore), cache.get(persistedSegTracker.get(0)), itemsStoredInMemory,
                        itemsStoredIneachSegment);

                for (int i = 1; i < persistedSegTracker.size(); i++) {
                    compact(cache.get(persistedSegTracker.get(i - 1)), cache.get(persistedSegTracker.get(i)),
                            itemsStoredIneachSegment, itemsStoredIneachSegment);
                }

                if (newSegment != null && !newSegment.getData().isEmpty()) {
                    compact(cache.get(persistedSegTracker.get(persistedSegTracker.size() - 1)), newSegment,
                            itemsStoredIneachSegment, itemsStoredIneachSegment);
                }

                removeEmptySegments();

                if (!isCached) {
                    persistedSegTracker.forEach(it -> {
                        writeSegment(cache.get(it), it);
                    });
                }
            }

        } finally {

            if (!isCached) {
                cache = null;
            }
        }
    }

    /**
     *
     * {@link io.github.aokush.oasis.segmented.SegmentedOasisCollection#compactFast()
     * SegmentedOasisCollection.compactFast()}
     *
     * Fast compaction is only applicable when the cache is not in use.
     *
     * @throws IllegalStateException If destroy has already been called on this
     *                               instance.
     */
    @Override
    public void compactFast() {

        checkIfDestroyed();
        if (!isCached) {

            List<String> segmentToDel = new ArrayList<>();
            int segTracker = 0;
            while (memoryStore.size() < this.itemsStoredInMemory && segTracker < persistedSegTracker.size()) {

                SegmentContext<List<E>> sgtCtx = getSegment(persistedSegTracker.get(segTracker));
                if (!sgtCtx.getData().isEmpty()) {

                    int itemsToMove = this.itemsStoredInMemory - memoryStore.size();

                    // if the memory store has enough room for the entire data of at
                    // least one segment
                    if (itemsToMove >= sgtCtx.getData().size()) {
                        memoryStore.addAll(sgtCtx.getData());
                        sgtCtx.getData().clear();
                        segmentToDel.add(persistedSegTracker.get(segTracker));

                    } else {
                        memoryStore.addAll(sgtCtx.getData().subList(0, itemsToMove));
                        sgtCtx.setData(new ArrayList<>(sgtCtx.getData().subList(itemsToMove, sgtCtx.getData().size())));
                        sgtCtx.markDirty();

                        writeSegment(sgtCtx, persistedSegTracker.get(segTracker));

                    }

                }

                segTracker++;

            }

            persistedSegTracker.removeAll(segmentToDel);
            Utilities.deleteSegFiles(segmentToDel);

            // new segment may contain data that may need to be compacted as well
            if (memoryStore.size() < this.itemsStoredInMemory && persistedSegTracker.isEmpty() && newSegment != null) {

                if (!newSegment.getData().isEmpty()) {
                    int itemsToMove = this.itemsStoredInMemory - memoryStore.size();

                    if (itemsToMove >= newSegment.getData().size()) {
                        memoryStore.addAll(newSegment.getData());
                        newSegment.getData().clear();
                    } else {
                        memoryStore.addAll(newSegment.getData().subList(0, itemsToMove));
                        newSegment.setData(new ArrayList<>(
                                newSegment.getData().subList(itemsToMove, newSegment.getData().size())));
                    }
                }
            }
        }

    }

    /**
     * Returns the number of items currently held in memory.
     *
     * @return the number of items in memory
     */
    public int itemInMem() {
        return memoryStore.size();
    }

    @Override
    public int hashCode() {
        checkIfDestroyed();
        int hash = 7;
        hash = 83 * hash + Objects.hashCode(this.size);
        hash = 83 * hash + Objects.hashCode(this.memoryStore);

        if (newSegment != null) {
            hash = 83 * hash + Objects.hashCode(this.newSegment);
        }
        return hash;
    }

    @Override
    public boolean equals(Object obj) {
        checkIfDestroyed();
        if (this == obj) {
            return true;
        }
        if (obj == null) {
            return false;
        }
        if (getClass() != obj.getClass()) {
            return false;
        }

        // The former ClassCastException fallback loop here was unreachable:
        // the getClass() guard above already rejects every object that is
        // not a SegmentedOasisList, so the cast below cannot fail.
        final SegmentedOasisList<? extends E> other = (SegmentedOasisList<? extends E>) obj;

        if (this.size != other.size) {
            return false;
        }
        if (!Objects.equals(this.memoryStore, other.memoryStore)) {
            return false;
        }
        if (!Objects.equals(this.newSegment, other.newSegment)) {
            return false;
        }

        return true;
    }

    private void initCache() {
        cache = new HashMap<>();
    }

    private void compact(SegmentContext<List<E>> dest, SegmentContext<List<E>> src, int destMaxSize,
            int sourceMaxSize) {

        if (dest.getData().size() < destMaxSize && !src.getData().isEmpty()) {

            if (destMaxSize - dest.getData().size() >= src.getData().size()) {
                dest.getData().addAll(src.getData());
                dest.markDirty();
                src.getData().clear();
            } else {
                int toExtract = destMaxSize - dest.getData().size();
                dest.getData().addAll(src.getData().subList(0, toExtract));
                src.setData(new ArrayList(src.getData().subList(toExtract, src.getData().size())));

                dest.markDirty();
                src.markDirty();
            }
        } else if (dest.getData().size() > destMaxSize && src.getData().size() < sourceMaxSize) {

            int toExtract = sourceMaxSize - src.getData().size();
            src.getData().addAll(0, dest.getData().subList(toExtract, dest.getData().size()));
            dest.setData(new ArrayList(dest.getData().subList(0, dest.getData().size() - toExtract)));

            dest.markDirty();
            src.markDirty();
        }

    }

    private void removeEmptySegments() {

        Iterator<String> itr = persistedSegTracker.iterator();
        String item;
        while (itr.hasNext()) {
            item = itr.next();
            SegmentContext<List<E>> cacheItem = cache.get(item);

            if (cacheItem.getData().isEmpty()) {
                cache.remove(item);
                itr.remove();
                File file = new File(item);
                try {
                    Files.deleteIfExists(file.toPath());
                } catch (IOException ex) {
                    file.deleteOnExit();
                    LOGGER.log(Level.WARNING,
                            String.format("Unable to delete %s. Will try to delete on program termination ",
                                    file.getAbsolutePath()));
                }
            }

        }

        // List filesToRemove = new ArrayList<>();
        // persistedMapTracker.forEach(it -> {
        // List<E> cacheItem = cache.get(it);
        //
        // if (cacheItem.isEmpty()) {
        // cache.remove(it);
        // filesToRemove.add(it);
        // File file = new File(it);
        // try {
        // Files.deleteIfExists(file.toPath());
        // } catch (IOException ex) {
        // file.deleteOnExit();
        // Logger
        // .getLogger(SegmentedOasisMap.class
        // .getName()).log(Level.WARNING, String.format("Unable to delete %s. Will try
        // to delete on program termination ", file.getAbsolutePath()));
        // }
        // }
        // });
        //
        // persistedMapTracker.removeAll(filesToRemove);
    }

    static class OasisSegmentedListIterator<E extends Serializable> implements ListIterator<E> {

        public enum LastCall {
            NEXT, PREVIOUS, REMOVE, SET, ADD
        }

        private final OasisList<E> backingList;
        private int currentIndex;
        private LastCall lastCall;

        OasisSegmentedListIterator(OasisList<E> backingList) {
            this.backingList = backingList;
        }

        OasisSegmentedListIterator(OasisList<E> backingList, int startIndex) {

            if (startIndex < 0 || startIndex >= backingList.size()) {
                throw new IndexOutOfBoundsException("Index out of range");
            }
            this.backingList = backingList;
            currentIndex = startIndex;
        }

        @Override
        public boolean hasNext() {
            return currentIndex < backingList.size();
        }

        @Override
        public E next() {
            if (currentIndex == backingList.size()) {
                throw new NoSuchElementException("No more element to retrieve");
            }

            lastCall = LastCall.NEXT;
            return backingList.get(currentIndex++);
        }

        @Override
        public boolean hasPrevious() {
            return currentIndex > 0;
        }

        @Override
        public E previous() {
            if (!hasPrevious()) {
                throw new NoSuchElementException("Elemnt does not exist");
            }

            lastCall = LastCall.PREVIOUS;
            return backingList.get(--currentIndex);
        }

        @Override
        public int nextIndex() {
            return currentIndex;
        }

        @Override
        public int previousIndex() {
            return currentIndex - 1;
        }

        @Override
        public void remove() {

            if (lastCall != null && lastCall.equals(LastCall.NEXT)) {
                backingList.remove(--currentIndex);
                lastCall = LastCall.REMOVE;
            } else if (lastCall != null && lastCall.equals(LastCall.PREVIOUS)) {
                lastCall = LastCall.REMOVE;
                backingList.remove(currentIndex);
            } else {
                throw new IllegalStateException(
                        "remove method can only be called once after previous or next method has been called");
            }
        }

        @Override
        public void set(E e) {

            try {
                if (lastCall != null && lastCall.equals(LastCall.NEXT)) {
                    backingList.set(currentIndex - 1, e);
                    lastCall = LastCall.SET;
                } else if (lastCall != null && lastCall.equals(LastCall.PREVIOUS)) {
                    backingList.set(currentIndex, e);
                    lastCall = LastCall.SET;
                } else {
                    throw new IllegalStateException(
                            "set method can only be called once after previous or next method has been called");
                }
            } catch (IllegalStateException ex) {
                throw ex;
            } catch (Exception ex) {
                throw new IllegalArgumentException(ex);
            }
        }

        @Override
        public void add(E e) {

            try {
                if (currentIndex == backingList.size()) {
                    backingList.add(e);
                } else {
                    backingList.add(currentIndex, e);
                }
                currentIndex++;
                lastCall = LastCall.ADD;

            } catch (Exception ex) {
                throw new IllegalArgumentException(ex);
            }
        }

    }
}
