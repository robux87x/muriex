package com.example.audio

enum class RepeatMode {
    AUTO_NEXT,
    REPEAT_ALL,
    REPEAT_ONE,
    ;

    fun next(): RepeatMode = when (this) {
        AUTO_NEXT -> REPEAT_ALL
        REPEAT_ALL -> REPEAT_ONE
        REPEAT_ONE -> AUTO_NEXT
    }
}
