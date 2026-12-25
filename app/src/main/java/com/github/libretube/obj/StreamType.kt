package com.github.libretube.obj

enum class StreamType {
    /**
     * Live broadcast streams.
     */
    LIVE,

    /**
     * Livestream recordings remain classified as non-VOD content during the
     * while they are processed into regular videos.
     */
    POST_LIVE,

    /**
     * Video On Demand.
     */
    VOD
}