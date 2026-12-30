package com.rusmotrim.app.desktop

import android.app.Application
import androidx.compose.runtime.mutableStateListOf

object DesktopContextHolder {
    @Volatile
    var appInstance: Application? = null

    fun requireApp(): Application =
        appInstance ?: error("Desktop RuSmotrimApp is not initialized yet")
}

object DesktopBackDispatcher {
    private val handlers = mutableStateListOf<() -> Unit>()

    fun register(onBack: () -> Unit): () -> Unit {
        handlers.add(onBack)
        return { handlers.remove(onBack) }
    }

    fun dispatchBack(): Boolean {
        val last = handlers.lastOrNull() ?: return false
        last.invoke()
        return true
    }
}
