package com.nexora.inventory.domain

import java.math.BigDecimal
import java.math.RoundingMode

/** Pure calculation helper; use paise and exact decimal arithmetic for monetary calculations. */
object BillingMath {
    fun taxExclusive(grossPaise: Long, gstPercent: BigDecimal): Pair<Long, Long> {
        require(grossPaise >= 0)
        require(gstPercent >= BigDecimal.ZERO && gstPercent <= BigDecimal("100"))
        val tax = BigDecimal.valueOf(grossPaise).multiply(gstPercent)
            .divide(BigDecimal("100"), 0, RoundingMode.HALF_UP).longValueExact()
        return grossPaise to tax
    }
}
