package com.pageswipe.app

import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object PlayBooksSyncHelper {
    private const val BOOKS_SCOPE = "https://www.googleapis.com/auth/books"

    data class SyncOutcome(
        val books: List<BookVolume>,
        val statusSummary: String,
        val isRealApiSuccess: Boolean
    )

    fun getSignInIntent(context: Context): Intent {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(BOOKS_SCOPE))
            .build()
        return GoogleSignIn.getClient(context, gso).signInIntent
    }

    /**
     * Fetches ALL user bookshelves dynamically (My eBooks=7, Purchased=1, Uploaded, To Read=2, Reading Now=3, Have Read=4, Favorites=0, plus any custom shelves > 1000)
     * using startIndex += 40 pagination until every volume in the user's Google Play Books account is retrieved.
     */
    suspend fun fetchAllUserPlayBooks(accessToken: String): SyncOutcome = withContext(Dispatchers.IO) {
        val results = mutableListOf<BookVolume>()
        val seenIds = mutableSetOf<String>()
        var lastErrorMsg = ""

        try {
            // 1. Discover every shelf ID belonging to the signed-in user (including custom shelves > 1000)
            val shelfIds = linkedSetOf("7", "1", "0", "2", "3", "4", "5", "6")
            val shelvesUrl = URL("https://www.googleapis.com/books/v1/mylibrary/bookshelves")
            val shelvesConn = (shelvesUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Authorization", "Bearer $accessToken")
                connectTimeout = 12000
                readTimeout = 12000
            }
            val shelvesCode = shelvesConn.responseCode
            if (shelvesCode == 200) {
                val json = JSONObject(shelvesConn.inputStream.bufferedReader().readText())
                val items = json.optJSONArray("items")
                if (items != null) {
                    for (i in 0 until items.length()) {
                        val id = items.getJSONObject(i).optString("id")
                        if (id.isNotBlank()) shelfIds.add(id)
                    }
                }
            } else {
                val errBody = runCatching { shelvesConn.errorStream?.bufferedReader()?.readText() }.getOrNull() ?: ""
                lastErrorMsg = "Google Books API HTTP $shelvesCode: ${errBody.take(140)}"
            }
            shelvesConn.disconnect()

            // 2. Paginate through every shelf (startIndex = 0, 40, 80, 120...) until items is empty
            for (shelfId in shelfIds) {
                var startIndex = 0
                val pageSize = 40
                while (true) {
                    val url = URL("https://www.googleapis.com/books/v1/mylibrary/bookshelves/$shelfId/volumes?startIndex=$startIndex&maxResults=$pageSize")
                    val conn = (url.openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        setRequestProperty("Authorization", "Bearer $accessToken")
                        connectTimeout = 12000
                        readTimeout = 12000
                    }
                    val code = conn.responseCode
                    if (code != 200) {
                        if (lastErrorMsg.isBlank()) {
                            val errBody = runCatching { conn.errorStream?.bufferedReader()?.readText() }.getOrNull() ?: ""
                            lastErrorMsg = "Shelf $shelfId HTTP $code: ${errBody.take(120)}"
                        }
                        conn.disconnect()
                        break
                    }
                    val body = conn.inputStream.bufferedReader().readText()
                    conn.disconnect()

                    val json = JSONObject(body)
                    val items: JSONArray = json.optJSONArray("items") ?: break
                    if (items.length() == 0) break

                    for (i in 0 until items.length()) {
                        val vol = items.getJSONObject(i)
                        val id = vol.optString("id")
                        if (id.isBlank() || !seenIds.add(id)) continue

                        val info = vol.optJSONObject("volumeInfo") ?: continue
                        val title = info.optString("title", "Untitled Volume")
                        val authorsArr = info.optJSONArray("authors")
                        val author = if (authorsArr != null && authorsArr.length() > 0) {
                            authorsArr.getString(0)
                        } else "Unknown Author"

                        val categoriesArr = info.optJSONArray("categories")
                        val genre = if (categoriesArr != null && categoriesArr.length() > 0) {
                            categoriesArr.getString(0).substringBefore(" /").trim()
                        } else "General & Literary"

                        val pages = info.optInt("pageCount", 320).let { if (it <= 0) 320 else it }
                        val synopsis = info.optString("description", "")
                            .replace(Regex("<[^>]*>"), "")
                            .ifBlank { "Synced directly from your Google Play Books library." }

                        val imageLinks = info.optJSONObject("imageLinks")
                        val rawThumb = imageLinks?.optString("large")
                            ?.ifBlank { imageLinks.optString("medium") }
                            ?.ifBlank { imageLinks.optString("thumbnail") }
                            ?.ifBlank { imageLinks.optString("smallThumbnail") }
                        val cleanCoverUrl = rawThumb
                            ?.replace("http://", "https://")
                            ?.replace("&edge=curl", "")

                        var isbn13: String? = null
                        val identifiers = info.optJSONArray("industryIdentifiers")
                        if (identifiers != null) {
                            for (j in 0 until identifiers.length()) {
                                val ident = identifiers.getJSONObject(j)
                                if (ident.optString("type") == "ISBN_13") {
                                    isbn13 = ident.optString("identifier")
                                    break
                                }
                            }
                        }

                        // Pre-tag shelf hint: shelf 4 is "Have Read", shelf 2 is "To Read"
                        val initialVibe = when (shelfId) {
                            "2" -> ShelfVibe.YET_TO_READ
                            else -> ShelfVibe.UNRATED
                        }

                        results.add(
                            BookVolume(
                                id = id,
                                title = title,
                                author = author,
                                genre = genre,
                                pacing = if (pages > 460) "Sweeping & Moving" else "Fast & Clever",
                                moodTag = if (pages > 460) "Emotional & Deep" else "Gripping & Twisty",
                                pages = pages,
                                coverUrl = cleanCoverUrl,
                                isbn = isbn13,
                                synopsis = synopsis,
                                vibe = initialVibe,
                                isOwnedInPlayBooks = true
                            )
                        )
                    }

                    // Keep paginating as long as items were returned (Google Books sometimes returns <40 items even when totalItems > startIndex + items.length())
                    val totalItems = json.optInt("totalItems", 0)
                    startIndex += items.length()
                    if (totalItems > 0 && startIndex >= totalItems) break
                    if (totalItems == 0 && items.length() < pageSize) break
                }
            }
        } catch (e: Exception) {
            lastErrorMsg = e.localizedMessage ?: "Network error during sync"
        }

        if (results.isNotEmpty()) {
            SyncOutcome(
                books = results,
                statusSummary = "Synced ${results.size} books across all your Play Books shelves!",
                isRealApiSuccess = true
            )
        } else {
            SyncOutcome(
                books = emptyList(),
                statusSummary = if (lastErrorMsg.isNotBlank()) {
                    "Google Play Books returned 0 books ($lastErrorMsg). Using starter shelf."
                } else {
                    "0 books returned from Google Play Books API—check Google Cloud Books API enablement."
                },
                isRealApiSuccess = false
            )
        }
    }
}
