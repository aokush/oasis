package io.github.aokush.oasis;

import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;

@Suite
@SelectClasses({
    SegmentedOasisListTest.class,
    SegmentedHashOasisMapTest.class,
    SegmentedOasisMapImplTest.class
})
public class AllTestsSuite {

}
