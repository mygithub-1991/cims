package com.p4mindset.tutorials.utils

import com.p4mindset.tutorials.api.OfferApi
import org.junit.Assert.assertEquals
import org.junit.Test

class OffersTest {
    private fun o(type: String, v: Double) = OfferApi(1, "x", type, v)

    @Test fun percent() = assertEquals(2400.0, Offers.discount(12000.0, o("percent", 20.0)), 0.001)
    @Test fun flat() = assertEquals(500.0, Offers.discount(12000.0, o("flat", 500.0)), 0.001)
    @Test fun flatNeverExceedsFee() = assertEquals(300.0, Offers.discount(300.0, o("flat", 500.0)), 0.001)
    @Test fun perkAndNoOfferGiveNoDiscount() {
        assertEquals(0.0, Offers.discount(12000.0, o("perk", 0.0)), 0.001)
        assertEquals(0.0, Offers.discount(12000.0, null), 0.001)
    }
}
