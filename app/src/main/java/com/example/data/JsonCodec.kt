package com.example.data

import com.example.data.db.AppSettingsEntity
import com.example.data.db.AuditLogEntity
import com.example.data.db.DispatchLogEntity
import com.example.data.db.ReceiptBookEntity
import com.example.data.db.TicketPadEntity
import com.example.data.db.TrainingCreditEntity
import com.example.data.db.TrashEntryEntity
import com.example.data.db.ViolationEntity
import com.example.util.EthDateUtils
import org.json.JSONArray
import org.json.JSONObject

data class BookCounts(
    val total: Int,
    val used: Int,
    val voided: Int,
    val unused: Int
) {
    val balanced: Boolean get() = (used + unused + voided == total)
}

data class ParsedBackup(
    val settings: AppSettingsEntity?,
    val violations: List<ViolationEntity>,
    val pads: List<TicketPadEntity>,
    val receiptBooks: List<ReceiptBookEntity>,
    val trash: List<TrashEntryEntity>,
    val dispatchLogs: List<DispatchLogEntity>,
    val trainingCredits: List<TrainingCreditEntity>,
    val submissionMeta: DispatchLogEntity?
)

data class WoredaSummaryRow(
    val woreda: String,
    val count: Int,
    val points: Int,
    val paidFine: Long,
    val paidInt: Long,
    val paidTotal: Long,
    val unpaidFine: Long,
    val unpaidInt: Long,
    val held: Int,
    val sixMo: Int,
    val padUsed: Int,
    val padTotal: Int,
    val recUsed: Int,
    val recTotal: Int
)

object JsonCodec {
    fun parseStatusesMap(json: String?): MutableMap<String, String> {
        val map = mutableMapOf<String, String>()
        if (json.isNullOrBlank()) return map
        try {
            val obj = JSONObject(json)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optString(k, "")
            }
        } catch (_: Exception) {
        }
        return map
    }

    fun mapToStatusesJson(map: Map<String, String>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> if (v == "used" || v == "void") obj.put(k, v) }
        return obj.toString()
    }

    fun computeBookCounts(fromNum: Int, toNum: Int, statusesJson: String): BookCounts {
        val total = (toNum - fromNum + 1).coerceAtLeast(0)
        val statuses = parseStatusesMap(statusesJson)
        var used = 0
        var voided = 0
        for (n in fromNum..toNum) {
            when (statuses[n.toString()]) {
                "used" -> used++
                "void" -> voided++
            }
        }
        return BookCounts(total, used, voided, (total - used - voided).coerceAtLeast(0))
    }

    fun violationToJson(v: ViolationEntity): JSONObject = JSONObject().apply {
        put("id", v.id)
        put("date", v.date)
        put("driver", v.driver)
        put("license", v.license)
        put("plate", v.plate)
        put("woreda", v.woreda)
        put("kebele", v.kebele)
        put("location", v.location)
        put("violation", v.violation)
        put("points", v.points)
        put("fine", v.fine)
        put("ticketNo", v.ticketNo)
        put("paid", v.paid)
        put("paymentReceiptNo", v.paymentReceiptNo)
        put("paymentDate", v.paymentDate)
        put("paidInterest", v.paidInterest)
        put("heldType", v.heldType)
        put("archiveNo", v.archiveNo)
        put("appealStatus", v.appealStatus)
        put("returned", v.returned)
    }

    fun violationFromJson(obj: JSONObject): ViolationEntity? {
        val id = EthDateUtils.sanitizeText(obj.optString("id", ""))
        if (id.isEmpty()) return null
        return ViolationEntity(
            id = id,
            date = EthDateUtils.sanitizeText(obj.optString("date", EthDateUtils.todayIso())),
            driver = EthDateUtils.sanitizeText(obj.optString("driver", "")),
            license = EthDateUtils.sanitizeText(obj.optString("license", "")),
            plate = EthDateUtils.sanitizeText(obj.optString("plate", "")),
            woreda = EthDateUtils.sanitizeText(obj.optString("woreda", TrafficConstants.WOREDAS.first())),
            kebele = EthDateUtils.sanitizeText(obj.optString("kebele", "")),
            location = EthDateUtils.sanitizeText(obj.optString("location", "")),
            violation = EthDateUtils.sanitizeText(obj.optString("violation", "")),
            points = obj.optInt("points", 0).coerceAtLeast(0),
            fine = obj.optInt("fine", 0).coerceAtLeast(0),
            ticketNo = EthDateUtils.sanitizeText(obj.optString("ticketNo", "")),
            paid = obj.optBoolean("paid", false),
            paymentReceiptNo = EthDateUtils.sanitizeText(obj.optString("paymentReceiptNo", "")),
            paymentDate = EthDateUtils.sanitizeText(obj.optString("paymentDate", "")),
            paidInterest = obj.optInt("paidInterest", 0).coerceAtLeast(0),
            heldType = EthDateUtils.sanitizeText(obj.optString("heldType", "")),
            archiveNo = EthDateUtils.sanitizeText(obj.optString("archiveNo", "")),
            appealStatus = EthDateUtils.sanitizeText(obj.optString("appealStatus", "NONE")).ifEmpty { "NONE" },
            returned = obj.optBoolean("returned", false)
        )
    }

    fun ticketPadToJson(p: TicketPadEntity): JSONObject = JSONObject().apply {
        put("id", p.id)
        put("code", p.code)
        put("controller", p.controller)
        put("woreda", p.woreda)
        put("date", p.date)
        put("from", p.fromNum)
        put("to", p.toNum)
        put("prefix", p.prefix)
        put("padLen", p.padLen)
        put("statuses", JSONObject(p.statusesJson.ifBlank { "{}" }))
    }

    fun ticketPadFromJson(obj: JSONObject): TicketPadEntity? {
        val id = EthDateUtils.sanitizeText(obj.optString("id", ""))
        if (id.isEmpty()) return null
        val statusesObj = obj.optJSONObject("statuses") ?: JSONObject()
        return TicketPadEntity(
            id = id,
            code = EthDateUtils.sanitizeText(obj.optString("code", "")),
            controller = EthDateUtils.sanitizeText(obj.optString("controller", "")),
            woreda = EthDateUtils.sanitizeText(obj.optString("woreda", TrafficConstants.WOREDAS.first())),
            date = EthDateUtils.sanitizeText(obj.optString("date", EthDateUtils.todayIso())),
            fromNum = obj.optInt("from", 0),
            toNum = obj.optInt("to", 0),
            prefix = EthDateUtils.sanitizeText(obj.optString("prefix", "")),
            padLen = obj.optInt("padLen", 0).coerceAtLeast(0),
            statusesJson = statusesObj.toString()
        )
    }

    fun receiptBookToJson(r: ReceiptBookEntity): JSONObject = JSONObject().apply {
        put("id", r.id)
        put("code", r.code)
        put("cashier", r.cashier)
        put("woreda", r.woreda)
        put("date", r.date)
        put("from", r.fromNum)
        put("to", r.toNum)
        put("prefix", r.prefix)
        put("padLen", r.padLen)
        put("statuses", JSONObject(r.statusesJson.ifBlank { "{}" }))
    }

    fun receiptBookFromJson(obj: JSONObject): ReceiptBookEntity? {
        val id = EthDateUtils.sanitizeText(obj.optString("id", ""))
        if (id.isEmpty()) return null
        val statusesObj = obj.optJSONObject("statuses") ?: JSONObject()
        return ReceiptBookEntity(
            id = id,
            code = EthDateUtils.sanitizeText(obj.optString("code", "")),
            cashier = EthDateUtils.sanitizeText(obj.optString("cashier", "")),
            woreda = EthDateUtils.sanitizeText(obj.optString("woreda", TrafficConstants.WOREDAS.first())),
            date = EthDateUtils.sanitizeText(obj.optString("date", EthDateUtils.todayIso())),
            fromNum = obj.optInt("from", 0),
            toNum = obj.optInt("to", 0),
            prefix = EthDateUtils.sanitizeText(obj.optString("prefix", "")),
            padLen = obj.optInt("padLen", 0).coerceAtLeast(0),
            statusesJson = statusesObj.toString()
        )
    }

    fun dispatchToJson(d: DispatchLogEntity): JSONObject = JSONObject().apply {
        put("id", d.id)
        put("fromWoreda", d.fromWoreda)
        put("period", d.period)
        put("preparedBy", d.preparedBy)
        put("approvedBy", d.approvedBy)
        put("note", d.note)
        put("sentAt", d.sentAt)
        put("count", d.count)
        put("paidTotal", d.paidTotal)
    }

    fun dispatchFromJson(obj: JSONObject): DispatchLogEntity? {
        val fromWoreda = EthDateUtils.sanitizeText(obj.optString("fromWoreda", ""))
        if (fromWoreda.isEmpty()) return null
        val id = EthDateUtils.sanitizeText(obj.optString("id", "dm_${System.currentTimeMillis()}"))
        return DispatchLogEntity(
            id = id,
            fromWoreda = fromWoreda,
            period = EthDateUtils.sanitizeText(obj.optString("period", "")),
            preparedBy = EthDateUtils.sanitizeText(obj.optString("preparedBy", "")),
            approvedBy = EthDateUtils.sanitizeText(obj.optString("approvedBy", "")),
            note = EthDateUtils.sanitizeText(obj.optString("note", "")),
            sentAt = EthDateUtils.sanitizeText(obj.optString("sentAt", "")),
            count = obj.optInt("count", 0).coerceAtLeast(0),
            paidTotal = obj.optLong("paidTotal", 0L).coerceAtLeast(0L)
        )
    }

    fun exportFullBackupJson(
        settings: AppSettingsEntity,
        violations: List<ViolationEntity>,
        pads: List<TicketPadEntity>,
        receiptBooks: List<ReceiptBookEntity>,
        trash: List<TrashEntryEntity>,
        dispatchLogs: List<DispatchLogEntity>,
        trainingCredits: List<TrainingCreditEntity>
    ): String {
        val root = JSONObject()
        root.put("settings", JSONObject().apply {
            put("graceDays", settings.graceDays)
            put("dailyRatePct", settings.dailyRatePct)
            put("maxInterestPct", settings.maxInterestPct)
        })
        root.put("trainingCredits", JSONObject().apply {
            trainingCredits.forEach { put(it.driverKey, it.credits) }
        })
        root.put("violations", JSONArray().apply { violations.forEach { put(violationToJson(it)) } })
        root.put("pads", JSONArray().apply { pads.forEach { put(ticketPadToJson(it)) } })
        root.put("receiptBooks", JSONArray().apply { receiptBooks.forEach { put(receiptBookToJson(it)) } })
        root.put("dispatchLog", JSONArray().apply { dispatchLogs.forEach { put(dispatchToJson(it)) } })
        root.put("trash", JSONArray().apply {
            trash.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("kind", t.kind)
                    put("label", t.label)
                    put("deletedAt", t.deletedAt)
                    put("payload", try { JSONObject(t.payloadJson) } catch (_: Exception) { JSONObject() })
                })
            }
        })
        root.put("isDemo", settings.isDemo)
        return root.toString(2)
    }

    fun exportDispatchJson(
        meta: DispatchLogEntity,
        settings: AppSettingsEntity,
        violations: List<ViolationEntity>,
        pads: List<TicketPadEntity>,
        receiptBooks: List<ReceiptBookEntity>
    ): String {
        return JSONObject().apply {
            put("format", "BSZ_WOREDA_DISPATCH_V1")
            put("submissionMeta", dispatchToJson(meta))
            put("settings", JSONObject().apply {
                put("graceDays", settings.graceDays)
                put("dailyRatePct", settings.dailyRatePct)
                put("maxInterestPct", settings.maxInterestPct)
            })
            put("violations", JSONArray().apply { violations.forEach { put(violationToJson(it)) } })
            put("pads", JSONArray().apply { pads.forEach { put(ticketPadToJson(it)) } })
            put("receiptBooks", JSONArray().apply { receiptBooks.forEach { put(receiptBookToJson(it)) } })
        }.toString(2)
    }

    fun parseBackupJson(raw: String): ParsedBackup? {
        return try {
            val obj = JSONObject(raw)
            val vArr = obj.optJSONArray("violations") ?: return null
            val violations = mutableListOf<ViolationEntity>()
            for (i in 0 until vArr.length()) {
                vArr.optJSONObject(i)?.let(::violationFromJson)?.let(violations::add)
            }

            val pads = mutableListOf<TicketPadEntity>()
            obj.optJSONArray("pads")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let(::ticketPadFromJson)?.let(pads::add)
                }
            }

            val receiptBooks = mutableListOf<ReceiptBookEntity>()
            obj.optJSONArray("receiptBooks")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let(::receiptBookFromJson)?.let(receiptBooks::add)
                }
            }

            val dispatchLogs = mutableListOf<DispatchLogEntity>()
            obj.optJSONArray("dispatchLog")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let(::dispatchFromJson)?.let(dispatchLogs::add)
                }
            }

            val trash = mutableListOf<TrashEntryEntity>()
            obj.optJSONArray("trash")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val t = arr.optJSONObject(i) ?: continue
                    val id = EthDateUtils.sanitizeText(t.optString("id", ""))
                    if (id.isEmpty()) continue
                    trash.add(
                        TrashEntryEntity(
                            id = id,
                            kind = EthDateUtils.sanitizeText(t.optString("kind", "violation")),
                            label = EthDateUtils.sanitizeText(t.optString("label", "")),
                            deletedAt = EthDateUtils.sanitizeText(t.optString("deletedAt", "")),
                            payloadJson = (t.optJSONObject("payload") ?: JSONObject()).toString()
                        )
                    )
                }
            }

            val credits = mutableListOf<TrainingCreditEntity>()
            obj.optJSONObject("trainingCredits")?.let { tcObj ->
                val keys = tcObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    credits.add(TrainingCreditEntity(k, tcObj.optInt(k, 0).coerceAtLeast(0)))
                }
            }

            val settings = obj.optJSONObject("settings")?.let { s ->
                AppSettingsEntity(
                    id = 1,
                    graceDays = s.optInt("graceDays", 10).coerceAtLeast(0),
                    dailyRatePct = s.optDouble("dailyRatePct", 5.0).coerceAtLeast(0.0),
                    maxInterestPct = s.optDouble("maxInterestPct", 0.0).coerceAtLeast(0.0),
                    isDemo = false,
                    seeded = true
                )
            }

            val meta = obj.optJSONObject("submissionMeta")?.let(::dispatchFromJson)

            ParsedBackup(settings, violations, pads, receiptBooks, trash, dispatchLogs, credits, meta)
        } catch (_: Exception) {
            null
        }
    }

    private fun escapeCsvCell(cell: Any?): String {
        val str = cell?.toString().orEmpty()
        return if (str.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"${str.replace("\"", "\"\"")}\""
        } else str
    }

    fun buildCsv(headers: List<String>, rows: List<List<Any?>>): String {
        val sb = StringBuilder("\uFEFF")
        sb.append(headers.joinToString(",") { escapeCsvCell(it) }).append("\r\n")
        rows.forEach { row ->
            sb.append(row.joinToString(",") { escapeCsvCell(it) }).append("\r\n")
        }
        return sb.toString()
    }

    fun buildAuditCsv(logs: List<AuditLogEntity>): String {
        val headers = listOf("#", "ቀንና ሰዓት (ኢ.አ.አ.)", "ተግባር", "ዝርዝር", "ሁኔታ")
        val rows = logs.mapIndexed { idx, l -> listOf(idx + 1, l.ts, l.action, l.detail, l.status) }
        return buildCsv(headers, rows)
    }

    fun buildPrintableReportHtml(
        scopeLabel: String,
        settings: AppSettingsEntity,
        rows: List<WoredaSummaryRow>,
        qualityMessage: String
    ): String {
        fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val totCount = rows.sumOf { it.count }
        val totPts = rows.sumOf { it.points }
        val totPaidFine = rows.sumOf { it.paidFine }
        val totPaidInt = rows.sumOf { it.paidInt }
        val totPaid = rows.sumOf { it.paidTotal }
        val totUnpaidFine = rows.sumOf { it.unpaidFine }
        val totUnpaidInt = rows.sumOf { it.unpaidInt }
        val totHeld = rows.sumOf { it.held }
        val totSix = rows.sumOf { it.sixMo }
        val totPadU = rows.sumOf { it.padUsed }
        val totPadT = rows.sumOf { it.padTotal }
        val totRecU = rows.sumOf { it.recUsed }
        val totRecT = rows.sumOf { it.recTotal }

        val bodyRows = rows.joinToString("") { r ->
            """
            <tr>
              <td><strong>${esc(r.woreda)}</strong></td>
              <td class="num">${EthDateUtils.fmtMoney(r.count)}</td>
              <td class="num">${EthDateUtils.fmtMoney(r.points)}</td>
              <td class="num">${EthDateUtils.fmtMoney(r.paidFine)}</td>
              <td class="num">${EthDateUtils.fmtMoney(r.paidInt)}</td>
              <td class="num"><strong>${EthDateUtils.fmtMoney(r.paidTotal)}</strong></td>
              <td class="num">${EthDateUtils.fmtMoney(r.unpaidFine)}</td>
              <td class="num">${EthDateUtils.fmtMoney(r.unpaidInt)}</td>
              <td class="num">${EthDateUtils.fmtMoney(r.held)}</td>
              <td class="num">${EthDateUtils.fmtMoney(r.sixMo)}</td>
              <td class="num">${r.padUsed}/${r.padTotal}</td>
              <td class="num">${r.recUsed}/${r.recTotal}</td>
            </tr>
            """.trimIndent()
        }

        return """
        <!DOCTYPE html>
        <html lang="am">
        <head>
        <meta charset="UTF-8">
        <style>
          body { font-family: sans-serif; color: #0F172A; font-size: 11px; margin: 16px; }
          h1 { font-size: 16px; margin: 4px 0; }
          .sub { color: #0F766E; font-weight: bold; font-size: 11px; }
          .meta { color: #475569; margin-bottom: 12px; font-size: 10px; }
          table { width: 100%; border-collapse: collapse; margin-top: 8px; }
          th, td { border: 1px solid #CBD5E1; padding: 5px 4px; text-align: left; }
          th { background: #F1F5F9; font-size: 9.5px; }
          .num { text-align: right; }
          .tot td { background: #F0FDFA; font-weight: bold; }
          .note { margin-top: 12px; padding: 8px; border-left: 3px solid #0F766E; background: #F8FAFC; }
          .signs { display: flex; justify-content: space-between; margin-top: 28px; gap: 18px; }
          .sign { flex: 1; }
          .line { border-bottom: 1px solid #0F172A; height: 28px; margin-bottom: 4px; }
        </style>
        </head>
        <body>
          <div class="sub">ደቡብ ምዕራብ ኢትዮጵያ ሕዝቦች ክልል • ቤንች ሸኮ ዞን ትራንስፖርት መምሪያ</div>
          <h1>የትራፊክ ደንብ መተላለፍ፣ የፓድ/ደረሰኝ ርክክብ እና የገቢ ማጠቃለያ ሪፖርት</h1>
          <div class="meta">የሪፖርት ቀን፡ ${esc(EthDateUtils.todayEtLabel())} • ወሰን፡ ${esc(scopeLabel)} • ወለድ፡ ከ${settings.graceDays} ቀን በኋላ ${settings.dailyRatePct}%/ቀን</div>
          <table>
            <thead>
              <tr>
                <th>ወረዳ / ከተማ አስተዳደር</th>
                <th class="num">ጥፋት</th>
                <th class="num">ነጥብ</th>
                <th class="num">የተከፈለ ዋና</th>
                <th class="num">ወለድ</th>
                <th class="num">ጠቅላላ</th>
                <th class="num">ያልተከፈለ</th>
                <th class="num">ያልተከፈለ ወለድ</th>
                <th class="num">ሰነድ</th>
                <th class="num">6+ ወር</th>
                <th class="num">ፓድ</th>
                <th class="num">ደረሰኝ</th>
              </tr>
            </thead>
            <tbody>
              $bodyRows
              <tr class="tot">
                <td>የቤንች ሸኮ ዞን ድምር</td>
                <td class="num">${EthDateUtils.fmtMoney(totCount)}</td>
                <td class="num">${EthDateUtils.fmtMoney(totPts)}</td>
                <td class="num">${EthDateUtils.fmtMoney(totPaidFine)}</td>
                <td class="num">${EthDateUtils.fmtMoney(totPaidInt)}</td>
                <td class="num">${EthDateUtils.fmtMoney(totPaid)}</td>
                <td class="num">${EthDateUtils.fmtMoney(totUnpaidFine)}</td>
                <td class="num">${EthDateUtils.fmtMoney(totUnpaidInt)}</td>
                <td class="num">${EthDateUtils.fmtMoney(totHeld)}</td>
                <td class="num">${EthDateUtils.fmtMoney(totSix)}</td>
                <td class="num">$totPadU/$totPadT</td>
                <td class="num">$totRecU/$totRecT</td>
              </tr>
            </tbody>
          </table>
          <div class="note">${esc(qualityMessage)}</div>
          <div class="signs">
            <div class="sign"><div class="line"></div><strong>ያዘጋጀው የመረጃ ሰራተኛ</strong><br>ስም፣ ፊርማ እና ቀን</div>
            <div class="sign"><div class="line"></div><strong>ያረጋገጠው የወረዳ ጽ/ቤት ኃላፊ</strong><br>ስም፣ ፊርማ እና ቀን</div>
            <div class="sign"><div class="line"></div><strong>የተረከበው የዞን ትራንስፖርት መምሪያ</strong><br>ስም፣ ፊርማ እና ቀን</div>
          </div>
        </body>
        </html>
        """.trimIndent()
    }

    fun buildSingleViolationPrintHtml(
        v: ViolationEntity,
        interest: Int,
        settings: AppSettingsEntity
    ): String {
        fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        val total = v.fine.toLong() + interest.toLong()
        val ageDays = EthDateUtils.daysBetween(v.date, if (v.paid && v.paymentDate.isNotBlank()) v.paymentDate else null)
        val appealText = TrafficConstants.appealBadgeText(v.appealStatus) ?: "ቅሬታ የለም"
        val docStatus = if (v.heldType.isNotBlank()) {
            "${v.heldType} (${if (v.returned) "ተመልሷል" else "ተይዟል"})${if (v.archiveNo.isNotBlank()) " — ማህደር #${v.archiveNo}" else ""}"
        } else "ምንም አልተያዘም"
        val statusColor = if (v.paid) "#047857" else "#BE123C"
        val statusText = if (v.paid) "ተከፍሏል" else "አልተከፈለም"
        val payInfo = if (v.paid) {
            "ደረሰኝ #${v.paymentReceiptNo.ifBlank { "—" }} • ቀን፡ ${if (v.paymentDate.isNotBlank()) EthDateUtils.toEtDateStr(v.paymentDate) else "—"}"
        } else {
            "አልተከፈለም (${ageDays} ቀን ቆይቷል)"
        }

        return """
        <!DOCTYPE html>
        <html lang="am">
        <head>
        <meta charset="UTF-8">
        <style>
          body { font-family: sans-serif; color: #0F172A; font-size: 12px; margin: 22px; }
          .card { border: 2px solid #0F172A; border-radius: 8px; padding: 18px; max-width: 720px; margin: 0 auto; }
          .head { display: flex; justify-content: space-between; align-items: flex-start; border-bottom: 2px solid #0F766E; padding-bottom: 10px; margin-bottom: 14px; }
          .org { color: #0F766E; font-size: 11px; font-weight: bold; }
          h1 { font-size: 18px; margin: 4px 0 2px; }
          .badge { background: $statusColor; color: #FFFFFF; padding: 5px 12px; border-radius: 20px; font-weight: bold; font-size: 12px; }
          table { width: 100%; border-collapse: collapse; margin-top: 8px; }
          td { border: 1px solid #CBD5E1; padding: 7px 10px; vertical-align: top; }
          .lbl { background: #F1F5F9; font-weight: bold; width: 32%; color: #334155; }
          .totals { margin-top: 12px; background: #F0FDFA; border: 1px solid #99F6E4; border-radius: 6px; padding: 10px 14px; }
          .trow { display: flex; justify-content: space-between; margin: 4px 0; }
          .grand { border-top: 1px solid #0F766E; padding-top: 6px; margin-top: 6px; font-size: 15px; font-weight: bold; color: #0F766E; }
          .meta { font-size: 10px; color: #475569; margin-top: 12px; }
          .signs { display: flex; justify-content: space-between; margin-top: 28px; gap: 20px; }
          .sign { flex: 1; }
          .line { border-bottom: 1px solid #0F172A; height: 28px; margin-bottom: 4px; }
        </style>
        </head>
        <body>
          <div class="card">
            <div class="head">
              <div>
                <div class="org">ደቡብ ምዕራብ ኢትዮጵያ ሕዝቦች ክልል • ቤንች ሸኮ ዞን ትራንስፖርት መምሪያ</div>
                <h1>${if (v.paid) "የትራፊክ ቅጣት ክፍያ ማረጋገጫ ሰነድ" else "የትራፊክ ደንብ መተላለፍ ማስታወቂያ"}</h1>
                <div class="meta">ደንብ ቁጥር 557/2016 ዓ.ም. • የታተመበት ቀን፡ ${esc(EthDateUtils.todayEtLabel())}</div>
              </div>
              <div class="badge">$statusText</div>
            </div>
            <table>
              <tr><td class="lbl">አሽከርካሪ ሙሉ ስም</td><td><strong>${esc(v.driver)}</strong></td></tr>
              <tr><td class="lbl">መንጃ ፈቃድ / ታርጋ ቁ.</td><td>${esc(v.license.ifBlank { "—" })} / ${esc(v.plate.ifBlank { "—" })}</td></tr>
              <tr><td class="lbl">ወረዳ / ከተማ አስተዳደር</td><td>${esc(v.woreda)}${if (v.kebele.isNotBlank() || v.location.isNotBlank()) " — ${esc(listOf(v.kebele, v.location).filter { it.isNotBlank() }.joinToString(" • "))}" else ""}</td></tr>
              <tr><td class="lbl">የጥፋት ቀን (ኢ.አ.አ.)</td><td>${esc(EthDateUtils.toEtDateStr(v.date))} (${esc(v.date)})</td></tr>
              <tr><td class="lbl">የተፈጸመው ጥፋት</td><td><strong>${esc(v.violation)}</strong></td></tr>
              <tr><td class="lbl">የቅጣት ፓድ ቁጥር</td><td>${esc(v.ticketNo.ifBlank { "—" })}</td></tr>
              <tr><td class="lbl">የክፍያ ሁኔታና ደረሰኝ</td><td>${esc(payInfo)}</td></tr>
              <tr><td class="lbl">የጥፋት ነጥብ</td><td><strong>${v.points} ነጥብ</strong></td></tr>
              <tr><td class="lbl">የተያዘ ሰነድ</td><td>${esc(docStatus)}</td></tr>
              <tr><td class="lbl">ቅሬታ / ይግባኝ (አንቀጽ 95)</td><td>${esc(appealText)}</td></tr>
            </table>
            <div class="totals">
              <div class="trow"><span>ዋና ቅጣት</span><strong>${EthDateUtils.fmtMoney(v.fine)} ብር</strong></div>
              <div class="trow"><span>የመዘግየት ወለድ (ከ${settings.graceDays} ቀን በኋላ ${settings.dailyRatePct}%/ቀን)</span><strong>${EthDateUtils.fmtMoney(interest)} ብር</strong></div>
              <div class="trow grand"><span>ጠቅላላ መጠን</span><span>${EthDateUtils.fmtMoney(total)} ብር</span></div>
            </div>
            <div class="meta">ማሳሰቢያ፡ በደንብ ቁጥር 557/2016 ዓ.ም. አንቀጽ 95(6) መሠረት ቅጣቱ በ10 የስራ ቀን ውስጥ መከፈል አለበት፤ ከ6 ወር በላይ ያልተከፈለ ቅጣት እስከ 6 ወር መንጃ ፈቃድ እግድ ያስከትላል።</div>
            <div class="signs">
              <div class="sign"><div class="line"></div><strong>ያዘጋጀው ባለሙያ</strong><br>ስም፣ ፊርማ እና ቀን</div>
              <div class="sign"><div class="line"></div><strong>አሽከርካሪ / ተቀባይ</strong><br>ስም፣ ፊርማ እና ቀን</div>
            </div>
          </div>
        </body>
        </html>
        """.trimIndent()
    }

    fun buildViolationShareText(v: ViolationEntity, interest: Int): String {
        val total = v.fine.toLong() + interest.toLong()
        return buildString {
            appendLine("ቤንች ሸኮ ዞን ትራንስፖርት መምሪያ (ደንብ 557/2016 ዓ.ም.)")
            appendLine(if (v.paid) "የክፍያ ማረጋገጫ" else "የትራፊክ ጥፋት ማስታወቂያ")
            appendLine("━━━━━━━━━━━━━━━━")
            appendLine("አሽከርካሪ፡ ${v.driver}")
            if (v.license.isNotBlank()) appendLine("መንጃ ፈቃድ፡ ${v.license}")
            if (v.plate.isNotBlank()) appendLine("ታርጋ ቁ.፡ ${v.plate}")
            appendLine("ወረዳ፡ ${v.woreda}")
            appendLine("ቀን (ኢ.አ.አ.)፡ ${EthDateUtils.toEtDateStr(v.date)}")
            appendLine("ጥፋት፡ ${v.violation}")
            if (v.ticketNo.isNotBlank()) appendLine("የቅጣት ፓድ ቁ.፡ #${v.ticketNo}")
            appendLine("ነጥብ፡ ${v.points}")
            appendLine("ዋና ቅጣት፡ ${EthDateUtils.fmtMoney(v.fine)} ብር")
            appendLine("ወለድ፡ ${EthDateUtils.fmtMoney(interest)} ብር")
            appendLine("ጠቅላላ፡ ${EthDateUtils.fmtMoney(total)} ብር")
            if (v.paid) {
                appendLine("ሁኔታ፡ ተከፍሏል (ደረሰኝ #${v.paymentReceiptNo})")
                if (v.paymentDate.isNotBlank()) appendLine("የክፍያ ቀን፡ ${EthDateUtils.toEtDateStr(v.paymentDate)}")
            } else {
                appendLine("ሁኔታ፡ አልተከፈለም")
            }
            if (v.heldType.isNotBlank()) {
                appendLine("ሰነድ፡ ${v.heldType} (${if (v.returned) "ተመልሷል" else "ተይዟል"})")
            }
        }.trim()
    }
}
