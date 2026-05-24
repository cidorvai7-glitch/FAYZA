package com.fayza.assistant.utils

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * Utility helpers for runtime permission management and special-permission checks.
 */
object PermissionUtils {

    // ─── Required runtime permissions ─────────────────────────────────────────

    val REQUIRED_PERMISSIONS: Array<String> = buildList {
        add(Manifest.permission.RECORD_AUDIO)
        add(Manifest.permission.READ_CONTACTS)
        add(Manifest.permission.CALL_PHONE)
        add(Manifest.permission.SEND_SMS)
        add(Manifest.permission.READ_PHONE_STATE)
        add(Manifest.permission.CAMERA)          // flashlight
        add(Manifest.permission.CHANGE_NETWORK_STATE)
        add(Manifest.permission.BLUETOOTH_CONNECT.takeIf {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        } ?: Manifest.permission.BLUETOOTH)
        add(Manifest.permission.FOREGROUND_SERVICE)
        add(Manifest.permission.RECEIVE_BOOT_COMPLETED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }.filterNotNull().toTypedArray()

    // ─── Check ────────────────────────────────────────────────────────────────

    /**
     * Returns true only if ALL required runtime permissions are granted.
     */
    fun checkPermissions(context: Context): Boolean =
        REQUIRED_PERMISSIONS.all { permission ->
            ContextCompat.checkSelfPermission(context, permission) ==
                    PackageManager.PERMISSION_GRANTED
        }

    /**
     * Returns a list of permissions that have NOT yet been granted.
     */
    fun getMissingPermissions(context: Context): List<String> =
        REQUIRED_PERMISSIONS.filter { permission ->
            ContextCompat.checkSelfPermission(context, permission) !=
                    PackageManager.PERMISSION_GRANTED
        }

    // ─── Request ──────────────────────────────────────────────────────────────

    /**
     * Requests all permissions that are not yet granted.
     *
     * @param activity    The calling [Activity].
     * @param requestCode An integer request code used to match the result in
     *                    [Activity.onRequestPermissionsResult].
     */
    fun requestPermissions(activity: Activity, requestCode: Int = REQUEST_CODE_ALL) {
        val missing = getMissingPermissions(activity)
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(
                activity,
                missing.toTypedArray(),
                requestCode
            )
        }
    }

    /**
     * Checks whether a specific single permission is granted.
     */
    fun isPermissionGranted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) ==
                PackageManager.PERMISSION_GRANTED

    // ─── Accessibility ────────────────────────────────────────────────────────

    /**
     * Returns true if an [android.accessibilityservice.AccessibilityService] with
     * the given [serviceClass] is currently enabled for this package.
     *
     * Pass the class of your Accessibility service, e.g.:
     *   `isAccessibilityEnabled(context, HadiaAccessibilityService::class.java)`
     *
     * If [serviceClass] is null, returns true if ANY accessibility service for
     * this application is enabled.
     */
    fun isAccessibilityEnabled(
        context: Context,
        serviceClass: Class<*>? = null
    ): Boolean {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE)
                as? AccessibilityManager ?: return false

        val enabledServices = am.getEnabledAccessibilityServiceList(
            AccessibilityServiceInfo.FEEDBACK_ALL_MASK
        )

        return if (serviceClass != null) {
            val targetComponent = ComponentName(context, serviceClass)
            enabledServices.any { info ->
                info.resolveInfo.serviceInfo.let { si ->
                    ComponentName(si.packageName, si.name) == targetComponent
                }
            }
        } else {
            enabledServices.any { info ->
                info.resolveInfo.serviceInfo.packageName == context.packageName
            }
        }
    }

    /**
     * Opens the Accessibility settings screen so the user can enable the service.
     */
    fun openAccessibilitySettings(context: Context) {
        val intent = android.content.Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        intent.flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
        context.startActivity(intent)
    }

    // ─── Overlay (System Alert Window) ────────────────────────────────────────

    /**
     * Returns true if the app has been granted the
     * [Settings.ACTION_MANAGE_OVERLAY_PERMISSION] ("draw over other apps") permission.
     *
     * Always returns true on API < 23 where the permission is granted at install time.
     */
    fun isOverlayPermissionGranted(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }

    /**
     * Opens the system screen where the user can grant the overlay permission.
     */
    fun requestOverlayPermission(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            !Settings.canDrawOverlays(context)
        ) {
            val intent = android.content.Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
            intent.flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
            context.startActivity(intent)
        }
    }

    // ─── Constants ────────────────────────────────────────────────────────────

    const val REQUEST_CODE_ALL = 1000
}
