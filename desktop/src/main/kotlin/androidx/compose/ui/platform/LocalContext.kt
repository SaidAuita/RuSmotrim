package androidx.compose.ui.platform

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import com.rusmotrim.app.desktop.DesktopContextHolder

val LocalContext = staticCompositionLocalOf<Context> {
    DesktopContextHolder.requireApp()
}
