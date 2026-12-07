package com.p4mindset.tutorials

import android.content.Context
import android.os.Environment
import com.itextpdf.kernel.colors.ColorConstants
import com.itextpdf.kernel.colors.DeviceRgb
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.layout.Document
import com.itextpdf.layout.borders.SolidBorder
import com.itextpdf.layout.element.Cell
import com.itextpdf.layout.element.Paragraph
import com.itextpdf.layout.element.Table
import com.itextpdf.layout.properties.TextAlignment
import com.itextpdf.layout.properties.UnitValue
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

object PdfReceiptGenerator {

    data class ReceiptData(
        val receiptId: String,
        val studentName: String,
        val rollNumber: String,
        val batchName: String,
        val amountPaid: Double,
        val paymentMethod: String,
        val date: Long,
        val totalFees: Double,
        val paidFees: Double,
        val remainingBalance: Double,
        val academicYear: String = ""
    )

    fun generateReceipt(context: Context, receiptData: ReceiptData): File? {
        try {
            // Create receipts directory in app-specific external storage
            val receiptsDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "Receipts")
            if (!receiptsDir.exists()) {
                receiptsDir.mkdirs()
            }

            // Create PDF file with receipt ID as filename
            val pdfFile = File(receiptsDir, "${receiptData.receiptId}.pdf")
            val writer = PdfWriter(pdfFile)
            val pdfDoc = PdfDocument(writer)
            val document = Document(pdfDoc)

            // Define colors
            val primaryColor = DeviceRgb(76, 175, 80) // Green
            val darkGray = DeviceRgb(66, 66, 66)
            val lightGray = DeviceRgb(245, 245, 245)

            // Add header with institute name
            val header = Paragraph("P4 MINDSET TUTORIALS")
                .setFontSize(24f)
                .setBold()
                .setTextAlignment(TextAlignment.CENTER)
                .setFontColor(primaryColor)
                .setMarginBottom(5f)
            document.add(header)

            val subHeader = Paragraph("Coaching Institute Management System")
                .setFontSize(10f)
                .setTextAlignment(TextAlignment.CENTER)
                .setFontColor(darkGray)
                .setMarginBottom(20f)
            document.add(subHeader)

            // Add title
            val title = Paragraph("FEE RECEIPT")
                .setFontSize(18f)
                .setBold()
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginBottom(20f)
            document.add(title)

            // Receipt Info Table
            val infoTable = Table(UnitValue.createPercentArray(floatArrayOf(1f, 2f)))
                .setWidth(UnitValue.createPercentValue(100f))
                .setMarginBottom(15f)

            addInfoRow(infoTable, "Receipt ID:", receiptData.receiptId, true)
            addInfoRow(infoTable, "Date:", formatDate(receiptData.date), false)
            addInfoRow(infoTable, "Payment Method:", receiptData.paymentMethod, true)

            document.add(infoTable)

            // Student Details Section
            val studentSection = Paragraph("Student Details")
                .setFontSize(14f)
                .setBold()
                .setMarginTop(10f)
                .setMarginBottom(10f)
            document.add(studentSection)

            val studentTable = Table(UnitValue.createPercentArray(floatArrayOf(1f, 2f)))
                .setWidth(UnitValue.createPercentValue(100f))
                .setMarginBottom(15f)

            addInfoRow(studentTable, "Student Name:", receiptData.studentName, true)
            addInfoRow(studentTable, "Roll Number:", receiptData.rollNumber, false)
            addInfoRow(studentTable, "Batch:", receiptData.batchName, true)
            if (receiptData.academicYear.isNotBlank()) addInfoRow(studentTable, "Academic Year:", receiptData.academicYear, false)

            document.add(studentTable)

            // Payment Details Section
            val paymentSection = Paragraph("Payment Details")
                .setFontSize(14f)
                .setBold()
                .setMarginTop(10f)
                .setMarginBottom(10f)
            document.add(paymentSection)

            // Payment details table with amounts
            val paymentTable = Table(UnitValue.createPercentArray(floatArrayOf(2f, 1f)))
                .setWidth(UnitValue.createPercentValue(100f))
                .setMarginBottom(20f)

            // Header row
            paymentTable.addCell(
                Cell().add(Paragraph("Description").setBold())
                    .setBackgroundColor(lightGray)
                    .setBorder(SolidBorder(ColorConstants.GRAY, 0.5f))
                    .setPadding(8f)
            )
            paymentTable.addCell(
                Cell().add(Paragraph("Amount (₹)").setBold())
                    .setBackgroundColor(lightGray)
                    .setBorder(SolidBorder(ColorConstants.GRAY, 0.5f))
                    .setPadding(8f)
                    .setTextAlignment(TextAlignment.RIGHT)
            )

            // Total Fees
            addPaymentRow(paymentTable, "Total Course Fees", receiptData.totalFees, false)

            // Previously Paid
            val previouslyPaid = receiptData.paidFees - receiptData.amountPaid
            if (previouslyPaid > 0) {
                addPaymentRow(paymentTable, "Previously Paid", previouslyPaid, false)
            }

            // Current Payment (highlighted)
            paymentTable.addCell(
                Cell().add(Paragraph("Current Payment").setBold())
                    .setBackgroundColor(DeviceRgb(232, 245, 233))
                    .setBorder(SolidBorder(primaryColor, 1f))
                    .setPadding(8f)
            )
            paymentTable.addCell(
                Cell().add(Paragraph(String.format("%.2f", receiptData.amountPaid)).setBold())
                    .setBackgroundColor(DeviceRgb(232, 245, 233))
                    .setBorder(SolidBorder(primaryColor, 1f))
                    .setPadding(8f)
                    .setTextAlignment(TextAlignment.RIGHT)
            )

            // Total Paid Till Date
            addPaymentRow(paymentTable, "Total Paid Till Date", receiptData.paidFees, true)

            // Remaining Balance
            paymentTable.addCell(
                Cell().add(Paragraph("Remaining Balance").setBold())
                    .setBackgroundColor(if (receiptData.remainingBalance > 0) DeviceRgb(255, 243, 224) else lightGray)
                    .setBorder(SolidBorder(ColorConstants.GRAY, 0.5f))
                    .setPadding(8f)
            )
            paymentTable.addCell(
                Cell().add(Paragraph(String.format("%.2f", receiptData.remainingBalance)).setBold())
                    .setBackgroundColor(if (receiptData.remainingBalance > 0) DeviceRgb(255, 243, 224) else lightGray)
                    .setBorder(SolidBorder(ColorConstants.GRAY, 0.5f))
                    .setPadding(8f)
                    .setTextAlignment(TextAlignment.RIGHT)
            )

            document.add(paymentTable)

            // Payment Status
            if (receiptData.remainingBalance == 0.0) {
                val paidStamp = Paragraph("✓ PAID IN FULL")
                    .setFontSize(16f)
                    .setBold()
                    .setTextAlignment(TextAlignment.CENTER)
                    .setFontColor(primaryColor)
                    .setMarginTop(10f)
                    .setMarginBottom(20f)
                document.add(paidStamp)
            }

            // Footer with terms
            document.add(Paragraph("\n"))

            val termsTitle = Paragraph("Terms & Conditions:")
                .setFontSize(10f)
                .setBold()
                .setMarginTop(20f)
            document.add(termsTitle)

            val terms = Paragraph(
                "• This is a computer-generated receipt and does not require a signature.\n" +
                "• Fees once paid are non-refundable.\n" +
                "• Please retain this receipt for future reference.\n" +
                "• For any queries, contact the administration office."
            )
                .setFontSize(9f)
                .setFontColor(darkGray)
            document.add(terms)

            // Thank you note
            val thankYou = Paragraph("\nThank you for your payment!")
                .setFontSize(12f)
                .setBold()
                .setTextAlignment(TextAlignment.CENTER)
                .setFontColor(primaryColor)
                .setMarginTop(20f)
            document.add(thankYou)

            // Contact info in footer
            val contact = Paragraph("P4 Mindset Tutorials | Email: info@p4mindset.com | Phone: +91-9876543210")
                .setFontSize(8f)
                .setTextAlignment(TextAlignment.CENTER)
                .setFontColor(darkGray)
                .setMarginTop(10f)
            document.add(contact)

            document.close()

            return pdfFile
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    private fun addInfoRow(table: Table, label: String, value: String, shaded: Boolean) {
        val bgColor = if (shaded) DeviceRgb(245, 245, 245) else null

        val labelCell = Cell().add(Paragraph(label).setBold())
            .setBorder(SolidBorder(ColorConstants.GRAY, 0.5f))
            .setPadding(8f)
        if (bgColor != null) labelCell.setBackgroundColor(bgColor)

        val valueCell = Cell().add(Paragraph(value))
            .setBorder(SolidBorder(ColorConstants.GRAY, 0.5f))
            .setPadding(8f)
        if (bgColor != null) valueCell.setBackgroundColor(bgColor)

        table.addCell(labelCell)
        table.addCell(valueCell)
    }

    private fun addPaymentRow(table: Table, label: String, amount: Double, isBold: Boolean) {
        val labelPara = Paragraph(label)
        val amountPara = Paragraph(String.format("%.2f", amount))

        if (isBold) {
            labelPara.setBold()
            amountPara.setBold()
        }

        table.addCell(
            Cell().add(labelPara)
                .setBorder(SolidBorder(ColorConstants.GRAY, 0.5f))
                .setPadding(8f)
        )
        table.addCell(
            Cell().add(amountPara)
                .setBorder(SolidBorder(ColorConstants.GRAY, 0.5f))
                .setPadding(8f)
                .setTextAlignment(TextAlignment.RIGHT)
        )
    }

    private fun formatDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }
}
