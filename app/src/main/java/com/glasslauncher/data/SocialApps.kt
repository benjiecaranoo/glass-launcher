package com.glasslauncher.data

import com.glasslauncher.model.AppEntry

/**
 * Apps that count as social media. They are kept pinned and are always placed at the
 * front of the home screen, so page one keeps the apps you actually talk to people on.
 */
private val SOCIAL_PACKAGES = setOf(
    // Global
    "com.facebook.katana",
    "com.facebook.orca",
    "com.instagram.android",
    "com.instagram.barcelona", // Threads
    "com.whatsapp",
    "com.twitter.android",
    "com.zxingapp.tiktok",
    "com.ss.android.ugc.aweme", // Douyin
    "com.google.android.youtube",
    "org.telegram.messenger",
    "com.snapchat.android",
    "com.linkedin.android",
    "com.reddit.frontpage",
    "com.pinterest",
    "com.discord",
    "com.bsky.app",
    "com.bereal.app",
    "com.nextdoor",
    "com.quora.android",
    "com.tumblr",
    "com.vk.android",
    // East Asia
    "jp.naver.line.android",
    "com.tencent.mm",
    "com.tencent.mobileqq",
    "com.sina.weibo",
    "tv.danmaku.bili",
    "com.smile.gifmaker",
    "com.xingin.xhs",
    "com.zhihu.android",
)

/** Label fragments that identify a social app even when the package is unusual. */
private val SOCIAL_LABELS = listOf(
    "facebook",
    "instagram",
    "whatsapp",
    "messenger",
    "telegram",
    "tiktok",
    "snapchat",
    "twitter",
    "linkedin",
    "reddit",
    "pinterest",
    "discord",
    "threads",
    "youtube",
    "wechat",
    "douyin",
    "weibo",
    "bilibili",
    "zhihu",
    "quora",
    "tumblr",
    "nextdoor",
    "bereal",
    "bluesky",
    "kuaishou",
    "xiaohongshu",
)

/** Labels that are too generic to match as a substring. */
private val SOCIAL_EXACT_LABELS = setOf("x", "line", "vk", "threads", "momoi")

/** True when this app is a social media app. */
fun AppEntry.isSocialApp(): Boolean {
    if (packageName.lowercase() in SOCIAL_PACKAGES) return true
    val label = label.lowercase()
    if (label in SOCIAL_EXACT_LABELS) return true
    return SOCIAL_LABELS.any { label.contains(it) }
}
