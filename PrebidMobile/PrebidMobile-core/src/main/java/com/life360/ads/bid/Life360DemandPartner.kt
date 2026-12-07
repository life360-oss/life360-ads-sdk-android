package com.life360.ads.bid

import org.prebid.mobile.rendering.bidding.data.bid.Bid

/**
 * Decides which Prebid bidder a Life360 exchange bid is reported as.
 *
 * Interim: the exchange has no partner field yet, so demand partners are recognised by the DSP that
 * served the bid. Remove once the Ad Server sends the bidder itself (MOB-88801).
 */
object Life360DemandPartner {

    /** The bidder reported for exchange demand that isn't from a known partner. */
    const val DEFAULT_BIDDER = "nativo"

    private const val CRID_DSP_SEPARATOR = '_'

    private val DSP_PARTNERS = mapOf(
        "102078" to "arity", // Arity prod
    )

    /** The bidder to report for [bid]: its demand partner, or [DEFAULT_BIDDER]. */
    @JvmStatic
    fun getBidder(bid: Bid?): String = getDemandPartner(bid) ?: DEFAULT_BIDDER

    /**
     * Returns the demand partner that served this bid (for example `"arity"`), or null for any other
     * demand. The partner is looked up from the DSP ID in the bid's `crid`; see [getDspId].
     */
    @JvmStatic
    fun getDemandPartner(bid: Bid?): String? = getDspId(bid?.crid)?.let(DSP_PARTNERS::get)

    /**
     * Returns the DSP ID from an exchange `crid`, or null when it has none.
     *
     * Programmatic demand uses `{dspId}_{externalCreativeId}`, so the ID is the all-digit part before
     * the first `_`. Managed ads use `0-{adId}` and carry no DSP ID.
     */
    @JvmStatic
    fun getDspId(crid: String?): String? {
        if (crid == null) return null
        val separator = crid.indexOf(CRID_DSP_SEPARATOR)
        if (separator <= 0 || separator == crid.lastIndex) return null
        return crid.substring(0, separator).takeIf { prefix -> prefix.all { it in '0'..'9' } }
    }
}
