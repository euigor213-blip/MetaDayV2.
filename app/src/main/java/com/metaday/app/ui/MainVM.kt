package com.metaday.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.metaday.app.data.*
import com.metaday.app.notify.Scheduler
import com.metaday.app.widget.MetaWidget
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class MainVM(app: Application) : AndroidViewModel(app) {
    private val dao = Db.get(app).dao()
    val today = MutableStateFlow(LocalDate.now())
    val goals = dao.goals().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val progress = today.flatMapLatest { dao.progress(it.toString()) }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val focus = today.flatMapLatest { dao.focus(it.toString()) }.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val all = dao.allProgress().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    private var lastAdd: Pair<Long, Double>? = null

    init {
        val sp = app.getSharedPreferences("metaday", 0)
        if (!sp.getBoolean("seeded", false)) viewModelScope.launch {
            dao.upsertAll(listOf(
                Goal(title = "Água", category = "Saúde", type = "LITERS", target = 3.0, unit = "L", position = 0),
                Goal(title = "Estudos", category = "Estudos", type = "DURATION", target = 60.0, unit = "min", position = 1),
                Goal(title = "Short", category = "Conteúdo", type = "CHECK", target = 1.0, position = 2),
                Goal(title = "Corrida", category = "Saúde", type = "DISTANCE", target = 5.0, unit = "km", position = 3),
            ))
            sp.edit().putBoolean("seeded", true).apply()
        }
    }

    fun refreshDate() { today.value = LocalDate.now() }

    fun add(g: Goal, delta: Double) = viewModelScope.launch {
        val d = today.value.toString()
        val cur = dao.value(g.id, d) ?: 0.0
        dao.setProgress(Progress(g.id, d, maxOf(0.0, cur + delta)))
        lastAdd = g.id to delta
        MetaWidget.refresh(getApplication())
    }

    fun undo() { lastAdd?.let { (id, d) -> goals.value.firstOrNull { it.id == id }?.let { add(it, -d); lastAdd = null } } }

    fun toggle(g: Goal) { val done = (progress.value.firstOrNull { it.goalId == g.id }?.value ?: 0.0) >= g.target; add(g, if (done) -g.target else g.target) }

    fun save(g: Goal) = viewModelScope.launch {
        val id = dao.upsert(if (g.id == 0L) g.copy(position = goals.value.size) else g)
        if (g.active && g.reminderTime != null) Scheduler.schedule(getApplication(), id, g.reminderTime, g.reminderDays)
        else Scheduler.cancel(getApplication(), id)
        MetaWidget.refresh(getApplication())
    }

    fun delete(g: Goal) = viewModelScope.launch {
        Scheduler.cancel(getApplication(), g.id); dao.deleteProgress(g.id); dao.delete(g)
        MetaWidget.refresh(getApplication())
    }

    fun moveUp(g: Goal) = viewModelScope.launch {
        val l = goals.value.toMutableList(); val i = l.indexOfFirst { it.id == g.id }
        if (i > 0) { l.add(i - 1, l.removeAt(i)); dao.upsertAll(l.mapIndexed { n, x -> x.copy(position = n) }) }
    }

    fun setFocus(t: String) = viewModelScope.launch { dao.setFocus(Focus(today.value.toString(), t)) }
}
