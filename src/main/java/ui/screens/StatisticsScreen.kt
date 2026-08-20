package com.example.runningtracker.ui.screens

import android.content.Context
import android.graphics.Color
import android.widget.LinearLayout
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.example.runningtracker.data.Run
import com.example.runningtracker.data.formatDateInEST
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.ValueFormatter
import com.github.mikephil.charting.utils.ColorTemplate
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun StatisticsScreen(navController: NavHostController, runViewModel: RunViewModel = viewModel()) {
    val runs by runViewModel.allRuns.collectAsState(initial = emptyList())

    var sortOption by remember { mutableStateOf("Date") }
    val sortOptions = listOf("Date", "Longest Distance", "Fastest Speed")

    val chartModes = listOf("Weekly", "Monthly", "Yearly")
    var chartMode by remember { mutableStateOf("Monthly") }

    val sortedRuns = when (sortOption) {
        "Longest Distance" -> runs.sortedByDescending { it.distanceInMeters }
        "Fastest Speed" -> runs.sortedByDescending { it.avgSpeed }
        else -> runs.sortedByDescending { it.date }
    }

    val totalDistanceInMiles = runs.sumOf { it.distanceInMeters } / 1609.34f
    val totalTimeInMinutes = runs.sumOf { it.timeInMillis } / 60000f
    val avgSpeed = if (runs.isNotEmpty()) totalDistanceInMiles / (totalTimeInMinutes / 60f) else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Run Statistics",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Column(modifier = Modifier.align(Alignment.CenterHorizontally)) {
            Text(text = "Total Runs: ${runs.size}")
            Text(text = "Total Distance: %.2f miles".format(totalDistanceInMiles))
            Text(text = "Avg Speed: %.2f mph".format(avgSpeed))
        }

        Spacer(modifier = Modifier.height(16.dp))

        RunStatisticsBarChart(sortedRuns, chartMode)

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Sort by:")
                DropdownMenuBox(
                    selectedOption = sortOption,
                    options = sortOptions,
                    onOptionSelected = { sortOption = it }
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Chart by:")
                DropdownMenuBox(
                    selectedOption = chartMode,
                    options = chartModes,
                    onOptionSelected = { chartMode = it }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Run History",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )

        Spacer(modifier = Modifier.height(8.dp))

        RunHistoryList(runs = sortedRuns, navController = navController, sortOption = sortOption)
    }
}

@Composable
fun RunStatisticsBarChart(runs: List<Run>, chartMode: String) {
    val context = LocalContext.current

    AndroidView(
        factory = { ctx: Context ->
            BarChart(ctx).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    600
                )

                description.isEnabled = false
                xAxis.position = XAxis.XAxisPosition.BOTTOM
                axisRight.isEnabled = false
                axisLeft.axisMinimum = 0f

                val dateFormat = when (chartMode) {
                    "Yearly" -> SimpleDateFormat("yyyy", Locale.getDefault())
                    "Monthly" -> SimpleDateFormat("MMM yyyy", Locale.getDefault())
                    "Weekly" -> SimpleDateFormat("'Week' w, yyyy", Locale.getDefault())
                    else -> SimpleDateFormat("MMM yyyy", Locale.getDefault())
                }

                val groupedRuns = runs.groupBy { dateFormat.format(Date(it.date)) }

                val labels = groupedRuns.keys.sorted()
                val labelToIndex = labels.withIndex().associate { it.value to it.index.toFloat() }

                val entries = groupedRuns.map { (label, runList) ->
                    val totalMiles = runList.sumOf { it.distanceInMeters } / 1609.34f
                    BarEntry(labelToIndex[label] ?: 0f, totalMiles)
                }

                val dataSet = BarDataSet(entries, "Total Miles per $chartMode").apply {
                    color = ColorTemplate.MATERIAL_COLORS[0]
                    valueTextColor = Color.BLACK
                    valueTextSize = 12f
                }

                data = BarData(dataSet)

                xAxis.granularity = 1f
                xAxis.setDrawGridLines(false)
                xAxis.valueFormatter = object : ValueFormatter() {
                    override fun getFormattedValue(value: Float): String {
                        return labels.getOrNull(value.toInt()) ?: ""
                    }
                }

                animateY(1000)
                notifyDataSetChanged()
                invalidate()
            }
        }
    )
}

@Composable
fun DropdownMenuBox(
    selectedOption: String,
    options: List<String>,
    onOptionSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        Button(onClick = { expanded = true }) {
            Text(selectedOption)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onOptionSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun RunHistoryList(runs: List<Run>, navController: NavHostController, sortOption: String) {
    val groupedRuns = runs.groupBy {
        val sdf = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        sdf.format(Date(it.date))
    }

    LazyColumn {
        groupedRuns.forEach { (date, runsOnDate) ->
            item {
                Text(
                    text = date,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp)
                )
            }
            items(runsOnDate) { run ->
                RunCard(run, navController)
            }
        }
    }
}

@Composable
fun RunCard(run: Run, navController: NavHostController) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable { navController.navigate("runDetail/${run.id}") },
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "Run ${run.id}", style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "Distance: %.2f miles".format(run.distanceInMeters / 1609.34f),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Avg Speed: %.2f mph".format(run.avgSpeed * 0.621371f),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
