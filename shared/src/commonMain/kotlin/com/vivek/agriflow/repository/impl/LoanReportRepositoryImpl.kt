package com.vivek.agriflow.repository.impl

import com.vivek.agriflow.data.remote.LoanReportRemoteDataSource
import com.vivek.agriflow.repository.LoanReportRepository
import com.vivek.agriflow.reports.LoanReportDocument

class LoanReportRepositoryImpl(
    private val remote: LoanReportRemoteDataSource,
) : LoanReportRepository {
    override suspend fun downloadLoanReport(
        farmId: String,
        season: String?,
    ): Result<LoanReportDocument> = runCatching {
        remote.downloadLoanReport(farmId, season)
    }
}
