package com.life360.ads.bid

import org.json.JSONObject
import org.prebid.mobile.rendering.bidding.data.bid.Bid

object Life360BidExt {
    private const val EXT_KEY = "ext"
    private const val NATIVO_KEY = "nativo"
    private const val OWNED_OPERATED_KEY = "oo"
    private const val AD_TYPE_KEY = "nativoAdType"
    private const val CRID_DSP_SEPARATOR = '_'

    // Interim: the exchange has no partner field yet, so demand partners are recognised by the DSP
    // that served the bid. Remove once the Ad Server sends the bidder itself (MOB-88801).
    private val DSP_PARTNERS = mapOf(
        "102078" to "arity", // Arity prod
    )

    @JvmStatic
    fun isOwnedOperated(bid: Bid?): Boolean {
        if (bid == null) {
            return false
        }
        val json = bid.jsonString ?: return false
        return try {
            val root = JSONObject(json)
            val ext = root.optJSONObject(EXT_KEY) ?: return false
            val nativo = ext.optJSONObject(NATIVO_KEY) ?: return false
            when (val raw = nativo.opt(OWNED_OPERATED_KEY)) {
                is Boolean -> raw
                is Number -> raw.toInt() != 0
                else -> false
            }
        } catch (_: Exception) {
            false
        }
    }
    
    @JvmStatic
    fun getLife360AdType(bid: Bid?): Life360AdType? {
        if (bid == null) {
            return null
        }
        val json = bid.jsonString ?: return null
        return try {
            val root = JSONObject(json)
            val ext = root.optJSONObject(EXT_KEY) ?: return null
            val nativo = ext.optJSONObject(NATIVO_KEY) ?: return null
            when (val raw = nativo.opt(AD_TYPE_KEY)) {
                is Number -> Life360AdType.fromInt(raw.toInt())
                else -> return null
            }
        } catch (_: Exception) {
            null
        }
    }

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
