package com.example.ui.utils

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.remote.Receipt
import com.example.data.remote.isPayoutReceipt
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.stringsFor
import com.google.firebase.Timestamp
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object PlatformActions {

    fun formatAmount(amount: Long, currency: String): String {
        val formatted = NumberFormat.getNumberInstance(Locale.US).format(amount)
        return "$formatted $currency"
    }

    fun formatSignedAmount(amount: Long, currency: String): String {
        val absFormatted = NumberFormat.getNumberInstance(Locale.US).format(abs(amount))
        return if (amount < 0L) "-$absFormatted $currency" else "$absFormatted $currency"
    }

    fun formatDate(timestamp: Timestamp?, language: String = "ur"): String {
        val date = timestamp?.toDate() ?: Date()
        val locale = if (language == "en") Locale.ENGLISH else Locale("ur", "PK")
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", locale)
        return sdf.format(date)
    }

    fun normalizePhone(phone: String): String {
        if (phone.isBlank()) return ""
        var digits = phone.filter { it.isDigit() || it == '+' }
        if (digits.startsWith("+")) digits = digits.drop(1)
        if (digits.startsWith("03") && digits.length == 11) {
            digits = "92" + digits.drop(1)
        } else if (digits.startsWith("00")) {
            digits = digits.drop(2)
        }
        return digits
    }

    fun copyToClipboard(context: Context, label: String, text: String, toastMessage: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
    }

    fun openWhatsApp(context: Context, phone: String, message: String, language: String = "ur") {
        val cleanPhone = normalizePhone(phone)
        val encoded = Uri.encode(message)
        val url = if (cleanPhone.isNotEmpty()) {
            "https://wa.me/$cleanPhone?text=$encoded"
        } else {
            "https://wa.me/?text=$encoded"
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            context.startActivity(intent)
        } catch (_: Exception) {
            val err = if (language == "en") {
                "Unable to open WhatsApp or browser"
            } else {
                "واٹس ایپ یا براؤزر کھولنے میں مسئلہ پیش آیا"
            }
            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
        }
    }

    fun sharePlainText(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun buildReminderMessage(
        memberName: String,
        committeeName: String,
        cycleLabel: String,
        amount: Long,
        currency: String,
        language: String,
        isWinner: Boolean = false,
        totalMonths: Int = 12,
        totalPaidAllTime: Long = 0L,
        fullTermTarget: Long = 0L,
        remainingTermBalance: Long = 0L,
        monthsPaidCount: Int = 0
    ): String {
        val amtText = formatAmount(amount, currency)
        if (isWinner && fullTermTarget > 0L) {
            val paidStr = formatAmount(totalPaidAllTime, currency)
            val totalStr = formatAmount(fullTermTarget, currency)
            val remStr = formatAmount(remainingTermBalance, currency)
            return if (language == "en") {
                """
                    Assalam-o-Alaikum $memberName,
                    Your committee "$committeeName" draw has already completed, and per the $totalMonths-month committee schedule your installment for $cycleLabel ($amtText) is due.
                    • Total Paid So Far: $paidStr / $totalStr ($monthsPaidCount/$totalMonths months)
                    • Remaining Committee Balance: $remStr
                    Please submit this month's installment on time. Thank you!
                """.trimIndent()
            } else {
                """
                    السلام علیکم $memberName!
                    آپ کی کمیٹی "$committeeName" نکل چکی ہے، تاہم $totalMonths ماہ کی کمیٹی کے مطابق اس ماہ ($cycleLabel) کی قسط $amtText جمع کروانا ضروری ہے۔
                    • اب تک کل جمع: $paidStr / $totalStr ($monthsPaidCount/$totalMonths ماہ)
                    • کل باقی حساب: $remStr
                    براہِ کرم اس ماہ کی قسط بروقت جمع کروا دیں۔ شکریہ!
                """.trimIndent()
            }
        }
        return if (language == "en") {
            """
                Assalam-o-Alaikum $memberName,
                This is a gentle reminder for "$committeeName" ($cycleLabel) installment of $amtText.
                Please submit your payment on time. Thank you!
            """.trimIndent()
        } else {
            """
                السلام علیکم $memberName!
                کمیٹی "$committeeName" ($cycleLabel) کی قسط $amtText جمع کروانے کی یاد دہانی۔
                براہِ کرم اپنی قسط بروقت جمع کروا دیں۔ شکریہ!
            """.trimIndent()
        }
    }

    fun buildDailyReminderMessage(
        memberName: String,
        committeeName: String,
        cycleLabel: String,
        dailyAmount: Long,
        dailyPaidTotal: Long,
        monthlyTarget: Long,
        currency: String,
        language: String
    ): String {
        val dailyStr = formatAmount(dailyAmount, currency)
        val paidStr = formatAmount(dailyPaidTotal, currency)
        val targetStr = formatAmount(monthlyTarget, currency)
        val remainingStr = formatAmount((monthlyTarget - dailyPaidTotal).coerceAtLeast(0L), currency)
        return if (language == "en") {
            """
                Assalam-o-Alaikum $memberName,
                Daily reminder for "$committeeName" ($cycleLabel):
                • Daily Installment: $dailyStr
                • Total Paid So Far: $paidStr / $targetStr
                • Remaining: $remainingStr
                Please submit today's installment. Thank you!
            """.trimIndent()
        } else {
            """
                السلام علیکم $memberName!
                ڈیلی کمیٹی "$committeeName" ($cycleLabel) کی یاد دہانی:
                • روزانہ قسط: $dailyStr
                • اب تک کل جمع: $paidStr / $targetStr
                • باقی رقم: $remainingStr
                براہِ کرم آج کی قسط جمع کروا دیں۔ شکریہ!
            """.trimIndent()
        }
    }

    fun buildReceiptText(receipt: Receipt, language: String): String {
        val s = stringsFor(language)
        val isPayout = receipt.isPayoutReceipt()
        val header = if (isPayout) "🏆 ${s.officialPayoutReceiptSub}" else "🧾 ${s.receiptDialogTitle}"
        val amountLabel = if (isPayout) s.receiptWonAmountLabel else s.receiptAmountLabel
        val minusLine = if (isPayout) "\n${s.payoutMinusNotePrefix} -${formatAmount(receipt.amount, receipt.currency)}" else ""
        return """
            $header
            ${s.receiptCommitteeLabel} ${receipt.committeeName}
            ${s.receiptNoLabel} ${receipt.receiptNumber}
            ${s.receiptDateLabel} ${formatDate(receipt.createdAt, language)}
            ${s.receiptMemberLabel} ${receipt.memberName}
            ${s.receiptCycleLabel} ${receipt.cycleLabel}
            $amountLabel ${formatAmount(receipt.amount, receipt.currency)}
            ${s.receiptStatusLabel} ✅ ${receipt.statusText}$minusLine
        """.trimIndent()
    }

    fun printReceiptPdf(context: Context, receipt: Receipt, strings: AppStrings) {
        val dir = if (strings.langCode == "en") "ltr" else "rtl"
        val isPayout = receipt.isPayoutReceipt()
        val accentHex = if (isPayout) "#B45309" else "#0A5737"
        val headerHex = if (isPayout) "#78350F" else "#063D26"
        val bgHex = if (isPayout) "#FFFBEB" else "#FFFEFA"
        val subText = if (isPayout) strings.officialPayoutReceiptSub else strings.officialReceiptSub
        val amountLabel = if (isPayout) strings.receiptWonAmountLabel else strings.receiptAmountLabel
        val stampText = if (isPayout) strings.payoutReceiptStampText else "✓ ${strings.receiptStampText}"
        val minusHtml = if (isPayout) {
            "<div class=\"row\"><span>${escapeHtml(strings.payoutMinusNotePrefix)}</span><strong style=\"color:#B91C1C;\">-${escapeHtml(formatAmount(receipt.amount, receipt.currency))}</strong></div>"
        } else ""
        val html = """
            <!DOCTYPE html>
            <html lang="${strings.langCode}" dir="$dir">
            <head>
              <meta charset="UTF-8" />
              <style>
                body { font-family: sans-serif; padding: 28px; color: #19231D; }
                .box { max-width: 480px; margin: 0 auto; border: 2px dashed $accentHex; border-radius: 14px; padding: 24px; background: $bgHex; }
                .header { text-align: center; border-bottom: 1px solid #D5CFC0; padding-bottom: 14px; margin-bottom: 14px; }
                .header h2 { margin: 0; color: $headerHex; }
                .row { display: flex; justify-content: space-between; padding: 8px 0; border-bottom: 1px dotted #D5CFC0; font-size: 15px; }
                .stamp { margin-top: 18px; text-align: center; border: 2px solid $accentHex; color: $accentHex; padding: 8px 14px; border-radius: 8px; font-weight: bold; }
              </style>
            </head>
            <body>
              <div class="box">
                <div class="header">
                  <h2>${escapeHtml(receipt.committeeName)}</h2>
                  <p style="margin:4px 0 0;color:#5A6860;">${escapeHtml(subText)}</p>
                </div>
                <div class="row"><span>${escapeHtml(strings.receiptNoLabel)}</span><strong>${escapeHtml(receipt.receiptNumber)}</strong></div>
                <div class="row"><span>${escapeHtml(strings.receiptDateLabel)}</span><strong>${escapeHtml(formatDate(receipt.createdAt, strings.langCode))}</strong></div>
                <div class="row"><span>${escapeHtml(strings.receiptMemberLabel)}</span><strong>${escapeHtml(receipt.memberName)}</strong></div>
                <div class="row"><span>${escapeHtml(strings.receiptCycleLabel)}</span><strong>${escapeHtml(receipt.cycleLabel)}</strong></div>
                <div class="row"><span>${escapeHtml(amountLabel)}</span><strong>${escapeHtml(formatAmount(receipt.amount, receipt.currency))}</strong></div>
                $minusHtml
                <div class="row"><span>${escapeHtml(strings.receiptStatusLabel)}</span><strong>${escapeHtml(receipt.statusText)}</strong></div>
                <div class="stamp">${escapeHtml(stampText)}</div>
              </div>
            </body>
            </html>
        """.trimIndent()

        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
                val jobName = "Receipt_${receipt.receiptNumber}"
                val adapter = webView.createPrintDocumentAdapter(jobName)
                printManager.print(jobName, adapter, PrintAttributes.Builder().build())
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    fun shareWebAppHtml(context: Context, strings: AppStrings) {
        try {
            val outFile = File(context.cacheDir, "index.html")
            context.assets.open("index.html").use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/html"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "index.html - ${strings.appTitle}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, strings.webExportBtn))
        } catch (_: Exception) {
            val msg = if (strings.langCode == "en") {
                "Could not share index.html"
            } else {
                "ویب فائل شیئر کرنے میں مسئلہ پیش آیا"
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    private fun escapeHtml(input: String): String = input
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
