package com.alikiyak.gecemodu

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast

/**
 * Kumanda tuşlarını sistemden ÖNCE görür (Netflix/YouTube/Ayarlar gibi
 * sistemin yakaladığı tuşlar dahil). Öğrenme modunda basılan tuşu kaydeder,
 * normalde sadece seçilen tuşu yakalar; diğer her şeyi olduğu gibi geçirir.
 */
class KeyService : AccessibilityService() {

    companion object {
        @Volatile var instance: KeyService? = null
        /** Tuş öğrenilince arayüzü güncellemek için */
        @Volatile var onLearned: (() -> Unit)? = null

        val forbidden = setOf(
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_HOME, KeyEvent.KEYCODE_POWER,
            KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_BACK
        )

        fun keyName(code: Int) = KeyEvent.keyCodeToString(code).removePrefix("KEYCODE_")
    }

    private val main = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode

        if (Prefs.learning) {
            if (code == KeyEvent.KEYCODE_BACK) {
                // Geri: öğrenmeyi iptal et (tuşu uygulamaya da bırak)
                if (event.action == KeyEvent.ACTION_DOWN) {
                    Prefs.learning = false
                    main.post { onLearned?.invoke() }
                }
                return false
            }
            if (code in forbidden) return false   // gezinme tuşları normal çalışsın
            if (event.action == KeyEvent.ACTION_DOWN) {
                Prefs.setHotkey(this, code)
                Prefs.learning = false
                main.post {
                    Toast.makeText(this, "Kısayol tuşu: ${keyName(code)}", Toast.LENGTH_LONG).show()
                    onLearned?.invoke()
                }
            }
            return true
        }

        val hk = Prefs.hotkey(this)
        if (hk <= 0 || code != hk) return false
        if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) {
            OverlayService.send(this, OverlayService.ACTION_CYCLE)
        }
        return true // tuşu tüket (alttaki uygulamaya / sisteme gitmesin)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
}
