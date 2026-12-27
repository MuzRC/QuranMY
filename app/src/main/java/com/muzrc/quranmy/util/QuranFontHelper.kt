package com.muzrc.quranmy.util

import android.content.Context
import android.graphics.Typeface

object QuranFontHelper {

    @Volatile
    private var cachedTypeface: Typeface? = null
    @Volatile
    private var attemptedLoad: Boolean = false

    fun getArabicTypeface(context: Context): Typeface {
        cachedTypeface?.let { return it }
        if (!attemptedLoad) {
            synchronized(this) {
                if (!attemptedLoad) {
                    attemptedLoad = true
                    cachedTypeface = try {
                        Typeface.createFromAsset(context.applicationContext.assets, "fonts/uthmanic_hafs.ttf")
                    } catch (_: Exception) {
                        null
                    }
                }
            }
        }
        return cachedTypeface ?: Typeface.SERIF
    }
}
