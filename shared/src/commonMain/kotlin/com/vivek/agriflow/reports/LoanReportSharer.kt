package com.vivek.agriflow.reports

expect class LoanReportSharer() {
    fun saveAndShare(fileName: String, bytes: ByteArray): Result<String>
}
