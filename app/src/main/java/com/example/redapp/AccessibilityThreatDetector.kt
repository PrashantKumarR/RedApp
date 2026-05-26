package com.example.redapp

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager

class AccessibilityThreatDetector @JvmOverloads constructor(
    private val context: Context,
    private val config: DetectorConfig = DetectorConfig(),
) {

    companion object {
        private const val TAG = "AccessibilityThreat"
        private const val PLAY_STORE_PACKAGE = "com.android.vending"
    }

    private val accessibilityManager =
        context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager

    fun scan(): List<ServiceThreat> {
        val enabledServices = accessibilityManager.getEnabledAccessibilityServiceList(
            AccessibilityServiceInfo.FEEDBACK_ALL_MASK
        )

        if (enabledServices.isEmpty()) {
            Log.d(TAG, "No enabled accessibility services detected")
            return emptyList()
        }

        val threats = mutableListOf<ServiceThreat>()

        enabledServices.forEach { service ->
            val resolveInfo = service.resolveInfo ?: return@forEach
            val serviceInfo = resolveInfo.serviceInfo ?: return@forEach

            val packageName = serviceInfo.packageName
            val serviceName = serviceInfo.name
            val label = resolveInfo.loadLabel(context.packageManager).toString()
            val description = try {
                service.loadDescription(context.packageManager)
            } catch (e: Exception) {
                ""
            }

            val eventTypes = service.eventTypes

            val watchesAppSwitch =
                eventTypes and AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED != 0

            val isSystemApp = isSystemApp(packageName)
            val installer = getInstallerPackage(packageName)
            val sideloaded = installer == null || installer != PLAY_STORE_PACKAGE
            val trusted = config.trustedPackages.contains(packageName)
            val shouldKillApplication = !trusted && !isSystemApp && sideloaded

            if (!trusted) {
                logService(
                    packageName,
                    serviceName,
                    label,
                    description,
                    eventTypes,
                    installer,
                    isSystemApp,
                    sideloaded,
                )
            }

            if (!trusted) {
                threats.add(
                    ServiceThreat(
                        packageName = packageName,
                        serviceName = serviceName,
                        label = label,
                        description = description,
                        watchesAppSwitch = watchesAppSwitch,
                        shouldKillApplication = shouldKillApplication,
                        isSystemApp = isSystemApp,
                        sideloaded = sideloaded,
                    )
                )
            }
        }

        return threats
    }

    fun registerAccessibilityStateListener(onChanged: Runnable) {
        accessibilityManager.addAccessibilityStateChangeListener {
            Log.w(TAG, "Accessibility state changed")
            onChanged.run()
        }
    }

    private fun isSystemApp(packageName: String): Boolean {
        return try {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                    (info.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
        } catch (e: Exception) {
            false
        }
    }

    private fun getInstallerPackage(packageName: String): String? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.packageManager.getInstallSourceInfo(packageName).installingPackageName
            } else {
                TODO("VERSION.SDK_INT < R")
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun logService(
        packageName: String,
        serviceName: String,
        label: String,
        description: String,
        eventTypes: Int,
        installer: String?,
        systemApp: Boolean,
        sideloaded: Boolean,
    ) {
        Log.e(
            TAG,
            Exception(
                """
                        ----------------------------------------
                        Package: $packageName
                        Service: $serviceName
                        Label: $label
                        Description: $description
                        EventTypes: $eventTypes
                        Installer: $installer
                        SystemApp: $systemApp
                        Sideloaded: $sideloaded
                        ----------------------------------------
                        """.trimIndent()
            ).toString()
        )
    }
}

data class ServiceThreat(
    val packageName: String,
    val serviceName: String,
    val label: String,
    val description: String,
    val watchesAppSwitch: Boolean,
    val shouldKillApplication: Boolean = false,
    val isSystemApp: Boolean = false,
    val sideloaded: Boolean = false,
)

data class DetectorConfig(
    val trustedPackages: Set<String> = setOf(
        "com.google.android.marvin.talkback",
        "com.android.switchaccess",
        "com.samsung.accessibility"
    ),
)

