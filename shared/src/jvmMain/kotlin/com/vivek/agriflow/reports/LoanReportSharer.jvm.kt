package com.vivek.agriflow.reports

import java.io.File

actual class LoanReportSharer actual constructor() {
    actual fun saveAndShare(fileName: String, bytes: ByteArray): Result<String> = runCatching {
        val target = File(System.getProperty("java.io.tmpdir"), sanitizeFileName(fileName))
        target.writeBytes(bytes)
        "Loan report saved to ${target.absolutePath}"
    }

    private fun sanitizeFileName(fileName: String): String =
        fileName
            .replace(Regex("[^A-Za-z0-9._-]"), "-")
            .trim('-')
            .ifBlank { "agriflow-loan-report.pdf" }
            .let { if (it.endsWith(".pdf")) it else "$it.pdf" }
}
