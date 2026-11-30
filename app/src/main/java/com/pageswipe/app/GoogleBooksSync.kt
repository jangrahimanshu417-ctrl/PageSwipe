package com.pageswipe.app

import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.Color
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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

    suspend fun fetchUserPlayBooks(accessToken: String): List<BookVolume> = withContext(Dispatchers.IO) {
        val results = mutableListOf<BookVolume>()
        try {
            val shelfIds = listOf("7", "0", "2")
            for (shelf in shelfIds) {
                val url = URL("https://www.googleapis.com/books/v1/mylibrary/bookshelves/$shelf/volumes?maxResults=25")
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    setRequestProperty("Authorization", "Bearer $accessToken")
                    connectTimeout = 8000
                    readTimeout = 8000
                }
                if (conn.responseCode == 200) {
                    val body = conn.inputStream.bufferedReader().readText()
                    val json = JSONObject(body)
                    val items = json.optJSONArray("items") ?: continue
                    for (i in 0 until items.length()) {
                        val vol = items.getJSONObject(i)
                        val id = vol.optString("id")
                        if (results.any { it.id == id }) continue
                        val info = vol.optJSONObject("volumeInfo") ?: continue
                        val title = info.optString("title", "Untitled Book")
                        val authorsArr = info.optJSONArray("authors")
                        val author = if (authorsArr != null && authorsArr.length() > 0) authorsArr.getString(0) else "Unknown Author"
                        val categoriesArr = info.optJSONArray("categories")
                        val genre = if (categoriesArr != null && categoriesArr.length() > 0) categoriesArr.getString(0) else "General & Literary"
                        val pages = info.optInt("pageCount", 320)
                        val synopsis = info.optString("description", "Synced directly from your Google Play Books library.")
                        results.add(
                            BookVolume(
                                id = id,
                                title = title,
                                author = author,
                                genre = genre,
                                pacing = if (pages > 460) "Sweeping & Moving" else "Fast & Clever",
                                moodTag = if (pages > 460) "Emotional & Deep" else "Gripping & Twisty",
                                pages = pages,
                                bindingColor = Color(0xFF17253B),
                                foilColor = Color(0xFFE0B85A),
                                synopsis = synopsis,
                                vibe = if (shelf == "2") ShelfVibe.YET_TO_READ else ShelfVibe.UNRATED,
                                isOwnedInPlayBooks = true
                            )
                        )
                    }
                }
                conn.disconnect()
            }
        } catch (_: Exception) {
        }
        results
    }
}
