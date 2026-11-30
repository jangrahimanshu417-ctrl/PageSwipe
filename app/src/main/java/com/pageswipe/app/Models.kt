package com.pageswipe.app

import android.content.Context
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

enum class BookThemeStyle(val label: String, val subtitle: String, val emoji: String) {
    FICTION_MAGIC("Fiction & Magic", "Wizarding worlds, fantasy quests & wonder", "✨"),
    THRILLERS_TWISTS("Thrillers & Twists", "Psychological suspense, locked rooms & fast hooks", "🔍"),
    EMOTIONAL_HISTORICAL("Emotional & Historical", "Deep human bonds, sweeping eras & heart", "🕯️"),
    LEADERSHIP_MIND("Leadership & Mind", "Strategy, psychology, habits & sharp ideas", "🧭"),
    SCIFI_BIG_IDEAS("Sci-Fi & Big Ideas", "Parallel realities, space survival & mind-benders", "🚀")
}

enum class AppVisualTheme(val label: String, val description: String) {
    CLEAN_MODERN("Clean & Modern", "Minimalist crisp book paper & calm contrast"),
    VINTAGE_STUDY("Vintage Study", "Aged gray vellum, brass lamp & vinyl record vibes"),
    CUSTOM_PHOTO("Create Your Own", "Use your own photo as the reading backdrop")
}

enum class ShelfVibe(val label: String, val shortBadge: String, val weight: Int) {
    UNRATED("Not rated yet", "Unrated", 0),
    LOVED("Loved it — couldn't put it down", "Loved It", 5),
    GOOD("Liked it — solid read", "Liked It", 2),
    TOO_SLOW("Too slow / Didn't click", "Too Slow", -4),
    WANT_TO_READ("Want to read", "Want to Read", 2)
}

enum class AppPhase {
    STYLE_AND_THEME_SETUP,
    TOP_100_CALIBRATION,
    MAIN_STUDIO
}

data class BookVolume(
    val id: String,
    val title: String,
    val author: String,
    val style: BookThemeStyle,
    val pacing: String,
    val pages: Int,
    val isbn: String = "",
    val customCoverUrl: String? = null,
    val bindingColor: Color = Color(0xFF17253B),
    val foilColor: Color = Color(0xFFE0B85A),
    val synopsis: String,
    val whyMatch: String = "",
    val opennessTrait: Int = 70,
    val cognitionTrait: Int = 70,
    val transportationTrait: Int = 75,
    val socialEmpathyTrait: Int = 70,
    val momentumTrait: Int = 80,
    val vibe: ShelfVibe = ShelfVibe.UNRATED,
    val isDismissed: Boolean = false,
    val completed: Boolean = false,
    val isUserAdded: Boolean = false
) {
    fun resolvedCoverUrl(): String? {
        if (!customCoverUrl.isNullOrBlank()) return customCoverUrl.replace("http://", "https://")
        if (isbn.isNotBlank()) return "https://covers.openlibrary.org/b/isbn/${isbn}-L.jpg?default=false"
        return null
    }
}

data class ReadingDnaSnapshot(
    val openness: Int,
    val needForCognition: Int,
    val narrativeTransportation: Int,
    val socialCognition: Int,
    val pacingMomentum: Int,
    val sampleSize: Int
) {
    companion object {
        val neutralBaseline = ReadingDnaSnapshot(
            openness = 50,
            needForCognition = 50,
            narrativeTransportation = 50,
            socialCognition = 50,
            pacingMomentum = 50,
            sampleSize = 0
        )
    }
}

data class ReadingPersonalityProfile(
    val archetypeTitle: String,
    val secondaryBlend: String,
    val scientificSummary: String,
    val readerInsight: String
)

object Top100Catalog {
    val allTop100Books: List<BookVolume> = listOf(
        // --- 1. FICTION & MAGIC (20) ---
        BookVolume("fm_1", "Harry Potter and the Sorcerer's Stone", "J.K. Rowling", BookThemeStyle.FICTION_MAGIC, "Fast & Enchanting", 309, "9780590353427",
            bindingColor = Color(0xFF4A151B), foilColor = Color(0xFFFCD34D),
            synopsis = "An orphaned boy discovers on his eleventh birthday that he is a wizard and enters Hogwarts School of Witchcraft and Wizardry.",
            whyMatch = "Rich magical world-building with immediate warmth and adventure.",
            opennessTrait = 85, cognitionTrait = 65, transportationTrait = 95, socialEmpathyTrait = 82, momentumTrait = 86),
        BookVolume("fm_2", "Harry Potter and the Prisoner of Azkaban", "J.K. Rowling", BookThemeStyle.FICTION_MAGIC, "Twisty & Magical", 435, "9780439136365",
            bindingColor = Color(0xFF1E293B), foilColor = Color(0xFF93C5FD),
            synopsis = "As an escaped prisoner hunts Harry, secrets about his parents' past and time-bending magic unravel at Hogwarts.",
            whyMatch = "Tight mystery plot woven inside a beloved magical universe.",
            opennessTrait = 86, cognitionTrait = 76, transportationTrait = 96, socialEmpathyTrait = 85, momentumTrait = 88),
        BookVolume("fm_3", "Harry Potter and the Goblet of Fire", "J.K. Rowling", BookThemeStyle.FICTION_MAGIC, "High-Stakes Magic", 734, "9780439139601",
            bindingColor = Color(0xFF14332A), foilColor = Color(0xFF6EE7B7),
            synopsis = "Harry is mysteriously entered into the perilous Triwizard Tournament as dark forces gather strength.",
            whyMatch = "High-stakes magical trials and escalating suspense.",
            opennessTrait = 87, cognitionTrait = 74, transportationTrait = 96, socialEmpathyTrait = 84, momentumTrait = 85),
        BookVolume("fm_4", "The Name of the Wind", "Patrick Rothfuss", BookThemeStyle.FICTION_MAGIC, "Lush & Lyrical", 662, "9780756404741",
            bindingColor = Color(0xFF3B1918), foilColor = Color(0xFFFDA4AF),
            synopsis = "A legendary wizard living incognito recounts his youth studying at the University and mastering the naming of things.",
            whyMatch = "Deeply immersive magic system and vivid storytelling.",
            opennessTrait = 92, cognitionTrait = 80, transportationTrait = 94, socialEmpathyTrait = 76, momentumTrait = 70),
        BookVolume("fm_5", "Mistborn: The Final Empire", "Brandon Sanderson", BookThemeStyle.FICTION_MAGIC, "Fast & Clever", 541, "9780765350381",
            bindingColor = Color(0xFF27272A), foilColor = Color(0xFFE4E4E7),
            synopsis = "In a world of ash and mist, a street thief discovers Allomancy—the magic of burning metals—and joins a heist to topple an immortal ruler.",
            whyMatch = "Rule-driven magic system paired with a fast heist plot.",
            opennessTrait = 88, cognitionTrait = 86, transportationTrait = 92, socialEmpathyTrait = 74, momentumTrait = 86),
        BookVolume("fm_6", "The House in the Cerulean Sea", "TJ Klune", BookThemeStyle.FICTION_MAGIC, "Warm & Heartfelt", 398, "9781250217288",
            bindingColor = Color(0xFF133844), foilColor = Color(0xFF67E8F9),
            synopsis = "A by-the-book caseworker inspects a classified island orphanage of magical youths and finds an unexpected home.",
            whyMatch = "Uplifting magical realism filled with warmth and found family.",
            opennessTrait = 84, cognitionTrait = 62, transportationTrait = 90, socialEmpathyTrait = 94, momentumTrait = 78),
        BookVolume("fm_7", "The Invisible Life of Addie LaRue", "V.E. Schwab", BookThemeStyle.FICTION_MAGIC, "Lush & Gripping", 448, "9780765387561",
            bindingColor = Color(0xFF28213A), foilColor = Color(0xFFD8B4FE),
            synopsis = "A young woman makes a Faustian bargain to live forever—cursed to be forgotten by everyone she meets until one man remembers.",
            whyMatch = "Romantic, high-concept magic across centuries.",
            opennessTrait = 90, cognitionTrait = 72, transportationTrait = 92, socialEmpathyTrait = 88, momentumTrait = 76),
        BookVolume("fm_8", "The Hobbit", "J.R.R. Tolkien", BookThemeStyle.FICTION_MAGIC, "Classic Quest", 310, "9780547928227",
            bindingColor = Color(0xFF163A24), foilColor = Color(0xFFFDE68A),
            synopsis = "Bilbo Baggins is swept from his cozy hobbit-hole into a quest with thirteen dwarves to reclaim a dragon-guarded mountain.",
            whyMatch = "Timeless adventure filled with riddles, rings, and wonder.",
            opennessTrait = 88, cognitionTrait = 68, transportationTrait = 94, socialEmpathyTrait = 78, momentumTrait = 80),
        BookVolume("fm_9", "Piranesi", "Susanna Clarke", BookThemeStyle.FICTION_MAGIC, "Mysterious & Crisp", 272, "9781635575637",
            bindingColor = Color(0xFF1B3A4B), foilColor = Color(0xFFBAE6FD),
            synopsis = "Piranesi inhabits an infinite labyrinth of marble halls and trapped oceans, slowly uncovering who he truly is.",
            whyMatch = "Short, atmospheric mystery-box fantasy.",
            opennessTrait = 95, cognitionTrait = 84, transportationTrait = 91, socialEmpathyTrait = 70, momentumTrait = 76),
        BookVolume("fm_10", "The Night Circus", "Erin Morgenstern", BookThemeStyle.FICTION_MAGIC, "Slow-Burn", 512, "9780307744432",
            bindingColor = Color(0xFF18181B), foilColor = Color(0xFFD4D4D8),
            synopsis = "A black-and-white magical circus opens only at night, staging a slow-unfolding duel between two young illusionists.",
            whyMatch = "Dreamy, slow-burn sensory fantasy.",
            opennessTrait = 91, cognitionTrait = 64, transportationTrait = 88, socialEmpathyTrait = 72, momentumTrait = 42),
        BookVolume("fm_11", "Circe", "Madeline Miller", BookThemeStyle.FICTION_MAGIC, "Mythic & Rich", 393, "9780316556347",
            bindingColor = Color(0xFF422006), foilColor = Color(0xFFFCD34D),
            synopsis = "Banished to a remote island, the witch Circe hones her craft of herbs and transformation while crossing paths with mortals and gods.",
            whyMatch = "Powerful mythological magic and personal resilience.",
            opennessTrait = 89, cognitionTrait = 74, transportationTrait = 92, socialEmpathyTrait = 86, momentumTrait = 75),
        BookVolume("fm_12", "The Magicians", "Lev Grossman", BookThemeStyle.FICTION_MAGIC, "Dark & Clever", 402, "9780452296299",
            bindingColor = Color(0xFF1E293B), foilColor = Color(0xFF7DD3FC),
            synopsis = "Quentin Coldwater is admitted to a secret upstate New York college of magic, discovering that fantasy worlds carry real danger.",
            whyMatch = "Modern, sharper take on wizarding schools.",
            opennessTrait = 88, cognitionTrait = 82, transportationTrait = 86, socialEmpathyTrait = 74, momentumTrait = 78),
        BookVolume("fm_13", "A Darker Shade of Magic", "V.E. Schwab", BookThemeStyle.FICTION_MAGIC, "Fast & Swashbuckling", 400, "9780765376459",
            bindingColor = Color(0xFF4C0519), foilColor = Color(0xFFFDA4AF),
            synopsis = "Kell is one of the last travelers able to step between parallel Londons—until a forbidden black stone pulls him into peril.",
            whyMatch = "Parallel magical worlds with brisk pacing.",
            opennessTrait = 89, cognitionTrait = 75, transportationTrait = 92, socialEmpathyTrait = 76, momentumTrait = 86),
        BookVolume("fm_14", "The Ocean at the End of the Lane", "Neil Gaiman", BookThemeStyle.FICTION_MAGIC, "Short & Haunting", 181, "9780062255655",
            bindingColor = Color(0xFF172554), foilColor = Color(0xFF93C5FD),
            synopsis = "A man returns to his childhood home and remembers the ancient magic and strange neighbors who protected him at age seven.",
            whyMatch = "Compact, haunting fairytale you can finish in a weekend.",
            opennessTrait = 92, cognitionTrait = 74, transportationTrait = 93, socialEmpathyTrait = 84, momentumTrait = 82),
        BookVolume("fm_15", "Stardust", "Neil Gaiman", BookThemeStyle.FICTION_MAGIC, "Charming & Swift", 248, "9780061689246",
            bindingColor = Color(0xFF2E1065), foilColor = Color(0xFFE9D5FF),
            synopsis = "To win his true love's hand, young Tristran crosses a stone wall into Faerie to retrieve a fallen star.",
            whyMatch = "Witty, fast-moving romantic fairytale.",
            opennessTrait = 88, cognitionTrait = 66, transportationTrait = 91, socialEmpathyTrait = 80, momentumTrait = 84),
        BookVolume("fm_16", "The Priory of the Orange Tree", "Samantha Shannon", BookThemeStyle.FICTION_MAGIC, "Epic & Sweeping", 848, "9781635570298",
            bindingColor = Color(0xFF7C2D12), foilColor = Color(0xFFFED7AA),
            synopsis = "A divided world of dragon-riders and mages must unite before an ancient fire-breathing threat awakens.",
            whyMatch = "Grand-scale high fantasy with dragons and court intrigue.",
            opennessTrait = 90, cognitionTrait = 78, transportationTrait = 92, socialEmpathyTrait = 82, momentumTrait = 68),
        BookVolume("fm_17", "Six of Crows", "Leigh Bardugo", BookThemeStyle.FICTION_MAGIC, "Breakneck Heist", 465, "9781627792127",
            bindingColor = Color(0xFF111827), foilColor = Color(0xFFFBBF24),
            synopsis = "Six outcasts with magical and street skills attempt an impossible break-in at the world's most secure fortress.",
            whyMatch = "Fast, clever heist energy with sharp banter.",
            opennessTrait = 86, cognitionTrait = 82, transportationTrait = 93, socialEmpathyTrait = 86, momentumTrait = 92),
        BookVolume("fm_18", "The Bear and the Nightingale", "Katherine Arden", BookThemeStyle.FICTION_MAGIC, "Folklore & Winter", 323, "9781101885932",
            bindingColor = Color(0xFF0F172A), foilColor = Color(0xFFBAE6FD),
            synopsis = "In medieval Russia, a fearless girl who sees household spirits must defend her village from dark frost magic.",
            whyMatch = "Atmospheric Slavic folklore and brave heroine.",
            opennessTrait = 90, cognitionTrait = 72, transportationTrait = 91, socialEmpathyTrait = 82, momentumTrait = 74),
        BookVolume("fm_19", "Good Omens", "Terry Pratchett & Neil Gaiman", BookThemeStyle.FICTION_MAGIC, "Witty & Brisk", 432, "9780060853983",
            bindingColor = Color(0xFF3F3F46), foilColor = Color(0xFFFDE047),
            synopsis = "An angel and a demon who have grown fond of Earth team up to misplace the Antichrist and stop Armageddon.",
            whyMatch = "Sharp British humor blended with supernatural chaos.",
            opennessTrait = 91, cognitionTrait = 80, transportationTrait = 88, socialEmpathyTrait = 78, momentumTrait = 84),
        BookVolume("fm_20", "The Midnight Library", "Matt Haig", BookThemeStyle.FICTION_MAGIC, "Reflective & Fast", 304, "9780525559474",
            bindingColor = Color(0xFF162436), foilColor = Color(0xFF93C5FD),
            synopsis = "Between life and death, Nora enters a magical library where every book lets her experience another life she could have lived.",
            whyMatch = "Accessible speculative premise with fast chapters.",
            opennessTrait = 84, cognitionTrait = 70, transportationTrait = 87, socialEmpathyTrait = 88, momentumTrait = 84),

        // --- 2. THRILLERS & TWISTS (20) ---
        BookVolume("tt_1", "The Silent Patient", "Alex Michaelides", BookThemeStyle.THRILLERS_TWISTS, "Sharp & Twisty", 336, "9781250301697",
            bindingColor = Color(0xFF4C1420), foilColor = Color(0xFFFDA4AF),
            synopsis = "A famous painter shoots her husband five times and never speaks again—until a forensic therapist becomes obsessed with her motive.",
            whyMatch = "Razor-sharp psychological mystery with a standout twist.",
            opennessTrait = 76, cognitionTrait = 86, transportationTrait = 92, socialEmpathyTrait = 88, momentumTrait = 92),
        BookVolume("tt_2", "The Housemaid", "Freida McFadden", BookThemeStyle.THRILLERS_TWISTS, "Bingeable", 338, "9781538742570",
            bindingColor = Color(0xFF3E101D), foilColor = Color(0xFFFBCFE8),
            synopsis = "Millie accepts a live-in housemaid job for a wealthy family, only to realize the locked attic door hides sinister secrets.",
            whyMatch = "Ultra-fast chapters and addictive domestic suspense.",
            opennessTrait = 72, cognitionTrait = 78, transportationTrait = 91, socialEmpathyTrait = 84, momentumTrait = 96),
        BookVolume("tt_3", "Verity", "Colleen Hoover", BookThemeStyle.THRILLERS_TWISTS, "Bingeable", 336, "9781538724736",
            bindingColor = Color(0xFF3B1224), foilColor = Color(0xFFFDA4AF),
            synopsis = "Hired to complete an injured author's bestselling series, Lowen discovers a chilling unfinished autobiography in the study.",
            whyMatch = "Relentless page-turner with dark psychological hooks.",
            opennessTrait = 74, cognitionTrait = 78, transportationTrait = 93, socialEmpathyTrait = 85, momentumTrait = 95),
        BookVolume("tt_4", "Gone Girl", "Gillian Flynn", BookThemeStyle.THRILLERS_TWISTS, "Sharp & Twisty", 432, "9780307588371",
            bindingColor = Color(0xFF3B1518), foilColor = Color(0xFFFCA5A5),
            synopsis = "When Amy Dunne vanishes on her fifth wedding anniversary, every clue points toward her husband—until the narrative flips.",
            whyMatch = "Masterclass in unreliable narrators and mid-book reversals.",
            opennessTrait = 80, cognitionTrait = 88, transportationTrait = 92, socialEmpathyTrait = 90, momentumTrait = 90),
        BookVolume("tt_5", "The Family Upstairs", "Lisa Jewell", BookThemeStyle.THRILLERS_TWISTS, "Bingeable", 352, "9781501190100",
            bindingColor = Color(0xFF2D1B36), foilColor = Color(0xFFE9D5FF),
            synopsis = "Inheriting a Chelsea mansion on her 25th birthday unlocks the dark cult history of the babies found inside years earlier.",
            whyMatch = "Layered domestic mystery with gripping dual timelines.",
            opennessTrait = 78, cognitionTrait = 82, transportationTrait = 90, socialEmpathyTrait = 86, momentumTrait = 89),
        BookVolume("tt_6", "Behind Closed Doors", "B.A. Paris", BookThemeStyle.THRILLERS_TWISTS, "Breakneck", 304, "9781250132369",
            bindingColor = Color(0xFF3F1D18), foilColor = Color(0xFFFED7AA),
            synopsis = "Jack and Grace appear to be the perfect couple—until you notice Grace never answers a phone and the bedroom windows have bars.",
            whyMatch = "High-tension psychological suspense you can finish in two sittings.",
            opennessTrait = 72, cognitionTrait = 76, transportationTrait = 92, socialEmpathyTrait = 84, momentumTrait = 96),
        BookVolume("tt_7", "The Girl on the Train", "Paula Hawkins", BookThemeStyle.THRILLERS_TWISTS, "Sharp & Twisty", 336, "9781594634024",
            bindingColor = Color(0xFF1F2937), foilColor = Color(0xFFE5E7EB),
            synopsis = "Watching a seemingly golden couple from her commuter train each morning pulls Rachel into a missing-person investigation.",
            whyMatch = "Fractured memory and unreliable viewpoints that keep you guessing.",
            opennessTrait = 75, cognitionTrait = 82, transportationTrait = 89, socialEmpathyTrait = 86, momentumTrait = 88),
        BookVolume("tt_8", "Sometimes I Lie", "Alice Feeney", BookThemeStyle.THRILLERS_TWISTS, "Sharp & Twisty", 387, "9781250144843",
            bindingColor = Color(0xFF3A1829), foilColor = Color(0xFFF9A8D4),
            synopsis = "Amber is in a coma: she can't move or speak, she hears everything around her, and she suspects her husband is hiding the truth.",
            whyMatch = "Claustrophobic twist thriller with clever misdirection.",
            opennessTrait = 78, cognitionTrait = 85, transportationTrait = 90, socialEmpathyTrait = 84, momentumTrait = 90),
        BookVolume("tt_9", "The Maidens", "Alex Michaelides", BookThemeStyle.THRILLERS_TWISTS, "Sharp & Twisty", 352, "9781250304452",
            bindingColor = Color(0xFF2A193D), foilColor = Color(0xFFC4B5FD),
            synopsis = "At Cambridge University, a group therapist investigates a secret society of students linked to ritualistic murders.",
            whyMatch = "Academic mystery with short chapters and a twist finale.",
            opennessTrait = 78, cognitionTrait = 84, transportationTrait = 88, socialEmpathyTrait = 86, momentumTrait = 88),
        BookVolume("tt_10", "The Guest List", "Lucy Foley", BookThemeStyle.THRILLERS_TWISTS, "Bingeable", 320, "9780062868930",
            bindingColor = Color(0xFF1C2D3A), foilColor = Color(0xFFBAE6FD),
            synopsis = "A storm cuts off a remote Irish island during a celebrity wedding—and one guest turns up dead.",
            whyMatch = "Classic locked-island whodunit with fast alternating chapters.",
            opennessTrait = 74, cognitionTrait = 80, transportationTrait = 90, socialEmpathyTrait = 84, momentumTrait = 92),
        BookVolume("tt_11", "Sharp Objects", "Gillian Flynn", BookThemeStyle.THRILLERS_TWISTS, "Dark & Intense", 254, "9780307341556",
            bindingColor = Color(0xFF421824), foilColor = Color(0xFFFBCFE8),
            synopsis = "A reporter returns to her Missouri hometown to cover two murders and confronts her own family's psychological ghosts.",
            whyMatch = "Compact, razor-edged psychological noir.",
            opennessTrait = 80, cognitionTrait = 85, transportationTrait = 90, socialEmpathyTrait = 88, momentumTrait = 88),
        BookVolume("tt_12", "The Couple Next Door", "Shari Lapena", BookThemeStyle.THRILLERS_TWISTS, "Breakneck", 320, "9780735221086",
            bindingColor = Color(0xFF3B1A26), foilColor = Color(0xFFFDA4AF),
            synopsis = "When a baby vanishes during a dinner party next door, every neighbor's alibi begins to crack.",
            whyMatch = "Rapid-fire domestic twists on nearly every page.",
            opennessTrait = 70, cognitionTrait = 78, transportationTrait = 89, socialEmpathyTrait = 82, momentumTrait = 95),
        BookVolume("tt_13", "The Woman in the Window", "A.J. Finn", BookThemeStyle.THRILLERS_TWISTS, "Hitchcockian", 429, "9780062678416",
            bindingColor = Color(0xFF1E293B), foilColor = Color(0xFF93C5FD),
            synopsis = "An agoraphobic child psychologist spies on her new neighbors across the street and witnesses something she wasn't meant to see.",
            whyMatch = "Classic Rear-Window suspense with unreliable perception.",
            opennessTrait = 76, cognitionTrait = 82, transportationTrait = 90, socialEmpathyTrait = 84, momentumTrait = 86),
        BookVolume("tt_14", "And Then There Were None", "Agatha Christie", BookThemeStyle.THRILLERS_TWISTS, "Masterpiece Mystery", 272, "9780062073488",
            bindingColor = Color(0xFF18181B), foilColor = Color(0xFFFDE047),
            synopsis = "Ten strangers lured to an isolated island mansion are accused of past crimes—and eliminated one by one.",
            whyMatch = "The blueprint for every locked-room thriller ever written.",
            opennessTrait = 80, cognitionTrait = 90, transportationTrait = 92, socialEmpathyTrait = 80, momentumTrait = 92),
        BookVolume("tt_15", "The Murder of Roger Ackroyd", "Agatha Christie", BookThemeStyle.THRILLERS_TWISTS, "Genius Twist", 288, "9780062073563",
            bindingColor = Color(0xFF292524), foilColor = Color(0xFFFCD34D),
            synopsis = "Hercule Poirot comes out of retirement in an English village to solve a blackmail-driven murder with one of mystery fiction's boldest twists.",
            whyMatch = "Unmatched puzzle-box detective craft.",
            opennessTrait = 80, cognitionTrait = 92, transportationTrait = 89, socialEmpathyTrait = 82, momentumTrait = 86),
        BookVolume("tt_16", "Rock Paper Scissors", "Alice Feeney", BookThemeStyle.THRILLERS_TWISTS, "Twisty Weekend", 304, "9781250266101",
            bindingColor = Color(0xFF1E1B4B), foilColor = Color(0xFFC4B5FD),
            synopsis = "A workaholic screenwriter and his wife win a weekend getaway to a remote Scottish chapel—where neither is who they claim.",
            whyMatch = "Snowbound isolation and clever anniversary secrets.",
            opennessTrait = 76, cognitionTrait = 84, transportationTrait = 90, socialEmpathyTrait = 84, momentumTrait = 90),
        BookVolume("tt_17", "The Push", "Ashley Audrain", BookThemeStyle.THRILLERS_TWISTS, "Gripping Drama", 307, "9781984881663",
            bindingColor = Color(0xFF450A0A), foilColor = Color(0xFFFCA5A5),
            synopsis = "A tense psychological portrait of motherhood as Blythe begins to suspect something is deeply wrong with her young daughter.",
            whyMatch = "Visceral, fast-moving emotional thriller.",
            opennessTrait = 78, cognitionTrait = 80, transportationTrait = 91, socialEmpathyTrait = 92, momentumTrait = 90),
        BookVolume("tt_18", "The Thursday Murder Club", "Richard Osman", BookThemeStyle.THRILLERS_TWISTS, "Clever & Warm", 382, "9781984880987",
            bindingColor = Color(0xFF14532D), foilColor = Color(0xFFBBF7D0),
            synopsis = "Four spirited retirees in a peaceful English village meet weekly to investigate unsolved murders—until a real one lands on their doorstep.",
            whyMatch = "Witty, warm mystery with sharp deduction.",
            opennessTrait = 78, cognitionTrait = 82, transportationTrait = 88, socialEmpathyTrait = 90, momentumTrait = 84),
        BookVolume("tt_19", "Da Vinci Code", "Dan Brown", BookThemeStyle.THRILLERS_TWISTS, "Breakneck", 489, "9780307474278",
            bindingColor = Color(0xFF422006), foilColor = Color(0xFFFDE68A),
            synopsis = "A midnight murder inside the Louvre launches symbologist Robert Langdon on a code-breaking race across Paris and London.",
            whyMatch = "Short cliffhanger chapters and non-stop puzzle momentum.",
            opennessTrait = 82, cognitionTrait = 84, transportationTrait = 91, socialEmpathyTrait = 70, momentumTrait = 96),
        BookVolume("tt_20", "How to Kill Men and Get Away With It", "Katy Brent", BookThemeStyle.THRILLERS_TWISTS, "Darkly Funny", 352, "9780008548360",
            bindingColor = Color(0xFF4C0519), foilColor = Color(0xFFFBCFE8),
            synopsis = "A darkly comedic thriller following an influencer who accidentally becomes a vigilante serial killer and has to cover her tracks.",
            whyMatch = "Sharp, irreverent dark humor with brisk pacing.",
            opennessTrait = 82, cognitionTrait = 76, transportationTrait = 89, socialEmpathyTrait = 80, momentumTrait = 92),

        // --- 3. EMOTIONAL & HISTORICAL (20) ---
        BookVolume("eh_1", "The Stationery Shop of Tehran", "Marjan Kamali", BookThemeStyle.EMOTIONAL_HISTORICAL, "Rich & Heartfelt", 320, "9781489293572",
            bindingColor = Color(0xFF4A2B12), foilColor = Color(0xFFFCD34D),
            synopsis = "Separated on the eve of their marriage during the 1953 coup in Tehran, Roya and Bahman reunite sixty years later.",
            whyMatch = "Tender, unforgettable story of lost love and resilience.",
            opennessTrait = 82, cognitionTrait = 68, transportationTrait = 92, socialEmpathyTrait = 96, momentumTrait = 80),
        BookVolume("eh_2", "As Long as the Lemon Trees Grow", "Zoulfa Katouh", BookThemeStyle.EMOTIONAL_HISTORICAL, "Sweeping & Moving", 432, "9780316351393",
            bindingColor = Color(0xFF3D2912), foilColor = Color(0xFFFDE68A),
            synopsis = "In war-torn Homs, a young pharmacy student torn between duty and survival meets a boy fighting to keep hope alive.",
            whyMatch = "Deeply moving emotional stakes with vivid humanity.",
            opennessTrait = 84, cognitionTrait = 70, transportationTrait = 94, socialEmpathyTrait = 96, momentumTrait = 84),
        BookVolume("eh_3", "A Thousand Splendid Suns", "Khaled Hosseini", BookThemeStyle.EMOTIONAL_HISTORICAL, "Sweeping & Moving", 384, "9781594483851",
            bindingColor = Color(0xFF4A2518), foilColor = Color(0xFFFDE68A),
            synopsis = "Two generations of Afghan women form an unbreakable bond across three decades of upheaval, sacrifice, and courage.",
            whyMatch = "Profound emotional power and unforgettable characters.",
            opennessTrait = 82, cognitionTrait = 72, transportationTrait = 95, socialEmpathyTrait = 98, momentumTrait = 84),
        BookVolume("eh_4", "The Kite Runner", "Khaled Hosseini", BookThemeStyle.EMOTIONAL_HISTORICAL, "Sweeping & Moving", 371, "9781594631931",
            bindingColor = Color(0xFF1E3A5F), foilColor = Color(0xFF93C5FD),
            synopsis = "A haunting story of childhood friendship, betrayal, and a decades-long journey toward redemption across Kabul and California.",
            whyMatch = "Gripping emotional momentum that stays with you for years.",
            opennessTrait = 82, cognitionTrait = 74, transportationTrait = 94, socialEmpathyTrait = 96, momentumTrait = 86),
        BookVolume("eh_5", "The Shadow of the Wind", "Carlos Ruiz Zafón", BookThemeStyle.EMOTIONAL_HISTORICAL, "Lush & Gripping", 487, "9780143034902",
            bindingColor = Color(0xFF382414), foilColor = Color(0xFFFCD34D),
            synopsis = "In 1945 Barcelona, young Daniel selects a mysterious novel in the Cemetery of Forgotten Books and uncovers a labyrinth of love and tragedy.",
            whyMatch = "Blends gothic mystery with rich post-war emotional drama.",
            opennessTrait = 88, cognitionTrait = 80, transportationTrait = 94, socialEmpathyTrait = 90, momentumTrait = 82),
        BookVolume("eh_6", "The Nightingale", "Kristin Hannah", BookThemeStyle.EMOTIONAL_HISTORICAL, "Lush & Gripping", 440, "9780312577223",
            bindingColor = Color(0xFF2B2338), foilColor = Color(0xFFE9D5FF),
            synopsis = "Two estranged sisters in Nazi-occupied France take vastly different paths of courage and resistance to survive.",
            whyMatch = "High-stakes wartime drama with powerful sisterhood arcs.",
            opennessTrait = 80, cognitionTrait = 72, transportationTrait = 94, socialEmpathyTrait = 95, momentumTrait = 86),
        BookVolume("eh_7", "All the Light We Cannot See", "Anthony Doerr", BookThemeStyle.EMOTIONAL_HISTORICAL, "Poetic & Sweeping", 531, "9781501173219",
            bindingColor = Color(0xFF1E293B), foilColor = Color(0xFFBAE6FD),
            synopsis = "The paths of a blind French girl and a gifted German orphan boy collide in occupied Saint-Malo during World War II.",
            whyMatch = "Short, luminous chapters weaving fate and empathy.",
            opennessTrait = 86, cognitionTrait = 76, transportationTrait = 93, socialEmpathyTrait = 94, momentumTrait = 78),
        BookVolume("eh_8", "The Book Thief", "Markus Zusak", BookThemeStyle.EMOTIONAL_HISTORICAL, "Heartbreaking & Vivid", 552, "9780375842207",
            bindingColor = Color(0xFF27272A), foilColor = Color(0xFFFCA5A5),
            synopsis = "Narrated by Death, young Liesel steals books in 1939 Germany and shares their words with neighbors and a hidden Jewish boxer.",
            whyMatch = "Unforgettable voice celebrating the saving power of stories.",
            opennessTrait = 88, cognitionTrait = 76, transportationTrait = 94, socialEmpathyTrait = 96, momentumTrait = 78),
        BookVolume("eh_9", "The Palace of Illusions", "Chitra Banerjee Divakaruni", BookThemeStyle.EMOTIONAL_HISTORICAL, "Mythic & Intimate", 360, "9780307455925",
            bindingColor = Color(0xFF4C1D95), foilColor = Color(0xFFFDE68A),
            synopsis = "The Mahabharata retold through the eyes of Panchaali—her fiery birth, complex marriages, friendships, and role in a world-altering war.",
            whyMatch = "Intimate psychological reimagining of an epic classic.",
            opennessTrait = 88, cognitionTrait = 78, transportationTrait = 92, socialEmpathyTrait = 94, momentumTrait = 82),
        BookVolume("eh_10", "The Forest of Enchantments", "Chitra Banerjee Divakaruni", BookThemeStyle.EMOTIONAL_HISTORICAL, "Poignant & Strong", 368, "9789353025984",
            bindingColor = Color(0xFF14532D), foilColor = Color(0xFFBBF7D0),
            synopsis = "Sita writes her own story of the Ramayana, illuminating duty, love, exile, and quiet strength.",
            whyMatch = "Deeply empathetic voice bringing fresh perspective to timeless myth.",
            opennessTrait = 86, cognitionTrait = 76, transportationTrait = 91, socialEmpathyTrait = 95, momentumTrait = 80),
        BookVolume("eh_11", "The Seven Husbands of Evelyn Hugo", "Taylor Jenkins Reid", BookThemeStyle.EMOTIONAL_HISTORICAL, "Glamorous & Gripping", 389, "9781501161933",
            bindingColor = Color(0xFF064E3B), foilColor = Color(0xFF6EE7B7),
            synopsis = "Reclusive Old Hollywood icon Evelyn Hugo finally tells her life story to an unknown magazine reporter—revealing a shocking tie.",
            whyMatch = "Addictive storytelling with sharp emotional turns.",
            opennessTrait = 80, cognitionTrait = 72, transportationTrait = 93, socialEmpathyTrait = 92, momentumTrait = 90),
        BookVolume("eh_12", "Pachinko", "Min Jin Lee", BookThemeStyle.EMOTIONAL_HISTORICAL, "Multi-Generational", 490, "9781455563920",
            bindingColor = Color(0xFF1E3A8A), foilColor = Color(0xFF93C5FD),
            synopsis = "Across four generations in 20th-century Korea and Japan, one family endures exile, sacrifice, and quiet triumph.",
            whyMatch = "Sweeping human saga rooted in dignity and perseverance.",
            opennessTrait = 84, cognitionTrait = 76, transportationTrait = 91, socialEmpathyTrait = 95, momentumTrait = 76),
        BookVolume("eh_13", "A Man Called Ove", "Fredrik Backman", BookThemeStyle.EMOTIONAL_HISTORICAL, "Warm & Witty", 337, "9781476738024",
            bindingColor = Color(0xFF472118), foilColor = Color(0xFFFCA5A5),
            synopsis = "A grumpy widower's rigid daily inspection routine is dismantled when a boisterous young family moves in next door.",
            whyMatch = "Laugh-out-loud warmth paired with genuine heartbreak.",
            opennessTrait = 78, cognitionTrait = 66, transportationTrait = 90, socialEmpathyTrait = 96, momentumTrait = 84),
        BookVolume("eh_14", "The Song of Achilles", "Madeline Miller", BookThemeStyle.EMOTIONAL_HISTORICAL, "Lyrical & Moving", 378, "9780062060624",
            bindingColor = Color(0xFF365314), foilColor = Color(0xFFFEF08A),
            synopsis = "Told by Patroclus, the devotion between an exiled prince and the golden warrior Achilles unfolds toward the Trojan War.",
            whyMatch = "Passionate, devastating retelling of Greek legend.",
            opennessTrait = 86, cognitionTrait = 72, transportationTrait = 94, socialEmpathyTrait = 95, momentumTrait = 80),
        BookVolume("eh_15", "Before We Were Strangers", "Renée Carlino", BookThemeStyle.EMOTIONAL_HISTORICAL, "Heartfelt & Brisk", 336, "9781501105777",
            bindingColor = Color(0xFF3F2329), foilColor = Color(0xFFFDA4AF),
            synopsis = "Fifteen years after losing touch in New York, two former lovers reconnect through a missed-connection ad.",
            whyMatch = "Bittersweet second-chance story with brisk chapters.",
            opennessTrait = 76, cognitionTrait = 62, transportationTrait = 88, socialEmpathyTrait = 92, momentumTrait = 86),
        BookVolume("eh_16", "Never Let Me Go", "Kazuo Ishiguro", BookThemeStyle.EMOTIONAL_HISTORICAL, "Haunting & Subtle", 288, "9781400078776",
            bindingColor = Color(0xFF2C2638), foilColor = Color(0xFFD8B4FE),
            synopsis = "Former students of an idyllic English boarding school piece together the quiet, unsettling truth of their purpose.",
            whyMatch = "Quietly devastating exploration of memory and humanity.",
            opennessTrait = 88, cognitionTrait = 82, transportationTrait = 90, socialEmpathyTrait = 94, momentumTrait = 72),
        BookVolume("eh_17", "The Alchemist", "Paulo Coelho", BookThemeStyle.EMOTIONAL_HISTORICAL, "Fable & Soul", 208, "9780062315007",
            bindingColor = Color(0xFF4A3114), foilColor = Color(0xFFFDE68A),
            synopsis = "An Andalusian shepherd journeys to the Egyptian pyramids in search of treasure and discovers his Personal Legend.",
            whyMatch = "Short, timeless parable about purpose and listening to your heart.",
            opennessTrait = 84, cognitionTrait = 68, transportationTrait = 86, socialEmpathyTrait = 84, momentumTrait = 86),
        BookVolume("eh_18", "Where the Crawdads Sing", "Delia Owens", BookThemeStyle.EMOTIONAL_HISTORICAL, "Atmospheric Mystery", 384, "9780735219090",
            bindingColor = Color(0xFF14532D), foilColor = Color(0xFFBAE6FD),
            synopsis = "Raised alone in the North Carolina marshes, Kya becomes a suspect when a local town golden boy is found dead.",
            whyMatch = "Combines coming-of-age solitude with a courtroom mystery.",
            opennessTrait = 82, cognitionTrait = 74, transportationTrait = 91, socialEmpathyTrait = 88, momentumTrait = 80),
        BookVolume("eh_19", "Eleanor Oliphant Is Completely Fine", "Gail Honeyman", BookThemeStyle.EMOTIONAL_HISTORICAL, "Quirky & Touching", 336, "9780735220690",
            bindingColor = Color(0xFF1E3A8A), foilColor = Color(0xFFFDE047),
            synopsis = "Socially awkward Eleanor lives by a strict schedule until a small act of kindness cracks open her lonely world.",
            whyMatch = "Compassionate, humorous portrait of healing and connection.",
            opennessTrait = 80, cognitionTrait = 72, transportationTrait = 89, socialEmpathyTrait = 95, momentumTrait = 82),
        BookVolume("eh_20", "The Guernsey Literary and Potato Peel Pie Society", "Mary Ann Shaffer", BookThemeStyle.EMOTIONAL_HISTORICAL, "Charming & Warm", 274, "9780385341004",
            bindingColor = Color(0xFF3F2E1D), foilColor = Color(0xFFFED7AA),
            synopsis = "In 1946 London, a writer exchanges letters with an eccentric island book club formed during the German occupation.",
            whyMatch = "Witty epistolary charm celebrating books and resilience.",
            opennessTrait = 82, cognitionTrait = 70, transportationTrait = 88, socialEmpathyTrait = 92, momentumTrait = 84),

        // --- 4. LEADERSHIP & MIND (20) ---
        BookVolume("lm_1", "Extreme Ownership", "Jocko Willink & Leif Babin", BookThemeStyle.LEADERSHIP_MIND, "Crisp & Practical", 320, "9781250067050",
            bindingColor = Color(0xFF133A2E), foilColor = Color(0xFF6EE7B7),
            synopsis = "Navy SEAL combat leaders translate high-stakes battlefield lessons into clear accountability and decentralized command for teams.",
            whyMatch = "Zero-fluff leadership principles backed by vivid real stories.",
            opennessTrait = 74, cognitionTrait = 86, transportationTrait = 82, socialEmpathyTrait = 80, momentumTrait = 92),
        BookVolume("lm_2", "The Dichotomy of Leadership", "Jocko Willink & Leif Babin", BookThemeStyle.LEADERSHIP_MIND, "Crisp & Practical", 320, "9781250195777",
            bindingColor = Color(0xFF1E293B), foilColor = Color(0xFF93C5FD),
            synopsis = "How great leaders balance opposing forces—caring deeply while enforcing standards, leading while stepping back.",
            whyMatch = "Nuanced follow-up on practical leadership balance.",
            opennessTrait = 76, cognitionTrait = 88, transportationTrait = 80, socialEmpathyTrait = 84, momentumTrait = 90),
        BookVolume("lm_3", "The Courage to Be Disliked", "Ichiro Kishimi", BookThemeStyle.LEADERSHIP_MIND, "Punchy Dialogue", 288, "9781501197277",
            bindingColor = Color(0xFF243447), foilColor = Color(0xFF93C5FD),
            synopsis = "A dialogue between a philosopher and a young man exploring Adlerian psychology, personal agency, and letting go of external approval.",
            whyMatch = "Fast, conversational format that reframes interpersonal stress.",
            opennessTrait = 86, cognitionTrait = 90, transportationTrait = 82, socialEmpathyTrait = 88, momentumTrait = 90),
        BookVolume("lm_4", "The Difficulty of Being Good", "Gurcharan Das", BookThemeStyle.LEADERSHIP_MIND, "Ethical Depth", 434, "9780198063810",
            bindingColor = Color(0xFF422006), foilColor = Color(0xFFFCD34D),
            synopsis = "Examines real-world dharma, moral dilemmas, and leadership ethics through the flawed characters of the Mahabharata.",
            whyMatch = "Connects ancient Indian epic dilemmas to modern work and ethics.",
            opennessTrait = 88, cognitionTrait = 92, transportationTrait = 84, socialEmpathyTrait = 90, momentumTrait = 78),
        BookVolume("lm_5", "The 5 Dysfunctions of a Team", "Patrick Lencioni", BookThemeStyle.LEADERSHIP_MIND, "Crisp Fable", 229, "9780787960759",
            bindingColor = Color(0xFF17362C), foilColor = Color(0xFF6EE7B7),
            synopsis = "A sharp leadership fable dissecting trust, healthy conflict, commitment, and accountability inside executive teams.",
            whyMatch = "Reads like a story while giving an immediately usable team model.",
            opennessTrait = 76, cognitionTrait = 84, transportationTrait = 84, socialEmpathyTrait = 88, momentumTrait = 94),
        BookVolume("lm_6", "The Advantage", "Patrick Lencioni", BookThemeStyle.LEADERSHIP_MIND, "Crisp & Practical", 240, "9780470941522",
            bindingColor = Color(0xFF1B3644), foilColor = Color(0xFF7DD3FC),
            synopsis = "Why organizational health and team clarity beat every other competitive advantage—with a clear playbook to align leaders.",
            whyMatch = "Direct, actionable blueprint for cohesive teams.",
            opennessTrait = 75, cognitionTrait = 86, transportationTrait = 78, socialEmpathyTrait = 84, momentumTrait = 92),
        BookVolume("lm_7", "Radical Candor", "Kim Scott", BookThemeStyle.LEADERSHIP_MIND, "Crisp & Practical", 272, "9781250103505",
            bindingColor = Color(0xFF3B2814), foilColor = Color(0xFFFCD34D),
            synopsis = "How managers can care personally while challenging directly so direct reports grow without micromanagement.",
            whyMatch = "Practical coaching scripts and feedback frameworks for managers.",
            opennessTrait = 78, cognitionTrait = 84, transportationTrait = 80, socialEmpathyTrait = 92, momentumTrait = 90),
        BookVolume("lm_8", "Atomic Habits", "James Clear", BookThemeStyle.LEADERSHIP_MIND, "Ultra-Actionable", 320, "9780735211292",
            bindingColor = Color(0xFF1E293B), foilColor = Color(0xFFFCD34D),
            synopsis = "How tiny 1% system adjustments and identity shifts compound into remarkable personal and professional habits.",
            whyMatch = "Crisp chapters packed with immediate behavioral takeaways.",
            opennessTrait = 76, cognitionTrait = 84, transportationTrait = 80, socialEmpathyTrait = 76, momentumTrait = 94),
        BookVolume("lm_9", "Thinking, Fast and Slow", "Daniel Kahneman", BookThemeStyle.LEADERSHIP_MIND, "Deep Psychology", 499, "9780374533557",
            bindingColor = Color(0xFF33291E), foilColor = Color(0xFFE5D5B7),
            synopsis = "Nobel laureate Daniel Kahneman unpacks System 1 intuition and System 2 deliberate reasoning—and the biases that trip us up.",
            whyMatch = "Foundational cognitive science on human judgment and bias.",
            opennessTrait = 86, cognitionTrait = 96, transportationTrait = 78, socialEmpathyTrait = 82, momentumTrait = 74),
        BookVolume("lm_10", "The Psychology of Money", "Morgan Housel", BookThemeStyle.LEADERSHIP_MIND, "Short & Insightful", 256, "9780857197689",
            bindingColor = Color(0xFF14532D), foilColor = Color(0xFF86EFAC),
            synopsis = "Nineteen short stories exploring how ego, pride, patience, and human behavior shape financial decisions far more than spreadsheets.",
            whyMatch = "Bite-sized chapters blending storytelling with behavioral insight.",
            opennessTrait = 80, cognitionTrait = 86, transportationTrait = 84, socialEmpathyTrait = 82, momentumTrait = 94),
        BookVolume("lm_11", "Start with Why", "Simon Sinek", BookThemeStyle.LEADERSHIP_MIND, "Inspiring & Clear", 256, "9781591846444",
            bindingColor = Color(0xFF1E3A8A), foilColor = Color(0xFF93C5FD),
            synopsis = "Why inspiring leaders and organizations communicate from purpose outward rather than starting with features.",
            whyMatch = "Clear Golden Circle framework for motivating teams.",
            opennessTrait = 78, cognitionTrait = 80, transportationTrait = 80, socialEmpathyTrait = 84, momentumTrait = 88),
        BookVolume("lm_12", "Dare to Lead", "Brené Brown", BookThemeStyle.LEADERSHIP_MIND, "Empathetic & Bold", 320, "9780399592522",
            bindingColor = Color(0xFF4C1D95), foilColor = Color(0xFFE9D5FF),
            synopsis = "Research-backed guide to brave leadership, psychological safety, tough conversations, and building trust.",
            whyMatch = "Grounds emotional intelligence in concrete leadership habits.",
            opennessTrait = 80, cognitionTrait = 82, transportationTrait = 82, socialEmpathyTrait = 94, momentumTrait = 86),
        BookVolume("lm_13", "Multipliers", "Liz Wiseman", BookThemeStyle.LEADERSHIP_MIND, "Sharp & Practical", 336, "9780061964398",
            bindingColor = Color(0xFF0F766E), foilColor = Color(0xFF99F6E4),
            synopsis = "Contrasts leaders who drain intelligence from rooms with Multipliers who amplify the capability of everyone around them.",
            whyMatch = "Essential shift from individual contributor to talent amplifier.",
            opennessTrait = 78, cognitionTrait = 86, transportationTrait = 80, socialEmpathyTrait = 88, momentumTrait = 88),
        BookVolume("lm_14", "The Making of a Manager", "Julie Zhuo", BookThemeStyle.LEADERSHIP_MIND, "Relatable & Crisp", 288, "9780735219564",
            bindingColor = Color(0xFF312E81), foilColor = Color(0xFFC7D2FE),
            synopsis = "A candid field guide to transitioning from individual contributor to leading people, running 1:1s, and hiring well.",
            whyMatch = "Tactical, modern advice for new and growing team managers.",
            opennessTrait = 78, cognitionTrait = 82, transportationTrait = 82, socialEmpathyTrait = 90, momentumTrait = 92),
        BookVolume("lm_15", "Never Split the Difference", "Chris Voss", BookThemeStyle.LEADERSHIP_MIND, "Gripping & Tactical", 288, "9780062407801",
            bindingColor = Color(0xFF18181B), foilColor = Color(0xFFFCA5A5),
            synopsis = "A former FBI hostage negotiator shares tactical empathy, mirroring, and calibrated questions for high-stakes conversations.",
            whyMatch = "Reads like a thriller while teaching real negotiation psychology.",
            opennessTrait = 80, cognitionTrait = 88, transportationTrait = 88, socialEmpathyTrait = 92, momentumTrait = 94),
        BookVolume("lm_16", "Influence", "Robert Cialdini", BookThemeStyle.LEADERSHIP_MIND, "Classic Psychology", 336, "9780061241895",
            bindingColor = Color(0xFF3F2E1D), foilColor = Color(0xFFFCD34D),
            synopsis = "The seven universal principles of persuasion—reciprocity, commitment, social proof, authority, liking, scarcity, and unity.",
            whyMatch = "Landmark behavioral psychology study on why people say yes.",
            opennessTrait = 82, cognitionTrait = 92, transportationTrait = 80, socialEmpathyTrait = 88, momentumTrait = 84),
        BookVolume("lm_17", "Man's Search for Meaning", "Viktor E. Frankl", BookThemeStyle.LEADERSHIP_MIND, "Profound & Short", 184, "9780807014271",
            bindingColor = Color(0xFF27272A), foilColor = Color(0xFFE4E4E7),
            synopsis = "Psychiatrist Viktor Frankl's memoir of surviving Nazi concentration camps and his logotherapy insight on finding purpose in suffering.",
            whyMatch = "Short, life-anchoring classic on resilience and inner freedom.",
            opennessTrait = 86, cognitionTrait = 88, transportationTrait = 90, socialEmpathyTrait = 94, momentumTrait = 86),
        BookVolume("lm_18", "Deep Work", "Cal Newport", BookThemeStyle.LEADERSHIP_MIND, "Focused & Sharp", 304, "9781455586691",
            bindingColor = Color(0xFF1E293B), foilColor = Color(0xFF7DD3FC),
            synopsis = "Rules for focused cognitive success in a distracted world—protecting blocks of deep concentration for high-value output.",
            whyMatch = "Practical playbook for protecting focus and deep thinking.",
            opennessTrait = 78, cognitionTrait = 90, transportationTrait = 78, socialEmpathyTrait = 70, momentumTrait = 88),
        BookVolume("lm_19", "Turn the Ship Around!", "L. David Marquet", BookThemeStyle.LEADERSHIP_MIND, "Empowering Story", 272, "9781591846406",
            bindingColor = Color(0xFF0C4A6E), foilColor = Color(0xFFBAE6FD),
            synopsis = "How a nuclear submarine captain replaced top-down orders with leader-leader intent to turn the worst-performing ship into the best.",
            whyMatch = "Concrete real-world story on empowering teams to own decisions.",
            opennessTrait = 80, cognitionTrait = 86, transportationTrait = 86, socialEmpathyTrait = 86, momentumTrait = 90),
        BookVolume("lm_20", "Grit", "Angela Duckworth", BookThemeStyle.LEADERSHIP_MIND, "Research-Driven", 352, "9781501111112",
            bindingColor = Color(0xFF451A03), foilColor = Color(0xFFFDE68A),
            synopsis = "Psychologist Angela Duckworth reveals why passion and long-term perseverance beat raw talent alone.",
            whyMatch = "Engaging behavioral research on deliberate practice and stamina.",
            opennessTrait = 78, cognitionTrait = 86, transportationTrait = 82, socialEmpathyTrait = 82, momentumTrait = 86),

        // --- 5. SCI-FI & BIG IDEAS (20) ---
        BookVolume("sf_1", "Dark Matter", "Blake Crouch", BookThemeStyle.SCIFI_BIG_IDEAS, "Breakneck", 342, "9781101904220",
            bindingColor = Color(0xFF17253B), foilColor = Color(0xFFE0B85A),
            synopsis = "Jason Dessen is abducted into an alternate version of his life and must navigate quantum superposition to return to his family.",
            whyMatch = "Relentless quantum-multiverse thriller with emotional core.",
            opennessTrait = 94, cognitionTrait = 90, transportationTrait = 96, socialEmpathyTrait = 82, momentumTrait = 98),
        BookVolume("sf_2", "Recursion", "Blake Crouch", BookThemeStyle.SCIFI_BIG_IDEAS, "Breakneck", 336, "9781524759780",
            bindingColor = Color(0xFF113537), foilColor = Color(0xFF5EEAD4),
            synopsis = "A neuroscientist's memory-reactivation chair accidentally allows people to rewrite the past—shattering collective reality.",
            whyMatch = "Mind-bending time-and-memory thriller with breakneck velocity.",
            opennessTrait = 94, cognitionTrait = 92, transportationTrait = 96, socialEmpathyTrait = 84, momentumTrait = 98),
        BookVolume("sf_3", "Project Hail Mary", "Andy Weir", BookThemeStyle.SCIFI_BIG_IDEAS, "Fast & Clever", 496, "9780593135204",
            bindingColor = Color(0xFF1E224A), foilColor = Color(0xFFC4B5FD),
            synopsis = "Ryland Grace wakes up alone aboard a deep-space ship with amnesia and must solve an extinction-level solar mystery.",
            whyMatch = "Inventive science problem-solving and unforgettable friendship.",
            opennessTrait = 92, cognitionTrait = 94, transportationTrait = 95, socialEmpathyTrait = 84, momentumTrait = 92),
        BookVolume("sf_4", "Upgrade", "Blake Crouch", BookThemeStyle.SCIFI_BIG_IDEAS, "Breakneck", 352, "9780593157534",
            bindingColor = Color(0xFF1A2B3C), foilColor = Color(0xFF93C5FD),
            synopsis = "After a gene-editing attack rewires his brain, Logan Ramsay becomes exponentially smarter—and hunted by the architect behind it.",
            whyMatch = "High-speed bio-thriller exploring human cognitive evolution.",
            opennessTrait = 92, cognitionTrait = 90, transportationTrait = 93, socialEmpathyTrait = 76, momentumTrait = 96),
        BookVolume("sf_5", "The Martian", "Andy Weir", BookThemeStyle.SCIFI_BIG_IDEAS, "Fast & Clever", 387, "9780553418026",
            bindingColor = Color(0xFF4A2511), foilColor = Color(0xFFFDBA74),
            synopsis = "Left behind on Mars after a dust storm, botanist-engineer Mark Watney uses chemistry, grit, and dry humor to survive.",
            whyMatch = "Witty, high-stakes engineering survival that never drags.",
            opennessTrait = 88, cognitionTrait = 92, transportationTrait = 94, socialEmpathyTrait = 78, momentumTrait = 92),
        BookVolume("sf_6", "Pines (Wayward Pines #1)", "Blake Crouch", BookThemeStyle.SCIFI_BIG_IDEAS, "Breakneck", 320, "9781612183954",
            bindingColor = Color(0xFF14332A), foilColor = Color(0xFF6EE7B7),
            synopsis = "Secret Service agent Ethan Burke wakes up in an idyllic Idaho town surrounded by an electrified fence where nobody can leave.",
            whyMatch = "Pure mystery-box adrenaline with a huge sci-fi reveal.",
            opennessTrait = 90, cognitionTrait = 86, transportationTrait = 94, socialEmpathyTrait = 74, momentumTrait = 96),
        BookVolume("sf_7", "The Three-Body Problem", "Cixin Liu", BookThemeStyle.SCIFI_BIG_IDEAS, "Cosmic & Deep", 400, "9780765382030",
            bindingColor = Color(0xFF1E293B), foilColor = Color(0xFF7DD3FC),
            synopsis = "A secret Cold War astrophysics project makes first contact with an alien civilization facing chaotic three-sun extinction.",
            whyMatch = "Mind-expanding physics concepts on an epic cosmic scale.",
            opennessTrait = 96, cognitionTrait = 96, transportationTrait = 88, socialEmpathyTrait = 72, momentumTrait = 82),
        BookVolume("sf_8", "Ready Player One", "Ernest Cline", BookThemeStyle.SCIFI_BIG_IDEAS, "Breakneck", 384, "9780307887443",
            bindingColor = Color(0xFF2E1A47), foilColor = Color(0xFFD8B4FE),
            synopsis = "In 2045, humanity escapes into the OASIS virtual universe, where a hidden Easter egg hunt decides the fate of the grid.",
            whyMatch = "Fast-paced VR treasure hunt packed with puzzles and momentum.",
            opennessTrait = 90, cognitionTrait = 84, transportationTrait = 94, socialEmpathyTrait = 74, momentumTrait = 94),
        BookVolume("sf_9", "All Systems Red (Murderbot #1)", "Martha Wells", BookThemeStyle.SCIFI_BIG_IDEAS, "Short & Witty", 144, "9781250186928",
            bindingColor = Color(0xFF2A1F3D), foilColor = Color(0xFFC4B5FD),
            synopsis = "A self-aware security android hacks its own governor module—and mostly just wants to binge-watch serials while protecting its crew.",
            whyMatch = "Crisp, hilarious 144-page sci-fi novella you can finish tonight.",
            opennessTrait = 88, cognitionTrait = 84, transportationTrait = 90, socialEmpathyTrait = 84, momentumTrait = 94),
        BookVolume("sf_10", "Exhalation", "Ted Chiang", BookThemeStyle.SCIFI_BIG_IDEAS, "Brilliant Stories", 352, "9781101947883",
            bindingColor = Color(0xFF1E293B), foilColor = Color(0xFFFDE68A),
            synopsis = "Nine dazzling speculative stories exploring free will, digital pets, memory perfection, and parallel-world communication.",
            whyMatch = "Every story delivers a sharp philosophical and scientific spark.",
            opennessTrait = 96, cognitionTrait = 96, transportationTrait = 88, socialEmpathyTrait = 82, momentumTrait = 86),
        BookVolume("sf_11", "Stories of Your Life and Others", "Ted Chiang", BookThemeStyle.SCIFI_BIG_IDEAS, "Mind-Expanding", 281, "9781101972120",
            bindingColor = Color(0xFF172554), foilColor = Color(0xFF93C5FD),
            synopsis = "Includes the inspiration for Arrival—linguistics, alien perception of time, and deeply human choices.",
            whyMatch = "Emotionally resonant hard-idea sci-fi.",
            opennessTrait = 95, cognitionTrait = 95, transportationTrait = 90, socialEmpathyTrait = 86, momentumTrait = 84),
        BookVolume("sf_12", "Dune", "Frank Herbert", BookThemeStyle.SCIFI_BIG_IDEAS, "Epic World", 688, "9780441172719",
            bindingColor = Color(0xFF78350F), foilColor = Color(0xFFFDE68A),
            synopsis = "On the desert planet Arrakis, young Paul Atreides navigates imperial betrayal, ecology, and prophetic destiny.",
            whyMatch = "Monumental sci-fi politics, strategy, and world-building.",
            opennessTrait = 94, cognitionTrait = 90, transportationTrait = 92, socialEmpathyTrait = 76, momentumTrait = 74),
        BookVolume("sf_13", "Ender's Game", "Orson Scott Card", BookThemeStyle.SCIFI_BIG_IDEAS, "Tactical & Fast", 324, "9780812550702",
            bindingColor = Color(0xFF0F172A), foilColor = Color(0xFF38BDF8),
            synopsis = "A gifted boy is recruited to an orbital Battle School to train through zero-gravity war games for humanity's survival.",
            whyMatch = "Sharp tactical games and psychological depth.",
            opennessTrait = 88, cognitionTrait = 90, transportationTrait = 93, socialEmpathyTrait = 84, momentumTrait = 92),
        BookVolume("sf_14", "Children of Time", "Adrian Tchaikovsky", BookThemeStyle.SCIFI_BIG_IDEAS, "Evolutionary Epic", 600, "9780316452502",
            bindingColor = Color(0xFF14532D), foilColor = Color(0xFF86EFAC),
            synopsis = "The last remnants of humanity encounter a terraformed world where an accelerated evolutionary experiment took an unexpected turn.",
            whyMatch = "Bold, inventive evolutionary science fiction.",
            opennessTrait = 96, cognitionTrait = 94, transportationTrait = 90, socialEmpathyTrait = 76, momentumTrait = 80),
        BookVolume("sf_15", "The Hitchhiker's Guide to the Galaxy", "Douglas Adams", BookThemeStyle.SCIFI_BIG_IDEAS, "Absurd & Quick", 224, "9780345391803",
            bindingColor = Color(0xFF1E3A8A), foilColor = Color(0xFFFDE047),
            synopsis = "Seconds before Earth is demolished for a hyperspace bypass, Arthur Dent is rescued by an alien researcher with a towel.",
            whyMatch = "Fast, iconic comic sci-fi.",
            opennessTrait = 94, cognitionTrait = 82, transportationTrait = 88, socialEmpathyTrait = 72, momentumTrait = 90),
        BookVolume("sf_16", "Flowers for Algernon", "Daniel Keyes", BookThemeStyle.SCIFI_BIG_IDEAS, "Heartbreaking Genius", 311, "9780156030304",
            bindingColor = Color(0xFF27272A), foilColor = Color(0xFFE5E7EB),
            synopsis = "An experimental surgery triples Charlie Gordon's IQ, chronicled through his own progress reports as his mind expands.",
            whyMatch = "Unforgettable blend of cognitive science and deep empathy.",
            opennessTrait = 90, cognitionTrait = 90, transportationTrait = 94, socialEmpathyTrait = 96, momentumTrait = 84),
        BookVolume("sf_17", "1984", "George Orwell", BookThemeStyle.SCIFI_BIG_IDEAS, "Chilling Classic", 328, "9780451524935",
            bindingColor = Color(0xFF3F3F46), foilColor = Color(0xFFFCA5A5),
            synopsis = "Under the total surveillance of Big Brother, Winston Smith risks everything for forbidden thought and truth.",
            whyMatch = "Timeless dystopian warning on language, truth, and power.",
            opennessTrait = 88, cognitionTrait = 92, transportationTrait = 90, socialEmpathyTrait = 84, momentumTrait = 84),
        BookVolume("sf_18", "Brave New World", "Aldous Huxley", BookThemeStyle.SCIFI_BIG_IDEAS, "Visionary", 288, "9780060850524",
            bindingColor = Color(0xFF1E293B), foilColor = Color(0xFF93C5FD),
            synopsis = "A futuristic society engineered for effortless pleasure and conditioning confronts a visitor who values real feeling.",
            whyMatch = "Piercing critique of comfort, conditioning, and freedom.",
            opennessTrait = 90, cognitionTrait = 92, transportationTrait = 86, socialEmpathyTrait = 80, momentumTrait = 82),
        BookVolume("sf_19", "The Giver", "Lois Lowry", BookThemeStyle.SCIFI_BIG_IDEAS, "Crisp & Moving", 240, "9780544336261",
            bindingColor = Color(0xFF18181B), foilColor = Color(0xFFBAE6FD),
            synopsis = "In a colorless community without pain or choice, twelve-year-old Jonas is chosen to receive the memories of humanity's past.",
            whyMatch = "Short, gripping classic about memory and emotion.",
            opennessTrait = 86, cognitionTrait = 82, transportationTrait = 92, socialEmpathyTrait = 90, momentumTrait = 90),
        BookVolume("sf_20", "Red Rising", "Pierce Brown", BookThemeStyle.SCIFI_BIG_IDEAS, "Relentless", 382, "9780345539809",
            bindingColor = Color(0xFF7F1D1D), foilColor = Color(0xFFFCA5A5),
            synopsis = "A low-caste Mars miner infiltrates the ruling elite's brutal war academy to spark a revolution from within.",
            whyMatch = "High-adrenaline sci-fi rebellion with non-stop momentum.",
            opennessTrait = 88, cognitionTrait = 82, transportationTrait = 94, socialEmpathyTrait = 80, momentumTrait = 96)
    )
}

object ReadingDnaEngine {
    fun computeDna(books: List<BookVolume>): ReadingDnaSnapshot {
        val active = books.filter {
            it.vibe == ShelfVibe.LOVED || it.vibe == ShelfVibe.GOOD || it.vibe == ShelfVibe.WANT_TO_READ || it.vibe == ShelfVibe.TOO_SLOW
        }
        if (active.isEmpty()) return ReadingDnaSnapshot.neutralBaseline

        var openSum = 50.0
        var cogSum = 50.0
        var transSum = 50.0
        var socSum = 50.0
        var momSum = 50.0
        var totalWeight = 1.0

        for (b in active) {
            when (b.vibe) {
                ShelfVibe.LOVED -> {
                    val w = 1.4
                    openSum += b.opennessTrait * w
                    cogSum += b.cognitionTrait * w
                    transSum += b.transportationTrait * w
                    socSum += b.socialEmpathyTrait * w
                    momSum += b.momentumTrait * w
                    totalWeight += w
                }
                ShelfVibe.GOOD, ShelfVibe.WANT_TO_READ -> {
                    val w = 0.8
                    openSum += b.opennessTrait * w
                    cogSum += b.cognitionTrait * w
                    transSum += b.transportationTrait * w
                    socSum += b.socialEmpathyTrait * w
                    momSum += b.momentumTrait * w
                    totalWeight += w
                }
                ShelfVibe.TOO_SLOW -> {
                    val w = 0.9
                    openSum += (100 - b.opennessTrait) * 0.4 * w
                    cogSum += (100 - b.cognitionTrait) * 0.4 * w
                    transSum += 65.0 * w
                    socSum += 65.0 * w
                    momSum += (100 - b.momentumTrait + 45).coerceIn(60, 98) * w
                    totalWeight += w
                }
                else -> {}
            }
        }

        return ReadingDnaSnapshot(
            openness = (openSum / totalWeight).toInt().coerceIn(25, 98),
            needForCognition = (cogSum / totalWeight).toInt().coerceIn(25, 98),
            narrativeTransportation = (transSum / totalWeight).toInt().coerceIn(25, 98),
            socialCognition = (socSum / totalWeight).toInt().coerceIn(25, 98),
            pacingMomentum = (momSum / totalWeight).toInt().coerceIn(25, 98),
            sampleSize = active.size
        )
    }

    fun derivePersonality(dna: ReadingDnaSnapshot): ReadingPersonalityProfile {
        val axes = listOf(
            "Cognitive Puzzle & Idea Seeker" to dna.needForCognition,
            "Immersive Story Explorer" to dna.narrativeTransportation,
            "Human Motive & Empathy Reader" to dna.socialCognition,
            "High-Velocity Momentum Reader" to dna.pacingMomentum,
            "Novelty & World Architect" to dna.openness
        ).sortedByDescending { it.second }

        val top = axes[0].first
        val second = axes[1].first

        val summary = when (top) {
            "Cognitive Puzzle & Idea Seeker" ->
                "High Need for Cognition (${dna.needForCognition}%): You gravitate toward clever twists, mental puzzles, and high-signal ideas that reward active thinking."
            "Immersive Story Explorer" ->
                "High Narrative Transportation (${dna.narrativeTransportation}%): You read to be pulled completely inside a vivid story world—and lose patience fast when immersion stalls."
            "Human Motive & Empathy Reader" ->
                "High Social Cognition (${dna.socialCognition}%): Your choices highlight Theory-of-Mind engagement—tracking character motives, emotional stakes, and human relationships."
            "High-Velocity Momentum Reader" ->
                "High Pacing Momentum (${dna.pacingMomentum}%): You value tight hooks and chapter-by-chapter forward drive, rapidly filtering out slow-burn filler."
            else ->
                "High Openness to Experience (${dna.openness}%): You enjoy imaginative worlds, bold premises, and fresh perspectives across genres."
        }

        val insight = "Blend: $top × $second. Grounded in Big Five Openness, Need for Cognition, Narrative Transportation, and Social Cognition research—estimated from your ${dna.sampleSize} book ratings."

        return ReadingPersonalityProfile(
            archetypeTitle = top,
            secondaryBlend = second,
            scientificSummary = summary,
            readerInsight = insight
        )
    }

    data class RankedBook(
        val book: BookVolume,
        val matchPercent: Int,
        val reason: String
    )

    fun rankRecommendations(
        allBooks: List<BookVolume>,
        preferredStyles: Set<BookThemeStyle>
    ): List<RankedBook> {
        val dna = computeDna(allBooks)
        val styleScores = mutableMapOf<BookThemeStyle, Int>()
        val lovedTitles = mutableListOf<String>()
        val dislikedSlow = allBooks.any { it.vibe == ShelfVibe.TOO_SLOW && it.momentumTrait < 55 }

        for (b in allBooks) {
            styleScores[b.style] = (styleScores[b.style] ?: 0) + b.vibe.weight
            if (b.vibe == ShelfVibe.LOVED || b.vibe == ShelfVibe.GOOD) {
                lovedTitles.add(b.title)
            }
        }

        val unratedActive = allBooks.filter { it.vibe == ShelfVibe.UNRATED && !it.isDismissed }

        return unratedActive.map { book ->
            val sScore = styleScores[book.style] ?: 0
            val styleBoost = if (preferredStyles.isEmpty() || book.style in preferredStyles) 6 else 0
            val slowPenalty = if (dislikedSlow && book.momentumTrait < 55) -16 else 0
            val dnaAlignment = (
                100 - (
                    kotlin.math.abs(dna.openness - book.opennessTrait) +
                    kotlin.math.abs(dna.needForCognition - book.cognitionTrait) +
                    kotlin.math.abs(dna.narrativeTransportation - book.transportationTrait) +
                    kotlin.math.abs(dna.socialCognition - book.socialEmpathyTrait) +
                    kotlin.math.abs(dna.pacingMomentum - book.momentumTrait)
                ) / 5
            )

            val percent = ((dnaAlignment * 0.65) + 25 + sScore * 2 + styleBoost + slowPenalty)
                .toInt()
                .coerceIn(65, 99)

            val reason = when {
                slowPenalty < 0 ->
                    "$percent% Match — Caution: slower pacing than your usual preference, though strong in ${book.style.label}."
                lovedTitles.isNotEmpty() ->
                    "$percent% Match — Aligns with your Reading DNA and your love for ${lovedTitles.take(2).joinToString(" & ")}."
                else ->
                    "$percent% Match — ${book.whyMatch}"
            }

            RankedBook(book = book, matchPercent = percent, reason = reason)
        }.sortedByDescending { it.matchPercent }
    }
}

object PublicBookSearchService {
    suspend fun searchBooks(query: String, defaultStyle: BookThemeStyle): List<BookVolume> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val results = mutableListOf<BookVolume>()
        try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val url = URL("https://www.googleapis.com/books/v1/volumes?q=$encoded&maxResults=12")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
            }
            if (conn.responseCode == 200) {
                val body = conn.inputStream.bufferedReader().readText()
                val items = JSONObject(body).optJSONArray("items")
                if (items != null) {
                    for (i in 0 until items.length()) {
                        val vol = items.getJSONObject(i)
                        val id = "search_${vol.optString("id")}"
                        val info = vol.optJSONObject("volumeInfo") ?: continue
                        val title = info.optString("title", "Untitled")
                        val authorsArr = info.optJSONArray("authors")
                        val author = if (authorsArr != null && authorsArr.length() > 0) authorsArr.getString(0) else "Unknown Author"
                        val pages = info.optInt("pageCount", 320).let { if (it <= 0) 320 else it }
                        val desc = info.optString("description", "").replace(Regex("<[^>]*>"), "")
                            .ifBlank { "Added via PageSwipe book search." }

                        val imageLinks = info.optJSONObject("imageLinks")
                        val thumb = imageLinks?.optString("thumbnail")
                            ?.ifBlank { imageLinks.optString("smallThumbnail") }
                            ?.replace("http://", "https://")
                            ?.replace("&edge=curl", "")

                        var isbn13 = ""
                        val ids = info.optJSONArray("industryIdentifiers")
                        if (ids != null) {
                            for (j in 0 until ids.length()) {
                                val ident = ids.getJSONObject(j)
                                if (ident.optString("type") == "ISBN_13") {
                                    isbn13 = ident.optString("identifier")
                                    break
                                }
                            }
                        }

                        val cats = info.optJSONArray("categories")?.optString(0)?.lowercase() ?: ""
                        val inferredStyle = when {
                            cats.contains("fantasy") || cats.contains("magic") -> BookThemeStyle.FICTION_MAGIC
                            cats.contains("thriller") || cats.contains("mystery") || cats.contains("suspense") -> BookThemeStyle.THRILLERS_TWISTS
                            cats.contains("business") || cats.contains("leadership") || cats.contains("psychology") || cats.contains("self-help") -> BookThemeStyle.LEADERSHIP_MIND
                            cats.contains("science fiction") || cats.contains("sci-fi") -> BookThemeStyle.SCIFI_BIG_IDEAS
                            cats.contains("historical") || cats.contains("romance") || cats.contains("literary") -> BookThemeStyle.EMOTIONAL_HISTORICAL
                            else -> defaultStyle
                        }

                        results.add(
                            BookVolume(
                                id = id,
                                title = title,
                                author = author,
                                style = inferredStyle,
                                pacing = if (pages > 460) "Sweeping" else "Fast & Engaging",
                                pages = pages,
                                isbn = isbn13,
                                customCoverUrl = thumb,
                                synopsis = desc,
                                whyMatch = "Added from your personal reading history.",
                                isUserAdded = true
                            )
                        )
                    }
                }
            }
            conn.disconnect()
        } catch (_: Exception) {
        }
        results
    }
}

object CompleteProfileVault {
    private const val PREFS = "pageswipe_v9_complete_vault"
    private const val KEY_FULL_JSON = "complete_state_json"

    data class AppStateBundle(
        val phase: AppPhase = AppPhase.STYLE_AND_THEME_SETUP,
        val visualTheme: AppVisualTheme = AppVisualTheme.CLEAN_MODERN,
        val customBackdropUri: String? = null,
        val selectedStyles: Set<BookThemeStyle> = BookThemeStyle.entries.toSet(),
        val books: List<BookVolume> = Top100Catalog.allTop100Books,
        val baselineDna: ReadingDnaSnapshot? = null
    )

    fun serializeToJson(state: AppStateBundle): String {
        val root = JSONObject()
        root.put("version", 9)
        root.put("phase", state.phase.name)
        root.put("visualTheme", state.visualTheme.name)
        root.put("customBackdropUri", state.customBackdropUri ?: "")

        val stylesArr = JSONArray()
        state.selectedStyles.forEach { stylesArr.put(it.name) }
        root.put("selectedStyles", stylesArr)

        state.baselineDna?.let { base ->
            root.put("baselineDna", JSONObject().apply {
                put("openness", base.openness)
                put("needForCognition", base.needForCognition)
                put("narrativeTransportation", base.narrativeTransportation)
                put("socialCognition", base.socialCognition)
                put("pacingMomentum", base.pacingMomentum)
                put("sampleSize", base.sampleSize)
            })
        }

        val liveDna = ReadingDnaEngine.computeDna(state.books)
        val personality = ReadingDnaEngine.derivePersonality(liveDna)
        root.put("liveReadingDna", JSONObject().apply {
            put("archetype", personality.archetypeTitle)
            put("secondaryBlend", personality.secondaryBlend)
            put("openness", liveDna.openness)
            put("needForCognition", liveDna.needForCognition)
            put("narrativeTransportation", liveDna.narrativeTransportation)
            put("socialCognition", liveDna.socialCognition)
            put("pacingMomentum", liveDna.pacingMomentum)
            put("ratedBooksCount", liveDna.sampleSize)
        })

        val booksArr = JSONArray()
        state.books.forEach { b ->
            booksArr.put(JSONObject().apply {
                put("id", b.id)
                put("title", b.title)
                put("author", b.author)
                put("style", b.style.name)
                put("pacing", b.pacing)
                put("pages", b.pages)
                put("isbn", b.isbn)
                put("customCoverUrl", b.customCoverUrl ?: "")
                put("synopsis", b.synopsis)
                put("whyMatch", b.whyMatch)
                put("opennessTrait", b.opennessTrait)
                put("cognitionTrait", b.cognitionTrait)
                put("transportationTrait", b.transportationTrait)
                put("socialEmpathyTrait", b.socialEmpathyTrait)
                put("momentumTrait", b.momentumTrait)
                put("vibe", b.vibe.name)
                put("isDismissed", b.isDismissed)
                put("completed", b.completed)
                put("isUserAdded", b.isUserAdded)
            })
        }
        root.put("books", booksArr)
        return root.toString(2)
    }

    fun deserializeFromJson(raw: String): AppStateBundle? {
        return runCatching {
            val root = JSONObject(raw)
            val phase = runCatching { AppPhase.valueOf(root.getString("phase")) }.getOrDefault(AppPhase.STYLE_AND_THEME_SETUP)
            val visualTheme = runCatching { AppVisualTheme.valueOf(root.getString("visualTheme")) }.getOrDefault(AppVisualTheme.CLEAN_MODERN)
            val customUri = root.optString("customBackdropUri").takeIf { it.isNotBlank() }

            val styles = mutableSetOf<BookThemeStyle>()
            root.optJSONArray("selectedStyles")?.let { arr ->
                for (i in 0 until arr.length()) {
                    runCatching { BookThemeStyle.valueOf(arr.getString(i)) }.getOrNull()?.let { styles.add(it) }
                }
            }
            if (styles.isEmpty()) styles.addAll(BookThemeStyle.entries)

            val baseline = root.optJSONObject("baselineDna")?.let { b ->
                ReadingDnaSnapshot(
                    openness = b.optInt("openness", 50),
                    needForCognition = b.optInt("needForCognition", 50),
                    narrativeTransportation = b.optInt("narrativeTransportation", 50),
                    socialCognition = b.optInt("socialCognition", 50),
                    pacingMomentum = b.optInt("pacingMomentum", 50),
                    sampleSize = b.optInt("sampleSize", 0)
                )
            }

            val parsedBooks = mutableListOf<BookVolume>()
            val existingMap = Top100Catalog.allTop100Books.associateBy { it.id }

            root.optJSONArray("books")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = o.getString("id")
                    val template = existingMap[id]
                    val style = runCatching { BookThemeStyle.valueOf(o.optString("style")) }
                        .getOrDefault(template?.style ?: BookThemeStyle.FICTION_MAGIC)
                    val vibe = runCatching { ShelfVibe.valueOf(o.optString("vibe")) }.getOrDefault(ShelfVibe.UNRATED)

                    parsedBooks.add(
                        BookVolume(
                            id = id,
                            title = o.getString("title"),
                            author = o.optString("author", "Unknown"),
                            style = style,
                            pacing = o.optString("pacing", template?.pacing ?: "Fast"),
                            pages = o.optInt("pages", template?.pages ?: 320),
                            isbn = o.optString("isbn", template?.isbn ?: ""),
                            customCoverUrl = o.optString("customCoverUrl").takeIf { it.isNotBlank() } ?: template?.customCoverUrl,
                            bindingColor = template?.bindingColor ?: Color(0xFF17253B),
                            foilColor = template?.foilColor ?: Color(0xFFE0B85A),
                            synopsis = o.optString("synopsis", template?.synopsis ?: ""),
                            whyMatch = o.optString("whyMatch", template?.whyMatch ?: ""),
                            opennessTrait = o.optInt("opennessTrait", template?.opennessTrait ?: 75),
                            cognitionTrait = o.optInt("cognitionTrait", template?.cognitionTrait ?: 75),
                            transportationTrait = o.optInt("transportationTrait", template?.transportationTrait ?: 75),
                            socialEmpathyTrait = o.optInt("socialEmpathyTrait", template?.socialEmpathyTrait ?: 75),
                            momentumTrait = o.optInt("momentumTrait", template?.momentumTrait ?: 80),
                            vibe = vibe,
                            isDismissed = o.optBoolean("isDismissed", false),
                            completed = o.optBoolean("completed", false),
                            isUserAdded = o.optBoolean("isUserAdded", false)
                        )
                    )
                }
            }

            val parsedIds = parsedBooks.map { it.id }.toSet()
            val mergedBooks = parsedBooks + Top100Catalog.allTop100Books.filter { it.id !in parsedIds }

            AppStateBundle(
                phase = phase,
                visualTheme = visualTheme,
                customBackdropUri = customUri,
                selectedStyles = styles,
                books = if (mergedBooks.isNotEmpty()) mergedBooks else Top100Catalog.allTop100Books,
                baselineDna = baseline
            )
        }.getOrNull()
    }

    fun saveToDevice(context: Context, state: AppStateBundle) {
        val json = serializeToJson(state)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_FULL_JSON, json)
            .apply()
    }

    fun loadFromDevice(context: Context): AppStateBundle {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_FULL_JSON, null) ?: return AppStateBundle()
        return deserializeFromJson(raw) ?: AppStateBundle()
    }
}
