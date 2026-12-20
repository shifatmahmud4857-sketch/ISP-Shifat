package com.example.data

import android.content.Context
import android.net.Uri
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class BackupPayload(
    val schemaVersion: Int = 1,
    val appName: String = "ISP Billing Manager",
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val businessName: String = "",
    val customers: List<CustomerEntity> = emptyList(),
    val payments: List<PaymentEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList()
)

class BackupManager(private val context: Context) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val adapter = moshi.adapter(BackupPayload::class.java).indent("  ")

    private val backupsDir: File
        get() = File(context.filesDir, "backups").apply { if (!exists()) mkdirs() }

    private val autoBackupFile: File
        get() = File(backupsDir, "auto_backup_latest.json")

    fun serialize(payload: BackupPayload): String = adapter.toJson(payload)

    fun deserialize(json: String): BackupPayload? = runCatching {
        adapter.fromJson(json)
    }.getOrNull()

    suspend fun saveAutoBackup(payload: BackupPayload): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val json = serialize(payload)
            autoBackupFile.writeText(json, Charsets.UTF_8)
            autoBackupFile
        }
    }

    fun findExistingAutoBackup(): File? = autoBackupFile.takeIf { it.exists() && it.length() > 0L }

    suspend fun readAutoBackup(): Result<BackupPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val file = autoBackupFile
            require(file.exists()) { "No automatic backup found yet." }
            val json = file.readText(Charsets.UTF_8)
            deserialize(json) ?: error("Backup file could not be parsed.")
        }
    }

    suspend fun writeToUri(uri: Uri, payload: BackupPayload): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val json = serialize(payload)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Unable to open destination file.")
            Unit
        }
    }

    suspend fun readFromUri(uri: Uri): Result<BackupPayload> = withContext(Dispatchers.IO) {
        runCatching {
            val json = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            } ?: error("Unable to open selected backup file.")
            deserialize(json) ?: error("Invalid backup file format.")
        }
    }

    suspend fun createShareableBackupFile(payload: BackupPayload): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(backupsDir, "isp_backup_${DateUtils.formatDateIso(DateUtils.todayEpochDay())}.json")
            file.writeText(serialize(payload), Charsets.UTF_8)
            file
        }
    }
}
