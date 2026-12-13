package com.example.util

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.StudyDay
import com.example.data.StudyNoteDoc

object PrintHelper {

    private var activeWebView: WebView? = null

    private fun escapeHtml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("\n", "<br/>")

    fun printTimetable(context: Context, days: List<StudyDay>) {
        val phaseNames = mapOf(
            1 to Pair("PHASE 1: DAYS 01–13 — ECONOMICS & LANGUAGE PROSE", "#0f766e"),
            2 to Pair("PHASE 2: DAYS 14–21 — BUSINESS STUDIES & POETRY", "#ea580c"),
            3 to Pair("PHASE 3: DAYS 22–27 — ACCOUNTANCY & GRAMMAR / WRITING", "#7e22ce"),
            4 to Pair("PHASE 4: DAYS 28–30 — FULL BOARD SIMULATIONS & REVISION", "#be123c")
        )

        val rows = StringBuilder()
        var lastPhase = -1
        days.sortedBy { it.dayNumber }.forEach { day ->
            if (day.phase != lastPhase) {
                lastPhase = day.phase
                val (label, color) = phaseNames[day.phase] ?: Pair("PHASE ${day.phase}", "#0f172a")
                rows.append(
                    """<tr><td colspan="4" style="background:$color;color:#fff;font-weight:800;padding:8px 10px;font-size:11px;letter-spacing:0.4px;">$label</td></tr>"""
                )
            }
            val pills = listOf(day.slot1Done, day.slot2Done, day.slot3Done, day.slot4Done)
                .mapIndexed { idx, done ->
                    val bg = if (done) "#d1fae5" else "#f1f5f9"
                    val fg = if (done) "#065f46" else "#64748b"
                    """<span style="display:inline-block;padding:2px 6px;margin:0 2px;border-radius:6px;background:$bg;color:$fg;font-weight:700;font-size:10px;">S${idx + 1}${if (done) "✓" else ""}</span>"""
                }.joinToString("")
            rows.append(
                """
                <tr style="border-bottom:1px solid #e2e8f0;">
                  <td style="padding:7px 8px;font-weight:800;white-space:nowrap;">Day ${day.dayNumber.toString().padStart(2, '0')}</td>
                  <td style="padding:7px 8px;">${escapeHtml(day.slot1Topic)}</td>
                  <td style="padding:7px 8px;">${escapeHtml(day.slot2Topic)}</td>
                  <td style="padding:7px 8px;text-align:center;white-space:nowrap;">$pills</td>
                </tr>
                """.trimIndent()
            )
        }

        val html = """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="UTF-8" />
              <style>
                body { font-family: sans-serif; color: #0f172a; margin: 16px; }
                h1 { margin: 0 0 4px 0; font-size: 20px; color: #0f172a; }
                p { margin: 0 0 14px 0; font-size: 12px; color: #475569; }
                table { width: 100%; border-collapse: collapse; font-size: 11px; }
                th { background: #0f172a; color: #fff; padding: 8px; text-align: left; }
              </style>
            </head>
            <body>
              <h1>BSEB Class 12 Commerce — 30-Day Roadmap to 95%</h1>
              <p>Complete 4-Slot Daily Timetable (S1 Core Commerce • S2 Eng/Hindi • S3 100-MCQ OMR • S4 Subjective Drill)</p>
              <table>
                <thead>
                  <tr><th>Day</th><th>Slot 1: Core Commerce</th><th>Slot 2: English &amp; Hindi</th><th style="text-align:center;">Status</th></tr>
                </thead>
                <tbody>$rows</tbody>
              </table>
            </body>
            </html>
        """.trimIndent()

        printHtmlDocument(context, "Roadmap95_30Day_Timetable", html)
    }

    fun printStudyNote(context: Context, note: StudyNoteDoc) {
        val rows = note.sections.joinToString("") { sec ->
            """
            <tr style="page-break-inside:avoid;border-bottom:1px solid #cbd5e1;">
              <td style="width:62%;vertical-align:top;padding:12px;">
                <div style="font-weight:800;font-size:13px;color:#0f172a;margin-bottom:6px;">${escapeHtml(sec.heading)}</div>
                <div style="font-size:12px;line-height:1.55;color:#334155;">${escapeHtml(sec.summary)}</div>
              </td>
              <td style="width:38%;vertical-align:top;padding:12px;background:#fffbeb;border-left:1px solid #fde68a;">
                <div style="font-weight:800;font-size:10px;text-transform:uppercase;color:#92400e;margin-bottom:6px;">Most Repeated BSEB Points &amp; Traps</div>
                <div style="font-size:11.5px;line-height:1.5;color:#78350f;font-weight:600;">${escapeHtml(sec.traps)}</div>
              </td>
            </tr>
            """.trimIndent()
        }

        val html = """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="UTF-8" />
              <style>
                body { font-family: sans-serif; color: #0f172a; margin: 16px; }
                .kicker { font-size: 10px; font-weight: 800; text-transform: uppercase; color: #d97706; }
                h1 { margin: 4px 0; font-size: 19px; color: #0f172a; }
                .sub { margin: 0 0 14px 0; font-size: 12px; color: #475569; border-bottom: 2px solid #4f46e5; padding-bottom: 10px; }
                table { width: 100%; border-collapse: collapse; border: 1px solid #cbd5e1; }
                th { padding: 9px 12px; font-size: 11px; text-transform: uppercase; text-align: left; color: #fff; }
              </style>
            </head>
            <body>
              <div class="kicker">BSEB Class 12 Commerce • Roadmap to 95% • Study Notes</div>
              <h1>${escapeHtml(note.title)}</h1>
              <div class="sub">${escapeHtml(note.subtitle)}</div>
              <table>
                <thead>
                  <tr>
                    <th style="background:#0f172a;width:62%;">Detailed Long Summary, Concepts, Formulas &amp; Examples</th>
                    <th style="background:#d97706;width:38%;">Most Repeated BSEB Exam Points &amp; Traps</th>
                  </tr>
                </thead>
                <tbody>$rows</tbody>
              </table>
            </body>
            </html>
        """.trimIndent()

        val safeJob = "Roadmap95_Day${note.dayNumber}_Slot${note.slotNumber}_Notes"
        printHtmlDocument(context, safeJob, html)
    }

    private fun printHtmlDocument(context: Context, jobName: String, html: String) {
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = false
            override fun onPageFinished(view: WebView, url: String) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                val adapter = view.createPrintDocumentAdapter(jobName)
                printManager?.print(jobName, adapter, PrintAttributes.Builder().build())
                activeWebView = null
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
        activeWebView = webView
    }
}
