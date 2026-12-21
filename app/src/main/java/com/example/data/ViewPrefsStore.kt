package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.posViewDataStore: DataStore<Preferences> by preferencesDataStore(name = "citra_abadi_view_prefs")

class ViewPrefsStore(private val context: Context) {
    private object Keys {
        val SB = stringPreferencesKey("sb")
        val CARD_W = intPreferencesKey("card_w")
        val CART_W = intPreferencesKey("cart_w")
        val IMG_RATIO = intPreferencesKey("img_ratio")
        val FOCUS = booleanPreferencesKey("focus")
        val SHOW_WS = booleanPreferencesKey("show_ws")
        val SHOW_STOCK = booleanPreferencesKey("show_stock")
        val SOUND = booleanPreferencesKey("sound")
        val SHOW_ADJ = booleanPreferencesKey("show_adj")
        val LIST_TALL = booleanPreferencesKey("list_tall")
        val PROD_VIEW = stringPreferencesKey("prod_view")
        val LAST_STAFF_USERNAME = stringPreferencesKey("last_staff_username")
    }

    val viewConfigFlow: Flow<ViewConfig> = context.posViewDataStore.data.map { p ->
        val sb = runCatching { SidebarMode.valueOf(p[Keys.SB] ?: SidebarMode.FULL.name) }
            .getOrDefault(SidebarMode.FULL)
        ViewConfig(
            sb = sb,
            cardW = (p[Keys.CARD_W] ?: 150).coerceIn(112, 260),
            cartW = (p[Keys.CART_W] ?: 392).coerceIn(290, 520),
            imgRatio = (p[Keys.IMG_RATIO] ?: 100).coerceIn(60, 140),
            focus = p[Keys.FOCUS] ?: false,
            showWs = p[Keys.SHOW_WS] ?: true,
            showStock = p[Keys.SHOW_STOCK] ?: true,
            sound = p[Keys.SOUND] ?: true,
            showAdj = p[Keys.SHOW_ADJ] ?: true,
            listTall = p[Keys.LIST_TALL] ?: false,
            prodView = p[Keys.PROD_VIEW] ?: "auto"
        )
    }

    val lastStaffUsernameFlow: Flow<String> = context.posViewDataStore.data.map { p ->
        p[Keys.LAST_STAFF_USERNAME] ?: "admin"
    }

    suspend fun saveViewConfig(cfg: ViewConfig) {
        context.posViewDataStore.edit { p ->
            p[Keys.SB] = cfg.sb.name
            p[Keys.CARD_W] = cfg.cardW
            p[Keys.CART_W] = cfg.cartW
            p[Keys.IMG_RATIO] = cfg.imgRatio
            p[Keys.FOCUS] = cfg.focus
            p[Keys.SHOW_WS] = cfg.showWs
            p[Keys.SHOW_STOCK] = cfg.showStock
            p[Keys.SOUND] = cfg.sound
            p[Keys.SHOW_ADJ] = cfg.showAdj
            p[Keys.LIST_TALL] = cfg.listTall
            p[Keys.PROD_VIEW] = cfg.prodView
        }
    }

    suspend fun saveLastStaffUsername(username: String) {
        context.posViewDataStore.edit { p ->
            p[Keys.LAST_STAFF_USERNAME] = username
        }
    }
}
