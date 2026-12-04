package com.aistudio.hrhandbook.data

data class PastPaperSectionStats(
  val sectionName: String,
  val totalQs: Int,
  val attempted: Int,
  val correct: Int,
  val wrong: Int,
  val skipped: Int,
  val negativeLoss: Float,
  val netScore: Float,
)

data class PastPaperReviewItem(
  val qNumber: Int,
  val section: String,
  val question: String,
  val options: List<String>,
  val correctIndex: Int,
  val userChosenIndex: Int?, // null = skipped
  val explanation: String,
  val examRelevance: String, // "CONCOR & BHEL", "BHEL & CWC", etc.
)

/**
 * Curated Past Exam Answer-Key Analysis & Mistake Recovery Bank (Nov 2026 CBT, 100 Qs, -0.25 Neg)
 * built for dual CONCOR MT (P&A) & BHEL ET/ST (HR) mastery.
 */
object ConcorPastPaperCatalog {

  const val EXAM_TITLE = "CONCOR MT (P&A) Past Paper — 100 Qs (-0.25 Neg)"
  const val TOTAL_QUESTIONS = 100
  const val TOTAL_ATTEMPTED = 83
  const val TOTAL_CORRECT = 56
  const val TOTAL_WRONG = 27
  const val TOTAL_SKIPPED = 17
  const val TOTAL_NEGATIVE_LOSS = 6.75f
  const val NET_SCORE = 49.25f

  val sectionStats: List<PastPaperSectionStats> = listOf(
    PastPaperSectionStats("Professional Knowledge", 50, 48, 31, 17, 2, 4.25f, 26.75f),
    PastPaperSectionStats("General Knowledge", 15, 12, 8, 4, 3, 1.00f, 7.00f),
    PastPaperSectionStats("Quantitative Aptitude", 15, 6, 4, 2, 9, 0.50f, 3.50f),
    PastPaperSectionStats("English Language", 10, 10, 8, 2, 0, 0.50f, 7.50f),
    PastPaperSectionStats("Reasoning", 10, 7, 5, 2, 3, 0.50f, 4.50f),
  )

  val keyImprovementTips: List<String> = listOf(
    "Statutory & HR Traps (-3.00 recoverable): Payment of Wages Sec 5(2) / Code on Wages mandates 2 working days on exit (Q40); Span of Control counts direct reports = 6 (Q44); Paying new hires more than seniors violates Internal Equity (Q30).",
    "OD & Group Dynamics (High BHEL 120Q overlap): Master Peter Senge's Personal Mastery (Q7), Group Maintenance Roles (Q8), Schein's Process Consultation (Q9), Groupthink (Q13), Open Systems I-T-O (Q26), and Diagnosis before Intervention (Q27).",
    "Quant Speed (9 skipped in Q66-80): Practice 2-min SI/CI, Profit-Discount & Mensuration drills to turn skipped Quant items into +5 to +7 net marks.",
    "Careful Stem Reading: Check 'opposite' vs 'synonym' (Q83 Boring vs Engaging) and double-check Reasoning series alternating differences (Q91, Q98).",
  )

  val mistakeRecoveryItems: List<PastPaperReviewItem> = listOf(
    PastPaperReviewItem(
      qNumber = 5,
      section = "Professional Knowledge",
      question = "A retail firm faces declining sales as customers shift online and rivals launch faster digital services, prompting distribution redesign. Which force for change?",
      options = listOf(
        "Changing internal departmental responsibilities",
        "Changing managerial attitudes and reporting",
        "Changing customer preferences and competitive pressure in external environment",
        "Changing employee informal relationships",
      ),
      correctIndex = 2,
      userChosenIndex = 0,
      explanation = "Customer shifts and competitor innovation are external environmental forces driving planned organisational change.",
      examRelevance = "CONCOR & BHEL",
    ),
    PastPaperReviewItem(
      qNumber = 7,
      section = "Professional Knowledge",
      question = "To foster Peter Senge's 'Personal Mastery' among logistics managers, which practice should be prioritized?",
      options = listOf(
        "Short-term technical skills training only",
        "Rigid operational protocols",
        "Top-down compliance metrics",
        "Encouraging managers to continually clarify and deepen their personal vision",
      ),
      correctIndex = 3,
      userChosenIndex = 0,
      explanation = "In Senge's Learning Organization (The Fifth Discipline), Personal Mastery means continually clarifying personal vision, focusing energy, and seeing reality objectively.",
      examRelevance = "CONCOR & BHEL",
    ),
    PastPaperReviewItem(
      qNumber = 8,
      section = "Professional Knowledge",
      question = "In group dynamics, what is the function of 'maintenance roles' in a planning group?",
      options = listOf(
        "Evaluating technical feasibility",
        "Directing group toward operational tasks",
        "Establishing formal authority",
        "Keeping the group unified and managing interpersonal relationships",
      ),
      correctIndex = 3,
      userChosenIndex = 1,
      explanation = "Benne & Sheats distinguish Task Roles (getting work done) from Maintenance Roles (harmonizing, encouraging, keeping the group unified).",
      examRelevance = "CONCOR & BHEL",
    ),
    PastPaperReviewItem(
      qNumber = 9,
      section = "Professional Knowledge",
      question = "Using Edgar Schein's 'Process Consultation' for regional managers missing targets, what is the consultant's next step?",
      options = listOf(
        "Benchmark data and set new quotas",
        "Work with managers to help them diagnose their own performance barriers",
        "Deliver standardized sales training",
        "Implement a commission structure",
      ),
      correctIndex = 1,
      userChosenIndex = 0,
      explanation = "Process Consultation helps clients perceive, understand, and diagnose their own process issues rather than imposing top-down solutions.",
      examRelevance = "CONCOR & BHEL",
    ),
    PastPaperReviewItem(
      qNumber = 13,
      section = "Professional Knowledge",
      question = "A highly cohesive project team consistently rejects external suggestions despite evidence of operational deficiencies. Which phenomenon?",
      options = listOf("Social facilitation", "Groupthink", "Role ambiguity", "Social loafing"),
      correctIndex = 1,
      userChosenIndex = 2,
      explanation = "Irving Janis's Groupthink occurs when high cohesiveness suppresses dissent and critical external reality-testing.",
      examRelevance = "CONCOR & BHEL",
    ),
    PastPaperReviewItem(
      qNumber = 21,
      section = "Professional Knowledge",
      question = "A multinational sends experienced home-country managers to overseas subsidiaries to maintain HQ control. Which staffing orientation?",
      options = listOf("Geocentric", "Ethnocentric", "Regiocentric", "Polycentric"),
      correctIndex = 1,
      userChosenIndex = null,
      explanation = "Perlmutter's EPRG framework: Ethnocentric fills key subsidiary roles with parent-country nationals.",
      examRelevance = "CONCOR & BHEL",
    ),
    PastPaperReviewItem(
      qNumber = 25,
      section = "Professional Knowledge",
      question = "'Participants must safely operate reach stackers within 3 minutes under supervision.' Which Training Design element?",
      options = listOf(
        "Allocation of training budget",
        "Evaluation of training transfer",
        "Selection of instructional media",
        "Formulation of learning objectives",
      ),
      correctIndex = 3,
      userChosenIndex = 1,
      explanation = "Observable performance, condition ('under supervision'), and criterion ('within 3 minutes') define a Mager-style Learning Objective.",
      examRelevance = "CONCOR & BHEL",
    ),
    PastPaperReviewItem(
      qNumber = 26,
      section = "Professional Knowledge",
      question = "Correct sequence of the three basic stages of an open systems diagnostic model?",
      options = listOf(
        "Strategy, structure, performance",
        "Diagnosis, intervention, feedback",
        "Planning, implementation, review",
        "Inputs, transformations, outputs",
      ),
      correctIndex = 3,
      userChosenIndex = 1,
      explanation = "Open Systems theory (Katz & Kahn) models organisations as Inputs -> Transformations -> Outputs (+ feedback loop).",
      examRelevance = "CONCOR & BHEL",
    ),
    PastPaperReviewItem(
      qNumber = 27,
      section = "Professional Knowledge",
      question = "An OD consultant collects communication and dependency data before proposing an intervention. Which OD stage?",
      options = listOf(
        "Institutionalisation of intervention",
        "Diagnosis of organisational functioning before selecting an intervention",
        "Implementation before examining problems",
        "Post-intervention evaluation",
      ),
      correctIndex = 1,
      userChosenIndex = 2,
      explanation = "In Planned Change / Action Research, Diagnosis precedes Intervention selection.",
      examRelevance = "CONCOR & BHEL",
    ),
    PastPaperReviewItem(
      qNumber = 30,
      section = "Professional Knowledge",
      question = "Which scenario threatens INTERNAL EQUITY within a compensation structure?",
      options = listOf(
        "Paying less than regional competitors",
        "Varying pay by annual performance rating",
        "Higher peak-season overtime rates",
        "Paying new hires more than experienced existing staff in identical roles",
      ),
      correctIndex = 3,
      userChosenIndex = 0,
      explanation = "Paying new recruits more than tenured peers in the same role is Salary Compression, breaking Internal Equity (vs. competitor pay = External Equity).",
      examRelevance = "CONCOR & BHEL",
    ),
    PastPaperReviewItem(
      qNumber = 31,
      section = "Professional Knowledge",
      question = "Experts evaluate whether a selection test built from job analysis adequately represents job requirements. Which validity?",
      options = listOf("Predictive validity", "Content validity", "Concurrent validity", "Convergent validity"),
      correctIndex = 1,
      userChosenIndex = 0,
      explanation = "Content validity checks whether test items represent the full domain of job tasks identified in job analysis.",
      examRelevance = "CONCOR & BHEL",
    ),
    PastPaperReviewItem(
      qNumber = 40,
      section = "Professional Knowledge",
      question = "When an employee is terminated, within what period must earned wages ordinarily be paid (Sec 5(2) PoW / Code on Wages)?",
      options = listOf(
        "Before expiry of 10th day",
        "Within 7 calendar days",
        "Before expiry of the second working day from termination",
        "Within 24 hours",
      ),
      correctIndex = 2,
      userChosenIndex = 1,
      explanation = "Both legacy Sec 5(2) Payment of Wages Act and active Code on Wages 2019 mandate payout within 2 working days of termination/exit.",
      examRelevance = "CONCOR, BHEL & CWC",
    ),
    PastPaperReviewItem(
      qNumber = 44,
      section = "Professional Knowledge",
      question = "A regional manager directly supervises 6 terminal managers, each supervising operational staff. What is the regional manager's span of control?",
      options = listOf("Six terminal managers", "All terminal managers and staff", "Number of units", "All regional employees"),
      correctIndex = 0,
      userChosenIndex = 1,
      explanation = "Span of control counts ONLY direct reports (6 terminal managers), not indirect subordinates.",
      examRelevance = "CONCOR & BHEL",
    ),
    PastPaperReviewItem(
      qNumber = 50,
      section = "Professional Knowledge",
      question = "Machine part bought 1 Apr 2020 for ₹1,00,000, WDV 20% p.a., sold 1 Oct 2022 for ₹40,000. Loss on disposal?",
      options = listOf("₹20,800", "₹11,200", "₹24,000", "₹17,600"),
      correctIndex = 3,
      userChosenIndex = null,
      explanation = "1 Apr 2021 WDV = ₹80,000; 1 Apr 2022 WDV = ₹64,000; 6-mo dep to 1 Oct 2022 (10%) = ₹6,400 -> Book Value = ₹57,600. Loss = ₹57,600 - ₹40,000 = ₹17,600.",
      examRelevance = "CONCOR & CWC",
    ),
    PastPaperReviewItem(
      qNumber = 79,
      section = "Quantitative Aptitude",
      question = "In a 200 m race, A beats B by 20 m and B beats C by 30 m. If C gets a 100 m head start in a 600 m race against A, who wins?",
      options = listOf("A wins by 41 m", "C wins by 41 m", "C wins by 47 m", "A wins by 47 m"),
      correctIndex = 0,
      userChosenIndex = 1,
      explanation = "A:B = 200:180 (10:9), B:C = 200:170 (20:17) -> A:C = 200:153. Over 600m, A covers 600m while C covers 459m + 100m head start = 559m -> A wins by 41m.",
      examRelevance = "BHEL & CWC",
    ),
    PastPaperReviewItem(
      qNumber = 83,
      section = "English Language",
      question = "Choose the word MOST OPPOSITE to 'interesting': 'The lecture was so interesting that no one left the hall.'",
      options = listOf("Boring", "Engaging", "Intriguing", "Informative"),
      correctIndex = 0,
      userChosenIndex = 1,
      explanation = "Watch 'most opposite' (antonym)! 'Engaging' is a synonym; 'Boring' is the antonym.",
      examRelevance = "BHEL & CONCOR",
    ),
    PastPaperReviewItem(
      qNumber = 91,
      section = "Reasoning",
      question = "Complete the alternating series: 13, 17, 14, 37, 18, 77, 27, ?, ?",
      options = listOf("153; 43", "156; 41", "160; 41", "157; 43"),
      correctIndex = 3,
      userChosenIndex = 1,
      explanation = "Odd terms: 13 (+1) 14 (+4) 18 (+9) 27 (+16) = 43. Even terms: 17 (+20) 37 (+40) 77 (+80) = 157.",
      examRelevance = "BHEL & CONCOR",
    ),
    PastPaperReviewItem(
      qNumber = 98,
      section = "Reasoning",
      question = "CF 12 : JM 22 :: HK 15 : OR 28 :: DG 14 : ?",
      options = listOf("KN 26", "MN 32", "KM 28", "LN 32"),
      correctIndex = 0,
      userChosenIndex = 2,
      explanation = "Letters shift +7 (D+7=K, G+7=N); Number transforms as (n × 2) - 2 -> (14 × 2) - 2 = 26 -> KN 26.",
      examRelevance = "BHEL & CONCOR",
    ),
  )
}
