package com.droid.snugfile.core.limit

import com.droid.snugfile.core.limit.LimitParse.MinAboveMax
import com.droid.snugfile.core.limit.LimitParse.MissingMax
import com.droid.snugfile.core.limit.LimitParse.NotPositive
import com.droid.snugfile.core.limit.LimitParse.Ok
import com.droid.snugfile.core.limit.SizeUnit.KB
import com.droid.snugfile.core.limit.SizeUnit.MB
import org.junit.Assert.assertEquals
import org.junit.Test

class SizeRangeTest {
    @Test
    fun parsesLimits() {
        assertEquals(Ok(SizeRange(20_480, 50_000)), parseRange("20", "50", KB))
        assertEquals(Ok(SizeRange(0, 200_000)), parseRange("", " 200 ", KB))
        assertEquals(Ok(SizeRange(0, 1_500_000)), parseRange("", "1,5", MB))
        assertEquals(Ok(SizeRange(102_400, 102_400)), parseRange("100", "100", KB))
        assertEquals(Ok(SizeRange(0, 200_000)), parseRange("0", "200", KB))
    }

    @Test
    fun refusesBadLimits() {
        assertEquals(MissingMax, parseRange("10", "", KB))
        for (bad in listOf("0", "-5", "abc", "1e99", "1,000", "NaN", "999999999")) {
            assertEquals(bad, NotPositive, parseRange("", bad, KB))
        }
        assertEquals(NotPositive, parseRange("x", "50", KB))
        assertEquals(MinAboveMax, parseRange("60", "50", KB))
    }

    @Test
    fun containsIsInclusive() {
        val range = SizeRange(10, 20)
        assertEquals(listOf(false, true, true, false), listOf(9L, 10L, 20L, 21L).map { it in range })
    }
}
