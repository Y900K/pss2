package com.aistudio.hrhandbook.data

/**
 * Logical parts of the HR, Payroll & Labour Law Handbook (Updated 2 November 2026).
 */
enum class HandbookPart(
  val code: String,
  val title: String,
) {
  A("Part A", "People & Hiring (Sec 01–03)"),
  B("Part B", "Pay & Tax (Sec 04–05)"),
  C("Part C", "Compliance & Law (Sec 06–10)"),
  D("Part D", "Performance & Relations (Sec 11–14)"),
  E("Part E", "Reference & Revision (Sec 15–16)"),
}

/**
 * Table-of-contents entry for each of the 16 handbook sections.
 * [startPage] and [endPage] are 1-based (1..30); [startPageIndex] is 0-based (0..29).
 */
data class TocSection(
  val sectionNumber: Int,
  val code: String,
  val title: String,
  val subtitle: String,
  val part: HandbookPart,
  val startPage: Int,
  val endPage: Int,
) {
  val startPageIndex: Int get() = startPage - 1
  val endPageIndex: Int get() = endPage - 1
}

/**
 * Searchable offline index entry for a single page (1..30) of the handbook.
 */
data class PageIndexEntry(
  val pageNumber: Int,
  val sectionNumber: Int,
  val sectionTitle: String,
  val part: HandbookPart,
  val keywords: List<String>,
  val summaryText: String,
) {
  val pageIndex: Int get() = pageNumber - 1
}

/**
 * Result item returned by [HandbookTocAndSearchIndex.search].
 */
data class SearchHit(
  val pageNumber: Int,
  val sectionNumber: Int,
  val sectionTitle: String,
  val snippet: String,
  val matchCount: Int,
) {
  val pageIndex: Int get() = pageNumber - 1
}

/**
 * Complete 30-page Table of Contents (Parts A–E, Sections 01–16 + Roadmap p.1)
 * and offline full-text index updated to the 2 November 2026 edition.
 */
object HandbookTocAndSearchIndex {
  const val TOTAL_PAGES = 30
  const val ROADMAP_PAGE = 1

  val sections: List<TocSection> = listOf(
    TocSection(
      sectionNumber = 1,
      code = "Sec 01",
      title = "HRM Overview",
      subtitle = "Functions, planning, org structure, HR audit",
      part = HandbookPart.A,
      startPage = 2,
      endPage = 4,
    ),
    TocSection(
      sectionNumber = 2,
      code = "Sec 02",
      title = "Talent Acquisition & Recruitment",
      subtitle = "400->8 funnel, sourcing, interviews, EVP",
      part = HandbookPart.A,
      startPage = 5,
      endPage = 6,
    ),
    TocSection(
      sectionNumber = 3,
      code = "Sec 03",
      title = "Employee Lifecycle & Types of Employment",
      subtitle = "Joining, probation, leave, LOP, exit checklist",
      part = HandbookPart.A,
      startPage = 6,
      endPage = 9,
    ),
    TocSection(
      sectionNumber = 4,
      code = "Sec 04",
      title = "Compensation, Benefits & Payroll",
      subtitle = "CTC, worker types, payroll cycle, ₹31,011.20 sheet",
      part = HandbookPart.B,
      startPage = 9,
      endPage = 11,
    ),
    TocSection(
      sectionNumber = 5,
      code = "Sec 05",
      title = "Income Tax on Salary",
      subtitle = "Income-tax Act 2025, Sec 392, Form 130/124/138",
      part = HandbookPart.B,
      startPage = 11,
      endPage = 12,
    ),
    TocSection(
      sectionNumber = 6,
      code = "Sec 06",
      title = "Statutory Compliance: PF, ESI, EDLI, Gratuity, Bonus",
      subtitle = "₹25,000 PF ceiling, ₹21,000 ESIC, PT & LWF",
      part = HandbookPart.C,
      startPage = 13,
      endPage = 14,
    ),
    TocSection(
      sectionNumber = 7,
      code = "Sec 07",
      title = "Labour Codes & Other Key Laws",
      subtitle = "4 Codes in force, 50% wage rule, POSH, DPDP 2023",
      part = HandbookPart.C,
      startPage = 15,
      endPage = 16,
    ),
    TocSection(
      sectionNumber = 8,
      code = "Sec 08",
      title = "Statutory Forms, Registers, Returns & Due Dates",
      subtitle = "Monthly 7th/15th/25th rhythm, Form 138/130, registers",
      part = HandbookPart.C,
      startPage = 16,
      endPage = 17,
    ),
    TocSection(
      sectionNumber = 9,
      code = "Sec 09",
      title = "Contract Labour, Staffing Model & Apprenticeship",
      subtitle = "Principal employer, cost-plus ₹31,011.20, NAPS/NATS",
      part = HandbookPart.C,
      startPage = 18,
      endPage = 19,
    ),
    TocSection(
      sectionNumber = 10,
      code = "Sec 10",
      title = "Worked Examples",
      subtitle = "On-roll ₹40k slip, leave, OT, F&F ₹60,765 waterfall",
      part = HandbookPart.C,
      startPage = 19,
      endPage = 20,
    ),
    TocSection(
      sectionNumber = 11,
      code = "Sec 11",
      title = "Performance Management",
      subtitle = "SMART (Relevant), 9-Box grid, KRA/KSA/KPI, PIP",
      part = HandbookPart.D,
      startPage = 21,
      endPage = 22,
    ),
    TocSection(
      sectionNumber = 12,
      code = "Sec 12",
      title = "Employee Engagement",
      subtitle = "eNPS, survey cycle, Maslow/Herzberg, DEI & wellbeing",
      part = HandbookPart.D,
      startPage = 22,
      endPage = 23,
    ),
    TocSection(
      sectionNumber = 13,
      code = "Sec 13",
      title = "Training & Development (L&D)",
      subtitle = "70-20-10 model, TNA, Kirkpatrick 4 levels, Training ROI",
      part = HandbookPart.D,
      startPage = 24,
      endPage = 25,
    ),
    TocSection(
      sectionNumber = 14,
      code = "Sec 14",
      title = "Industrial Relations & Conflict Management",
      subtitle = "5 styles (Accommodating), 4-step dispute ladder, IR Code",
      part = HandbookPart.D,
      startPage = 25,
      endPage = 26,
    ),
    TocSection(
      sectionNumber = 15,
      code = "Sec 15",
      title = "Glossary, Review Notes & Sources",
      subtitle = "Collar spectrum, abbreviations, S.O. 5109(E) corrections",
      part = HandbookPart.E,
      startPage = 27,
      endPage = 28,
    ),
    TocSection(
      sectionNumber = 16,
      code = "Sec 16",
      title = "Revision Toolkit",
      subtitle = "23 formula cheat sheet & 12 HR interview Q&A",
      part = HandbookPart.E,
      startPage = 29,
      endPage = 30,
    ),
  )

  val pages: List<PageIndexEntry> = listOf(
    PageIndexEntry(
      pageNumber = 1,
      sectionNumber = 0,
      sectionTitle = "Roadmap & Edition Updates (Nov 2026)",
      part = HandbookPart.A,
      keywords = listOf("roadmap", "labour codes", "21 nov 2025", "25,000", "21,000", "form 130", "form 138", "section 392", "dpdp", "13 may 2027"),
      summaryText = "HR, Payroll & Labour Law Handbook updated 2 November 2026. Roadmap of Sections 01–16 across Parts A–E. Four Labour Codes in force since 21 Nov 2025; PF/EPS/EDLI wage ceiling ₹25,000 from 17 Sep 2026 (ESIC stays ₹21,000). Income-tax Act 2025 effective 1 Apr 2026: Form 130 replaces Form 16, Form 138 replaces Form 24Q, Section 392 covers TDS on salary. DPDP Rules notified Nov 2025 with core employer duties starting 13 May 2027.",
    ),
    PageIndexEntry(
      pageNumber = 2,
      sectionNumber = 1,
      sectionTitle = "HRM Overview",
      part = HandbookPart.A,
      keywords = listOf("hrm", "life cycle", "hire to retire", "seven core functions", "objectives", "talent acquisition", "compliance"),
      summaryText = "Section 01 HRM Overview: 9-stage employee life cycle (Attract, Recruit, Select, Onboard, Develop, Perform, Reward, Retain, Exit). Seven core HR functions: Talent Acquisition, Compensation & Benefits, Performance Management, Learning & Development, Employee Engagement, Industrial/Employee Relations, Compliance & Records. Objectives: Organisational, Functional, Societal, Personal.",
    ),
    PageIndexEntry(
      pageNumber = 3,
      sectionNumber = 1,
      sectionTitle = "HRM Overview",
      part = HandbookPart.A,
      keywords = listOf("personnel management", "hrp", "job analysis", "job description", "job specification", "hrbp", "chro", "attrition", "time-to-hire", "cost-per-hire"),
      summaryText = "Modern HRM vs traditional personnel management (HRIS, analytics, AI-assisted screening). Five-step Human Resource Planning (forecast demand, supply, gap, action, review) built on job analysis (JD and job specification). Common HR roles (HRBP, TA, Payroll, L&D, ER, CHRO). Key HR metrics: Attrition rate, Absenteeism rate, Time-to-hire, Cost-per-hire, Training hours per employee.",
    ),
    PageIndexEntry(
      pageNumber = 4,
      sectionNumber = 1,
      sectionTitle = "HRM Overview",
      part = HandbookPart.A,
      keywords = listOf("organisation structure", "functional", "divisional", "matrix", "span of control", "headcount planning", "hr audit", "ethics"),
      summaryText = "Organisation structures: Functional, Divisional, Matrix, Flat vs Tall. Span of control commonly 5–10; grades run Trainee to CXO. Workforce & headcount planning (workload, required headcount with attrition buffer, manpower budget, vacancy tracking). HR ethics (confidentiality, fairness, no conflicts) and HR audit (compliance, function, strategic audits).",
    ),
    PageIndexEntry(
      pageNumber = 5,
      sectionNumber = 2,
      sectionTitle = "Talent Acquisition & Recruitment",
      part = HandbookPart.A,
      keywords = listOf("talent acquisition", "recruitment funnel", "400", "120", "40", "10", "8", "bgv", "onboarding", "orientation"),
      summaryText = "Section 02 Talent Acquisition & Recruitment: TA (proactive, strategic) vs Recruitment (reactive vacancy filling). Typical recruitment funnel: Applications 400 -> Screened 120 (30%) -> Interviewed 40 (33%) -> Offers 10 (25%) -> Joined 8 (80% acceptance). Internal hiring vs External sourcing. 6-step selection flow including BGV, offer, appointment letter. Onboarding (30–90 days) vs Orientation (day 1).",
    ),
    PageIndexEntry(
      pageNumber = 6,
      sectionNumber = 2,
      sectionTitle = "Talent Acquisition & Recruitment",
      part = HandbookPart.A,
      keywords = listOf("appointment letter", "star", "structured interview", "evp", "employer branding", "employee lifecycle", "joining", "probation"),
      summaryText = "Labour Codes require a written appointment letter with wage, designation and terms of service. Interview types: Structured, Unstructured, Behavioural (STAR), Situational, Panel/group, Telephonic/video; weighted scorecard. EVP and employer branding. Section 03 Employee Lifecycle starts: 7-stage journey from Offer & letter, Joining forms, Probation, Confirmed, Increment/promotion, Resign & notice, F&F and relieving.",
    ),
    PageIndexEntry(
      pageNumber = 7,
      sectionNumber = 3,
      sectionTitle = "Employee Lifecycle & Types of Employment",
      part = HandbookPart.A,
      keywords = listOf("permanent", "probationer", "trainee", "intern", "consultant", "gig", "uan", "form 11", "form 124", "confirmation"),
      summaryText = "Types of employment: Permanent/regular, Probationer (3–6 months), Trainee, Intern (fixed stipend, no PF/ESI), Consultant/freelancer (TDS, no PF), Casual/seasonal, Part-time, Gig/platform worker (Code on Social Security). Joining formalities checklist: Offer/appointment letter, PAN/Aadhaar/BGV, Bank, UAN, EPF Form 11, e-nomination, ESIC IP number, Tax declaration Form 124 (formerly Form 12BB), signed POSH/NDA/code of conduct.",
    ),
    PageIndexEntry(
      pageNumber = 8,
      sectionNumber = 3,
      sectionTitle = "Employee Lifecycle & Types of Employment",
      part = HandbookPart.A,
      keywords = listOf("casual leave", "sick leave", "earned leave", "maternity leave", "26 weeks", "leave encashment", "25 lakh", "osh code", "overtime", "lop"),
      summaryText = "Leave management: CL (7–12 days), SL (7–12 days), EL/PL (1 day per 20 days worked under OSH Code), Maternity leave 26 weeks paid for first two children (12 weeks from third; creche for 50+), Paternity, Comp-off, LWP/LOP. Leave encashment = (Basic+DA)/30 x unused EL; tax-exempt up to ₹25 lakh on retirement/resignation. OSH Code hours: 8 hrs/day, 48 hrs/week, overtime at 2x normal rate. LOP divisors on ₹30,000: 30-day ₹1,000.00, 31-day ₹967.74, 26-day ₹1,153.85.",
    ),
    PageIndexEntry(
      pageNumber = 9,
      sectionNumber = 4,
      sectionTitle = "Compensation, Benefits & Payroll",
      part = HandbookPart.B,
      keywords = listOf("exit checklist", "2 working days", "relieving letter", "experience letter", "ctc", "gross salary", "net salary", "overtime rate"),
      summaryText = "Exit types & checklist: Resignation, Retirement (58/60), Misconduct, Redundancy, Absconding, Fixed-term end (gratuity if >= 1 year), Death/disablement. F&F settlement paid within 2 working days of last day; relieving & experience letters. Section 04 Compensation, Benefits & Payroll: Direct vs Indirect compensation, Allowances, Deductions. Payroll formulas: Gross, Net, CTC, Earned salary, Overtime = Monthly pay / 30 / 8 (paid at 2x).",
    ),
    PageIndexEntry(
      pageNumber = 10,
      sectionNumber = 4,
      sectionTitle = "Compensation, Benefits & Payroll",
      part = HandbookPart.B,
      keywords = listOf("on-roll", "off-roll", "apprentice", "fixed-term", "ftc", "c2h", "compa-ratio", "50% rule", "nps 14%", "payroll cycle"),
      summaryText = "Worker types: On-roll, Off-roll (principal employer liable on contractor default), Apprentice (Apprentices Act 1961, stipend + NATS/NAPS DBT), Fixed-term (FTC, gratuity after 1 year), Contract-to-hire (C2H). Salary design: Basic 40–50% of CTC, wages >= 50% of total under Code; compa-ratio = salary/midpoint; Hay/point-factor evaluation. Benefits: group medical, employer NPS up to 14% Basic+DA tax-free in new regime, ESOP. 7-step monthly payroll cycle (25th cut-off, 7th pay & TDS, 15th PF/ESI).",
    ),
    PageIndexEntry(
      pageNumber = 11,
      sectionNumber = 5,
      sectionTitle = "Income Tax on Salary",
      part = HandbookPart.B,
      keywords = listOf("off-roll sample", "31,011.20", "apprentice sample", "16,776.70", "income-tax act 2025", "section 392", "form 130", "form 124", "form 138", "section 157"),
      summaryText = "Payroll sheet snapshots: Off-roll sample Std gross ₹17,396 -> earned ₹22,615 -> net ₹19,062 -> CTC ₹26,000 -> invoice ₹31,011.20 (CTC + 4% fee + 18% GST - ₹896 canteen). Apprentice sample ₹13,534 + OT ₹1,433.50 - DBT ₹1,500 + insurance/fee/GST = ₹16,776.70. PF ceiling ₹25,000; ESI <= ₹21,000 on Code wages. Section 05 Income Tax on Salary: Income-tax Act 2025 from 1 Apr 2026: Section 392 TDS, Form 130 annual certificate, Form 124 declaration, Form 138 quarterly return, Section 157 rebate.",
    ),
    PageIndexEntry(
      pageNumber = 12,
      sectionNumber = 5,
      sectionTitle = "Income Tax on Salary",
      part = HandbookPart.B,
      keywords = listOf("new regime", "old regime", "75,000", "12 lakh", "12.75 lakh", "4% cess", "hra exemption", "form 130", "form 138"),
      summaryText = "2026-27 Tax Regimes: New regime (default) slabs up to ₹4L nil, 4–8L 5%, 8–12L 10%, 12–16L 15%, 16–20L 20%, 20–24L 25%, >24L 30%; ₹75,000 standard deduction; nil tax up to ₹12L taxable (~₹12.75L salary); 4% cess. Old regime: ₹50,000 std deduction, 80C/80D/HRA. Worked examples: ₹10L salary -> nil tax; ₹18L salary -> ₹1,50,800 annual tax (₹12,567/mo TDS). HRA exemption formula. Annual TDS cycle: Form 124, deposit by 7th, Form 138 quarterly, Form 130 by 15 June.",
    ),
    PageIndexEntry(
      pageNumber = 13,
      sectionNumber = 6,
      sectionTitle = "Statutory Compliance: PF, ESI, EDLI, Gratuity, Bonus",
      part = HandbookPart.C,
      keywords = listOf("pf", "epf", "eps", "esic", "edli", "gratuity", "bonus", "25,000", "21,000", "17 sep 2026", "125", "20 lakh"),
      summaryText = "Section 06 Statutory Compliance (Nov 2026): PF/EPF employee 12%, employer 12% (EPS 8.33% + EPF 3.67%) + 0.5% admin on wages up to ₹25,000 from 17 Sep 2026 (20+ staff). ESIC employee 0.75%, employer 3.25% up to ₹21,000 (₹25,000 for PwD; employee share nil if daily wage <= ₹176). EDLI 0.5% max ₹125/mo, benefit ₹2.5L–₹7L. Gratuity 15/26 x last wages x years (5 yrs; 1 yr FTC; tax-free up to ₹20L). Bonus 8.33%–20% up to ₹21,000 wages.",
    ),
    PageIndexEntry(
      pageNumber = 14,
      sectionNumber = 6,
      sectionTitle = "Statutory Compliance: PF, ESI, EDLI, Gratuity, Bonus",
      part = HandbookPart.C,
      keywords = listOf("gratuity example", "1,38,462", "sep 2026", "minimum wages", "floor wage", "equal remuneration", "professional tax", "maharashtra", "gujarat", "lwf"),
      summaryText = "Worked gratuity: ₹30,000 x 15/26 x 8 yrs = ₹1,38,462; Bonus on ₹10,000 at 8.33% = ₹9,996/yr. Sep 2026 split-month PF transition (1–16 Sep vs 17–30 Sep in one ECR). Code on Wages: national floor wage, state minimum wage, equal remuneration, deductions <= 50% of wages. Professional tax 2026-27: Gujarat ₹2,400/yr (>₹12k), Maharashtra men ₹2,500/yr, Maharashtra women nil <= ₹25k, UP nil. LWF state-specific.",
    ),
    PageIndexEntry(
      pageNumber = 15,
      sectionNumber = 7,
      sectionTitle = "Labour Codes & Other Key Laws",
      part = HandbookPart.C,
      keywords = listOf("four labour codes", "29 laws", "21 nov 2025", "8-9 may 2026", "code on wages", "industrial relations code", "social security code", "osh code", "50% wage rule", "posh", "icc"),
      summaryText = "Section 07 Labour Codes & Other Key Laws: 29 central laws merged into 4 Labour Codes in force since 21 November 2025; final central rules notified 8–9 May 2026. 1. Code on Wages 2019 (50% single wage definition), 2. Industrial Relations Code 2020 (retrenchment 15 days/yr, 20+ grievance committee), 3. Code on Social Security 2020 (PF, ESI, gratuity 1 yr FTC, gig/platform workers), 4. OSH Code 2020 (8h/48h, 180 days annual leave). POSH Act 2013: ICC mandatory 10+ staff, 3-month complaint window, ₹50,000 fine.",
    ),
    PageIndexEntry(
      pageNumber = 16,
      sectionNumber = 7,
      sectionTitle = "Labour Codes & Other Key Laws",
      part = HandbookPart.C,
      keywords = listOf("lwf", "apprentices act", "shops and establishments", "osh code", "dpdp act 2023", "13 may 2027", "250 crore", "due dates", "7th", "15th", "25th"),
      summaryText = "LWF, Apprentices Act 1961, Shops & Establishments Acts. OSH Code duties (safety committee, accident reporting, canteen/creche 50+, free annual health check). DPDP Act 2023 & Rules (Nov 2025): employer is data fiduciary, employee is data principal; core duties start 13 May 2027; penalties up to ₹250 crore. Section 08 Statutory Forms, Registers, Returns & Due Dates starts: monthly rhythm 1st–7th salary, 7th TDS, 15th PF ECR & ESIC, ~25th cut-off, month-end PT.",
    ),
    PageIndexEntry(
      pageNumber = 17,
      sectionNumber = 8,
      sectionTitle = "Statutory Forms, Registers, Returns & Due Dates",
      part = HandbookPart.C,
      keywords = listOf("compliance calendar", "form 138", "form 130", "form 124", "form 11", "form 19", "form 10c", "ecr", "registers", "one registration"),
      summaryText = "Compliance calendar: Salary by 7th, TDS deposit 7th, PF ECR & ESIC 15th, Form 138 quarterly (31 Jul, 31 Oct, 31 Jan, 31 May), Form 130 annual by 15 June, Statutory bonus within 8 months (30 Nov), Gratuity within 30 days. Key forms: PF (Form 11, ECR, Form 19, Form 10C, Form 13), ESIC (IP number), Tax (Form 124, Form 130, Form 138). 7 mandatory registers (muster roll, wage, overtime, leave, deductions, accident, contractor). One registration, one licence, one return.",
    ),
    PageIndexEntry(
      pageNumber = 18,
      sectionNumber = 9,
      sectionTitle = "Contract Labour, Staffing Model & Apprenticeship",
      part = HandbookPart.C,
      keywords = listOf("contract labour", "staffing partner", "principal employer", "50 or more", "cost-plus", "31,011.20", "fixed fee", "osh code"),
      summaryText = "Section 09 Contract Labour, Staffing Model & Apprenticeship: Principal employer (client) vs Contractor (staffing partner, licence required for 50+ contract workers under OSH Code). Principal employer liable if contractor defaults on wages/PF/ESI. OSH Code restricts contract labour in core activities. Billing models: Cost-plus (CTC ₹26,000 + 4% fee ₹1,040 + 18% GST ₹4,867.20 - ₹896 canteen = ₹31,011.20), Fixed fee per head (apprentices), Per-day/hour, Lump sum.",
    ),
    PageIndexEntry(
      pageNumber = 19,
      sectionNumber = 9,
      sectionTitle = "Contract Labour, Staffing Model & Apprenticeship",
      part = HandbookPart.C,
      keywords = listOf("apprenticeship", "naps", "nats", "dbt", "1,500", "worked examples", "40,000", "37,400", "2,400"),
      summaryText = "Apprenticeship scheme (Apprentices Act 1961): trainee not employee, 6 months–3 years, 2.5%–15% quota, stipend (no PF/ESI/gratuity). NAPS (MSDE, 25% of stipend capped at ₹1,500/mo DBT) vs NATS (Ministry of Education, ~50% with cap). Section 10 Worked Examples starts: A. On-roll monthly salary slip (Gujarat): Gross ₹40,000 (Basic ₹20,000, HRA ₹10,000, Special ₹10,000); deductions PF ₹2,400 + PT ₹200 + TDS ₹0 = ₹2,600; Net pay ₹37,400.",
    ),
    PageIndexEntry(
      pageNumber = 20,
      sectionNumber = 10,
      sectionTitle = "Worked Examples",
      part = HandbookPart.C,
      keywords = listOf("ctc 43,562", "leave encashment", "8,000", "overtime", "1,666.67", "full and final", "60,765", "69,231", "2 working days"),
      summaryText = "Worked Examples continued: Employer monthly CTC ₹43,562 (Gross ₹40,000 + EPS ₹1,666 + EPF ₹734 + Admin/EDLI ₹200 + Gratuity 4.81% ₹962). B. Leave encashment: Basic ₹20,000, 12 EL days -> ₹666.67/day x 12 = ₹8,000. C. Overtime: ₹20,000 / 30 / 8 = ₹83.33/hr x 2 = ₹166.67 x 10 hrs = ₹1,666.67. D. Full & Final settlement (20 Nov 2026, 6 yrs): Pending ₹26,667 + Leave ₹6,667 + Gratuity ₹69,231 - Notice ₹40,000 - PF ₹1,600 - PT ₹200 = Net F&F ₹60,765 (paid within 2 working days).",
    ),
    PageIndexEntry(
      pageNumber = 21,
      sectionNumber = 11,
      sectionTitle = "Performance Management",
      part = HandbookPart.D,
      keywords = listOf("performance management", "smart", "relevant", "mbo", "360", "okr", "9-box grid", "kra", "ksa", "kpi"),
      summaryText = "Section 11 Performance Management: SMART goals (Specific, Measurable, Achievable, Relevant, Time-bound — corrected to Relevant). Appraisal methods: Graphic rating scale, MBO, 360° feedback, OKR (quarterly), 9-Box grid (Performance vs Potential: Star, High Performer, Future Star, Core Player, Rough Diamond, Inconsistent Player, Risk, Effective, Trusted Professional). KRA, KSA and KPI (e.g. Time-to-fill <= 30 days, offer acceptance >= 85%).",
    ),
    PageIndexEntry(
      pageNumber = 22,
      sectionNumber = 11,
      sectionTitle = "Performance Management",
      part = HandbookPart.D,
      keywords = listOf("coaching", "pip", "talent management", "succession planning", "career path", "dual ladder", "employee engagement", "enps"),
      summaryText = "Performance coaching (future-oriented) vs appraisal, financial/non-financial rewards, PIP. Talent management cycle (plan, attract, develop, deploy, retain) & 4-step succession planning (ready now, 1–2 yrs, 3+ yrs). Career paths: Vertical, Lateral, Dual ladder. Section 12 Employee Engagement starts: Recognition, Wellness, L&D, Team building, Communication, Flexibility; eNPS, pulse surveys.",
    ),
    PageIndexEntry(
      pageNumber = 23,
      sectionNumber = 12,
      sectionTitle = "Employee Engagement",
      part = HandbookPart.D,
      keywords = listOf("survey cycle", "maslow", "herzberg", "stay interview", "exit interview", "enps", "dei", "diversity", "equity", "inclusion", "wellbeing"),
      summaryText = "5-step Engagement Survey Cycle (Survey -> Analyse -> Plan -> Act -> Follow up every 6–12 months). Job satisfaction vs Motivation vs Engagement (3 levels: engaged, not engaged, actively disengaged). Maslow's hierarchy & Herzberg's two-factor theory (hygiene vs motivators). Stay vs Exit interviews; eNPS = % Promoters (9–10) - % Detractors (0–6). DEI & Belonging; 4 sides of wellbeing (physical, mental, financial, social) & women's safety / PwD ESIC ₹25,000.",
    ),
    PageIndexEntry(
      pageNumber = 24,
      sectionNumber = 13,
      sectionTitle = "Training & Development (L&D)",
      part = HandbookPart.D,
      keywords = listOf("training", "development", "ojt", "70-20-10", "lms", "tna", "kirkpatrick", "coaching", "mentoring", "idp"),
      summaryText = "Section 13 Training & Development (L&D): Short-term Training vs long-term Development. Methods: OJT, 70-20-10 rule (70% Experience, 20% Social, 10% Formal), LMS. 5-step training cycle: Analyse needs (TNA), Design, Deliver, Evaluate (Kirkpatrick's 4 levels: Reaction, Learning, Behaviour, Results), Apply & follow up. Development tools: Coaching, Mentoring, Job rotation, IDP, Succession planning.",
    ),
    PageIndexEntry(
      pageNumber = 25,
      sectionNumber = 14,
      sectionTitle = "Industrial Relations & Conflict Management",
      part = HandbookPart.D,
      keywords = listOf("training roi", "industrial relations", "conflict", "accommodating", "collaborating", "dispute resolution ladder", "grievance", "arbitration", "adjudication"),
      summaryText = "Training ROI (%) = (Benefits - Cost) / Cost x 100. Section 14 Industrial Relations & Conflict Management: 5 conflict-handling styles (Avoiding, Competing, Accommodating, Compromising, Collaborating). 4-step Dispute Resolution Ladder: 1. Grievance handling (GRC for 20+ workers), 2. Mediation/Conciliation, 3. Arbitration (binding), 4. Adjudication (Industrial Tribunal). Collective bargaining & conflict management.",
    ),
    PageIndexEntry(
      pageNumber = 26,
      sectionNumber = 14,
      sectionTitle = "Industrial Relations & Conflict Management",
      part = HandbookPart.D,
      keywords = listOf("natural justice", "charge sheet", "domestic enquiry", "standing orders", "300 workers", "retrenchment", "lay-off", "closure", "whistleblower"),
      summaryText = "Parties in IR (unions, management, government, works committees). Discipline & natural justice 5-step path: Verbal warning -> Written warning -> Show-cause notice -> Charge sheet & domestic enquiry -> Decision. Industrial Relations Code terms: Standing orders (300+ workers), Strike/lockout prior notice, Lay-off, Retrenchment (15 days' avg pay/yr + 15 days re-skilling fund), Closure (permission >300 workers). 9 core HR policies & code of conduct.",
    ),
    PageIndexEntry(
      pageNumber = 27,
      sectionNumber = 15,
      sectionTitle = "Glossary, Review Notes & Sources",
      part = HandbookPart.E,
      keywords = listOf("glossary", "blue collar", "gray collar", "white collar", "fte", "ftc", "pte", "c2h", "ecr", "hris", "ats"),
      summaryText = "Section 15 Glossary, Review Notes & Sources: Job classification spectrum (Blue collar, Gray collar, White collar). Employment terms: FTE, FTC, PTE, C2H, Remote/WFH, Hybrid, IC, SME. HR & payroll terms: CTC, LOP, Arrear, F&F, DBT, ECR, HRIS/HRMS, ATS, Attrition.",
    ),
    PageIndexEntry(
      pageNumber = 28,
      sectionNumber = 15,
      sectionTitle = "Glossary, Review Notes & Sources",
      part = HandbookPart.E,
      keywords = listOf("abbreviations", "review notes", "s.o. 5109(e)", "25,000", "form 130", "section 392", "relevant", "accommodating", "21 nov 2025", "epfo"),
      summaryText = "28 common HR abbreviations. Review notes & corrections: PF ceiling ₹25,000 from 17 Sep 2026 (S.O. 5109(E)); Employer PF 12% (EPF 3.67% + EPS 8.33%) + separate 0.5% admin + 0.5% EDLI (max ₹125); SMART uses Relevant; ESIC ₹21,000 (10/20 workers); FTC gratuity after 1 year; 5 conflict styles including Accommodating; Labour Codes in force since 21 Nov 2025 (central rules May 2026); Form 130 & Section 392 from 1 Apr 2026; NAPS DBT 25% capped at ₹1,500. Prepared 2 Nov 2026.",
    ),
    PageIndexEntry(
      pageNumber = 29,
      sectionNumber = 16,
      sectionTitle = "Revision Toolkit",
      part = HandbookPart.E,
      keywords = listOf("formula cheat sheet", "23 formulas", "interview questions", "pf", "esi", "gratuity", "ctc", "enps", "training roi"),
      summaryText = "Section 16 Revision Toolkit: 23-formula cheat sheet covering Gross, Net, CTC, Earned salary, Per-day rate, LOP, Overtime, PF employee/employer (₹25,000 ceiling), ESI (₹21,000), Gratuity, Bonus, Leave encashment, HRA exemption, Standard deduction (₹75k/₹50k), PT cap (₹2,500), Notice recovery, Off-roll invoice, Attrition %, Absenteeism %, Cost-per-hire, eNPS, Training ROI %. Common HR interview Q&A (1–7).",
    ),
    PageIndexEntry(
      pageNumber = 30,
      sectionNumber = 16,
      sectionTitle = "Revision Toolkit",
      part = HandbookPart.E,
      keywords = listOf("interview", "posh", "internal committee", "labour codes", "attrition", "metrics", "why should we hire you"),
      summaryText = "Common HR interview Q&A (8–12): Handling harassment complaints (Internal Committee, confidentiality, timelines), What changed with the Labour Codes (4 Codes replaced 29 laws, 50% wage rule, 1-year FTC gratuity, 2-day F&F), Reducing attrition (exit/stay interviews), Key HR metrics, and 'Why should we hire you?' sample answer.",
    ),
  )

  /**
   * Returns the [TocSection] covering 1-based [pageNumber] (1..30), or `null` for Page 1 (Roadmap).
   */
  fun sectionForPage(pageNumber: Int): TocSection? {
    if (pageNumber <= ROADMAP_PAGE) return null
    return sections.lastOrNull { it.startPage <= pageNumber }
  }

  /**
   * Returns the [TocSection] covering 0-based [pageIndex] (0..29), or `null` for Page 1 (index 0).
   */
  fun sectionForPageIndex(pageIndex: Int): TocSection? = sectionForPage(pageIndex + 1)

  /**
   * Short pill label for the floating reader badge, e.g. `"Roadmap"` or `"Sec 06"`.
   */
  fun sectionPillLabel(pageIndex: Int): String {
    val sec = sectionForPageIndex(pageIndex)
    return sec?.code ?: "Roadmap"
  }

  /**
   * Returns the [PageIndexEntry] for 1-based [pageNumber] (clamped to 1..30).
   */
  fun getPageEntry(pageNumber: Int): PageIndexEntry {
    val idx = (pageNumber - 1).coerceIn(0, pages.lastIndex)
    return pages[idx]
  }

  /**
   * Returns grounded text context for the active 0-based [pageIndex] to inject into AI prompts.
   */
  fun getPageContextForAi(pageIndex: Int): String {
    val entry = getPageEntry(pageIndex + 1)
    return "Page ${entry.pageNumber}/$TOTAL_PAGES (${entry.sectionTitle}, ${entry.part.code}): ${entry.summaryText}"
  }

  /**
   * Offline case-insensitive search across all 30 handbook pages (titles, keywords, summaries).
   */
  fun search(query: String): List<SearchHit> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return emptyList()

    val tokens = trimmed.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
    val normalizedFull = trimmed.lowercase()

    return pages.mapNotNull { entry ->
      val searchable = buildString {
        append(entry.sectionTitle)
        append(' ')
        append(entry.keywords.joinToString(" "))
        append(' ')
        append(entry.summaryText)
      }.lowercase()

      val fullMatch = searchable.contains(normalizedFull)
      val tokenHits = tokens.count { searchable.contains(it) }
      if (!fullMatch && tokenHits == 0) return@mapNotNull null

      val score = (if (fullMatch) 10 else 0) + tokenHits
      val snippet = buildSnippet(entry.summaryText, tokens, normalizedFull)
      SearchHit(
        pageNumber = entry.pageNumber,
        sectionNumber = entry.sectionNumber,
        sectionTitle = entry.sectionTitle,
        snippet = snippet,
        matchCount = score,
      )
    }.sortedWith(compareByDescending<SearchHit> { it.matchCount }.thenBy { it.pageNumber })
  }

  private fun buildSnippet(
    text: String,
    tokens: List<String>,
    fullQuery: String,
  ): String {
    val lower = text.lowercase()
    val hitIndex = lower.indexOf(fullQuery).takeIf { it >= 0 }
      ?: tokens.firstNotNullOfOrNull { t -> lower.indexOf(t).takeIf { it >= 0 } }
      ?: 0
    val start = (hitIndex - 45).coerceAtLeast(0)
    val end = (start + 150).coerceAtMost(text.length)
    val prefix = if (start > 0) "…" else ""
    val suffix = if (end < text.length) "…" else ""
    return "$prefix${text.substring(start, end).trim()}$suffix"
  }
}
