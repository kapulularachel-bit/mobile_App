package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.LocalPhone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ClinicEntity
import com.example.data.GrowthRecordEntity
import com.example.util.WhoCalculator
import kotlin.math.roundToInt

@Composable
fun WhoGrowthChart(
    records: List<GrowthRecordEntity>,
    gender: String,
    chartType: String = "Weight-for-Age", // "Weight-for-Age" or "Height-for-Age"
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val sortedRecords = records.sortedBy { WhoCalculator.calculateAgeInMonths(it.date) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "WHO $chartType Standard ($gender)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.size(10.dp).background(Color(0xFF2E7D32), CircleShape))
                    Text("Normal", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                    Box(modifier = Modifier.size(10.dp).background(Color(0xFFF57C00), CircleShape))
                    Text("MAM", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                    Box(modifier = Modifier.size(10.dp).background(Color(0xFFD84315), CircleShape))
                    Text("SAM", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Canvas container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                    .padding(8.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val width = size.width
                    val height = size.height

                    val paddingLeft = 40f
                    val paddingBottom = 40f
                    val paddingTop = 10f
                    val paddingRight = 10f

                    val chartWidth = width - paddingLeft - paddingRight
                    val chartHeight = height - paddingTop - paddingBottom

                    // X Axis: 0 to 24 Months
                    val xMax = 24.0
                    // Y Axis: Weight 0 to 18kg or Height 45 to 110cm
                    val yMin = if (chartType == "Weight-for-Age") 0.0 else 45.0
                    val yMax = if (chartType == "Weight-for-Age") 16.0 else 100.0
                    val yRange = yMax - yMin

                    // Draw grid lines & reference bands
                    val stepsX = 6
                    for (i in 0..stepsX) {
                        val months = (i * (xMax / stepsX))
                        val x = paddingLeft + (months / xMax * chartWidth).toFloat()
                        // Draw grid vertical lines
                        drawLine(
                            color = Color.LightGray.copy(alpha = 0.5f),
                            start = Offset(x, paddingTop),
                            end = Offset(x, height - paddingBottom),
                            strokeWidth = 1f
                        )
                    }

                    val stepsY = 4
                    for (i in 0..stepsY) {
                        val valY = yMin + (i * (yRange / stepsY))
                        val y = height - paddingBottom - ((valY - yMin) / yRange * chartHeight).toFloat()
                        // Draw grid horizontal lines
                        drawLine(
                            color = Color.LightGray.copy(alpha = 0.5f),
                            start = Offset(paddingLeft, y),
                            end = Offset(width - paddingRight, y),
                            strokeWidth = 1f
                        )
                    }

                    // Pre-calculate points for WHO reference lines (Median, -2SD, -3SD)
                    val refPointsMedian = mutableListOf<Offset>()
                    val refPointsMAM = mutableListOf<Offset>()
                    val refPointsSAM = mutableListOf<Offset>()

                    for (m in 0..24) {
                        val months = m.toDouble()
                        val (median, sd) = if (chartType == "Weight-for-Age") {
                            // Fetch WFA W/A points
                            val pList = if (gender.lowercase() == "boy") {
                                listOf(3.3 to 0.4, 6.4 to 0.7, 7.9 to 0.8, 8.9 to 0.9, 9.6 to 1.0, 10.9 to 1.15, 12.2 to 1.3)
                            } else {
                                listOf(3.2 to 0.4, 5.8 to 0.6, 7.3 to 0.8, 8.2 to 0.9, 8.9 to 1.0, 10.2 to 1.1, 11.5 to 1.3)
                            }
                            // Interpolate simplified
                            getMedianSdSimple(months, pList)
                        } else {
                            // HFA
                            val pList = if (gender.lowercase() == "boy") {
                                listOf(49.9 to 1.9, 61.4 to 2.0, 67.6 to 2.1, 72.0 to 2.2, 75.7 to 2.3, 82.3 to 2.5, 87.8 to 2.8)
                            } else {
                                listOf(49.1 to 1.9, 59.8 to 2.0, 65.7 to 2.1, 70.1 to 2.2, 74.0 to 2.3, 80.7 to 2.5, 86.4 to 2.8)
                            }
                            getMedianSdSimple(months, pList)
                        }

                        val mamVal = median - (2.0 * sd)
                        val samVal = median - (3.0 * sd)

                        val x = paddingLeft + (months / xMax * chartWidth).toFloat()
                        val yMed = height - paddingBottom - ((median - yMin) / yRange * chartHeight).toFloat()
                        val yMam = height - paddingBottom - ((mamVal - yMin) / yRange * chartHeight).toFloat()
                        val ySam = height - paddingBottom - ((samVal - yMin) / yRange * chartHeight).toFloat()

                        if (months <= xMax) {
                            refPointsMedian.add(Offset(x, yMed))
                            refPointsMAM.add(Offset(x, yMam))
                            refPointsSAM.add(Offset(x, ySam))
                        }
                    }

                    // Draw reference bands as solid curves
                    drawPointsList(refPointsMedian, Color(0xFF2E7D32), strokeWidth = 3f)
                    drawPointsList(refPointsMAM, Color(0xFFF57C00), strokeWidth = 2.5f)
                    drawPointsList(refPointsSAM, Color(0xFFD84315), strokeWidth = 2.5f)

                    // Draw child's records
                    val childPoints = mutableListOf<Offset>()
                    sortedRecords.forEach { rec ->
                        val months = WhoCalculator.calculateAgeInMonths(rec.date)
                        val valY = if (chartType == "Weight-for-Age") rec.weight else rec.height
                        if (months <= xMax && valY >= yMin && valY <= yMax) {
                            val x = paddingLeft + (months / xMax * chartWidth).toFloat()
                            val y = height - paddingBottom - ((valY - yMin) / yRange * chartHeight).toFloat()
                            childPoints.add(Offset(x, y))

                            // Draw point dot
                            drawCircle(
                                color = Color(0xFF00796B),
                                radius = 8f,
                                center = Offset(x, y)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 4f,
                                center = Offset(x, y)
                            )
                        }
                    }

                    // Draw connection path for child's history
                    if (childPoints.size > 1) {
                        drawPointsList(childPoints, Color(0xFF00796B), strokeWidth = 4f, pathStyle = true)
                    }

                    // Draw axes and text labels (simplified fallback to canvas coordinates)
                    drawLine(
                        color = Color.DarkGray,
                        start = Offset(paddingLeft, paddingTop),
                        end = Offset(paddingLeft, height - paddingBottom),
                        strokeWidth = 2f
                    )
                    drawLine(
                        color = Color.DarkGray,
                        start = Offset(paddingLeft, height - paddingBottom),
                        end = Offset(width - paddingRight, height - paddingBottom),
                        strokeWidth = 2f
                    )
                }

                // Beautiful absolute overlay labels using standard text composables to avoid canvas paint overhead and guarantee styling
                Box(modifier = Modifier.fillMaxSize()) {
                    // Y Axis Labels
                    val yMin = if (chartType == "Weight-for-Age") 0.0 else 45.0
                    val yMax = if (chartType == "Weight-for-Age") 16.0 else 100.0
                    val unit = if (chartType == "Weight-for-Age") "kg" else "cm"

                    Column(
                        modifier = Modifier.fillMaxHeight().width(35.dp).padding(bottom = 35.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        Text("${yMax.toInt()}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                        Text("${((yMax + yMin) / 2).toInt()}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                        Text("${yMin.toInt()}$unit", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    }

                    // X Axis Labels
                    Row(
                        modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 40.dp).height(20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("0m", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                        Text("6m", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                        Text("12m", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                        Text("18m", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                        Text("24m", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray)
                    }
                }
            }
        }
    }
}

private fun getMedianSdSimple(months: Double, pList: List<Pair<Double, Double>>): Pair<Double, Double> {
    val mIndex = (months / 4.0).toInt().coerceIn(0, pList.size - 1)
    val nextIndex = (mIndex + 1).coerceIn(0, pList.size - 1)
    val fract = (months % 4.0) / 4.0

    val p1 = pList[mIndex]
    val p2 = pList[nextIndex]

    val median = p1.first + fract * (p2.first - p1.first)
    val sd = p1.second + fract * (p2.second - p1.second)
    return Pair(median, sd)
}

private fun drawPointsList(points: List<Offset>, color: Color, strokeWidth: Float, pathStyle: Boolean = false) {
    if (points.isEmpty()) return
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size) {
            lineTo(points[i].x, points[i].y)
        }
    }
}

// Draw list helper extension for canvas
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPointsList(
    points: List<Offset>,
    color: Color,
    strokeWidth: Float
) {
    if (points.size < 2) return
    for (i in 0 until points.size - 1) {
        drawLine(
            color = color,
            start = points[i],
            end = points[i + 1],
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPointsList(
    points: List<Offset>,
    color: Color,
    strokeWidth: Float,
    pathStyle: Boolean
) {
    if (points.size < 2) return
    for (i in 0 until points.size - 1) {
        drawLine(
            color = color,
            start = points[i],
            end = points[i + 1],
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun InteractiveMalawiMap(
    clinics: List<ClinicEntity>,
    selectedClinic: ClinicEntity?,
    onSelectClinic: (ClinicEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Interactive Proximity Map (Lilongwe / Malawi)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Showing offline health centres and nutrition CMAM clinics",
                fontSize = 12.sp,
                color = Color.Gray,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(Color(0xFFE0F2F1).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize().clickable {
                    // Click on map toggles selections
                }) {
                    val w = size.width
                    val h = size.height

                    // Draw a visual simplified outline of Lake Malawi (blue) and districts
                    val lakePath = Path().apply {
                        moveTo(w * 0.75f, h * 0.05f)
                        quadraticTo(w * 0.70f, h * 0.30f, w * 0.65f, h * 0.45f)
                        quadraticTo(w * 0.68f, h * 0.55f, w * 0.85f, h * 0.65f)
                        quadraticTo(w * 0.90f, h * 0.35f, w * 0.85f, h * 0.10f)
                        close()
                    }
                    drawPath(lakePath, Color(0xFFB2EBF2))

                    // Draw Lake label
                    // Draw Lilongwe central reference dot
                    drawCircle(
                        color = Color.LightGray,
                        radius = 120f,
                        center = Offset(w * 0.45f, h * 0.48f),
                        style = Stroke(width = 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)))
                    )

                    // Draw clinics pinpoints on Canvas
                    clinics.forEachIndexed { index, clinic ->
                        // Standard coordinate mapper to Lilongwe proximity
                        val x = when (clinic.name) {
                            "Kamuzu Central Hospital" -> w * 0.46f
                            "Bwaila Hospital Under-5 Clinic" -> w * 0.43f
                            "Mitundu Community Hospital" -> w * 0.39f
                            "Chikwawa District Hospital Nutrition Centre" -> w * 0.52f
                            "Queen Elizabeth Central Hospital Pediatric SAM Ward" -> w * 0.58f
                            "Zomba Central Hospital Under-5 Unit" -> w * 0.64f
                            else -> w * (0.3f + (index * 0.07f) % 0.5f)
                        }

                        val y = when (clinic.name) {
                            "Kamuzu Central Hospital" -> h * 0.45f
                            "Bwaila Hospital Under-5 Clinic" -> h * 0.49f
                            "Mitundu Community Hospital" -> h * 0.65f
                            "Chikwawa District Hospital Nutrition Centre" -> h * 0.85f
                            "Queen Elizabeth Central Hospital Pediatric SAM Ward" -> h * 0.78f
                            "Zomba Central Hospital Under-5 Unit" -> h * 0.72f
                            else -> h * (0.2f + (index * 0.12f) % 0.6f)
                        }

                        val isSelected = selectedClinic?.id == clinic.id

                        drawCircle(
                            color = if (isSelected) Color(0xFFD84315) else Color(0xFF00695C),
                            radius = if (isSelected) 14f else 9f,
                            center = Offset(x, y)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = if (isSelected) 6f else 4f,
                            center = Offset(x, y)
                        )
                    }
                }

                // Labels overlays
                Text(
                    "Lake\nMalawi",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF00838F),
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 25.dp, end = 35.dp)
                )

                Text(
                    "Central Region (Lilongwe)",
                    fontSize = 10.sp,
                    color = Color.Gray,
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Proximity Details
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                clinics.take(3).forEach { clinic ->
                    val isSelected = selectedClinic?.id == clinic.id
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectClinic(clinic) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = clinic.name,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = clinic.type,
                                fontSize = 9.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }
            }

            selectedClinic?.let { clinic ->
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(clinic.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.LocationOn, contentDescription = "Location", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                            Text("Services: ${clinic.services}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.LocalPhone, contentDescription = "Phone", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                            Text("Contact: ${clinic.phone}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
