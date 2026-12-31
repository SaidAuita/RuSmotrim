package android.view

import java.awt.event.KeyEvent as AwtKeyEvent

class KeyEvent(
    val action: Int,
    val keyCode: Int,
    val repeatCount: Int = 0,
    val scanCode: Int = 0,
) {
    companion object {
        const val ACTION_DOWN = 0
        const val ACTION_UP = 1

        const val KEYCODE_HOME = 3
        const val KEYCODE_BACK = 4
        const val KEYCODE_DPAD_UP = 19
        const val KEYCODE_DPAD_DOWN = 20
        const val KEYCODE_DPAD_LEFT = 21
        const val KEYCODE_DPAD_RIGHT = 22
        const val KEYCODE_DPAD_CENTER = 23
        const val KEYCODE_VOLUME_UP = 24
        const val KEYCODE_VOLUME_DOWN = 25
        const val KEYCODE_SPACE = 62
        const val KEYCODE_ENTER = 66
        const val KEYCODE_DEL = 67
        const val KEYCODE_MENU = 82
        const val KEYCODE_ESCAPE = 111
        const val KEYCODE_F9 = 139
        const val KEYCODE_F10 = 140
        const val KEYCODE_F11 = 141
        const val KEYCODE_F12 = 142
        const val KEYCODE_NUMPAD_ENTER = 160
        const val KEYCODE_VOLUME_MUTE = 164
        const val KEYCODE_PROG_RED = 183
        const val KEYCODE_PROG_GREEN = 184
        const val KEYCODE_PROG_YELLOW = 185
        const val KEYCODE_PROG_BLUE = 186
    }
}

object DesktopKeyEventBridge {
    @JvmStatic
    fun actionOf(nativeEvent: Any?): Int = when (nativeEvent) {
        is KeyEvent -> nativeEvent.action
        is AwtKeyEvent -> when (nativeEvent.id) {
            AwtKeyEvent.KEY_PRESSED -> KeyEvent.ACTION_DOWN
            AwtKeyEvent.KEY_RELEASED -> KeyEvent.ACTION_UP
            else -> -1
        }
        else -> -1
    }

    @JvmStatic
    fun keyCodeOf(nativeEvent: Any?): Int = when (nativeEvent) {
        is KeyEvent -> nativeEvent.keyCode
        is AwtKeyEvent -> when (nativeEvent.keyCode) {
            AwtKeyEvent.VK_UP -> KeyEvent.KEYCODE_DPAD_UP
            AwtKeyEvent.VK_DOWN -> KeyEvent.KEYCODE_DPAD_DOWN
            AwtKeyEvent.VK_LEFT -> KeyEvent.KEYCODE_DPAD_LEFT
            AwtKeyEvent.VK_RIGHT -> KeyEvent.KEYCODE_DPAD_RIGHT
            AwtKeyEvent.VK_ENTER -> KeyEvent.KEYCODE_DPAD_CENTER
            AwtKeyEvent.VK_ESCAPE -> KeyEvent.KEYCODE_BACK
            AwtKeyEvent.VK_SPACE -> KeyEvent.KEYCODE_SPACE
            AwtKeyEvent.VK_F9 -> KeyEvent.KEYCODE_F9
            AwtKeyEvent.VK_F10 -> KeyEvent.KEYCODE_F10
            AwtKeyEvent.VK_F11 -> KeyEvent.KEYCODE_F11
            AwtKeyEvent.VK_F12 -> KeyEvent.KEYCODE_F12
            else -> nativeEvent.keyCode
        }
        else -> 0
    }
}
