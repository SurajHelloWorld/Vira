package dev.vira.app.data.api.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class VtDataResponse<T>(
    val data: T
)

@Serializable
data class VtStringDataResponse(
    val data: String
)

@Serializable
data class VtFileObject(
    val id: String,
    val type: String = "file",
    val attributes: VtFileAttributes = VtFileAttributes()
)

@Serializable
data class VtFileAttributes(
    val sha256: String? = null,
    val sha1: String? = null,
    val md5: String? = null,
    val size: Long? = null,
    @SerialName("meaningful_name") val meaningfulName: String? = null,
    val names: List<String> = emptyList(),
    @SerialName("type_description") val typeDescription: String? = null,
    @SerialName("type_tag") val typeTag: String? = null,
    val magic: String? = null,
    @SerialName("first_submission_date") val firstSubmissionDate: Long? = null,
    @SerialName("last_submission_date") val lastSubmissionDate: Long? = null,
    @SerialName("last_analysis_date") val lastAnalysisDate: Long? = null,
    @SerialName("times_submitted") val timesSubmitted: Int? = null,
    val reputation: Int? = null,
    @SerialName("last_analysis_stats") val lastAnalysisStats: VtAnalysisStats = VtAnalysisStats(),
    @SerialName("last_analysis_results") val lastAnalysisResults: Map<String, VtEngineResultDto> = emptyMap(),
    @SerialName("popular_threat_classification") val popularThreatClassification: VtPopularThreatClassification? = null,
    @SerialName("signature_info") val signatureInfo: VtSignatureInfoDto? = null,
    val androguard: VtAndroguardDto? = null
)

@Serializable
data class VtAnalysisStats(
    val malicious: Int = 0,
    val suspicious: Int = 0,
    val harmless: Int = 0,
    val undetected: Int = 0,
    val timeout: Int = 0,
    @SerialName("confirmed-timeout") val confirmedTimeout: Int = 0,
    val failure: Int = 0,
    @SerialName("type-unsupported") val typeUnsupported: Int = 0
)

@Serializable
data class VtEngineResultDto(
    val category: String = "",
    val result: String? = null,
    val method: String? = null,
    @SerialName("engine_name") val engineName: String? = null,
    @SerialName("engine_version") val engineVersion: String? = null,
    @SerialName("engine_update") val engineUpdate: String? = null
)

@Serializable
data class VtPopularThreatClassification(
    @SerialName("suggested_threat_label") val suggestedThreatLabel: String? = null
)

@Serializable
data class VtSignatureInfoDto(
    val product: String? = null,
    val description: String? = null,
    val copyright: String? = null,
    val signers: String? = null,
    val verified: String? = null,
    @SerialName("valid from") val validFrom: String? = null,
    @SerialName("valid to") val validTo: String? = null
)

@Serializable
data class VtAndroguardDto(
    @SerialName("Package") val packageName: String? = null,
    @SerialName("AndroidVersionName") val versionName: JsonElement? = null,
    @SerialName("AndroidVersionCode") val versionCode: JsonElement? = null,
    @SerialName("MinSdkVersion") val minSdk: JsonElement? = null,
    @SerialName("main_activity") val mainActivity: String? = null
)

@Serializable
data class VtAnalysisObject(
    val id: String,
    val type: String = "analysis",
    val attributes: VtAnalysisAttributes = VtAnalysisAttributes()
)

@Serializable
data class VtAnalysisAttributes(
    val status: String = "queued",
    val date: Long? = null,
    val stats: VtAnalysisStats = VtAnalysisStats(),
    val results: Map<String, VtEngineResultDto> = emptyMap()
)

@Serializable
data class VtErrorResponse(
    val error: VtErrorDetail? = null
)

@Serializable
data class VtErrorDetail(
    val code: String? = null,
    val message: String? = null
)
