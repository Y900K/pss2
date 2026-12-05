package com.aistudio.hrhandbook.data

import com.aistudio.hrhandbook.ai.QuizTopic

data class NonHrStudyChapter(
  val id: String,
  val subject: String,
  val quizTopic: QuizTopic,
  val title: String,
  val examWeight: String,
  val conceptFoundation: String,
  val solvingMethod: String,
  val workedExample: String,
  val examTrap: String,
)

/**
 * Comprehensive, pre-written study guide for all non-HR PSU CBT sections
 * (Quantitative Math, Reasoning, GK/GS & PSUs, English) matching the depth of
 * the HR Handbook Roadmap with foundations, step-by-step solving methods,
 * worked examples, and BHEL/CWC/CONCOR exam traps.
 */
object NonHrStudyCatalog {

  val chapters: List<NonHrStudyChapter> = listOf(
    NonHrStudyChapter(
      id = "quant_pct",
      subject = "Quant / Math",
      quizTopic = QuizTopic.QUANT_MATH,
      title = "Percentages, Successive Change & Data Interpretation (DI)",
      examWeight = "BHEL/CWC/CONCOR High-Yield (6–12 Qs)",
      conceptFoundation = "Percentage means 'per 100'. Memorize fraction-to-% equivalents: 1/2 = 50%, 1/3 = 33.33%, 1/4 = 25%, 1/5 = 20%, 1/6 = 16.67%, 1/8 = 12.5%, 1/9 = 11.11%, 1/12 = 8.33%. Converting % to fractions turns 3-step multiplication into 1-step cancellation.",
      solvingMethod = "Step 1: For two successive changes a% and b%, Net % = a + b + (a×b)/100 (use negative sign for decrease). Step 2: If A is x% more than B, B is [x/(100+x)]×100% less than A. Step 3: In DI tables/charts, round denominators by 2–3% and compare options before full division.",
      workedExample = "Example: A PSU's HR budget rises 20% in Q1 and drops 15% in Q2. Net change = +20 - 15 + (20×(-15))/100 = +5 - 3 = +2% net increase.",
      examTrap = "Trap: Never add/subtract successive percentages directly (+20% then -15% is NOT +5%). In DI, always check whether the question asks 'percentage points' or 'percentage growth'.",
    ),
    NonHrStudyChapter(
      id = "quant_profit_ci",
      subject = "Quant / Math",
      quizTopic = QuizTopic.QUANT_MATH,
      title = "Profit–Loss, Ratios & CI–SI Difference",
      examWeight = "CONCOR/CWC Core (4–6 Qs)",
      conceptFoundation = "Profit/Loss % is always calculated on Cost Price (CP) unless 'on SP' is explicitly stated. Discount % is always calculated on Marked Price (MP). Compound Interest compounds on previous interest, while Simple Interest stays linear.",
      solvingMethod = "Step 1: MP/CP = (100 + Profit%) / (100 - Discount%). Step 2: Dishonest dealer gain% = [Error / (True Weight - Error)] × 100. Step 3: For 2-year CI - SI = P × (r/100)². For 3-year CI - SI = P × (r/100)² × (3 + r/100).",
      workedExample = "Example: Find CI - SI on ₹10,000 at 10% p.a. for 2 years. Difference = 10,000 × (10/100)² = 10,000 × 0.01 = ₹100.",
      examTrap = "Trap: Mixing up the 2-year formula P(r/100)² with the 3-year formula, or computing discount on Cost Price instead of Marked Price.",
    ),
    NonHrStudyChapter(
      id = "quant_time_work",
      subject = "Quant / Math",
      quizTopic = QuizTopic.QUANT_MATH,
      title = "Time & Work, Pipes & Averages",
      examWeight = "BHEL/CWC Standard (3–5 Qs)",
      conceptFoundation = "Work = Efficiency × Time. Total work is best modeled as the LCM of individual days so every worker's daily rate becomes a clean integer (no messy fractions).",
      solvingMethod = "Step 1: Take LCM of days as Total Work (W). Step 2: Daily Efficiency = W / Days. Step 3: Combined Days = W / (Sum of Efficiencies). For Pipes, outlet pipe efficiency is negative. For M1×D1×H1 / W1 = M2×D2×H2 / W2, keep work in denominator.",
      workedExample = "Example: A completes work in 12 days, B in 15 days. Take W = LCM(12,15) = 60 units. A = 5/day, B = 4/day. Together = 60 / (5+4) = 60/9 = 6⅔ days.",
      examTrap = "Trap: Forgetting to subtract outlet pipe efficiency, or taking arithmetic mean of speeds instead of Harmonic Mean 2xy/(x+y) for equal distances.",
    ),
    NonHrStudyChapter(
      id = "reas_syllogism",
      subject = "Reasoning",
      quizTopic = QuizTopic.REASONING,
      title = "Syllogism, Venn Diagrams & 'Only a Few' Rules",
      examWeight = "BHEL 10Q + CONCOR/CWC (8–12 Qs)",
      conceptFoundation = "Syllogisms test deductive validity strictly from given statements — ignore real-world truth. Every statement translates into minimum-overlap and possible-overlap Venn circles.",
      solvingMethod = "Step 1: 'All A are B' means A sits inside B (does NOT imply All B are A). Step 2: 'Only a few A are B' means BOTH 'Some A are B' AND 'Some A are not B'. Step 3: 'Either-Or' holds ONLY when both conclusions are individually false, share same subject-predicate, and form a complementary pair (Some + No, or All + Some not).",
      workedExample = "Example: Statements: Only a few HR are Legal. All Legal are MBA. Conclusion I: Some HR are MBA (True, via Legal). Conclusion II: All HR can be MBA (True, since HR-not-Legal can still sit inside MBA).",
      examTrap = "Trap: Treating 'Some A are B' as 'Some A are not B'. Positive statements alone NEVER yield a definite negative conclusion.",
    ),
    NonHrStudyChapter(
      id = "reas_seating_series",
      subject = "Reasoning",
      quizTopic = QuizTopic.REASONING,
      title = "Seating Arrangement, Analogies & Number Series",
      examWeight = "BHEL 20Q+ Combined",
      conceptFoundation = "Linear/circular puzzles test constraint chaining; analogies and series test pattern recognition across differences, squares/cubes, and letter-position shifts (A=1..Z=26, EJOTY = 5,10,15,20,25).",
      solvingMethod = "Step 1: In circular seating, fix the person with the most links at the bottom facing center (your left = clockwise, right = anticlockwise). Step 2: In number series, check 1st difference → 2nd difference → ×n ± k → n²/n³ ± n. Step 3: For letter analogies, check opposite pairs (A-Z sum = 27).",
      workedExample = "Example: Series 2, 6, 12, 20, 30, ? -> Differences are +4, +6, +8, +10, so next is +12 => 42 (also n² + n: 1²+1, 2²+2, ..., 6²+6 = 42).",
      examTrap = "Trap: Reversing left/right when half the group faces outward in a circular table. Always draw two parallel cases early rather than erasing.",
    ),
    NonHrStudyChapter(
      id = "gk_psu_polity",
      subject = "GK / GS",
      quizTopic = QuizTopic.GK_GS,
      title = "Maharatna PSUs, Indian Polity & Labour Constitutional Lists",
      examWeight = "BHEL 20Q + CONCOR 15Q",
      conceptFoundation = "PSU HR exams heavily test CPSE classification (Maharatna/Navratna), Union/State/Concurrent distribution of labour laws, Fundamental Rights vs. DPSPs, and flagship economic bodies.",
      solvingMethod = "Step 1: Remember Labour Welfare, Trade Unions, Industrial Disputes, and Social Security sit in the Concurrent List (List III, Schedule VII), allowing both Parliament and States to legislate. Step 2: DPSP Articles 39 (equal pay), 41 (right to work), 42 (maternity relief), 43 (living wage), 43A (worker participation in management). Step 3: Maharatna CPSEs include BHEL, NTPC, ONGC, IOCL, GAIL, SAIL, Coal India, BPC, HPCL, PGCIL, REC, PFC, Oil India, HAL.",
      workedExample = "Example: Which Article directs the State to secure participation of workers in management of industries? Answer: Article 43A (added by 42nd Amendment, 1976).",
      examTrap = "Trap: Confusing Article 43 (living wage) with Article 43A (workers' participation in management) or placing Trade Unions in the Union List instead of Concurrent List.",
    ),
    NonHrStudyChapter(
      id = "gk_science_current",
      subject = "GK / GS",
      quizTopic = QuizTopic.GK_GS,
      title = "2025–26 National Affairs, Economy & General Science Basics",
      examWeight = "CONCOR/BHEL/CWC GA",
      conceptFoundation = "General Science focuses on everyday Physics (units, optics, electricity), Chemistry (acids/bases, alloys, pH), and Biology (vitamins, blood groups, diseases), paired with 2025–26 Indian policy summits & regulatory milestones.",
      solvingMethod = "Step 1: Memorize high-frequency units (Power = Watt, Pressure = Pascal, Resistance = Ohm, Frequency = Hertz). Step 2: Vitamin deficiencies (A=Night blindness, B1=Beriberi, C=Scurvy, D=Rickets, K=Clotting). Step 3: Track 2025–26 statutory milestones (S.O. 5109(E) PF ₹25k, Income-tax Act 2025, 4 Labour Codes, Semicon/AI summits).",
      workedExample = "Example: Universal donor blood group (RBC) is O-negative (no A, B, or Rh antigens); Universal recipient is AB-positive.",
      examTrap = "Trap: Selecting 'O-positive' instead of 'O-negative' for universal RBC donor, or missing exact summit/book titles in Current Affairs.",
    ),
    NonHrStudyChapter(
      id = "eng_grammar_rc",
      subject = "English",
      quizTopic = QuizTopic.ENGLISH,
      title = "Subject–Verb Agreement, Para-Jumbles & Inference RC",
      examWeight = "BHEL 50Q + CONCOR 10Q + CWC 35Q",
      conceptFoundation = "BHEL devotes 50 questions to English. Accuracy comes from spotting structural grammar anchors and keeping Reading Comprehension strictly bound to passage text.",
      solvingMethod = "Step 1: 'Either/Or' and 'Neither/Nor' take the verb of the NEAREST subject; 'As well as / Along with / Together with' take the verb of the FIRST subject. Step 2: 'Each / Every / One of the + plural noun' takes a SINGULAR verb. Step 3: In Para-Jumbles, pair noun introduction before pronoun (he/they/this), and link cause → contrast ('However/Yet') → conclusion.",
      workedExample = "Example: 'Neither the HR manager nor the trainees (was/were) informed.' Nearest subject is 'trainees' (plural) => 'were'.",
      examTrap = "Trap: Choosing 'true in real life' options in Reading Comprehension that are NOT stated in the passage. Always pick only what the author directly supports.",
    ),
  )
}
