package com.example.data.model

/**
 * Optional clearly-labeled demo study worlds so Riccardo or his parent can test the full 3D Rome
 * transformation immediately before uploading real textbook photos or PDFs.
 * Always marked with sourceType = "DEMO_SAMPLE" and strictly separated from real uploaded materials.
 */
object DemoWorlds {
    fun ancientRomeSample(userId: String): StudyWorld = StudyWorld(
        userId = userId,
        title = "L'Antica Roma",
        subject = "Storia",
        worldArchetype = WorldArchetype.ANCIENT_HISTORY,
        primaryHex = "#E59A38",
        accentHex = "#38E8FF",
        summary = "Scopri come un piccolo villaggio sui sette colli divenne un grande impero grazie a strade lastricate, acquedotti, il Foro e il Colosseo.",
        sourceType = "DEMO_SAMPLE",
        sourcePageCount = 3,
        illegibleNotes = null,
        sections = listOf(
            StudySection(
                id = "sec_fondazione",
                title = "Le Origini sui Sette Colli",
                explanation = "Secondo la leggenda, Roma fu fondata nel 753 a.C. da Romolo sul colle Palatino, vicino al fiume Tevere. Gli storici sanno che i primi villaggi nacquero proprio lì perché il fiume offriva acqua e commercio, mentre i colli proteggevano dagli attacchi.",
                coreConcepts = listOf(
                    "Roma nacque lungo il fiume Tevere in una posizione strategica",
                    "I sette colli offrivano protezione naturale e terreno asciutto",
                    "La leggenda racconta dei gemelli Romolo e Remo"
                ),
                definitions = listOf(
                    "Colle Palatino: il primo dei sette colli su cui sorsero le capanne romane.",
                    "Monarchia: forma di governo guidata da un re (Roma ebbe sette re)."
                ),
                keywords = listOf("753 a.C.", "Romolo", "Tevere", "Sette Colli", "Monarchia"),
                examples = listOf("Proprio vicino all'Isola Tiberina era facile attraversare il fiume con merci come il sale."),
                datesAndFigures = listOf("753 a.C. — Fondazione leggendaria di Roma", "Romolo — Primo re di Roma"),
                causeEffect = listOf("Vicinanza al Tevere e ai colli → Commerci sicuri e rapida crescita della città"),
                curiosity = "La parola 'salario' viene dal sale, che nell'Antica Roma era preziosissimo per conservare i cibi!",
                summary = "Roma nacque nel 753 a.C. sul Palatino vicino al Tevere, unendo difesa naturale e scambi commerciali."
            ),
            StudySection(
                id = "sec_repubblica",
                title = "La Repubblica e la Società Romana",
                explanation = "Nel 509 a.C. i Romani cacciarono l'ultimo re e fondarono la Repubblica: il potere non era più di una sola persona ma dei cittadini eletti, dei Consoli e del Senato. La società era divisa tra Patrizi (ricchi proprietari) e Plebei (artigiani, contadini e mercanti).",
                coreConcepts = listOf(
                    "Il Senato era l'assemblea che prendeva le decisioni più importanti",
                    "Due Consoli guidavano la città e l'esercito per un anno",
                    "I Plebei lottarono per ottenere leggi scritte e i Tribuni della Plebe"
                ),
                definitions = listOf(
                    "Repubblica (Res Publica): 'cosa di tutti', governo senza re.",
                    "Patrizi e Plebei: le due grandi classi sociali dell'antica Roma."
                ),
                keywords = listOf("509 a.C.", "Repubblica", "Senato", "Consoli", "Patrizi", "Plebei"),
                examples = listOf("Le Leggi delle XII Tavole furono incise nel bronzo così tutti potevano conoscerle."),
                datesAndFigures = listOf("509 a.C. — Nascita della Repubblica Romana"),
                causeEffect = listOf("Proteste dei Plebei → Creazione dei Tribuni della Plebe e delle leggi scritte"),
                curiosity = "I Consoli erano sempre due così nessuno poteva comandare da solo come un re!",
                summary = "Dal 509 a.C. Roma divenne una Repubblica guidata da Senato e Consoli, dove Patrizi e Plebei cercarono nuovi equilibri."
            ),
            StudySection(
                id = "sec_ingegneria",
                title = "Strade, Acquedotti e Colosseo",
                explanation = "I Romani erano ingegneri straordinari. Costruirono strade dritte e resistenti che collegavano tutto l'Impero, enormi acquedotti ad archi per portare acqua fresca alle fontane e alle terme, e il Colosseo per gli spettacoli pubblici.",
                coreConcepts = listOf(
                    "Le strade romane erano costruite a strati di pietra per durare secoli",
                    "Gli acquedotti usavano una leggera pendenza e grandi archi per trasportare l'acqua",
                    "Il Foro era il cuore della vita politica, religiosa e commerciale"
                ),
                definitions = listOf(
                    "Acquedotto: grande canale su archi che portava acqua dalle sorgenti in città.",
                    "Foro Romano: la piazza principale dove si riunivano cittadini, mercanti e senatori."
                ),
                keywords = listOf("Acquedotti", "Strade Romane", "Arco", "Foro Romano", "Colosseo"),
                examples = listOf("La Via Appia collegava Roma al Sud Italia ed è ancora visibile oggi!"),
                datesAndFigures = listOf("80 d.C. — Inaugurazione del Colosseo (Anfiteatro Flavio)"),
                causeEffect = listOf("Rete di strade efficienti → Esercito, messaggeri e commerci viaggiavano velocissimi"),
                curiosity = "Il Colosseo aveva enormi tende chiamate 'velarium' che proteggevano gli spettatori dal sole!",
                summary = "L'arco, le strade lastricate, gli acquedotti e il Colosseo resero Roma una capitale moderna e potente."
            )
        ),
        conceptNodes = listOf(
            ConceptNode("n_root", "L'Antica Roma", 0, "", "Una delle civiltà più grandi della storia, nata sul Tevere e cresciuta in tutto il Mediterraneo.", "Da piccolo villaggio sui sette colli a grande Impero.", "🏛️"),
            ConceptNode("n_origini", "Origini (753 a.C.)", 1, "n_root", "Nata sul colle Palatino vicino al fiume Tevere, prima guidata da 7 re.", "La leggenda di Romolo e Remo.", "🐺"),
            ConceptNode("n_repubblica", "La Repubblica", 1, "n_root", "Dal 509 a.C. Roma è governata da Senato e due Consoli eletti.", "Res Publica significa cosa pubblica, di tutti.", "⚖️"),
            ConceptNode("n_ingegneria", "Opere e Ingegneria", 1, "n_root", "Strade, ponti, acquedotti e monumenti costruiti grazie all'arco romano.", "La Via Appia e gli acquedotti ad archi.", "🌉"),
            ConceptNode("n_societa", "Patrizi e Plebei", 2, "n_repubblica", "I Patrizi erano i ricchi nobili; i Plebei erano lavoratori che ottennero diritti e leggi scritte.", "Le Leggi delle XII Tavole nel Foro.", "📜"),
            ConceptNode("n_foro", "Il Foro Romano", 2, "n_ingegneria", "La piazza centrale di Roma con templi, mercati e tribunali.", "Il punto d'incontro quotidiano di tutti i Romani.", "🏺"),
            ConceptNode("n_colosseo", "Il Colosseo", 2, "n_ingegneria", "Il grande anfiteatro inaugurato nell'80 d.C. per gli spettacoli pubblici.", "Poteva ospitare oltre 50.000 spettatori.", "🏟️")
        ),
        conceptEdges = listOf(
            ConceptEdge("n_root", "n_origini", "nasce con"),
            ConceptEdge("n_root", "n_repubblica", "si evolve in"),
            ConceptEdge("n_root", "n_ingegneria", "costruisce"),
            ConceptEdge("n_repubblica", "n_societa", "divide"),
            ConceptEdge("n_ingegneria", "n_foro", "cuore cittadino"),
            ConceptEdge("n_ingegneria", "n_colosseo", "monumento simbolo")
        ),
        exercises = listOf(
            ExerciseItem(
                id = "ex_1",
                type = ExerciseType.OPEN_ANSWER,
                difficultyLevel = 2,
                topicTag = "Origini di Roma",
                prompt = "Perché i primi Romani scelsero di costruire i loro villaggi proprio sui sette colli vicino al fiume Tevere?",
                expectedAnswer = "Perché i colli li proteggevano dagli attacchi e dalle inondazioni, mentre il Tevere offriva acqua e una via per commerciare.",
                hint = "Pensa a due vantaggi: uno dato dalle colline e uno dato dal fiume!"
            ),
            ExerciseItem(
                id = "ex_2",
                type = ExerciseType.CAUSE_EFFECT,
                difficultyLevel = 3,
                topicTag = "La Repubblica",
                prompt = "Nella Repubblica Romana i Consoli erano sempre due e duravano solo un anno. Qual era lo scopo di questa regola?",
                expectedAnswer = "Evitare che una sola persona prendesse tutto il potere e diventasse di nuovo un re o un tiranno.",
                hint = "Ricorda perché i Romani avevano cacciato l'ultimo re nel 509 a.C."
            ),
            ExerciseItem(
                id = "ex_3",
                type = ExerciseType.FIND_ERROR,
                difficultyLevel = 2,
                topicTag = "Società Romana",
                prompt = "Trova l'errore in questa frase e riscrivila correttamente: «Nell'Antica Roma i Patrizi erano gli artigiani e i contadini poveri, mentre i Plebei erano i ricchi senatori».",
                expectedAnswer = "I ruoli sono invertiti: i Patrizi erano i ricchi proprietari e nobili, mentre i Plebei erano artigiani, contadini e mercanti.",
                hint = "Controlla chi erano davvero i Patrizi e chi erano i Plebei!"
            ),
            ExerciseItem(
                id = "ex_4",
                type = ExerciseType.SEQUENCE_ORDER,
                difficultyLevel = 1,
                topicTag = "Cronologia Romana",
                prompt = "Metti in ordine cronologico (dal più antico al più recente) questi eventi della storia romana:",
                options = listOf(
                    "Fondazione di Roma sul Palatino (753 a.C.)",
                    "Nascita della Repubblica Romana (509 a.C.)",
                    "Inaugurazione del Colosseo (80 d.C.)"
                ),
                expectedAnswer = "Fondazione di Roma sul Palatino (753 a.C.) -> Nascita della Repubblica Romana (509 a.C.) -> Inaugurazione del Colosseo (80 d.C.)",
                hint = "Ricorda che le date a.C. (avanti Cristo) scendono verso lo zero!"
            ),
            ExerciseItem(
                id = "ex_5",
                type = ExerciseType.EXPLAIN_OWN_WORDS,
                difficultyLevel = 4,
                topicTag = "Ingegneria Romana",
                prompt = "Spiega con parole tue come funzionavano gli acquedotti romani e perché migliorarono la vita in città.",
                expectedAnswer = "Gli acquedotti erano canali sostenuti da archi che sfruttavano una lieve pendenza per portare acqua fresca dalle sorgenti alle fontane e alle terme cittadine.",
                hint = "Immagina come faceva l'acqua a scorrere senza pompe elettriche!"
            )
        ),
        flashcards = listOf(
            FlashcardItem("fc_1", "In quale anno fu fondata Roma secondo la leggenda?", "Nel 753 a.C., da Romolo sul colle Palatino.", "Origini", "Ricorda: 7-5-3, Roma nacque sui 7 colli!"),
            FlashcardItem("fc_2", "Che cosa significa «Res Publica»?", "«Cosa pubblica», cioè uno Stato governato dai cittadini e non da un re.", "Repubblica", "Nata nel 509 a.C."),
            FlashcardItem("fc_3", "Qual era la differenza tra Patrizi e Plebei?", "I Patrizi erano i nobili ricchi; i Plebei erano artigiani, contadini e mercanti.", "Società", "Patrizi = padri nobili; Plebei = popolo lavoratore."),
            FlashcardItem("fc_4", "Cos'era il Foro Romano?", "La grande piazza centrale dove si svolgeva la vita politica, religiosa e commerciale.", "Città", "Era il cuore pulsante di tutta Roma."),
            FlashcardItem("fc_5", "A cosa servivano gli acquedotti romani?", "A portare acqua potabile dalle sorgenti fino alle fontane, alle case e alle terme.", "Ingegneria", "Usavano archi e pendenza naturale!")
        ),
        exploredZones = emptyList(),
        studiedSectionIds = emptyList(),
        masteryPercent = 0
    )
}
