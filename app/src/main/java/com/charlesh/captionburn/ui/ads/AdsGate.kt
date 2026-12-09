package com.charlesh.captionburn.ui.ads

import android.content.Context
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Ads load only after Google's consent flow says ads may be requested. */
object AdsGate {
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    fun initialize(context: Context) {
        MobileAds.initialize(context.applicationContext) { _ready.value = true }
    }
}
