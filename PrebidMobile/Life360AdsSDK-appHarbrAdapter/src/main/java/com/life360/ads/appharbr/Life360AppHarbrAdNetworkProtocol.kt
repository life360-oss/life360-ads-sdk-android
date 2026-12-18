package com.life360.ads.appharbr

import android.view.ViewGroup
import com.appharbr.adapter.life360.AppHarbrLife360Adapter
import com.appharbr.sdk.adapter.AdQualityAdNetworkProperties
import com.appharbr.sdk.adapter.AdQualityAdNetworkProtocol
import com.appharbr.sdk.engine.AdSdk
import com.appharbr.sdk.engine.adformat.AdDataType
import com.appharbr.sdk.engine.adformat.AdFormat
import com.life360.ads.Life360Ads
import com.life360.ads.bid.AdServerType
import org.prebid.mobile.LogUtil
import org.prebid.mobile.PrebidNativeAd
import org.prebid.mobile.api.rendering.BannerView
import org.prebid.mobile.api.rendering.WebViewProvider

/**
 * Describes Life360 demand to AppHarbr so it can scan what the SDK renders. Register it from your app,
 * before `AppHarbr.initialize` and before the first ad loads:
 *
 * ```
 * Life360AppHarbrAdNetworkProtocol.initAdQualityService()
 * ```
 */
object Life360AppHarbrAdNetworkProtocol : AdQualityAdNetworkProtocol {

    private val TAG = "Life360AppHarbr"
    private const val BYPASS_KEY = "bypass" // unused atm

    override val adNetworkVersion: String = Life360Ads.version

    /**
     * Registers this protocol with AppHarbr as the Life360 custom ad network.
     *
     * @return whether AppHarbr accepted the registration.
     */
    @JvmStatic
    fun initAdQualityService(): Boolean = try {
        AppHarbrLife360Adapter.initAdQualityService(this)
    } catch (throwable: Throwable) {
        LogUtil.error(
            TAG,
            "Could not register Life360 ad quality with AppHarbr; is AH-Life360-Adapter-*.aar on the " +
                    "classpath? $throwable"
        )
        false
    }

    override fun adNetworkAdapterName(adFormat: AdFormat): String = "Life360AdsSDK-appHarbrAdapter"

    override fun getWinningBid(
        mediationAdUnitId: String,
        adFormat: AdFormat,
        mediationObject: Any,
    ): AdQualityAdNetworkProperties {
        try {
            if (mediationObject is PrebidNativeAd) {
                return nativeWinningBid(mediationAdUnitId, adFormat, mediationObject)
            }
            val bannerView = mediationObject as? BannerView
            if (bannerView == null) {
                LogUtil.warning(
                    TAG,
                    "Ad-quality scan requested for something other than a BannerView " +
                            "($mediationObject); reporting an empty bid to AppHarbr"
                )
            }
            val bidResponse = bannerView?.bidResponse

            /**
             * Created [WebViewProvider] specifically for AppHarbr as a way to get direct access
             * to the web view before it is injected into view
             */
            val webViewProvider = (bannerView as? ViewGroup)?.getChildAt(0) as? WebViewProvider
            if (webViewProvider == null) {
                LogUtil.debug(TAG, "Unable to find WebViewProvider from BannerView")
            }

            val adNetworkWinner = when (bannerView?.adServerWinner) {
                AdServerType.GAM -> AdSdk.GAM
                AdServerType.PREBID -> AdSdk.PREBID
                AdServerType.LIFE360 -> AdSdk.PREBID_LIFE360
                null -> AdSdk.PREBID_LIFE360
            }

            return AdQualityAdNetworkProperties(
                mediationAdUnitId,
                adFormat,
                adNetworkWinner,
                bidResponse?.adUnitConfiguration?.configId.orEmpty(),
                AdDataType.JSON, // the winning bid is handed over as its JSON representation
                bidResponse?.winningBidJson.orEmpty(),
                bidResponse?.winningBid?.crid.orEmpty(),
                webViewProvider?.renderedWebView
            )
        } catch (throwable: Throwable) {
            LogUtil.error(TAG, "Failed to get winning bid: $throwable")
            return AdQualityAdNetworkProperties(
                mediationAdUnitId = mediationAdUnitId,
                adFormat = adFormat,
                adNetwork = AdSdk.CUSTOM,
                adNetworkUnitId = "",
                contentType = AdDataType.UNKNOWN,
                content = "",
                creativeId = ""
            )
        }
    }

    /**
     * A native ad reports the bid it was built from. It has no WebView, and only Life360 Ads SDK demand
     * reaches a [PrebidNativeAd], so the network is always [AdSdk.PREBID_LIFE360]. The values live on
     * the ad itself, so repeated calls for the same ad return the same bid.
     */
    private fun nativeWinningBid(
        mediationAdUnitId: String,
        adFormat: AdFormat,
        nativeAd: PrebidNativeAd,
    ): AdQualityAdNetworkProperties {
        LogUtil.debug(
            TAG,
            "AppHarbr asked for the winning bid of native ad unit $mediationAdUnitId (crid=${nativeAd.creativeId})"
        )
        val bidJson = nativeAd.winningBidJson
        if (bidJson.isNullOrEmpty()) {
            LogUtil.warning(TAG, "Native ad has no winning bid to report to AppHarbr")
        }
        return AdQualityAdNetworkProperties(
            mediationAdUnitId,
            adFormat,
            AdSdk.PREBID_LIFE360,
            nativeAd.configId.orEmpty(),
            AdDataType.JSON,
            bidJson.orEmpty(),
            nativeAd.creativeId.orEmpty(),
        )
    }

    override fun onAdBlockedCleanCache(
        mediationAdUnitId: String,
        adFormat: AdFormat,
        mediationObject: Any,
        adNetworkUnitId: String,
        creativeId: String,
    ) {
        // Nothing to release: the SDK caches no creative of its own, and the WebView the bid rendered
        // into is torn down with the ad view it belongs to.
        LogUtil.debug(TAG, "AppHarbr blocked creative $creativeId on ad unit $adNetworkUnitId")
    }
}
