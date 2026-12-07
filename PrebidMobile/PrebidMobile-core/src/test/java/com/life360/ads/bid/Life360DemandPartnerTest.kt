package com.life360.ads.bid

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.prebid.mobile.rendering.bidding.data.bid.Bid

class Life360DemandPartnerTest {

    @Test
    fun getDemandPartner_nullBid_returnsNull() {
        assertNull(Life360DemandPartner.getDemandPartner(null))
    }

    @Test
    fun getDemandPartner_arityCrid_returnsArity() {
        assertEquals("arity", Life360DemandPartner.getDemandPartner(bidWithCrid(ARITY_CRID)))
    }

    @Test
    fun getDemandPartner_otherDsp_returnsNull() {
        assertNull(Life360DemandPartner.getDemandPartner(bidWithCrid("555_2179:580781357666894108")))
    }

    @Test
    fun getDemandPartner_managedAd_returnsNull() {
        assertNull(Life360DemandPartner.getDemandPartner(bidWithCrid("0-691935")))
    }

    @Test
    fun getDemandPartner_missingCrid_returnsNull() {
        assertNull(Life360DemandPartner.getDemandPartner(Bid.fromJSONObject(JSONObject().put("id", "b1"))))
    }

    @Test
    fun getBidder_isThePartnerOrNativo() {
        assertEquals("arity", Life360DemandPartner.getBidder(bidWithCrid(ARITY_CRID)))
        assertEquals("nativo", Life360DemandPartner.getBidder(bidWithCrid("0-691935")))
        assertEquals("nativo", Life360DemandPartner.getBidder(null))
    }

    @Test
    fun getDspId_programmaticCrid_returnsPrefixBeforeFirstUnderscore() {
        assertEquals("102078", Life360DemandPartner.getDspId(ARITY_CRID))
        assertEquals("102078", Life360DemandPartner.getDspId("102078_ext_with_underscores"))
    }

    @Test
    fun getDspId_cridWithoutADspId_returnsNull() {
        listOf(null, "", "0-691935", "102078", "_2179", "102078_", "abc_2179", "10a78_2179", " 102078_2179")
            .forEach { crid -> assertNull(crid, Life360DemandPartner.getDspId(crid)) }
    }

    private fun bidWithCrid(crid: String): Bid =
        Bid.fromJSONObject(JSONObject().put("id", "b1").put("price", 1.0).put("crid", crid))

    private companion object {
        const val ARITY_CRID = "102078_2179:580781357666894108"
    }
}
