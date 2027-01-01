package com.example.aichat

import android.app.Application
import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.util.Date

/**
 * Keeps the stack trace of the last uncaught crash in filesDir/crash_last.txt,
 * so it can be read and copied from Settings after the app restarts.
 */
object CrashLog {
    private const val FILE_NAME = "crash_last.txt"

    /** Call once from Application.onCreate. The previous handler still runs afterwards. */
    fun install(app: Application) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                val trace = StringWriter().also { error.printStackTrace(PrintWriter(it)) }.toString()
                val report = buildString {
                    append("Время: ").append(Date()).append('\n')
                    append("Поток: ").append(thread.name).append('\n')
                    append("Версия: ").append(BuildConfig.VERSION_NAME)
                        .append(" (build ").append(BuildConfig.VERSION_CODE).append(")\n\n")
                    append(trace)
                }
                File(app.filesDir, FILE_NAME).writeText(report, Charsets.UTF_8)
            } catch (_: Throwable) {
                // Writing the report must never hide the original crash.
            }
            previous?.uncaughtException(thread, error)
        }
    }

    /**
     * Records a handled error (not a crash) after what is already in the file, so an earlier report is kept.
     * Never throws.
     */
    fun note(context: Context, title: String, error: Throwable) {
        runCatching {
            val file = File(context.filesDir, FILE_NAME)
            val trace = StringWriter().also { error.printStackTrace(PrintWriter(it)) }.toString()
            val entry = buildString {
                append("Время: ").append(Date()).append('\n')
                append("Ошибка: ").append(title).append('\n')
                append("Версия: ").append(BuildConfig.VERSION_NAME)
                    .append(" (build ").append(BuildConfig.VERSION_CODE).append(")\n\n")
                append(trace)
            }
            val previous = if (file.exists()) file.readText(Charsets.UTF_8) else ""
            val text = if (previous.isBlank()) entry else previous + "\n----\n" + entry
            file.writeText(text.takeLast(20_000), Charsets.UTF_8)
        }
    }

    /** Text of the last crash, or null if there was none (or it was cleared). */
    fun read(context: Context): String? =
        File(context.filesDir, FILE_NAME).takeIf { it.exists() }?.readText(Charsets.UTF_8)

    fun clear(context: Context) {
        File(context.filesDir, FILE_NAME).delete()
    }
}
