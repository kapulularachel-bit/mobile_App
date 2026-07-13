package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object WhoCalculator {

    data class Point(val months: Double, val median: Double, val sd: Double)
    data class WfhPoint(val heightCm: Double, val median: Double, val sd: Double)

    private val wfaBoys = listOf(
        Point(0.0, 3.3, 0.4),
        Point(3.0, 6.4, 0.7),
        Point(6.0, 7.9, 0.8),
        Point(9.0, 8.9, 0.9),
        Point(12.0, 9.6, 1.0),
        Point(18.0, 10.9, 1.15),
        Point(24.0, 12.2, 1.3),
        Point(36.0, 14.3, 1.6),
        Point(48.0, 16.3, 1.9),
        Point(60.0, 18.3, 2.2)
    )

    private val wfaGirls = listOf(
        Point(0.0, 3.2, 0.4),
        Point(3.0, 5.8, 0.6),
        Point(6.0, 7.3, 0.8),
        Point(9.0, 8.2, 0.9),
        Point(12.0, 8.9, 1.0),
        Point(18.0, 10.2, 1.1),
        Point(24.0, 11.5, 1.3),
        Point(36.0, 13.9, 1.6),
        Point(48.0, 15.5, 1.9),
        Point(60.0, 17.5, 2.2)
    )

    private val hfaBoys = listOf(
        Point(0.0, 49.9, 1.9),
        Point(3.0, 61.4, 2.0),
        Point(6.0, 67.6, 2.1),
        Point(9.0, 72.0, 2.2),
        Point(12.0, 75.7, 2.3),
        Point(18.0, 82.3, 2.5),
        Point(24.0, 87.8, 2.8),
        Point(36.0, 96.1, 3.3),
        Point(48.0, 103.3, 3.8),
        Point(60.0, 110.0, 4.3)
    )

    private val hfaGirls = listOf(
        Point(0.0, 49.1, 1.9),
        Point(3.0, 59.8, 2.0),
        Point(6.0, 65.7, 2.1),
        Point(9.0, 70.1, 2.2),
        Point(12.0, 74.0, 2.3),
        Point(18.0, 80.7, 2.5),
        Point(24.0, 86.4, 2.8),
        Point(36.0, 95.1, 3.3),
        Point(48.0, 102.7, 3.8),
        Point(60.0, 109.4, 4.3)
    )

    private val wfhPoints = listOf(
        WfhPoint(45.0, 2.5, 0.3),
        WfhPoint(50.0, 3.3, 0.4),
        WfhPoint(55.0, 4.5, 0.5),
        WfhPoint(60.0, 5.7, 0.6),
        WfhPoint(65.0, 7.0, 0.7),
        WfhPoint(70.0, 8.2, 0.8),
        WfhPoint(75.0, 9.3, 0.9),
        WfhPoint(80.0, 10.4, 1.0),
        WfhPoint(85.0, 11.5, 1.1),
        WfhPoint(90.0, 12.7, 1.2),
        WfhPoint(95.0, 14.0, 1.35),
        WfhPoint(100.0, 15.4, 1.5),
        WfhPoint(105.0, 17.0, 1.65),
        WfhPoint(110.0, 18.7, 1.8),
        WfhPoint(115.0, 20.5, 2.0),
        WfhPoint(120.0, 22.4, 2.2)
    )

    fun calculateAgeInMonths(dobStr: String, referenceDateStr: String = getTodayStr()): Double {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return try {
            val dob = sdf.parse(dobStr) ?: return 0.0
            val ref = sdf.parse(referenceDateStr) ?: Date()
            val diffMs = ref.time - dob.time
            val days = diffMs / (1000.0 * 60 * 60 * 24)
            val months = days / 30.4375
            Math.max(0.0, months)
        } catch (e: Exception) {
            0.0
        }
    }

    fun getTodayStr(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    private fun interpolate(points: List<Point>, months: Double): Pair<Double, Double> {
        if (months <= points.first().months) return Pair(points.first().median, points.first().sd)
        if (months >= points.last().months) return Pair(points.last().median, points.last().sd)

        for (i in 0 until points.size - 1) {
            val p1 = points[i]
            val p2 = points[i + 1]
            if (months >= p1.months && months <= p2.months) {
                val fraction = (months - p1.months) / (p2.months - p1.months)
                val median = p1.median + fraction * (p2.median - p1.median)
                val sd = p1.sd + fraction * (p2.sd - p1.sd)
                return Pair(median, sd)
            }
        }
        return Pair(points.last().median, points.last().sd)
    }

    private fun interpolateWfh(heightCm: Double): Pair<Double, Double> {
        val points = wfhPoints
        if (heightCm <= points.first().heightCm) return Pair(points.first().median, points.first().sd)
        if (heightCm >= points.last().heightCm) return Pair(points.last().median, points.last().sd)

        for (i in 0 until points.size - 1) {
            val p1 = points[i]
            val p2 = points[i + 1]
            if (heightCm >= p1.heightCm && heightCm <= p2.heightCm) {
                val fraction = (heightCm - p1.heightCm) / (p2.heightCm - p1.heightCm)
                val median = p1.median + fraction * (p2.median - p1.median)
                val sd = p1.sd + fraction * (p2.sd - p1.sd)
                return Pair(median, sd)
            }
        }
        return Pair(points.last().median, points.last().sd)
    }

    fun calculateWfaZScore(weightKg: Double, ageMonths: Double, gender: String): Double {
        val points = if (gender.lowercase() == "boy") wfaBoys else wfaGirls
        val (median, sd) = interpolate(points, ageMonths)
        return ((weightKg - median) / sd * 10.0).roundToInt() / 10.0
    }

    fun calculateHfaZScore(heightCm: Double, ageMonths: Double, gender: String): Double {
        val points = if (gender.lowercase() == "boy") hfaBoys else hfaGirls
        val (median, sd) = interpolate(points, ageMonths)
        return ((heightCm - median) / sd * 10.0).roundToInt() / 10.0
    }

    fun calculateWfhZScore(weightKg: Double, heightCm: Double): Double {
        val (median, sd) = interpolateWfh(heightCm)
        return ((weightKg - median) / sd * 10.0).roundToInt() / 10.0
    }

    fun determineStatus(wfaZ: Double, hfaZ: Double, wfhZ: Double, muacCm: Double): String {
        // Red flag SAM criteria: WFH z-score < -3 OR MUAC < 11.5 cm
        if (wfhZ < -3.0 || muacCm < 11.5) {
            return "Severe Risk (SAM)"
        }
        // Yellow flag MAM criteria: -3 <= WFH < -2 OR 11.5 <= MUAC <= 12.5 OR stunting/underweight below -2
        if (wfhZ < -2.0 || muacCm <= 12.5 || wfaZ < -2.0 || hfaZ < -2.0) {
            return "Moderate Risk (MAM)"
        }
        return "Normal"
    }

    // Advice logic based on child age in months and status
    fun getFeedingAdvice(ageMonths: Double, status: String, lang: String): String {
        val isChichewa = lang.lowercase() == "chichewa"
        val statusClean = status.lowercase()

        if (statusClean.contains("severe")) {
            return if (isChichewa) {
                "Chenjezo la SAM: Chonde pitani kuchipatala kapena ku chipatala chapafupi mwachangu! Mwana wanu ali pachiwopsezo chachikulu chosowa zakudya m'thupi. Landirani zakudya zamankhwala (RUTF) kuchipatala."
            } else {
                "SAM ALERT: Please visit the nearest health facility or clinic immediately! Your child is at severe risk of malnutrition. Seek therapeutic food (RUTF) from the clinic."
            }
        }

        if (statusClean.contains("moderate")) {
            return if (isChichewa) {
                "Upangiri wa MAM: Mwana wanu akufunika zakudya zowonjezera zokhala ndi mavitamini ndi mapuloteni. Dyetsani phala losakaniza (likuni phala) lopangidwa ndi chimanga, mtedza, ndi mafuta."
            } else {
                "MAM Advice: Provide nutrient-rich complementary foods with protein and healthy fats. Feed enriched porridge (Likuni Phala) made of maize, groundnut powder, and oil."
            }
        }

        // Standard age-based advice
        return when {
            ageMonths < 6.0 -> {
                if (isChichewa) {
                    "Zaka 0-6: Dyetsani mwana mkaka wa m'bere wokha (Exclusive Breastfeeding). Musamupatse madzi, phala kapena zakudya zina zilizonse pakadali pano."
                } else {
                    "0-6 Months: Practice Exclusive Breastfeeding. Do not give any water, porridge, or other foods yet. Breastfeed on demand."
                }
            }
            ageMonths in 6.0..8.9 -> {
                if (isChichewa) {
                    "Zaka 6-9: Yambitsani zakudya zowonjezera (porridge). Phala likhale lokhuthala pang'ono, sakanizani ndi phulusa la mtedza kapena dzira."
                } else {
                    "6-9 Months: Start thick complementary porridge. Add groundnut powder, mashed avocado, or soft egg to enrich the porridge. Continue breastfeeding."
                }
            }
            ageMonths in 9.0..11.9 -> {
                if (isChichewa) {
                    "Zaka 9-12: Dyetsani mwana zakudya zam'manja monga nthochi, mbatata, ndi phala lokhuthala katatu patsiku kuphatikiza mkaka wa m'bere."
                } else {
                    "9-12 Months: Offer finely chopped family foods, mashed beans, and fruits 3-4 times a day. Encourage independent eating while continuing breastfeeding."
                }
            }
            else -> {
                if (isChichewa) {
                    "Zaka 12+: Dyetsani mwana zakudya zam'banja (nsima ndi ndiwo zosiyanasiyana, mazira, nsomba/bonya). Mwana adye katatu kapena kanayi patsiku."
                } else {
                    "12+ Months: Feed enriched family foods (nsima with diverse relish, eggs, fish/bonya). Ensure they eat 3-4 meals and 1-2 snacks daily."
                }
            }
        }
    }
}
