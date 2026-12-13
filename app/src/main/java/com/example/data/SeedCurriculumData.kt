package com.example.data

object SeedCurriculumData {

    val initialDays: List<StudyDay> = listOf(
        // Phase 1 (Days 1-13)
        StudyDay(dayNumber = 1, phase = 1, slot1Topic = "Accounts: Fundamentals of Partnership", slot2Topic = "Eng Ch 1 (Indian Civilization) & Hin Ch 1 (बातचीत)", slot1Done = true, slot2Done = true, slot3Done = true, slot4Done = true),
        StudyDay(dayNumber = 2, phase = 1, slot1Topic = "Accounts: Valuation of Goodwill", slot2Topic = "Eng Ch 2 (Bharat is My Home) & Hin Ch 2 (उसने कहा था)", slot1Done = true, slot2Done = true, slot3Done = true, slot4Done = true),
        StudyDay(dayNumber = 3, phase = 1, slot1Topic = "Accounts: Change in Profit-Sharing Ratio", slot2Topic = "Eng Ch 3 (A Pinch of Snuff) & Hin Ch 3 (संपूर्ण क्रांति)", slot1Done = true, slot2Done = true, slot3Done = true, slot4Done = true),
        StudyDay(dayNumber = 4, phase = 1, slot1Topic = "Economics: Intro to Macro & Circular Flow", slot2Topic = "Eng Ch 4 (I Have a Dream) & Hin Ch 4 (अर्धनारीश्वर)", slot1Done = true, slot2Done = true, slot3Done = true, slot4Done = true),
        StudyDay(dayNumber = 5, phase = 1, slot1Topic = "Economics: National Income & Aggregates", slot2Topic = "Eng Ch 5 (Ideas That Have Helped Mankind + Articles/Determiners) & Hin Ch 5 (रोज़ + विशेषण व भेद)", slot1Done = true, slot2Done = true, slot3Done = true, slot4Done = false),
        StudyDay(dayNumber = 6, phase = 1, slot1Topic = "Economics: Measurement of National Income", slot2Topic = "Eng Ch 6 (The Artist) & Hin Ch 6 (एक लेख और एक पत्र)"),
        StudyDay(dayNumber = 7, phase = 1, slot1Topic = "Economics: Money & Banking Systems", slot2Topic = "Eng Ch 7 (A Child is Born) & Hin Ch 7 (ओ सदानीरा)"),
        StudyDay(dayNumber = 8, phase = 1, slot1Topic = "Economics: Determination of Income & Empl. (Part 1)", slot2Topic = "Eng Ch 8 (How Free is the Press) & Hin Ch 8 (सिपाही की माँ)"),
        StudyDay(dayNumber = 9, phase = 1, slot1Topic = "Economics: Determination of Income & Empl. (Part 2)", slot2Topic = "Eng Ch 9 (The Earth) & Hin Ch 9 (प्रगीत और समाज)"),
        StudyDay(dayNumber = 10, phase = 1, slot1Topic = "Economics: Government Budget & Economy", slot2Topic = "Eng Ch 10 (India Through Traveler's Eyes) & Hin Ch 10 (जूठन)"),
        StudyDay(dayNumber = 11, phase = 1, slot1Topic = "Economics: Balance of Payments & Forex", slot2Topic = "Eng Ch 11 (A Marriage Proposal) & Hin Ch 11 (हँसते हुए मेरा अकेलापन)"),
        StudyDay(dayNumber = 12, phase = 1, slot1Topic = "Microeconomics: Utility, Demand & Elasticity", slot2Topic = "Eng Grammar (Tenses & Voice) & Hin Ch 12 (तिरिछ)"),
        StudyDay(dayNumber = 13, phase = 1, slot1Topic = "Microeconomics: Producer Behavior & Market Forms", slot2Topic = "Eng Grammar (Narration) & Hin Ch 13 (शिक्षा)"),
        // Phase 2 (Days 14-21)
        StudyDay(dayNumber = 14, phase = 2, slot1Topic = "BST: Nature & Significance of Management", slot2Topic = "Eng Poetry Ch 1 (Sweetest Love) & Hin काव्य Ch 1 (कड़बक)"),
        StudyDay(dayNumber = 15, phase = 2, slot1Topic = "BST: Principles of Management", slot2Topic = "Eng Poetry Ch 2 (Song of Myself) & Hin काव्य Ch 2 (पद - सूरदास)"),
        StudyDay(dayNumber = 16, phase = 2, slot1Topic = "BST: Business Environment", slot2Topic = "Eng Poetry Ch 3 (Now Leaves Falling Fast) & Hin काव्य Ch 3 (पद - तुलसीदास)"),
        StudyDay(dayNumber = 17, phase = 2, slot1Topic = "BST: Planning & Organizing", slot2Topic = "Eng Poetry Ch 4 (Ode to Autumn) & Hin काव्य Ch 4 (छप्पय)"),
        StudyDay(dayNumber = 18, phase = 2, slot1Topic = "BST: Staffing & Directing", slot2Topic = "Eng Poetry Ch 5 (An Epitaph) & Hin काव्य Ch 5 (कवित्त)"),
        StudyDay(dayNumber = 19, phase = 2, slot1Topic = "BST: Controlling & Financial Management", slot2Topic = "Eng Poetry Ch 6 (The Soldier) & Hin काव्य Ch 6 (तुमुल कोलाहल कलह में)"),
        StudyDay(dayNumber = 20, phase = 2, slot1Topic = "BST: Financial Markets & Marketing", slot2Topic = "Eng Poetry Ch 7 (Macavity) & Hin काव्य Ch 7 (पुत्र वियोग)"),
        StudyDay(dayNumber = 21, phase = 2, slot1Topic = "BST: Consumer Protection & Entrepreneurship", slot2Topic = "Eng Poetry Ch 8–10 & Hin काव्य Ch 8–13 (हार-जीत / गाँव का घर)"),
        // Phase 3 (Days 22-27)
        StudyDay(dayNumber = 22, phase = 3, slot1Topic = "Accounts: Admission of a Partner", slot2Topic = "Story of Eng (Old & Middle Eng) & Hin व्याकरण (संधि, समास)"),
        StudyDay(dayNumber = 23, phase = 3, slot1Topic = "Accounts: Retirement & Death of a Partner", slot2Topic = "Story of Eng (Modern English) & Hin व्याकरण (संज्ञा, सर्वनाम)"),
        StudyDay(dayNumber = 24, phase = 3, slot1Topic = "Accounts: Dissolution of Partnership Firm", slot2Topic = "Eng Writing (Letter/Application) & Hin व्याकरण (विशेषण, क्रिया)"),
        StudyDay(dayNumber = 25, phase = 3, slot1Topic = "Accounts: Accounting for Share Capital", slot2Topic = "Eng Writing (Essay & Comprehension) & Hin व्याकरण (काल, कारक)"),
        StudyDay(dayNumber = 26, phase = 3, slot1Topic = "Accounts: Accounting for Debentures", slot2Topic = "Eng Writing (Précis Writing) & Hin व्याकरण (मुहावरे, विलोम)"),
        StudyDay(dayNumber = 27, phase = 3, slot1Topic = "Accounts: Company Financials & Cash Flow Statement", slot2Topic = "Eng & Hin Core Board Formats & Writing Practice"),
        // Phase 4 (Days 28-30)
        StudyDay(dayNumber = 28, phase = 4, slot1Topic = "Full Mock Test 1: Economics + English", slot2Topic = "Complete 100 MCQs + Section B Subjective"),
        StudyDay(dayNumber = 29, phase = 4, slot1Topic = "Full Mock Test 2: Business Studies + Hindi", slot2Topic = "Complete 100 MCQs + Section B Subjective"),
        StudyDay(dayNumber = 30, phase = 4, slot1Topic = "Full Mock Test 3: Accountancy", slot2Topic = "Practical Numerical Marathon & Financial Statement Formats")
    )

    val initialNotes: List<StudyNoteDoc> = listOf(
        StudyNoteDoc(
            dayNumber = 5,
            slotNumber = 1,
            title = "Day 05 — Slot 1: Economics — National Income & Related Aggregates",
            subtitle = "Complete Beginner-Friendly Long Summary + BSEB Golden Conversion Rules & Exam Traps",
            sections = listOf(
                NoteSection(
                    heading = "1. The Three Golden Conversion Rules (Heart of Macroeconomics)",
                    summary = "National Income accounting revolves around 8 aggregates built from 3 pairs of concepts: Gross vs. Net, Domestic vs. National, and Market Price vs. Factor Cost. Once you master these three bridges, you can convert any aggregate into any other in seconds:\n• Gross − Depreciation = Net (and Net + Depreciation = Gross).\n• Domestic + NFIA = National (and National − NFIA = Domestic), where NFIA = Factor income received from abroad − Factor income paid to abroad.\n• Market Price − NIT = Factor Cost (and Factor Cost + NIT = Market Price), where NIT = Indirect Taxes − Subsidies.",
                    traps = "• National Income = NNP_FC (Always Net + National + Factor Cost).\n• Domestic Income = NDP_FC (Always Net + Domestic + Factor Cost).\n• Depreciation is also called \"Consumption of Fixed Capital\" in BSEB numericals.\n• Double-Negative Trap: If NFIA is negative (-300), Domestic → National means + (-300) = subtract 300!"
                ),
                NoteSection(
                    heading = "2. Domestic Territory vs. Normal Residents",
                    summary = "Domestic Territory (Economic Territory) is the geographical territory administered by a government within which persons, goods, and capital circulate freely. It includes Indian embassies abroad, Indian ships/aircrafts operated by residents between two countries, and fishing vessels in international waters. A Normal Resident is an individual or institution who ordinarily resides in a country for more than one year and whose centre of economic interest lies in that country.",
                    traps = "• SBI branch in London = EXCLUDED from India's domestic territory (commercial banks abroad belong to host country).\n• Foreign embassies (USA/Japan) & WHO/IMF offices in New Delhi = EXCLUDED from India's domestic territory.\n• Indian citizen working in WHO office in New Delhi = Normal Resident of India.\n• Foreign tourists & short-term (<1 yr) visitors = NOT Normal Residents."
                ),
                NoteSection(
                    heading = "3. Nominal GDP, Real GDP, GDP Deflator & Welfare",
                    summary = "Nominal GDP measures current-year output at current-year prices, so it can rise purely due to inflation. Real GDP measures current-year output at constant base-year prices, making it the true indicator of physical economic growth. The GDP Deflator (Price Index) = (Nominal GDP / Real GDP) × 100. Therefore, Real GDP = (Nominal GDP / Price Index) × 100. However, Real GDP is not a perfect index of welfare because it ignores income distribution, non-monetary exchanges (homemaker services), and externalities (pollution vs. public parks).",
                    traps = "• Base-year Price Index is always 100.\n• Factor Income (wages, rent, interest, profit, dividend, broker commission) = INCLUDED in National Income.\n• Transfer Income (old-age pension, scholarships, pocket money, remittances from abroad) = EXCLUDED.\n• Earthquake/flood damage to machinery = Capital Loss (NOT Depreciation)."
                )
            )
        ),
        StudyNoteDoc(
            dayNumber = 5,
            slotNumber = 2,
            title = "Day 05 — Slot 2: English Prose Ch 5 & Hindi गद्य पाठ 5",
            subtitle = "Ideas That Have Helped Mankind (Bertrand Russell) + Articles/Determiners • रोज़ (अज्ञेय) + विशेषण व भेद",
            sections = listOf(
                NoteSection(
                    heading = "1. English Prose: Ideas That Have Helped Mankind (Bertrand Russell)",
                    summary = "British philosopher and mathematician Bertrand Russell (1872–1970, 1950 Nobel Prize in Literature) explains how biologically weak early humans (Homo sapiens) survived without claws, fur, or speed through intelligence and social cooperation. He divides helpful ideas into two broad categories: (1) Knowledge & Technique, and (2) Morals & Politics. Key prehistoric breakthroughs include Numbers/Counting, Utilization of Fire (first used to keep wild beasts away at night; cooking was discovered accidentally), Domestication of Animals, Invention of Agriculture (linked to cruel fertility sacrifices), and Invention of Writing (made recorded history possible).",
                    traps = "• Author: Bertrand Russell (British, 1950 Nobel Prize).\n• First use of fire: Keeping wild beasts away (NOT cooking).\n• Birds vs. Humans: Birds die without foreseeing famine; humans suffer anxiety beforehand.\n• English Robins contrast: Robins peck elderly robins to death; humans give old-age pensions."
                ),
                NoteSection(
                    heading = "2. English Grammar: Articles (A, An, The) & Determiners",
                    summary = "Articles depend strictly on initial phonetic SOUND, not spelling: use \"an\" before vowel sounds (an honest man, an hour, an M.L.A., an S.D.O.) and \"a\" before consonant sounds (a university, a European, a one-rupee note). Use \"the\" before unique objects, rivers (the Ganga), mountain ranges (the Himalayas), superlatives, musical instruments (play the harmonium), and parallel comparatives (The higher you climb, the cooler it gets). Omit articles before general abstract/material nouns (Gold is precious; Honesty is the best policy), games, and languages.",
                    traps = "• \"a European\" & \"a university\" (sound \"yoo\" = consonant).\n• \"some\" = affirmative/polite offers; \"any\" = negative & standard questions (Is there any milk?).\n• Few/Little (almost none) vs. A few/A little (some) vs. The few/The little (all that is available)."
                ),
                NoteSection(
                    heading = "3. हिंदी गद्य पाठ 5: रोज़ (सच्चिदानंद हीरानंद वात्स्यायन 'अज्ञेय')",
                    summary = "‘रोज़’ (1934) प्रयोगवाद के प्रवर्तक अज्ञेय (जन्म: 7 मार्च 1911, कुशीनगर) की प्रसिद्ध मनोवैज्ञानिक कहानी है। लेखक चार वर्ष बाद अपनी दूर की रिश्ते की बहन मालती से मिलने पहाड़ी गाँव जाते हैं। विवाह के बाद चुलबुली मालती का जीवन यांत्रिक और नीरस हो गया है। उसके पति महेश्वर सरकारी अस्पताल में डॉक्टर हैं जो प्रायः ‘गैंग्रीन’ (काँटा चुभने से सड़ने वाला घाव) का ऑपरेशन करते हैं। उनका छोटा रोगी बेटा टिटी है। दोपहर में पानी की प्रतीक्षा और घड़ी के घंटे गिनना मालती के एकाकीपन का प्रतीक है।",
                    traps = "• कहानी का पूर्व/मूल नाम: 'गैंग्रीन' (विपथगा संग्रह में संकलित)।\n• महेश्वर दोपहर को मालती के लिए क्या लाए? — आम (अखबार में लिपटे)।\n• अज्ञेय को ज्ञानपीठ पुरस्कार: 'कितनी नावों में कितनी बार' (1978)।\n• लेखक कितने वर्ष बाद मिले? — चार वर्ष बाद।"
                ),
                NoteSection(
                    heading = "4. हिंदी व्याकरण: विशेषण, उसके चार भेद एवं प्रविशेषण",
                    summary = "संज्ञा या सर्वनाम की विशेषता बताने वाले शब्द विशेषण कहलाते हैं। इसके 4 मुख्य भेद हैं: (1) गुणवाचक (काला घोड़ा, ईमानदार व्यक्ति), (2) संख्यावाचक — निश्चित (चार किताबें) व अनिश्चित (कुछ बच्चे), (3) परिमाणवाचक (माप-तौल) — निश्चित (दो किलो आम) व अनिश्चित (थोड़ा पानी), और (4) सार्वनामिक विशेषण (जब सर्वनाम संज्ञा से ठीक पहले आए: यह घर मेरा है)। विशेषण की भी विशेषता बताने वाले शब्द को प्रविशेषण कहते हैं (जैसे: \"कश्मीरी सेब सिंदूरी लाल होता है\" में 'सिंदूरी')।",
                    traps = "• माप-तौल (किलो, लीटर, मीटर) = परिमाणवाचक; गिनती = संख्यावाचक।\n• 'इक' प्रत्यय नियम: समाज + इक = सामाजिक; इतिहास + इक = ऐतिहासिक; दिन + इक = दैनिक।\n• सर्वनाम + तुरंत संज्ञा = सार्वनामिक विशेषण।"
                )
            )
        )
    )

    val initialDay5OmrSummary = OmrSummaryDoc(
        dayNumber = 5,
        totalScore = 85,
        coreScore = 35,
        englishScore = 36,
        hindiScore = 14
    )

    val initialDay5Slot4Drill = Slot4DrillDoc(
        dayNumber = 5,
        questions = listOf(
            Slot4Question("Q1 (2 Marks — Economics)", "Distinguish between Domestic Income (NDP_FC) and National Income (NNP_FC) and write the conversion formula linking the two."),
            Slot4Question("Q2 (2 Marks — Economics)", "State with a 1-line reason whether each is included or excluded: (a) Profits earned by a branch of State Bank of India in London — included in India's Domestic Territory? (b) Dividend paid to Indian shareholders vs. money remitted by a son working abroad — which one is included in India's National Income?"),
            Slot4Question("Q3 (5 Marks — Economics Numerical)", "Calculate Domestic Income (NDP_FC) and National Income (NNP_FC) from: GDP_MP = ₹8,500 cr, Consumption of Fixed Capital = ₹600 cr, Indirect Taxes = ₹750 cr, Subsidies = ₹250 cr, Factor income received from abroad = ₹300 cr, Factor income paid to abroad = ₹500 cr."),
            Slot4Question("Q4 (2 Marks — English Prose)", "How does Bertrand Russell contrast human care for the elderly with the behaviour of English robins in \"Ideas That Have Helped Mankind\"?"),
            Slot4Question("Q5 (3 Marks — English Grammar)", "Fill in the blanks (a / an / the / some / any / little / a little / the little): (a) He is ______ European tourist visiting Nalanda. (b) Is there ______ water left in the bottle? (c) She spent ______ money she had saved for her exams."),
            Slot4Question("Q6 (2 Marks — Hindi गद्य)", "अज्ञेय जी का जन्म कब हुआ था और उन्हें किस कृति के लिए भारतीय ज्ञानपीठ पुरस्कार मिला? साथ ही लिखिए कि 'रोज़' कहानी में महेश्वर दोपहर को मालती के लिए क्या लेकर आते हैं।"),
            Slot4Question("Q7 (3 Marks — Hindi व्याकरण)", "(a) 'समाज' और 'इतिहास' के शुद्ध विशेषण रूप लिखिए। (b) \"दो किलो आम\" और \"कुछ बच्चे\" — इन दोनों में विशेषण का सटीक भेद (उपभेद सहित) लिखिए।")
        ),
        evaluation = ""
    )

    val initialMistakes: List<Pair<String, MistakeTrapDoc>> = listOf(
        "m01" to MistakeTrapDoc(subject = "Economics", text = "SBI London branch is EXCLUDED from India's Domestic Territory (foreign branches of Indian banks belong to host country's domestic territory).", mastered = false),
        "m02" to MistakeTrapDoc(subject = "Economics", text = "Domestic Income is always NDP_FC (Net Domestic Product at Factor Cost), NOT GDP_MP.", mastered = false),
        "m03" to MistakeTrapDoc(subject = "Economics", text = "NFIA Sign Trap: Domestic → National means ADD NFIA. If NFIA is negative (e.g., -200), adding (-200) subtracts 200.", mastered = false),
        "m04" to MistakeTrapDoc(subject = "Economics", text = "Dividend paid to shareholders is a Factor Income (INCLUDED), whereas money remitted by a son abroad is a Transfer Income (EXCLUDED).", mastered = false),
        "m05" to MistakeTrapDoc(subject = "Economics", text = "If Real GDP rises while Nominal GDP stays constant, the general price level has DECREASED (Nominal = Real × Price Index / 100).", mastered = false),
        "m06" to MistakeTrapDoc(subject = "English", text = "Use \"any\" in standard interrogative & negative sentences (Is there any milk?); use \"some\" in affirmative sentences or polite offers.", mastered = false),
        "m07" to MistakeTrapDoc(subject = "English", text = "\"the little\" means \"not much, but all that is available\" (e.g., spent the little money he had saved).", mastered = false),
        "m08" to MistakeTrapDoc(subject = "English", text = "In \"Ideas That Have Helped Mankind\", Bertrand Russell notes that English robins peck an elderly robin to death (contrast with human old-age pensions).", mastered = false),
        "m09" to MistakeTrapDoc(subject = "English", text = "Use \"a European\" (NOT \"an\") because European begins with the consonant sound \"yoo\", just like \"a university\" and \"a useful book\".", mastered = false),
        "m10" to MistakeTrapDoc(subject = "Hindi", text = "माप-तौल (किलो, लीटर, मीटर) होने पर हमेशा परिमाणवाचक विशेषण होता है (जैसे: \"दो किलो आम\" = निश्चित परिमाणवाचक)।", mastered = false),
        "m11" to MistakeTrapDoc(subject = "Hindi", text = "अज्ञेय जी का जन्म 7 मार्च 1911 (कसया, कुशीनगर, उ.प्र.) को हुआ था। (23 सितंबर 1908 दिनकर जी का जन्मदिवस है)।", mastered = false),
        "m12" to MistakeTrapDoc(subject = "Hindi", text = "'रोज़' कहानी में महेश्वर दोपहर को मालती के लिए अखबार में लिपटे \"आम\" लेकर आते हैं (सेब नहीं)।", mastered = false),
        "m13" to MistakeTrapDoc(subject = "Hindi", text = "'इक' प्रत्यय जुड़ने पर प्रथम स्वर दीर्घ हो जाता है: समाज + इक = सामाजिक (समाजिक गलत है), इतिहास + इक = ऐतिहासिक।", mastered = false),
        "m14" to MistakeTrapDoc(subject = "Hindi", text = "अज्ञेय जी को \"कितनी नावों में कितनी बार\" के लिए भारतीय ज्ञानपीठ पुरस्कार (1978) मिला था।", mastered = false),
        "m15" to MistakeTrapDoc(subject = "Hindi", text = "\"कुछ बच्चे\" = अनिश्चित संख्यावाचक विशेषण (बच्चे गिने जा सकते हैं, पर संख्या निश्चित नहीं है)।", mastered = false)
    )

    const val WELCOME_COACH_MESSAGE =
        "Namaste! I am your **BSEB Class 12 Commerce AI Study Coach**. Ask me any doubt from Accountancy, Economics, BST, English, or Hindi — or ask for quick mnemonics and journal entry checks!"
}
