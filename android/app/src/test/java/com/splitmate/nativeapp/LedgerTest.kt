package com.splitmate.nativeapp
import org.junit.Assert.*
import org.junit.Test

class LedgerTest {
 @Test fun equalRounding(){assertEquals(mapOf("a" to 34L,"b" to 33L,"c" to 33L),allocate(100,listOf("a","b","c"),SplitMode.Equal,emptyMap()))}
 @Test fun exact(){assertEquals(mapOf("a" to 100L,"b" to 200L),allocate(300,listOf("a","b"),SplitMode.Exact,mapOf("a" to "1","b" to "2")))}
 @Test fun percent(){assertEquals(10001L,allocate(10001,listOf("a","b","c"),SplitMode.Percent,mapOf("a" to "33.33","b" to "33.33","c" to "33.34")).values.sum())}
 @Test fun shares(){assertEquals(mapOf("a" to 2500L,"b" to 7500L),allocate(10000,listOf("a","b"),SplitMode.Shares,mapOf("a" to "1","b" to "3")))}
 @Test fun adjustments(){assertEquals(mapOf("a" to 6001L,"b" to 4000L),allocate(10001,listOf("a","b"),SplitMode.Adjustment,mapOf("a" to "20")))}
 @Test fun debtDirection(){assertEquals(listOf(Transfer("a","b",5000)),match(mapOf("a" to -5000L,"b" to 5000L)))}
 @Test(expected=IllegalArgumentException::class) fun rejectBadPercentage(){allocate(300,listOf("a","b"),SplitMode.Percent,mapOf("a" to "40","b" to "40"))}
}
