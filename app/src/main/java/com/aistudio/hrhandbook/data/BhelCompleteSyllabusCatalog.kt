package com.aistudio.hrhandbook.data

/**
 * 3D visual diagram style rendered by the interactive BHEL syllabus sheet.
 */
enum class Visual3DStyle {
  ISOMETRIC_PILLARS,
  LAYERED_PYRAMID,
  PERSPECTIVE_MATRIX,
  STEPPED_BRIDGE,
  ORBITAL_STACK,
}

/**
 * Interactive node inside a 3D diagram for tap-to-inspect drilldown.
 */
data class Visual3DNode(
  val id: String,
  val label: String,
  val metric: String,
  val detail: String,
  val accentHex: Long,
)

/**
 * 3D-perspective visual model attached to each BHEL Core HR module.
 */
data class Visual3DLayer(
  val title: String,
  val subtitle: String,
  val style: Visual3DStyle,
  val nodes: List<Visual3DNode>,
)

/**
 * Structured comparison table for rapid revision without repeating Handbook prose.
 */
data class SyllabusComparisonTable(
  val title: String,
  val headers: List<String>,
  val rows: List<List<String>>,
)

/**
 * Complete Core HR syllabus module (Topics I–IX, 10 modules total).
 */
data class BhelCoreModule(
  val id: String,
  val topicCode: String,
  val title: String,
  val subtitle: String,
  val accentHex: Long,
  val relatedPdfPage: Int,
  val subtopics: List<String>,
  val keyFacts: List<String>,
  val visual3D: Visual3DLayer,
  val comparisonTable: SyllabusComparisonTable,
  val mcqs: List<PracticeMcq>,
)

/**
 * Sub-item breakdown for the BHEL 120-Question General Section.
 */
data class GeneralSectionItem(
  val name: String,
  val questionCount: Int,
  val focusTip: String,
)

/**
 * One of the 3 General Section tracks (Reasoning 50Q + GK 20Q + English 50Q = 120Q).
 */
data class GeneralSectionTrack(
  val id: String,
  val title: String,
  val totalQuestions: Int,
  val accentHex: Long,
  val breakdown: List<GeneralSectionItem>,
)

/**
 * Complete BHEL ET/ST (HR) 240-Question Blueprint (120Q Core HR across Topics I–IX
 * + 120Q General Section) with 3D-diagram models, comparison tables, and Nov 2026-accurate MCQs.
 * Cross-linked to [HandbookTocAndSearchIndex] via `relatedPdfPage` with zero prose duplication.
 */
object BhelCompleteSyllabusCatalog {

  const val CORE_HR_QUESTION_COUNT = 120
  const val GENERAL_SECTION_QUESTION_COUNT = 120
  const val TOTAL_EXAM_QUESTIONS = CORE_HR_QUESTION_COUNT + GENERAL_SECTION_QUESTION_COUNT

  val generalSectionTracks: List<GeneralSectionTrack> = listOf(
    GeneralSectionTrack(
      id = "gen_reasoning",
      title = "Reasoning",
      totalQuestions = 50,
      accentHex = 0xFF1E88E5,
      breakdown = listOf(
        GeneralSectionItem("Venn Diagrams", 10, "Syllogism & set-overlap elimination"),
        GeneralSectionItem("Similar Pairs / Analogies", 10, "Semantic, numerical & letter ratios"),
        GeneralSectionItem("Data Interpretation", 10, "Tables, bar/pie ratios & % growth"),
        GeneralSectionItem("Passage T/F / Analogies", 5, "Strict text-bound inference only"),
        GeneralSectionItem("Logical Reasoning", 5, "Assumptions, conclusions & seating"),
        GeneralSectionItem("Basic Maths / Aptitude", 5, "Time-work, profit-loss, averages"),
        GeneralSectionItem("Integers / Percentages / Primes", 5, "Divisibility, primes & % shifts"),
      ),
    ),
    GeneralSectionTrack(
      id = "gen_gk",
      title = "General Knowledge",
      totalQuestions = 20,
      accentHex = 0xFF00897B,
      breakdown = listOf(
        GeneralSectionItem("Current Trends & National Affairs", 6, "2025–2026 policies, awards & summits"),
        GeneralSectionItem("Maharatna PSU & Economy GK", 4, "BHEL power/rail/defence & CPSE norms"),
        GeneralSectionItem("History & Culture", 3, "Modern Indian freedom & industrial milestones"),
        GeneralSectionItem("Geography", 3, "Rivers, minerals, power plants & corridors"),
        GeneralSectionItem("Indian Polity & Constitution", 2, "Fundamental Rights, DPSPs & Labour Lists"),
        GeneralSectionItem("Sports & Honours", 2, "Major tournaments & recent national laurels"),
      ),
    ),
    GeneralSectionTrack(
      id = "gen_english",
      title = "General English",
      totalQuestions = 50,
      accentHex = 0xFF8E24AA,
      breakdown = listOf(
        GeneralSectionItem("Synonyms / Antonyms", 10, "Root words, tone & contextual nuance"),
        GeneralSectionItem("Reading Comprehension", 10, "Main idea, inference & vocab-in-context"),
        GeneralSectionItem("Sentence Re-arrangement", 10, "Para-jumbles: pronoun & connector links"),
        GeneralSectionItem("Sentence Completion / Prepositions", 10, "Fixed prepositions, tense & modifiers"),
        GeneralSectionItem("Misspelling / Wrong Usage", 10, "Confusable pairs & idiomatic precision"),
      ),
    ),
  )

  val coreModules: List<BhelCoreModule> = listOf(
    // 1. Topic-I
    BhelCoreModule(
      id = "bhel_topic_1",
      topicCode = "Topic-I",
      title = "Schools of Management",
      subtitle = "Classical to Human Relations (Hawthorne) & Behavioural Science",
      accentHex = 0xFF1565C0,
      relatedPdfPage = 3,
      subtopics = listOf(
        "Classical / Scientific Management (Taylor, Fayol, Weber)",
        "Human Relations School & Hawthorne Experiments (Elton Mayo, 1924–32)",
        "Behavioural School (Maslow, Herzberg, McGregor Theory X/Y, Likert)",
        "Systems & Contingency Approaches to Modern HR",
      ),
      keyFacts = listOf(
        "Hawthorne 4 phases: Illumination, Relay Assembly Test Room, Mass Interviewing (21,000+ staff), Bank Wiring Room.",
        "Hawthorne Effect: productivity rises when workers feel observed, heard, and socially valued.",
        "Behavioural School shifts focus from informal group norms alone to motivation, leadership & job design.",
      ),
      visual3D = Visual3DLayer(
        title = "Evolution Pyramid of Management Thought",
        subtitle = "Tap each 3D tier to inspect its core HR contribution",
        style = Visual3DStyle.LAYERED_PYRAMID,
        nodes = listOf(
          Visual3DNode("t1_n1", "Scientific & Classical", "1900–1930", "Taylor time-motion, Fayol 14 principles, Weber bureaucracy.", 0xFF1E88E5),
          Visual3DNode("t1_n2", "Human Relations (Mayo)", "1924–1932", "Hawthorne studies proved social norms & supervision outweigh lighting.", 0xFF00ACC1),
          Visual3DNode("t1_n3", "Behavioural Science", "1940–1960", "Maslow, Herzberg, McGregor: intrinsic motivation & participative style.", 0xFF43A047),
          Visual3DNode("t1_n4", "Systems & Contingency", "1960+", "No one best way; HR aligns strategy with external environment.", 0xFFFB8C00),
        ),
      ),
      comparisonTable = SyllabusComparisonTable(
        title = "Human Relations vs Behavioural School",
        headers = listOf("Dimension", "Human Relations (Mayo)", "Behavioural School"),
        rows = listOf(
          listOf("Core driver", "Informal groups & belonging", "Individual needs, motivation & job design"),
          listOf("Key pioneers", "Elton Mayo, Roethlisberger", "Maslow, Herzberg, McGregor, Argyris"),
          listOf("View of conflict", "Dysfunctional; smooth it over", "Inevitable; resolve constructively"),
        ),
      ),
      mcqs = listOf(
        PracticeMcq(
          id = "bhel_t1_q1",
          sectionNumber = 1,
          sectionCode = "Topic-I",
          pageNumber = 3,
          question = "Which Hawthorne phase revealed informal group output norms ('rate-busters' vs 'chiselers')?",
          options = listOf(
            "Illumination Experiments",
            "Bank Wiring Observation Room",
            "Relay Assembly Test Room",
            "Time-Motion Study",
          ),
          correctIndex = 1,
          explanation = "The Bank Wiring Observation Room (1931–32) showed informal social groups enforce their own output norms regardless of piece-rate incentives.",
        ),
        PracticeMcq(
          id = "bhel_t1_q2",
          sectionNumber = 1,
          sectionCode = "Topic-I",
          pageNumber = 3,
          question = "McGregor's Theory Y assumes employees:",
          options = listOf(
            "Dislike work and avoid responsibility",
            "Need coercive control to perform",
            "Exercise self-direction when committed to objectives",
            "Are motivated solely by piece wages",
          ),
          correctIndex = 2,
          explanation = "Theory Y views work as natural and assumes employees seek responsibility and self-direction.",
        ),
      ),
    ),

    // 2. Topic-II
    BhelCoreModule(
      id = "bhel_topic_2",
      topicCode = "Topic-II",
      title = "Personnel Management",
      subtitle = "Dept Structure, Line & Staff, Job Analysis, Wages & Discipline",
      accentHex = 0xFF00838F,
      relatedPdfPage = 4,
      subtopics = listOf(
        "Personnel Functions & Department Structure",
        "Line & Staff Authority Relationships in HR",
        "Job Analysis (JD & Job Specification) & Manpower Planning",
        "Recruitment, Selection, Placement & Induction",
        "Wage & Salary Administration & Job Evaluation Methods",
        "Wage Payment Linked to Productivity (Piece, Halsey, Rowan, Taylor)",
        "Grievance Handling & Disciplinary Action (Natural Justice)",
      ),
      keyFacts = listOf(
        "Line managers hold direct operational command; HR acts as Staff advisor (functional authority on compliance).",
        "Job Evaluation (Ranking, Classification, Point-Factor, Factor Comparison) prices the job, not the person.",
        "Halsey (50% bonus on time saved) vs Rowan (bonus = Time Saved / Standard Time x Time Taken x Rate).",
      ),
      visual3D = Visual3DLayer(
        title = "Line & Staff + Wage-Productivity Pillars",
        subtitle = "3D pillars connecting HR structure, job pricing & discipline",
        style = Visual3DStyle.ISOMETRIC_PILLARS,
        nodes = listOf(
          Visual3DNode("t2_n1", "Line vs Staff", "Command vs Advice", "Line executes output; HR Staff designs policy, audits & advises.", 0xFF00838F),
          Visual3DNode("t2_n2", "Job Evaluation", "4 Methods", "Non-analytical (Ranking, Grading) vs Analytical (Point, Factor).", 0xFF0288D1),
          Visual3DNode("t2_n3", "Incentive Plans", "Productivity Link", "Halsey 50-50, Rowan proportional, Emerson efficiency slab.", 0xFF2E7D32),
          Visual3DNode("t2_n4", "Discipline", "Natural Justice", "Show-cause -> Charge sheet -> Domestic enquiry -> Reasoned order.", 0xFFD84315),
        ),
      ),
      comparisonTable = SyllabusComparisonTable(
        title = "Job Evaluation Methods",
        headers = listOf("Method", "Type", "Best Fit"),
        rows = listOf(
          listOf("Ranking / Grading", "Non-analytical", "Small/medium orgs with clear hierarchy"),
          listOf("Point-Factor", "Analytical", "Large PSUs & multi-grade technical cadres"),
          listOf("Factor Comparison", "Analytical", "Benchmarking key jobs on 5 compensable factors"),
        ),
      ),
      mcqs = listOf(
        PracticeMcq(
          id = "bhel_t2_q1",
          sectionNumber = 4,
          sectionCode = "Topic-II",
          pageNumber = 10,
          question = "Under the Rowan incentive plan, a worker's bonus is maximized when time saved equals:",
          options = listOf("25% of standard time", "50% of standard time", "75% of standard time", "100% of standard time"),
          correctIndex = 1,
          explanation = "Rowan bonus = (Time Saved / Standard Time) x Time Taken x Hourly Rate, which mathematically peaks at 50% time saved.",
        ),
        PracticeMcq(
          id = "bhel_t2_q2",
          sectionNumber = 14,
          sectionCode = "Topic-II",
          pageNumber = 26,
          question = "In a PSU, HR advising plant heads on IR Code compliance without issuing shop-floor orders illustrates:",
          options = listOf("Line authority", "Staff authority", "Scalar chain", "Span of control"),
          correctIndex = 1,
          explanation = "HR exercises staff (advisory/service) authority while production heads hold line authority.",
        ),
      ),
    ),

    // 3. Topic-III
    BhelCoreModule(
      id = "bhel_topic_3",
      topicCode = "Topic-III",
      title = "HRD Concepts",
      subtitle = "Appraisal, T&D, QWL, Career Planning, Quality Circles & MDPs",
      accentHex = 0xFF2E7D32,
      relatedPdfPage = 24,
      subtopics = listOf(
        "Evolution & Functions of HRD (Nadler; Rao & Pareek OCTAPACE)",
        "Performance Appraisal (BARS, MBO, 360°, Assessment Centres)",
        "Training & Development + Worker Training Programmes",
        "Quality of Work Life (QWL) & Quality Circles (Ishikawa)",
        "Career Planning & Succession Management",
        "Management Development Programmes (MDPs) & Training Evaluation (Kirkpatrick + CIRO)",
      ),
      keyFacts = listOf(
        "OCTAPACE culture: Openness, Confrontation, Trust, Autonomy, Proactivity, Authenticity, Collaboration, Experimentation.",
        "Quality Circles: small voluntary group (6–12 workers) from same work area solving shop-floor quality problems.",
        "MDPs build conceptual/strategic capability (case study, in-basket, business games, sensitivity/T-group training).",
      ),
      visual3D = Visual3DLayer(
        title = "HRD Capability & QWL Stack",
        subtitle = "Interactive 3D stack from shop-floor Quality Circles to MDPs",
        style = Visual3DStyle.ORBITAL_STACK,
        nodes = listOf(
          Visual3DNode("t3_n1", "OCTAPACE Culture", "8 HRD Values", "Foundation of HRD climate developed by Pareek & Rao.", 0xFF2E7D32),
          Visual3DNode("t3_n2", "Quality Circles", "Voluntary 6–12", "Shop-floor workers use Fishbone/Pareto tools to cut defects.", 0xFF00897B),
          Visual3DNode("t3_n3", "QWL & Career", "Walton's 8 Criteria", "Fair pay, safe conditions, growth, social integration & work-life space.", 0xFF1976D2),
          Visual3DNode("t3_n4", "MDPs & Evaluation", "Kirkpatrick / ROI", "In-basket & simulations evaluated across 4 Kirkpatrick levels + ROI.", 0xFF6A1B9A),
        ),
      ),
      comparisonTable = SyllabusComparisonTable(
        title = "Worker Training vs Management Development (MDP)",
        headers = listOf("Aspect", "Worker Training", "MDP"),
        rows = listOf(
          listOf("Target group", "Operatives, technicians, artisans", "Supervisors, executives, managers"),
          listOf("Core focus", "Job-specific technical/safety skill", "Decision-making, leadership & strategy"),
          listOf("Methods", "Apprenticeship, vestibule, OJT", "Case study, in-basket, role-play, simulation"),
        ),
      ),
      mcqs = listOf(
        PracticeMcq(
          id = "bhel_t3_q1",
          sectionNumber = 13,
          sectionCode = "Topic-III",
          pageNumber = 24,
          question = "Which Quality Circle feature distinguishes it from a management-appointed task force?",
          options = listOf(
            "Mandatory overtime attendance",
            "Voluntary participation by workers from the same work area",
            "Exclusive membership for senior executives",
            "Focus solely on wage bargaining",
          ),
          correctIndex = 1,
          explanation = "Quality Circles are voluntary groups of 6–12 employees from the same work unit meeting regularly to solve quality/productivity issues.",
        ),
        PracticeMcq(
          id = "bhel_t3_q2",
          sectionNumber = 11,
          sectionCode = "Topic-III",
          pageNumber = 21,
          question = "Behaviourally Anchored Rating Scales (BARS) combine:",
          options = listOf(
            "Critical incidents with quantified graphic scales",
            "Forced ranking with 360° feedback",
            "Paired comparison with essay appraisal",
            "MBO with bell-curve quota",
          ),
          correctIndex = 0,
          explanation = "BARS anchors numerical rating points to specific observable critical-incident behaviours.",
        ),
      ),
    ),

    // 4. Topic-IV
    BhelCoreModule(
      id = "bhel_topic_4",
      topicCode = "Topic-IV",
      title = "Organisational Behaviour",
      subtitle = "Group Dynamics, Motivation, Leadership, Fatigue & Monotony, OD",
      accentHex = 0xFFC62828,
      relatedPdfPage = 23,
      subtopics = listOf(
        "Evolution & Role of OB (Individual, Group, Organisation levels)",
        "Group Dynamics (Tuckman 5 stages, Groupthink, Cohesiveness)",
        "Motivation Theories (Maslow, Herzberg, ERG, Vroom Expectancy, Equity, Goal-Setting)",
        "Leadership (Trait, Blake-Mouton Grid, Fiedler Contingency, Hersey-Blanchard, Transformational)",
        "Job Satisfaction & Employee Morale",
        "Fatigue & Monotony (Causes, Curve, Rest Pauses, Job Rotation/Enrichment)",
        "Organisational Development (OD), Change (Lewin 3-step) & Organisational Effectiveness",
      ),
      keyFacts = listOf(
        "Fatigue = physiological/muscular depletion from prolonged exertion; Monotony = psychological boredom from repetitive tasks.",
        "Remedies: scheduled micro-rest pauses, ergonomic lighting/ventilation, job rotation, job enlargement & enrichment.",
        "Lewin's Change Model: Unfreeze -> Change (Move) -> Refreeze; OD uses T-groups, survey feedback & process consultation.",
      ),
      visual3D = Visual3DLayer(
        title = "OB 3D Behaviour & Fatigue-Monotony Matrix",
        subtitle = "Tap nodes to contrast Motivation, Leadership & Fatigue/Monotony",
        style = Visual3DStyle.PERSPECTIVE_MATRIX,
        nodes = listOf(
          Visual3DNode("t4_n1", "Group Dynamics", "Tuckman 5 Stages", "Forming -> Storming -> Norming -> Performing -> Adjourning.", 0xFFD32F2F),
          Visual3DNode("t4_n2", "Process Motivation", "Vroom & Adams", "Vroom: Valence x Expectancy x Instrumentality; Adams: Output/Input equity.", 0xFFE64A19),
          Visual3DNode("t4_n3", "Fatigue & Monotony", "Physical vs Mental", "Fatigue drops work curve physically; Monotony hits mid-shift boredom.", 0xFF7B1FA2),
          Visual3DNode("t4_n4", "OD & Effectiveness", "Lewin & Likert", "Planned system-wide change via Unfreeze-Move-Refreeze.", 0xFF1976D2),
        ),
      ),
      comparisonTable = SyllabusComparisonTable(
        title = "Fatigue vs Monotony (Exam Favourite)",
        headers = listOf("Factor", "Fatigue", "Monotony"),
        rows = listOf(
          listOf("Nature", "Physiological & muscular exhaustion", "Psychological state of boredom/satiation"),
          listOf("Primary cause", "Heavy/long physical or mental load", "Repetitive, unchallenging routine tasks"),
          listOf("Best HR remedy", "Rest pauses, shorter shifts, ergonomics", "Job rotation, job enlargement, enrichment"),
        ),
      ),
      mcqs = listOf(
        PracticeMcq(
          id = "bhel_t4_q1",
          sectionNumber = 12,
          sectionCode = "Topic-IV",
          pageNumber = 23,
          question = "Which intervention directly targets industrial MONOTONY rather than muscular fatigue?",
          options = listOf(
            "Increasing calorie intake",
            "Job rotation and job enrichment",
            "Lowering factory temperature only",
            "Extending shift duration",
          ),
          correctIndex = 1,
          explanation = "Monotony is psychological boredom from repetitive work; job rotation and enrichment restore task variety and autonomy.",
        ),
        PracticeMcq(
          id = "bhel_t4_q2",
          sectionNumber = 12,
          sectionCode = "Topic-IV",
          pageNumber = 23,
          question = "In Vroom's Expectancy Theory, Motivation (Force) equals:",
          options = listOf(
            "Valence + Expectancy + Equity",
            "Valence x Expectancy x Instrumentality",
            "Hygiene x Motivators",
            "Existence x Relatedness x Growth",
          ),
          correctIndex = 1,
          explanation = "Vroom models motivation multiplicatively: Force = Valence x Expectancy x Instrumentality.",
        ),
      ),
    ),

    // 5. Topic-V
    BhelCoreModule(
      id = "bhel_topic_5",
      topicCode = "Topic-V",
      title = "Industrial Relations",
      subtitle = "Dunlop System, Disputes, Settlement Machinery, WPM, ILO & Reforms",
      accentHex = 0xFF455A64,
      relatedPdfPage = 25,
      subtopics = listOf(
        "IR Approaches (Unitary, Pluralist, Marxist, Dunlop Systems, Gandhian Trusteeship)",
        "Industrial Relations System (Actors, Context, Ideology, Web of Rules)",
        "Industrial Disputes: Causes, Effects & Post-Reform Trends",
        "Dispute Settlement Machinery (Works Committee, Conciliation, Arbitration, Tribunal)",
        "Workers' Participation in Management (WPM: Works Committee, JMC, Shop/Joint Councils)",
        "Code of Discipline (1958) & Tripartite Bodies (ILC, SLC)",
        "ILO Structure (Tripartite), Conventions & IR under New Economic Reforms",
      ),
      keyFacts = listOf(
        "Dunlop (1958) IR System: Actors (Workers/Unions, Employers, State) + Environmental Contexts + Ideology -> Web of Rules.",
        "ILO (1919, Geneva) is the only tripartite UN agency (2 Govt : 1 Employer : 1 Worker delegate).",
        "Under IR Code 2020 (in force 21 Nov 2025): Grievance Redressal Committee mandatory at 20+ workers; Standing Orders at 300+.",
      ),
      visual3D = Visual3DLayer(
        title = "IR Settlement & Tripartite Bridge",
        subtitle = "3D stepped bridge from shop-floor WPM to National Tribunal",
        style = Visual3DStyle.STEPPED_BRIDGE,
        nodes = listOf(
          Visual3DNode("t5_n1", "Bipartite WPM", "Works / GRC", "Works Committee & GRC (20+ workers) resolve issues internally.", 0xFF43A047),
          Visual3DNode("t5_n2", "Conciliation", "Officer / Board", "Statutory mediation; settlement binds all parties.", 0xFF00ACC1),
          Visual3DNode("t5_n3", "Voluntary Arbitration", "Section 42 IR Code", "Joint written reference to neutral arbitrator.", 0xFFFB8C00),
          Visual3DNode("t5_n4", "Adjudication", "Industrial Tribunal", "Two-member / National Tribunal issues binding award.", 0xFFD32F2F),
        ),
      ),
      comparisonTable = SyllabusComparisonTable(
        title = "IR Perspectives at a Glance",
        headers = listOf("Approach", "View of Conflict", "Role of Unions"),
        rows = listOf(
          listOf("Unitary", "Abnormal, caused by poor communication", "Unnecessary / external intrusion"),
          listOf("Pluralist", "Natural divergence of interests", "Legitimate partner in collective bargaining"),
          listOf("Gandhian", "Resolve via truth, non-violence & arbitration", "Trusteeship & moral upliftment"),
        ),
      ),
      mcqs = listOf(
        PracticeMcq(
          id = "bhel_t5_q1",
          sectionNumber = 14,
          sectionCode = "Topic-V",
          pageNumber = 25,
          question = "What is the tripartite representation ratio of each member country at the International Labour Conference (ILO)?",
          options = listOf("1 : 1 : 1", "2 Govt : 1 Employer : 1 Worker", "2 Employer : 1 Govt : 1 Worker", "3 Govt : 1 Employer : 1 Worker"),
          correctIndex = 1,
          explanation = "ILO's tripartite delegation follows a 2:1:1 ratio (2 Government, 1 Employer, 1 Worker delegate).",
        ),
        PracticeMcq(
          id = "bhel_t5_q2",
          sectionNumber = 14,
          sectionCode = "Topic-V",
          pageNumber = 26,
          question = "In Dunlop's Systems Theory of Industrial Relations, the output of the IR system is:",
          options = listOf("Profit margin", "A web of rules governing the workplace", "Zero unionisation", "Unilateral standing orders"),
          correctIndex = 1,
          explanation = "Dunlop defines the output of an IR system as a 'web of rules' (substantive and procedural) created by the three actors.",
        ),
      ),
    ),

    // 6. Topic-VI
    BhelCoreModule(
      id = "bhel_topic_6",
      topicCode = "Topic-VI",
      title = "Trade Unions",
      subtitle = "Meaning, Theories (Webbs, Hoxie, Perlman, Gandhi), Structure & IR Code",
      accentHex = 0xFF6A1B9A,
      relatedPdfPage = 26,
      subtopics = listOf(
        "Meaning, Objectives & Functions (Militant, Fraternal, Political)",
        "Theories of Trade Unionism (Webbs Industrial Democracy, Marx, Hoxie, Perlman, Tannenbaum, Gandhi)",
        "Trade Union Structure (Craft, Industrial, General, Federations: INTUC, AITUC, BMS, HMS, CITU)",
        "Trade Union Movement in India (1918 Madras Labour Union, 1920 AITUC, 1926 Act)",
        "Negotiating Union & Negotiating Council under IR Code 2020 (in force 21 Nov 2025)",
      ),
      keyFacts = listOf(
        "IR Code 2020 statutory recognition: sole Negotiating Union if >= 51% worker support; else Negotiating Council (20%+ unions).",
        "Sidney & Beatrice Webb: Trade unions are instruments of 'Industrial Democracy' via Collective Bargaining & Mutual Insurance.",
        "Selig Perlman: 'Scarcity Consciousness' & job-control unionism; Hoxie: Business, Uplift, Revolutionary & Predatory unions.",
      ),
      visual3D = Visual3DLayer(
        title = "Trade Union Theories & IR Code Recognition",
        subtitle = "3D pillars of classic union theories and 2025–26 Indian recognition",
        style = Visual3DStyle.ISOMETRIC_PILLARS,
        nodes = listOf(
          Visual3DNode("t6_n1", "Webbs (1897)", "Industrial Democracy", "Mutual insurance, collective bargaining & legal enactment.", 0xFF8E24AA),
          Visual3DNode("t6_n2", "Hoxie & Perlman", "Functional & Job Control", "Hoxie's 4 types; Perlman's scarcity consciousness of jobs.", 0xFF5E35B1),
          Visual3DNode("t6_n3", "Indian Movement", "1918 -> 1926 -> 2025", "B.P. Wadia (1918), AITUC (1920), TU Act (1926), IR Code (2025).", 0xFF3949AB),
          Visual3DNode("t6_n4", "IR Code Threshold", "51% / 20% Rule", "51%+ = Sole Negotiating Union; <51% = Council of 20%+ unions.", 0xFF00897B),
        ),
      ),
      comparisonTable = SyllabusComparisonTable(
        title = "Classic Trade Union Theories",
        headers = listOf("Theorist", "Core Concept", "Primary Focus"),
        rows = listOf(
          listOf("Sidney & Beatrice Webb", "Industrial Democracy", "Collective bargaining & welfare"),
          listOf("Selig Perlman", "Scarcity Consciousness", "Job security & shop-floor control"),
          listOf("Frank Tannenbaum", "Machine Reaction", "Rebuilding lost community/craft"),
        ),
      ),
      mcqs = listOf(
        PracticeMcq(
          id = "bhel_t6_q1",
          sectionNumber = 14,
          sectionCode = "Topic-VI",
          pageNumber = 26,
          question = "Under the Industrial Relations Code 2020 (in force), what worker support grants a union 'Sole Negotiating Union' status?",
          options = listOf("33% or more", "51% or more", "66% or more", "75% or more"),
          correctIndex = 1,
          explanation = "A registered trade union with 51% or more workers on the muster roll is recognised as the sole Negotiating Union; otherwise a Negotiating Council is formed from unions with >= 20% support.",
        ),
        PracticeMcq(
          id = "bhel_t6_q2",
          sectionNumber = 14,
          sectionCode = "Topic-VI",
          pageNumber = 26,
          question = "Who proposed the 'Scarcity Consciousness' theory of trade unionism?",
          options = listOf("Karl Marx", "Selig Perlman", "Robert Hoxie", "Elton Mayo"),
          correctIndex = 1,
          explanation = "Selig Perlman argued workers form unions to protect scarce job opportunities.",
        ),
      ),
    ),

    // 7. Topic-VII
    BhelCoreModule(
      id = "bhel_topic_7",
      topicCode = "Topic-VII",
      title = "Labour Legislation in India",
      subtitle = "Constitution, ILO & All 12 Acts Mapped to 2025–26 Labour Codes",
      accentHex = 0xFFAD1457,
      relatedPdfPage = 15,
      subtopics = listOf(
        "Evolution, ILO Impact & Constitutional Basis (Concurrent List; Art 14, 19, 21, 23, 24; DPSP Art 39, 41, 42, 43, 43A)",
        "1. Factories Act 1948 -> OSH & Working Conditions Code 2020 (8h/48h, 1 day EL per 20 days)",
        "2. ESI Act 1948 -> Social Security Code (0.75% + 3.25%, ₹21,000 ceiling; ₹25,000 PwD)",
        "3. Workmen's / Employees' Compensation Act 1923 -> Social Security Code (accident/occupational disease)",
        "4. Maternity Benefit Act 1961 -> Social Security Code (26 weeks first 2 children; creche 50+)",
        "5. Trade Unions Act 1926 -> IR Code (7-member min, 51% negotiating union)",
        "6. Industrial Employment (Standing Orders) Act 1946 -> IR Code (300+ workers)",
        "7. Industrial Disputes Act 1947 -> IR Code (GRC 20+, retrenchment 15 days/yr + 15d reskilling)",
        "8. Minimum Wages Act 1948 -> Code on Wages (National Floor Wage + State Skill Wages)",
        "9. Payment of Wages Act 1936 -> Code on Wages (7th of month; deductions <= 50%)",
        "10. Equal Remuneration Act 1976 -> Code on Wages (gender & transgender non-discrimination)",
        "11. Payment of Bonus Act 1965 -> Code on Wages (8.33%–20% up to ₹21,000; 30 days worked)",
        "12. EPF & MP Act 1952 -> Social Security Code (₹25,000 ceiling from 17 Sep 2026, S.O. 5109(E))",
      ),
      keyFacts = listOf(
        "All 4 Labour Codes are in force since 21 Nov 2025 (central rules 8–9 May 2026), subsuming 29 central laws.",
        "PF/EPS/EDLI ceiling is ₹25,000 from 17 Sep 2026 (S.O. 5109(E)); ESIC stays ₹21,000 (₹25,000 for PwD).",
        "Constitution DPSPs: Art 42 (just/humane conditions & maternity), Art 43 (living wage), Art 43A (WPM).",
      ),
      visual3D = Visual3DLayer(
        title = "12 Legacy Acts -> 4 Active Labour Codes (Nov 2025 / Sep 2026)",
        subtitle = "3D mapping of all 12 syllabus Acts into the 4 active Codes",
        style = Visual3DStyle.PERSPECTIVE_MATRIX,
        nodes = listOf(
          Visual3DNode("t7_n1", "Code on Wages", "4 Wage Acts", "Min Wages + Payment of Wages + Bonus (8.33–20%) + Equal Remuneration + 50% rule.", 0xFFC2185B),
          Visual3DNode("t7_n2", "IR Code", "3 IR Acts", "Trade Unions (51%) + Standing Orders (300+) + ID Act (GRC 20+, reskilling fund).", 0xFF7B1FA2),
          Visual3DNode("t7_n3", "Social Security Code", "EPF/ESI/MB/WC", "PF ₹25k (Sep 2026), ESIC ₹21k, Maternity 26w, Emp Comp, FTC Gratuity 1 yr.", 0xFF1565C0),
          Visual3DNode("t7_n4", "OSH Code", "Factories + CLRA", "8h/48h, 180d EL (1/20), Creche 50+, Safety Committee & Night Shift consent.", 0xFF00838F),
        ),
      ),
      comparisonTable = SyllabusComparisonTable(
        title = "Key 2025–2026 Statutory Thresholds",
        headers = listOf("Statute / Code", "Current Rule (Nov 2026)", "Threshold / Limit"),
        rows = listOf(
          listOf("PF / EPS / EDLI", "S.O. 5109(E) from 17 Sep 2026", "₹25,000 wage ceiling (20+ staff)"),
          listOf("ESIC", "0.75% Emp + 3.25% Empr", "₹21,000 ceiling (₹25,000 PwD)"),
          listOf("IR Code", "Standing Orders & Closure", "300+ workers; GRC at 20+"),
          listOf("Maternity / Creche", "Code on Social Security", "26 weeks paid; creche at 50+"),
        ),
      ),
      mcqs = listOf(
        PracticeMcq(
          id = "bhel_t7_q1",
          sectionNumber = 7,
          sectionCode = "Topic-VII",
          pageNumber = 15,
          question = "Which Constitutional Article under DPSPs specifically directs the State to secure Workers' Participation in Management (WPM)?",
          options = listOf("Article 39(d)", "Article 42", "Article 43A", "Article 47"),
          correctIndex = 2,
          explanation = "Article 43A (inserted by the 42nd Amendment) directs the State to secure participation of workers in the management of undertakings.",
        ),
        PracticeMcq(
          id = "bhel_t7_q2",
          sectionNumber = 6,
          sectionCode = "Topic-VII",
          pageNumber = 13,
          question = "Which 4 legacy Acts were merged into the Code on Wages, 2019 (in force since 21 Nov 2025)?",
          options = listOf(
            "Payment of Wages, Minimum Wages, Payment of Bonus, Equal Remuneration",
            "Factories, Mines, Plantation, Contract Labour",
            "EPF, ESIC, Maternity Benefit, Gratuity",
            "Trade Unions, Standing Orders, ID Act, Apprentices",
          ),
          correctIndex = 0,
          explanation = "The Code on Wages subsumed the Payment of Wages Act 1936, Minimum Wages Act 1948, Payment of Bonus Act 1965, and Equal Remuneration Act 1976.",
        ),
      ),
    ),

    // 8. Topic-VIII-A
    BhelCoreModule(
      id = "bhel_topic_8a",
      topicCode = "Topic-VIII-A",
      title = "Labour Welfare",
      subtitle = "Theories, Statutory vs Non-Statutory, Intra- vs Extra-Mural, Agencies",
      accentHex = 0xFFEF6C00,
      relatedPdfPage = 16,
      subtopics = listOf(
        "Scope & Principles of Labour Welfare",
        "7 Theories (Policing, Religion, Philanthropic, Paternalistic/Trusteeship, Placating, Public Relations, Functional)",
        "Statutory vs Non-Statutory Welfare",
        "Intra-mural (inside plant: drinking water, canteen, creche, rest rooms) vs Extra-mural (housing, schools, transport)",
        "Agencies of Labour Welfare: State (LWF), Employers, Trade Unions & Voluntary Organisations",
      ),
      keyFacts = listOf(
        "OSH Code statutory thresholds: Canteen (100+ workers), Creche (50+ employees), First-aid & Welfare Officer.",
        "Functional Theory: welfare is an efficiency investment that raises productivity; Policing Theory: state compulsion.",
        "Intra-mural = inside factory premises; Extra-mural = outside factory (townships, co-ops, hospitals).",
      ),
      visual3D = Visual3DLayer(
        title = "Labour Welfare Classification & Theories",
        subtitle = "3D pillars of Intra-mural, Extra-mural & Welfare Agencies",
        style = Visual3DStyle.ISOMETRIC_PILLARS,
        nodes = listOf(
          Visual3DNode("t8a_n1", "Intra-Mural", "Inside Factory", "Drinking water, latrines, washing, first-aid, canteen, creche (50+).", 0xFFEF6C00),
          Visual3DNode("t8a_n2", "Extra-Mural", "Outside Factory", "PSU townships, schools, medical, transport, recreation & co-ops.", 0xFFF57C00),
          Visual3DNode("t8a_n3", "7 Welfare Theories", "Policing -> Functional", "From minimum legal compliance (Policing) to ROI-driven Functional.", 0xFF00897B),
          Visual3DNode("t8a_n4", "4 Agencies", "State / Employer / Union", "State LWF, Maharatna employers, trade unions & NGOs.", 0xFF1E88E5),
        ),
      ),
      comparisonTable = SyllabusComparisonTable(
        title = "Intra-Mural vs Extra-Mural Welfare",
        headers = listOf("Dimension", "Intra-Mural", "Extra-Mural"),
        rows = listOf(
          listOf("Location", "Within workplace/factory gates", "Outside workplace (community/home)"),
          listOf("Examples", "Creche, canteen, rest shelters, safety gear", "Housing, schools, sports clubs, loans"),
          listOf("Legal status", "Mostly statutory under OSH Code", "Mostly voluntary / non-statutory"),
        ),
      ),
      mcqs = listOf(
        PracticeMcq(
          id = "bhel_t8a_q1",
          sectionNumber = 7,
          sectionCode = "Topic-VIII-A",
          pageNumber = 16,
          question = "Which Labour Welfare theory views welfare measures as a deliberate investment to boost worker efficiency and productivity?",
          options = listOf("Policing Theory", "Placating Theory", "Functional (Efficiency) Theory", "Religious Theory"),
          correctIndex = 2,
          explanation = "The Functional (or Efficiency) Theory holds that healthy, well-cared-for workers deliver higher productivity.",
        ),
        PracticeMcq(
          id = "bhel_t8a_q2",
          sectionNumber = 7,
          sectionCode = "Topic-VIII-A",
          pageNumber = 16,
          question = "A BHEL township hospital and employee co-operative credit society are examples of:",
          options = listOf("Intra-mural statutory welfare", "Extra-mural welfare", "Policing theory compliance", "Retrenchment benefits"),
          correctIndex = 1,
          explanation = "Welfare amenities provided outside the factory premises (housing, hospitals, co-ops) are extra-mural.",
        ),
      ),
    ),

    // 9. Topic-VIII-B
    BhelCoreModule(
      id = "bhel_topic_8b",
      topicCode = "Topic-VIII-B",
      title = "Labour Market & Wages",
      subtitle = "Demand/Supply, Indian Labour Force, Unemployment, Wage Theories & Fixation",
      accentHex = 0xFF00695C,
      relatedPdfPage = 14,
      subtopics = listOf(
        "Labour Market Features (Perishable, Immobility, Asymmetric Bargaining)",
        "Demand & Supply of Labour + Indian Labour Force Composition (Formal vs Informal/Gig)",
        "Unemployment & Under-employment (Seasonal, Disguised, Structural, Cyclical, Frictional)",
        "Wage Concepts (Minimum Wage, Fair Wage, Living Wage — 15th ILC Norms)",
        "State Regulation & Wage Fixation (Wage Boards, Pay Commissions, Code on Wages Floor Wage)",
        "Wage Theories (Subsistence, Wage Fund, Residual Claimant, Marginal Productivity, Bargaining)",
        "Wage Differentials (Occupational, Skill, Geographic, Inter-Industry)",
      ),
      keyFacts = listOf(
        "3 Wage Tiers (Fair Wages Committee): Minimum Wage (bare survival + education/medical) < Fair Wage (capacity to pay) < Living Wage (comfort/frugal luxury).",
        "Marginal Productivity Theory (J.B. Clark): in equilibrium, wage equals Marginal Revenue Product of Labour (MRPL).",
        "Code on Wages empowers Central Govt to set a statutory National Floor Wage below which states cannot fix minimum wages.",
      ),
      visual3D = Visual3DLayer(
        title = "3-Tier Wage Ladder & Labour Market Forces",
        subtitle = "3D stepped bridge from Minimum Wage to Living Wage",
        style = Visual3DStyle.STEPPED_BRIDGE,
        nodes = listOf(
          Visual3DNode("t8b_n1", "Minimum Wage", "Statutory Floor", "Must be paid regardless of employer's capacity to pay (Code on Wages).", 0xFF00897B),
          Visual3DNode("t8b_n2", "Fair Wage", "Between Min & Living", "Lower limit = Minimum Wage; upper limit = Industry's capacity to pay.", 0xFF0288D1),
          Visual3DNode("t8b_n3", "Living Wage", "Constitutional Ideal", "Frugal comfort, education, health & social security (Art 43).", 0xFF43A047),
          Visual3DNode("t8b_n4", "Wage Theories", "MP & Bargaining", "Marginal Productivity sets ceiling; Bargaining determines actual split.", 0xFF8E24AA),
        ),
      ),
      comparisonTable = SyllabusComparisonTable(
        title = "Wage Theories & Unemployment Types",
        headers = listOf("Concept", "Proponent / Feature", "Key Insight"),
        rows = listOf(
          listOf("Residual Claimant", "Francis Walker", "Wages = output minus rent, interest & profit"),
          listOf("Marginal Productivity", "J.B. Clark", "Wage = MRP of the last worker hired"),
          listOf("Disguised Unemployment", "Zero marginal product", "Removing surplus workers leaves output unchanged"),
        ),
      ),
      mcqs = listOf(
        PracticeMcq(
          id = "bhel_t8b_q1",
          sectionNumber = 6,
          sectionCode = "Topic-VIII-B",
          pageNumber = 14,
          question = "According to the Committee on Fair Wages, what sets the UPPER limit of a 'Fair Wage'?",
          options = listOf(
            "Subsistence level",
            "Capacity of the industry to pay",
            "National Floor Wage",
            "CPI food index only",
          ),
          correctIndex = 1,
          explanation = "Minimum Wage is the lower limit of Fair Wage, while the industry's capacity to pay sets the upper limit.",
        ),
        PracticeMcq(
          id = "bhel_t8b_q2",
          sectionNumber = 6,
          sectionCode = "Topic-VIII-B",
          pageNumber = 14,
          question = "Which wage theory states that workers receive what remains after deducting rent, interest, and profit?",
          options = listOf(
            "Wage Fund Theory",
            "Residual Claimant Theory",
            "Subsistence Theory",
            "Iron Law of Wages",
          ),
          correctIndex = 1,
          explanation = "Francis Walker's Residual Claimant Theory treats labour as the residual claimant to total output.",
        ),
      ),
    ),

    // 10. Topic-IX
    BhelCoreModule(
      id = "bhel_topic_9",
      topicCode = "Topic-IX",
      title = "Emerging HRM Concepts",
      subtitle = "Downsizing, Golden Handshake (VRS), TQM, OD, HR Analytics & DPDP",
      accentHex = 0xFF3949AB,
      relatedPdfPage = 16,
      subtopics = listOf(
        "New Challenges in HRM (AI-assisted HRIS, Hybrid Work, Gig/Platform Workforce)",
        "Downsizing, Rightsizing & Golden Handshake / Voluntary Retirement Scheme (VRS)",
        "Total Quality Management (TQM: Deming PDCA, Kaizen, Six Sigma, Employee Empowerment)",
        "Strategic Training, MDPs & Knowledge Management",
        "Organisational Development (OD) & Change Management",
        "Modern HR Trends: People Analytics, DEI, Employer Branding & DPDP 2023 Compliance (May 2027)",
      ),
      keyFacts = listOf(
        "Golden Handshake (VRS): voluntary separation package (often 35–45 days pay/completed year) avoiding adversarial retrenchment.",
        "TQM integrates HR via Kaizen (continuous improvement), Deming's PDCA cycle, and employee empowerment.",
        "DPDP Rules (Nov 2025): core employer data-fiduciary duties start 13 May 2027 (penalties up to ₹250 crore).",
      ),
      visual3D = Visual3DLayer(
        title = "Emerging HRM Transformation Stack",
        subtitle = "3D orbital stack of Rightsizing, TQM, People Analytics & DPDP 2023",
        style = Visual3DStyle.ORBITAL_STACK,
        nodes = listOf(
          Visual3DNode("t9_n1", "VRS / Golden Handshake", "Humane Rightsizing", "Voluntary exit package; avoids IR Code retrenchment friction.", 0xFF3949AB),
          Visual3DNode("t9_n2", "TQM & Kaizen", "Deming PDCA", "Plan-Do-Check-Act + zero-defect culture driven by HR training.", 0xFF00897B),
          Visual3DNode("t9_n3", "People Analytics", "HRIS & AI", "Predictive attrition, skills taxonomy & compa-ratio dashboards.", 0xFF1E88E5),
          Visual3DNode("t9_n4", "DPDP Act 2023", "13 May 2027", "Employer = Data Fiduciary; consent, vendor DPA & ₹250 Cr security cap.", 0xFFC2185B),
        ),
      ),
      comparisonTable = SyllabusComparisonTable(
        title = "VRS (Golden Handshake) vs Retrenchment",
        headers = listOf("Aspect", "VRS (Golden Handshake)", "Retrenchment (IR Code)"),
        rows = listOf(
          listOf("Initiation", "Voluntary opt-in by employee", "Employer-initiated separation"),
          listOf("Compensation", "Negotiated ex-gratia (higher)", "15 days avg pay/yr + 15d reskilling fund"),
          listOf("IR impact", "Cooperative, low litigation", "Requires notice & govt permission (300+)"),
        ),
      ),
      mcqs = listOf(
        PracticeMcq(
          id = "bhel_t9_q1",
          sectionNumber = 14,
          sectionCode = "Topic-IX",
          pageNumber = 26,
          question = "In Indian PSU restructuring, 'Golden Handshake' refers to:",
          options = listOf(
            "Mandatory lockout",
            "Voluntary Retirement Scheme (VRS) with an ex-gratia separation package",
            "Apprenticeship stipend under NAPS",
            "Performance Improvement Plan (PIP)",
          ),
          correctIndex = 1,
          explanation = "Golden Handshake is a VRS package offered to surplus employees to downsize peacefully without retrenchment.",
        ),
        PracticeMcq(
          id = "bhel_t9_q2",
          sectionNumber = 7,
          sectionCode = "Topic-IX",
          pageNumber = 16,
          question = "Under the DPDP Rules (notified Nov 2025), when do core employer compliance duties as a Data Fiduciary begin?",
          options = listOf("21 November 2025", "1 April 2026", "13 May 2027", "1 January 2028"),
          correctIndex = 2,
          explanation = "DPDP Rules were notified in Nov 2025, with core employer data-fiduciary obligations commencing on 13 May 2027.",
        ),
      ),
    ),
  )

  fun totalGeneralQuestions(): Int = generalSectionTracks.sumOf { it.totalQuestions }

  fun allModuleMcqs(): List<PracticeMcq> = coreModules.flatMap { it.mcqs }
}
