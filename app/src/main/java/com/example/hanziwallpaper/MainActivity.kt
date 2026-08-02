package com.example.hanziwallpaper

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.hanziwallpaper.data.WordRepository
import com.example.hanziwallpaper.ui.VocabularyEditorApp
import com.example.hanziwallpaper.wallpaper.VocabularyWallpaperService

class MainActivity : ComponentActivity() {
    private val repository by lazy { WordRepository(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            VocabularyEditorApp(
                repository = repository,
                onSetWallpaper = ::openWallpaperPreview,
            )
        }
    }

    private fun openWallpaperPreview() {
        val component = ComponentName(this, VocabularyWallpaperService::class.java)
        val directIntent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
        }

        runCatching { startActivity(directIntent) }
            .onFailure {
                startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
            }
    }
}
