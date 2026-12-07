package com.encrypteddns.app.utils

import android.content.Context
import android.os.Build
import com.encrypteddns.app.BuildConfig
import timber.log.Timber
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

/**
 * On-device crash log capture.
 *
 * Crash reports are written to the app's private cache directory and never leave the
 * device on their own. Users can inspect them from the diagnostic log export, and
 * nothing is transmitted anywhere by the app.
 */
object CrashReportingManager {

    private const val CRASH_DIR = "crash_reports"
    private const val MAX_STORED_REPORTS = 10
    private const val MAX_STACK_CHARS = 64 * 1024

    private val installed = AtomicBoolean(false)

    @Volatile
    private var previousHandler: Thread.UncaughtExceptionHandler? = null

    @Volatile
    private var appContext: Context? = null

    /** Turns local crash capture on or off. Safe to call from any thread. */
    fun setEnabled(context: Context, enabled: Boolean) {
        appContext = context.applicationContext
        if (enabled) {
            install()
        } else {
            uninstall()
        }
    }

    /** Returns the stored crash reports, newest first. */
    fun storedReports(context: Context): List<File> {
        val dir = crashDir(context)
        return dir.listFiles { file -> file.isFile && file.name.endsWith(".txt") }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    fun deleteStoredReports(context: Context) {
        runCatching { crashDir(context).deleteRecursively() }
    }

    private fun install() {
        if (!installed.compareAndSet(false, true)) return
        previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { writeReport(thread, throwable) }
            val delegate = previousHandler
            if (delegate != null) {
                delegate.uncaughtException(thread, throwable)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(10)
            }
        }
        Timber.i("Local crash reporting has been ENABLED.")
    }

    private fun uninstall() {
        if (!installed.compareAndSet(true, false)) return
        Thread.setDefaultUncaughtExceptionHandler(previousHandler)
        previousHandler = null
        Timber.i("Local crash reporting has been DISABLED by user.")
    }

    private fun writeReport(thread: Thread, throwable: Throwable) {
        val context = appContext ?: return
        val stack = StringWriter().also { writer ->
            throwable.printStackTrace(PrintWriter(writer))
        }.toString().take(MAX_STACK_CHARS)

        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val header = buildString {
            appendLine("Encrypted DNS crash report")
            appendLine("time: $timestamp")
            appendLine("version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("thread: ${thread.name}")
            appendLine()
        }

        val dir = crashDir(context)
        if (!dir.exists() && !dir.mkdirs()) return

        val fileName = "crash-${System.currentTimeMillis()}.txt"
        File(dir, fileName).writeText(header + stack, Charsets.UTF_8)

        storedReports(context).drop(MAX_STORED_REPORTS).forEach { runCatching { it.delete() } }
    }

    private fun crashDir(context: Context): File = File(context.cacheDir, CRASH_DIR)
}
