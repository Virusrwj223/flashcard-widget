package com.example.hanziwallpaper.wallpaper

import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.content.SharedPreferences
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.util.TypedValue
import android.view.MotionEvent
import android.view.SurfaceHolder
import com.example.hanziwallpaper.data.WordEntry
import com.example.hanziwallpaper.data.WordRepository
import kotlin.math.roundToInt

class VocabularyWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = VocabularyEngine()

    private inner class VocabularyEngine : Engine() {
        private val preferences by lazy {
            getSharedPreferences(WordRepository.PREFERENCES_NAME, MODE_PRIVATE)
        }

        private val cardBounds = RectF()
        private var currentWord: WordEntry? = null
        private var revealed = false
        private var isCurrentlyVisible = false
        private var advanceWhenVisibleAgain = true
        private var shuffleBag = mutableListOf<String>()
        private var lastPageIndex: Int? = null
        private var lastPageAdvanceMillis = 0L

        private val preferencesListener =
            SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key == WordRepository.WORDS_KEY || key == WordRepository.PAIR_KEY) {
                    shuffleBag.clear()
                    currentWord = null
                    revealed = false
                    if (isCurrentlyVisible) {
                        chooseNextWord()
                        drawWallpaper()
                    }
                }
            }

        override fun onCreate(surfaceHolder: SurfaceHolder) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(true)
            setOffsetNotificationsEnabled(true)
            preferences.registerOnSharedPreferenceChangeListener(preferencesListener)
        }

        override fun onDestroy() {
            preferences.unregisterOnSharedPreferenceChangeListener(preferencesListener)
            super.onDestroy()
        }

        override fun onVisibilityChanged(visible: Boolean) {
            isCurrentlyVisible = visible

            if (visible) {
                if (currentWord == null || advanceWhenVisibleAgain) {
                    chooseNextWord()
                }
                advanceWhenVisibleAgain = false
                drawWallpaper()
            } else {
                revealed = false
                advanceWhenVisibleAgain = true
            }
        }

        override fun onSurfaceChanged(
            holder: SurfaceHolder,
            format: Int,
            width: Int,
            height: Int,
        ) {
            super.onSurfaceChanged(holder, format, width, height)
            drawWallpaper()
        }

        override fun onSurfaceRedrawNeeded(holder: SurfaceHolder) {
            super.onSurfaceRedrawNeeded(holder)
            drawWallpaper()
        }

        override fun onOffsetsChanged(
            xOffset: Float,
            yOffset: Float,
            xOffsetStep: Float,
            yOffsetStep: Float,
            xPixelOffset: Int,
            yPixelOffset: Int,
        ) {
            if (xOffsetStep <= 0f) return

            val pageIndex = (xOffset / xOffsetStep).roundToInt()
            val previousPage = lastPageIndex
            lastPageIndex = pageIndex

            val now = SystemClock.elapsedRealtime()
            val pageActuallyChanged = previousPage != null && previousPage != pageIndex
            val debouncePassed = now - lastPageAdvanceMillis > PAGE_CHANGE_DEBOUNCE_MS

            if (isCurrentlyVisible && pageActuallyChanged && debouncePassed) {
                lastPageAdvanceMillis = now
                chooseNextWord()
                drawWallpaper()
            }
        }

        override fun onTouchEvent(event: MotionEvent) {
            if (event.action == MotionEvent.ACTION_UP && cardBounds.contains(event.x, event.y)) {
                if (currentWord != null && !revealed) {
                    revealed = true
                    drawWallpaper()
                }
            }
            super.onTouchEvent(event)
        }

        private fun chooseNextWord() {
            val activeWords = WordRepository.loadEnabledWords(this@VocabularyWallpaperService)
            if (activeWords.isEmpty()) {
                currentWord = null
                shuffleBag.clear()
                revealed = false
                return
            }

            val activeIds = activeWords.map { it.id }.toSet()
            shuffleBag.retainAll(activeIds)

            if (shuffleBag.isEmpty()) {
                val previousId = currentWord?.id
                shuffleBag = activeWords
                    .map { it.id }
                    .shuffled()
                    .toMutableList()

                if (shuffleBag.size > 1 && shuffleBag.first() == previousId) {
                    val first = shuffleBag.removeAt(0)
                    shuffleBag.add(first)
                }
            }

            val nextId = shuffleBag.removeAt(0)
            currentWord = activeWords.firstOrNull { it.id == nextId } ?: activeWords.first()
            revealed = false
        }

        private fun drawWallpaper() {
            val holder = surfaceHolder
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas() ?: return
                drawBackground(canvas)
                drawVocabularyCard(canvas)
            } finally {
                if (canvas != null) {
                    holder.unlockCanvasAndPost(canvas)
                }
            }
        }

        private fun drawBackground(canvas: Canvas) {
            val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    canvas.width.toFloat(),
                    canvas.height.toFloat(),
                    Color.rgb(8, 20, 37),
                    Color.rgb(25, 57, 73),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, canvas.width.toFloat(), canvas.height.toFloat(), backgroundPaint)

            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(28, 243, 181, 98)
            }
            val radius = canvas.width * 0.72f
            canvas.drawCircle(canvas.width * 0.84f, canvas.height * 0.13f, radius, glowPaint)
        }

        private fun drawVocabularyCard(canvas: Canvas) {
            val width = canvas.width.toFloat()
            val height = canvas.height.toFloat()
            val horizontalMargin = width * 0.09f
            val cardWidth = width - (horizontalMargin * 2f)
            val cardHeight = height * 0.23f            
            val cardTop = height * 0.31f

            cardBounds.set(
                horizontalMargin,
                cardTop,
                horizontalMargin + cardWidth,
                cardTop + cardHeight,
            )

            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(45, 0, 0, 0)
            }
            val shadow = RectF(cardBounds).apply { offset(0f, dp(8f)) }
            canvas.drawRoundRect(shadow, dp(26f), dp(26f), shadowPaint)

            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(238, 250, 249, 246)
            }
            canvas.drawRoundRect(cardBounds, dp(26f), dp(26f), cardPaint)

            val word = currentWord
            if (word == null) {
                drawEmptyMessage(canvas)
                return
            }

            val hasHint = revealed && word.pronunciation.isNotBlank()
            val frontHeight = cardHeight * when {
                !revealed -> 0.72f
                hasHint -> 0.38f
                else -> 0.48f
            }
            var top = cardTop + cardHeight * 0.04f
            fun section(text: String, fractionHeight: Float, size: Float, color: Int, bold: Boolean = false) {
                val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = color
                    isFakeBoldText = bold
                    textSize = sp(size)
                }
                val available = (cardWidth * 0.9f).toInt().coerceAtLeast(1)
                fun layout() = StaticLayout.Builder.obtain(text, 0, text.length, paint, available)
                    .setAlignment(Layout.Alignment.ALIGN_CENTER)
                    .setMaxLines(5)
                    .setEllipsize(TextUtils.TruncateAt.END)
                    .build()
                var block = layout()
                while (paint.textSize > sp(12f) &&
                    (block.height > fractionHeight || block.getEllipsisCount(block.lineCount - 1) > 0)) {
                    paint.textSize *= 0.9f
                    block = layout()
                }
                val scale = minOf(1f, fractionHeight / block.height.coerceAtLeast(1))
                canvas.save()
                canvas.translate(cardBounds.centerX(), top + (fractionHeight - block.height * scale) / 2)
                canvas.scale(scale, scale)
                canvas.translate(-available / 2f, 0f)
                block.draw(canvas)
                canvas.restore()
                top += fractionHeight
            }
            section(word.term, frontHeight, if (revealed) 38f else 64f, Color.rgb(15, 34, 55), true)
            if (hasHint) {
                section(word.pronunciation, cardHeight * 0.2f, 22f, Color.rgb(164, 95, 28))
            }
            if (revealed) {
                section(word.translation, cardBounds.bottom - top - cardHeight * 0.04f, 19f, Color.rgb(38, 52, 66))
            } else {
                section("Tap to reveal", cardHeight * 0.16f, 13f, Color.rgb(91, 105, 119))
            }
        }

        private fun drawEmptyMessage(canvas: Canvas) {
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(15, 34, 55)
                textAlign = Paint.Align.CENTER
                typeface = android.graphics.Typeface.create(
                    android.graphics.Typeface.SANS_SERIF,
                    android.graphics.Typeface.BOLD,
                )
                textSize = sp(25f)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(70, 84, 98)
                textAlign = Paint.Align.CENTER
                textSize = sp(16f)
            }

            canvas.drawText(
                "No active words",
                cardBounds.centerX(),
                cardBounds.centerY() - dp(14f),
                titlePaint,
            )
            canvas.drawText(
                "Open Vocabulary Wallpaper and enable one.",
                cardBounds.centerX(),
                cardBounds.centerY() + dp(22f),
                bodyPaint,
            )
        }

        private fun dp(value: Float): Float = value * resources.displayMetrics.density
        private fun sp(value: Float): Float =
            TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics)
    }

    private companion object {
        const val PAGE_CHANGE_DEBOUNCE_MS = 450L
    }
}
