package com.trident.telemetry.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Launcher-role helpers: whether this app is the active default Home launcher, plus the
 * system intents used to launch other apps and open the Home-settings chooser.
 *
 * SECURITY: every action that targets another app is guarded by [isSafePackage]. Even though
 * the package names we receive come from the trusted installed-app list, we re-validate the
 * format and confirm the app is really installed before firing an Intent. We also build the
 * "package:" URI with [Uri.fromParts] instead of string concatenation, so a malformed name
 * can never be injected into the URI.
 */
@Singleton
class LauncherRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val packageManager: PackageManager = context.packageManager

    /** True when this app is the current default HOME launcher. */
    fun isDefaultLauncher(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun homeSettingsAction(): String = Settings.ACTION_HOME_SETTINGS

    /** Launch another app by its package (used by the App Drawer / app rows). */
    fun launchApp(packageName: String): Boolean {
        if (!isSafePackage(packageName)) return false
        val launch = packageManager.getLaunchIntentForPackage(packageName) ?: return false
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launch)
            true
        }.getOrDefault(false)
    }

    /** Open the system "App info" screen for a package (App Info / Uninstall / cache). */
    fun openAppInfo(packageName: String) {
        if (!isSafePackage(packageName)) return
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.fromParts("package", packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    /** Request uninstall of a package via the system uninstaller dialog. */
    @Suppress("DEPRECATION")
    fun requestUninstall(packageName: String) {
        if (!isSafePackage(packageName)) return
        val intent = Intent(Intent.ACTION_DELETE)
            .setData(Uri.fromParts("package", packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    /**
     * Returns true only when [packageName] is a well-formed Android package name AND is
     * currently installed. This is the single safety gate for every outgoing app Intent.
     */
    private fun isSafePackage(packageName: String): Boolean {
        if (!PACKAGE_NAME_REGEX.matches(packageName)) return false
        return runCatching {
            packageManager.getApplicationInfo(packageName, 0)
            true
        }.getOrDefault(false)
    }

    private companion object {
        // e.g. "com.example.app" — a letter-led segment, at least one dot.
        val PACKAGE_NAME_REGEX = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+$")
    }
}
