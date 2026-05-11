package com.vivek.agriflow.data.remote

import com.vivek.agriflow.network.ApiRoutes
import com.vivek.agriflow.reports.LoanReportDocument
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.HttpHeaders

class LoanReportRemoteDataSource(
    private val client: HttpClient,
) {
    suspend fun downloadLoanReport(
        farmId: String,
        season: String? = null,
    ): LoanReportDocument {
        val response = client.get(ApiRoutes.Finance.LOAN_REPORT) {
            parameter("farmId", farmId)
            season?.let { parameter("season", it) }
        }
        val fileName = parseFileName(response.headers[HttpHeaders.ContentDisposition])
            ?: "agriflow-loan-report-${season ?: "current"}.pdf"
        return LoanReportDocument(
            fileName = fileName,
            bytes = response.body(),
        )
    }

    private fun parseFileName(contentDisposition: String?): String? =
        contentDisposition
            ?.let { Regex("""filename="?([^";]+)"?""").find(it)?.groupValues?.getOrNull(1) }
}
