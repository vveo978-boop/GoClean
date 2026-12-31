package com.marghich.goclean

import com.marghich.goclean.domain.model.MediaIssueType
import com.marghich.goclean.domain.model.RiskLevel
import com.marghich.goclean.domain.model.SecurityScanReport
import com.marghich.goclean.domain.model.SuspiciousFileItem
import com.marghich.goclean.domain.model.formatBytes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {

    @Test
    fun formatBytes_handlesUnitsAccurately() {
        assertEquals("0 MB", formatBytes(0L))
        assertEquals("512 B", formatBytes(512L))
        assertEquals("2 KB", formatBytes(2048L))
        assertEquals("1.0 MB", formatBytes(1024L * 1024L))
        assertEquals("2.5 GB", formatBytes((2.5 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun securityScanReport_countsHighRiskThreats() {
        val report = SecurityScanReport(
            suspiciousFiles = listOf(
                SuspiciousFileItem(
                    path = "/sdcard/Download/photo.jpg.apk",
                    name = "photo.jpg.apk",
                    sizeBytes = 2048L,
                    lastModified = 100L,
                    reasonAr = "امتداد مزدوج",
                    riskLevel = RiskLevel.HIGH
                ),
                SuspiciousFileItem(
                    path = "/sdcard/.adcache",
                    name = ".adcache",
                    sizeBytes = 4096L,
                    lastModified = 100L,
                    reasonAr = "ذاكرة مؤقتة",
                    riskLevel = RiskLevel.MEDIUM
                )
            )
        )
        assertEquals(1, report.totalThreatCount)
        assertTrue(report.hasWarnings)
        assertEquals("مشبوه", RiskLevel.HIGH.labelAr)
        assertEquals("صورة مموهة", MediaIssueType.BLURRY.labelAr)
    }
}
