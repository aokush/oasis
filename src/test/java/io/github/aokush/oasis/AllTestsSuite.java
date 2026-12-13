package io.github.aokush.oasis;

import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;

@Suite
@SelectClasses({
    SegmentedOasisListTest.class,
    SegmentedOasisMapTest.class
})
public class AllTestsSuite {

}
