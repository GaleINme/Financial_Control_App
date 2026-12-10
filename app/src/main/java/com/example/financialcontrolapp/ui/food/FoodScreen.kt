package com.example.financialcontrolapp.ui.food

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.financialcontrolapp.data.local.entity.DishEstimate
import com.example.financialcontrolapp.data.local.entity.MealEntity
import com.example.financialcontrolapp.ui.components.AiShimmerCard
import com.example.financialcontrolapp.ui.components.AppCard
import com.example.financialcontrolapp.ui.components.CalorieSemiCircleGauge
import com.example.financialcontrolapp.ui.components.EmptyStateView
import com.example.financialcontrolapp.ui.components.InlineStatusBanner
import com.example.financialcontrolapp.ui.components.MacroProgressBar
import com.example.financialcontrolapp.ui.components.SectionHeader
import com.example.financialcontrolapp.ui.components.StatusPill
import com.example.financialcontrolapp.ui.components.formatRelativeTime
import com.example.financialcontrolapp.ui.theme.AppTheme
import com.example.financialcontrolapp.ui.theme.tabular
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun FoodScreen(viewModel: FoodViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showLogMethodSheet by remember { mutableStateOf(false) }
    var showCameraDialog by remember { mutableStateOf(false) }
    var showCameraRationaleDialog by remember { mutableStateOf(false) }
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

    val launchCamera = {
        val hasCam = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA,
        ) == PackageManager.PERMISSION_GRANTED
        val activity = context as? android.app.Activity
        when {
            hasCam -> showCameraDialog = true
            activity != null &&
                androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.CAMERA,
                ) -> showCameraRationaleDialog = true
            else -> cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    FoodContent(
        state = state,
        showCameraDeniedBanner = showCameraDeniedBanner,
        decodeDishesSummary = { json ->
            viewModel.decodeDishes(json).joinToString(", ") { "${it.name} (${it.portion})" }
        },
        onOpenLogSheet = { showLogMethodSheet = true },
        onOpenAppSettings = {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        },
        onDeleteMeal = viewModel::deleteMeal,
        onClearMessages = viewModel::clearMessages,
    )

    if (showCameraRationaleDialog) {
        AlertDialog(
            onDismissRequest = { showCameraRationaleDialog = false },
            title = { Text("Camera Permission Required") },
            text = {
                Text("LifeOS uses your camera only when you capture a meal photo for calorie and macro tracking. Photos are stored locally and sent to Gemini only when you submit them.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCameraRationaleDialog = false
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                ) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCameraRationaleDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showLogMethodSheet) {
        LogMealMethodSheet(
            onTakePhoto = {
                showLogMethodSheet = false
                launchCamera()
            },
            onPickGallery = {
                showLogMethodSheet = false
                galleryPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onManualEntry = {
                showLogMethodSheet = false
                viewModel.openManualDraft()
            },
            onDismiss = { showLogMethodSheet = false },
        )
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
        NutritionReviewSheet(
            initialDraft = draft,
            onSave = viewModel::saveReviewedMeal,
            onDismiss = viewModel::dismissDraft,
        )
    }
}

@Composable
fun FoodContent(
    state: FoodUiState,
    showCameraDeniedBanner: Boolean,
    decodeDishesSummary: (String) -> String,
    onOpenLogSheet: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onDeleteMeal: (Long) -> Unit,
    onClearMessages: () -> Unit,
) {
    val colors = AppTheme.colors
    val haptic = LocalHapticFeedback.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Calorie & Macro Hero Card
            item {
                AppCard(
                    contentPadding = PaddingValues(18.dp),
                    verticalSpacing = 16.dp,
                ) {
                    CalorieSemiCircleGauge(
                        consumed = state.todayCaloriesIn,
                        target = state.calorieTarget,
                        burned = state.healthConnectActiveBurn,
                    )

                    HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.7f))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        MacroProgressBar(
                            label = "Protein",
                            currentGrams = state.todayProteinGrams,
                            targetGrams = state.proteinTargetGrams,
                            color = colors.positive,
                        )
                        MacroProgressBar(
                            label = "Carbs",
                            currentGrams = state.todayCarbsGrams,
                            targetGrams = state.carbsTargetGrams,
                            color = colors.accent,
                        )
                        MacroProgressBar(
                            label = "Fat",
                            currentGrams = state.todayFatGrams,
                            targetGrams = state.fatTargetGrams,
                            color = colors.food,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.elevatedSurface)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = colors.health,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = "Health Connect Burn",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                            )
                        }
                        Text(
                            text = "${state.healthConnectActiveBurn} active · ${state.healthConnectTotalBurn} total kcal",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                        )
                    }
                }
            }

            if (showCameraDeniedBanner) {
                item {
                    InlineStatusBanner(
                        icon = Icons.Rounded.Warning,
                        title = "Camera Permission Needed",
                        message = "Grant Camera permission in Settings to snap meals directly, or pick a photo from Gallery.",
                        accent = colors.food,
                        actionLabel = "Settings",
                        onAction = onOpenAppSettings,
                    )
                }
            }

            if (state.isAnalyzingPhoto) {
                item {
                    AiShimmerCard(
                        label = "Gemini Vision analyzing dishes, portions & macros…",
                        accentColor = colors.food,
                    )
                }
            }

            state.errorMessage?.let { err ->
                item {
                    InlineStatusBanner(
                        icon = Icons.Rounded.Warning,
                        title = "Nutrition Vision Note",
                        message = err,
                        accent = colors.food,
                        actionLabel = "OK",
                        onAction = onClearMessages,
                    )
                }
            }

            state.statusMessage?.let { msg ->
                item {
                    InlineStatusBanner(
                        icon = Icons.Rounded.Check,
                        title = "Meal Logged",
                        message = msg,
                        accent = colors.positive,
                        actionLabel = "OK",
                        onAction = onClearMessages,
                    )
                }
            }

            // Meal Timeline Header
            item {
                SectionHeader(
                    title = "Meal Timeline",
                    subtitle = "${state.todayMeals.size} today · ${state.allMeals.size} total logged",
                )
            }

            if (state.allMeals.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Rounded.Restaurant,
                        title = "No meals logged yet",
                        description = "Snap a meal photo or pick from Gallery to auto-estimate dishes, calories, and macros.",
                        accentColor = colors.food,
                        actionLabel = "Log your first meal",
                        onAction = onOpenLogSheet,
                    )
                }
            } else {
                items(state.allMeals, key = { it.id }) { meal ->
                    MealTimelineCard(
                        meal = meal,
                        dishesSummary = decodeDishesSummary(meal.dishesJson),
                        onDelete = { onDeleteMeal(meal.id) },
                    )
                }
            }
        }

        // Prominent Camera FAB
        ExtendedFloatingActionButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenLogSheet()
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            shape = RoundedCornerShape(18.dp),
            containerColor = colors.food,
            contentColor = if (colors.isDark) Color(0xFF1F1200) else Color.White,
            icon = { Icon(Icons.Rounded.CameraAlt, contentDescription = null) },
            text = { Text("Log Meal", style = MaterialTheme.typography.labelLarge) },
        )
    }
}

@Composable
private fun MealTimelineCard(
    meal: MealEntity,
    dishesSummary: String,
    onDelete: () -> Unit,
) {
    val colors = AppTheme.colors
    val tagAccent = when (meal.mealTag) {
        "Breakfast" -> colors.food
        "Lunch" -> colors.positive
        "Dinner" -> colors.secondaryAccent
        else -> colors.accent
    }

    AppCard(
        contentPadding = PaddingValues(14.dp),
        cornerRadius = 18.dp,
    ) {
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
                        .size(74.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.elevatedSurface),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tagAccent.copy(alpha = if (colors.isDark) 0.14f else 0.10f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restaurant,
                        contentDescription = null,
                        tint = tagAccent,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = meal.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(
                        text = "${meal.totalCalories} kcal",
                        accentColor = colors.food,
                        tabular = true,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusPill(text = meal.mealTag, accentColor = tagAccent)
                    Text(
                        text = formatRelativeTime(meal.timestamp),
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = colors.textMuted,
                    )
                }

                Text(
                    text = "P ${meal.proteinGrams.toInt()}g · C ${meal.carbsGrams.toInt()}g · F ${meal.fatGrams.toInt()}g",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textSecondary,
                )

                if (dishesSummary.isNotBlank()) {
                    Text(
                        text = dishesSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete meal",
                    tint = colors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LogMealMethodSheet(
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onManualEntry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = AppTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Log a Meal",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Text(
                text = "Snap or select a food photo for AI dish & macro detection, or enter manually.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )

            LogOptionRow(
                icon = Icons.Rounded.CameraAlt,
                title = "Take Photo",
                subtitle = "Capture with CameraX & analyze dishes with Gemini Vision",
                accent = colors.food,
                onClick = onTakePhoto,
            )
            LogOptionRow(
                icon = Icons.Rounded.PhotoLibrary,
                title = "Pick from Gallery",
                subtitle = "Choose an existing meal photo from your library",
                accent = colors.accent,
                onClick = onPickGallery,
            )
            LogOptionRow(
                icon = Icons.Rounded.EditNote,
                title = "Manual Entry",
                subtitle = "Type meal name, calories, and macros directly",
                accent = colors.positive,
                onClick = onManualEntry,
            )
        }
    }
}

@Composable
private fun LogOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
) {
    val colors = AppTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.elevatedSurface)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = if (colors.isDark) 0.16f else 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        }
    }
}

private data class EditableDishRow(
    val id: Int,
    val baseDish: DishEstimate,
    val name: String,
    val portionScale: Float = 1f,
) {
    val scaledCalories: Int get() = (baseDish.calories * portionScale).roundToInt()
    val scaledProtein: Double get() = baseDish.proteinGrams * portionScale
    val scaledCarbs: Double get() = baseDish.carbsGrams * portionScale
    val scaledFat: Double get() = baseDish.fatGrams * portionScale

    fun toDishEstimate(): DishEstimate = DishEstimate(
        name = name.ifBlank { baseDish.name },
        portion = if (portionScale == 1f) {
            baseDish.portion
        } else {
            "${String.format(Locale.US, "%.1f", portionScale)}× ${baseDish.portion}"
        },
        calories = scaledCalories,
        proteinGrams = scaledProtein,
        carbsGrams = scaledCarbs,
        fatGrams = scaledFat,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NutritionReviewSheet(
    initialDraft: PendingMealDraft,
    onSave: (PendingMealDraft) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = AppTheme.colors
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember { mutableStateOf(initialDraft.title) }
    var mealTag by remember { mutableStateOf(initialDraft.mealTag) }
    var notes by remember { mutableStateOf(initialDraft.notes) }

    val editableDishes = remember(initialDraft) {
        mutableStateListOf<EditableDishRow>().apply {
            initialDraft.dishes.forEachIndexed { idx, dish ->
                add(EditableDishRow(id = idx, baseDish = dish, name = dish.name, portionScale = 1f))
            }
        }
    }

    // Overall portion slider for manual/no-dish drafts
    var overallScale by remember { mutableFloatStateOf(1f) }
    var manualCaloriesText by remember { mutableStateOf(initialDraft.totalCalories.toString()) }
    var manualProteinText by remember { mutableStateOf(initialDraft.proteinGrams.toInt().toString()) }
    var manualCarbsText by remember { mutableStateOf(initialDraft.carbsGrams.toInt().toString()) }
    var manualFatText by remember { mutableStateOf(initialDraft.fatGrams.toInt().toString()) }

    val hasDishRows = editableDishes.isNotEmpty()
    val computedCalories = if (hasDishRows) {
        editableDishes.sumOf { it.scaledCalories }
    } else {
        ((manualCaloriesText.toIntOrNull() ?: initialDraft.totalCalories) * overallScale).roundToInt()
    }
    val computedProtein = if (hasDishRows) {
        editableDishes.sumOf { it.scaledProtein }
    } else {
        (manualProteinText.toDoubleOrNull() ?: initialDraft.proteinGrams) * overallScale
    }
    val computedCarbs = if (hasDishRows) {
        editableDishes.sumOf { it.scaledCarbs }
    } else {
        (manualCarbsText.toDoubleOrNull() ?: initialDraft.carbsGrams) * overallScale
    }
    val computedFat = if (hasDishRows) {
        editableDishes.sumOf { it.scaledFat }
    } else {
        (manualFatText.toDoubleOrNull() ?: initialDraft.fatGrams) * overallScale
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Nutrition Review",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                StatusPill(
                    text = "$computedCalories kcal",
                    accentColor = colors.food,
                    tabular = true,
                )
            }

            initialDraft.localImageUri?.let { uri ->
                AsyncImage(
                    model = uri,
                    contentDescription = "Meal Preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(16.dp)),
                )
            }

            // Live Macro Summary Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.elevatedSurface)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceAround,
            ) {
                MacroSummaryPill("Protein", "${computedProtein.toInt()}g", colors.positive)
                MacroSummaryPill("Carbs", "${computedCarbs.toInt()}g", colors.accent)
                MacroSummaryPill("Fat", "${computedFat.toInt()}g", colors.food)
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Meal Name") },
                shape = RoundedCornerShape(14.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MealEntity.MEAL_TAGS.forEach { tag ->
                    FilterChip(
                        selected = mealTag == tag,
                        onClick = { mealTag = tag },
                        label = { Text(tag) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.food.copy(alpha = 0.18f),
                            selectedLabelColor = colors.food,
                        ),
                    )
                }
            }

            // Interactive Editable Dish Rows with Portion Sliders
            if (hasDishRows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Detected Dishes & Portions",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    TextButton(
                        onClick = {
                            val nextId = (editableDishes.maxOfOrNull { it.id } ?: 0) + 1
                            editableDishes.add(
                                EditableDishRow(
                                    id = nextId,
                                    baseDish = DishEstimate("Side Dish", "1 serving", 150, 8.0, 18.0, 5.0),
                                    name = "Side Dish",
                                ),
                            )
                        },
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Dish")
                    }
                }

                editableDishes.forEachIndexed { index, row ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.elevatedSurface)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = row.name,
                                onValueChange = { updatedName ->
                                    editableDishes[index] = row.copy(name = updatedName)
                                },
                                label = { Text("Dish") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${row.scaledCalories} kcal",
                                    style = MaterialTheme.typography.labelLarge.tabular(),
                                    color = colors.food,
                                )
                                Text(
                                    text = "${String.format(Locale.US, "%.1f", row.portionScale)}×",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = colors.textSecondary,
                                )
                            }
                            IconButton(
                                onClick = { editableDishes.removeAt(index) },
                                modifier = Modifier.size(30.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Remove dish",
                                    tint = colors.textMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Portion",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary,
                            )
                            Slider(
                                value = row.portionScale,
                                onValueChange = { v ->
                                    val snapped = (v * 10f).roundToInt() / 10f
                                    editableDishes[index] = row.copy(portionScale = snapped)
                                },
                                valueRange = 0.25f..2.5f,
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(
                                    thumbColor = colors.food,
                                    activeTrackColor = colors.food,
                                ),
                            )
                        }
                    }
                }
            } else {
                // Manual calorie + macro inputs with overall portion slider
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.elevatedSurface)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Portion Size Multiplier",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary,
                        )
                        Text(
                            text = "${String.format(Locale.US, "%.1f", overallScale)}×",
                            style = MaterialTheme.typography.labelLarge.tabular(),
                            color = colors.food,
                        )
                    }
                    Slider(
                        value = overallScale,
                        onValueChange = { overallScale = (it * 10f).roundToInt() / 10f },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.food,
                            activeTrackColor = colors.food,
                        ),
                    )
                }

                OutlinedTextField(
                    value = manualCaloriesText,
                    onValueChange = { manualCaloriesText = it },
                    label = { Text("Base Calories (kcal)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = manualProteinText,
                        onValueChange = { manualProteinText = it },
                        label = { Text("Protein g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = manualCarbsText,
                        onValueChange = { manualCarbsText = it },
                        label = { Text("Carbs g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = manualFatText,
                        onValueChange = { manualFatText = it },
                        label = { Text("Fat g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Nutrition / Portion Notes") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(0.7f),
                ) {
                    Text("Discard")
                }
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSave(
                            initialDraft.copy(
                                title = title.ifBlank { "Logged Meal" },
                                mealTag = mealTag,
                                dishes = editableDishes.map { it.toDishEstimate() },
                                totalCalories = computedCalories,
                                proteinGrams = computedProtein,
                                carbsGrams = computedCarbs,
                                fatGrams = computedFat,
                                notes = notes,
                            ),
                        )
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1.3f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.food,
                        contentColor = if (colors.isDark) Color(0xFF1F1200) else Color.White,
                    ),
                ) {
                    Text("Save Meal", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun MacroSummaryPill(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = AppTheme.colors.textMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.tabular(),
            color = color,
            fontWeight = FontWeight.Bold,
        )
    }
}

@PreviewLightDark
@Composable
private fun FoodScreenPreview() {
    val now = System.currentTimeMillis()
    val sampleMeals = listOf(
        MealEntity(
            id = 1,
            timestamp = now - 2 * 3_600_000L,
            mealTag = "Lunch",
            title = "Grilled Salmon Poke Bowl",
            totalCalories = 640,
            proteinGrams = 44.0,
            carbsGrams = 68.0,
            fatGrams = 19.0,
        ),
        MealEntity(
            id = 2,
            timestamp = now - 6 * 3_600_000L,
            mealTag = "Breakfast",
            title = "Soft-Boiled Eggs & Kaya Toast",
            totalCalories = 410,
            proteinGrams = 19.0,
            carbsGrams = 48.0,
            fatGrams = 15.0,
        ),
    )
    AppTheme {
        FoodContent(
            state = FoodUiState(
                todayMeals = sampleMeals,
                allMeals = sampleMeals,
                todayCaloriesIn = 1050,
                todayProteinGrams = 63.0,
                todayCarbsGrams = 116.0,
                todayFatGrams = 34.0,
                calorieTarget = 2100,
                healthConnectActiveBurn = 420,
                healthConnectTotalBurn = 2180,
            ),
            showCameraDeniedBanner = false,
            decodeDishesSummary = { "Salmon fillet, brown rice, edamame" },
            onOpenLogSheet = {},
            onOpenAppSettings = {},
            onDeleteMeal = {},
            onClearMessages = {},
        )
    }
}
