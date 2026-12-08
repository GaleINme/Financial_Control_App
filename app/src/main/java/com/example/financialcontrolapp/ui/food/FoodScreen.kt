package com.example.financialcontrolapp.ui.food

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.financialcontrolapp.data.local.entity.MealEntity
import com.example.financialcontrolapp.ui.components.CalorieProgressRing
import com.example.financialcontrolapp.ui.components.CommandCard
import com.example.financialcontrolapp.ui.components.EmptyStateCard
import com.example.financialcontrolapp.ui.components.InlineStatusBanner
import com.example.financialcontrolapp.ui.components.LoadingChipRow
import com.example.financialcontrolapp.ui.components.MacroProgressBar
import com.example.financialcontrolapp.ui.components.SectionHeader
import com.example.financialcontrolapp.ui.components.formatRelativeTime
import com.example.financialcontrolapp.ui.theme.AmberAccent
import com.example.financialcontrolapp.ui.theme.CyanAccent
import com.example.financialcontrolapp.ui.theme.EmeraldAccent
import com.example.financialcontrolapp.ui.theme.ObsidianSurfaceVariant
import com.example.financialcontrolapp.ui.theme.TextMuted
import com.example.financialcontrolapp.ui.theme.TextSecondary
import com.example.financialcontrolapp.ui.theme.VioletAccent
import android.content.Intent
import android.net.Uri
import android.provider.Settings

@Composable
fun FoodScreen(viewModel: FoodViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showCameraDialog by remember { mutableStateOf(false) }
    var showCameraDeniedBanner by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            showCameraDeniedBanner = false
            showCameraDialog = true
        } else {
            showCameraDeniedBanner = true
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.processMealPhoto(uri)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Daily Calorie Progress Ring & Macro Breakdown Bars
        item {
            CommandCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    CalorieProgressRing(
                        consumed = state.todayCaloriesIn,
                        target = state.calorieTarget,
                        burned = state.healthConnectActiveBurn,
                        accentColor = AmberAccent,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MacroProgressBar(
                            label = "Protein",
                            currentGrams = state.todayProteinGrams,
                            targetGrams = state.proteinTargetGrams,
                            color = EmeraldAccent,
                        )
                        MacroProgressBar(
                            label = "Carbs",
                            currentGrams = state.todayCarbsGrams,
                            targetGrams = state.carbsTargetGrams,
                            color = CyanAccent,
                        )
                        MacroProgressBar(
                            label = "Fat",
                            currentGrams = state.todayFatGrams,
                            targetGrams = state.fatTargetGrams,
                            color = AmberAccent,
                        )
                    }
                }
                Text(
                    text = "Health Connect Burn Today: ${state.healthConnectActiveBurn} active kcal · ${state.healthConnectTotalBurn} total kcal",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
        }

        // Photo Logging Buttons (CameraX, Gallery, Manual)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        val hasCam = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA,
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasCam) {
                            showCameraDialog = true
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    enabled = !state.isAnalyzingPhoto,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Snap Meal")
                }
                OutlinedButton(
                    onClick = {
                        galleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    enabled = !state.isAnalyzingPhoto,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Gallery")
                }
                IconButton(onClick = { viewModel.openManualDraft() }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Manual Meal Entry")
                }
            }
        }

        if (showCameraDeniedBanner) {
            item {
                InlineStatusBanner(
                    icon = Icons.Rounded.Warning,
                    title = "Camera Permission Needed",
                    message = "Grant Camera permission in Android Settings to snap meal photos directly, or use the Gallery picker.",
                    accent = AmberAccent,
                    actionLabel = "App Settings",
                    onAction = {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(intent) }
                    },
                )
            }
        }

        if (state.isAnalyzingPhoto) {
            item {
                CommandCard(borderColor = VioletAccent.copy(alpha = 0.5f)) {
                    LoadingChipRow("Analyzing dishes, portions, calories & macros with Gemini Vision...")
                }
            }
        }

        state.errorMessage?.let { err ->
            item {
                InlineStatusBanner(
                    icon = Icons.Rounded.Warning,
                    title = "Vision Note",
                    message = err,
                    accent = AmberAccent,
                    actionLabel = "OK",
                    onAction = { viewModel.clearMessages() },
                )
            }
        }

        state.statusMessage?.let { msg ->
            item {
                InlineStatusBanner(
                    icon = Icons.Rounded.Check,
                    title = "Meal Logged",
                    message = msg,
                    accent = EmeraldAccent,
                    actionLabel = "OK",
                    onAction = { viewModel.clearMessages() },
                )
            }
        }

        item {
            SectionHeader(
                title = "Chronological Meal Log",
                subtitle = "${state.todayMeals.size} today · ${state.allMeals.size} total logged",
            )
        }

        if (state.allMeals.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Restaurant,
                    title = "No Meals Logged Yet",
                    description = "Snap a meal photo with CameraX or pick from Gallery. Gemini estimates Asian, Malaysian, and Western dishes with full macros.",
                    actionLabel = "Log Manually",
                    onAction = { viewModel.openManualDraft() },
                )
            }
        } else {
            items(state.allMeals, key = { it.id }) { meal ->
                MealLogCard(
                    meal = meal,
                    dishesSummary = viewModel.decodeDishes(meal.dishesJson)
                        .joinToString(", ") { "${it.name} (${it.portion})" },
                    onDelete = { viewModel.deleteMeal(meal.id) },
                )
            }
        }
    }

    if (showCameraDialog) {
        MealCameraCaptureDialog(
            onImageCaptured = { uri ->
                showCameraDialog = false
                viewModel.processMealPhoto(uri)
            },
            onDismiss = { showCameraDialog = false },
        )
    }

    state.pendingDraft?.let { draft ->
        MealReviewDialog(
            initialDraft = draft,
            onSave = { viewModel.saveReviewedMeal(it) },
            onDismiss = { viewModel.dismissDraft() },
        )
    }
}

@Composable
private fun MealLogCard(
    meal: MealEntity,
    dishesSummary: String,
    onDelete: () -> Unit,
) {
    CommandCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!meal.imageUri.isNullOrBlank()) {
                AsyncImage(
                    model = meal.imageUri,
                    contentDescription = meal.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianSurfaceVariant),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianSurfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = TextMuted)
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = meal.title,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${meal.totalCalories} kcal",
                        style = MaterialTheme.typography.titleMedium,
                        color = AmberAccent,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    text = "${meal.mealTag} · ${formatRelativeTime(meal.timestamp)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
                Text(
                    text = "P ${meal.proteinGrams.toInt()}g · C ${meal.carbsGrams.toInt()}g · F ${meal.fatGrams.toInt()}g",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldAccent,
                )
                if (dishesSummary.isNotBlank()) {
                    Text(
                        text = dishesSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        maxLines = 2,
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Meal", tint = TextMuted)
            }
        }
    }
}

@Composable
private fun MealReviewDialog(
    initialDraft: PendingMealDraft,
    onSave: (PendingMealDraft) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(initialDraft.title) }
    var mealTag by remember { mutableStateOf(initialDraft.mealTag) }
    var caloriesText by remember { mutableStateOf(initialDraft.totalCalories.toString()) }
    var proteinText by remember { mutableStateOf(initialDraft.proteinGrams.toInt().toString()) }
    var carbsText by remember { mutableStateOf(initialDraft.carbsGrams.toInt().toString()) }
    var fatText by remember { mutableStateOf(initialDraft.fatGrams.toInt().toString()) }
    var notes by remember { mutableStateOf(initialDraft.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Review & Save Meal") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                initialDraft.localImageUri?.let { uri ->
                    AsyncImage(
                        model = uri,
                        contentDescription = "Meal Preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                }

                if (initialDraft.dishes.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(ObsidianSurfaceVariant)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Detected Dishes",
                            style = MaterialTheme.typography.labelLarge,
                            color = VioletAccent,
                        )
                        initialDraft.dishes.forEach { dish ->
                            Text(
                                text = "• ${dish.name} (${dish.portion}) — ${dish.calories} kcal",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Meal Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MealEntity.MEAL_TAGS.forEach { tag ->
                        FilterChip(
                            selected = mealTag == tag,
                            onClick = { mealTag = tag },
                            label = {
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            },
                        )
                    }
                }

                OutlinedTextField(
                    value = caloriesText,
                    onValueChange = { caloriesText = it },
                    label = { Text("Total Calories (kcal)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = proteinText,
                        onValueChange = { proteinText = it },
                        label = { Text("Protein g", maxLines = 1, softWrap = false) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = carbsText,
                        onValueChange = { carbsText = it },
                        label = { Text("Carbs g", maxLines = 1, softWrap = false) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = fatText,
                        onValueChange = { fatText = it },
                        label = { Text("Fat g", maxLines = 1, softWrap = false) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Portion / Nutrition Notes") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initialDraft.copy(
                            title = title.ifBlank { "Logged Meal" },
                            mealTag = mealTag,
                            totalCalories = caloriesText.toIntOrNull() ?: initialDraft.totalCalories,
                            proteinGrams = proteinText.toDoubleOrNull() ?: initialDraft.proteinGrams,
                            carbsGrams = carbsText.toDoubleOrNull() ?: initialDraft.carbsGrams,
                            fatGrams = fatText.toDoubleOrNull() ?: initialDraft.fatGrams,
                            notes = notes,
                        ),
                    )
                },
            ) {
                Text("Save Meal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Discard") }
        },
    )
}
