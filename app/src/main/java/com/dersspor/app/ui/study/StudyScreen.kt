package com.dersspor.app.ui.study

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dersspor.app.R
import com.dersspor.app.data.AppData
import com.dersspor.app.data.Repository
import com.dersspor.app.ui.ScreenHeader

@Composable
fun StudyScreen(repo: Repository, data: AppData) {
    var sub by rememberSaveable { mutableIntStateOf(0) }
    val titles = listOf(R.string.tab_schedule, R.string.tab_study, R.string.tab_deadlines, R.string.tab_todos)
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(stringResource(R.string.nav_study))
        ScrollableTabRow(selectedTabIndex = sub, edgePadding = 8.dp) {
            titles.forEachIndexed { i, t ->
                Tab(selected = sub == i, onClick = { sub = i }, text = { Text(stringResource(t)) })
            }
        }
        Column(Modifier.fillMaxSize().padding(top = 4.dp)) {
            when (sub) {
                0 -> ScheduleTab(repo, data)
                1 -> StudyTab(repo, data)
                2 -> DeadlinesTab(repo, data)
                else -> TodosTab(repo, data)
            }
        }
    }
}
