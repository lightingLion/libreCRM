package com.qiongge.callassistant.domain.calling

import org.junit.Assert.*
import org.junit.Test

class DialTargetTest {
    private val first = DialTarget(1, "张　三", "+86 138-0013-8000", 11)
    private val second = DialTarget(2, " 张三 ", "１３９００１３９０００", 12)

    @Test fun comparesNormalizedNamesAndPhones() {
        assertEquals(first.nameKey, second.nameKey)
        assertNotEquals(first.phoneKey, second.phoneKey)
        assertEquals("13900139000", second.phoneKey)
        assertEquals(first.phoneKey, second.copy(phone = "008613800138000").phoneKey)
        assertEquals("01012345678", first.copy(phone = "(010) 1234-5678").phoneKey)
        assertNotEquals(first.nameKey, second.copy(name = "张四").nameKey)
    }

    @Test fun countdownConfirmationCannotFollowAChangedCard() {
        val request = DialRequest(second, automatic = true)
        assertTrue(request.isCurrent(first, second, true))
        assertFalse(request.isCurrent(first, second, false))
        assertFalse(request.isCurrent(first, null, true))
        assertFalse(request.isCurrent(first, second.copy(phone = "13700000000"), true))
        assertFalse(request.isCurrent(first, second.copy(membershipId = 13), true))
    }

    @Test fun manualDialOnlyAppliesToTheCurrentCustomer() {
        val request = DialRequest(first, automatic = false)
        assertTrue(request.isCurrent(first, second, false))
        assertFalse(request.isCurrent(second, first, true))
        assertFalse(request.isCurrent(first.copy(customerId = 3), null, true))
    }
}
