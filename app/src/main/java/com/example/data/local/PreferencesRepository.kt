package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.SocialLinks
import com.example.model.SortOption
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "narsingdi_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("app_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SORT_OPTION = stringPreferencesKey("sort_option")
        val IS_GRID_VIEW = booleanPreferencesKey("is_grid_view")
        val SHOW_HIDDEN = booleanPreferencesKey("show_hidden_files")
        val YOUTUBE_URL = stringPreferencesKey("social_youtube")
        val TELEGRAM_URL = stringPreferencesKey("social_telegram")
        val WHATSAPP_URL = stringPreferencesKey("social_whatsapp")
        val TIKTOK_URL = stringPreferencesKey("social_tiktok")
        val SAF_TREE_URIS = stringSetPreferencesKey("saf_tree_uris")
    }

    val languageFlow: Flow<AppLanguage> = context.dataStore.data.map { prefs ->
        when (prefs[Keys.LANGUAGE]) {
            AppLanguage.BENGALI.code -> AppLanguage.BENGALI
            else -> AppLanguage.ENGLISH
        }
    }

    val themeModeFlow: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name) }
            .getOrDefault(ThemeMode.LIGHT)
    }

    val sortOptionFlow: Flow<SortOption> = context.dataStore.data.map { prefs ->
        runCatching { SortOption.valueOf(prefs[Keys.SORT_OPTION] ?: SortOption.TYPE.name) }
            .getOrDefault(SortOption.TYPE)
    }

    val isGridViewFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.IS_GRID_VIEW] ?: false
    }

    val showHiddenFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.SHOW_HIDDEN] ?: false
    }

    val socialLinksFlow: Flow<SocialLinks> = context.dataStore.data.map { prefs ->
        SocialLinks(
            youtubeUrl = prefs[Keys.YOUTUBE_URL]?.takeIf { it.isNotBlank() }
                ?: SocialLinks.DEFAULT_YOUTUBE_URL,
            telegramUrl = prefs[Keys.TELEGRAM_URL]?.takeIf { it.isNotBlank() }
                ?: SocialLinks.DEFAULT_TELEGRAM_URL,
            whatsappUrl = prefs[Keys.WHATSAPP_URL]?.takeIf { it.isNotBlank() }
                ?: SocialLinks.DEFAULT_WHATSAPP_URL,
            tiktokUrl = prefs[Keys.TIKTOK_URL]?.takeIf { it.isNotBlank() }
                ?: SocialLinks.DEFAULT_TIKTOK_URL
        )
    }

    val safTreeUrisFlow: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.SAF_TREE_URIS] ?: emptySet()
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setSortOption(option: SortOption) {
        context.dataStore.edit { it[Keys.SORT_OPTION] = option.name }
    }

    suspend fun setGridView(isGrid: Boolean) {
        context.dataStore.edit { it[Keys.IS_GRID_VIEW] = isGrid }
    }

    suspend fun setShowHidden(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_HIDDEN] = show }
    }

    suspend fun saveSocialLinks(links: SocialLinks) {
        context.dataStore.edit { prefs ->
            prefs[Keys.YOUTUBE_URL] = links.youtubeUrl.trim()
            prefs[Keys.TELEGRAM_URL] = links.telegramUrl.trim()
            prefs[Keys.WHATSAPP_URL] = links.whatsappUrl.trim()
            prefs[Keys.TIKTOK_URL] = links.tiktokUrl.trim()
        }
    }

    suspend fun resetSocialLinks() {
        saveSocialLinks(SocialLinks())
    }

    suspend fun addSafTreeUri(uriString: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.SAF_TREE_URIS] ?: emptySet()
            prefs[Keys.SAF_TREE_URIS] = current + uriString
        }
    }

    suspend fun removeSafTreeUri(uriString: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.SAF_TREE_URIS] ?: emptySet()
            prefs[Keys.SAF_TREE_URIS] = current - uriString
        }
    }
}
