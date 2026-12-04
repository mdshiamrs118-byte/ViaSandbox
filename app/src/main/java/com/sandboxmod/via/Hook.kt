package com.sandboxmod.via

import android.app.Application
import android.app.Instrumentation
import android.webkit.WebView
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XSharedPreferences
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage

class Hook : IXposedHookLoadPackage {

    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        if (lpparam.packageName != "mark.via.gp" && lpparam.packageName != "mark.via") return

        val prefs = XSharedPreferences(MODULE_PKG, PREFS)
        prefs.makeWorldReadable()
        prefs.reload()
        val id = prefs.getInt(KEY_SANDBOX, 1)

        // Runs before the app's own Application.onCreate, so before any WebView exists.
        XposedHelpers.findAndHookMethod(
            Instrumentation::class.java,
            "callApplicationOnCreate",
            Application::class.java,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    try {
                        WebView.setDataDirectorySuffix("sb_$id")
                        XposedBridge.log("ViaSandbox: using sandbox $id in ${lpparam.processName}")
                    } catch (t: Throwable) {
                        XposedBridge.log("ViaSandbox: failed to set suffix: $t")
                    }
                }
            }
        )
    }

    companion object {
        const val MODULE_PKG = "com.sandboxmod.via"
        const val PREFS = "cfg"
        const val KEY_SANDBOX = "sandbox"
    }
}
