package com.example.data.repository

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppLogLevel(val priority: Int, val label: String) {
    DEBUG(0, "DEBUG"),
    INFO(1, "INFO"),
    WARN(2, "WARN"),
    ERROR(3, "ERROR");

    companion object {
        fun fromName(value: String?): AppLogLevel =
            entries.find { it.name.equals(value?.trim(), ignoreCase = true) } ?: INFO
    }
}

data class AppLogEntry(
    val timestamp: String,
    val level: AppLogLevel,
    val tag: String,
    val message: String
) {
    fun formatLine(): String = "$timestamp | ${level.label} | $tag | $message"

    companion object {
        fun parseLine(line: String): AppLogEntry? {
            val parts = line.split(" | ", limit = 4)
            if (parts.size < 4) return null
            return AppLogEntry(
                timestamp = parts[0].trim(),
                level = AppLogLevel.fromName(parts[1]),
                tag = parts[2].trim(),
                message = parts[3]
            )
        }
    }
}

/**
 * Persistent application logger backed by the `logs` directory in app storage.
 * Supports enabling/disabling logging, configurable log levels, viewing, exporting, and clearing logs.
 */
class AppLogger(
    private val context: Context? = null,
    private val customLogsDir: File? = null
) {
    companion object {
        private const val PREFS_NAME = "habitflow_logs_prefs"
        private const val KEY_LOGS_ENABLED = "logs_enabled"
        private const val KEY_LOG_LEVEL = "log_level"
        private const val LOGS_FOLDER_NAME = "logs"
        private const val LOG_FILE_NAME = "habitflow.log"
        private const val MAX_STORED_ENTRIES = 500
    }

    private val lock = Any()
    private val diskWriterExecutor = java.util.concurrent.Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "habitflow-log-writer").apply { isDaemon = true }
    }

    private val _logsEnabled = MutableStateFlow(loadLogsEnabled())
    val logsEnabled: StateFlow<Boolean> = _logsEnabled.asStateFlow()

    private val _logLevel = MutableStateFlow(loadLogLevel())
    val logLevel: StateFlow<AppLogLevel> = _logLevel.asStateFlow()

    private val _entries = MutableStateFlow<List<AppLogEntry>>(emptyList())
    val entries: StateFlow<List<AppLogEntry>> = _entries.asStateFlow()

    init {
        loadLogsFromDisk()
    }

    fun getLogsDirectory(): File? {
        val dir = customLogsDir ?: context?.filesDir?.let { File(it, LOGS_FOLDER_NAME) } ?: return null
        if (!dir.exists()) {
            runCatching { dir.mkdirs() }
        }
        return dir
    }

    private fun getLogFile(): File? {
        val dir = getLogsDirectory() ?: return null
        return File(dir, LOG_FILE_NAME)
    }

    private fun loadLogsEnabled(): Boolean {
        val ctx = context ?: return true
        return runCatching {
            ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_LOGS_ENABLED, true)
        }.getOrDefault(true)
    }

    private fun loadLogLevel(): AppLogLevel {
        val ctx = context ?: return AppLogLevel.INFO
        return runCatching {
            val saved = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_LOG_LEVEL, AppLogLevel.INFO.name)
            AppLogLevel.fromName(saved)
        }.getOrDefault(AppLogLevel.INFO)
    }

    fun setLogsEnabled(enabled: Boolean) {
        _logsEnabled.value = enabled
        context?.let { ctx ->
            runCatching {
                ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putBoolean(KEY_LOGS_ENABLED, enabled)
                    .apply()
            }
        }
        if (enabled) {
            log(AppLogLevel.INFO, "Logs", "Application logging enabled (level: ${_logLevel.value.label}).")
        }
    }

    fun setLogLevel(level: AppLogLevel) {
        _logLevel.value = level
        context?.let { ctx ->
            runCatching {
                ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_LOG_LEVEL, level.name)
                    .apply()
            }
        }
        if (_logsEnabled.value) {
            log(AppLogLevel.INFO, "Logs", "Log level updated to ${level.label}.")
        }
    }

    fun d(tag: String, message: String) = log(AppLogLevel.DEBUG, tag, message)
    fun i(tag: String, message: String) = log(AppLogLevel.INFO, tag, message)
    fun w(tag: String, message: String) = log(AppLogLevel.WARN, tag, message)
    fun e(tag: String, message: String) = log(AppLogLevel.ERROR, tag, message)

    fun log(level: AppLogLevel, tag: String, message: String) {
        if (!_logsEnabled.value) return
        if (level.priority < _logLevel.value.priority) return

        val sanitizedTag = tag.replace("|", "/").replace("\n", " ").trim().ifEmpty { "App" }
        val sanitizedMsg = message.replace("\n", " ").trim()
        if (sanitizedMsg.isEmpty()) return

        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val entry = AppLogEntry(
            timestamp = timestamp,
            level = level,
            tag = sanitizedTag,
            message = sanitizedMsg
        )

        val snapshotToWrite: List<AppLogEntry>
        synchronized(lock) {
            val updated = (_entries.value + entry).takeLast(MAX_STORED_ENTRIES)
            _entries.value = updated
            snapshotToWrite = updated
        }
        if (customLogsDir != null) {
            writeEntriesToDisk(snapshotToWrite)
        } else {
            diskWriterExecutor.execute {
                synchronized(lock) {
                    writeEntriesToDisk(snapshotToWrite)
                }
            }
        }
    }

    fun loadLogsFromDisk() {
        synchronized(lock) {
            val file = getLogFile() ?: return
            if (!file.exists()) {
                _entries.value = emptyList()
                return
            }
            val parsed = runCatching {
                file.readLines(Charsets.UTF_8)
                    .mapNotNull { AppLogEntry.parseLine(it) }
                    .takeLast(MAX_STORED_ENTRIES)
            }.getOrDefault(emptyList())
            _entries.value = parsed
        }
    }

    fun clearLogs() {
        synchronized(lock) {
            _entries.value = emptyList()
            val dir = getLogsDirectory()
            if (dir != null && dir.exists()) {
                runCatching {
                    dir.listFiles()?.forEach { file ->
                        if (file.isFile && (file.name.endsWith(".log") || file.name.endsWith(".txt"))) {
                            file.writeText("", Charsets.UTF_8)
                        }
                    }
                }
            }
        }
    }

    fun exportLogsText(): String {
        val currentEntries = _entries.value
        val header = buildString {
            appendLine("# HabitFlow Application Logs")
            appendLine("# Exported: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())}")
            appendLine("# Logging Enabled: ${_logsEnabled.value} | Minimum Level: ${_logLevel.value.label}")
            appendLine("# Entries: ${currentEntries.size}")
            appendLine("# Format: TIMESTAMP | LEVEL | TAG | MESSAGE")
            appendLine()
        }
        if (currentEntries.isEmpty()) {
            return header + "(No log entries recorded)"
        }
        return header + currentEntries.joinToString("\n") { it.formatLine() }
    }

    private fun writeEntriesToDisk(entries: List<AppLogEntry>) {
        val file = getLogFile() ?: return
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(entries.joinToString("\n") { it.formatLine() }, Charsets.UTF_8)
        }
    }
}
