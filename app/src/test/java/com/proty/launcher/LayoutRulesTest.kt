package com.proty.launcher

import org.junit.Assert.*
import org.junit.Test

class LayoutRulesTest {
    @Test fun automaticAppsPreserveOrderAndAddNew() {
        assertEquals(listOf("b", "a", "c"), LayoutRules.reconcile(listOf("b", "gone", "a"), listOf("a", "b", "c")))
    }
    @Test fun dragReordersAndNeverDuplicates() {
        assertEquals(listOf("b", "c", "a"), LayoutRules.move(listOf("a", "b", "c"), "a", "c"))
    }
    @Test fun recentsAreUniqueAndMostRecentFirst() {
        assertEquals(listOf("a", "b"), LayoutRules.recent(listOf("b", "a"), "a"))
    }
    @Test fun gridRespectsSmallScreens() {
        assertEquals(3, LayoutRules.columns(320, 0))
        assertEquals(5, LayoutRules.columns(400, 10))
        assertEquals(8, LayoutRules.columns(1000, 0))
    }
}
