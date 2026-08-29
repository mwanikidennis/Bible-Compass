package com.example.ui.screens

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.ui.viewmodels.StudyViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VisualStudioScreen(viewModel: StudyViewModel) {
    val aspectRatio by viewModel.aspectRatio.collectAsState()
    val imageResolution by viewModel.imageResolution.collectAsState()
    val isLoading by viewModel.isVisualLoading.collectAsState()
    val statusMessage by viewModel.visualStatusMessage.collectAsState()
    val lastGeneratedImage by viewModel.lastGeneratedImage.collectAsState()

    var promptInput by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Gemini 3 Pro (Studio), 1: Gemini 3.1 Flash (Edit/Create), 2: Veo Video (Animation)

    val aspectRatios = listOf("1:1", "2:3", "3:2", "3:4", "4:3", "9:16", "16:9", "21:9")
    val resolutions = listOf("1K", "2K", "4K")

    val samplePrompts = listOf(
        "Scientific diagram of the human neuron and synaptic vesicle release",
        "High-definition 3D cross section of a plant cell with chloroplasts",
        "Detailed infographic of the Transformer neural network architecture",
        "Quantum superposition Bloch sphere representation with vectors",
        "Geological cross section of tectonic plate subduction zone"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 72.dp)
    ) {
        // Mode Selector Tab
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Gemini 3 Pro (1K/2K/4K)", fontSize = 12.sp) },
                icon = { Icon(Icons.Filled.PhotoFilter, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("tab_gemini_pro_image")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Flash Edit", fontSize = 12.sp) },
                icon = { Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("tab_flash_image_edit")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Veo Video", fontSize = 12.sp) },
                icon = { Icon(Icons.Filled.Movie, contentDescription = null, modifier = Modifier.size(16.dp)) },
                modifier = Modifier.testTag("tab_veo_video")
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(vertical = 14.dp)
        ) {
            // Prompt Card
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = when (selectedTab) {
                                0 -> "High-Definition Diagram Studio (gemini-3-pro-image-preview)"
                                1 -> "Diagram & Concept Editor (gemini-3.1-flash-image-preview)"
                                else -> "Animate Images to Video with Veo (veo-3.1-fast-generate-preview)"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = promptInput,
                            onValueChange = { promptInput = it },
                            label = { Text("Describe the diagram, model or animation...") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_visual_prompt"),
                            minLines = 2,
                            maxLines = 4
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Controls: Aspect Ratio
                        Text(
                            text = "Aspect Ratio (Required)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val availableRatios = if (selectedTab == 2) listOf("16:9", "9:16") else aspectRatios
                            items(availableRatios) { ratio ->
                                FilterChip(
                                    selected = aspectRatio == ratio,
                                    onClick = { viewModel.setAspectRatio(ratio) },
                                    label = { Text(ratio, fontSize = 11.sp) },
                                    modifier = Modifier.testTag("chip_ratio_$ratio")
                                )
                            }
                        }

                        // Controls: Image Resolution (For Gemini 3 Pro)
                        if (selectedTab == 0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Resolution Quality (1K / 2K / 4K)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                resolutions.forEach { res ->
                                    FilterChip(
                                        selected = imageResolution == res,
                                        onClick = { viewModel.setImageResolution(res) },
                                        label = { Text(res, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                                        modifier = Modifier.testTag("chip_resolution_$res")
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                if (promptInput.isNotBlank() && !isLoading) {
                                    when (selectedTab) {
                                        0 -> viewModel.generateDiagramOrImage(promptInput, isStudioPro = true)
                                        1 -> viewModel.generateDiagramOrImage(promptInput, isStudioPro = false)
                                        2 -> viewModel.generateVeoAnimation(promptInput)
                                    }
                                }
                            },
                            enabled = promptInput.isNotBlank() && !isLoading,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("button_generate_visual")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = when (selectedTab) {
                                    0 -> "Generate Studio Diagram (gemini-3-pro)"
                                    1 -> "Generate / Edit Image (gemini-3.1-flash)"
                                    else -> "Animate Video with Veo (veo-3.1-fast)"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Status Message Card
            if (statusMessage != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Info,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = statusMessage!!,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            // Image Preview Canvas
            if (lastGeneratedImage != null) {
                item {
                    val decodedBytes = remember(lastGeneratedImage) {
                        try {
                            Base64.decode(lastGeneratedImage, Base64.DEFAULT)
                        } catch (e: Exception) {
                            null
                        }
                    }
                    val bitmap = remember(decodedBytes) {
                        decodedBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_image_preview")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Generated Diagram ($aspectRatio)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = imageResolution,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Generated Diagram",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 200.dp, max = 340.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Fit
                                )
                            }
                        }
                    }
                }
            }

            // Sample Ideas
            item {
                Text(
                    text = "Prompt Inspirations",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            items(samplePrompts) { prompt ->
                Card(
                    onClick = { promptInput = prompt },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}
