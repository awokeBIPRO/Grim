package com.sevenmovies.app.data

import android.net.Uri
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream

/**
 * Strict ad, tracker, popunder, and redirect blocker for Grim's embedded player WebView.
 * Ensures zero ads, zero analytics beacons, and zero popup redirects.
 */
object AdBlocker {
    private val blockedHostFragments = listOf(
        "ginneykumhar.com",
        "doubleclick.net",
        "googlesyndication.com",
        "googletagmanager.com",
        "google-analytics.com",
        "googleadservices.com",
        "adservice.google",
        "pagead2.",
        "adsterra",
        "highperformanceformat",
        "profitablegate",
        "effectivegate",
        "popads.net",
        "popcash.net",
        "propellerads",
        "monetag",
        "exoclick",
        "exosrv",
        "realsrv",
        "magsrv",
        "juicyads",
        "tsyndicate",
        "histats.com",
        "acscdn.com",
        "onclkds.com",
        "onclickperformance",
        "hilltopads",
        "clickadu",
        "adcash",
        "trafficjunky",
        "trafficstars",
        "adnxs.com",
        "criteo.com",
        "taboola.com",
        "outbrain.com",
        "mgid.com",
        "revcontent.com",
        "clarity.ms",
        "hotjar.com",
        "facebook.net",
        "mc.yandex",
        "adskeeper",
        "a-ads.com",
        "bidvertiser",
        "ero-advertising",
        "plugrush",
        "admaven",
        "ad-maven",
        "pushengage",
        "onesignal",
        "chaturbate",
        "stripchat",
        "bongacams",
        "1xbet",
        "bet365",
        "doiliesvectors.cyou"
    )

    private val blockedPathFragments = listOf(
        "/cdn-cgi/scripts/",
        "/api/analytics/",
        "/api/rt",
        "/pagead/",
        "/popunder",
        "/vast.xml",
        "/vpaid",
        "adblock",
        "gtag/js"
    )

    fun isBlockedUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val lower = url.lowercase()
        val host = try {
            Uri.parse(lower).host.orEmpty()
        } catch (_: Exception) {
            ""
        }
        if (blockedHostFragments.any { frag -> host.contains(frag) }) return true
        if (blockedPathFragments.any { frag -> lower.contains(frag) }) return true
        return false
    }

    fun isAllowedNavigationHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val h = host.lowercase()
        return h == "embed.vidrift.net" ||
            h.endsWith(".vidrift.net") ||
            h == "embed.vidrift.in" ||
            h == "7movies.mn" ||
            h.endsWith(".7movies.mn") ||
            h == "grim.app" ||
            h.endsWith(".youtube.com") ||
            h.endsWith(".youtube-nocookie.com")
    }

    fun emptyResponse(): WebResourceResponse = WebResourceResponse(
        "text/plain",
        "utf-8",
        204,
        "No Content",
        mapOf("Cache-Control" to "no-store"),
        ByteArrayInputStream(ByteArray(0))
    )
}
