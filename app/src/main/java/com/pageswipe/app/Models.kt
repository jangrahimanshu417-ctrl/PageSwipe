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
    // Trait contributions (0..100 scale) grounded in reading psychology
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
    // 100 curated titles across all 5 styles (20 per style) so paperback & digital readers get a full 100-book library
    val allTop100Books: List<BookVolume> = listOf(
        // --- 1. FICTION & MAGIC (20) ---
        BookVolume("fm_1", "Harry Potter and the Sorcerer's Stone", "J.K. Rowling", BookThemeStyle.FICTION_MAGIC, "Fast & Enchanting", 309, "9780590353427",
            Color(0xFF4A151B), Color(0xFFFCD34D),
            "An orphaned boy discovers on his eleventh birthday that he is a wizard and enters Hogwarts School of Witchcraft and Wizardry.",
            "Rich magical world-building with immediate warmth and adventure.", 85, 65, 95, 82, 86),
        BookVolume("fm_2", "Harry Potter and the Prisoner of Azkaban", "J.K. Rowling", BookThemeStyle.FICTION_MAGIC, "Twisty & Magical", 435, "9780439136365",
            Color(0xFF1E293B), Color(0xFF93C5FD),
            "As an escaped prisoner hunts Harry, secrets about his parents' past and time-bending magic unravel at Hogwarts.",
            "Tight mystery plot woven inside a beloved magical universe.", 86, 76, 96, 85, 88),
        BookVolume("fm_3", "Harry Potter and the Goblet of Fire", "J.K. Rowling", BookThemeStyle.FICTION_MAGIC, "High-Stakes Magic", 734, "9780439139601",
            Color(0xFF14332A), Color(0xFF6EE7B7),
            "Harry is mysteriously entered into the perilous Triwizard Tournament as dark forces gather strength.",
            "High-stakes magical trials and escalating suspense.", 87, 74, 96, 84, 85),
        BookVolume("fm_4", "The Name of the Wind", "Patrick Rothfuss", BookThemeStyle.FICTION_MAGIC, "Lush & Lyrical", 662, "9780756404741",
            Color(0xFF3B1918), Color(0xFFFDA4AF),
            "A legendary wizard living incognito recounts his youth studying at the University and mastering the naming of things.",
            "Deeply immersive magic system and vivid storytelling.", 92, 80, 94, 76, 70),
        BookVolume("fm_5", "Mistborn: The Final Empire", "Brandon Sanderson", BookThemeStyle.FICTION_MAGIC, "Fast & Clever", 541, "9780765350381",
            Color(0xFF27272A), Color(0xFFE4E4E7),
            "In a world of ash and mist, a street thief discovers Allomancy—the magic of burning metals—and joins a heist to topple an immortal ruler.",
            "Rule-driven magic system paired with a fast heist plot.", 88, 86, 92, 74, 86),
        BookVolume("fm_6", "The House in the Cerulean Sea", "TJ Klune", BookThemeStyle.FICTION_MAGIC, "Warm & Heartfelt", 398, "9781250217288",
            Color(0xFF133844), Color(0xFF67E8F9),
            "A by-the-book caseworker inspects a classified island orphanage of magical youths and finds an unexpected home.",
            "Uplifting magical realism filled with warmth and found family.", 84, 62, 90, 94, 78),
        BookVolume("fm_7", "The Invisible Life of Addie LaRue", "V.E. Schwab", BookThemeStyle.FICTION_MAGIC, "Lush & Gripping", 448, "9780765387561",
            Color(0xFF28213A), Color(0xFFD8B4FE),
            "A young woman makes a Faustian bargain to live forever—cursed to be forgotten by everyone she meets until one man remembers.",
            "Romantic, high-concept magic across centuries.", 90, 72, 92, 88, 76),
        BookVolume("fm_8", "The Hobbit", "J.R.R. Tolkien", BookThemeStyle.FICTION_MAGIC, "Classic Quest", 310, "9780547928227",
            Color(0xFF163A24), Color(0xFFFDE68A),
            "Bilbo Baggins is swept from his cozy hobbit-hole into a quest with thirteen dwarves to reclaim a dragon-guarded mountain.",
            "Timeless adventure filled with riddles, rings, and wonder.", 88, 68, 94, 78, 80),
        BookVolume("fm_9", "Piranesi", "Susanna Clarke", BookThemeStyle.FICTION_MAGIC, "Mysterious & Crisp", 272, "9781635575637",
            Color(0xFF1B3A4B), Color(0xFFBAE6FD),
            "Piranesi inhabits an infinite labyrinth of marble halls and trapped oceans, slowly uncovering who he truly is.",
            "Short, atmospheric mystery-box fantasy.", 95, 84, 91, 70, 76),
        BookVolume("fm_10", "The Night Circus", "Erin Morgenstern", BookThemeStyle.FICTION_MAGIC, "Slow-Burn", 512, "9780307744432",
            Color(0xFF18181B), Color(0xFFD4D4D8),
            "A black-and-white magical circus opens only at night, staging a slow-unfolding duel between two young illusionists.",
            "Dreamy, slow-burn sensory fantasy.", 91, 64, 88, 72, 42),
        BookVolume("fm_11", "Circe", "Madeline Miller", BookThemeStyle.FICTION_MAGIC, "Mythic & Rich", 393, "9780316556347",
            Color(0xFF422006), Color(0xFFFCD34D),
            "Banished to a remote island, the witch Circe hones her craft of herbs and transformation while crossing paths with mortals and gods.",
            "Powerful mythological magic and personal resilience.", 89, 74, 92, 86, 75),
        BookVolume("fm_12", "The Magicians", "Lev Grossman", BookThemeStyle.FICTION_MAGIC, "Dark & Clever", 402, "9780452296299",
            Color(0xFF1E293B), Color(0xFF7DD3FC),
            "Quentin Coldwater is admitted to a secret upstate New York college of magic, discovering that fantasy worlds carry real danger.",
            "Modern, sharper take on wizarding schools.", 88, 82, 86, 74, 78),
        BookVolume("fm_13", "A Darker Shade of Magic", "V.E. Schwab", BookThemeStyle.FICTION_MAGIC, "Fast & Swashbuckling", 400, "9780765376459",
            Color(0xFF4C0519), Color(0xFFFDA4AF),
            "Kell is one of the last travelers able to step between parallel Londons—until a forbidden black stone pulls him into peril.",
            "Parallel magical worlds with brisk pacing.", 89, 75, 92, 76, 86),
        BookVolume("fm_14", "The Ocean at the End of the Lane", "Neil Gaiman", BookThemeStyle.FICTION_MAGIC, "Short & Haunting", 181, "9780062255655",
            Color(0xFF172554), Color(0xFF93C5FD),
            "A man returns to his childhood home and remembers the ancient magic and strange neighbors who protected him at age seven.",
            "Compact, haunting fairytale you can finish in a weekend.", 92, 74, 93, 84, 82),
        BookVolume("fm_15", "Stardust", "Neil Gaiman", BookThemeStyle.FICTION_MAGIC, "Charming & Swift", 248, "9780061689246",
            Color(0xFF2E1065), Color(0xFFE9D5FF),
            "To win his true love's hand, young Tristran crosses a stone wall into Faerie to retrieve a fallen star.",
            "Witty, fast-moving romantic fairytale.", 88, 66, 91, 80, 84),
        BookVolume("fm_16", "The Priory of the Orange Tree", "Samantha Shannon", BookThemeStyle.FICTION_MAGIC, "Epic & Sweeping", 848, "9781635570298",
            Color(0xFF7C2D12), Color(0xFFFED7AA),
            "A divided world of dragon-riders and mages must unite before an ancient fire-breathing threat awakens.",
            "Grand-scale high fantasy with dragons and court intrigue.", 90, 78, 92, 82, 68),
        BookVolume("fm_17", "Six of Crows", "Leigh Bardugo", BookThemeStyle.FICTION_MAGIC, "Breakneck Heist", 465, "9781627792127",
            Color(0xFF111827), Color(0xFFFBBF24),
            "Six outcasts with magical and street skills attempt an impossible break-in at the world's most secure fortress.",
            "Fast, clever heist energy with sharp banter.", 86, 82, 93, 86, 92),
        BookVolume("fm_18", "The Bear and the Nightingale", "Katherine Arden", BookThemeStyle.FICTION_MAGIC, "Folklore & Winter", 323, "9781101885932",
            Color(0xFF0F172A), Color(0xFFBAE6FD),
            "In medieval Russia, a fearless girl who sees household spirits must defend her village from dark frost magic.",
            "Atmospheric Slavic folklore and brave heroine.", 90, 72, 91, 82, 74),
        BookVolume("fm_19", "Good Omens", "Terry Pratchett & Neil Gaiman", BookThemeStyle.FICTION_MAGIC, "Witty & Brisk", 432, "9780060853983",
            Color(0xFF3F3F46), Color(0xFFFDE047),
            "An angel and a demon who have grown fond of Earth team up to misplace the Antichrist and stop Armageddon.",
            "Sharp British humor blended with supernatural chaos.", 91, 80, 88, 78, 84),
        BookVolume("fm_20", "The Midnight Library", "Matt Haig", BookThemeStyle.FICTION_MAGIC, "Reflective & Fast", 304, "9780525559474",
            Color(0xFF162436), Color(0xFF93C5FD),
            "Between life and death, Nora enters a magical library where every book lets her experience another life she could have lived.",
            "Accessible speculative premise with fast chapters.", 84, 70, 87, 88, 84),

        // --- 2. THRILLERS & TWISTS (20) ---
        BookVolume("tt_1", "The Silent Patient", "Alex Michaelides", BookThemeStyle.THRILLERS_TWISTS, "Sharp & Twisty", 336, "9781250301697",
            Color(0xFF4C1420), Color(0xFFFDA4AF),
            "A famous painter shoots her husband five times and never speaks again—until a forensic therapist becomes obsessed with her motive.",
            "Razor-sharp psychological mystery with a standout twist.", 76, 86, 92, 88, 92),
        BookVolume("tt_2", "The Housemaid", "Freida McFadden", BookThemeStyle.THRILLERS_TWISTS, "Bingeable", 338, "9781538742570",
            Color(0xFF3E101D), Color(0xFFFBCFE8),
            "Millie accepts a live-in housemaid job for a wealthy family, only to realize the locked attic door hides sinister secrets.",
            "Ultra-fast chapters and addictive domestic suspense.", 72, 78, 91, 84, 96),
        BookVolume("tt_3", "Verity", "Colleen Hoover", BookThemeStyle.THRILLERS_TWISTS, "Bingeable", 336, "9781538724736",
            Color(0xFF3B1224), Color(0xFFFDA4AF),
            "Hired to complete an injured author's bestselling series, Lowen discovers a chilling unfinished autobiography in the study.",
            "Relentless page-turner with dark psychological hooks.", 74, 78, 93, 85, 95),
        BookVolume("tt_4", "Gone Girl", "Gillian Flynn", BookThemeStyle.THRILLERS_TWISTS, "Sharp & Twisty", 432, "9780307588371",
            Color(0xFF3B1518), Color(0xFFFCA5A5),
            "When Amy Dunne vanishes on her fifth wedding anniversary, every clue points toward her husband—until the narrative flips.",
            "Masterclass in unreliable narrators and mid-book reversals.", 80, 88, 92, 90, 90),
        BookVolume("tt_5", "The Family Upstairs", "Lisa Jewell", BookThemeStyle.THRILLERS_TWISTS, "Bingeable", 352, "9781501190100",
            Color(0xFF2D1B36), Color(0xFFE9D5FF),
            "Inheriting a Chelsea mansion on her 25th birthday unlocks the dark cult history of the babies found inside years earlier.",
            "Layered domestic mystery with gripping dual timelines.", 78, 82, 90, 86, 89),
        BookVolume("tt_6", "Behind Closed Doors", "B.A. Paris", BookThemeStyle.THRILLERS_TWISTS, "Breakneck", 304, "9781250132369",
            Color(0xFF3F1D18), Color(0xFFFED7AA),
            "Jack and Grace appear to be the perfect couple—until you notice Grace never answers a phone and the bedroom windows have bars.",
            "High-tension psychological suspense you can finish in two sittings.", 72, 76, 92, 84, 96),
        BookVolume("tt_7", "The Girl on the Train", "Paula Hawkins", BookThemeStyle.THRILLERS_TWISTS, "Sharp & Twisty", 336, "9781594634024",
            Color(0xFF1F2937), Color(0xFFE5E7EB),
            "Watching a seemingly golden couple from her commuter train each morning pulls Rachel into a missing-person investigation.",
            "Fractured memory and unreliable viewpoints that keep you guessing.", 75, 82, 89, 86, 88),
        BookVolume("tt_8", "Sometimes I Lie", "Alice Feeney", BookThemeStyle.THRILLERS_TWISTS, "Sharp & Twisty", 387, "9781250144843",
            Color(0xFF3A1829), Color(0xFFF9A8D4),
            "Amber is in a coma: she can't move or speak, she hears everything around her, and she suspects her husband is hiding the truth.",
            "Claustrophobic twist thriller with clever misdirection.", 78, 85, 90, 84, 90),
        BookVolume("tt_9", "The Maidens", "Alex Michaelides", BookThemeStyle.THRILLERS_TWISTS, "Sharp & Twisty", 352, "9781250304452",
            Color(0xFF2A193D), Color(0xFFC4B5FD),
            "At Cambridge University, a group therapist investigates a secret society of students linked to ritualistic murders.",
            "Academic mystery with short chapters and a twist finale.", 78, 84, 88, 86, 88),
        BookVolume("tt_10", "The Guest List", "Lucy Foley", BookThemeStyle.THRILLERS_TWISTS, "Bingeable", 320, "9780062868930",
            Color(0xFF1C2D3A), Color(0xFFBAE6FD),
            "A storm cuts off a remote Irish island during a celebrity wedding—and one guest turns up dead.",
            "Classic locked-island whodunit with fast alternating chapters.", 74, 80, 90, 84, 92),
        BookVolume("tt_11", "Sharp Objects", "Gillian Flynn", BookThemeStyle.THRILLERS_TWISTS, "Dark & Intense", 254, "9780307341556",
            Color(0xFF421824), Color(0xFFFBCFE8),
            "A reporter returns to her Missouri hometown to cover two murders and confronts her own family's psychological ghosts.",
            "Compact, razor-edged psychological noir.", 80, 85, 90, 88, 88),
        BookVolume("tt_12", "The Couple Next Door", "Shari Lapena", BookThemeStyle.THRILLERS_TWISTS, "Breakneck", 320, "9780735221086",
            Color(0xFF3B1A26), Color(0xFFFDA4AF),
            "When a baby vanishes during a dinner party next door, every neighbor's alibi begins to crack.",
            "Rapid-fire domestic twists on nearly every page.", 70, 78, 89, 82, 95),
        BookVolume("tt_13", "The Woman in the Window", "A.J. Finn", BookThemeStyle.THRILLERS_TWISTS, "Hitchcockian", 429, "9780062678416",
            Color(0xFF1E293B), Color(0xFF93C5FD),
            "An agoraphobic child psychologist spies on her new neighbors across the street and witnesses something she wasn't meant to see.",
            "Classic Rear-Window suspense with unreliable perception.", 76, 82, 90, 84, 86),
        BookVolume("tt_14", "And Then There Were None", "Agatha Christie", BookThemeStyle.THRILLERS_TWISTS, "Masterpiece Mystery", 272, "9780062073488",
            Color(0xFF18181B), Color(0xFFFDE047),
            "Ten strangers lured to an isolated island mansion are accused of past crimes—and eliminated one by one.",
            "The blueprint for every locked-room thriller ever written.", 80, 90, 92, 80, 92),
        BookVolume("tt_15", "The Murder of Roger Ackroyd", "Agatha Christie", BookThemeStyle.THRILLERS_TWISTS, "Genius Twist", 288, "9780062073563",
            Color(0xFF292524), Color(0xFFFCD34D),
            "Hercule Poirot comes out of retirement in an English village to solve a blackmail-driven murder with one of mystery fiction's boldest twists.",
            "Unmatched puzzle-box detective craft.", 80, 92, 89, 82, 86),
        BookVolume("tt_16", "Rock Paper Scissors", "Alice Feeney", BookThemeStyle.THRILLERS_TWISTS, "Twisty Weekend", 304, "9781250266101",
            Color(0xFF1E1B4B), Color(0xFFC4B5FD),
            "A workaholic screenwriter and his wife win a weekend getaway to a remote Scottish chapel—where neither is who they claim.",
            "Snowbound isolation and clever anniversary secrets.", 76, 84, 90, 84, 90),
        BookVolume("tt_17", "The Push", "Ashley Audrain", BookThemeStyle.THRILLERS_TWISTS, "Gripping Drama", 307, "9781984881663",
            Color(0xFF450A0A), Color(0xFFFCA5A5),
            "A tense psychological portrait of motherhood as Blythe begins to suspect something is deeply wrong with her young daughter.",
            "Visceral, fast-moving emotional thriller.", 78, 80, 91, 92, 90),
        BookVolume("tt_18", "The Thursday Murder Club", "Richard Osman", BookThemeStyle.THRILLERS_TWISTS, "Clever & Warm", 382, "9781984880987",
            Color(0xFF14532D), Color(0xFFBBF7D0),
            "Four spirited retirees in a peaceful English village meet weekly to investigate unsolved murders—until a real one lands on their doorstep.",
            "Witty, warm mystery with sharp deduction.", 78, 82, 88, 90, 84),
        BookVolume("tt_19", "Da Vinci Code", "Dan Brown", BookThemeStyle.THRILLERS_TWISTS, "Breakneck", 489, "9780307474278",
            Color(0xFF422006), Color(0xFFFDE68A),
            "A midnight murder inside the Louvre launches symbologist Robert Langdon on a code-breaking race across Paris and London.",
            "Short cliffhanger chapters and non-stop puzzle momentum.", 82, 84, 91, 70, 96),
        BookVolume("tt_20", "How to Kill Men and Get Away With It", "Katy Brent", BookThemeStyle.THRILLERS_TWISTS, "Darkly Funny", 352, "9780008548360",
            Color(0xFF4C0519), Color(0xFFFBCFE8),
            "A darkly comedic thriller following an influencer who accidentally becomes a vigilante serial killer and has to cover her tracks.",
            "Sharp, irreverent dark humor with brisk pacing.", 82, 76, 89, 80, 92),

        // --- 3. EMOTIONAL & HISTORICAL (20) ---
        BookVolume("eh_1", "The Stationery Shop of Tehran", "Marjan Kamali", BookThemeStyle.EMOTIONAL_HISTORICAL, "Rich & Heartfelt", 320, "9781489293572",
            Color(0xFF4A2B12), Color(0xFFFCD34D),
            "Separated on the eve of their marriage during the 1953 coup in Tehran, Roya and Bahman reunite sixty years later.",
            "Tender, unforgettable story of lost love and resilience.", 82, 68, 92, 96, 80),
        BookVolume("eh_2", "As Long as the Lemon Trees Grow", "Zoulfa Katouh", BookThemeStyle.EMOTIONAL_HISTORICAL, "Sweeping & Moving", 432, "9780316351393",
            Color(0xFF3D2912), Color(0xFFFDE68A),
            "In war-torn Homs, a young pharmacy student torn between duty and survival meets a boy fighting to keep hope alive.",
            "Deeply moving emotional stakes with vivid humanity.", 84, 70, 94, 96, 84),
        BookVolume("eh_3", "A Thousand Splendid Suns", "Khaled Hosseini", BookThemeStyle.EMOTIONAL_HISTORICAL, "Sweeping & Moving", 384, "9781594483851",
            Color(0xFF4A2518), Color(0xFFFDE68A),
            "Two generations of Afghan women form an unbreakable bond across three decades of upheaval, sacrifice, and courage.",
            "Profound emotional power and unforgettable characters.", 82, 72, 95, 98, 84),
        BookVolume("eh_4", "The Kite Runner", "Khaled Hosseini", BookThemeStyle.EMOTIONAL_HISTORICAL, "Sweeping & Moving", 371, "9781594631931",
            Color(0xFF1E3A5F), Color(0xFF93C5FD),
            "A haunting story of childhood friendship, betrayal, and a decades-long journey toward redemption across Kabul and California.",
            "Gripping emotional momentum that stays with you for years.", 82, 74, 94, 96, 86),
        BookVolume("eh_5", "The Shadow of the Wind", "Carlos Ruiz Zafón", BookThemeStyle.EMOTIONAL_HISTORICAL, "Lush & Gripping", 487, "9780143034902",
            Color(0xFF382414), Color(0xFFFCD34D),
            "In 1945 Barcelona, young Daniel selects a mysterious novel in the Cemetery of Forgotten Books and uncovers a labyrinth of love and tragedy.",
            "Blends gothic mystery with rich post-war emotional drama.", 88, 80, 94, 90, 82),
        BookVolume("eh_6", "The Nightingale", "Kristin Hannah", BookThemeStyle.EMOTIONAL_HISTORICAL, "Lush & Gripping", 440, "9780312577223",
            Color(0xFF2B2338), Color(0xFFE9D5FF),
            "Two estranged sisters in Nazi-occupied France take vastly different paths of courage and resistance to survive.",
            "High-stakes wartime drama with powerful sisterhood arcs.", 80, 72, 94, 95, 86),
        BookVolume("eh_7", "All the Light We Cannot See", "Anthony Doerr", BookThemeStyle.EMOTIONAL_HISTORICAL, "Poetic & Sweeping", 531, "9781501173219",
            Color(0xFF1E293B), Color(0xFFBAE6FD),
            "The paths of a blind French girl and a gifted German orphan boy collide in occupied Saint-Malo during World War II.",
            "Short, luminous chapters weaving fate and empathy.", 86, 76, 93, 94, 78),
        BookVolume("eh_8", "The Book Thief", "Markus Zusak", BookThemeStyle.EMOTIONAL_HISTORICAL, "Heartbreaking & Vivid", 552, "9780375842207",
            Color(0xFF27272A), Color(0xFFFCA5A5),
            "Narrated by Death, young Liesel steals books in 1939 Germany and shares their words with neighbors and a hidden Jewish boxer.",
            "Unforgettable voice celebrating the saving power of stories.", 88, 76, 94, 96, 78),
        BookVolume("eh_9", "The Palace of Illusions", "Chitra Banerjee Divakaruni", BookThemeStyle.EMOTIONAL_HISTORICAL, "Mythic & Intimate", 360, "9780307455925",
            Color(0xFF4C1D95), Color(0xFFFDE68A),
            "The Mahabharata retold through the eyes of Panchaali—her fiery birth, complex marriages, friendships, and role in a world-altering war.",
            "Intimate psychological reimagining of an epic classic.", 88, 78, 92, 94, 82),
        BookVolume("eh_10", "The Forest of Enchantments", "Chitra Banerjee Divakaruni", BookThemeStyle.EMOTIONAL_HISTORICAL, "Poignant & Strong", 368, "9789353025984",
            Color(0xFF14532D), Color(0xFFBBF7D0),
            "Sita writes her own story of the Ramayana, illuminating duty, love, exile, and quiet strength.",
            "Deeply empathetic voice bringing fresh perspective to timeless myth.", 86, 76, 91, 95, 80),
        BookVolume("eh_11", "The Seven Husbands of Evelyn Hugo", "Taylor Jenkins Reid", BookThemeStyle.EMOTIONAL_HISTORICAL, "Glamorous & Gripping", 389, "9781501161933",
            Color(0xFF064E3B), Color(0xFF6EE7B7),
            "Reclusive Old Hollywood icon Evelyn Hugo finally tells her life story to an unknown magazine reporter—revealing a shocking tie.",
            "Addictive storytelling with sharp emotional turns.", 80, 72, 93, 92, 90),
        BookVolume("eh_12", "Pachinko", "Min Jin Lee", BookThemeStyle.EMOTIONAL_HISTORICAL, "Multi-Generational", 490, "9781455563920",
            Color(0xFF1E3A8A), Color(0xFF93C5FD),
            "Across four generations in 20th-century Korea and Japan, one family endures exile, sacrifice, and quiet triumph.",
            "Sweeping human saga rooted in dignity and perseverance.", 84, 76, 91, 95, 76),
        BookVolume("eh_13", "A Man Called Ove", "Fredrik Backman", BookThemeStyle.EMOTIONAL_HISTORICAL, "Warm & Witty", 337, "9781476738024",
            Color(0xFF472118), Color(0xFFFCA5A5),
            "A grumpy widower's rigid daily inspection routine is dismantled when a boisterous young family moves in next door.",
            "Laugh-out-loud warmth paired with genuine heartbreak.", 78, 66, 90, 96, 84),
        BookVolume("eh_14", "The Song of Achilles", "Madeline Miller", BookThemeStyle.EMOTIONAL_HISTORICAL, "Lyrical & Moving", 378, "9780062060624",
            Color(0xFF365314), Color(0xFFFEF08A),
            "Told by Patroclus, the devotion between an exiled prince and the golden warrior Achilles unfolds toward the Trojan War.",
            "Passionate, devastating retelling of Greek legend.", 86, 72, 94, 95, 80),
        BookVolume("eh_15", "Before We Were Strangers", "Renée Carlino", BookThemeStyle.EMOTIONAL_HISTORICAL, "Heartfelt & Brisk", 336, "9781501105777",
            Color(0xFF3F2329), Color(0xFFFDA4AF),
            "Fifteen years after losing touch in New York, two former lovers reconnect through a missed-connection ad.",
            "Bittersweet second-chance story with brisk chapters.", 76, 62, 88, 92, 86),
        BookVolume("eh_16", "Never Let Me Go", "Kazuo Ishiguro", BookThemeStyle.EMOTIONAL_HISTORICAL, "Haunting & Subtle", 288, "9781400078776",
            Color(0xFF2C2638), Color(0xFFD8B4FE),
            "Former students of an idyllic English boarding school piece together the quiet, unsettling truth of their purpose.",
            "Quietly devastating exploration of memory and humanity.", 88, 82, 90, 94, 72),
        BookVolume("eh_17", "The Alchemist", "Paulo Coelho", BookThemeStyle.EMOTIONAL_HISTORICAL, "Fable & Soul", 208, "9780062315007",
            Color(0xFF4A3114), Color(0xFFFDE68A),
            "An Andalusian shepherd journeys to the Egyptian pyramids in search of treasure and discovers his Personal Legend.",
            "Short, timeless parable about purpose and listening to your heart.", 84, 68, 86, 84, 86),
        BookVolume("eh_18", "Where the Crawdads Sing", "Delia Owens", BookThemeStyle.EMOTIONAL_HISTORICAL, "Atmospheric Mystery", 384, "9780735219090",
            Color(0xFF14532D), Color(0xFFBAE6FD),
            "Raised alone in the North Carolina marshes, Kya becomes a suspect when a local town golden boy is found dead.",
            "Combines coming-of-age solitude with a courtroom mystery.", 82, 74, 91, 88, 80),
        BookVolume("eh_19", "Eleanor Oliphant Is Completely Fine", "Gail Honeyman", BookThemeStyle.EMOTIONAL_HISTORICAL, "Quirky & Touching", 336, "9780735220690",
            Color(0xFF1E3A8A), Color(0xFFFDE047),
            "Socially awkward Eleanor lives by a strict schedule until a small act of kindness cracks open her lonely world.",
            "Compassionate, humorous portrait of healing and connection.", 80, 72, 89, 95, 82),
        BookVolume("eh_20", "The Guernsey Literary and Potato Peel Pie Society", "Mary Ann Shaffer", BookThemeStyle.EMOTIONAL_HISTORICAL, "Charming & Warm", 274, "9780385341004",
            Color(0xFF3F2E1D), Color(0xFFFED7AA),
            "In 1946 London, a writer exchanges letters with an eccentric island book club formed during the German occupation.",
            "Witty epistolary charm celebrating books and resilience.", 82, 70, 88, 92, 84),

        // --- 4. LEADERSHIP & MIND (20) ---
        BookVolume("lm_1", "Extreme Ownership", "Jocko Willink & Leif Babin", BookThemeStyle.LEADERSHIP_MIND, "Crisp & Practical", 320, "9781250067050",
            Color(0xFF133A2E), Color(0xFF6EE7B7),
            "Navy SEAL combat leaders translate high-stakes battlefield lessons into clear accountability and decentralized command for teams.",
            "Zero-fluff leadership principles backed by vivid real stories.", 74, 86, 82, 80, 92),
        BookVolume("lm_2", "The Dichotomy of Leadership", "Jocko Willink & Leif Babin", BookThemeStyle.LEADERSHIP_MIND, "Crisp & Practical", 320, "9781250195777",
            Color(0xFF1E293B), Color(0xFF93C5FD),
            "How great leaders balance opposing forces—caring deeply while enforcing standards, leading while stepping back.",
            "Nuanced follow-up on practical leadership balance.", 76, 88, 80, 84, 90),
        BookVolume("lm_3", "The Courage to Be Disliked", "Ichiro Kishimi", BookThemeStyle.LEADERSHIP_MIND, "Punchy Dialogue", 288, "9781501197277",
            Color(0xFF243447), Color(0xFF93C5FD),
            "A dialogue between a philosopher and a young man exploring Adlerian psychology, personal agency, and letting go of external approval.",
            "Fast, conversational format that reframes interpersonal stress.", 86, 90, 82, 88, 90),
        BookVolume("lm_4", "The Difficulty of Being Good", "Gurcharan Das", BookThemeStyle.LEADERSHIP_MIND, "Ethical Depth", 434, "9780198063810",
            Color(0xFF422006), Color(0xFFFCD34D),
            "Examines real-world dharma, moral dilemmas, and leadership ethics through the flawed characters of the Mahabharata.",
            "Connects ancient Indian epic dilemmas to modern work and ethics.", 88, 92, 84, 90, 78),
        BookVolume("lm_5", "The 5 Dysfunctions of a Team", "Patrick Lencioni", BookThemeStyle.LEADERSHIP_MIND, "Crisp Fable", 229, "9780787960759",
            Color(0xFF17362C), Color(0xFF6EE7B7),
            "A sharp leadership fable dissecting trust, healthy conflict, commitment, and accountability inside executive teams.",
            "Reads like a story while giving an immediately usable team model.", 76, 84, 84, 88, 94),
        BookVolume("lm_6", "The Advantage", "Patrick Lencioni", BookThemeStyle.LEADERSHIP_MIND, "Crisp & Practical", 240, "9780470941522",
            Color(0xFF1B3644), Color(0xFF7DD3FC),
            "Why organizational health and team clarity beat every other competitive advantage—with a clear playbook to align leaders.",
            "Direct, actionable blueprint for cohesive teams.", 75, 86, 78, 84, 92),
        BookVolume("lm_7", "Radical Candor", "Kim Scott", BookThemeStyle.LEADERSHIP_MIND, "Crisp & Practical", 272, "9781250103505",
            Color(0xFF3B2814), Color(0xFFFCD34D),
            "How managers can care personally while challenging directly so direct reports grow without micromanagement.",
            "Practical coaching scripts and feedback frameworks for managers.", 78, 84, 80, 92, 90),
        BookVolume("lm_8", "Atomic Habits", "James Clear", BookThemeStyle.LEADERSHIP_MIND, "Ultra-Actionable", 320, "9780735211292",
            Color(0xFF1E293B), Color(0xFFFCD34D),
            "How tiny 1% system adjustments and identity shifts compound into remarkable personal and professional habits.",
            "Crisp chapters packed with immediate behavioral takeaways.", 76, 84, 80, 76, 94),
        BookVolume("lm_9", "Thinking, Fast and Slow", "Daniel Kahneman", BookThemeStyle.LEADERSHIP_MIND, "Deep Psychology", 499, "9780374533557",
            Color(0xFF33291E), Color(0xFFE5D5B7),
            "Nobel laureate Daniel Kahneman unpacks System 1 intuition and System 2 deliberate reasoning—and the biases that trip us up.",
            "Foundational cognitive science on human judgment and bias.", 86, 96, 78, 82, 74),
        BookVolume("lm_10", "The Psychology of Money", "Morgan Housel", BookThemeStyle.LEADERSHIP_MIND, "Short & Insightful", 256, "9780857197689",
            Color(0xFF14532D), Color(0xFF86EFAC),
            "Nineteen short stories exploring how ego, pride, patience, and human behavior shape financial decisions far more than spreadsheets.",
            "Bite-sized chapters blending storytelling with behavioral insight.", 80, 86, 84, 82, 94),
        BookVolume("lm_11", "Start with Why", "Simon Sinek", BookThemeStyle.LEADERSHIP_MIND, "Inspiring & Clear", 256, "9781591846444",
            Color(0xFF1E3A8A), Color(0xFF93C5FD),
            "Why inspiring leaders and organizations communicate from purpose outward rather than starting with features.",
            "Clear Golden Circle framework for motivating teams.", 78, 80, 80, 84, 88),
        BookVolume("lm_12", "Dare to Lead", "Brené Brown", BookThemeStyle.LEADERSHIP_MIND, "Empathetic & Bold", 320, "9780399592522",
            Color(0xFF4C1D95), Color(0xFFE9D5FF),
            "Research-backed guide to brave leadership, psychological safety, tough conversations, and building trust.",
            "Grounds emotional intelligence in concrete leadership habits.", 80, 82, 82, 94, 86),
        BookVolume("lm_13", "Multipliers", "Liz Wiseman", BookThemeStyle.LEADERSHIP_MIND, "Sharp & Practical", 336, "9780061964398",
            Color(0xFF0F766E), Color(0xFF99F6E4),
            "Contrasts leaders who drain intelligence from rooms with Multipliers who amplify the capability of everyone around them.",
            "Essential shift from individual contributor to talent amplifier.", 78, 86, 80, 88, 88),
        BookVolume("lm_14", "The Making of a Manager", "Julie Zhuo", BookThemeStyle.LEADERSHIP_MIND, "Relatable & Crisp", 288, "9780735219564",
            Color(0xFF312E81), Color(0xFFC7D2FE),
            "A candid field guide to transitioning from individual contributor to leading people, running 1:1s, and hiring well.",
            "Tactical, modern advice for new and growing team managers.", 78, 82, 82, 90, 92),
        BookVolume("lm_15", "Never Split the Difference", "Chris Voss", BookThemeStyle.LEADERSHIP_MIND, "Gripping & Tactical", 288, "9780062407801",
            Color(0xFF18181B), Color(0xFFFCA5A5),
            "A former FBI hostage negotiator shares tactical empathy, mirroring, and calibrated questions for high-stakes conversations.",
            "Reads like a thriller while teaching real negotiation psychology.", 80, 88, 88, 92, 94),
        BookVolume("lm_16", "Influence", "Robert Cialdini", BookThemeStyle.LEADERSHIP_MIND, "Classic Psychology", 336, "9780061241895",
            Color(0xFF3F2E1D), Color(0xFFFCD34D),
            "The seven universal principles of persuasion—reciprocity, commitment, social proof, authority, liking, scarcity, and unity.",
            "Landmark behavioral psychology study on why people say yes.", 82, 92, 80, 88, 84),
        BookVolume("lm_17", "Man's Search for Meaning", "Viktor E. Frankl", BookThemeStyle.LEADERSHIP_MIND, "Profound & Short", 184, "9780807014271",
            Color(0xFF27272A), Color(0xFFE4E4E7),
            "Psychiatrist Viktor Frankl's memoir of surviving Nazi concentration camps and his logotherapy insight on finding purpose in suffering.",
            "Short, life-anchoring classic on resilience and inner freedom.", 86, 88, 90, 94, 86),
        BookVolume("lm_18", "Deep Work", "Cal Newport", BookThemeStyle.LEADERSHIP_MIND, "Focused & Sharp", 304, "9781455586691",
            Color(0xFF1E293B), Color(0xFF7DD3FC),
            "Rules for focused cognitive success in a distracted world—protecting blocks of deep concentration for high-value output.",
            "Practical playbook for protecting focus and deep thinking.", 78, 90, 78, 70, 88),
        BookVolume("lm_19", "Turn the Ship Around!", "L. David Marquet", BookThemeStyle.LEADERSHIP_MIND, "Empowering Story", 272, "9781591846406",
            Color(0xFF0C4A6E), Color(0xFFBAE6FD),
            "How a nuclear submarine captain replaced top-down orders with leader-leader intent to turn the worst-performing ship into the best.",
            "Concrete real-world story on empowering teams to own decisions.", 80, 86, 86, 86, 90),
        BookVolume("lm_20", "Grit", "Angela Duckworth", BookThemeStyle.LEADERSHIP_MIND, "Research-Driven", 352, "9781501111112",
            Color(0xFF451A03), Color(0xFFFDE68A),
            "Psychologist Angela Duckworth reveals why passion and long-term perseverance beat raw talent alone.",
            "Engaging behavioral research on deliberate practice and stamina.", 78, 86, 82, 82, 86),

        // --- 5. SCI-FI & BIG IDEAS (20) ---
        BookVolume("sf_1", "Dark Matter", "Blake Crouch", BookThemeStyle.SCIFI_BIG_IDEAS, "Breakneck", 342, "9781101904220",
            Color(0xFF17253B), Color(0xFFE0B85A),
            "Jason Dessen is abducted into an alternate version of his life and must navigate quantum superposition to return to his family.",
            "Relentless quantum-multiverse thriller with emotional core.", 94, 90, 96, 82, 98),
        BookVolume("sf_2", "Recursion", "Blake Crouch", BookThemeStyle.SCIFI_BIG_IDEAS, "Breakneck", 336, "9781524759780",
            Color(0xFF113537), Color(0xFF5EEAD4),
            "A neuroscientist's memory-reactivation chair accidentally allows people to rewrite the past—shattering collective reality.",
            "Mind-bending time-and-memory thriller with breakneck velocity.", 94, 92, 96, 84, 98),
        BookVolume("sf_3", "Project Hail Mary", "Andy Weir", BookThemeStyle.SCIFI_BIG_IDEAS, "Fast & Clever", 496, "9780593135204",
            Color(0xFF1E224A), Color(0xFFC4B5FD),
            "Ryland Grace wakes up alone aboard a deep-space ship with amnesia and must solve an extinction-level solar mystery.",
            "Inventive science problem-solving and unforgettable friendship.", 92, 94, 95, 84, 92),
        BookVolume("sf_4", "Upgrade", "Blake Crouch", BookThemeStyle.SCIFI_BIG_IDEAS, "Breakneck", 352, "9780593157534",
            Color(0xFF1A2B3C), Color(0xFF93C5FD),
            "After a gene-editing attack rewires his brain, Logan Ramsay becomes exponentially smarter—and hunted by the architect behind it.",
            "High-speed bio-thriller exploring human cognitive evolution.", 92, 90, 93, 76, 96),
        BookVolume("sf_5", "The Martian", "Andy Weir", BookThemeStyle.SCIFI_BIG_IDEAS, "Fast & Clever", 387, "9780553418026",
            Color(0xFF4A2511), Color(0xFFFDBA74),
            "Left behind on Mars after a dust storm, botanist-engineer Mark Watney uses chemistry, grit, and dry humor to survive.",
            "Witty, high-stakes engineering survival that never drags.", 88, 92, 94, 78, 92),
        BookVolume("sf_6", "Pines (Wayward Pines #1)", "Blake Crouch", BookThemeStyle.SCIFI_BIG_IDEAS, "Breakneck", 320, "9781612183954",
            Color(0xFF14332A), Color(0xFF6EE7B7),
            "Secret Service agent Ethan Burke wakes up in an idyllic Idaho town surrounded by an electrified fence where nobody can leave.",
            "Pure mystery-box adrenaline with a huge sci-fi reveal.", 90, 86, 94, 74, 96),
        BookVolume("sf_7", "The Three-Body Problem", "Cixin Liu", BookThemeStyle.SCIFI_BIG_IDEAS, "Cosmic & Deep", 400, "9780765382030",
            Color(0xFF1E293B), Color(0xFF7DD3FC),
            "A secret Cold War astrophysics project makes first contact with an alien civilization facing chaotic three-sun extinction.",
            "Mind-expanding physics concepts on an epic cosmic scale.", 96, 96, 88, 72, 82),
        BookVolume("sf_8", "Ready Player One", "Ernest Cline", BookThemeStyle.SCIFI_BIG_IDEAS, "Breakneck", 384, "9780307887443",
            Color(0xFF2E1A47), Color(0xFFD8B4FE),
            "In 2045, humanity escapes into the OASIS virtual universe, where a hidden Easter egg hunt decides the fate of the grid.",
            "Fast-paced VR treasure hunt packed with puzzles and momentum.", 90, 84, 94, 74, 94),
        BookVolume("sf_9", "All Systems Red (Murderbot #1)", "Martha Wells", BookThemeStyle.SCIFI_BIG_IDEAS, "Short & Witty", 144, "9781250186928",
            Color(0xFF2A1F3D), Color(0xFFC4B5FD),
            "A self-aware security android hacks its own governor module—and mostly just wants to binge-watch serials while protecting its crew.",
            "Crisp, hilarious 144-page sci-fi novella you can finish tonight.", 88, 84, 90, 84, 94),
        BookVolume("sf_10", "Exhalation", "Ted Chiang", BookThemeStyle.SCIFI_BIG_IDEAS, "Brilliant Stories", 352, "9781101947883",
            Color(0xFF1E293B), Color(0xFFFDE68A),
            "Nine dazzling speculative stories exploring free will, digital pets, memory perfection, and parallel-world communication.",
            "Every story delivers a sharp philosophical and scientific spark.", 96, 96, 88, 82, 86),
        BookVolume("sf_11", "Stories of Your Life and Others", "Ted Chiang", BookThemeStyle.SCIFI_BIG_IDEAS, "Mind-Expanding", 281, "9781101972120",
            Color(0xFF172554), Color(0xFF93C5FD),
            "Includes the inspiration for Arrival—linguistics, alien perception of time, and deeply human choices.",
            "Emotionally resonant hard-idea sci-fi.", 95, 95, 90, 86, 84),
        BookVolume("sf_12", "Dune", "Frank Herbert", BookThemeStyle.SCIFI_BIG_IDEAS, "Epic World", 688, "9780441172719",
            Color(0xFF78350F), Color(0xFFFDE68A),
            "On the desert planet Arrakis, young Paul Atreides navigates imperial betrayal, ecology, and prophetic destiny.",
            "Monumental sci-fi politics, strategy, and world-building.", 94, 90, 92, 76, 74),
        BookVolume("sf_13", "Ender's Game", "Orson Scott Card", BookThemeStyle.SCIFI_BIG_IDEAS, "Tactical & Fast", 324, "9780812550702",
            Color(0xFF0F172A), Color(0xFF38BDF8),
            "A gifted boy is recruited to an orbital Battle School to train through zero-gravity war games for humanity's survival.",
            "Sharp tactical games and psychological depth.", 88, 90, 93, 84, 92),
        BookVolume("sf_14", "Children of Time", "Adrian Tchaikovsky", BookThemeStyle.SCIFI_BIG_IDEAS, "Evolutionary Epic", 600, "9780316452502",
            Color(0xFF14532D), Color(0xFF86EFAC),
            "The last remnants of humanity encounter a terraformed world where an accelerated evolutionary experiment took an unexpected turn.",
            "Bold, inventive evolutionary science fiction.", 96, 94, 90, 76, 80),
        BookVolume("sf_15", "The Hitchhiker's Guide to the Galaxy", "Douglas Adams", BookThemeStyle.SCIFI_BIG_IDEAS, "Absurd & Quick", 224, "9780345391803",
            Color(0xFF1E3A8A), Color(0xFFFDE047),
            "Seconds before Earth is demolished for a hyperspace bypass, Arthur Dent is rescued by an alien researcher with a towel.",
            "Fast, iconic comic sci-fi.", 94, 82, 88, 72, 90),
        BookVolume("sf_16", "Flowers for Algernon", "Daniel Keyes", BookThemeStyle.SCIFI_BIG_IDEAS, "Heartbreaking Genius", 311, "9780156030304",
            Color(0xFF27272A), Color(0xFFE5E7EB),
            "An experimental surgery triples Charlie Gordon's IQ, chronicled through his own progress reports as his mind expands.",
            "Unforgettable blend of cognitive science and deep empathy.", 90, 90, 94, 96, 84),
        BookVolume("sf_17", "1984", "George Orwell", BookThemeStyle.SCIFI_BIG_IDEAS, "Chilling Classic", 328, "9780451524935",
            Color(0xFF3F3F46), Color(0xFFFCA5A5),
            "Under the total surveillance of Big Brother, Winston Smith risks everything for forbidden thought and truth.",
            "Timeless dystopian warning on language, truth, and power.", 88, 92, 90, 84, 84),
        BookVolume("sf_18", "Brave New World", "Aldous Huxley", BookThemeStyle.SCIFI_BIG_IDEAS, "Visionary", 288, "9780060850524",
            Color(0xFF1E293B), Color(0xFF93C5FD),
            "A futuristic society engineered for effortless pleasure and conditioning confronts a visitor who values real feeling.",
            "Piercing critique of comfort, conditioning, and freedom.", 90, 92, 86, 80, 82),
        BookVolume("sf_19", "The Giver", "Lois Lowry", BookThemeStyle.SCIFI_BIG_IDEAS, "Crisp & Moving", 240, "9780544336261",
            Color(0xFF18181B), Color(0xFFBAE6FD),
            "In a colorless community without pain or choice, twelve-year-old Jonas is chosen to receive the memories of humanity's past.",
            "Short, gripping classic about memory and emotion.", 86, 82, 92, 90, 90),
        BookVolume("sf_20", "Red Rising", "Pierce Brown", BookThemeStyle.SCIFI_BIG_IDEAS, "Relentless", 382, "9780345539809",
            Color(0xFF7F1D1D), Color(0xFFFCA5A5),
            "A low-caste Mars miner infiltrates the ruling elite's brutal war academy to spark a revolution from within.",
            "High-adrenaline sci-fi rebellion with non-stop momentum.", 88, 82, 94, 80, 96)
    )
}

object ReadingDnaEngine {
    /**
     * Computes a research-anchored Reading DNA profile from all books the user has rated, saved, or completed.
     * Constructs:
     * 1. Openness to Experience (Big Five): curiosity for imaginative/novel ideas & varied worlds
     * 2. Need for Cognition: preference for puzzles, twists, strategy & analytical engagement
     * 3. Narrative Transportation: deep story immersion & emotional transportability
     * 4. Social / Perspective Cognition: Theory-of-Mind engagement with character motives & human relationships
     * 5. Pacing Momentum: preference for brisk velocity vs slow-burn pacing
     */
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
                    // Disliking a slow book boosts Pacing Momentum preference & pushes away from its low-momentum traits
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

/**
 * Public Google Books Volume Search (NO OAuth or Google Cloud SHA-1 required!)
 * Lets users search any book they've read or want to add after their first Top 100 calibration.
 */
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

/**
 * Complete Persistence + Full Local Backup File Export/Import:
 * Saves every book, rating, theme, custom backdrop URI, selected styles, baseline DNA, and live DNA!
 */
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

        // Also include live DNA & Reading Personality in the backup file for readability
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

            // Ensure any new Top 100 titles not in older backup are also merged seamlessly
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
