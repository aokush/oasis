package io.github.aokush.oasis;

import static org.junit.jupiter.api.Assertions.*;

import io.github.aokush.oasis.segmented.SegmentedHashOasisMap;
import io.github.aokush.oasis.util.Utilities;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.AbstractMap.SimpleEntry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

public class SegmentedHashOasisMapTest {

    private static List<File> directoriesToDelete = new ArrayList<>();

    @AfterAll
    public static void testClassCleanup() {

        directoriesToDelete.stream().forEach(f -> {
            if (f.exists()) {
                Utilities.rmdir(f);
            }
        });

    }

    /**
     * Test of isCacheEnabled method, of class SegmentedOasisMap.
     */
    @Test
    public void testIsCacheEnabled_default() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();

        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 2);
        instance.put(3, 2);

        assertFalse(instance.isCacheEnabled());
    }

    /**
     * Test of isCacheEnabled method, of class SegmentedOasisMap.
     */
    @Test
    public void testIsCacheEnabled_enabled() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();

        instance.enableCache();
        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 2);
        instance.put(3, 2);

        assertTrue(instance.isCacheEnabled());
    }

    /**
     * Test of isCacheEnabled method, of class SegmentedOasisMap.
     */
    @Test
    public void testIsCacheEnabled_toggled() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();

        instance.enableCache();
        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 2);
        instance.put(3, 2);
        instance.disableCache();

        assertFalse(instance.isCacheEnabled());
    }

    /**
     * Test of size method, of class SegmentedOasisMap.
     */
    @Test
    public void testSize() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        long expResult = 3L;

        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 2);
        instance.put(3, 2);

        long result = instance.size();
        assertEquals(expResult, result);
    }

    /**
     * Test of size method, of class SegmentedOasisMap.
     */
    @Test
    public void testSize_Overflow() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(3, 2);
        long expResult = 3L;

        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 2);
        instance.put(3, 2);

        long result = instance.size();
        assertEquals(expResult, result);

    }

    /**
     * Test of isEmpty method, of class SegmentedOasisMap.
     */
    @Test
    public void testIsEmpty_Empty() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 2);
        instance.put(2, 3);
        instance.clear();

        boolean expResult = true;
        boolean result = instance.isEmpty();
        assertEquals(expResult, result);
    }

    /**
     * Test of isEmpty method, of class SegmentedOasisMap.
     */
    @Test
    public void testIsEmpty_Empty_Overflow() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 3);
        instance.put(4, 3);
        instance.put(5, 3);
        instance.clear();

        boolean expResult = true;
        boolean result = instance.isEmpty();
        assertEquals(expResult, result);
    }

    /**
     * Test of isEmpty method, of class SegmentedOasisMap.
     */
    @Test
    public void testIsEmpty_Not_Empty() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 2);
        instance.put(2, 3);

        boolean expResult = false;
        boolean result = instance.isEmpty();
        assertEquals(expResult, result);
    }

    /**
     * Test of isEmpty method, of class SegmentedOasisMap.
     */
    @Test
    public void testIsEmpty_Not_Empty_Overflow() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 3);
        instance.put(4, 3);
        instance.put(5, 3);

        boolean expResult = false;
        boolean result = instance.isEmpty();
        assertEquals(expResult, result);
    }

    /**
     * Test of containsKey method, of class SegmentedOasisMap.
     */
    @Test
    public void testContainsKey_Contain() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 2);
        instance.put(2, 3);

        boolean expResult = true;
        boolean result = instance.containsKey(1);
        assertEquals(expResult, result);
    }

    /**
     * Test of containsKey method, of class SegmentedOasisMap.
     */
    @Test
    public void testContainsKey_Contain_Overflow() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 3);
        instance.put(4, 3);
        instance.put(5, 3);

        boolean expResult = true;
        boolean result = instance.containsKey(4);
        assertEquals(expResult, result);
    }

    /**
     * Test of containsKey method, of class SegmentedOasisMap.
     */
    @Test
    public void testContainsKey_Contain_Overflow_Boundary() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 3);
        instance.put(4, 3);
        instance.put(5, 3);

        boolean expResult = true;
        boolean result = instance.containsKey(5);
        assertEquals(expResult, result);
    }

    /**
     * Test of containsKey method, of class SegmentedOasisMap.
     */
    @Test
    public void testContainsKey_Not_Contain() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 2);
        instance.put(2, 3);

        boolean expResult = false;
        boolean result = instance.containsKey(3);
        assertEquals(expResult, result);
    }

    /**
     * Test of containsKey method, of class SegmentedOasisMap.
     */
    @Test
    public void testContainsKey_Not_Contain_Overflow() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 3);
        instance.put(4, 3);
        instance.put(5, 3);

        boolean expResult = false;
        boolean result = instance.containsKey(6);
        assertEquals(expResult, result);
    }

    /**
     * Test of get method, of class SegmentedOasisMap.
     */
    @Test
    public void testGet_Contains() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 2);
        instance.put(2, 3);

        Integer expResult = 3;
        Integer result = instance.get(2);
        assertEquals(expResult, result);
    }

    /**
     * Test of get method, of class SegmentedOasisMap.
     */
    @Test
    public void testGet_Null() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 2);
        instance.put(2, 3);

        assertNull(instance.get(3));
    }

    /**
     * Test of get method, of class SegmentedOasisMap.
     */
    @Test
    public void testGet_Contains_Overflow() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 4);
        instance.put(3, 5);
        instance.put(4, 3);
        instance.put(5, 7);

        Integer expResult = 3;
        Integer result = instance.get(4);
        assertEquals(expResult, result);
    }

    /**
     * Test of get method, of class SegmentedOasisMap.
     */
    @Test
    public void testGet_Contains_Overflow_Boundary() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 4);
        instance.put(3, 5);
        instance.put(4, 3);
        instance.put(5, 7);

        Integer expResult = 7;
        Integer result = instance.get(5);
        assertEquals(expResult, result);
    }

    /**
     * Test of put method, of class SegmentedOasisMap.
     */
    @Test
    public void testPut() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 2);

        Integer expResult = 2;
        Integer result = instance.get(1);
        assertEquals(expResult, result);
    }

    /**
     * Test of put method, of class SegmentedOasisMap.
     */
    @Test
    public void testPut_Duplicate() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 3);
        instance.put(4, 3);
        instance.put(5, 3);

        instance.put(4, 6);

        Integer expResult = 6;
        Integer result = instance.get(4);
        assertEquals(expResult, result);
    }

    /**
     * Test of put method, of class SegmentedOasisMap.
     */
    @Test
    public void testPut_Duplicate_Size() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 3);
        instance.put(4, 3);
        instance.put(5, 3);

        instance.put(4, 6);

        Integer expResult = 5;
        Integer result = instance.size();
        assertEquals(expResult, result);
    }

    /**
     * Test of put method, of class SegmentedOasisMap.
     */
    @Test
    public void testPut_Null_Key() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 3);
        instance.put(null, 4);
        instance.put(5, 3);

        Integer expResult = 4;
        Integer result = instance.get(null);
        assertEquals(expResult, result);
    }

    /**
     * Test of put method, of class SegmentedOasisMap.
     */
    @Test
    public void testPut_Null_Key_Duplicate() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 3);
        instance.put(null, 4);
        instance.put(5, 3);

        instance.put(null, 6);

        Integer expResult = 6;
        Integer result = instance.get(null);
        assertEquals(expResult, result);
    }

    /**
     * Test of put method, of class SegmentedOasisMap.
     */
    @Test
    public void testPut_Null_Key_Duplicate_Size() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 3);
        instance.put(null, 4);
        instance.put(5, 3);

        instance.put(null, 6);

        Integer expResult = 5;
        Integer result = instance.size();
        assertEquals(expResult, result);
    }

    /**
     * Test of put method, of class SegmentedOasisMap.
     */
    @Test
    public void testPut_Overflow() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 3);
        instance.put(4, 3);
        instance.put(5, 3);

        Integer expResult = 3;
        Integer result = instance.get(5);
        assertEquals(expResult, result);
    }

    /**
     * Test of put method, of class SegmentedOasisMap.
     */
    @Test
    public void testPut_Overflow_Duplicate() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 3);
        instance.put(4, 3);
        instance.put(5, 3);

        instance.put(4, 6);

        Integer expResult = 6;
        Integer result = instance.get(4);
        assertEquals(expResult, result);
    }

    /**
     * Test of put method, of class SegmentedOasisMap.
     */
    @Test
    public void testPut_Size_Overflow_Duplicate() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 3);
        instance.put(4, 3);
        instance.put(5, 3);

        instance.put(4, 6);

        Integer expResult = 5;
        Integer result = instance.size();
        assertEquals(expResult, result);
    }

    /**
     * Test of remove method, of class SegmentedOasisMap.
     */
    @Test
    public void testRemove_Contains() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 2);
        instance.put(2, 3);

        Integer expResult = 3;
        Integer result = instance.remove(2);
        assertEquals(expResult, result);
    }

    /**
     * Test of remove method, of class SegmentedOasisMap.
     */
    @Test
    public void testRemove_Contains_Overflow() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 3);
        instance.put(4, 3);
        instance.put(5, 3);

        Integer expResult = 3;
        Integer result = instance.get(5);
        assertEquals(expResult, result);
        assertEquals(expResult, result);
    }

    /**
     * Test of remove method, of class SegmentedOasisMap.
     */
    @Test
    public void testRemove_Not_Contain() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 2);
        instance.put(2, 3);

        assertNull(instance.remove(3));
    }

    /**
     * Test of remove method, of class SegmentedOasisMap.
     */
    @Test
    public void testRemove_Not_Contain_Overflow() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 3);
        instance.put(4, 3);
        instance.put(5, 3);

        assertNull(instance.remove(7));
    }

    /**
     * Test of remove method, of class SegmentedOasisMap.
     */
    @Test
    public void testRemove_Contains_Size() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 2);
        instance.put(2, 3);

        long expResult = 1;
        instance.remove(2);
        long result = instance.size();
        assertEquals(expResult, result);
    }

    /**
     * Test of remove method, of class SegmentedOasisMap.
     */
    @Test
    public void testRemove_Contains_Size_Overflow() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 3);
        instance.put(4, 3);
        instance.put(5, 3);

        long expResult = 4;
        instance.remove(2);
        long result = instance.size();
        assertEquals(expResult, result);
    }

    /**
     * Test of remove method, of class SegmentedOasisMap.
     */
    @Test
    public void testRemove_Not_Contain_Size() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 2);
        instance.put(2, 3);

        long expResult = 2;
        instance.remove(3);
        long result = instance.size();
        assertEquals(expResult, result);
    }

    /**
     * Test of remove method, of class SegmentedOasisMap.
     */
    @Test
    public void testRemove_Not_Contain_Size_overflow() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 3);
        instance.put(4, 3);
        instance.put(5, 3);

        long expResult = 5;
        instance.remove(6);
        long result = instance.size();
        assertEquals(expResult, result);
    }

    /**
     * Test of putAll method, of class SegmentedOasisMap.
     */
    @Test
    public void testPutAll_No_Replace() {

        Map<Integer, Integer> inputMap = new HashMap<>();
        inputMap.put(1, 2);
        inputMap.put(2, 3);

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.putAll(inputMap);

        assertEquals(Integer.valueOf(2), instance.get(1));
        assertEquals(Integer.valueOf(3), instance.get(2));

    }

    /**
     * Test of putAll method, of class SegmentedOasisMap.
     */
    @Test
    public void testPutAll_No_Replace_Overflow() {

        Map<Integer, Integer> inputMap = new HashMap<>();
        inputMap.put(1, 2);
        inputMap.put(2, 3);
        inputMap.put(3, 3);
        inputMap.put(4, 3);
        inputMap.put(5, 3);

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.putAll(inputMap);

        assertEquals(Integer.valueOf(3), instance.get(3));
        assertEquals(Integer.valueOf(3), instance.get(4));

    }

    /**
     * Test of putAll method, of class SegmentedOasisMap.
     */
    @Test
    public void testPutAll_No_Replace_Size() {

        Map<Integer, Integer> inputMap = new HashMap<>();
        inputMap.put(1, 2);
        inputMap.put(2, 3);

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.putAll(inputMap);

        assertEquals(inputMap.size(), instance.size());

    }

    /**
     * Test of putAll method, of class SegmentedOasisMap.
     */
    @Test
    public void testPutAll_No_Replace_Size_Overflow() {

        Map<Integer, Integer> inputMap = new HashMap<>();
        inputMap.put(1, 2);
        inputMap.put(2, 3);
        inputMap.put(3, 3);
        inputMap.put(4, 3);
        inputMap.put(5, 3);

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.putAll(inputMap);

        assertEquals(inputMap.size(), instance.size());

    }

    /**
     * Test of putAll method, of class SegmentedOasisMap.
     */
    @Test
    public void testPutAll_Replace() {

        Map<Integer, Integer> inputMap = new HashMap<>();
        inputMap.put(1, 2);
        inputMap.put(2, 3);

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(2, 4);
        instance.putAll(inputMap);

        assertEquals(Integer.valueOf(2), instance.get(1));
        assertEquals(Integer.valueOf(3), instance.get(2));

    }

    /**
     * Test of putAll method, of class SegmentedOasisMap.
     */
    @Test
    public void testPutAll_Replace_Overflow() {

        Map<Integer, Integer> inputMap = new HashMap<>();
        inputMap.put(1, 2);
        inputMap.put(2, 3);
        inputMap.put(3, 3);
        inputMap.put(4, 3);
        inputMap.put(5, 3);

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(4, 4);
        instance.putAll(inputMap);

        assertEquals(Integer.valueOf(3), instance.get(4));

    }

    /**
     * Test of putAll method, of class SegmentedOasisMap.
     */
    @Test
    public void testPutAll_Replace_Overflow_Boundary() {

        Map<Integer, Integer> inputMap = new HashMap<>();
        inputMap.put(1, 2);
        inputMap.put(2, 3);
        inputMap.put(3, 3);
        inputMap.put(4, 3);
        inputMap.put(5, 3);

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(5, 4);
        instance.putAll(inputMap);

        assertEquals(Integer.valueOf(3), instance.get(5));

    }

    /**
     * Test of putAll method, of class SegmentedOasisMap.
     */
    @Test
    public void testPutAll_Replace_Size() {

        Map<Integer, Integer> inputMap = new HashMap<>();
        inputMap.put(1, 2);
        inputMap.put(2, 3);

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(2, 4);
        instance.put(3, 5);
        instance.putAll(inputMap);

        long expected = 3;
        assertEquals(expected, instance.size());

    }

    /**
     * Test of putAll method, of class SegmentedOasisMap.
     */
    @Test
    public void testPutAll_Replace_Size_Overflow() {

        Map<Integer, Integer> inputMap = new HashMap<>();
        inputMap.put(1, 2);
        inputMap.put(2, 3);
        inputMap.put(3, 3);
        inputMap.put(4, 3);
        inputMap.put(5, 3);

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(2, 4);
        instance.put(6, 5);
        instance.putAll(inputMap);

        long expected = 6;
        assertEquals(expected, instance.size());

    }

    /**
     * Test of clear method, of class SegmentedOasisMap.
     */
    @Test
    public void testClear() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(2, 4);
        instance.put(3, 5);

        instance.clear();
        assertEquals(0, instance.size());
    }

    /**
     * Test of clear method, of class SegmentedOasisMap.
     */
    @Test
    public void testClear_Overflow() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 3);
        instance.put(4, 3);
        instance.put(5, 3);

        instance.clear();
        assertEquals(0, instance.size());

    }

    /**
     * Test of keySet method, of class SegmentedOasisMap.
     */
    @Test
    public void testKeySet() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(2, 4);
        instance.put(3, 5);

        Set<Integer> expResult = new HashSet<>();
        expResult.add(2);
        expResult.add(3);

        Set<Integer> result = instance.keySet();
        assertEquals(expResult, result);

    }

    /**
     * Test of keySet method, of class SegmentedOasisMap.
     */
    @Test
    public void testKeySet_Overflow() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 3);
        instance.put(3, 3);
        instance.put(4, 3);
        instance.put(5, 3);

        Set<Integer> expResult = new HashSet<>();
        expResult.add(1);
        expResult.add(2);
        expResult.add(3);
        expResult.add(4);
        expResult.add(5);

        Set<Integer> result = instance.keySet();
        assertEquals(expResult, result);

    }

    /**
     * Test of values method, of class SegmentedOasisMap.
     */
    @Test
    public void testValues() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(2, 4);
        instance.put(3, 5);

        Collection<Integer> expResult = new HashSet<>();
        expResult.add(4);
        expResult.add(5);

        Collection<Integer> result = instance.values();
        Collection<Integer> resultSet = new HashSet<>(result);

        assertEquals(expResult, resultSet);

    }

    /**
     * Test of values method, of class SegmentedOasisMap.
     */
    @Test
    public void testValues_Overflow() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 7);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 3);

        Collection<Integer> expResult = new HashSet<>();
        expResult.add(2);
        expResult.add(3);
        expResult.add(4);
        expResult.add(7);

        Collection<Integer> result = instance.values();
        Collection<Integer> resultSet = new HashSet<>(result);

        assertEquals(expResult, resultSet);

    }

    /**
     * Test of values method, of class SegmentedOasisMap.
     */
    @Test
    public void testValues_Size() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(2, 4);
        instance.put(3, 5);

        Collection<Integer> result = instance.values();

        assertEquals(2, result.size());

    }

    /**
     * Test of values method, of class SegmentedOasisMap.
     */
    @Test
    public void testValues_Size_Overflow() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 7);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 3);

        Collection<Integer> result = instance.values();

        assertEquals(5, result.size());

    }

    /**
     * Test of entrySet method, of class SegmentedOasisMap.
     */
    @Test
    public void testEntrySet() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(2, 4);
        instance.put(3, 5);

        Set<Map.Entry<Integer, Integer>> expResult = new HashSet<>();
        expResult.add(new SimpleEntry<Integer, Integer>(2, 4));
        expResult.add(new SimpleEntry<Integer, Integer>(3, 5));

        Set<Map.Entry<Integer, Integer>> result = instance.entrySet();
        assertEquals(expResult, result);

    }

    /**
     * Test of entrySet method, of class SegmentedOasisMap.
     */
    @Test
    public void testEntrySet_Overflow() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 7);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 3);

        Set<Map.Entry<Integer, Integer>> expResult = new HashSet<>();
        expResult.add(new SimpleEntry<Integer, Integer>(1, 2));
        expResult.add(new SimpleEntry<Integer, Integer>(2, 7));
        expResult.add(new SimpleEntry<Integer, Integer>(3, 3));
        expResult.add(new SimpleEntry<Integer, Integer>(4, 4));
        expResult.add(new SimpleEntry<Integer, Integer>(5, 3));

        Set<Map.Entry<Integer, Integer>> result = instance.entrySet();
        assertEquals(expResult, result);

    }

    /**
     * Test of entrySet method, of class SegmentedOasisMap.
     */
    @Test
    public void testEntrySet_Size() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(2, 4);
        instance.put(3, 5);

        Set<Map.Entry<Integer, Integer>> result = instance.entrySet();
        assertEquals(2, result.size());

    }

    /**
     * Test of entrySet method, of class SegmentedOasisMap.
     */
    @Test
    public void testEntrySet_Size_Overflow() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 7);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 3);

        Set<Map.Entry<Integer, Integer>> result = instance.entrySet();
        assertEquals(5, result.size());

    }

    /**
     * Test of containsValue method, of class SegmentedOasisMap.
     */
    public void testContainsValue_Contains() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(2, 4);
        instance.put(3, 5);

        assertTrue(instance.containsValue(4));

    }

    /**
     * Test of containsValue method, of class SegmentedOasisMap.
     */
    public void testContainsValue_Contains_Overflow() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 7);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 3);

        assertTrue(instance.containsValue(4));

    }

    /**
     * Test of containsValue method, of class SegmentedOasisMap.
     */
    @Test
    public void testContainsValue_Contains_Overflow_Boundary() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 7);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 10);

        assertTrue(instance.containsValue(10));

    }

    /**
     * Test of containsValue method, of class SegmentedOasisMap.
     */
    public void testContainsValue_No_Value() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(2, 4);
        instance.put(3, 5);

        assertFalse(instance.containsValue(3));

    }

    /**
     * Test of containsValue method, of class SegmentedOasisMap.
     */
    public void testContainsValue_No_Value_Overflow() {
        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 7);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 3);

        assertFalse(instance.containsValue(6));

    }

    /**
     * Test of Constructor, of class SegmentedOasisMap.
     */
    @Test
    public void testConstructor_Custom_Store_File() {

        File file = new File(System.getProperty("java.io.tmpdir") + File.separator + "oasis-collection-test-1");
        file.mkdirs();
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(file);
        instance.put(2, 4);
        instance.put(3, 5);

        File[] subDirs = file.listFiles();

        assertNotNull(subDirs);

        directoriesToDelete.add(file);
    }

    /**
     * Test of Constructor, of class SegmentedOasisMap.
     */
    @Test
    public void testConstructor_Custom_Store_File_Overflow() {

        File file = new File(System.getProperty("java.io.tmpdir") + File.separator + "oasis-collection-test-1");
        file.mkdirs();
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2, file);
        instance.put(1, 2);
        instance.put(2, 7);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 3);

        File[] subDirs = file.listFiles();

        assertNotNull(subDirs);

        directoriesToDelete.add(file);
    }

    /**
     * Test of Constructor, of class SegmentedOasisMap.
     */
    @Test
    public void testConstructor_Custom_Store_String() {

        File file = new File(System.getProperty("java.io.tmpdir") + File.separator + "oasis-collection-test-2");
        file.mkdirs();
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(file.getAbsolutePath());
        instance.put(2, 4);
        instance.put(3, 5);

        File[] subDirs = file.listFiles();

        assertNotNull(subDirs);

        directoriesToDelete.add(file);
    }

    /**
     * Test of Constructor, of class SegmentedOasisMap.
     */
    @Test
    public void testConstructor_Custom_Store_String_Overflow() {

        File file = new File(System.getProperty("java.io.tmpdir") + File.separator + "oasis-collection-test-2");
        file.mkdirs();
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2, file.getAbsolutePath());
        instance.put(1, 2);
        instance.put(2, 7);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 3);

        File[] subDirs = file.listFiles();

        assertNotNull(subDirs);

        directoriesToDelete.add(file);

    }

    /**
     * Test of Persistence, of class SegmentedOasisMap.
     */
    @Test
    // Unchecked cast is inherent to ObjectInputStream.readObject() in persistence tests.
    @SuppressWarnings("unchecked")
    public void testPersistence_size() throws Exception {

        File file = File.createTempFile("oasis-collection-test-persistence", "");
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(2, 4);
        instance.put(3, 5);

        SegmentedHashOasisMap<Integer, Integer> readInstance;

        try (ObjectOutputStream outObjStream = new ObjectOutputStream(new FileOutputStream(file))) {
            outObjStream.writeObject(instance);
        }

        try (ObjectInputStream inObjStream = new ObjectInputStream(new FileInputStream(file))) {
            readInstance = (SegmentedHashOasisMap<Integer, Integer>) inObjStream.readObject();
        }

        assertEquals(instance.size(), readInstance.size());

    }

    /**
     * Test of Persistence, of class SegmentedOasisMap.
     */
    @Test
    // Unchecked cast is inherent to ObjectInputStream.readObject() in persistence tests.
    @SuppressWarnings("unchecked")
    public void testPersistence_size_Overflow() throws Exception {

        File file = File.createTempFile("oasis-collection-test-persistence", "");
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 7);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 3);

        SegmentedHashOasisMap<Integer, Integer> readInstance;

        try (ObjectOutputStream outObjStream = new ObjectOutputStream(new FileOutputStream(file))) {
            outObjStream.writeObject(instance);
        }

        try (ObjectInputStream inObjStream = new ObjectInputStream(new FileInputStream(file))) {
            readInstance = (SegmentedHashOasisMap<Integer, Integer>) inObjStream.readObject();
        }

        assertEquals(instance.size(), readInstance.size());

    }

    /**
     * Test of Persistence, of class SegmentedOasisMap.
     */
    @Test
    // Unchecked cast is inherent to ObjectInputStream.readObject() in persistence tests.
    @SuppressWarnings("unchecked")
    public void testPersistence_Elements() throws Exception {

        File file = File.createTempFile("oasis-collection-test-persistence", "");
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(2, 4);
        instance.put(3, 5);

        SegmentedHashOasisMap<Integer, Integer> readInstance;

        try (ObjectOutputStream outObjStream = new ObjectOutputStream(new FileOutputStream(file))) {
            outObjStream.writeObject(instance);
        }

        try (ObjectInputStream inObjStream = new ObjectInputStream(new FileInputStream(file))) {
            readInstance = (SegmentedHashOasisMap<Integer, Integer>) inObjStream.readObject();
        }

        assertEquals(instance.entrySet(), readInstance.entrySet());

    }

    /**
     * Test of Persistence, of class SegmentedOasisMap.
     */
    @Test
    // Unchecked cast is inherent to ObjectInputStream.readObject() in persistence tests.
    @SuppressWarnings("unchecked")
    public void testPersistence_Elements_Overflow() throws Exception {

        File file = File.createTempFile("oasis-collection-test-persistence", "");
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 2);
        instance.put(2, 7);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 3);

        SegmentedHashOasisMap<Integer, Integer> readInstance;

        try (ObjectOutputStream outObjStream = new ObjectOutputStream(new FileOutputStream(file))) {
            outObjStream.writeObject(instance);
        }

        try (ObjectInputStream inObjStream = new ObjectInputStream(new FileInputStream(file))) {
            readInstance = (SegmentedHashOasisMap<Integer, Integer>) inObjStream.readObject();
        }

        assertEquals(instance.entrySet(), readInstance.entrySet());

    }

    /**
     * Test of Persistence, of class SegmentedOasisMap.
     */
    @Test
    // Unchecked cast is inherent to ObjectInputStream.readObject() in persistence tests.
    @SuppressWarnings("unchecked")
    public void testPersistence_Custom_Store() throws Exception {

        File file = new File(System.getProperty("java.io.tmpdir") + File.separator
                + "oasis-collection-testPersistence_Custom_Store");
        file.mkdirs();
        file.deleteOnExit();

        File saveToFile = File.createTempFile("oasis-collection-test-persistence", "");
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(file);
        instance.put(2, 4);
        instance.put(3, 5);

        SegmentedHashOasisMap<Integer, Integer> readInstance;

        try (ObjectOutputStream outObjStream = new ObjectOutputStream(new FileOutputStream(saveToFile))) {
            outObjStream.writeObject(instance);
        }

        try (ObjectInputStream inObjStream = new ObjectInputStream(new FileInputStream(saveToFile))) {
            readInstance = (SegmentedHashOasisMap<Integer, Integer>) inObjStream.readObject();
        }

        Entry<Integer, Integer> temp;
        for (Iterator<Entry<Integer, Integer>> itr = readInstance.entrySet().iterator(); itr.hasNext();) {
            temp = itr.next();
            assertEquals(instance.get(temp.getKey()), temp.getValue());
        }

        directoriesToDelete.add(file);
    }

    /**
     * Test of Persistence, of class SegmentedOasisMap.
     */
    @Test
    // Unchecked cast is inherent to ObjectInputStream.readObject() in persistence tests.
    @SuppressWarnings("unchecked")
    public void testPersistence_Custom_Store_Overflow() throws Exception {

        File file = new File(System.getProperty("java.io.tmpdir") + File.separator
                + "oasis-collection-testPersistence_Custom_Store_Overflow");
        file.mkdirs();
        file.deleteOnExit();

        File saveToFile = File.createTempFile("oasis-collection-test-persistence", "");
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2, file);
        instance.put(1, 2);
        instance.put(2, 7);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 3);

        SegmentedHashOasisMap<Integer, Integer> readInstance;

        try (ObjectOutputStream outObjStream = new ObjectOutputStream(new FileOutputStream(saveToFile))) {
            outObjStream.writeObject(instance);
        }

        try (ObjectInputStream inObjStream = new ObjectInputStream(new FileInputStream(saveToFile))) {
            readInstance = (SegmentedHashOasisMap<Integer, Integer>) inObjStream.readObject();
        }

        Entry<Integer, Integer> temp;
        for (Iterator<Entry<Integer, Integer>> itr = readInstance.entrySet().iterator(); itr.hasNext();) {
            temp = itr.next();
            assertEquals(instance.get(temp.getKey()), temp.getValue());
        }

        directoriesToDelete.add(file);
    }

    /**
     * Test of compact, of class SegmentedOasisMap.
     */
    @Test
    public void testCompact_Overflow_Caching_Enabled() throws Exception {

        File file = new File(System.getProperty("java.io.tmpdir") + File.separator
                + "oasis-collection-testCompact_Overflow_Caching_Enabled");
        file.mkdirs();
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2, file);
        instance.enableCache();
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.put(7, 7);
        instance.put(8, 8);

        instance.remove(2);
        instance.compact();
        instance.disableCache();

        assertNumberFilesInDirectory(instance.instanceStore(), 2);

        directoriesToDelete.add(file);

    }

    /**
     * Test of compact, of class SegmentedOasisMap.
     */
    @Test
    public void testCompact_Overflow_Caching_Disabled() throws Exception {

        File file = new File(System.getProperty("java.io.tmpdir") + File.separator
                + "oasis-collection-testCompact_Overflow_Caching_Disabled");
        file.mkdirs();
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2, file);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.put(7, 7);
        instance.put(8, 8);

        instance.remove(2);
        instance.compact();

        assertNumberFilesInDirectory(instance.instanceStore(), 2);

        directoriesToDelete.add(file);
    }

    /**
     * Test of compact, of class SegmentedOasisMap.
     */
    @Test
    public void testCompact_Memstore_Emptied_Caching_Enabled() throws Exception {

        File file = new File(System.getProperty("java.io.tmpdir") + File.separator
                + "oasis-collection-testCompact_Memstore_Emptied_Caching_Enabled");
        file.mkdirs();
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2, file);
        instance.enableCache();
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.put(7, 7);
        instance.put(8, 8);

        instance.remove(1);
        instance.remove(2);
        instance.compact();
        instance.disableCache();

        assertNumberFilesInDirectory(instance.instanceStore(), 2);

        directoriesToDelete.add(file);

    }

    /**
     * Test of compact, of class SegmentedOasisMap.
     */
    @Test
    public void testCompact_Memstore_Emptied_Caching_Disabled() throws Exception {

        File file = new File(System.getProperty("java.io.tmpdir") + File.separator
                + "oasis-collection-testCompact_Memstore_Emptied_Caching_Disabled");
        file.mkdirs();
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2, file);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.put(7, 7);
        instance.put(8, 8);

        instance.remove(1);
        instance.remove(2);
        instance.compact();

        assertEquals(2, instance.persistedSegmentCount());

        directoriesToDelete.add(file);

    }

    /**
     * Test of compact, of class SegmentedOasisMap.
     */
    @Test
    public void testCompact_Last_Segment_Caching_Enabled() throws Exception {

        File file = new File(System.getProperty("java.io.tmpdir") + File.separator
                + "oasis-collection-testCompact_Last_Segment_Caching_Enabled");
        file.mkdirs();
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2, file);
        instance.enableCache();
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.put(7, 7);
        instance.put(8, 8);

        instance.remove(8);
        instance.compact();
        instance.disableCache();

        assertNumberFilesInDirectory(instance.instanceStore(), 2);

        directoriesToDelete.add(file);

    }

    /**
     * Test of compact, of class SegmentedOasisMap.
     */
    @Test
    public void testCompact_Last_Segment_Caching_Disabled() throws Exception {

        File file = new File(System.getProperty("java.io.tmpdir") + File.separator
                + "oasis-collection-testCompact_Last_Segment_Caching_Disabled");
        file.mkdirs();
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2, file);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.put(7, 7);
        instance.put(8, 8);

        instance.remove(8);
        instance.compact();

        assertNumberFilesInDirectory(instance.instanceStore(), 2);

        directoriesToDelete.add(file);
    }

    /**
     * Test of compact, of class SegmentedOasisMap.
     */
    @Test
    public void testCompact_Last_Segment_Emptied_Caching_Enabled() throws Exception {

        File file = new File(System.getProperty("java.io.tmpdir") + File.separator
                + "oasis-collection-testCompact_Last_Segment_Emptied_Caching_Enabled");
        file.mkdirs();
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2, file);
        instance.enableCache();
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.put(7, 7);
        instance.put(8, 8);

        instance.remove(7);
        instance.remove(8);
        instance.compact();
        instance.disableCache();

        assertNumberFilesInDirectory(instance.instanceStore(), 2);

        directoriesToDelete.add(file);

    }

    /**
     * Test of compact, of class SegmentedOasisMap.
     */
    @Test
    public void testCompact_Last_Segment_Emptied_Caching_Disabled() throws Exception {

        File file = new File(System.getProperty("java.io.tmpdir") + File.separator
                + "oasis-collection-testCompact_Last_Segment_Emptied_Caching_Disabled");
        file.mkdirs();
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2, file);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.put(7, 7);
        instance.put(8, 8);

        instance.remove(7);
        instance.remove(8);
        instance.compact();

        assertEquals(2, instance.persistedSegmentCount());

        directoriesToDelete.add(file);

    }

    /**
     * Test of compact, of class SegmentedOasisMap.
     */
    @Test
    public void testCompact_Mid_Segment_Caching_Enabled() throws Exception {

        File file = new File(System.getProperty("java.io.tmpdir") + File.separator
                + "oasis-collection-testCompact_Last_Segment_Caching_Enabled");
        file.mkdirs();
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2, file);
        instance.enableCache();
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.put(7, 7);
        instance.put(8, 8);

        instance.remove(6);
        instance.compact();
        instance.disableCache();

        assertNumberFilesInDirectory(instance.instanceStore(), 2);

        directoriesToDelete.add(file);

    }

    /**
     * Test of compact, of class SegmentedOasisMap.
     */
    @Test
    public void testCompact_Mid_Segment_Caching_Disabled() throws Exception {

        File file = new File(System.getProperty("java.io.tmpdir") + File.separator
                + "oasis-collection-testCompact_Last_Segment_Caching_Disabled");
        file.mkdirs();
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2, file);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.put(7, 7);
        instance.put(8, 8);

        instance.remove(6);
        instance.compact();

        assertNumberFilesInDirectory(instance.instanceStore(), 2);

        directoriesToDelete.add(file);
    }

    /**
     * Test of compact, of class SegmentedOasisMap.
     */
    @Test
    public void testCompact_Mid_Segment_Emptied_Caching_Enabled() throws Exception {

        File file = new File(System.getProperty("java.io.tmpdir") + File.separator
                + "oasis-collection-testCompact_Last_Segment_Emptied_Caching_Enabled");
        file.mkdirs();
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2, file);
        instance.enableCache();
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.put(7, 7);
        instance.put(8, 8);

        instance.remove(5);
        instance.remove(6);
        instance.compact();
        instance.disableCache();

        assertNumberFilesInDirectory(instance.instanceStore(), 2);

        directoriesToDelete.add(file);

    }

    /**
     * Test of compact, of class SegmentedOasisMap.
     */
    @Test
    public void testCompact_Mid_Segment_Emptied_Caching_Disabled() throws Exception {

        File file = new File(System.getProperty("java.io.tmpdir") + File.separator
                + "oasis-collection-testCompact_Last_Segment_Emptied_Caching_Disabled");
        file.mkdirs();
        file.deleteOnExit();

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2, file);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.put(7, 7);
        instance.put(8, 8);

        instance.remove(5);
        instance.remove(6);
        instance.compact();

        assertEquals(2, instance.persistedSegmentCount());

        directoriesToDelete.add(file);

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_Overflow() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> assertNumberFilesInDirectory(instance.instanceStore(), 0));

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_Size() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.size());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_Size_Overflow() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.size());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_IsEmpty() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.isEmpty());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_IsEmpty_Overflow() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.isEmpty());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_ContainsKey() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.containsKey(3));

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_ContainsKey_Overflow() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.containsKey(3));

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_ContainsValue() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.containsValue(3));

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_ContainsValue_Overflow() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.containsValue(3));

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_Get() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.get(3));

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_Get_Overflow() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.get(3));

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_Put() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.put(3, 3));

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_Put_Overflow() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.put(3, 3));

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_Remove() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.remove(3));

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_Remove_Overflow() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.remove(3));

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_Clear() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.clear());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_Clear_Overflow() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.clear());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_PutAll() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.putAll(new HashMap<>()));

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_PutAll_Overflow() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.putAll(new HashMap<>()));

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_Keyset() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.keySet());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_Keyset_Overflow() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.keySet());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_Values() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.values());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_Values_Overflow() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.values());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_EntrySet() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.entrySet());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_EntrySet_Overflow() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.entrySet());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_EnableCache() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.enableCache());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_DisableCache_Overflow() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.disableCache());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_DisableCache() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.disableCache());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_EnableCache_Overflow() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.enableCache());

    }

    /**
     * Test of compact, of class SegmentedOasisList.
     */
    @Test
    public void testCompactFast_One_Sgement_Removed() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(3, 2);

        // 2 persisted segment counts
        IntStream.rangeClosed(1, 8).forEach(it -> instance.put(it, it));

        // remove 2 items form memory before compacting fast
        instance.remove(1);
        instance.remove(3);

        instance.compactFast();

        assertEquals(1, instance.persistedSegmentCount());

    }

    /**
     * Test of compact, of class SegmentedOasisList.
     */
    @Test
    public void testCompactFast_Muliple_Sgements_Removed() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(3, 1);

        // 1 persisted segment counts
        IntStream.rangeClosed(1, 6).forEach(it -> instance.put(it, it));

        // remove 2 items from memory before compacting fast
        instance.remove(1);
        instance.remove(2);

        instance.compactFast();

        assertEquals(0, instance.persistedSegmentCount());

    }

    /**
     * Test of compact, of class SegmentedOasisList.
     */
    @Test
    public void testCompactFast_Sgement_Removed_Item_Order() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(3, 1);

        Map<Integer, Integer> expected = new HashMap<>();
        // 1 persisted segment counts
        IntStream.rangeClosed(1, 6).forEach(it -> {
            instance.put(it, it);
            expected.put(it, it);
        });

        expected.remove(1);
        expected.remove(2);

        // remove 2 items from memory before compacting fast
        instance.remove(1);
        instance.remove(2);

        instance.compactFast();

        assertEquals(expected.keySet(), instance.keySet());

    }

    /**
     * Test of compact, of class SegmentedOasisList.
     */
    @Test
    public void testCompactFast_Sgement_Not_Removed() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(3, 2);

        // 2 persisted segment counts
        IntStream.rangeClosed(1, 8).forEach(it -> instance.put(it, it));

        // remove 2 items form memory before compacting fast
        instance.remove(1);

        instance.compactFast();

        assertEquals(2, instance.persistedSegmentCount());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_Compact() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.compact());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_Compact_Overflow() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.compact());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_IsCacheEnabled() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.isCacheEnabled());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_IsCacheEnabled_Overflow() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.isCacheEnabled());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_InstanceStore() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.instanceStore());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_InstanceStore_Overflow() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.instanceStore());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_PersistedSegmentCount() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>();
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.persistedSegmentCount());

    }

    /**
     * Test of destroy, of class SegmentedOasisMap.
     */
    @Test
    public void testDestroy_PersistedSegmentCount_Overflow() throws Exception {

        SegmentedHashOasisMap<Integer, Integer> instance = new SegmentedHashOasisMap<>(2, 2);
        instance.put(1, 1);
        instance.put(2, 2);
        instance.put(3, 3);
        instance.put(4, 4);
        instance.put(5, 5);
        instance.put(6, 6);
        instance.destroy();

        assertThrows(IllegalStateException.class, () -> instance.persistedSegmentCount());

    }

    private void assertNumberFilesInDirectory(String dir, int fileCount) {
        assertEquals(fileCount, new File(dir).listFiles().length);
    }

    // ---- Fory segment storage (spec 003, US1) ----

    private void assertSegmentFilesForyFramed(String storeDir) throws IOException {
        try (Stream<Path> entries = Files.list(Path.of(storeDir))) {
            List<Path> segments = entries
                    .filter(path -> path.getFileName().toString().startsWith("segment-")).toList();
            assertFalse(segments.isEmpty());
            for (Path segment : segments) {
                byte[] head = Arrays.copyOf(Files.readAllBytes(segment), 4);
                assertArrayEquals(new byte[] {'O', 'A', 'S', 'F'}, head);
            }
        }
    }

    /**
     * Test that overflow segment IO round-trips entries exactly, including a
     * null key and a null value, using Fory-framed segment files.
     *
     * @throws IOException if file IO fails
     */
    @Test
    public void testForySegmentOverflowRoundTrip() throws IOException {
        Path store = Files.createTempDirectory("oasis-fory-hashmap");
        SegmentedHashOasisMap<String, String> instance = new SegmentedHashOasisMap<>(2, 2, store.toFile());
        instance.put("k0", "v0");
        instance.put("k1", "v1");
        instance.put("k2", "v2");
        instance.put(null, "nullkey");
        instance.put("k3", "v3");
        instance.put("k4", null);
        instance.put("k5", "v5");
        instance.put("k6", "v6");
        instance.put("k7", "v7");

        assertTrue(instance.persistedSegmentCount() >= 2);
        assertEquals(9, instance.size());
        assertEquals("v2", instance.get("k2"));
        assertEquals("nullkey", instance.get(null));
        assertTrue(instance.containsKey("k4"));
        assertNull(instance.get("k4"));
        assertSegmentFilesForyFramed(instance.instanceStore());
        instance.destroy();
    }

    /**
     * Test that whole-collection serialization of an overflowing hash map
     * round-trips contents and leaves Fory-framed segment files.
     *
     * @throws IOException if file IO fails
     * @throws ClassNotFoundException if a serialized class cannot be found
     */
    @Test
    @SuppressWarnings("unchecked")
    public void testForyContainerRoundTripOverflow() throws IOException, ClassNotFoundException {
        Path store = Files.createTempDirectory("oasis-fory-hashmap-container");
        SegmentedHashOasisMap<String, String> instance = new SegmentedHashOasisMap<>(2, 2, store.toFile());
        instance.put("k0", "v0");
        instance.put("k1", "v1");
        instance.put("k2", "v2");
        instance.put("k3", "v3");
        instance.put("k4", "v4");
        instance.put("k5", "v5");
        instance.put("k6", "v6");
        instance.put("k7", "v7");

        byte[] bytes;
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
                ObjectOutputStream oos = new ObjectOutputStream(baos)) {
            oos.writeObject(instance);
            bytes = baos.toByteArray();
        }

        SegmentedHashOasisMap<String, String> restored;
        try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
            restored = (SegmentedHashOasisMap<String, String>) ois.readObject();
        }

        assertEquals(8, restored.size());
        assertEquals("v5", restored.get("k5"));
        assertEquals("v7", restored.get("k7"));
        assertSegmentFilesForyFramed(restored.instanceStore());
        restored.destroy();
        instance.destroy();
    }

    // ---- Legacy (Java Serialization) migration (spec 003, US2) ----

    private byte[] legacySegmentBytes(Object payload) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(baos)) {
            out.writeObject(payload);
        }
        return baos.toByteArray();
    }

    private Object legacySegmentContext(Object data) throws ClassNotFoundException, NoSuchMethodException,
            IllegalAccessException, InvocationTargetException, InstantiationException {
        Class<?> clazz = Class.forName("io.github.aokush.oasis.segmented.SegmentContext");
        Constructor<?> constructor = clazz.getDeclaredConstructor(Object.class);
        constructor.setAccessible(true);
        return constructor.newInstance(data);
    }

    private List<String> storeEntryNames(String storeDir) throws IOException {
        try (Stream<Path> entries = Files.list(Path.of(storeDir))) {
            return entries.map(path -> path.getFileName().toString()).sorted().toList();
        }
    }

    /**
     * Test that a legacy Java-serialized segment file migrates to ForyV1 on
     * first access and its contents are preserved exactly.
     *
     * @throws IOException if file IO fails
     */
    @Test
    public void testLegacySegmentFileMigratesOnFirstAccess() throws IOException {
        Path store = Files.createTempDirectory("oasis-legacy-hashmap");
        SegmentedHashOasisMap<String, String> instance = new SegmentedHashOasisMap<>(2, 2, store.toFile());
        instance.put("k0", "v0");
        instance.put("k1", "v1");
        instance.put("k2", "v2");
        instance.put("k3", "v3");
        instance.put("k4", "v4");
        instance.put("k5", "v5");
        instance.put("k6", "v6");
        instance.put("k7", "v7");

        Path segment0 = Path.of(instance.instanceStore(), "segment-0");
        Map<String, String> payload = new HashMap<>();
        payload.put("k2", "v2");
        payload.put("k3", "v3");
        Files.write(segment0, legacySegmentBytes(payload));

        assertEquals("v2", instance.get("k2"));
        assertEquals("v3", instance.get("k3"));

        byte[] head = Arrays.copyOf(Files.readAllBytes(segment0), 4);
        assertArrayEquals(new byte[] {'O', 'A', 'S', 'F'}, head);
        assertEquals(Arrays.asList("segment-0", "segment-1"), storeEntryNames(instance.instanceStore()));
        instance.destroy();
    }

    /**
     * Test that a legacy container stream (pre-Fory writeObject format)
     * restores contents exactly and rewrites segment files in ForyV1 framing.
     *
     * @throws Exception if fixture construction or deserialization fails
     */
    @Test
    public void testLegacyContainerStreamMigrates() throws Exception {
        Path store = Files.createTempDirectory("oasis-legacy-hashmap-container");
        String storagePath = store.toAbsolutePath().toString();
        String segment0 = storagePath + File.separator + "segment-0";
        String segment1 = storagePath + File.separator + "segment-1";

        Map<String, String> memory = new HashMap<>();
        memory.put("k0", "v0");
        memory.put("k1", "v1");
        Map<String, String> payload0 = new HashMap<>();
        payload0.put("k2", "v2");
        payload0.put("k3", "v3");
        Map<String, String> payload1 = new HashMap<>();
        payload1.put("k4", "v4");
        payload1.put("k5", "v5");

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(baos)) {
            out.writeInt(2);
            out.writeInt(2);
            out.writeInt(6);
            out.writeUTF(storagePath);
            out.writeObject(memory);
            out.writeObject(legacySegmentContext(new HashMap<String, String>()));
            out.writeObject(new ArrayList<>(Arrays.asList(segment0, segment1)));
            out.writeObject(payload0);
            out.writeObject(payload1);
        }

        SegmentedHashOasisMap<String, String> restored = new SegmentedHashOasisMap<>();
        Method readObject = SegmentedHashOasisMap.class.getDeclaredMethod("readObject", ObjectInputStream.class);
        readObject.setAccessible(true);
        try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(baos.toByteArray()))) {
            readObject.invoke(restored, ois);
        }

        assertEquals(6, restored.size());
        assertEquals("v0", restored.get("k0"));
        assertEquals("v3", restored.get("k3"));
        assertEquals("v5", restored.get("k5"));
        assertSegmentFilesForyFramed(restored.instanceStore());
        restored.destroy();
    }

    /**
     * Test that a corrupt legacy segment file is retained byte-for-byte, no
     * temporary files are left behind, and store contents stay exactly the
     * same after the failed migration attempt.
     *
     * @throws IOException if file IO fails
     */
    @Test
    public void testCorruptLegacySegmentRetainsFileAndLeavesNoTemps() throws IOException {
        Path store = Files.createTempDirectory("oasis-legacy-hashmap-corrupt");
        SegmentedHashOasisMap<String, String> instance = new SegmentedHashOasisMap<>(2, 2, store.toFile());
        instance.put("k0", "v0");
        instance.put("k1", "v1");
        instance.put("k2", "v2");
        instance.put("k3", "v3");
        instance.put("k4", "v4");
        instance.put("k5", "v5");
        instance.put("k6", "v6");
        instance.put("k7", "v7");

        Path segment0 = Path.of(instance.instanceStore(), "segment-0");
        byte[] corrupt = new byte[] {9, 8, 7, 6, 5, 4};
        Files.write(segment0, corrupt);
        List<String> before = storeEntryNames(instance.instanceStore());

        assertThrows(NullPointerException.class, () -> instance.get("k2"));

        assertArrayEquals(corrupt, Files.readAllBytes(segment0));
        assertEquals(before, storeEntryNames(instance.instanceStore()));
        instance.destroy();
    }

}
