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

    fun getSignInIntent(context: Context): Intent {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestScopes(Scope(BOOKS_SCOPE))
            .build()
        return GoogleSignIn.getClient(context, gso).signInIntent
    }

    /**
     * Fetches ALL user bookshelves dynamically (Purchased, Uploaded, To Read, Reading Now, Have Read, Favorites, etc.)
     * with full pagination (startIndex += 40) so large 50-100+ book libraries are imported completely with real cover URLs.
     */
    suspend fun fetchAllUserPlayBooks(accessToken: String): List<BookVolume> = withContext(Dispatchers.IO) {
        val results = mutableListOf<BookVolume>()
        val seenIds = mutableSetOf<String>()

        try {
            // 1. Discover every shelf ID belonging to the signed-in user
            val shelfIds = linkedSetOf("7", "0", "3", "4", "2", "1")
            val shelvesUrl = URL("https://www.googleapis.com/books/v1/mylibrary/bookshelves")
            val shelvesConn = (shelvesUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Authorization", "Bearer $accessToken")
                connectTimeout = 10000
                readTimeout = 10000
            }
            if (shelvesConn.responseCode == 200) {
                val json = JSONObject(shelvesConn.inputStream.bufferedReader().readText())
                val items = json.optJSONArray("items")
                if (items != null) {
                    for (i in 0 until items.length()) {
                        val id = items.getJSONObject(i).optString("id")
                        if (id.isNotBlank()) shelfIds.add(id)
                    }
                }
            }
            shelvesConn.disconnect()

            // 2. Paginate through every shelf until all volumes are retrieved
            for (shelfId in shelfIds) {
                var startIndex = 0
                val pageSize = 40
                while (true) {
                    val url = URL("https://www.googleapis.com/books/v1/mylibrary/bookshelves/$shelfId/volumes?startIndex=$startIndex&maxResults=$pageSize")
                    val conn = (url.openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        setRequestProperty("Authorization", "Bearer $accessToken")
                        connectTimeout = 10000
                        readTimeout = 10000
                    }
                    if (conn.responseCode != 200) {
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
                            .ifBlank { "Imported from your Google Play Books library." }

                        // Extract highest-resolution cover image link from Google Books API
                        val imageLinks = info.optJSONObject("imageLinks")
                        val rawThumb = imageLinks?.optString("large")
                            ?.ifBlank { imageLinks.optString("medium") }
                            ?.ifBlank { imageLinks.optString("thumbnail") }
                            ?.ifBlank { imageLinks.optString("smallThumbnail") }
                        val cleanCoverUrl = rawThumb
                            ?.replace("http://", "https://")
                            ?.replace("&edge=curl", "")

                        // Extract ISBN_13 as secondary cover fallback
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
                                vibe = ShelfVibe.UNRATED,
                                isOwnedInPlayBooks = true
                            )
                        )
                    }

                    if (items.length() < pageSize) break
                    startIndex += pageSize
                }
            }
        } catch (_: Exception) {
        }
        results
    }
}
