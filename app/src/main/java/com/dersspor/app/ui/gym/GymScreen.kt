package com.dersspor.app.ui.gym

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
fun GymScreen(repo: Repository, data: AppData) {
    var sub by rememberSaveable { mutableIntStateOf(1) }
    val titles = listOf(R.string.tab_plan, R.string.tab_workout, R.string.tab_progress)
    Column(Modifier.fillMaxSize()) {
        ScreenHeader(stringResource(R.string.nav_gym))
        TabRow(selectedTabIndex = sub) {
            titles.forEachIndexed { i, t ->
                Tab(selected = sub == i, onClick = { sub = i }, text = { Text(stringResource(t)) })
            }
        }
        Column(Modifier.fillMaxSize().padding(top = 4.dp)) {
            when (sub) {
                0 -> PlanTab(repo, data)
                1 -> WorkoutTab(repo, data)
                else -> ProgressTab(data)
            }
        }
    }
}
