package com.trident.telemetry.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.trident.telemetry.data.local.TelemetryDatabase
import com.trident.telemetry.data.local.entity.SystemEventLogEntity
import com.trident.telemetry.data.local.entity.SystemEventType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Persists an audit entry into Room whenever a package is installed, updated, or uninstalled.
 *
 * Declared in the manifest, so the system can deliver these even when the app is not running.
 * Uses [BroadcastReceiver.goAsync] to finish the DB write off the main thread.
 */
class PackageLifecycleReceiver : BroadcastReceiver() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val packageName = intent.data?.schemeSpecificPart ?: return
        // EXTRA_REPLACING distinguishes a true uninstall from the removal half of an update.
        val isReplacing = intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)

        val eventType = when (action) {
            Intent.ACTION_PACKAGE_ADDED -> if (isReplacing) null else SystemEventType.INSTALL
            Intent.ACTION_PACKAGE_REPLACED -> SystemEventType.UPDATE
            Intent.ACTION_PACKAGE_REMOVED,
            Intent.ACTION_PACKAGE_FULLY_REMOVED -> if (isReplacing) null else SystemEventType.UNINSTALL
            else -> null
        } ?: return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val appName = resolveAppName(appContext, packageName)

        scope.launch {
            try {
                val dao = TelemetryDatabase.getInstance(appContext).systemEventLogDao()
                dao.insert(
                    SystemEventLogEntity(
                        eventType = eventType.name,
                        packageName = packageName,
                        title = "${eventType.label}: $appName",
                        details = packageName,
                        timestampMillis = System.currentTimeMillis()
                    )
                )
            } catch (e: Exception) {
                // Swallow — a failed audit write must never crash the broadcast pipeline.
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun resolveAppName(context: Context, packageName: String): String {
        return try {
            val pm = context.packageManager
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            // On uninstall the app is already gone; fall back to the package name.
            packageName
        } catch (e: Exception) {
            packageName
        }
    }
}
