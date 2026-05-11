package com.vivek.agriflow.reports

import android.content.ClipData
import android.content.Intent
import androidx.core.content.FileProvider
import com.vivek.agriflow.data.local.AndroidPlatformContext
import java.io.File

actual class LoanReportSharer actual constructor() {
    actual fun saveAndShare(fileName: String, bytes: ByteArray): Result<String> = runCatching {
        val context = AndroidPlatformContext.requireContext()
        val reportsDir = File(context.cacheDir, "loan-reports").apply { mkdirs() }
        val safeFileName = sanitizeFileName(fileName)
        val reportFile = File(reportsDir, safeFileName).apply { writeBytes(bytes) }
        val reportUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            reportFile,
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, reportUri)
            putExtra(Intent.EXTRA_SUBJECT, "AgriFlow Loan Readiness Report")
            clipData = ClipData.newRawUri(reportFile.name, reportUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(Intent.createChooser(intent, "Share loan report").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
        "Loan report saved to app cache and share sheet opened."
    }

    private fun sanitizeFileName(fileName: String): String =
        fileName
            .replace(Regex("[^A-Za-z0-9._-]"), "-")
            .trim('-')
            .ifBlank { "agriflow-loan-report.pdf" }
            .let { if (it.endsWith(".pdf")) it else "$it.pdf" }
}
