package com.vivek.agriflow.reports

actual class LoanReportSharer actual constructor() {
    actual fun saveAndShare(fileName: String, bytes: ByteArray): Result<String> =
        Result.failure(UnsupportedOperationException("Loan report sharing is not available in the web build yet."))
}
