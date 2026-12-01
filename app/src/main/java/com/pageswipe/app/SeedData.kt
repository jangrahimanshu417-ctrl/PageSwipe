package com.pageswipe.app

object SeedLibrary {
    fun initialBooks(): List<BookItem> = listOf(
        BookItem(
            id = "dark-matter",
            title = "Dark Matter",
            author = "Blake Crouch",
            mood = "Tense Sci-Fi",
            themes = listOf("Sci-Fi", "Thriller", "Mind-Bending"),
            pacing = "Fast-Paced",
            idealCadence = "One Sitting / Vacation",
            pages = 342,
            tensionScore = 94,
            pacingScore = 96,
            status = "Completed",
            rating = 4.9f,
            currentChapter = 24,
            totalChapters = 24,
            synopsis = "Abducted into an alternate version of his own life, a physicist fights across parallel worlds to return to his family.",
            spoilerNote = "The box opens onto infinite branching versions of Jason himself converging on the same reality.",
            vibeQuotes = listOf(
                VibeQuote("Voice & Momentum", "Are you happy with your life? Those are the last words Jason Dessen hears before the world shifts."),
                VibeQuote("Core Premise", "Every path not taken becomes a corridor you have to survive."),
                VibeQuote("Aftertaste", "Breathless, propulsive, and fiercely human at its center.")
            )
        ),
        BookItem(
            id = "recursion",
            title = "Recursion",
            author = "Blake Crouch",
            mood = "Tense Sci-Fi",
            themes = listOf("Sci-Fi", "Thriller", "Mystery"),
            pacing = "Fast-Paced",
            idealCadence = "One Sitting / Vacation",
            pages = 329,
            tensionScore = 91,
            pacingScore = 93,
            status = "Unread",
            rating = 0f,
            currentChapter = 0,
            totalChapters = 26,
            synopsis = "False memories begin rewriting reality itself as a detective and a neuroscientist race against collapsing timelines.",
            spoilerNote = "Every activation of the memory chair creates overlapping dead timelines that bleed back into memory.",
            vibeQuotes = listOf(
                VibeQuote("Voice & Momentum", "Memory isn't a recording—it's the foundation holding the room together."),
                VibeQuote("Core Premise", "When the past rewrites itself, even grief becomes a moving target."),
                VibeQuote("Aftertaste", "High-velocity tension that rewards big weekend or vacation reading sweeps.")
            )
        ),
        BookItem(
            id = "verity",
            title = "Verity",
            author = "Colleen Hoover",
            mood = "Dark Thriller",
            themes = listOf("Psychological Thriller", "Mystery"),
            pacing = "Fast-Paced",
            idealCadence = "One Sitting / Vacation",
            pages = 336,
            tensionScore = 92,
            pacingScore = 90,
            status = "Completed",
            rating = 4.6f,
            currentChapter = 22,
            totalChapters = 22,
            synopsis = "Tasked with finishing an injured author's series, a writer uncovers an unfinished manuscript full of chilling confessions.",
            spoilerNote = "The hidden letter leaves ambiguous whether the manuscript was pure fiction or a genuine confession.",
            vibeQuotes = listOf(
                VibeQuote("Voice & Tone", "Some stories aren't written to entertain—they're written because keeping them quiet becomes unbearable."),
                VibeQuote("Core Premise", "Every page turns a quiet house into a room where nobody is telling the whole truth."),
                VibeQuote("Aftertaste", "A sharp, unsettling lingering question that stays long after the final chapter.")
            )
        ),
        BookItem(
            id = "stationery-shop",
            title = "The Stationery Shop of Tehran",
            author = "Marjan Kamali",
            mood = "Emotional Fiction",
            themes = listOf("Emotional", "Coming-of-Age", "Historical"),
            pacing = "Steady",
            idealCadence = "Chunks & Breaks",
            pages = 320,
            tensionScore = 58,
            pacingScore = 70,
            status = "Unread",
            rating = 0f,
            currentChapter = 0,
            totalChapters = 28,
            synopsis = "Separated by political upheaval in 1953 Tehran, two young lovers cross paths decades later to uncover what really happened.",
            spoilerNote = "The intercepted letters reveal the separation was orchestrated rather than a betrayal.",
            vibeQuotes = listOf(
                VibeQuote("Voice & Warmth", "In a quiet shop lined with fountain pens and ink, two lives learn the weight of a single afternoon."),
                VibeQuote("Core Premise", "Some unanswered questions travel across continents waiting for one honest conversation."),
                VibeQuote("Aftertaste", "Tender, deeply resonant, and lingering like a handwritten letter.")
            )
        ),
        BookItem(
            id = "lemon-trees",
            title = "As Long as the Lemon Trees Grow",
            author = "Zoulfa Katouh",
            mood = "Emotional Fiction",
            themes = listOf("Emotional", "Coming-of-Age"),
            pacing = "Steady",
            idealCadence = "Chunks & Breaks",
            pages = 432,
            tensionScore = 79,
            pacingScore = 75,
            status = "Unread",
            rating = 0f,
            currentChapter = 0,
            totalChapters = 30,
            synopsis = "A young pharmacy student volunteering at a hospital in Homs faces an agonizing choice between staying to help or fleeing for safety.",
            spoilerNote = "Khawla is revealed to be a trauma-induced hallucination guiding Salama toward survival.",
            vibeQuotes = listOf(
                VibeQuote("Voice & Heart", "Even in fractured streets, hope refuses to let go of its roots."),
                VibeQuote("Core Premise", "Every day asks what you owe the people around you versus the future you still hope to live."),
                VibeQuote("Aftertaste", "Emotionally unforgettable with vivid characters that stay with you.")
            )
        ),
        BookItem(
            id = "courage-disliked",
            title = "The Courage to Be Disliked",
            author = "Ichiro Kishimi & Fumitake Koga",
            mood = "Philosophy & Psychology",
            themes = listOf("Philosophy", "Psychology", "Leadership"),
            pacing = "Conversational",
            idealCadence = "Daily Short Chapters",
            pages = 288,
            tensionScore = 46,
            pacingScore = 78,
            status = "Completed",
            rating = 4.7f,
            currentChapter = 20,
            totalChapters = 20,
            synopsis = "Through a sharp dialogue on Adlerian psychology, a philosopher challenges a young man's assumptions about trauma, freedom, and approval.",
            spoilerNote = "Contribution to others without seeking recognition forms the core definition of happiness.",
            vibeQuotes = listOf(
                VibeQuote("Voice & Clarity", "Freedom is the ability to be disliked by other people."),
                VibeQuote("Core Premise", "Your past doesn't dictate your present—the meaning you assign to it does."),
                VibeQuote("Aftertaste", "Clear-headed, practical, and easy to digest in 20-minute daily chunks.")
            )
        ),
        BookItem(
            id = "palace-illusions",
            title = "The Palace of Illusions",
            author = "Chitra Banerjee Divakaruni",
            mood = "Mythological & Epic",
            themes = listOf("Mythology", "Emotional", "Coming-of-Age"),
            pacing = "Steady",
            idealCadence = "Chunks & Breaks",
            pages = 360,
            tensionScore = 74,
            pacingScore = 77,
            status = "Unread",
            rating = 0f,
            currentChapter = 0,
            totalChapters = 34,
            synopsis = "A vibrant retelling of the Mahabharata seen through the eyes of Panchaali—her pride, friendships, and private reckoning with destiny.",
            spoilerNote = "Her unspoken bond with Karna echoes until the final ascent at the end of the war.",
            vibeQuotes = listOf(
                VibeQuote("Voice & Poise", "Born from fire, she refuses to be a silent footnote in a war written by men."),
                VibeQuote("Core Premise", "Power, loyalty, and unspoken longing collide inside a palace built of illusion."),
                VibeQuote("Aftertaste", "Sweeping, intimate, and deeply human.")
            )
        )
    )

    // 100-card Calibration Deck generator for Reading DNA profiling
    fun calibrationDeck100(): List<CalibrationCard> {
        val base = listOf(
            CalibrationCard("c1", "Dark Matter", "Blake Crouch", "Sci-Fi Thriller", "Fast", "High", "Twisty", "A physicist wakes up in a life he never chose and has to fight his way back."),
            CalibrationCard("c2", "The Silent Patient", "Alex Michaelides", "Psychological Thriller", "Fast", "Medium", "Twisty", "A famous artist stops speaking after a murder, and one therapist obsesses over why."),
            CalibrationCard("c3", "The House in the Cerulean Sea", "T.J. Klune", "Warm Fantasy", "Steady", "High", "Low", "A by-the-book inspector visits an island of magical misfits and finds home."),
            CalibrationCard("c4", "The Courage to Be Disliked", "Kishimi & Koga", "Psychology & Philosophy", "Crisp", "Medium", "Low", "A sharp Socratic dialogue dismantling approval-seeking and past determinism."),
            CalibrationCard("c5", "The Family Upstairs", "Lisa Jewell", "Domestic Thriller", "Fast", "Medium", "Twisty", "An inherited Chelsea mansion hides three bodies and decades of secrets."),
            CalibrationCard("c6", "A Thousand Splendid Suns", "Khaled Hosseini", "Emotional Drama", "Steady", "High", "Medium", "Two generations of Afghan women form an unbreakable bond amid turmoil."),
            CalibrationCard("c7", "Extreme Ownership", "Jocko Willink", "Leadership", "Crisp", "Low", "Low", "High-stakes battlefield lessons translated into clear team accountability."),
            CalibrationCard("c8", "The Maidens", "Alex Michaelides", "Academic Mystery", "Fast", "Medium", "Twisty", "A secret society at Cambridge becomes the center of a ritualistic murder trail."),
            CalibrationCard("c9", "How to Kill Men and Get Away With It", "Bella Mackie", "Dark Satire Thriller", "Fast", "Low", "Twisty", "A sharp-tongued anti-heroine narrates her meticulous revenge spree."),
            CalibrationCard("c10", "The Difficulty of Being Good", "Gurcharan Das", "Moral Philosophy", "Steady", "Medium", "Low", "Dharma and real-world ethical dilemmas examined through the Mahabharata.")
        )
        val result = mutableListOf<CalibrationCard>()
        for (i in 0 until 100) {
            val template = base[i % base.size]
            val cycle = (i / base.size) + 1
            result.add(
                template.copy(
                    id = "cal-${i + 1}",
                    title = if (cycle == 1) template.title else "${template.title} · Archetype #$cycle"
                )
            )
        }
        return result
    }
}
