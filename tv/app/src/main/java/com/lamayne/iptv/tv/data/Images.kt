package com.lamayne.iptv.tv.data

// The providers often give the SMALL version of a picture of TMDB (w300, w500...), which is
// pixelated when it fills the banner. The same picture exists in a large size: it is asked for.
private val TMDB_SIZE = Regex("(image\\.tmdb\\.org/t/p/)(?:w|h)\\d+/")

fun largeBackdrop(url: String?): String? =
    if (url.isNullOrBlank()) url else TMDB_SIZE.replace(url, "$1w1280/")

// Posters: 500 px wide is sharp for the poster of the home page.
fun largePoster(url: String?): String? =
    if (url.isNullOrBlank()) url else TMDB_SIZE.replace(url, "$1w500/")
