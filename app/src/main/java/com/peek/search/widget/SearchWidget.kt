package com.peek.search.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.peek.search.MainActivity
import com.peek.search.R

class SearchWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = SearchWidget
}

object SearchWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { Content(context) }
    }

    @Composable
    private fun Content(context: Context) {
        GlanceTheme {
            val colors = GlanceTheme.colors
            // Frosted, wallpaper-tinted pill on a transparent widget background.
            val pillColor = colors.widgetBackground.getColor(context).copy(alpha = 0.82f)
            val contentColor = colors.onSurfaceVariant.getColor(context)
            val launch = Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_AUTO_FOCUS, true)

            Box(modifier = GlanceModifier.fillMaxSize()) {
                Row(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(ColorProvider(pillColor))
                        .cornerRadius(28.dp)
                        .clickable(actionStartActivity(launch))
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_search_glyph),
                        contentDescription = null,
                        modifier = GlanceModifier.size(22.dp),
                        colorFilter = ColorFilter.tint(ColorProvider(contentColor)),
                    )
                    Spacer(modifier = GlanceModifier.width(10.dp))
                    Text(
                        text = "Search with Peek",
                        style = TextStyle(color = ColorProvider(contentColor), fontSize = 15.sp),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
