package com.example.data

import com.example.data.db.ReceiptBookEntity
import com.example.data.db.TicketPadEntity
import com.example.data.db.ViolationEntity
import com.example.util.EthDateUtils
import org.json.JSONObject

object DemoDataFactory {
    fun buildViolations(): List<ViolationEntity> = listOf(
        ViolationEntity(
            id = "v_demo_1",
            date = EthDateUtils.isoDaysAgo(22),
            driver = "አበበ ከበደ",
            license = "SW-10241",
            plate = "ኮድ 3 - 44120",
            woreda = "ሚዛን አማን ከተማ አስተዳደር",
            kebele = "ሂባ 01",
            location = "ሚዛን መናኸሪያ መግቢያ",
            violation = "ደረጃ 3 — ቀይ መብራት መጣስ / ከመስመር መውጣት / ትርፍ ሰው",
            points = 3,
            fine = 1500,
            ticketNo = "1001",
            paid = false,
            heldType = "መንጃ ፈቃድ",
            archiveNo = "MA-ARCH-012",
            appealStatus = "NONE",
            returned = false
        ),
        ViolationEntity(
            id = "v_demo_2",
            date = EthDateUtils.isoDaysAgo(195),
            driver = "አበበ ከበደ",
            license = "SW-10241",
            plate = "ኮድ 3 - 44120",
            woreda = "ደቡብ ቤንች ወረዳ (ደብረወርቅ)",
            kebele = "ደብረወርቅ 01",
            location = "ዋናው አስፋልት መታጠፊያ",
            violation = "ፍጥነት ከ11–20 ኪ.ሜ/ሰ በላይ ማሽከርከር (አንቀጽ 25(7))",
            points = 3,
            fine = 1700,
            ticketNo = "1002",
            paid = false,
            heldType = "ሊብሬ",
            archiveNo = "DB-ARCH-008",
            appealStatus = "OFFICE_2D",
            returned = false
        ),
        ViolationEntity(
            id = "v_demo_3",
            date = EthDateUtils.isoDaysAgo(18),
            driver = "ዳዊት ተስፋዬ",
            license = "SW-20418",
            plate = "ኮድ 1 - 19002",
            woreda = "ሸኮ ወረዳ (ሸኮ)",
            kebele = "ሸኮ 01",
            location = "ገበያ ማዕከል ፊት ለፊት",
            violation = "ደረጃ 3 — ሞባይል ስልክ / ቪዲዮ ማየት (አንቀጽ 6)",
            points = 3,
            fine = 1500,
            ticketNo = "1003",
            paid = true,
            paymentReceiptNo = "5001",
            paymentDate = EthDateUtils.isoDaysAgo(2),
            paidInterest = 450,
            appealStatus = "NONE",
            returned = false
        ),
        ViolationEntity(
            id = "v_demo_4",
            date = EthDateUtils.isoDaysAgo(210),
            driver = "ብሩክ ታደሰ",
            license = "SW-31890",
            plate = "ኮድ 3 - 77815",
            woreda = "ጉራፈርዳ ወረዳ (ቢፍቱ)",
            kebele = "ቢፍቱ 02",
            location = "ፍተሻ ኬላ አካባቢ",
            violation = "ታግዶ ማሽከርከር (አንቀጽ 95)",
            points = 8,
            fine = 3000,
            ticketNo = "2001",
            paid = false,
            heldType = "ተሽከርካሪ",
            archiveNo = "GF-ARCH-003",
            appealStatus = "BODY_5D",
            returned = true
        ),
        ViolationEntity(
            id = "v_demo_5",
            date = EthDateUtils.isoDaysAgo(14),
            driver = "ሳሙኤል ገብሬ",
            license = "SW-11904",
            plate = "ኮድ 1 - 30218",
            woreda = "ሰሜን ቤንች ወረዳ (ቢር)",
            kebele = "ቢር 01",
            location = "ድልድይ መውጫ",
            violation = "ደረጃ 2 — የጆሮ ማዳመጫ / ከፍተኛ ድምፅ (አንቀጽ 9(7)፣ 73(4))",
            points = 2,
            fine = 1000,
            ticketNo = "1004",
            paid = true,
            paymentReceiptNo = "5002",
            paymentDate = EthDateUtils.isoDaysAgo(5),
            paidInterest = 0,
            heldType = "ታርጋ",
            archiveNo = "SB-ARCH-019",
            appealStatus = "NONE",
            returned = true
        )
    )

    fun buildTicketPads(): List<TicketPadEntity> = listOf(
        TicketPadEntity(
            id = "p_demo_1",
            code = "PAD-MA-01",
            controller = "ተስፋዬ መንግስቱ",
            woreda = "ሚዛን አማን ከተማ አስተዳደር",
            date = EthDateUtils.isoDaysAgo(30),
            fromNum = 1001,
            toNum = 1015,
            prefix = "",
            padLen = 0,
            statusesJson = JSONObject().apply {
                put("1001", "used")
                put("1002", "used")
                put("1003", "used")
                put("1004", "used")
                put("1005", "void")
            }.toString()
        ),
        TicketPadEntity(
            id = "p_demo_2",
            code = "PAD-GF-01",
            controller = "መለሰ አየለ",
            woreda = "ጉራፈርዳ ወረዳ (ቢፍቱ)",
            date = EthDateUtils.isoDaysAgo(12),
            fromNum = 2001,
            toNum = 2010,
            prefix = "",
            padLen = 0,
            statusesJson = JSONObject().apply {
                put("2001", "used")
            }.toString()
        )
    )

    fun buildReceiptBooks(): List<ReceiptBookEntity> = listOf(
        ReceiptBookEntity(
            id = "rb_demo_1",
            code = "REC-MA-01",
            cashier = "ትግስት አለሙ",
            woreda = "ሚዛን አማን ከተማ አስተዳደር",
            date = EthDateUtils.isoDaysAgo(30),
            fromNum = 5001,
            toNum = 5015,
            prefix = "",
            padLen = 0,
            statusesJson = JSONObject().apply {
                put("5001", "used")
                put("5002", "used")
                put("5003", "void")
            }.toString()
        )
    )
}
