package com.metaday.app.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.metaday.app.R
import com.metaday.app.data.Db
import com.metaday.app.data.pct
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate

class MetaWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) = refresh(c)

    companion object {
        fun refresh(c: Context) {
            CoroutineScope(Dispatchers.IO).launch {
                val dao = Db.get(c).dao()
                val goals = dao.goalsOnce().filter { it.active }
                val prog = dao.progressOnce(LocalDate.now().toString())
                val done = goals.count { g -> (prog.firstOrNull { it.goalId == g.id }?.value ?: 0.0) >= g.target }
                val v = RemoteViews(c.packageName, R.layout.meta_widget)
                v.setTextViewText(R.id.pct, "${pct(goals, prog)}% hoje")
                v.setTextViewText(R.id.count, "$done/${goals.size} metas")
                val mgr = AppWidgetManager.getInstance(c)
                mgr.updateAppWidget(mgr.getAppWidgetIds(ComponentName(c, MetaWidget::class.java)), v)
            }
        }
    }
}
