package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodels.StudyViewModel

sealed class AppDestination(
    val route: String,
    val label: String,
    val filledIcon: ImageVector,
    val outlinedIcon: ImageVector
) {
    object Study : AppDestination("study", "Study", Icons.Filled.AutoStories, Icons.Outlined.AutoStories)
    object Ask : AppDestination("ask", "Ask & Reason", Icons.Filled.Psychology, Icons.Outlined.Psychology)
    object Research : AppDestination("research", "Research", Icons.Filled.Search, Icons.Outlined.Search)
    object Visual : AppDestination("visual", "Visuals", Icons.Filled.Palette, Icons.Outlined.Palette)
    object LiveVoice : AppDestination("voice", "Live Voice", Icons.Filled.Mic, Icons.Outlined.Mic)
    object Library : AppDestination("library", "Library", Icons.Filled.CollectionsBookmark, Icons.Outlined.CollectionsBookmark)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(viewModel: StudyViewModel) {
    var currentDestination by remember { mutableStateOf<AppDestination>(AppDestination.Study) }

    val destinations = listOf(
        AppDestination.Study,
        AppDestination.Ask,
        AppDestination.Research,
        AppDestination.Visual,
        AppDestination.LiveVoice,
        AppDestination.Library
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(
                            text = when (currentDestination) {
                                AppDestination.Study -> "OmniStudy AI"
                                AppDestination.Ask -> "AI Reasoning & Chat"
                                AppDestination.Research -> "Grounded Research"
                                AppDestination.Visual -> "Visual Studio"
                                AppDestination.LiveVoice -> "Live AI Tutor"
                                AppDestination.Library -> "Knowledge Vault"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp
                        )
                    }
                },
                actions = {
                    if (currentDestination != AppDestination.Library) {
                        IconButton(
                            onClick = { currentDestination = AppDestination.Library },
                            modifier = Modifier.testTag("action_go_library")
                        ) {
                            Icon(Icons.Outlined.BookmarkBorder, contentDescription = "Open Library")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .testTag("main_bottom_nav"),
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                destinations.forEach { dest ->
                    val isSelected = currentDestination == dest
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { currentDestination = dest },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) dest.filledIcon else dest.outlinedIcon,
                                contentDescription = dest.label
                            )
                        },
                        label = {
                            Text(
                                text = dest.label,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.testTag("nav_item_${dest.route}")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentDestination) {
                AppDestination.Study -> StudyDashboardScreen(
                    viewModel = viewModel,
                    onNavigateToAsk = { currentDestination = AppDestination.Ask },
                    onNavigateToResearch = { currentDestination = AppDestination.Research },
                    onNavigateToVisual = { currentDestination = AppDestination.Visual },
                    onNavigateToVoice = { currentDestination = AppDestination.LiveVoice }
                )
                AppDestination.Ask -> AskReasonScreen(viewModel = viewModel)
                AppDestination.Research -> ResearchScreen(viewModel = viewModel)
                AppDestination.Visual -> VisualStudioScreen(viewModel = viewModel)
                AppDestination.LiveVoice -> LiveVoiceScreen(viewModel = viewModel)
                AppDestination.Library -> LibraryScreen(viewModel = viewModel)
            }
        }
    }
}
