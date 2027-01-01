"""Built-in Chaquopy + yt-dlp + certifi download engine for VD Player.

Only download media you own or have permission to download.
DRM-protected, paid, or private streams without user authorization are unsupported.
"""

from __future__ import annotations

import json
import os
import re
import tempfile
import time
import urllib.parse
import urllib.request
from typing import Any, Dict, List, Optional, Tuple

try:
    import certifi

    _ca = certifi.where()
    if _ca and os.path.isfile(_ca):
        os.environ["SSL_CERT_FILE"] = _ca
        os.environ["REQUESTS_CA_BUNDLE"] = _ca
        os.environ["CURL_CA_BUNDLE"] = _ca
except Exception:
    pass

# Ensure yt-dlp never attempts writing to read-only '/' on Android
os.environ.setdefault("XDG_CACHE_HOME", tempfile.gettempdir())

try:
    import yt_dlp
except Exception:  # pragma: no cover - allows pure unit tests without yt-dlp installed
    yt_dlp = None  # type: ignore

import media_images

DESKTOP_USER_AGENT = media_images.DESKTOP_CHROME_UA

# Combined video+audio progressive fallback selector (guarantees sound on Android)
PROGRESSIVE_FALLBACK_SELECTOR = (
    "best[ext=mp4][vcodec!=none][acodec!=none][protocol^=http]/"
    "best[vcodec!=none][acodec!=none][protocol^=http]/"
    "best[ext=mp4][vcodec!=none][acodec!=none]/"
    "best[vcodec!=none][acodec!=none]"
)

# Multi-client fallback profiles for YouTube extraction & downloads
# None lets yt-dlp choose its built-in default strategy first.
YOUTUBE_CLIENT_PROFILES: List[Optional[List[str]]] = [
    None,
    ["android_vr"],
    ["tv"],
    ["mweb"],
    ["ios"],
    ["android"],
    ["web_safari"],
]

# Direct YouTube InnerTube player API clients (fallback when yt-dlp fails in Chaquopy)
INNERTUBE_CLIENTS: List[Dict[str, Any]] = [
    {
        "name": "ANDROID_VR",
        "clientName": "ANDROID_VR",
        "clientVersion": "1.60.19",
        "androidSdkVersion": 34,
        "osName": "Android",
        "osVersion": "14",
        "userAgent": "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 14; en_US; Quest 3; Build/UP1A.231005.007)",
        "clientId": "28",
    },
    {
        "name": "IOS",
        "clientName": "IOS",
        "clientVersion": "19.29.1",
        "deviceModel": "iPhone16,2",
        "osName": "iPhone",
        "osVersion": "17.5.1.21F90",
        "userAgent": "com.google.ios.youtube/19.29.1 (iPhone16,2; U; CPU iOS 17_5_1 like Mac OS X)",
        "clientId": "5",
    },
    {
        "name": "ANDROID",
        "clientName": "ANDROID",
        "clientVersion": "19.29.37",
        "androidSdkVersion": 34,
        "osName": "Android",
        "osVersion": "14",
        "userAgent": "com.google.android.youtube/19.29.37 (Linux; U; Android 14; en_US) gzip",
        "clientId": "3",
    },
    {
        "name": "MWEB",
        "clientName": "MWEB",
        "clientVersion": "2.20240726.01.00",
        "userAgent": media_images.MOBILE_ANDROID_UA,
        "clientId": "2",
    },
    {
        "name": "TVHTML5_SIMPLY_EMBEDDED_PLAYER",
        "clientName": "TVHTML5_SIMPLY_EMBEDDED_PLAYER",
        "clientVersion": "2.0",
        "userAgent": "Mozilla/5.0 (SMART-TV; LINUX; Tizen 6.5) AppleWebKit/537.36 (KHTML, like Gecko) 85.0.4183.93/6.5 TV Safari/537.36",
        "clientId": "85",
    },
]

_SENSITIVE_QUERY_KEYS = ("token", "sig", "signature", "key", "api_key", "expires", "e", "oh", "oe")

_ERROR_PATTERNS = [
    ("DRM_PROTECTED", re.compile(r"\b(drm|widevine|fairplay|playready|encrypted|protected stream)\b", re.I)),
    ("AUTH_REQUIRED", re.compile(r"\b(401|403|login|sign\s*in|private|cookies|members?\s+only|forbidden|unauthorized|checkpoint)\b", re.I)),
    ("GEO_BLOCKED", re.compile(r"\b(geo[- ]?block|not available in your country|region[- ]?restricted|blocked in your country)\b", re.I)),
    ("RATE_LIMITED", re.compile(r"\b(429|rate[- ]?limit|too many requests|throttl)\b", re.I)),
    ("STORAGE_FULL", re.compile(r"\b(enospc|no space left|disk full|storage full|insufficient storage)\b", re.I)),
    (
        "FORMAT_UNAVAILABLE",
        re.compile(
            r"\b(400|404|410|bad request|format unavailable|requested format|no video in this post|"
            r"there is no video|no video formats|unsupported codec|mux error|post not found)\b",
            re.I,
        ),
    ),
    ("ENGINE_OUTDATED", re.compile(r"\b(nsig|signature extraction|unable to extract|extractor error|player response)\b", re.I)),
    ("NETWORK_DROP", re.compile(r"\b(timed?\s*out|connection reset|connection refused|network unreachable|temporary failure|dns|ssl)\b", re.I)),
    ("INVALID_URL", re.compile(r"\b(invalid url|unsupported url|malformed url|blocked local|blocked non-public)\b", re.I)),
]


def sanitize_filename(name: str, max_len: int = 120) -> str:
    """Strip path traversal, unsafe characters, and bound length."""
    cleaned = os.path.basename(str(name or "media")).replace("\\", "_")
    cleaned = re.sub(r'[<>:"/\\|?*\x00-\x1f]', "_", cleaned)
    cleaned = re.sub(r"\s+", " ", cleaned).strip(" .")
    if not cleaned:
        cleaned = "media"
    if len(cleaned) > max_len:
        stem, ext = os.path.splitext(cleaned)
        keep = max(1, max_len - len(ext))
        cleaned = stem[:keep] + ext
    return cleaned


def mask_sensitive(text: str) -> str:
    """Redact Netscape cookie values, Bearer tokens, auth cookies, JSON values, and signed params."""
    if not text:
        return ""
    s = str(text)
    s = re.sub(r"(Bearer\s+)[A-Za-z0-9._\-+/=]+", r"\1***", s, flags=re.I)
    s = re.sub(
        r"(?i)\b(cookie|authorization|sessionid|xs|c_user|sapisid|ttwid|api_key)\s*[:=]\s*([^\s;&,\"']+)",
        r"\1=***",
        s,
    )
    s = re.sub(r'("value"\s*:\s*")[^"]*(")', r"\1***\2", s, flags=re.I)
    s = re.sub(
        r"([?&]([A-Za-z0-9_]+)=)([^&#\s]+)",
        lambda m: f"{m.group(1)}***" if m.group(2).lower() in _SENSITIVE_QUERY_KEYS else m.group(0),
        s,
    )
    masked_lines = []
    for line in s.splitlines():
        parts = line.split("\t")
        if len(parts) >= 7 and not line.strip().startswith("#"):
            parts[6] = "***"
            masked_lines.append("\t".join(parts))
        else:
            masked_lines.append(line)
    return "\n".join(masked_lines)


def classify_error(raw_error: str) -> str:
    """Map raw exception text to normalized error taxonomy code."""
    text = str(raw_error or "")
    for code, pat in _ERROR_PATTERNS:
        if pat.search(text):
            return code
    return "FORMAT_UNAVAILABLE" if "no video" in text.lower() else "NETWORK_DROP"


def _is_muxer_friendly_codec(vcodec: Optional[str], acodec: Optional[str], ext: Optional[str]) -> bool:
    """Check whether video/audio codecs remux cleanly via Android MediaMuxer into MP4."""
    vc = (vcodec or "").lower()
    ac = (acodec or "").lower()
    ex = (ext or "").lower()
    v_ok = vc in ("", "none") or vc.startswith(("avc", "h264", "hev", "hvc", "h265", "mp4v"))
    a_ok = ac in ("", "none") or ac.startswith(("mp4a", "aac"))
    e_ok = ex in ("", "mp4", "m4a", "mov")
    return v_ok and a_ok and e_ok


def _quality_display_name(height: int) -> str:
    if height >= 4320:
        return "8K"
    if height >= 2160:
        return "4K"
    if height >= 1440:
        return "2K"
    if height > 0:
        return f"{height}p"
    return "HD"


def _best_thumbnail(info: Dict[str, Any]) -> str:
    direct = info.get("thumbnail")
    if isinstance(direct, str) and direct.startswith("https://"):
        return direct
    thumbs = info.get("thumbnails") or []
    best_u, best_score = "", -1
    for t in thumbs:
        if not isinstance(t, dict):
            continue
        u = t.get("url")
        if not isinstance(u, str) or not u.startswith(("https://", "http://")):
            continue
        score = int(t.get("width") or 0) * int(t.get("height") or 0)
        if u.startswith("https://"):
            score += 1_000_000_000
        if score > best_score:
            best_score, best_u = score, u
    return best_u


def _sort_key_for_format(item: Dict[str, Any]):
    tier = item.get("_tier", 9)
    height = int(item.get("height") or 0)
    tbr = float(item.get("tbr") or 0.0)
    return (tier, -height, -tbr)


def _has_aac_audio_stream(raw_formats: List[Any]) -> bool:
    for f in raw_formats:
        if not isinstance(f, dict):
            continue
        vc = str(f.get("vcodec") or "none").lower()
        ac = str(f.get("acodec") or "none").lower()
        ext = str(f.get("ext") or "").lower()
        if vc == "none" and ac != "none" and (ac.startswith(("mp4a", "aac")) or ext == "m4a"):
            return True
    return False


def _build_format_list(info: Dict[str, Any]) -> List[Dict[str, Any]]:
    raw_formats = info.get("formats") or []
    out: List[Dict[str, Any]] = []
    seen = set()
    has_aac_audio = _has_aac_audio_stream(raw_formats)

    for f in raw_formats:
        if not isinstance(f, dict):
            continue
        fid = str(f.get("format_id") or "").strip()
        if not fid:
            continue
        ext = str(f.get("ext") or "mp4").lower()
        proto = str(f.get("protocol") or "").lower()
        if ext == "mhtml" or "mhtml" in proto:
            continue
        vcodec = str(f.get("vcodec") or "none").lower()
        acodec = str(f.get("acodec") or "none").lower()
        has_v = vcodec != "none"
        has_a = acodec != "none"
        height = int(f.get("height") or 0)
        abr = int(f.get("abr") or 0)
        size = int(f.get("filesize") or f.get("filesize_approx") or -1)
        direct_url = str(f.get("url") or "")
        # Prefer non-HLS/DASH direct URLs for direct fallback
        if "m3u8" in proto or "mpd" in proto or ".m3u8" in direct_url.lower() or ".mpd" in direct_url.lower():
            direct_url = ""

        if has_v and has_a:
            tier = 1 if ext == "mp4" else 2
            tag = "Ready" if ext == "mp4" else ext.upper()
            quality = _quality_display_name(height)
            mime = f"video/{'mp4' if ext == 'mp4' else ext}"
            requires_merge = False
            kind = "video"
        elif has_v and not has_a:
            # Prefer muxer-friendly H.264/HEVC tracks so Android MediaMuxer guarantees sound
            if _is_muxer_friendly_codec(vcodec, "none", ext):
                tier = 3
                tag = "HD Audio" if has_aac_audio else "Mux"
            else:
                # Non-MP4 codecs (VP9/AV1) cannot be natively remuxed by MediaMuxer without FFmpeg.
                # Keep labeled entry so user sees available resolution; download_media selects H.264+M4A or combined MP4 with sound.
                tier = 4
                tag = "Auto Audio"
            quality = _quality_display_name(height) if height > 0 else "Video"
            mime = "video/mp4" if ext == "mp4" else f"video/{ext}"
            requires_merge = True
            kind = "video"
        elif has_a and not has_v:
            tier = 5 if ext in ("m4a", "mp4") else 6
            tag = ext.upper() if ext in ("m4a", "mp3", "webm", "ogg") else "Audio"
            quality = f"Audio {abr}kbps" if abr > 0 else "Audio"
            mime = "audio/mp4" if ext in ("m4a", "mp4") else ("audio/ogg" if ext == "ogg" else "audio/mpeg")
            requires_merge = False
            kind = "audio"
        else:
            continue

        dedupe_key = (kind, quality, height, mime, requires_merge, tag)
        if dedupe_key in seen:
            continue
        seen.add(dedupe_key)

        label = f"{quality} • {tag}" if quality != "Audio" else f"Audio • {tag}"
        out.append({
            "id": fid,
            "label": label,
            "quality": quality,
            "ext": ext,
            "mimeType": mime,
            "estimatedBytes": size,
            "requiresMerge": requires_merge,
            "directUrl": direct_url,
            "height": height,
            "tbr": float(f.get("tbr") or abr or 0),
            "mediaKind": kind,
            "_tier": tier,
        })

    out.sort(key=_sort_key_for_format)
    if not any(not x["requiresMerge"] and x["mimeType"].startswith("video/") for x in out):
        fallback_direct = ""
        raw_url = str(info.get("url") or "")
        if raw_url.startswith(("https://", "http://")) and ".m3u8" not in raw_url.lower():
            fallback_direct = raw_url
        out.insert(
            0,
            {
                "id": PROGRESSIVE_FALLBACK_SELECTOR,
                "label": "Auto MP4 • Ready",
                "quality": "HD",
                "ext": "mp4",
                "mimeType": "video/mp4",
                "estimatedBytes": -1,
                "requiresMerge": False,
                "directUrl": fallback_direct,
                "height": 0,
                "tbr": 0.0,
                "mediaKind": "video",
                "_tier": 1,
            },
        )
    for item in out:
        item.pop("_tier", None)
    return out


def _base_ydl_opts(
    cookie_file: Optional[str] = None,
    yt_client_profile: Optional[List[str]] = None,
) -> Dict[str, Any]:
    opts: Dict[str, Any] = {
        "noplaylist": True,
        "quiet": True,
        "no_warnings": True,
        "no_color": True,
        "cachedir": False,
        "nocheckcertificate": False,
        "socket_timeout": 30,
        "retries": 6,
        "extractor_retries": 3,
        "fragment_retries": 8,
        "file_access_retries": 3,
        "concurrent_fragment_downloads": 8,
        "http_chunk_size": 16 * 1024 * 1024,
        "buffersize": 256 * 1024,
        "http_headers": {
            "User-Agent": DESKTOP_USER_AGENT,
            "Accept-Language": "en-US,en;q=0.9",
        },
    }
    if yt_client_profile:
        opts["extractor_args"] = {"youtube": {"player_client": list(yt_client_profile)}}
    if cookie_file and os.path.isfile(cookie_file):
        opts["cookiefile"] = cookie_file
    return opts


def _client_profiles_for_url(url: str) -> List[Optional[List[str]]]:
    if media_images._extract_youtube_id(url):
        return YOUTUBE_CLIENT_PROFILES
    return [None]


def _extract_with_ydl(url: str, cookie_file: Optional[str]) -> Dict[str, Any]:
    profiles = _client_profiles_for_url(url)
    last_exc: Optional[Exception] = None
    best_info: Optional[Dict[str, Any]] = None
    best_score = -1

    for profile in profiles:
        try:
            opts = _base_ydl_opts(cookie_file, yt_client_profile=profile)
            with yt_dlp.YoutubeDL(opts) as ydl:
                info = ydl.extract_info(url, download=False)
            if not info:
                continue
            fmts = info.get("formats") or []
            # Score by number of usable video/audio streams with preference for mp4/m4a
            has_mp4_v = any(
                isinstance(f, dict) and str(f.get("vcodec") or "none") != "none" and str(f.get("ext") or "") == "mp4"
                for f in fmts
            )
            has_prog = any(
                isinstance(f, dict)
                and str(f.get("vcodec") or "none") != "none"
                and str(f.get("acodec") or "none") != "none"
                for f in fmts
            )
            has_m4a = _has_aac_audio_stream(fmts)
            score = len(fmts) + (100 if has_prog else 0) + (80 if has_mp4_v else 0) + (60 if has_m4a else 0)
            if score > best_score:
                best_score = score
                best_info = info
            # Good enough immediately if we have combined MP4 OR H.264 + M4A pair
            if (has_prog and has_mp4_v) or (has_mp4_v and has_m4a and len(fmts) >= 4):
                return info
        except Exception as exc:
            last_exc = exc
            continue

    if best_info is not None:
        return best_info
    if last_exc is not None:
        raise last_exc
    return {}


def _is_social_host(url: str) -> bool:
    host = (urllib.parse.urlparse(url).hostname or "").lower()
    return any(k in host for k in ("tiktok.com", "instagram.com", "facebook.com", "fb.watch", "fb.com"))


def parse_innertube_player_json(
    raw_json: str,
    client_ua: str = "",
) -> Dict[str, Any]:
    """Pure offline-testable parser for YouTube youtubei/v1/player responses."""
    try:
        data = json.loads(raw_json)
    except Exception:
        return {"ok": False, "formats": [], "title": "", "thumbnailUrl": "", "durationMs": 0}
    if not isinstance(data, dict):
        return {"ok": False, "formats": [], "title": "", "thumbnailUrl": "", "durationMs": 0}

    playability = data.get("playabilityStatus") or {}
    status = str(playability.get("status") or "").upper()
    if status and status not in ("OK", "LIVE_STREAM_OFFLINE"):
        return {
            "ok": False,
            "error": str(playability.get("reason") or f"Playability: {status}"),
            "formats": [],
        }

    vd = data.get("videoDetails") or {}
    title = str(vd.get("title") or "").strip()
    duration_ms = int(vd.get("lengthSeconds") or 0) * 1000
    thumbs = ((vd.get("thumbnail") or {}).get("thumbnails")) or []
    best_thumb = ""
    best_t_score = -1
    for t in thumbs:
        if isinstance(t, dict) and str(t.get("url") or "").startswith(("https://", "http://")):
            sc = int(t.get("width") or 0) * int(t.get("height") or 0)
            if sc > best_t_score:
                best_t_score = sc
                best_thumb = str(t["url"])

    streaming = data.get("streamingData") or {}
    prog_raw = streaming.get("formats") or []
    adap_raw = streaming.get("adaptiveFormats") or []

    formats: List[Dict[str, Any]] = []
    seen_keys = set()

    # Pick best direct AAC/M4A audio stream for adaptive video muxing
    best_aac_url = ""
    best_aac_br = -1
    best_aac_size = -1
    audio_entries: List[Dict[str, Any]] = []

    for f in adap_raw:
        if not isinstance(f, dict):
            continue
        fu = str(f.get("url") or "").strip()
        if not fu.startswith(("https://", "http://")):
            continue
        mime_full = str(f.get("mimeType") or "")
        mime_base = mime_full.split(";", 1)[0].strip().lower()
        bitrate = int(f.get("bitrate") or f.get("averageBitrate") or 0)
        try:
            clen = int(f.get("contentLength") or -1)
        except Exception:
            clen = -1
        if mime_base.startswith("audio/"):
            is_aac = "mp4" in mime_base or "mp4a" in mime_full.lower() or "aac" in mime_full.lower()
            if is_aac and bitrate > best_aac_br:
                best_aac_br = bitrate
                best_aac_url = fu
                best_aac_size = clen
            audio_entries.append({
                "url": fu,
                "mime": "audio/mp4" if is_aac else mime_base,
                "ext": "m4a" if is_aac else ("webm" if "webm" in mime_base else "mp3"),
                "abr": max(0, bitrate // 1000),
                "size": clen,
                "itag": str(f.get("itag") or ""),
            })

    # Progressive MP4 streams (video + audio already combined)
    for f in prog_raw:
        if not isinstance(f, dict):
            continue
        fu = str(f.get("url") or "").strip()
        if not fu.startswith(("https://", "http://")):
            continue
        mime_full = str(f.get("mimeType") or "video/mp4")
        mime_base = mime_full.split(";", 1)[0].strip().lower()
        height = int(f.get("height") or 0)
        quality = _quality_display_name(height) if height > 0 else str(f.get("qualityLabel") or "HD")
        try:
            clen = int(f.get("contentLength") or -1)
        except Exception:
            clen = -1
        key = ("video_prog", quality, height)
        if key in seen_keys:
            continue
        seen_keys.add(key)
        formats.append({
            "id": f"it_direct::{f.get('itag') or quality}",
            "label": f"{quality} • Ready",
            "quality": quality,
            "ext": "mp4" if "mp4" in mime_base else "webm",
            "mimeType": mime_base or "video/mp4",
            "estimatedBytes": clen,
            "requiresMerge": False,
            "directUrl": fu,
            "audioDirectUrl": "",
            "userAgent": client_ua,
            "height": height,
            "tbr": float(int(f.get("bitrate") or 0) / 1000.0),
            "mediaKind": "video",
        })

    # Adaptive H.264/HEVC MP4 video streams paired with best AAC/M4A audio (remuxed by MediaMuxerProcessor)
    if best_aac_url:
        for f in adap_raw:
            if not isinstance(f, dict):
                continue
            fu = str(f.get("url") or "").strip()
            if not fu.startswith(("https://", "http://")):
                continue
            mime_full = str(f.get("mimeType") or "")
            mime_base = mime_full.split(";", 1)[0].strip().lower()
            if not mime_base.startswith("video/mp4"):
                continue
            codecs = mime_full.lower()
            if not any(c in codecs for c in ("avc1", "h264", "hvc1", "hev1", "mp4v")):
                continue
            height = int(f.get("height") or 0)
            if height <= 0:
                continue
            quality = _quality_display_name(height)
            key = ("video_mux", quality, height)
            if key in seen_keys:
                continue
            seen_keys.add(key)
            try:
                v_clen = int(f.get("contentLength") or -1)
            except Exception:
                v_clen = -1
            est_total = (v_clen + best_aac_size) if (v_clen > 0 and best_aac_size > 0) else v_clen
            formats.append({
                "id": f"it_mux::{f.get('itag') or quality}",
                "label": f"{quality} • HD Audio",
                "quality": quality,
                "ext": "mp4",
                "mimeType": "video/mp4",
                "estimatedBytes": est_total,
                "requiresMerge": True,
                "directUrl": fu,
                "audioDirectUrl": best_aac_url,
                "userAgent": client_ua,
                "height": height,
                "tbr": float(int(f.get("bitrate") or 0) / 1000.0),
                "mediaKind": "video",
            })

    # Audio-only streams
    audio_entries.sort(key=lambda x: (0 if x["ext"] == "m4a" else 1, -x["abr"]))
    for a in audio_entries[:3]:
        q_label = f"Audio {a['abr']}kbps" if a["abr"] > 0 else "Audio"
        key = ("audio", q_label, a["ext"])
        if key in seen_keys:
            continue
        seen_keys.add(key)
        formats.append({
            "id": f"it_direct::{a['itag'] or 'audio'}",
            "label": f"{q_label} • {a['ext'].upper()}",
            "quality": q_label,
            "ext": a["ext"],
            "mimeType": a["mime"],
            "estimatedBytes": a["size"],
            "requiresMerge": False,
            "directUrl": a["url"],
            "audioDirectUrl": "",
            "userAgent": client_ua,
            "height": 0,
            "tbr": float(a["abr"]),
            "mediaKind": "audio",
        })

    # Sort: highest resolution video with audio first, then audio
    def _it_sort(item: Dict[str, Any]):
        if item["mediaKind"] == "video":
            return (0 if not item["requiresMerge"] else 1, -int(item["height"] or 0), -float(item["tbr"] or 0.0))
        return (2, 0, -float(item["tbr"] or 0.0))

    formats.sort(key=_it_sort)
    has_video = any(f["mediaKind"] == "video" for f in formats)
    return {
        "ok": has_video or bool(formats),
        "hasVideo": has_video,
        "title": title,
        "thumbnailUrl": best_thumb,
        "durationMs": duration_ms,
        "formats": formats,
    }


def _extract_youtube_innertube(url: str, cookie_file: Optional[str] = None) -> Dict[str, Any]:
    video_id = media_images._extract_youtube_id(url)
    if not video_id:
        return {"ok": False, "error": "Not a YouTube video URL", "formats": []}

    jar = media_images._load_cookies(cookie_file)
    opener = media_images._build_opener(jar)
    api_url = "https://www.youtube.com/youtubei/v1/player?prettyPrint=false"
    last_err = "YouTube player streams unavailable"

    best_parsed: Optional[Dict[str, Any]] = None
    best_score = -1

    for prof in INNERTUBE_CLIENTS:
        try:
            ctx: Dict[str, Any] = {
                "clientName": prof["clientName"],
                "clientVersion": prof["clientVersion"],
                "hl": "en",
                "gl": "US",
            }
            for opt_key in ("androidSdkVersion", "osName", "osVersion", "deviceModel"):
                if opt_key in prof:
                    ctx[opt_key] = prof[opt_key]
            payload_obj: Dict[str, Any] = {
                "videoId": video_id,
                "context": {"client": ctx},
                "contentCheckOk": True,
                "racyCheckOk": True,
            }
            if prof["name"] == "TVHTML5_SIMPLY_EMBEDDED_PLAYER":
                payload_obj["context"]["thirdParty"] = {"embedUrl": "https://www.youtube.com/"}
            body_bytes = json.dumps(payload_obj).encode("utf-8")
            headers = {
                "Content-Type": "application/json",
                "User-Agent": prof["userAgent"],
                "X-YouTube-Client-Name": prof["clientId"],
                "X-YouTube-Client-Version": prof["clientVersion"],
                "Origin": "https://www.youtube.com",
                "Referer": "https://www.youtube.com/",
                "Accept-Language": "en-US,en;q=0.9",
            }
            ch = media_images._cookie_header_for_url("https://www.youtube.com/", jar)
            if ch:
                headers["Cookie"] = ch
            req = urllib.request.Request(api_url, data=body_bytes, headers=headers, method="POST")
            with opener.open(req, timeout=18) as resp:
                raw_text = resp.read().decode("utf-8", errors="ignore")
            parsed = parse_innertube_player_json(raw_text, client_ua=prof["userAgent"])
            if not parsed.get("ok") or not parsed.get("formats"):
                if parsed.get("error"):
                    last_err = str(parsed["error"])
                continue
            fmts = parsed["formats"]
            has_v = parsed.get("hasVideo", False)
            max_h = max((int(x.get("height") or 0) for x in fmts if x.get("mediaKind") == "video"), default=0)
            score = (10000 if has_v else 0) + max_h + len(fmts) * 5
            if score > best_score:
                best_score = score
                best_parsed = parsed
            # Stop immediately if we already have >= 720p video with audio
            if has_v and max_h >= 720:
                return best_parsed
        except Exception as exc:
            last_err = mask_sensitive(str(exc))
            continue

    if best_parsed is not None:
        return best_parsed
    return {"ok": False, "error": last_err, "formats": []}


def _append_gallery_items_to_formats(formats: List[Dict[str, Any]], gallery_items: List[Dict[str, Any]]) -> None:
    existing_ids = {f["id"] for f in formats}
    for idx, im in enumerate(gallery_items[:16], start=1):
        iu = str(im.get("url") or "").strip()
        if not iu or not iu.startswith(("https://", "http://")):
            continue
        fid = f"img::{iu}"
        if fid in existing_ids:
            continue
        existing_ids.add(fid)
        w = int(im.get("width") or 0)
        h = int(im.get("height") or 0)
        q_label = f"{w}x{h}" if w > 0 and h > 0 else "HD"
        formats.append({
            "id": fid,
            "label": im.get("title") or f"Photo {idx}",
            "quality": q_label,
            "ext": "jpg",
            "mimeType": "image/jpeg",
            "estimatedBytes": -1,
            "requiresMerge": False,
            "directUrl": iu,
            "height": h,
            "tbr": 0.0,
            "mediaKind": "image",
        })


def _append_innertube_response(url: str, yt_it: Dict[str, Any], cookie_file: Optional[str]) -> str:
    formats = list(yt_it.get("formats") or [])
    gallery_items: List[Dict[str, Any]] = []
    thumb = str(yt_it.get("thumbnailUrl") or "")
    try:
        yt_data = media_images.extract_media_items(url, cookie_file)
        gallery_items.extend(yt_data.get("items") or [])
        if not thumb and gallery_items:
            thumb = str(gallery_items[0].get("url") or "")
    except Exception:
        pass
    if thumb and not gallery_items:
        gallery_items.append({"url": thumb, "title": "Thumbnail HD", "width": 0, "height": 0, "type": "image"})
    _append_gallery_items_to_formats(formats, gallery_items)
    return json.dumps({
        "ok": True,
        "title": sanitize_filename(str(yt_it.get("title") or "YouTube Video"), max_len=120),
        "sourceUrl": url,
        "platform": "YouTube",
        "thumbnailUrl": thumb,
        "durationMs": int(yt_it.get("durationMs") or 0),
        "formats": formats,
        "galleryItems": gallery_items,
        "engine": "CHAQUOPY_INNERTUBE",
    })


def fetch_info(url: str, cookie_file: Optional[str] = None) -> str:
    """Extract video/audio formats and gallery items as JSON string."""
    ok, reason = media_images.validate_safe_url(url, resolve_dns=True)
    if not ok:
        return json.dumps({"ok": False, "errorCode": "INVALID_URL", "error": reason})

    is_youtube = bool(media_images._extract_youtube_id(url))

    if yt_dlp is None:
        if is_youtube:
            yt_it = _extract_youtube_innertube(url, cookie_file)
            if yt_it.get("ok") and yt_it.get("formats"):
                return _append_innertube_response(url, yt_it, cookie_file)
        return _fallback_media_images(url, cookie_file, "ENGINE_OUTDATED", "yt-dlp runtime unavailable")

    try:
        info = _extract_with_ydl(url, cookie_file)
        if not info:
            if is_youtube:
                yt_it = _extract_youtube_innertube(url, cookie_file)
                if yt_it.get("ok") and yt_it.get("formats"):
                    return _append_innertube_response(url, yt_it, cookie_file)
            return _fallback_media_images(url, cookie_file, "FORMAT_UNAVAILABLE", "No media found")
        if info.get("entries"):
            first = next((e for e in info["entries"] if e), None)
            if first:
                info = first

        title = sanitize_filename(str(info.get("title") or "VD Player Media"), max_len=120)
        thumb = _best_thumbnail(info)
        formats = _build_format_list(info)
        has_real_video = any(
            f.get("mediaKind") == "video" and (bool(f.get("directUrl")) or f.get("id") != PROGRESSIVE_FALLBACK_SELECTOR)
            for f in formats
        )

        # If yt-dlp returned no usable video formats for YouTube, try direct InnerTube player API
        if is_youtube and not has_real_video:
            yt_it = _extract_youtube_innertube(url, cookie_file)
            if yt_it.get("ok") and yt_it.get("formats"):
                return _append_innertube_response(url, yt_it, cookie_file)

        gallery_items: List[Dict[str, Any]] = []
        if is_youtube:
            yt_data = media_images.extract_media_items(url, cookie_file)
            gallery_items.extend(yt_data.get("items") or [])
        elif _is_social_host(url):
            try:
                soc_data = media_images.extract_media_items(url, cookie_file)
                gallery_items.extend(soc_data.get("items") or [])
                if not any(f.get("mediaKind") == "video" for f in formats):
                    for idx, v in enumerate(soc_data.get("videos") or []):
                        formats.append({
                            "id": f"direct_url::{v['url']}",
                            "label": v.get("title") or f"Video {idx + 1}",
                            "quality": v.get("quality") or ("HD" if "hd" in (v.get("title") or "").lower() else "SD"),
                            "ext": v.get("ext") or "mp4",
                            "mimeType": "video/mp4",
                            "estimatedBytes": int(v.get("size") or -1),
                            "requiresMerge": False,
                            "directUrl": v["url"],
                            "height": 0,
                            "tbr": 0.0,
                            "mediaKind": "video",
                        })
                if not any(f.get("mediaKind") == "audio" for f in formats):
                    for idx, a in enumerate(soc_data.get("audios") or []):
                        formats.append({
                            "id": f"direct_url::{a['url']}",
                            "label": a.get("title") or f"Audio {idx + 1}",
                            "quality": "Audio",
                            "ext": a.get("ext") or "mp3",
                            "mimeType": "audio/mpeg",
                            "estimatedBytes": -1,
                            "requiresMerge": False,
                            "directUrl": a["url"],
                            "height": 0,
                            "tbr": 0.0,
                            "mediaKind": "audio",
                        })
            except Exception:
                pass
        if not gallery_items and thumb:
            gallery_items.append({"url": thumb, "title": "Cover", "width": 0, "height": 0, "type": "image"})

        # Ensure gallery/thumbnail photos are also directly downloadable in the Pictures tab
        _append_gallery_items_to_formats(formats, gallery_items)

        return json.dumps({
            "ok": True,
            "title": title,
            "sourceUrl": url,
            "platform": str(info.get("extractor_key") or urllib.parse.urlparse(url).hostname or "Web"),
            "thumbnailUrl": thumb or (gallery_items[0]["url"] if gallery_items else ""),
            "durationMs": int(float(info.get("duration") or 0) * 1000) if info.get("duration") else 0,
            "formats": formats,
            "galleryItems": gallery_items,
            "engine": "CHAQUOPY_YTDLP",
        })
    except Exception as exc:
        safe_err = mask_sensitive(str(exc))
        code = classify_error(safe_err)
        if code == "DRM_PROTECTED":
            return json.dumps({
                "ok": False,
                "errorCode": code,
                "error": "This video is protected and cannot be downloaded.",
            })
        # For YouTube links, ALWAYS try InnerTube before giving up (never return thumbnail-only success!)
        if is_youtube:
            yt_it = _extract_youtube_innertube(url, cookie_file)
            if yt_it.get("ok") and yt_it.get("formats"):
                return _append_innertube_response(url, yt_it, cookie_file)
            return json.dumps({
                "ok": False,
                "errorCode": "FORMAT_UNAVAILABLE",
                "error": f"YouTube video stream could not be extracted ({yt_it.get('error') or safe_err}). Try updating cookies or retry.",
            })
        # For TikTok /photo/, Instagram, Facebook & web pages, yt-dlp often raises "Unsupported URL"
        # which maps to INVALID_URL — ALWAYS fall through to media_images!
        return _fallback_media_images(url, cookie_file, code, safe_err)


def _fallback_media_images(url: str, cookie_file: Optional[str], err_code: str, err_msg: str) -> str:
    # NEVER return thumbnail-only success for a YouTube video link
    if media_images._extract_youtube_id(url):
        yt_it = _extract_youtube_innertube(url, cookie_file)
        if yt_it.get("ok") and yt_it.get("formats"):
            return _append_innertube_response(url, yt_it, cookie_file)
        return json.dumps({
            "ok": False,
            "errorCode": "FORMAT_UNAVAILABLE",
            "error": f"YouTube video stream unavailable ({yt_it.get('error') or err_msg}).",
        })

    img_data = media_images.extract_media_items(url, cookie_file)
    items = img_data.get("items") or []
    videos = img_data.get("videos") or []
    audios = img_data.get("audios") or []
    if not items and not videos and not audios:
        return json.dumps({"ok": False, "errorCode": err_code, "error": err_msg})

    formats: List[Dict[str, Any]] = []
    for idx, v in enumerate(videos):
        formats.append({
            "id": f"direct_url::{v['url']}",
            "label": v.get("title") or f"Video {idx + 1}",
            "quality": v.get("quality") or ("HD" if "hd" in (v.get("title") or "").lower() else "SD"),
            "ext": v.get("ext") or "mp4",
            "mimeType": "video/mp4",
            "estimatedBytes": int(v.get("size") or -1),
            "requiresMerge": False,
            "directUrl": v["url"],
            "height": 0,
            "tbr": 0.0,
            "mediaKind": "video",
        })
    for idx, a in enumerate(audios):
        formats.append({
            "id": f"direct_url::{a['url']}",
            "label": a.get("title") or f"Audio {idx + 1}",
            "quality": "Audio",
            "ext": a.get("ext") or "mp3",
            "mimeType": "audio/mpeg",
            "estimatedBytes": -1,
            "requiresMerge": False,
            "directUrl": a["url"],
            "height": 0,
            "tbr": 0.0,
            "mediaKind": "audio",
        })
    _append_gallery_items_to_formats(formats, items)
    return json.dumps({
        "ok": True,
        "title": sanitize_filename(str(img_data.get("title") or "VD Player Media"), max_len=120),
        "sourceUrl": url,
        "platform": urllib.parse.urlparse(url).hostname or "Web",
        "thumbnailUrl": items[0]["url"] if items else "",
        "durationMs": 0,
        "formats": formats,
        "galleryItems": items,
        "analysisNotes": img_data.get("notes") or "",
        "engine": "CHAQUOPY_MEDIA_FALLBACK",
    })


def _emit(callback: Any, payload: Dict[str, Any]) -> None:
    if callback is None:
        return
    try:
        callback.emit(json.dumps(payload))
    except Exception:
        pass


def _resolve_downloaded_path(ydl: Any, info: Dict[str, Any], out_dir: str, prefix: str) -> str:
    try:
        req_dl = info.get("requested_downloads") or []
        if req_dl and isinstance(req_dl[0], dict):
            fp = req_dl[0].get("filepath")
            if fp and os.path.isfile(fp):
                return fp
    except Exception:
        pass
    try:
        prep = ydl.prepare_filename(info)
        if prep and os.path.isfile(prep):
            return prep
    except Exception:
        pass
    try:
        candidates = [
            os.path.join(out_dir, f)
            for f in os.listdir(out_dir)
            if f.startswith(prefix) and not f.endswith(".part") and os.path.isfile(os.path.join(out_dir, f))
        ]
        if candidates:
            candidates.sort(key=lambda p: os.path.getmtime(p), reverse=True)
            return candidates[0]
    except Exception:
        pass
    return ""


def _build_video_only_selectors(format_id: str, target_height: int) -> List[str]:
    """Build ordered Android-MediaMuxer-compatible (H.264/HEVC MP4) video-only selectors."""
    selectors: List[str] = []
    if target_height and target_height > 0:
        h = int(target_height)
        selectors.extend([
            f"bestvideo[height={h}][vcodec^=avc][ext=mp4]",
            f"bestvideo[height<={h}][vcodec^=avc][ext=mp4]",
            f"bestvideo[height<={h}][vcodec^=hvc][ext=mp4]",
            f"bestvideo[height<={h}][vcodec^=hev][ext=mp4]",
            f"bestvideo[height<={h}][vcodec^=mp4v][ext=mp4]",
            f"bestvideo[height<={h}][ext=mp4]",
        ])
    clean_fid = (format_id or "").strip()
    if clean_fid and "/" not in clean_fid and "[" not in clean_fid:
        selectors.append(f"{clean_fid}[vcodec^=avc][ext=mp4]")
        selectors.append(f"{clean_fid}[ext=mp4]")
    selectors.extend([
        "bestvideo[vcodec^=avc][ext=mp4]",
        "bestvideo[ext=mp4]",
    ])
    # Deduplicate preserving order
    return list(dict.fromkeys(selectors))


def _build_progressive_selectors(format_id: str, target_height: int, allow_raw_format_id: bool) -> List[str]:
    """Build ordered combined video+audio selectors so downloads ALWAYS contain sound."""
    selectors: List[str] = []
    if allow_raw_format_id and format_id and format_id.strip():
        selectors.append(format_id.strip())
    if target_height and target_height > 0:
        h = int(target_height)
        selectors.extend([
            f"best[height<={h}][ext=mp4][vcodec!=none][acodec!=none][protocol^=http]",
            f"best[height<={h}][vcodec!=none][acodec!=none][protocol^=http]",
            f"best[height<={h}][ext=mp4][vcodec!=none][acodec!=none]",
            f"best[height<={h}][vcodec!=none][acodec!=none]",
        ])
    selectors.extend([
        "best[ext=mp4][vcodec!=none][acodec!=none][protocol^=http]",
        "best[vcodec!=none][acodec!=none][protocol^=http]",
        "best[ext=mp4][vcodec!=none][acodec!=none]",
        "best[vcodec!=none][acodec!=none]",
        PROGRESSIVE_FALLBACK_SELECTOR,
    ])
    return list(dict.fromkeys(selectors))


def _build_audio_selectors(format_id: str) -> List[str]:
    selectors: List[str] = []
    if format_id and format_id.strip():
        selectors.append(format_id.strip())
    selectors.extend([
        "bestaudio[ext=m4a][acodec^=mp4a]",
        "bestaudio[ext=m4a]",
        "bestaudio[acodec^=mp4a]",
        "bestaudio",
    ])
    return list(dict.fromkeys(selectors))


def _cleanup_files(*paths: str) -> None:
    for p in paths:
        if p and os.path.isfile(p):
            try:
                os.remove(p)
            except OSError:
                pass


def download_media(
    url: str,
    out_dir: str,
    format_id: str,
    callback: Any = None,
    cookie_file: Optional[str] = None,
    max_rate_bytes: int = 0,
    cancel_flag_path: Optional[str] = None,
    requires_merge: bool = False,
    ffmpeg_location: Optional[str] = None,
    target_height: int = 0,
    force_progressive: bool = False,
    media_kind: str = "",
) -> str:
    """Download media with multi-client YouTube fallback and guaranteed video+audio merging."""
    ok, reason = media_images.validate_safe_url(url, resolve_dns=True)
    if not ok:
        return json.dumps({"ok": False, "errorCode": "INVALID_URL", "error": reason})

    os.makedirs(out_dir, exist_ok=True)
    if format_id.startswith(("direct_url::", "img::")):
        target = format_id.split("::", 1)[1]
        ext = "jpg" if format_id.startswith("img::") else "mp4"
        dest = os.path.join(out_dir, f"media_{int(time.time() * 1000)}.{ext}")
        return media_images.download_binary_url(target, dest, cookie_file=cookie_file)

    if yt_dlp is None:
        return json.dumps({"ok": False, "errorCode": "ENGINE_OUTDATED", "error": "yt-dlp runtime unavailable"})

    last_emit = [0.0]
    last_downloaded = [0]
    last_total = [0]
    client_profiles = _client_profiles_for_url(url)
    is_audio_only = (media_kind or "").strip().lower() == "audio"

    def check_cancelled():
        if cancel_flag_path and os.path.exists(cancel_flag_path):
            raise RuntimeError("CANCELLED")

    def hook(d: Dict[str, Any]):
        check_cancelled()
        status = str(d.get("status") or "downloading")
        dl = int(d.get("downloaded_bytes") or 0)
        tot = int(d.get("total_bytes") or d.get("total_bytes_estimate") or 0)
        if dl > last_downloaded[0]:
            last_downloaded[0] = dl
        if tot > last_total[0]:
            last_total[0] = tot
        now = time.monotonic()
        if status == "downloading" and (now - last_emit[0]) < 0.25:
            return
        last_emit[0] = now
        _emit(
            callback,
            {
                "stage": "MERGING" if status == "finished" and requires_merge else status.upper(),
                "downloadedBytes": last_downloaded[0],
                "totalBytes": last_total[0],
                "speedBytesPerSec": int(float(d.get("speed") or 0)),
                "etaSeconds": int(float(d.get("eta") or -1)) if d.get("eta") is not None else -1,
            },
        )

    def run_single(selector: str, prefix: str, profile: Optional[List[str]]) -> str:
        out_tmpl = os.path.join(out_dir, f"{prefix}.%(ext)s")
        opts = _base_ydl_opts(cookie_file, yt_client_profile=profile)
        opts["format"] = selector
        opts["outtmpl"] = out_tmpl
        opts["progress_hooks"] = [hook]
        if max_rate_bytes and max_rate_bytes > 0:
            opts["ratelimit"] = int(max_rate_bytes)
        if ffmpeg_location:
            opts["ffmpeg_location"] = ffmpeg_location
        with yt_dlp.YoutubeDL(opts) as ydl:
            info = ydl.extract_info(url, download=True)
            if info and info.get("entries"):
                info = next((e for e in info["entries"] if e), info)
            return _resolve_downloaded_path(ydl, info or {}, out_dir, prefix)

    def try_selectors_across_clients(selectors: List[str], prefix_base: str) -> Tuple[str, str]:
        last_err = ""
        for p_idx, profile in enumerate(client_profiles):
            for s_idx, selector in enumerate(selectors):
                check_cancelled()
                prefix = f"{prefix_base}_{p_idx}_{s_idx}"
                try:
                    path = run_single(selector, prefix, profile)
                    if path and os.path.isfile(path) and os.path.getsize(path) > 0:
                        return path, ""
                except Exception as exc:
                    msg = mask_sensitive(str(exc))
                    if "CANCELLED" in msg:
                        raise
                    last_err = msg
                    code = classify_error(msg)
                    if code == "DRM_PROTECTED":
                        return "", "This video is protected and cannot be downloaded."
        return "", last_err

    ts = int(time.time() * 1000)

    # 1. Pure audio download request
    if is_audio_only:
        try:
            a_path, err = try_selectors_across_clients(_build_audio_selectors(format_id), f"aud_{ts}")
            if a_path:
                final_size = os.path.getsize(a_path)
                return json.dumps({
                    "ok": True,
                    "needsMux": False,
                    "filePath": a_path,
                    "bytesWritten": final_size,
                    "downloadedBytes": max(last_downloaded[0], final_size),
                    "totalBytes": max(last_total[0], final_size),
                })
            return json.dumps({"ok": False, "errorCode": classify_error(err), "error": err or "Audio unavailable"})
        except Exception as exc:
            if "CANCELLED" in str(exc):
                return json.dumps({"ok": False, "errorCode": "CANCELLED", "error": "Cancelled by user"})
            err = mask_sensitive(str(exc))
            return json.dumps({"ok": False, "errorCode": classify_error(err), "error": err})

    # 2. High-quality video (1080p/2K/4K/8K or split DASH): download BOTH H.264/HEVC video + M4A audio
    #    so Android MediaMuxerProcessor remuxes them with guaranteed sound.
    #    NEVER fall back to a silent video-only track!
    last_mux_err = ""
    if requires_merge and not force_progressive and not ffmpeg_location:
        v_selectors = _build_video_only_selectors(format_id, target_height)
        a_selectors = [
            "bestaudio[ext=m4a][acodec^=mp4a]",
            "bestaudio[ext=m4a]",
            "bestaudio[acodec^=mp4a]",
        ]
        for p_idx, profile in enumerate(client_profiles):
            v_path = ""
            a_path = ""
            try:
                for s_idx, v_sel in enumerate(v_selectors):
                    check_cancelled()
                    cand_v = run_single(v_sel, f"mux_v_{ts}_{p_idx}_{s_idx}", profile)
                    if cand_v and os.path.isfile(cand_v) and os.path.getsize(cand_v) > 0:
                        v_path = cand_v
                        break
                if not v_path:
                    continue
                for a_idx, a_sel in enumerate(a_selectors):
                    check_cancelled()
                    cand_a = run_single(a_sel, f"mux_a_{ts}_{p_idx}_{a_idx}", profile)
                    if cand_a and os.path.isfile(cand_a) and os.path.getsize(cand_a) > 0:
                        a_path = cand_a
                        break
                if v_path and a_path:
                    _emit(
                        callback,
                        {
                            "stage": "MERGING",
                            "downloadedBytes": last_downloaded[0],
                            "totalBytes": last_total[0],
                            "speedBytesPerSec": 0,
                            "etaSeconds": 0,
                        },
                    )
                    return json.dumps({
                        "ok": True,
                        "needsMux": True,
                        "videoPath": v_path,
                        "audioPath": a_path,
                        "downloadedBytes": last_downloaded[0],
                        "totalBytes": last_total[0],
                    })
                _cleanup_files(v_path, a_path)
            except Exception as exc:
                msg = mask_sensitive(str(exc))
                _cleanup_files(v_path, a_path)
                if "CANCELLED" in msg:
                    return json.dumps({"ok": False, "errorCode": "CANCELLED", "error": "Cancelled by user"})
                last_mux_err = msg
                if classify_error(msg) == "DRM_PROTECTED":
                    return json.dumps({
                        "ok": False,
                        "errorCode": "DRM_PROTECTED",
                        "error": "This video is protected and cannot be downloaded.",
                    })
                continue

    # 3. Combined video+audio progressive download (always contains sound!)
    #    Only allow raw format_id when the requested format was NOT a split video-only track.
    allow_raw = (not requires_merge) and (not force_progressive)
    prog_selectors = _build_progressive_selectors(format_id, target_height, allow_raw_format_id=allow_raw)
    try:
        path, err = try_selectors_across_clients(prog_selectors, f"vd_{ts}")
        if path:
            final_size = os.path.getsize(path)
            return json.dumps({
                "ok": True,
                "needsMux": False,
                "filePath": path,
                "bytesWritten": final_size,
                "downloadedBytes": max(last_downloaded[0], final_size),
                "totalBytes": max(last_total[0], final_size),
            })
        final_err = err or last_mux_err or "Output file was not created"
        return json.dumps({"ok": False, "errorCode": classify_error(final_err), "error": final_err})
    except Exception as exc:
        if "CANCELLED" in str(exc):
            return json.dumps({"ok": False, "errorCode": "CANCELLED", "error": "Cancelled by user"})
        err = mask_sensitive(str(exc))
        return json.dumps({"ok": False, "errorCode": classify_error(err), "error": err})


def extract_gallery(url: str, cookie_file: Optional[str] = None) -> str:
    return json.dumps(media_images.extract_media_items(url, cookie_file))


def download_image_fallback(
    url: str,
    out_path: str,
    referer: Optional[str] = None,
    cookie_file: Optional[str] = None,
    custom_ua: Optional[str] = None,
) -> str:
    return media_images.download_binary_url(
        url,
        out_path,
        referer=referer,
        cookie_file=cookie_file,
        custom_ua=custom_ua,
    )
