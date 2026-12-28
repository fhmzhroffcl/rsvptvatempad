package com.tempadrsvp.eink.eink

import android.util.Log
import android.view.View
import java.lang.reflect.Method

/**
 * Reflection-guarded Rockchip / vendor e-ink refresh helper.
 *
 * Mirrors KOReader android-luajit-launcher patterns:
 * - RK30xx: View.requestEpdMode(View$EINK_MODE, boolean)
 * - RK33xx: View.setByEinkUpdateMode(int)
 * - RK35xx: EinkManager.sendOneFullFrame()
 *
 * Every call is wrapped so a missing vendor API never crashes on XTEINK S4.
 */
class EinkController {

    enum class Mode { PARTIAL, FULL }

    private var probed = false
    private var requestEpdMode: Method? = null
    private var einkEnum: Class<*>? = null
    private var setByEinkUpdateMode: Method? = null
    private var einkManagerClass: Class<*>? = null

    var enabled: Boolean = true

    fun apply(view: View, mode: Mode) {
        if (!enabled) {
            view.invalidate()
            return
        }
        probe()
        val ok = when (mode) {
            Mode.PARTIAL -> requestPartial(view)
            Mode.FULL -> requestFull(view)
        }
        if (!ok) {
            // Software fallback: the caller still invalidates the view.
            view.invalidate()
        }
    }

    private fun probe() {
        if (probed) return
        probed = true
        try {
            einkEnum = Class.forName("android.view.View\$EINK_MODE")
            requestEpdMode = View::class.java.getMethod(
                "requestEpdMode",
                einkEnum,
                Boolean::class.javaPrimitiveType
            )
        } catch (e: Throwable) {
            Log.i(TAG, "requestEpdMode unavailable: $e")
        }
        try {
            setByEinkUpdateMode = View::class.java.getMethod(
                "setByEinkUpdateMode",
                Integer.TYPE
            )
        } catch (e: Throwable) {
            Log.i(TAG, "setByEinkUpdateMode unavailable: $e")
        }
        try {
            einkManagerClass = Class.forName("android.os.EinkManager")
        } catch (e: Throwable) {
            try {
                einkManagerClass = Class.forName("android.os.EinkPW")
            } catch (e2: Throwable) {
                Log.i(TAG, "EinkManager/EinkPW unavailable: $e2")
            }
        }
    }

    private fun requestPartial(view: View): Boolean {
        if (invokeRequestEpdMode(view, arrayOf("EPD_A2", "EPD_PART", "EPD_DU", "EPD_AUTO"))) return true
        if (invokeSetByMode(view, 2) || invokeSetByMode(view, 3)) return true
        return invokeEinkManager(view, full = false)
    }

    private fun requestFull(view: View): Boolean {
        if (invokeRequestEpdMode(view, arrayOf("EPD_FULL", "EPD_FULL_GC16", "EPD_RESET"))) return true
        if (invokeSetByMode(view, 1) || invokeSetByMode(view, 11)) return true
        return invokeEinkManager(view, full = true)
    }

    private fun invokeRequestEpdMode(view: View, names: Array<String>): Boolean {
        val method = requestEpdMode ?: return false
        val enumClass = einkEnum ?: return false
        val constants = enumClass.enumConstants ?: return false
        for (name in names) {
            val constant = constants.firstOrNull { (it as Enum<*>).name == name } ?: continue
            try {
                method.invoke(view, constant, true)
                return true
            } catch (_: Throwable) {
            }
        }
        return false
    }

    private fun invokeSetByMode(view: View, mode: Int): Boolean {
        val method = setByEinkUpdateMode ?: return false
        return try {
            method.invoke(view, mode)
            true
        } catch (_: Throwable) {
            try {
                method.invoke(null, mode)
                true
            } catch (_: Throwable) {
                false
            }
        }
    }

    private fun invokeEinkManager(view: View, full: Boolean): Boolean {
        val clazz = einkManagerClass ?: return false
        return try {
            val mgr = view.context.getSystemService("eink") ?: return false
            if (full) {
                try {
                    clazz.getDeclaredMethod("sendOneFullFrame").invoke(mgr)
                    return true
                } catch (_: Throwable) {
                }
            }
            try {
                clazz.getDeclaredMethod("setMode", String::class.java)
                    .invoke(mgr, if (full) "2" else "14")
                true
            } catch (_: Throwable) {
                false
            }
        } catch (_: Throwable) {
            false
        }
    }

    companion object {
        private const val TAG = "TemPadEPD"
    }
}
