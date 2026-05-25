package com.example.redapp

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityManager
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import android.text.method.ScrollingMovementMethod
import android.util.Log

class RedDisplayActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_red_display)

        val textView = findViewById<TextView>(R.id.textView)
        textView.movementMethod = ScrollingMovementMethod()
        
        displayDangerousApps(textView)
    }

    private fun displayDangerousApps(textView: TextView) {
        val dangerousApps = mutableSetOf<String>()

        // 1. Detect Enabled Accessibility Services
        val am = getSystemService(ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        for (service in enabledServices) {
            val pkg = service.resolveInfo.serviceInfo.packageName
            if (!isSystemPackage(pkg)) {
                dangerousApps.add("$pkg (Active Accessibility Service)")
            }
        }

        // 2. Detect Apps with Overlay Permission (SYSTEM_ALERT_WINDOW)
        val pm = packageManager
        val packagesWithOverlay = pm.getPackagesHoldingPermissions(
            arrayOf(android.Manifest.permission.SYSTEM_ALERT_WINDOW), 0
        )
        for (pkg in packagesWithOverlay) {
            if (!isSystemPackage(pkg.packageName)) {
                if (hasOverlayPermission(pkg.packageName)) {
                    dangerousApps.add("${pkg.packageName} (Overlay Permission Granted)")
                }
            }
        }

        // Display results
        if (dangerousApps.isEmpty()) {
            textView.text = "No potentially dangerous apps detected."
        } else {
            val sb = StringBuilder("Potential Attackers Detected:\n\n")
            dangerousApps.forEach { sb.append("• $it\n") }
            textView.text = sb.toString()
            Log.d("RedDisplayActivity", "Dangerous apps detected: ${dangerousApps.joinToString(",\n")}")
        }
    }

    private fun hasOverlayPermission(packageName: String): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW, 
                packageManager.getPackageUid(packageName, 0), packageName)
        } else {
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW, 
                packageManager.getPackageUid(packageName, 0), packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    private fun isSystemPackage(packageName: String): Boolean {
        if (packageName == "com.example.redapp") return true
        return try {
            val ai = packageManager.getApplicationInfo(packageName, 0)
            (ai.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0 ||
            packageName.startsWith("com.google.android.accessibility")
        } catch (e: Exception) { false }
    }
}
