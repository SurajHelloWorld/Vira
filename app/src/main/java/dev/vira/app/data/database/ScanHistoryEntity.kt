package dev.vira.app.data.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "scan_history",
    indices = [
        Index(value = ["sha256"], unique = true),
        Index(value = ["scannedAtEpochMs"])
    ]
)
data class ScanHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sha256: String,
    val fileName: String,
    val fileSizeBytes: Long?,
    val fileType: String?,
    val malicious: Int,
    val suspicious: Int,
    val harmless: Int,
    val undetected: Int,
    val timeout: Int,
    val confirmedTimeout: Int,
    val failure: Int,
    val typeUnsupported: Int,
    val scannedAtEpochMs: Long,
    val lastAnalysisEpochSec: Long?,
    val reportId: String,
    val cachedReportJson: String
)
