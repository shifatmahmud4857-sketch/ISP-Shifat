package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class BillBackupPayload(
    val schemaVersion: Int = 4,
    val appName: String = "Bill Collect",
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val bills: List<BillRecordEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val reminders: List<BillReminderEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val expenseAuditLogs: List<ExpenseAuditLogEntity> = emptyList()
)

class BackupManager(private val context: Context) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val adapter = moshi.adapter(BillBackupPayload::class.java).indent("  ")

    private val backupsDir: File
        get() = File(context.filesDir, "backups").apply { if (!exists()) mkdirs() }

    private fun serialize(payload: BillBackupPayload): String = adapter.toJson(payload)

    private fun deserialize(json: String): BillBackupPayload? = runCatching {
        adapter.fromJson(json)
    }.getOrNull()

    suspend fun writeToUri(uri: Uri, payload: BillBackupPayload): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val json = serialize(payload)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Cannot open destination file.")
            Unit
        }
    }

    suspend fun readFromUri(uri: Uri): Result<BillBackupPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val json = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            } ?: error("Cannot open selected backup file.")
            deserialize(json) ?: error("Invalid backup file format.")
        }
    }

    suspend fun createShareableFile(payload: BillBackupPayload): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(backupsDir, "bill_collect_backup_${DateUtils.formatDateIso(DateUtils.todayEpochDay())}.json")
            file.writeText(serialize(payload), Charsets.UTF_8)
            file
        }
    }

    fun shareFile(file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}
