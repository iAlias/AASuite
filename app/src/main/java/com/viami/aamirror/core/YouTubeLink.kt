package com.viami.aamirror.core

/** Finds the video in a shared YouTube link, to open it in the TV interface. */
object YouTubeLink {

    private val video = Regex(
        """^(?:https?://)?(?:(?:www\.|m\.|music\.)?youtube\.com/""" +
            """(?:watch\?(?:[^#]*&)?v=|shorts/|live/)|youtu\.be/)([\w-]{11})(?![\w-])"""
    )

    /** The address of the same video on youtube.com/tv; null for any other link. */
    fun onTv(url: String): String? =
        video.find(url)?.let { "https://www.youtube.com/tv#/watch?v=${it.groupValues[1]}" }
}
