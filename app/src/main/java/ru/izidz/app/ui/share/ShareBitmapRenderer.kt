package ru.izidz.app.ui.share

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.Choreographer
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

/** Renders the exact Compose share card to a bitmap without writing it to public storage. */
suspend fun renderShareCardBitmap(
    activity: Activity,
    date: java.time.LocalDate,
    lessons: List<ShareLesson>
): Bitmap = withContext(Dispatchers.Main.immediate) {
    check(!activity.isFinishing && !activity.isDestroyed) { "Экран приложения уже закрыт" }

    // A fixed 2x render density keeps the PNG crisp while bounding memory use across
    // high-density phones. Extremely long cards are rejected and safely fall back to text.
    val renderDensity = 2f
    val widthPx = (380f * renderDensity).toInt().coerceAtLeast(1)
    val maxHeightPx = (2_000f * renderDensity).toInt().coerceAtLeast(1)
    val root = activity.findViewById<ViewGroup>(android.R.id.content)
        ?: error("Не найден контейнер экрана для генерации карточки")

    val composeView = ComposeView(activity).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        translationX = -widthPx.toFloat() - 24f
    }
    root.addView(
        composeView,
        FrameLayout.LayoutParams(widthPx, ViewGroup.LayoutParams.WRAP_CONTENT)
    )

    try {
        composeView.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalDensity provides Density(renderDensity)
            ) {
                androidx.compose.material3.MaterialTheme {
                    ScheduleShareCard(date = date, lessons = lessons)
                }
            }
        }

        // Let Compose complete composition and layout on actual UI frames rather than
        // relying on a fixed delay, which was flaky on slower devices.
        composeView.requestLayout()
        awaitNextUiFrame()
        measureAndLayout(composeView, widthPx, maxHeightPx)
        awaitNextUiFrame()
        measureAndLayout(composeView, widthPx, maxHeightPx)

        val heightPx = composeView.measuredHeight
        check(heightPx > 0) { "Не удалось измерить карточку для отправки" }
        check(heightPx < maxHeightPx) { "Карточка слишком длинная для одного изображения" }
        check(widthPx.toLong() * heightPx.toLong() <= MAX_BITMAP_PIXELS) {
            "Карточка превышает безопасный размер изображения"
        }

        Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888).also { bitmap ->
            composeView.draw(Canvas(bitmap))
        }
    } finally {
        root.removeView(composeView)
        composeView.disposeComposition()
    }
}

private const val MAX_BITMAP_PIXELS = 4_000_000L

private fun measureAndLayout(view: View, widthPx: Int, maxHeightPx: Int) {
    view.measure(
        View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
        View.MeasureSpec.makeMeasureSpec(maxHeightPx, View.MeasureSpec.AT_MOST)
    )
    view.layout(0, 0, view.measuredWidth, view.measuredHeight)
}

private suspend fun awaitNextUiFrame() = suspendCancellableCoroutine<Unit> { continuation ->
    val fired = AtomicBoolean(false)
    Choreographer.getInstance().postFrameCallback {
        if (fired.compareAndSet(false, true) && continuation.isActive) {
            continuation.resume(Unit)
        }
    }
    continuation.invokeOnCancellation { fired.set(true) }
}
