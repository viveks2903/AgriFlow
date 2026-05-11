package com.vivek.agriflow.repository

import com.vivek.agriflow.reports.LoanReportDocument

interface LoanReportRepository {
    suspend fun downloadLoanReport(
        farmId: String,
        season: String? = null,
    ): Result<LoanReportDocument>
}
