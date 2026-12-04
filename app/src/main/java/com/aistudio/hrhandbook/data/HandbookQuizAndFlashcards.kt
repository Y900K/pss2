package com.aistudio.hrhandbook.data

/**
 * Curated flip flashcard mapped to a specific section and page of the Nov 2026 Handbook.
 */
data class FlashcardItem(
  val id: String,
  val sectionNumber: Int,
  val sectionCode: String,
  val pageNumber: Int,
  val front: String,
  val back: String,
  val tag: String,
)

/**
 * Practice MCQ mapped to Sections 01–16, supporting timed -0.25 and 0-negative PSU exam modes.
 */
data class PracticeMcq(
  val id: String,
  val sectionNumber: Int,
  val sectionCode: String,
  val pageNumber: Int,
  val question: String,
  val options: List<String>,
  val correctIndex: Int,
  val explanation: String,
)

enum class NegativeMarkingMode(
  val label: String,
  val penaltyPerWrong: Double,
) {
  PSU_QUARTER("-0.25 Negative", 0.25),
  ZERO_NEGATIVE("0 Negative", 0.0),
}

data class QuizScoreSummary(
  val totalQuestions: Int,
  val attempted: Int,
  val correct: Int,
  val wrong: Int,
  val netScore: Double,
  val maxScore: Double,
  val accuracyPercent: Int,
)

/**
 * Nov–Dec 2026 current flip flashcards and timed practice MCQs mapped to Sections 01–16.
 * Contains ZERO outdated pre-Nov-2026 figures.
 */
object HandbookQuizAndFlashcards {

  val flashcards: List<FlashcardItem> = listOf(
    FlashcardItem(
      id = "fc_01",
      sectionNumber = 1,
      sectionCode = "Sec 01",
      pageNumber = 2,
      front = "What are the 9 stages of the employee life cycle?",
      back = "Attract -> Recruit -> Select -> Onboard -> Develop -> Perform -> Reward -> Retain -> Exit.",
      tag = "HRM Basics",
    ),
    FlashcardItem(
      id = "fc_02",
      sectionNumber = 2,
      sectionCode = "Sec 02",
      pageNumber = 5,
      front = "In the handbook's recruitment funnel (400 applications), how many join?",
      back = "8 join (400 -> 120 screened [30%] -> 40 interviewed [33%] -> 10 offers [25%] -> 8 joined [80% acceptance]).",
      tag = "Funnel",
    ),
    FlashcardItem(
      id = "fc_03",
      sectionNumber = 3,
      sectionCode = "Sec 03",
      pageNumber = 8,
      front = "What is Earned Leave accrual & tax-exempt encashment limit?",
      back = "1 day per 20 days worked under OSH Code; encashment on retirement/resignation is tax-exempt up to ₹25 lakh (private employees).",
      tag = "Leave & Exit",
    ),
    FlashcardItem(
      id = "fc_04",
      sectionNumber = 4,
      sectionCode = "Sec 04",
      pageNumber = 11,
      front = "How does the off-roll sample move from ₹26,000 CTC to ₹31,011.20 invoice?",
      back = "CTC ₹26,000 + 4% service fee (₹1,040) = ₹27,040 + 18% GST (₹4,867.20) - ₹896 canteen recovery = ₹31,011.20.",
      tag = "Off-roll",
    ),
    FlashcardItem(
      id = "fc_05",
      sectionNumber = 5,
      sectionCode = "Sec 05",
      pageNumber = 11,
      front = "Under the Income-tax Act 2025 (from 1 Apr 2026), what replaced Form 16, Form 24Q & Sec 192?",
      back = "Form 130 (annual TDS certificate), Form 138 (quarterly TDS return), Form 124 (declaration), Section 392 (TDS on salary), Section 157 (rebate).",
      tag = "Income Tax",
    ),
    FlashcardItem(
      id = "fc_06",
      sectionNumber = 6,
      sectionCode = "Sec 06",
      pageNumber = 13,
      front = "What are the Nov 2026 PF/EPS/EDLI and ESIC wage ceilings?",
      back = "PF/EPS/EDLI ceiling: ₹25,000 (effective 17 Sep 2026, S.O. 5109(E)). ESIC ceiling: ₹21,000 (₹25,000 for PwD). EDLI max employer charge: ₹125/mo.",
      tag = "PF & ESIC",
    ),
    FlashcardItem(
      id = "fc_07",
      sectionNumber = 7,
      sectionCode = "Sec 07",
      pageNumber = 15,
      front = "When did India's 4 Labour Codes take effect & what is the 50% wage rule?",
      back = "In force since 21 Nov 2025 (central rules 8–9 May 2026). If allowances exceed 50% of total pay, the excess is added back to wages for PF, gratuity & bonus.",
      tag = "Labour Codes",
    ),
    FlashcardItem(
      id = "fc_08",
      sectionNumber = 7,
      sectionCode = "Sec 07",
      pageNumber = 16,
      front = "When do core employer duties under DPDP Rules (Nov 2025) start?",
      back = "13 May 2027. Employer is Data Fiduciary; employee is Data Principal; security penalties reach ₹250 crore.",
      tag = "DPDP 2023",
    ),
    FlashcardItem(
      id = "fc_09",
      sectionNumber = 8,
      sectionCode = "Sec 08",
      pageNumber = 17,
      front = "List the monthly statutory due dates for Salary, TDS, PF ECR & ESIC.",
      back = "Salary & TDS deposit: by 7th of next month. PF ECR & ESIC: by 15th of next month. Form 130: by 15 June.",
      tag = "Due Dates",
    ),
    FlashcardItem(
      id = "fc_10",
      sectionNumber = 9,
      sectionCode = "Sec 09",
      pageNumber = 19,
      front = "What is the NAPS (PM-NAPS) government DBT share for apprentices?",
      back = "25% of stipend capped at ₹1,500/month paid directly via DBT (not billed to client; no PF/ESI on stipend).",
      tag = "NAPS / NATS",
    ),
    FlashcardItem(
      id = "fc_11",
      sectionNumber = 10,
      sectionCode = "Sec 10",
      pageNumber = 20,
      front = "In the Worked F&F Example (p. 20), what is Net F&F payable & timeline?",
      back = "₹60,765 (Pending ₹26,667 + Leave ₹6,667 + Gratuity ₹69,231 - Notice ₹40,000 - PF ₹1,600 - PT ₹200), paid within 2 working days.",
      tag = "F&F",
    ),
    FlashcardItem(
      id = "fc_12",
      sectionNumber = 11,
      sectionCode = "Sec 11",
      pageNumber = 21,
      front = "What does SMART stand for & what does the 9-Box Grid plot?",
      back = "Specific, Measurable, Achievable, Relevant, Time-bound. The 9-Box Grid plots Performance (x-axis) against Potential (y-axis).",
      tag = "Performance",
    ),
    FlashcardItem(
      id = "fc_13",
      sectionNumber = 12,
      sectionCode = "Sec 12",
      pageNumber = 23,
      front = "How is eNPS calculated?",
      back = "eNPS = % Promoters (score 9–10) minus % Detractors (score 0–6); Passives (7–8) are excluded.",
      tag = "Engagement",
    ),
    FlashcardItem(
      id = "fc_14",
      sectionNumber = 13,
      sectionCode = "Sec 13",
      pageNumber = 24,
      front = "What are the 70-20-10 learning model & Kirkpatrick's 4 levels?",
      back = "70% Experience (OJT), 20% Social (coaching/mentoring), 10% Formal (LMS/classroom). Kirkpatrick: Reaction, Learning, Behaviour, Results.",
      tag = "L&D",
    ),
    FlashcardItem(
      id = "fc_15",
      sectionNumber = 14,
      sectionCode = "Sec 14",
      pageNumber = 25,
      front = "Name the 5 conflict-handling styles and the 4-step dispute ladder.",
      back = "Styles: Avoiding, Competing, Accommodating, Compromising, Collaborating. Ladder: 1. Grievance (GRC 20+) -> 2. Mediation/Conciliation -> 3. Arbitration -> 4. Adjudication.",
      tag = "IR & Conflict",
    ),
    FlashcardItem(
      id = "fc_16",
      sectionNumber = 16,
      sectionCode = "Sec 16",
      pageNumber = 29,
      front = "What is the Gratuity formula & Fixed-Term Contract (FTC) eligibility?",
      back = "15 / 26 x last wages x completed years. FTC workers qualify after 1 year of service (5 years for permanent; no minimum on death/disablement).",
      tag = "Formulas",
    ),
  )

  val mcqs: List<PracticeMcq> = listOf(
    PracticeMcq(
      id = "mcq_01",
      sectionNumber = 6,
      sectionCode = "Sec 06",
      pageNumber = 13,
      question = "Effective 17 September 2026 (S.O. 5109(E)), what is the statutory PF/EPS/EDLI wage ceiling?",
      options = listOf("₹21,000", "₹25,000", "₹30,000", "₹18,000"),
      correctIndex = 1,
      explanation = "S.O. 5109(E) raised the PF/EPS/EDLI wage ceiling to ₹25,000 from 17 Sep 2026, while ESIC remains ₹21,000 (₹25,000 for PwD).",
    ),
    PracticeMcq(
      id = "mcq_02",
      sectionNumber = 5,
      sectionCode = "Sec 05",
      pageNumber = 11,
      question = "Under the Income-tax Act 2025 (effective 1 Apr 2026), which form is the annual salary TDS certificate?",
      options = listOf("Form 124", "Form 130", "Form 138", "Form 157"),
      correctIndex = 1,
      explanation = "From 1 Apr 2026 (FY 2026-27 onwards), Form 130 is the annual salary TDS certificate, Form 124 is the declaration, Form 138 is the quarterly return, and TDS on salary is Section 392.",
    ),
    PracticeMcq(
      id = "mcq_03",
      sectionNumber = 7,
      sectionCode = "Sec 07",
      pageNumber = 15,
      question = "When did India's four Labour Codes take effect across the country?",
      options = listOf("1 April 2026", "21 November 2025", "17 September 2026", "13 May 2027"),
      correctIndex = 1,
      explanation = "The four Labour Codes (merging 29 central laws) took effect on 21 November 2025, with final central rules notified on 8–9 May 2026.",
    ),
    PracticeMcq(
      id = "mcq_04",
      sectionNumber = 10,
      sectionCode = "Sec 10",
      pageNumber = 20,
      question = "Under the Labour Codes, within how many working days of an employee's last day must Full & Final (F&F) settlement be paid?",
      options = listOf("2 working days", "7 working days", "15 working days", "30 working days"),
      correctIndex = 0,
      explanation = "F&F settlement must be paid within 2 working days of the employee's last working day.",
    ),
    PracticeMcq(
      id = "mcq_05",
      sectionNumber = 7,
      sectionCode = "Sec 07",
      pageNumber = 15,
      question = "Under the Code on Wages 50% rule, what happens if allowances exceed 50% of total remuneration?",
      options = listOf(
        "The excess is tax-exempt",
        "The excess is added back to wages for PF, gratuity, bonus & leave encashment",
        "Only HRA is excluded up to 60%",
        "No impact on statutory calculations",
      ),
      correctIndex = 1,
      explanation = "If excluded allowances exceed 50% of total pay, the excess counts as 'wages' for PF, gratuity, bonus, and leave encashment.",
    ),
    PracticeMcq(
      id = "mcq_06",
      sectionNumber = 6,
      sectionCode = "Sec 06",
      pageNumber = 13,
      question = "What is the employer's PF + Admin + EDLI contribution split on eligible wages?",
      options = listOf(
        "EPS 8.33% + EPF 3.67% + Admin 0.5% + EDLI 0.5%",
        "EPS 3.67% + EPF 8.33% + Admin 1.0% + EDLI 0.5%",
        "EPS 8.33% + EPF 3.67% + Admin 1.0% (EDLI included)",
        "EPF 12% + EDLI 1.0%",
      ),
      correctIndex = 0,
      explanation = "Employer contributes 12% (split 8.33% EPS + 3.67% EPF) plus separate 0.5% Admin and 0.5% EDLI (max ₹125 at the ₹25,000 ceiling).",
    ),
    PracticeMcq(
      id = "mcq_07",
      sectionNumber = 14,
      sectionCode = "Sec 14",
      pageNumber = 25,
      question = "Which of the following is the 5th conflict-handling style in Thomas-Kilmann / Section 14?",
      options = listOf("Dominating", "Accommodating", "Delegating", "Escalating"),
      correctIndex = 1,
      explanation = "The five conflict-handling styles are Avoiding, Competing, Accommodating, Compromising, and Collaborating.",
    ),
    PracticeMcq(
      id = "mcq_08",
      sectionNumber = 11,
      sectionCode = "Sec 11",
      pageNumber = 21,
      question = "In the SMART goal framework, what does the letter 'R' stand for?",
      options = listOf("Reliable", "Relevant", "Repeatable", "Responsive"),
      correctIndex = 1,
      explanation = "SMART stands for Specific, Measurable, Achievable, Relevant, and Time-bound.",
    ),
    PracticeMcq(
      id = "mcq_09",
      sectionNumber = 9,
      sectionCode = "Sec 09",
      pageNumber = 19,
      question = "Under PM-NAPS, what is the maximum monthly DBT government share for an apprentice receiving ₹14,500 stipend?",
      options = listOf("₹3,625", "₹1,500", "₹2,500", "₹7,250"),
      correctIndex = 1,
      explanation = "Although 25% of ₹14,500 is ₹3,625, NAPS caps the government DBT share at ₹1,500 per month.",
    ),
    PracticeMcq(
      id = "mcq_10",
      sectionNumber = 5,
      sectionCode = "Sec 05",
      pageNumber = 12,
      question = "For FY 2026-27 under the New Tax Regime, what is the Standard Deduction and zero-tax rebate threshold (Sec 157)?",
      options = listOf(
        "₹50,000 std deduction; nil tax up to ₹7L taxable",
        "₹75,000 std deduction; nil tax up to ₹12L taxable (~₹12.75L salary)",
        "₹75,000 std deduction; nil tax up to ₹10L taxable",
        "₹1,00,000 std deduction; nil tax up to ₹15L taxable",
      ),
      correctIndex = 1,
      explanation = "New regime provides ₹75,000 standard deduction and Section 157 rebate making tax nil up to ₹12 lakh taxable income (~₹12.75 lakh salary).",
    ),
    PracticeMcq(
      id = "mcq_11",
      sectionNumber = 7,
      sectionCode = "Sec 07",
      pageNumber = 16,
      question = "When do core employer compliance duties under the DPDP Rules (notified Nov 2025) take effect?",
      options = listOf("1 April 2026", "21 November 2025", "13 May 2027", "1 January 2027"),
      correctIndex = 2,
      explanation = "DPDP Rules were notified in Nov 2025; core employer duties on personal data start on 13 May 2027 (penalties up to ₹250 crore).",
    ),
    PracticeMcq(
      id = "mcq_12",
      sectionNumber = 14,
      sectionCode = "Sec 14",
      pageNumber = 26,
      question = "Under the Industrial Relations Code 2020, what is the worker threshold for mandatory Standing Orders and Government Closure permission?",
      options = listOf("100 workers", "200 workers", "300 workers", "500 workers"),
      correctIndex = 2,
      explanation = "The Industrial Relations Code sets the threshold at 300 or more workers for Standing Orders and government permission for closure.",
    ),
    PracticeMcq(
      id = "mcq_13",
      sectionNumber = 3,
      sectionCode = "Sec 03",
      pageNumber = 8,
      question = "Under the OSH Code, how is Earned Leave accrued and what is the overtime pay multiplier?",
      options = listOf(
        "1 day per 15 days worked; 1.5x normal rate",
        "1 day per 20 days worked; 2x normal rate",
        "1 day per 30 days worked; 2x normal rate",
        "2 days per month; 1.5x normal rate",
      ),
      correctIndex = 1,
      explanation = "OSH Code grants 1 day of Earned Leave per 20 days worked (after 180 days) and mandates overtime at twice (2x) the normal rate.",
    ),
    PracticeMcq(
      id = "mcq_14",
      sectionNumber = 10,
      sectionCode = "Sec 10",
      pageNumber = 20,
      question = "After how many completed years of service does a Fixed-Term Contract (FTC) employee qualify for Gratuity?",
      options = listOf("1 year", "3 years", "5 years", "No gratuity for FTC"),
      correctIndex = 0,
      explanation = "Under the Code on Social Security, fixed-term employees qualify for pro-rata gratuity after 1 year of service.",
    ),
    PracticeMcq(
      id = "mcq_15",
      sectionNumber = 12,
      sectionCode = "Sec 12",
      pageNumber = 23,
      question = "In Herzberg's Two-Factor Theory, which of the following is a 'Hygiene' factor rather than a 'Motivator'?",
      options = listOf("Recognition", "Career growth", "Pay & working conditions", "Responsibility"),
      correctIndex = 2,
      explanation = "Hygiene factors (pay, working conditions, company policy) prevent dissatisfaction, whereas motivators (recognition, growth) drive engagement.",
    ),
    PracticeMcq(
      id = "mcq_16",
      sectionNumber = 13,
      sectionCode = "Sec 13",
      pageNumber = 24,
      question = "In Kirkpatrick's 4-level training evaluation model, what is Level 3?",
      options = listOf("Reaction", "Learning", "Behaviour", "Results"),
      correctIndex = 2,
      explanation = "Kirkpatrick's 4 levels in order are: 1. Reaction, 2. Learning, 3. Behaviour (on-the-job transfer), 4. Results.",
    ),
  )

  fun flashcardsForSection(sectionNumber: Int?): List<FlashcardItem> {
    return if (sectionNumber == null) flashcards else flashcards.filter { it.sectionNumber == sectionNumber }
  }

  fun mcqsForSection(sectionNumber: Int?): List<PracticeMcq> {
    return if (sectionNumber == null) mcqs else mcqs.filter { it.sectionNumber == sectionNumber }
  }

  fun scoreQuiz(
    questions: List<PracticeMcq>,
    selectedAnswers: Map<String, Int>,
    mode: NegativeMarkingMode,
  ): QuizScoreSummary {
    var attempted = 0
    var correct = 0
    var wrong = 0
    for (q in questions) {
      val chosen = selectedAnswers[q.id] ?: continue
      attempted++
      if (chosen == q.correctIndex) {
        correct++
      } else {
        wrong++
      }
    }
    val net = correct.toDouble() - (wrong.toDouble() * mode.penaltyPerWrong)
    val accuracy = if (attempted == 0) 0 else ((correct * 100.0) / attempted).toInt()
    return QuizScoreSummary(
      totalQuestions = questions.size,
      attempted = attempted,
      correct = correct,
      wrong = wrong,
      netScore = net,
      maxScore = questions.size.toDouble(),
      accuracyPercent = accuracy,
    )
  }
}
