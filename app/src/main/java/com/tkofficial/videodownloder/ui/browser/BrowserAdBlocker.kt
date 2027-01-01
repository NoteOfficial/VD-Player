package com.tkofficial.videodownloder.ui.browser

import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.net.URI
import java.util.Locale

/**
 * Multi-layer ad, tracker, analytics, telemetry, and popup blocker for the built-in Browser.
 * Covers major ad networks, analytics/error trackers, social pixels, OEM telemetry,
 * URL path/script patterns, cosmetic CSS hiding, and rogue window.open popup suppression.
 */
object BrowserAdBlocker {

    /** 1x1 transparent GIF (42 bytes) — avoids java.util.Base64 (API 26+) so minSdk 24 passes Lint cleanly. */
    private val ONE_BY_ONE_GIF: ByteArray = byteArrayOf(
        0x47, 0x49, 0x46, 0x38, 0x39, 0x61, 0x01, 0x00, 0x01, 0x00,
        0x80.toByte(), 0x00, 0x00, 0x00, 0x00, 0x00, 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(),
        0x21, 0xF9.toByte(), 0x04, 0x01, 0x00, 0x00, 0x00, 0x00, 0x2C,
        0x00, 0x00, 0x00, 0x00, 0x01, 0x00, 0x01, 0x00, 0x00, 0x02,
        0x01, 0x44, 0x00, 0x3B
    )

    private val EMPTY_BYTES = ByteArray(0)
    private val EMPTY_JS = "/* blocked by VD Shield */".toByteArray(Charsets.UTF_8)
    private val EMPTY_CSS = "/* blocked by VD Shield */".toByteArray(Charsets.UTF_8)
    private val EMPTY_JSON = "{}".toByteArray(Charsets.UTF_8)

    /** Safe allowlist so normal media playback & core browsing are never broken. */
    private val SAFE_HOST_ALLOWLIST = setOf(
        "googlevideo.com",
        "ytimg.com",
        "ggpht.com",
        "googleusercontent.com",
        "gstatic.com",
        "duckduckgo.com",
        "wikipedia.org",
        "wikimedia.org",
        "tiktokcdn.com",
        "tiktokcdn-us.com",
        "muscdn.com",
        "ibyteimg.com",
        "fbcdn.net",
        "cdninstagram.com",
        "github.com",
        "githubusercontent.com",
        "adblock.turtlecute.org"
    )

    /** Comprehensive host suffix blocklist across ads, analytics, telemetry, social, error & OEM trackers. */
    val BLOCKED_HOST_SUFFIXES: Set<String> = hashSetOf(
        // Google Ads, DoubleClick, AdSense, GTM, Analytics
        "doubleclick.net",
        "ad.doubleclick.net",
        "stats.g.doubleclick.net",
        "googlesyndication.com",
        "pagead2.googlesyndication.com",
        "tpc.googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "adservice.google.co.in",
        "adservice.google.co.uk",
        "adservice.google.com.bd",
        "fundingchoicesmessages.google.com",
        "google-analytics.com",
        "ssl.google-analytics.com",
        "www.google-analytics.com",
        "analytics.google.com",
        "region1.google-analytics.com",
        "region1.analytics.google.com",
        "googletagmanager.com",
        "googletagservices.com",
        "2mdn.net",
        "imasdk.googleapis.com",
        "ads.youtube.com",
        "s.youtube.com",
        "ad.youtube.com",
        "youtube.com/pagead",
        "m.youtube.com/pagead",
        "crashlytics.com",
        "app-measurement.com",
        "firebaselogging-pa.googleapis.com",
        "firebase-settings.crashlytics.com",

        // Major Ad Networks & SSP/DSP Exchanges
        "amazon-adsystem.com",
        "aax.amazon-adsystem.com",
        "c.amazon-adsystem.com",
        "s.amazon-adsystem.com",
        "adnxs.com",
        "ib.adnxs.com",
        "secure.adnxs.com",
        "criteo.com",
        "criteo.net",
        "static.criteo.net",
        "gum.criteo.com",
        "taboola.com",
        "cdn.taboola.com",
        "trc.taboola.com",
        "outbrain.com",
        "widgets.outbrain.com",
        "log.outbrain.com",
        "mgid.com",
        "servicer.mgid.com",
        "jsc.mgid.com",
        "pubmatic.com",
        "ads.pubmatic.com",
        "rubiconproject.com",
        "fastlane.rubiconproject.com",
        "openx.net",
        "casalemedia.com",
        "indexexchange.com",
        "smartadserver.com",
        "triplelift.com",
        "sharethrough.com",
        "yieldmo.com",
        "media.net",
        "contextual.media.net",
        "revcontent.com",
        "trends.revcontent.com",
        "adroll.com",
        "d.adroll.com",
        "teads.tv",
        "a.teads.tv",
        "moatads.com",
        "z.moatads.com",
        "bidswitch.net",
        "sovrn.com",
        "lijit.com",
        "spotxchange.com",
        "stickyadstv.com",
        "nativo.com",
        "connatix.com",
        "advertising.com",
        "adform.net",
        "track.adform.net",
        "adsrvr.org",
        "match.adsrvr.org",
        "rlcdn.com",
        "tapad.com",
        "bluekai.com",
        "demdex.net",
        "krxd.net",
        "lotame.com",
        "crwdcntrl.net",
        "liveramp.com",
        "exelator.com",
        "mathtag.com",
        "turn.com",
        "agkn.com",
        "adtech.de",
        "adtechus.com",
        "adtechjp.com",
        "zedo.com",
        "undertone.com",
        "tribalfusion.com",
        "exponential.com",
        "quantserve.com",
        "quantcount.com",
        "scorecardresearch.com",
        "imrworldwide.com",
        "comscore.com",
        "nielsen.com",
        "eyeota.net",
        "narrative.io",
        "id5-sync.com",
        "liadm.com",
        "33across.com",
        "adkernel.com",
        "kargo.com",
        "infolinks.com",
        "buysellads.com",
        "carbonads.com",
        "carbonads.net",
        "ethicalads.io",
        "serves.ad",
        "adsafeprotected.com",
        "doubleverify.com",
        "integralads.com",
        "iasds01.com",

        // Popups, Popunders, Push & Adult/Aggressive Ads
        "popads.net",
        "popcash.net",
        "propellerads.com",
        "propellerclick.com",
        "pushwhy.com",
        "exoclick.com",
        "exosrv.com",
        "syndication.exoclick.com",
        "trafficjunky.net",
        "trafficjunky.com",
        "juicyads.com",
        "adsterra.com",
        "highperformanceformat.com",
        "profitabledisplaynetwork.com",
        "topcreativeformat.com",
        "effectivegatecpm.com",
        "clickadu.com",
        "hilltopads.net",
        "hilltopads.com",
        "galaksion.com",
        "revenuehits.com",
        "yllix.com",
        "bidvertiser.com",
        "adcash.com",
        "onclkds.com",
        "onclickads.net",
        "onclickalgo.com",
        "adf.ly",
        "sh.st",
        "ouo.io",
        "bitmedia.io",
        "a-ads.com",
        "coinzilla.com",

        // Mobile Ad SDKs & Attribution
        "unityads.unity3d.com",
        "webview.unityads.unity3d.com",
        "adserver.unityads.unity3d.com",
        "config.unityads.unity3d.com",
        "applovin.com",
        "rt.applovin.com",
        "prod-a.applovin.com",
        "d.applovin.com",
        "applvn.com",
        "vungle.com",
        "ads.api.vungle.com",
        "inmobi.com",
        "ads.inmobi.com",
        "ironsrc.com",
        "supersonicads.com",
        "chartboost.com",
        "adcolony.com",
        "smaato.net",
        "fyber.com",
        "inner-active.mobi",
        "tapjoy.com",
        "startappservice.com",
        "mopub.com",
        "flurry.com",
        "adjust.com",
        "app.adjust.com",
        "appsflyer.com",
        "t.appsflyer.com",
        "branch.io",
        "api2.branch.io",
        "singular.net",
        "kochava.com",
        "tenjin.io",
        "pangle.io",
        "pangleglobal.com",
        "ad.pangleglobal.com",
        "biddingx.com",

        // Analytics, Heatmaps, Session Replay & Marketing
        "hotjar.com",
        "static.hotjar.com",
        "vars.hotjar.com",
        "script.hotjar.com",
        "mixpanel.com",
        "api.mixpanel.com",
        "api-js.mixpanel.com",
        "cdn.mxpnl.com",
        "amplitude.com",
        "api.amplitude.com",
        "api2.amplitude.com",
        "cdn.amplitude.com",
        "segment.com",
        "segment.io",
        "cdn.segment.com",
        "api.segment.io",
        "heap.io",
        "heapanalytics.com",
        "fullstory.com",
        "rs.fullstory.com",
        "logrocket.com",
        "cdn.lr-in.com",
        "clarity.ms",
        "www.clarity.ms",
        "mouseflow.com",
        "cdn.mouseflow.com",
        "luckyorange.com",
        "crazyegg.com",
        "inspectlet.com",
        "statcounter.com",
        "histats.com",
        "chartbeat.com",
        "chartbeat.net",
        "static.chartbeat.com",
        "parsely.com",
        "pingdom.net",
        "freshpaint.io",
        "tealiumiq.com",
        "tiqcdn.com",
        "mparticle.com",
        "braze.com",
        "appboy.com",
        "clevertap.com",
        "moengage.com",
        "onesignal.com",
        "optimizely.com",
        "vwo.com",
        "abtasty.com",
        "kissmetrics.com",
        "omtrdc.net",
        "2o7.net",
        "adobe.com/b/ss",
        "adobedtm.com",
        "assets.adobedtm.com",
        "demdex.net",
        "everesttech.net",
        "marketo.net",
        "munchkin.marketo.net",
        "hs-analytics.net",
        "hs-scripts.com",
        "hsadspixel.net",
        "hubspot.com/hs-fs",
        "intercom.io",
        "widget.intercom.io",
        "drift.com",
        "js.driftt.com",
        "pardot.com",
        "pi.pardot.com",
        "plausible.io",
        "matomo.cloud",
        "clicky.com",
        "static.getclicky.com",

        // Error Trackers & APM Telemetry
        "sentry.io",
        "ingest.sentry.io",
        "browser.sentry-cdn.com",
        "js.sentry-cdn.com",
        "bugsnag.com",
        "notify.bugsnag.com",
        "sessions.bugsnag.com",
        "rollbar.com",
        "raygun.com",
        "trackjs.com",
        "newrelic.com",
        "js-agent.newrelic.com",
        "bam.nr-data.net",
        "bam-cell.nr-data.net",
        "datadoghq.com",
        "browser-intake-datadoghq.com",
        "datadoghq-browser-agent.com",
        "dynatrace.com",
        "ruxit.com",
        "honeybadger.io",
        "airbrake.io",

        // Social Trackers & Ad Pixels
        "connect.facebook.net",
        "an.facebook.com",
        "pixel.facebook.com",
        "graph.instagram.com/logging_client_events",
        "analytics.tiktok.com",
        "business-api.tiktok.com",
        "log-va.tiktokv.com",
        "log.tiktokv.com",
        "mon.byteoversea.com",
        "mcs-va.tiktokv.com",
        "ads-api.twitter.com",
        "analytics.twitter.com",
        "static.ads-twitter.com",
        "ads-twitter.com",
        "px.ads.linkedin.com",
        "snap.licdn.com",
        "analytics.pointdrive.linkedin.com",
        "ct.pinterest.com",
        "analytics.pinterest.com",
        "log.pinterest.com",
        "tr.snapchat.com",
        "sc-static.net",
        "alb.reddit.com",
        "events.redditmedia.com",
        "pixel.redditmedia.com",
        "pixel.quora.com",
        "a.quora.com",

        // Regional: Yahoo, Yandex, Baidu, Mail.ru
        "ads.yahoo.com",
        "analytics.yahoo.com",
        "gemini.yahoo.com",
        "log.fc.yahoo.com",
        "udc.yahoo.com",
        "yandex.ru/metrika",
        "mc.yandex.ru",
        "an.yandex.ru",
        "yastatic.net/s3/metrika",
        "adfstat.yandex.ru",
        "bs.yandex.ru",
        "hm.baidu.com",
        "pos.baidu.com",
        "cpro.baidu.com",
        "dup.baidustatic.com",
        "eclick.baidu.com",
        "top-fwz1.mail.ru",
        "counter.yadro.ru",

        // OEM & OS Telemetry Trackers (often tested on adblock.turtlecute.org!)
        "tracking.miui.com",
        "data.mistat.xiaomi.com",
        "data.mistat.india.xiaomi.com",
        "data.mistat.rus.xiaomi.com",
        "sdkconfig.ad.xiaomi.com",
        "sdkconfig.ad.intl.xiaomi.com",
        "globalapi.ad.xiaomi.com",
        "api.ad.xiaomi.com",
        "metrics.data.hicloud.com",
        "metrics2.data.hicloud.com",
        "logservice.hicloud.com",
        "logservice1.hicloud.com",
        "logbak.hicloud.com",
        "grs.hicloud.com",
        "adx-dra.op.hicloud.com",
        "samsungads.com",
        "gpm.samsungqbe.com",
        "metrics.samsungcloudsolution.com",
        "nmetrics.samsung.com",
        "smetrics.samsung.com",
        "samsung-com.112.2o7.net",
        "adsfs.oppomobile.com",
        "ck.ads.oppomobile.com",
        "data.ads.oppomobile.com",
        "api.installer.xiaomi.com",
        "iadsdk.apple.com",
        "metrics.icloud.com",
        "api-adservices.apple.com",
        "books-analytics-events.apple.com",
        "notes-analytics-events.apple.com",
        "stocks-analytics-events.apple.com",
        "weather-analytics-events.apple.com",
        "bat.bing.com",
        "c.bing.com",
        "events.data.microsoft.com",
        "telemetry.microsoft.com",
        "vortex.data.microsoft.com",
        "settings-win.data.microsoft.com",
        "watson.telemetry.microsoft.com",
        "browser.events.data.msn.com",
        "ads.msn.com",
        "log.fc.yahoo.com",
        "ck.jp.ap.valuecommerce.com",
        "pixel.advertising.com",
        "ad.mail.ru",
        "radar.cedexis.com",
        "telemetry.mozilla.org",
        "incoming.telemetry.mozilla.org",
        "tracking.rus.miui.com",
        "tracking.intl.miui.com",
        "bdapi-ads.realmemobile.com",
        "bdapi-in-ads.realmemobile.com",
        "iot-eu-logser.realme.com",
        "iot-logser.realme.com",
        "open.oneplus.net",
        "click.oneplus.cn",
        "ads.oppomobile.com",
        "adx.ads.oppomobile.com",
        "ad.xiaomi.com",
        "admob.xiaomi.com",
        "api.ad.intl.xiaomi.com",
        "metrics.mzstatic.com",
        "analytics-api.samsunghealthcn.com",
        "samsungcloudsolution.net",
        "ad.lgappstv.com",
        "rdx2.lgtvsdp.com",
        "ibis.lgappstv.com",
        "smartclip.com",
        "smartclip.net",
        "yumenetworks.com",
        "innovid.com",
        "tremorhub.com",
        "adtago.s3.amazonaws.com",
        "analyticsengine.s3.amazonaws.com",
        "analytics.s3.amazonaws.com",
        "advice-ads.s3.amazonaws.com",
        "advertising-api-eu.amazon.com",
        "fls-na.amazon.com",
        "mads.amazon-com.com",
        "afs.googlesyndication.com",
        "mediavisor.doubleclick.net",
        "adclick.g.doubleclick.net",
        "ads-api.tiktok.com",
        "analytics-sg.tiktok.com",
        "ads.tiktok.com",
        "log-ingestion.tiktokv.com",
        "log-ingestion-sg.tiktokv.com",
        "log.sgsnssdk.com",
        "log.byteoversea.com",
        "open.byteoversea.com",
        "ext.vk.com",
        "r.mradx.net",
        "banners.adfox.ru",
        "ads.yap.yahoo.com",
        "udcm.yahoo.com",
        "analytics.query.yahoo.com",
        "partnerads.ysm.yahoo.com",
        "geo.yahoo.com",
        "ads.linkedin.com",
        "ads.pinterest.com",
        "business.facebook.com",
        "events.reddit.com",
        "ads.reddit.com",
        "rereddit.com",
        "hotjar.io",
        "insights.hotjar.com",
        "identify.hotjar.com",
        "surveys.hotjar.com",
        "events.hotjar.io",
        "freshmarketer.com",
        "claritybt.freshmarketer.com",
        "fwtracks.freshmarketer.com",
        "api.luckyorange.com",
        "cs.luckyorange.net",
        "settings.luckyorange.net",
        "realtime.luckyorange.com",
        "o2.mouseflow.com",
        "gtm.mouseflow.com",
        "tools.mouseflow.com",
        "cdn-test.mouseflow.com",
        "api.bugsnag.com",
        "app.bugsnag.com",
        "sentry-cdn.com",
        "monetag.com",
        "evadav.com",
        "richpush.co",
        "richads.com",
        "pushground.com",
        "pushame.com",
        "notix.co",
        "plugrush.com",
        "ad-maven.com",
        "admaven.com",
        "clksite.com",
        "clkrev.com",
        "redirectvoluum.com",
        "doublepimp.com",
        "realsrv.com",
        "syndication.realsrv.com",
        "magsrv.com",
        "oclasrv.com",
        "go.oclasrv.com",
        "traffichaus.com",
        "trafficstars.com",
        "tsyndicate.com",
        "ero-advertising.com",
        "adxpansion.com",
        "adxxx.com",
        "adbrite.com",
        "admob.com",
        "coinhive.com",
        "coin-hive.com",
        "jsecoin.com",
        "cryptoloot.pro",
        "webminepool.com",
        "authedmine.com"
    )

    /** Generic ad/tracker subdomain prefixes (e.g., ads.example.com, metrics.example.com). */
    private val TRACKER_SUBDOMAIN_PREFIXES = listOf(
        "ads.", "ad.", "adserver.", "adservice.", "adtrack.", "adsystem.",
        "pagead.", "pagead2.", "analytics.", "telemetry.", "metrics.",
        "pixel.", "pixels.", "tracker.", "tracking.", "track.",
        "beacon.", "beacons.", "log.", "logs.", "events.", "collect.",
        "stats.", "stat.", "count.", "counter.", "smetrics.", "nmetrics.",
        "adx.", "ssp.", "dsp.", "rtb.", "prebid."
    )

    /** Specific URL path / filename substrings strongly indicating ads, analytics, or telemetry. */
    private val BLOCKED_URL_PATTERNS = listOf(
        "/pagead/",
        "/pagead?",
        "/adserver/",
        "/adserver.",
        "/ad_status.",
        "/adsbygoogle.js",
        "/adsbygoogle",
        "/ads/banner",
        "/ads/display",
        "/ads/native",
        "/ad-banner",
        "/ad_banner",
        "/adslot",
        "/ad_slot",
        "/adunit",
        "/popunder",
        "/pop-under",
        "/pop_under",
        "/gtag/js",
        "/gtm.js",
        "/fbevents.js",
        "/analytics.js",
        "/ga.js",
        "/gpt.js",
        "/pubads_impl",
        "/prebid.js",
        "/prebid/",
        "/pixel.gif",
        "/pixel.png",
        "/pixel.js",
        "/tr?",
        "/collect?v=",
        "/telemetry/",
        "/metrics/",
        "/log_event",
        "/events/track",
        "/track.js",
        "/tracker.js",
        "/tracking.js",
        "/beacon.js",
        "/beacon?",
        "/sentry-cdn",
        "/hotjar",
        "/mixpanel",
        "/clarity.js",
        "/matomo.js",
        "/piwik.js",
        "/statcounter",
        "/criteo",
        "/taboola",
        "/outbrain",
        "/mgid",
        "/googlesyndication",
        "/doubleclick",
        "/googleadservices",
        "/amazon-adsystem",
        "/scorecardresearch",
        "/quantserve",
        "/comscore",
        "/banner_ad",
        "/sponsor_ad",
        "/affiliate_ad",
        "/advert.js",
        "/adverts/",
        "/advertisement",
        "/ads.js",
        "/ad.js",
        "/adv.js",
        "/adframe",
        "/ad-frame",
        "/admanager",
        "/sponsored-content",
        "/log?format=json",
        "/error-report",
        "/crashreport",
        "/bugreport"
    )

    fun shouldBlock(url: String, isMainFrame: Boolean = false): Boolean {
        if (isMainFrame) return false
        if (url.isBlank()) return false
        val low = url.lowercase(Locale.US)
        if (!low.startsWith("http://") && !low.startsWith("https://")) return false

        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        val host = uri.host?.lowercase(Locale.US).orEmpty()
        if (host.isBlank()) return false

        // Keep core video CDNs and safe browsing domains unblocked unless explicit ad path
        val isAllowlisted = SAFE_HOST_ALLOWLIST.any { host == it || host.endsWith(".$it") }
        val pathAndQuery = buildString {
            append(uri.rawPath.orEmpty().lowercase(Locale.US))
            val q = uri.rawQuery
            if (!q.isNullOrBlank()) {
                append('?')
                append(q.lowercase(Locale.US))
            }
        }

        // Exact or subdomain match against massive blocklist
        if (BLOCKED_HOST_SUFFIXES.any { suffix ->
                if (suffix.contains("/")) {
                    val hostPart = suffix.substringBefore('/')
                    val pathPart = "/" + suffix.substringAfter('/')
                    (host == hostPart || host.endsWith(".$hostPart")) && pathAndQuery.startsWith(pathPart)
                } else {
                    host == suffix || host.endsWith(".$suffix")
                }
            }
        ) {
            return true
        }

        if (isAllowlisted) {
            // Even on allowlisted hosts (e.g., youtube.com, adblock.turtlecute.org), still block explicit ad paths
            return pathAndQuery.startsWith("/pagead/") ||
                pathAndQuery.contains("/ads.js") ||
                pathAndQuery.contains("/ad.js") ||
                pathAndQuery.contains("/adsbygoogle")
        }

        // Subdomain heuristic (e.g., ads.site.com, analytics.site.com, metrics.site.com)
        if (TRACKER_SUBDOMAIN_PREFIXES.any { host.startsWith(it) }) {
            // Avoid blocking legitimate "log." only if it's a login page host like "login."
            if (!host.startsWith("login.") && !host.startsWith("accounts.")) {
                return true
            }
        }

        // Path / script pattern match
        if (BLOCKED_URL_PATTERNS.any { pattern -> pathAndQuery.contains(pattern) }) {
            return true
        }

        return false
    }

    /** Returns true if a top-level navigation points to a known ad/popunder/redirect network. */
    fun shouldBlockNavigation(url: String): Boolean {
        if (url.isBlank()) return false
        return shouldBlock(url, isMainFrame = false)
    }

    /** Creates a clean empty response matching the requested resource MIME type so pages don't error out. */
    fun blockedResponseFor(url: String): WebResourceResponse {
        val cleanPath = url.substringBefore('?').substringBefore('#').lowercase(Locale.US)
        val headers = mapOf(
            "Access-Control-Allow-Origin" to "*",
            "Cache-Control" to "no-store"
        )
        return when {
            cleanPath.endsWith(".js") || cleanPath.endsWith(".mjs") ->
                WebResourceResponse("application/javascript", "UTF-8", 200, "OK", headers, ByteArrayInputStream(EMPTY_JS))
            cleanPath.endsWith(".css") ->
                WebResourceResponse("text/css", "UTF-8", 200, "OK", headers, ByteArrayInputStream(EMPTY_CSS))
            cleanPath.endsWith(".gif") || cleanPath.endsWith(".png") ||
                cleanPath.endsWith(".jpg") || cleanPath.endsWith(".jpeg") ||
                cleanPath.endsWith(".webp") || cleanPath.endsWith(".ico") ->
                WebResourceResponse("image/gif", "binary", 200, "OK", headers, ByteArrayInputStream(ONE_BY_ONE_GIF))
            cleanPath.endsWith(".json") ->
                WebResourceResponse("application/json", "UTF-8", 200, "OK", headers, ByteArrayInputStream(EMPTY_JSON))
            cleanPath.endsWith(".html") || cleanPath.endsWith(".htm") ->
                WebResourceResponse("text/html", "UTF-8", 200, "OK", headers, ByteArrayInputStream(EMPTY_BYTES))
            else ->
                WebResourceResponse("text/plain", "UTF-8", 200, "OK", headers, ByteArrayInputStream(EMPTY_BYTES))
        }
    }

    /** Cosmetic filter CSS + popup, fetch, XHR, beacon & dynamic ad-node blocker injected into pages. */
    val COSMETIC_AND_POPUP_SHIELD_JS: String = """
        (function() {
            if (window.__vdShieldInstalled) return;
            window.__vdShieldInstalled = true;
            var adRx = /doubleclick|googlesyndication|googleadservices|google-analytics|googletagmanager|popads|popcash|propeller|exoclick|adsterra|clickadu|hilltop|trafficjunky|juicyads|adnxs|taboola|outbrain|mgid|monetag|admaven|realsrv|magsrv|tsyndicate|trafficstars|coinhive|cryptoloot|facebook\.net|fbevents|sentry|hotjar|mixpanel|amplitude|clarity\.ms|tiktokv|hicloud|mistat|samsungads|bugsnag|newrelic|datadoghq|luckyorange|mouseflow|freshmarketer|adcolony|applovin|unityads/i;
            try {
                var origOpen = window.open;
                window.open = function(url, name, specs) {
                    if (!url) return null;
                    if (adRx.test(String(url))) return null;
                    return origOpen ? origOpen.call(window, url, name, specs) : null;
                };
            } catch (e) {}
            try {
                if (typeof window.fetch === 'function') {
                    var origFetch = window.fetch.bind(window);
                    window.fetch = function(input, init) {
                        try {
                            var u = typeof input === 'string' ? input : (input && input.url ? input.url : '');
                            if (u && adRx.test(u)) {
                                return Promise.resolve(new Response('', { status: 200, statusText: 'OK' }));
                            }
                        } catch (e) {}
                        return origFetch(input, init);
                    };
                }
            } catch (e) {}
            try {
                if (window.XMLHttpRequest && XMLHttpRequest.prototype) {
                    var origXhrOpen = XMLHttpRequest.prototype.open;
                    XMLHttpRequest.prototype.open = function(method, url) {
                        if (url && adRx.test(String(url))) {
                            this.__vdBlocked = true;
                            return origXhrOpen.call(this, method, 'about:blank', true);
                        }
                        this.__vdBlocked = false;
                        return origXhrOpen.apply(this, arguments);
                    };
                }
            } catch (e) {}
            try {
                if (typeof navigator.sendBeacon === 'function') {
                    var origBeacon = navigator.sendBeacon.bind(navigator);
                    navigator.sendBeacon = function(url, data) {
                        if (url && adRx.test(String(url))) return true;
                        return origBeacon(url, data);
                    };
                }
            } catch (e) {}
            var selector = [
                'ins.adsbygoogle', '.adsbygoogle', '[id^="div-gpt-ad"]', '[id^="google_ads_"]',
                '[data-ad-slot]', '[data-ad-client]', '[data-google-query-id]',
                '.ad-banner', '.ad-container', '.ad-wrapper', '.ad-unit', '.ad-slot',
                '.adbox', '.adsbox', '.advert', '.advertisement', '.sponsored-ad',
                '.taboola-widget', '[id^="taboola-"]', '.OUTBRAIN', '[class*="mgid"]',
                '[class*="popunder"]', '[id*="popunder"]',
                'iframe[src*="doubleclick.net"]', 'iframe[src*="googlesyndication.com"]',
                'iframe[src*="adnxs.com"]', 'iframe[src*="popads.net"]',
                'iframe[src*="exoclick.com"]', 'iframe[src*="adsterra"]',
                'iframe[src*="realsrv"]', 'iframe[id^="google_ads"]'
            ].join(',');
            try {
                var style = document.createElement('style');
                style.setAttribute('data-vd-shield', '1');
                style.textContent = selector + ' { display:none !important; visibility:hidden !important; height:0 !important; min-height:0 !important; pointer-events:none !important; }';
                (document.head || document.documentElement).appendChild(style);
            } catch (e) {}
            try {
                var purge = function() {
                    try {
                        var nodes = document.querySelectorAll(selector);
                        for (var i = 0; i < nodes.length; i++) {
                            if (nodes[i] && nodes[i].parentNode) nodes[i].style.setProperty('display', 'none', 'important');
                        }
                    } catch (e) {}
                };
                purge();
                if (typeof MutationObserver !== 'undefined' && document.documentElement) {
                    var obs = new MutationObserver(function(muts) {
                        var hit = false;
                        for (var i = 0; i < muts.length; i++) {
                            if (muts[i].addedNodes && muts[i].addedNodes.length) { hit = true; break; }
                        }
                        if (hit) purge();
                    });
                    obs.observe(document.documentElement, { childList: true, subtree: true });
                }
            } catch (e) {}
        })();
    """.trimIndent()
}
