package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.AttendanceRecord
import com.example.data.model.Prefect
import com.example.data.model.Student
import com.example.i18n.AppCopy
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

object ExportHelper {
    private fun exportsDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun shareTextManual(context: Context, text: String, title: String = "Share via...") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun exportStudentsCsv(context: Context, students: List<Student>) {
        val file = File(exportsDir(context), "kcspb_students_export.csv")
        val sb = StringBuilder("AdmissionNumber,FullName,GradeClass,Status,OpaqueQrToken,NfcTagId\n")
        students.forEach { s ->
            sb.append("\"${s.admissionNumber}\",\"${s.fullName.replace("\"", "'")}\",\"${s.gradeClass}\",\"${s.studentStatus}\",\"${s.opaqueQrToken}\",\"${s.nfcTagId}\"\n")
        }
        file.writeText(sb.toString())
        shareFile(context, file, "text/csv", "Export Students CSV")
    }

    fun exportBackupJson(
        context: Context,
        prefects: List<Prefect>,
        students: List<Student>,
        attendance: List<AttendanceRecord>
    ) {
        val root = JSONObject().apply {
            put("school", AppCopy.SCHOOL_NAME_EN)
            put("scope", AppCopy.SCHOOL_SCOPE)
            put("exportedAtMillis", System.currentTimeMillis())
            put("prefects", JSONArray().apply {
                prefects.forEach { p ->
                    put(JSONObject().apply {
                        put("admissionNumber", p.admissionNumber)
                        put("fullName", p.fullName)
                        put("gradeClass", p.gradeClass)
                        put("positionEn", p.positionEn)
                        put("positionSi", p.positionSi)
                        put("term", p.term)
                        put("activeState", p.activeState)
                    })
                }
            })
            put("students", JSONArray().apply {
                students.forEach { s ->
                    put(JSONObject().apply {
                        put("admissionNumber", s.admissionNumber)
                        put("fullName", s.fullName)
                        put("gradeClass", s.gradeClass)
                        put("status", s.studentStatus)
                    })
                }
            })
            put("attendanceCount", attendance.size)
        }
        val file = File(exportsDir(context), "kcspb_backup.json")
        file.writeText(root.toString(2))
        shareFile(context, file, "application/json", "Export JSON Backup")
    }

    fun exportCertificatePdf(
        context: Context,
        recipientName: String,
        admissionNumber: String,
        positionOrTitle: String,
        issueDate: String,
        signatoryLabel: String
    ) {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(842, 595, 1).create() // A4 Landscape
        val page = pdf.startPage(pageInfo)
        val canvas = page.canvas

        val borderPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#06513C")
            style = Paint.Style.STROKE
            strokeWidth = 10f
        }
        val goldPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#C8A23B")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRect(28f, 28f, 814f, 567f, borderPaint)
        canvas.drawRect(40f, 40f, 802f, 555f, goldPaint)

        val titlePaint = Paint().apply {
            color = android.graphics.Color.parseColor("#06513C")
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            isAntiAlias = true
        }
        val subPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#8C6E1D")
            textSize = 14f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#14211C")
            textSize = 18f
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
        val namePaint = Paint().apply {
            color = android.graphics.Color.parseColor("#06513C")
            textSize = 32f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            isAntiAlias = true
        }

        canvas.drawText(AppCopy.SCHOOL_NAME_EN.uppercase(), 421f, 115f, titlePaint)
        canvas.drawText(AppCopy.SCHOOL_LOCATION_EN, 421f, 140f, subPaint)
        canvas.drawText("OFFICIAL PREFECT BOARD CERTIFICATE DRAFT", 421f, 200f, subPaint)
        canvas.drawText("This draft certifies that", 421f, 255f, bodyPaint)
        canvas.drawText(recipientName, 421f, 305f, namePaint)
        canvas.drawText("Admission No: $admissionNumber  •  $positionOrTitle", 421f, 350f, bodyPaint)
        canvas.drawText("Date Issued: $issueDate", 421f, 395f, subPaint)

        // Honest blank signature line (never fabricate official signatures or seals)
        val linePaint = Paint().apply {
            color = android.graphics.Color.parseColor("#4A5A53")
            strokeWidth = 2f
        }
        canvas.drawLine(140f, 475f, 340f, 475f, linePaint)
        canvas.drawLine(502f, 475f, 702f, 475f, linePaint)
        canvas.drawText("Principal Signature (Pending)", 240f, 500f, subPaint)
        canvas.drawText(signatoryLabel.ifBlank { "Teacher-in-Charge (Pending)" }, 602f, 500f, subPaint)
        canvas.drawText("KCSPB Draft — Requires official school seal & physical authorization", 421f, 535f, subPaint)

        pdf.finishPage(page)
        val file = File(exportsDir(context), "kcspb_certificate_${admissionNumber.ifBlank { "draft" }}.pdf")
        FileOutputStream(file).use { pdf.writeTo(it) }
        pdf.close()
        shareFile(context, file, "application/pdf", "Share Certificate PDF Draft")
    }
}
