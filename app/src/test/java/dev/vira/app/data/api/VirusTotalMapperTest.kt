package dev.vira.app.data.api

import dev.vira.app.data.api.dto.VtAnalysisObject
import dev.vira.app.data.api.dto.VtDataResponse
import dev.vira.app.data.api.dto.VtFileObject
import dev.vira.app.domain.model.AnalysisStatus
import dev.vira.app.domain.model.DetectionCategory
import dev.vira.app.domain.model.ScanVerdict
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class VirusTotalMapperTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    @Test
    fun mapFileObject_parsesStatsEnginesMetadataAndSortsFlaggedFirst() {
        val sampleJson = """
            {
              "data": {
                "id": "275a021bbfb6489e54d471899f7db9d1663fc695ec2fe2a2c4538aabf651fd0f",
                "type": "file",
                "attributes": {
                  "sha256": "275a021bbfb6489e54d471899f7db9d1663fc695ec2fe2a2c4538aabf651fd0f",
                  "sha1": "3395856ce81f2b7382dee72602f798b642f14140",
                  "md5": "44d88612fea8a8f36de82e1278abb02f",
                  "size": 68,
                  "meaningful_name": "eicar.com.txt",
                  "type_description": "Text",
                  "times_submitted": 1000,
                  "reputation": -12,
                  "first_submission_date": 1600000000,
                  "last_analysis_date": 1700000000,
                  "popular_threat_classification": {
                    "suggested_threat_label": "eicar.test"
                  },
                  "last_analysis_stats": {
                    "malicious": 1,
                    "suspicious": 1,
                    "harmless": 0,
                    "undetected": 1,
                    "timeout": 1,
                    "confirmed-timeout": 0,
                    "failure": 0,
                    "type-unsupported": 2
                  },
                  "last_analysis_results": {
                    "ZetaAV": { "category": "undetected", "engine_name": "ZetaAV" },
                    "AlphaAV": { "category": "suspicious", "result": "PUA.Generic", "engine_name": "AlphaAV" },
                    "BetaAV": { "category": "malicious", "result": "EICAR-Test-File", "engine_version": "1.2.3", "engine_update": "20260101" },
                    "GammaAV": { "category": "type-unsupported" }
                  },
                  "androguard": {
                    "Package": "com.example.demo",
                    "AndroidVersionName": "1.0.0",
                    "AndroidVersionCode": 10,
                    "MinSdkVersion": "29"
                  }
                }
              }
            }
        """.trimIndent()

        val dto = json.decodeFromString(VtDataResponse.serializer(VtFileObject.serializer()), sampleJson)
        val report = VirusTotalMapper.mapFileObject(dto.data)

        assertEquals("eicar.com.txt", report.fileName)
        assertEquals(68L, report.fileSizeBytes)
        assertEquals("eicar.test", report.popularThreatLabel)
        assertEquals(3, report.stats.reportingEnginesCount)
        assertEquals(2, report.stats.flaggedCount)
        assertEquals(3, report.stats.nonReportingCount)
        assertEquals("2 / 3", report.stats.ratioText)
        assertEquals(ScanVerdict.MALICIOUS, report.stats.verdict)

        assertEquals(4, report.engineResults.size)
        assertEquals("BetaAV", report.engineResults[0].vendor)
        assertEquals(DetectionCategory.MALICIOUS, report.engineResults[0].category)
        assertEquals("EICAR-Test-File", report.engineResults[0].result)
        assertEquals("AlphaAV", report.engineResults[1].vendor)
        assertEquals(DetectionCategory.SUSPICIOUS, report.engineResults[1].category)
        assertEquals("ZetaAV", report.engineResults[2].vendor)
        assertEquals("GammaAV", report.engineResults[3].vendor)

        assertNotNull(report.apkMetadata)
        assertEquals("com.example.demo", report.apkMetadata?.packageName)
        assertEquals("10", report.apkMetadata?.versionCode)
    }

    @Test
    fun mapAnalysisObject_parsesInProgressStatus() {
        val sampleJson = """
            {
              "data": {
                "id": "analysis-123",
                "type": "analysis",
                "attributes": {
                  "status": "in-progress",
                  "date": 1700001234,
                  "stats": { "malicious": 0, "suspicious": 0, "harmless": 0, "undetected": 5 }
                }
              }
            }
        """.trimIndent()

        val dto = json.decodeFromString(VtDataResponse.serializer(VtAnalysisObject.serializer()), sampleJson)
        val analysis = VirusTotalMapper.mapAnalysisObject(dto.data)

        assertEquals("analysis-123", analysis.analysisId)
        assertEquals(AnalysisStatus.IN_PROGRESS, analysis.status)
        assertEquals(5, analysis.stats.reportingEnginesCount)
    }
}
