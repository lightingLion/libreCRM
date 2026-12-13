package com.qiongge.callassistant.domain.calling

import com.qiongge.callassistant.data.local.entity.CustomerEntity
import com.qiongge.callassistant.domain.importing.PhoneRecognition
import java.text.Normalizer

/** A confirmation belongs to one exact destination, not whichever card is visible later. */
internal data class DialTarget(
    val customerId: Long,
    val name: String,
    val phone: String,
    val membershipId: Long?,
) {
    constructor(customer: CustomerEntity, membershipId: Long?) :
        this(customer.id, customer.name, customer.phone, membershipId)

    val nameKey: String
        get() = Normalizer.normalize(name, Normalizer.Form.NFKC).filterNot(Char::isWhitespace).lowercase()

    val phoneKey: String
        get() = PhoneRecognition.comparableDigits(phone)
            ?: Normalizer.normalize(phone, Normalizer.Form.NFKC).filter(Char::isDigit)
}

internal data class DialRequest(val target: DialTarget, val automatic: Boolean) {
    fun isCurrent(current: DialTarget?, next: DialTarget?, autoAllowed: Boolean): Boolean =
        if (automatic) autoAllowed && current != null && target.membershipId != null && target == next
        else target == current
}
