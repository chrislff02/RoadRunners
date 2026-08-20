package com.example.runningtracker.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.runningtracker.data.Run
import com.example.runningtracker.data.formatDateInEST
import java.util.*

@Composable
fun HomeScreen(navController: NavController, runViewModel: RunViewModel = viewModel()) {
    val runs by runViewModel.allRuns.collectAsState(initial = emptyList())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Welcome to RoadRunners!", style = MaterialTheme.typography.headlineMedium)

        Spacer(modifier = Modifier.height(16.dp))

        Button(onClick = { navController.navigate("run") }) {
            Text(text = "Start a Run")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(text = "Run History", style = MaterialTheme.typography.headlineSmall)

        RunHistoryList(runs = runs, navController = navController)
    }
}

@Composable
fun RunHistoryList(runs: List<Run>, navController: NavController) {
    val groupedRuns = runs
        .sortedByDescending { it.date }
        .groupBy { formatDateInEST(it.date) }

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
fun RunCard(run: Run, navController: NavController) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable { navController.navigate("runDetail/${run.id}") },
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Run ${run.id}", style = MaterialTheme.typography.bodyMedium)
            Text("Distance: %.2f miles".format(run.distanceInMeters / 1609.34f), style = MaterialTheme.typography.bodyMedium)
            Text("Avg Speed: %.2f mph".format(run.avgSpeed * 0.621371f), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun MainScreen() {
    val navController = rememberNavController()
    Scaffold(
        bottomBar = { BottomNavigationBar(navController) }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("home") { HomeScreen(navController) }
            composable("run") { RunScreen(navController) }
            composable("statistics") { StatisticsScreen(navController) }
            composable("runDetail/{runId}") { backStackEntry ->
                val runId = backStackEntry.arguments?.getString("runId") ?: return@composable
                RunDetailsScreen(navController, runId)
            }
        }
    }
}

@Composable
fun BottomNavigationBar(navController: NavHostController) {
    val items = listOf(
        BottomNavItem("home", "Home"),
        BottomNavItem("run", "Run"),
        BottomNavItem("statistics", "Stats")
    )

    NavigationBar {
        val currentRoute = navController.currentBackStackEntry?.destination?.route
        items.forEach { item ->
            NavigationBarItem(
                selected = currentRoute == item.route,
                onClick = { navController.navigate(item.route) },
                label = { Text(item.label) },
                icon = { /* Optional: add icons here */ }
            )
        }
    }
}

data class BottomNavItem(val route: String, val label: String)
