package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.NutritionCalculator
import com.example.data.model.UnitSystem
import com.example.data.model.WeightLogEntry
import com.example.ui.WeeklyCaloriePoint
import com.example.ui.theme.SproutThemeExtras
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Composable
fun CalorieRing(
    consumed: Int,
    burned: Int,
    target: Int,
    modifier: Modifier = Modifier,
) {
    val effectiveBudget = (target + burned).coerceAtLeast(1)
    val remaining = NutritionCalculator.remainingCalories(target, consumed, burned)
    val isOver = remaining < 0
    val rawProgress = (consumed.toFloat() / effectiveBudget.toFloat()).coerceIn(0f, 1f)
    val animatedSweep by animateFloatAsState(
        targetValue = rawProgress * 360f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "calorieRingSweep",
    )

    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryAccent = SproutThemeExtras.colors.exercise
    val overColor = SproutThemeExtras.colors.overBudget

    Box(
        modifier = modifier.size(164.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 14.dp.toPx()
            val inset = strokeWidth / 2f
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )

            if (animatedSweep > 0.5f) {
                val activeBrush = if (isOver) {
                    Brush.sweepGradient(listOf(overColor, overColor.copy(alpha = 0.85f), overColor))
                } else {
                    Brush.linearGradient(listOf(primaryColor, secondaryAccent.copy(alpha = 0.9f)))
                }
                drawArc(
                    brush = activeBrush,
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${abs(remaining)}",
                style = MaterialTheme.typography.displayMedium,
                color = if (isOver) overColor else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = if (isOver) "kcal over" else "kcal left",
                style = MaterialTheme.typography.labelMedium,
                color = if (isOver) overColor else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun MacroProgressBar(
    label: String,
    currentG: Double,
    goalG: Int,
    accentColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    val ratio = if (goalG > 0) (currentG.toFloat() / goalG.toFloat()).coerceIn(0f, 1f) else 0f
    val animatedRatio by animateFloatAsState(
        targetValue = ratio,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "macroBar_$label",
    )

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${currentG.toInt()}/${goalG}g",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
        ) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            drawRoundRect(
                color = trackColor,
                cornerRadius = radius,
                size = size,
            )
            if (animatedRatio > 0.01f) {
                drawRoundRect(
                    color = accentColor,
                    cornerRadius = radius,
                    size = Size(width = size.width * animatedRatio, height = size.height),
                )
            }
        }
    }
}

@Composable
fun HydrationProgressBar(
    currentMl: Int,
    goalMl: Int,
    modifier: Modifier = Modifier,
) {
    val ratio = if (goalMl > 0) (currentMl.toFloat() / goalMl.toFloat()).coerceIn(0f, 1f) else 0f
    val animatedRatio by animateFloatAsState(
        targetValue = ratio,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "hydrationProgress",
    )
    val waterColor = SproutThemeExtras.colors.water
    val trackColor = SproutThemeExtras.colors.waterContainer

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp),
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = trackColor,
            cornerRadius = radius,
            size = size,
        )
        if (animatedRatio > 0.01f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(waterColor.copy(alpha = 0.78f), waterColor)),
                cornerRadius = radius,
                size = Size(width = size.width * animatedRatio, height = size.height),
            )
        }
    }
}

@Composable
fun WeightTrendChart(
    entries: List<WeightLogEntry>,
    targetWeightKg: Double,
    unit: UnitSystem,
    modifier: Modifier = Modifier,
) {
    val sorted = entries.sortedBy { it.dateKey }
    val primaryColor = MaterialTheme.colorScheme.primary
    val primarySoft = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
    val guideColor = MaterialTheme.colorScheme.outline
    val targetLineColor = SproutThemeExtras.colors.carbs
    val surfaceColor = MaterialTheme.colorScheme.surface

    val displayValues = sorted.map {
        if (unit == UnitSystem.IMPERIAL) NutritionCalculator.kgToLb(it.weightKg) else it.weightKg
    }
    val displayTarget = if (unit == UnitSystem.IMPERIAL) {
        NutritionCalculator.kgToLb(targetWeightKg)
    } else targetWeightKg

    val rawMin = (displayValues + displayTarget).minOrNull() ?: 50.0
    val rawMax = (displayValues + displayTarget).maxOrNull() ?: 80.0
    val pad = max((rawMax - rawMin) * 0.25, 1.5)
    val yMin = rawMin - pad
    val yMax = rawMax + pad
    val ySpan = (yMax - yMin).coerceAtLeast(1.0)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = String.format(java.util.Locale.US, "%.1f %s", yMax, unit.weightUnit),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Goal: ${NutritionCalculator.formatWeight(targetWeightKg, unit)}",
                style = MaterialTheme.typography.labelSmall,
                color = targetLineColor,
            )
        }
        Spacer(Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
        ) {
            val w = size.width
            val h = size.height
            val horizPad = 14.dp.toPx()
            val usableW = w - horizPad * 2f

            for (i in 0..2) {
                val y = h * (i / 2f)
                drawLine(
                    color = guideColor.copy(alpha = 0.45f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            val targetY = (h - ((displayTarget - yMin) / ySpan).toFloat() * h).coerceIn(0f, h)
            drawLine(
                color = targetLineColor.copy(alpha = 0.85f),
                start = Offset(0f, targetY),
                end = Offset(w, targetY),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
            )

            if (sorted.isNotEmpty()) {
                val points = displayValues.mapIndexed { idx, value ->
                    val x = if (displayValues.size == 1) w / 2f
                    else horizPad + (idx.toFloat() / (displayValues.size - 1).toFloat()) * usableW
                    val y = (h - ((value - yMin) / ySpan).toFloat() * h).coerceIn(8.dp.toPx(), h - 8.dp.toPx())
                    Offset(x, y)
                }

                if (points.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(points.first().x, points.first().y)
                        for (i in 1 until points.size) {
                            lineTo(points[i].x, points[i].y)
                        }
                    }
                    val fillPath = Path().apply {
                        addPath(linePath)
                        lineTo(points.last().x, h)
                        lineTo(points.first().x, h)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(listOf(primarySoft, Color.Transparent)),
                    )
                    drawPath(
                        path = linePath,
                        color = primaryColor,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }

                points.forEach { pt ->
                    drawCircle(color = primaryColor, radius = 5.5.dp.toPx(), center = pt)
                    drawCircle(color = surfaceColor, radius = 2.6.dp.toPx(), center = pt)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = sorted.firstOrNull()?.let { NutritionCalculator.formatShortMonthDay(it.dateKey) }.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = String.format(java.util.Locale.US, "%.1f %s", yMin, unit.weightUnit),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = sorted.lastOrNull()?.let { NutritionCalculator.formatShortMonthDay(it.dateKey) }.orEmpty(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun WeeklyCalorieBarChart(
    points: List<WeeklyCaloriePoint>,
    targetCalories: Int,
    selectedDateKey: String,
    modifier: Modifier = Modifier,
) {
    val maxVal = max(
        targetCalories.toFloat() * 1.15f,
        (points.maxOfOrNull { max(it.netCalories, it.calories) } ?: targetCalories).toFloat() * 1.1f,
    ).coerceAtLeast(1000f)

    val primary = MaterialTheme.colorScheme.primary
    val primaryMuted = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    val over = SproutThemeExtras.colors.overBudget
    val exerciseDot = SproutThemeExtras.colors.exercise
    val targetColor = SproutThemeExtras.colors.carbs
    val track = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
        ) {
            val w = size.width
            val h = size.height
            val slotW = if (points.isNotEmpty()) w / points.size else w
            val barW = min(slotW * 0.5f, 28.dp.toPx())

            points.forEachIndexed { idx, pt ->
                val centerX = slotW * idx + slotW / 2f
                val left = centerX - barW / 2f
                drawRoundRect(
                    color = track.copy(alpha = 0.6f),
                    topLeft = Offset(left, 0f),
                    size = Size(barW, h),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                )

                val ratio = (pt.netCalories.toFloat() / maxVal).coerceIn(0f, 1f)
                val barH = ratio * h
                if (barH > 2f) {
                    val color = when {
                        pt.netCalories > targetCalories -> over
                        pt.dateKey == selectedDateKey -> primary
                        else -> primaryMuted
                    }
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(left, h - barH),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                    )
                }

                // Small active-day dot above baseline
                if (pt.burnedCalories > 0) {
                    drawCircle(
                        color = exerciseDot,
                        radius = 3.5.dp.toPx(),
                        center = Offset(centerX, 6.dp.toPx()),
                    )
                }
            }

            val targetY = (h - (targetCalories.toFloat() / maxVal) * h).coerceIn(0f, h)
            drawLine(
                color = targetColor,
                start = Offset(0f, targetY),
                end = Offset(w, targetY),
                strokeWidth = 1.6.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { pt ->
                val isSelected = pt.dateKey == selectedDateKey
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = pt.shortDay,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
