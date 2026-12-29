package com.example.data.seed

import com.example.data.model.ChecklistItem
import com.example.data.model.ClientProfile
import com.example.data.model.DailyNote
import com.example.data.model.FinancialWindow
import com.example.data.model.InvoiceRecord
import com.example.data.model.PracticeAdmin

object SfsSeedData {

    val defaultAdmins = listOf(
        PracticeAdmin(
            id = "ADM1",
            name = "Mrs Sajida F Smith",
            username = "Sajida1",
            pin = "1003",
            role = "Main Administrator",
            removable = false
        ),
        PracticeAdmin(
            id = "ADM2",
            name = "Andre Jr Ndala",
            username = "Andre",
            pin = "3016",
            role = "Administrator",
            removable = true
        ),
        PracticeAdmin(
            id = "ADM3",
            name = "Cheydin C",
            username = "Cheydin",
            pin = "2010",
            role = "Editor & Admissions Admin",
            removable = true
        )
    )

    val defaultWindows = listOf(
        FinancialWindow(id = "WIN_2024", name = "MARCH 2024 - FEB 2025", sortOrder = 0L),
        FinancialWindow(id = "WIN_2025", name = "MARCH 2025 - FEB 2026", sortOrder = 1L),
        FinancialWindow(id = "WIN_2026", name = "MARCH 2026 - FEB 2027", sortOrder = 2L),
        FinancialWindow(id = "WIN_2027", name = "MARCH 2027 - FEB 2028", sortOrder = 3L)
    )

    private data class RawClient(
        val contact: String,
        val email: String,
        val company: String,
        val fee: Double,
        val address: String
    )

    private val rawClients = listOf(
        RawClient("GAYLES HERSELMAN", "gayleherselman@gmail.com", "GAYLES HERSELMAN", 3000.0, ""),
        RawClient("NEELAN K MOODLEY", "neelan@jcsclearing.com", "JAYDEN CUSTOMS SERVICES", 3500.0, ""),
        RawClient("DEAN AND DEBBIE", "info@northridinggardens.co.za", "NORTHRIDING GARDEN SERVICE", 3250.0, ""),
        RawClient("LESTER / NATHAN", "lester.mostert@gmail.com; nathan@uttech.co.za", "ULTIMATE THROUGHPUT TECHNOLOGIES", 3498.0, "4 KAMMASSIE STREET, BRACKENDOWNS EXT 5 1448"),
        RawClient("MR YA-EESH SIDAT", "ya-eesh@blackmediainc.co.za", "SYNERGY", 10395.0, ""),
        RawClient("CODY BLANC", "sales@rebelfire.co.za", "REBEL FIRE", 2750.0, ""),
        RawClient("HELEN K & HARRY K", "harry.gr73@gmail.com; h.business.sa@outlook.com", "FIRST ASSIST SECURITY", 4279.0, ""),
        RawClient("STEVEN BERMAN", "sberman396@gmail.com", "SMB CULTIVO ZA (PTY) LTD", 2035.0, ""),
        RawClient("ESTELLE AND RIAN", "admin@alpharealestate.co.za", "ALPHA REAL ESTATE & PROSPO", 2000.0, ""),
        RawClient("BRENDA & ALEX NK", "brendablack3031@gmail.com; alex@brendablackswimschools.co.za", "BBSS", 2035.0, ""),
        RawClient("LEROY SOLO", "leroy.solo@gmail.com", "KHUTHALANI GROUP T/A ADWORX", 1980.0, ""),
        RawClient("SENISHCA PADAYCHY & SAL", "senishcapadayachy@gmail.com", "CARINVAL", 1925.0, ""),
        RawClient("TAMSIN SHEABY", "tamsinshe@gmail.com", "LA BELLA BEAUTY", 1683.0, ""),
        RawClient("DARREN MYBURGH", "darrenmyburgh31@gmail.com", "TWO ZEBRA", 1320.0, ""),
        RawClient("RANDALL JOSEPH", "ran.w.joseph@gmail.com", "RANDALLS TRANS", 1100.0, ""),
        RawClient("CINDY", "cindysanza@gmail.com", "BOKAMOSO BA LERATO (PTY) LTD", 935.0, ""),
        RawClient("SENISHCA PADAYCHY & SAL", "sal@ramsflowers.co.za", "SAL'S COFFEE SHOP", 935.0, ""),
        RawClient("LEAN H SWENEPOL", "lean.swanepoel74@gmail.com", "LEAN", 605.0, ""),
        RawClient("LAURA", "simplyscrubssa@gmail.com", "SIMPLY SCRUBS", 500.0, ""),
        RawClient("RYAN SCHEEPERS", "ryanc.scheepers@gmail.com", "DYNAMIC HANDYMAN", 400.0, ""),
        RawClient("SHAFFEY SINGH", "mrshaffeysingh@gmail.com", "KEPEDE (PTY) LTD", 300.0, ""),
        RawClient("MR YA-EESH SIDAT", "ya-eesh@blackmediainc.co.za", "EESY CONSULTING (PTY) LTD", 2266.0, ""),
        RawClient("MR YA-EESH SIDAT", "ya-eesh@blackmediainc.co.za", "AFRICA MEDIA COVERAGE", 1738.0, ""),
        RawClient("MZWANDILE BUTHELEZI", "mbuthelezi@coefficienteng.co.za", "COEFFICIENT (PTY) LTD", 2266.0, ""),
        RawClient("OSCAR", "ggbodyandpaint@gmail.com", "GG AUTO BODY AND PAINT", 1716.0, ""),
        RawClient("NUNO", "nuno@ncrelectrical.co.za", "NCR ELECTRICAL", 2750.0, ""),
        RawClient("GEORGE & LISA EVE", "george@guardians-security.co.za; lisa@guardians-security.co.za", "GUARDIANS SECURITY", 3201.0, ""),
        RawClient("HELEN K & HARRY K", "harry.gr73@gmail.com; h.business.sa@outlook.com", "NEW TRIDENT CATERING", 1837.0, ""),
        RawClient("BRANDON", "brandongovender32@gmail.com", "KGB SALES", 2475.0, ""),
        RawClient("DIMEE", "", "SIMPLFIED RECRUITMENT", 350.0, ""),
        RawClient("DION JOHN", "dion@freightconcepts.co.za", "DJ GROUP", 2000.0, "")
    )

    val defaultClients: List<ClientProfile> = rawClients.mapIndexed { idx, c ->
        ClientProfile(
            id = "C${idx + 1}",
            company = c.company,
            contact = c.contact,
            email = c.email,
            fee = c.fee,
            address = c.address
        )
    }

    private fun makeInv(
        ref: Long,
        monthGroup: String,
        contact: String,
        company: String,
        amount: Double,
        paid: Double,
        status: String,
        docsDone: Boolean,
        detail: String = "Monthly bookkeeping fee"
    ): InvoiceRecord {
        val match = defaultClients.find {
            company.uppercase().contains(it.company.split(" ").first().uppercase())
        }
        return InvoiceRecord(
            id = "INV-$ref",
            windowId = "WIN_2026",
            ref = ref,
            monthGroup = monthGroup,
            contact = contact,
            email = match?.email.orEmpty(),
            address = match?.address.orEmpty(),
            company = company,
            detail = detail,
            amount = amount,
            paid = paid,
            status = status,
            docsDone = docsDone,
            comments = "",
            paymentDate = ""
        )
    }

    val defaultInvoices: List<InvoiceRecord> = listOf(
        makeInv(1, "MARCH 2026 (BABY VAT)", "OSCAR", "GG AUTO BODY AND PAINT", 1485.0, 1485.0, "PAID", true),
        makeInv(2, "MARCH 2026 (BABY VAT)", "MR SIDAT", "NOTEWORTHY", 2266.0, 0.0, "PENDING", false),
        makeInv(3, "MARCH 2026 (BABY VAT)", "MR SIDAT", "SYNERGY", 10395.0, 0.0, "PENDING", true),
        makeInv(13, "MARCH 2026 (BABY VAT)", "CODY BLANC", "REBEL FIRE", 2750.0, 2750.0, "PAID", true),
        makeInv(15, "MARCH 2026 (BABY VAT)", "LEROY SOLO", "ADWORK", 1980.0, 3000.0, "PAID", true),
        makeInv(252, "SEPTEMBER 2026 (BABY VAT)", "LESTER / NATHAN", "ULTIMATE THROUGHPUT TECHNOLOGIES", 7250.0, 0.0, "PENDING", true, "Additional payroll"),
        makeInv(293, "OCTOBER 2026 (BIG VAT)", "ADIL REH", "NEXTECH GADGETS", 27000.0, 12000.0, "PARTIALLY PAID", false),
        makeInv(329, "DECEMBER 2026 (BIG VAT)", "MR SIDAT", "EESY CONSULTING (PTY) LTD", 2266.0, 0.0, "PENDING", true),
        makeInv(330, "DECEMBER 2026 (BIG VAT)", "MR SIDAT", "SYNERGY", 10395.0, 0.0, "PENDING", true),
        makeInv(349, "DECEMBER 2026 (BIG VAT)", "TAMSIN SHEABY", "LA BELLA BEAUTY", 1683.0, 0.0, "PENDING", true),
        makeInv(354, "DECEMBER 2026 (BIG VAT)", "DEAN AND DEBBIE", "NORTHRIDING GARDEN SERVICE", 3250.0, 0.0, "PENDING", true),
        makeInv(361, "DECEMBER 2026 (BIG VAT)", "HELEN & HARRY", "NEW TRIDENT CATERING", 1837.0, 0.0, "SUSPENDED", false),
        makeInv(362, "DECEMBER 2026 (BIG VAT)", "HELEN & HARRY", "FIRST ASSIST SECURITY TEAM PTY LTD", 4279.0, 0.0, "SUSPENDED", false)
    )

    val defaultNotes: List<DailyNote> = listOf(
        DailyNote(
            id = "NOTE_DEC18",
            dateKey = "2026-12-18",
            text = "December 2026 invoices already generated and sent. Batch locked."
        ),
        DailyNote(
            id = "NOTE_DEC28",
            dateKey = "2026-12-28",
            text = "Review overdue debtors & send payment reminders."
        )
    )

    val defaultChecklist: List<ChecklistItem> = listOf(
        ChecklistItem(id = "CK1", text = "Verify December 2026 invoices sent on 18 Dec", done = true, sortOrder = 0L),
        ChecklistItem(id = "CK2", text = "Upload latest bank statement for auto-allocation", done = false, sortOrder = 1L),
        ChecklistItem(id = "CK3", text = "Send 4+ month overdue statements & reminders", done = false, sortOrder = 2L),
        ChecklistItem(id = "CK4", text = "Confirm client source documents in Digital Drop File", done = false, sortOrder = 3L)
    )
}
