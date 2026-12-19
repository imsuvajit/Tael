package com.imsuvajit.tael.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

const val ICON_TYPE_MONOGRAM = "MONOGRAM"

object CategoryIcons {

    val presetMonograms: List<String> = listOf(
        "UPI", "SBI", "HDF", "EMI", "OTT", "SIP", "TAX", "GYM", "CAB", "NET", "GAS", "DOC"
    )

    val financeIcons: List<Pair<String, ImageVector>> by lazy {
        listOf(
            "utensils" to buildUtensils(),
            "coffee" to buildCoffee(),
            "groceries" to buildGroceries(),
            "car" to buildCar(),
            "fuel" to buildFuel(),
            "transit" to buildTransit(),
            "flight" to buildFlight(),
            "rent" to buildRent(),
            "electricity" to buildElectricity(),
            "water" to buildWater(),
            "wifi" to buildWifi(),
            "mobile" to buildMobile(),
            "laptop" to buildLaptop(),
            "bag" to buildBag(),
            "clothing" to buildClothing(),
            "gift" to buildGift(),
            "music" to buildMusic(),
            "tv" to buildTv(),
            "gaming" to buildGaming(),
            "subscription" to buildSubscription(),
            "medical" to buildMedical(),
            "fitness" to buildFitness(),
            "education" to buildEducation(),
            "pet" to buildPet(),
            "wallet" to buildWallet(),
            "card" to buildCard(),
            "bank" to buildBank(),
            "salary" to buildSalary(),
            "invest" to buildInvest(),
            "savings" to buildSavings(),
            "receipt" to buildReceipt(),
            "wrench" to buildWrench()
        )
    }

    private val lookupMap: Map<String, ImageVector> by lazy {
        financeIcons.toMap()
    }

    fun find(key: String): ImageVector? = lookupMap[key]

    private fun strokeIcon(
        name: String,
        strokeWidth: Float = 1.9f,
        block: PathBuilder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block
        )
    }.build()

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx + r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, cx - r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, cx + r, cy)
        close()
    }

    private fun PathBuilder.ellipse(cx: Float, cy: Float, rx: Float, ry: Float) {
        moveTo(cx + rx, cy)
        arcTo(rx, ry, 0f, isMoreThanHalf = false, isPositiveArc = true, cx - rx, cy)
        arcTo(rx, ry, 0f, isMoreThanHalf = false, isPositiveArc = true, cx + rx, cy)
        close()
    }

    private fun PathBuilder.roundedRect(left: Float, top: Float, right: Float, bottom: Float, r: Float) {
        val cr = r.coerceAtMost(minOf((right - left) / 2f, (bottom - top) / 2f))
        moveTo(left + cr, top)
        lineTo(right - cr, top)
        quadTo(right, top, right, top + cr)
        lineTo(right, bottom - cr)
        quadTo(right, bottom, right - cr, bottom)
        lineTo(left + cr, bottom)
        quadTo(left, bottom, left, bottom - cr)
        lineTo(left, top + cr)
        quadTo(left, top, left + cr, top)
        close()
    }

    private fun buildUtensils() = strokeIcon("utensils") {
        // Fork
        moveTo(5.5f, 3.5f); lineTo(5.5f, 8.5f)
        quadTo(5.5f, 11f, 8f, 11f)
        quadTo(10.5f, 11f, 10.5f, 8.5f)
        lineTo(10.5f, 3.5f)
        moveTo(8f, 3.5f); lineTo(8f, 20.5f)
        // Knife
        moveTo(15.5f, 20.5f); lineTo(15.5f, 3.5f)
        quadTo(19f, 4.5f, 19f, 9.5f)
        lineTo(19f, 13.5f); lineTo(15.5f, 13.5f)
    }

    private fun buildCoffee() = strokeIcon("coffee") {
        // Cup
        moveTo(4.5f, 9f); lineTo(16f, 9f); lineTo(16f, 14.5f)
        quadTo(16f, 18f, 12.5f, 18f); lineTo(8f, 18f)
        quadTo(4.5f, 18f, 4.5f, 14.5f); close()
        // Handle
        moveTo(16f, 10.2f); lineTo(18f, 10.2f)
        quadTo(20f, 10.2f, 20f, 12.4f)
        quadTo(20f, 14.6f, 18f, 14.6f); lineTo(16f, 14.6f)
        // Saucer
        moveTo(3.5f, 20.5f); lineTo(17f, 20.5f)
        // Steam
        moveTo(8.2f, 3.5f); lineTo(8.2f, 6f)
        moveTo(12.2f, 3.5f); lineTo(12.2f, 6f)
    }

    private fun buildGroceries() = strokeIcon("groceries") {
        moveTo(3f, 10f); lineTo(21f, 10f)
        lineTo(19f, 19.5f); lineTo(5f, 19.5f); close()
        moveTo(7.5f, 10f); lineTo(10.5f, 4.5f)
        moveTo(16.5f, 10f); lineTo(13.5f, 4.5f)
        moveTo(9.5f, 13.5f); lineTo(9.5f, 16.5f)
        moveTo(14.5f, 13.5f); lineTo(14.5f, 16.5f)
    }

    private fun buildCar() = strokeIcon("car") {
        moveTo(5f, 11f); lineTo(7.2f, 6.2f)
        quadTo(7.8f, 5.2f, 9f, 5.2f); lineTo(15f, 5.2f)
        quadTo(16.2f, 5.2f, 16.8f, 6.2f); lineTo(19f, 11f)
        roundedRect(3f, 11f, 21f, 16.5f, 2f)
        circle(7.2f, 17.8f, 1.8f)
        circle(16.8f, 17.8f, 1.8f)
    }

    private fun buildFuel() = strokeIcon("fuel") {
        roundedRect(4f, 4f, 14f, 20f, 1.8f)
        roundedRect(6.5f, 6.5f, 11.5f, 10.5f, 0.8f)
        moveTo(3f, 20f); lineTo(15f, 20f)
        moveTo(14f, 11f); lineTo(16.2f, 11f)
        quadTo(17.5f, 11f, 17.5f, 12.5f); lineTo(17.5f, 16.5f)
        quadTo(17.5f, 18f, 19f, 18f)
        quadTo(20.5f, 18f, 20.5f, 16.5f); lineTo(20.5f, 9f)
        lineTo(17.5f, 5.5f)
    }

    private fun buildTransit() = strokeIcon("transit") {
        roundedRect(5f, 3.5f, 19f, 17.5f, 2.5f)
        moveTo(5f, 11f); lineTo(19f, 11f)
        circle(8.5f, 14.3f, 0.9f)
        circle(15.5f, 14.3f, 0.9f)
        moveTo(7.5f, 17.5f); lineTo(6f, 20.5f)
        moveTo(16.5f, 17.5f); lineTo(18f, 20.5f)
    }

    private fun buildFlight() = strokeIcon("flight") {
        moveTo(12f, 3f); lineTo(12f, 20f)
        moveTo(3.5f, 13.5f); lineTo(12f, 8.8f); lineTo(20.5f, 13.5f)
        moveTo(8.5f, 19.5f); lineTo(12f, 17.5f); lineTo(15.5f, 19.5f)
    }

    private fun buildRent() = strokeIcon("rent") {
        moveTo(3f, 11f); lineTo(12f, 3.5f); lineTo(21f, 11f)
        moveTo(5.5f, 9.5f); lineTo(5.5f, 20f); lineTo(18.5f, 20f); lineTo(18.5f, 9.5f)
        moveTo(10f, 20f); lineTo(10f, 14f); lineTo(14f, 14f); lineTo(14f, 20f)
    }

    private fun buildElectricity() = strokeIcon("electricity") {
        moveTo(13.2f, 2.8f); lineTo(5.5f, 13f); lineTo(11.8f, 13f)
        lineTo(10.8f, 21.2f); lineTo(18.5f, 11f); lineTo(12.2f, 11f); close()
    }

    private fun buildWater() = strokeIcon("water") {
        moveTo(12f, 3.2f)
        curveTo(12f, 3.2f, 18.2f, 10f, 18.2f, 14.4f)
        arcTo(6.2f, 6.2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 5.8f, 14.4f)
        curveTo(5.8f, 10f, 12f, 3.2f, 12f, 3.2f)
        close()
    }

    private fun buildWifi() = strokeIcon("wifi") {
        moveTo(3.2f, 9.2f); quadTo(12f, 2.8f, 20.8f, 9.2f)
        moveTo(6.2f, 12.6f); quadTo(12f, 8f, 17.8f, 12.6f)
        moveTo(9.2f, 15.8f); quadTo(12f, 13.5f, 14.8f, 15.8f)
        circle(12f, 19f, 0.9f)
    }

    private fun buildMobile() = strokeIcon("mobile") {
        roundedRect(6.5f, 3f, 17.5f, 21f, 2.4f)
        moveTo(10.5f, 5.8f); lineTo(13.5f, 5.8f)
        circle(12f, 18f, 0.75f)
    }

    private fun buildLaptop() = strokeIcon("laptop") {
        roundedRect(4.5f, 5f, 19.5f, 15.5f, 1.5f)
        moveTo(2.5f, 18.8f); lineTo(21.5f, 18.8f)
        moveTo(4.5f, 15.5f); lineTo(2.5f, 18.8f)
        moveTo(19.5f, 15.5f); lineTo(21.5f, 18.8f)
    }

    private fun buildBag() = strokeIcon("bag") {
        moveTo(5.5f, 8.2f); lineTo(18.5f, 8.2f)
        lineTo(19.5f, 20f); lineTo(4.5f, 20f); close()
        moveTo(8.8f, 8.2f); lineTo(8.8f, 6.8f)
        arcTo(3.2f, 3.2f, 0f, isMoreThanHalf = false, isPositiveArc = true, 15.2f, 6.8f)
        lineTo(15.2f, 8.2f)
    }

    private fun buildClothing() = strokeIcon("clothing") {
        moveTo(8.5f, 4.5f); quadTo(12f, 7.5f, 15.5f, 4.5f)
        lineTo(20.5f, 7.5f); lineTo(18.2f, 11.5f); lineTo(16.2f, 10.2f)
        lineTo(16.2f, 20f); lineTo(7.8f, 20f); lineTo(7.8f, 10.2f)
        lineTo(5.8f, 11.5f); lineTo(3.5f, 7.5f); close()
    }

    private fun buildGift() = strokeIcon("gift") {
        roundedRect(3.5f, 8.5f, 20.5f, 12.2f, 1f)
        moveTo(5.2f, 12.2f); lineTo(5.2f, 20f); lineTo(18.8f, 20f); lineTo(18.8f, 12.2f)
        moveTo(12f, 8.5f); lineTo(12f, 20f)
        moveTo(12f, 8.5f); curveTo(10.5f, 4.2f, 6.5f, 4.5f, 7.5f, 7.5f); lineTo(12f, 8.5f)
        moveTo(12f, 8.5f); curveTo(13.5f, 4.2f, 17.5f, 4.5f, 16.5f, 7.5f); lineTo(12f, 8.5f)
    }

    private fun buildMusic() = strokeIcon("music") {
        moveTo(9.2f, 17.2f); lineTo(9.2f, 6.2f); lineTo(19f, 4.2f); lineTo(19f, 15.2f)
        circle(7f, 17.5f, 2.2f)
        circle(16.8f, 15.5f, 2.2f)
    }

    private fun buildTv() = strokeIcon("tv") {
        roundedRect(3f, 5.5f, 21f, 16.8f, 2.2f)
        moveTo(8f, 20f); lineTo(16f, 20f)
        moveTo(10.4f, 8.8f); lineTo(15.2f, 11.2f); lineTo(10.4f, 13.6f); close()
    }

    private fun buildGaming() = strokeIcon("gaming") {
        roundedRect(3f, 7.5f, 21f, 16.5f, 4.5f)
        // D-pad
        moveTo(6.5f, 12f); lineTo(10.5f, 12f)
        moveTo(8.5f, 10f); lineTo(8.5f, 14f)
        // Action buttons
        circle(15.2f, 13f, 0.8f)
        circle(17.5f, 11f, 0.8f)
    }

    private fun buildSubscription() = strokeIcon("subscription") {
        moveTo(17f, 4.5f); lineTo(20f, 7.5f); lineTo(17f, 10.5f)
        moveTo(4f, 11.5f); lineTo(4f, 9.5f)
        quadTo(4f, 7.5f, 6.5f, 7.5f); lineTo(20f, 7.5f)
        moveTo(7f, 19.5f); lineTo(4f, 16.5f); lineTo(7f, 13.5f)
        moveTo(20f, 12.5f); lineTo(20f, 14.5f)
        quadTo(20f, 16.5f, 17.5f, 16.5f); lineTo(4f, 16.5f)
    }

    private fun buildMedical() = strokeIcon("medical") {
        roundedRect(3.5f, 7.5f, 20.5f, 19.5f, 2f)
        moveTo(9f, 7.5f); lineTo(9f, 5.2f)
        quadTo(9f, 4.2f, 10.2f, 4.2f); lineTo(13.8f, 4.2f)
        quadTo(15f, 4.2f, 15f, 5.2f); lineTo(15f, 7.5f)
        moveTo(12f, 10.5f); lineTo(12f, 16.5f)
        moveTo(9f, 13.5f); lineTo(15f, 13.5f)
    }

    private fun buildFitness() = strokeIcon("fitness") {
        moveTo(7.5f, 12f); lineTo(16.5f, 12f)
        roundedRect(5.8f, 7.5f, 8.2f, 16.5f, 1f)
        roundedRect(15.8f, 7.5f, 18.2f, 16.5f, 1f)
        moveTo(3.5f, 9.5f); lineTo(3.5f, 14.5f)
        moveTo(20.5f, 9.5f); lineTo(20.5f, 14.5f)
    }

    private fun buildEducation() = strokeIcon("education") {
        moveTo(12f, 4.5f); lineTo(21f, 9.2f); lineTo(12f, 14f); lineTo(3f, 9.2f); close()
        moveTo(6.8f, 11.4f); lineTo(6.8f, 16.5f)
        quadTo(12f, 19.5f, 17.2f, 16.5f); lineTo(17.2f, 11.4f)
        moveTo(21f, 9.2f); lineTo(21f, 15.2f)
    }

    private fun buildPet() = strokeIcon("pet") {
        circle(6.8f, 10.8f, 1.5f)
        circle(10.2f, 7.5f, 1.5f)
        circle(13.8f, 7.5f, 1.5f)
        circle(17.2f, 10.8f, 1.5f)
        moveTo(12f, 12.2f)
        curveTo(15.2f, 12.2f, 17f, 15.5f, 15.8f, 17.8f)
        curveTo(14.8f, 19.6f, 13.2f, 18.6f, 12f, 18.6f)
        curveTo(10.8f, 18.6f, 9.2f, 19.6f, 8.2f, 17.8f)
        curveTo(7f, 15.5f, 8.8f, 12.2f, 12f, 12.2f)
        close()
    }

    private fun buildWallet() = strokeIcon("wallet") {
        roundedRect(3.5f, 6.5f, 19.8f, 19f, 2.2f)
        moveTo(5.5f, 6.5f); lineTo(16.8f, 4.2f); lineTo(18f, 6.5f)
        roundedRect(14.8f, 11f, 20.8f, 14.8f, 1.2f)
        circle(17.2f, 12.9f, 0.65f)
    }

    private fun buildCard() = strokeIcon("card") {
        roundedRect(3f, 5.8f, 21f, 18.2f, 2.2f)
        moveTo(3f, 10f); lineTo(21f, 10f)
        moveTo(6.5f, 14.5f); lineTo(11f, 14.5f)
    }

    private fun buildBank() = strokeIcon("bank") {
        moveTo(3f, 9f); lineTo(12f, 3.8f); lineTo(21f, 9f); close()
        moveTo(6.5f, 9f); lineTo(6.5f, 17f)
        moveTo(12f, 9f); lineTo(12f, 17f)
        moveTo(17.5f, 9f); lineTo(17.5f, 17f)
        moveTo(4.2f, 17f); lineTo(19.8f, 17f)
        moveTo(3f, 20f); lineTo(21f, 20f)
    }

    private fun buildSalary() = strokeIcon("salary") {
        roundedRect(3.5f, 7.8f, 20.5f, 19.2f, 2.2f)
        moveTo(9f, 7.8f); lineTo(9f, 5.4f)
        quadTo(9f, 4.4f, 10.2f, 4.4f); lineTo(13.8f, 4.4f)
        quadTo(15f, 4.4f, 15f, 5.4f); lineTo(15f, 7.8f)
        moveTo(3.5f, 13f); lineTo(20.5f, 13f)
        moveTo(10.8f, 13f); lineTo(13.2f, 13f)
    }

    private fun buildInvest() = strokeIcon("invest") {
        moveTo(3.5f, 17.5f); lineTo(9f, 12f); lineTo(13f, 15.2f); lineTo(20.5f, 7.5f)
        moveTo(15.5f, 7.5f); lineTo(20.5f, 7.5f); lineTo(20.5f, 12.5f)
    }

    private fun buildSavings() = strokeIcon("savings") {
        ellipse(12f, 6.8f, 6.2f, 2.5f)
        moveTo(5.8f, 6.8f); lineTo(5.8f, 17.2f)
        arcTo(6.2f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 18.2f, 17.2f)
        lineTo(18.2f, 6.8f)
        moveTo(5.8f, 12f)
        arcTo(6.2f, 2.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 18.2f, 12f)
    }

    private fun buildReceipt() = strokeIcon("receipt") {
        moveTo(6f, 3.8f); lineTo(18f, 3.8f); lineTo(18f, 20.2f)
        lineTo(15.6f, 18.4f); lineTo(13.2f, 20.2f); lineTo(10.8f, 18.4f)
        lineTo(8.4f, 20.2f); lineTo(6f, 18.4f); close()
        moveTo(9f, 8.5f); lineTo(15f, 8.5f)
        moveTo(9f, 12f); lineTo(15f, 12f)
        moveTo(9f, 15.2f); lineTo(12.5f, 15.2f)
    }

    private fun buildWrench() = strokeIcon("wrench") {
        moveTo(14.7f, 6.3f)
        arcTo(4.2f, 4.2f, 0f, isMoreThanHalf = true, isPositiveArc = false, 17.7f, 9.3f)
        lineTo(15f, 12f); lineTo(12f, 9f); lineTo(14.7f, 6.3f)
        moveTo(11.5f, 12.5f); lineTo(5.2f, 18.8f)
        arcTo(1.5f, 1.5f, 0f, isMoreThanHalf = false, isPositiveArc = false, 7.3f, 20.9f)
        lineTo(13.6f, 14.6f)
    }
}
