private fun DrawScope.drawArticulatedTentacle(p0: Offset, p1: Offset, p2: Offset, p3: Offset, baseThickness: Float) {
    val steps = 20
    val leftPts = ArrayList<Offset>(steps + 1)
    val rightPts = ArrayList<Offset>(steps + 1)
    val centerPts = ArrayList<Offset>(steps + 1)
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val pt = evalCubicBezier(p0, p1, p2, p3, t)
        val tan = evalCubicTangent(p0, p1, p2, p3, t)
        val len = kotlin.math.hypot(tan.x, tan.y).coerceAtLeast(0.001f)
        val r = baseThickness * (1f - t * 0.86f)
        centerPts.add(pt)
        leftPts.add(Offset(pt.x + (-tan.y / len) * r, pt.y + (tan.x / len) * r))
        rightPts.add(Offset(pt.x - (-tan.y / len) * r, pt.y - (tan.x / len) * r))
    }
    val path = Path().apply {
        moveTo(leftPts[0].x, leftPts[0].y)
        for (i in 1..steps) lineTo(leftPts[i].x, leftPts[i].y)
        for (i in steps downTo 0) lineTo(rightPts[i].x, rightPts[i].y)
        close()
    }
    drawPath(path, Color.Black.copy(alpha = 0.35f))
    drawPath(path, Brush.linearGradient(listOf(Color(0xFF2B1618).copy(alpha = 0.88f), Color(0xFF7C3F3B).copy(alpha = 0.82f)), p0, p3))
    for (i in 2 until steps step 2) {
        val t = i / steps.toFloat()
        drawCircle(Color(0xFFD6B4A8).copy(alpha = 0.65f), ((baseThickness * 0.22f) * (1f - t * 0.8f)).coerceAtLeast(1.8f), Offset((centerPts[i].x + leftPts[i].x) * 0.5f, (centerPts[i].y + leftPts[i].y) * 0.5f))
    }
}

private fun DrawScope.drawSquidTentacle(p0: Offset, p1: Offset, p2: Offset, p3: Offset, baseThickness: Float) {
    val steps = 18
    val leftPts = ArrayList<Offset>(steps + 1)
    val rightPts = ArrayList<Offset>(steps + 1)
    val centerPts = ArrayList<Offset>(steps + 1)
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val pt = evalCubicBezier(p0, p1, p2, p3, t)
        val tan = evalCubicTangent(p0, p1, p2, p3, t)
        val len = kotlin.math.hypot(tan.x, tan.y).coerceAtLeast(0.001f)
        val r = baseThickness * (1f - t * 0.88f)
        centerPts.add(pt)
        leftPts.add(Offset(pt.x + (-tan.y / len) * r, pt.y + (tan.x / len) * r))
        rightPts.add(Offset(pt.x - (-tan.y / len) * r, pt.y - (tan.x / len) * r))
    }
    val path = Path().apply {
        moveTo(leftPts[0].x, leftPts[0].y)
        for (i in 1..steps) lineTo(leftPts[i].x, leftPts[i].y)
        for (i in steps downTo 0) lineTo(rightPts[i].x, rightPts[i].y)
        close()
    }
    drawPath(path, Color.Black.copy(alpha = 0.32f))
    drawPath(path, Brush.linearGradient(listOf(Color(0xFF4A1D18).copy(alpha = 0.85f), Color(0xFFB4533C).copy(alpha = 0.78f)), p0, p3))
    for (i in 2 until steps step 2) {
        val t = i / steps.toFloat()
        drawCircle(Color(0xFFE7C6B8).copy(alpha = 0.62f), ((baseThickness * 0.22f) * (1f - t * 0.82f)).coerceAtLeast(1.6f), Offset((centerPts[i].x + rightPts[i].x) * 0.5f, (centerPts[i].y + rightPts[i].y) * 0.5f))
    }
}
private fun evalCubicBezier(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = 1f - t
    val tt = t * t
    val uu = u * u
    return Offset(
        uu * u * p0.x + 3f * uu * t * p1.x + 3f * u * tt * p2.x + tt * t * p3.x,
        uu * u * p0.y + 3f * uu * t * p1.y + 3f * u * tt * p2.y + tt * t * p3.y
    )
}

private fun evalCubicTangent(p0: Offset, p1: Offset, p2: Offset, p3: Offset, t: Float): Offset {
    val u = 1f - t
    return Offset(
        3f * u * u * (p1.x - p0.x) + 6f * u * t * (p2.x - p1.x) + 3f * t * t * (p3.x - p2.x),
        3f * u * u * (p1.y - p0.y) + 6f * u * t * (p2.y - p1.y) + 3f * t * t * (p3.y - p2.y)
    )
}

@Composable
fun CetusAnimatedThemeBackground(
    themeId: String,
    modifier: Modifier = Modifier
) {
    when (themeId) {
        "vip_sharks" -> SharksCombatThemeLayer(modifier = modifier)
        "vip_kraken" -> KrakenGalleonThemeLayer(modifier = modifier)
        "vip_orcas" -> OrcasEncirclingWhalesThemeLayer(modifier = modifier)
        "vip_sperm_whale" -> SpermWhaleVsGiantSquidThemeLayer(modifier = modifier)
        "vip_whaler" -> WhalerHarpoonThemeLayer(modifier = modifier)
        "supporter_castaway_f" -> CastawayFemaleThemeLayer(modifier = modifier)
        "supporter_castaway_m" -> CastawayMaleThemeLayer(modifier = modifier)
    }
}
