package com.nexora.inventory

import com.nexora.inventory.domain.BillingMath
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class BillingMathTest {
    @Test fun taxExclusiveUsesPaiseAndRoundsHalfUp() {
        val result = BillingMath.taxExclusive(10_001, BigDecimal("18"))
        assertEquals(10_001L, result.first)
        assertEquals(1_800L, result.second)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeAmount() { BillingMath.taxExclusive(-1, BigDecimal("5")) }
}
