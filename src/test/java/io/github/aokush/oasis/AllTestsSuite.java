/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package io.github.aokush.oasis;

import org.junit.platform.suite.api.SelectClasses;
import org.junit.platform.suite.api.Suite;

/**
 *
 * @author AKuseju
 */
@Suite
@SelectClasses({
   SegmentedOasisListTest.class,
   SegmentedOasisMapTest.class
})
public class AllTestsSuite {

}
