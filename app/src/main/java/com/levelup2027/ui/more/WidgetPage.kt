package com.levelup2027.ui.more

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.levelup2027.R
import com.levelup2027.ui.GameButton
import com.levelup2027.widget.LevelUpWidget

@Composable
fun WidgetPage() {
    val context = LocalContext.current
    val manager = AppWidgetManager.getInstance(context)

    Text(stringResource(R.string.widget_about))
    Text(stringResource(R.string.widget_resize))
    if (manager.isRequestPinAppWidgetSupported) {
        GameButton(onClick = {
            manager.requestPinAppWidget(ComponentName(context, LevelUpWidget::class.java), null, null)
        }) { Text(stringResource(R.string.widget_add)) }
    }
    Text(stringResource(R.string.widget_manual))
    Text(stringResource(R.string.widget_privacy))
}
