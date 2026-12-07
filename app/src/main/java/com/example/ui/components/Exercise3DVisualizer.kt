package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.DifficultyLevel
import com.example.data.model.ExerciseAnimationType
import com.example.ui.theme.PeacockEmerald
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.RoyalIndigoMid
import com.example.ui.theme.SaffronBright
import com.example.ui.theme.TempleGoldBright
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private data class Vec3(val x: Float, val y: Float, val z: Float)

private data class ProjectedPoint(val x: Float, val y: Float, val depth: Float, val scale: Float)

private data class CapsuleSegment(
    val a: Vec3,
    val b: Vec3,
    val radius: Float,
    val colorLight: Color,
    val colorDark: Color,
    val isHighlighted: Boolean = false
)

private data class RigPose(
    val head: Vec3,
    val neck: Vec3,
    val chest: Vec3,
    val pelvis: Vec3,
    val lShoulder: Vec3,
    val rShoulder: Vec3,
    val lElbow: Vec3,
    val rElbow: Vec3,
    val lWrist: Vec3,
    val rWrist: Vec3,
    val lHip: Vec3,
    val rHip: Vec3,
    val lKnee: Vec3,
    val rKnee: Vec3,
    val lAnkle: Vec3,
    val rAnkle: Vec3,
    val hasDumbbells: Boolean = false,
    val highlightArms: Boolean = false,
    val highlightChest: Boolean = false,
    val highlightLegs: Boolean = false,
    val highlightCore: Boolean = false
)

@Composable
fun Exercise3DVisualizer(
    animationType: ExerciseAnimationType,
    difficulty: DifficultyLevel,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    showCameraControls: Boolean = true,
    onPhaseUpChanged: ((Boolean) -> Unit)? = null
) {
    var yawDeg by remember(animationType) { mutableFloatStateOf(28f) }
    var pitchDeg by remember(animationType) { mutableFloatStateOf(12f) }
    var autoOrbit by remember { mutableStateOf(true) }
    var animTimeSec by remember(animationType) { mutableFloatStateOf(0f) }

    // Continuous 60fps biomechanical phase clock
    LaunchedEffect(isPlaying, difficulty, animationType) {
        var lastNanos = System.nanoTime()
        while (true) {
            delay(16L)
            val now = System.nanoTime()
            val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = now
            if (isPlaying) {
                animTimeSec += dt
            } else {
                // Gentle breathing motion when paused
                animTimeSec += dt * 0.25f
            }
            if (autoOrbit) {
                yawDeg = (yawDeg + dt * 16f) % 360f
            }
        }
    }

    val cycleDuration = difficulty.cycleSeconds
    val normalizedPhase = ((animTimeSec % cycleDuration) / cycleDuration).coerceIn(0f, 1f)
    // Smooth sinusoidal rep curve 0 -> 1 -> 0
    val repWave = ((1f - cos(normalizedPhase * 2f * PI.toFloat())) * 0.5f)
    val isUpPhase = normalizedPhase < 0.5f

    LaunchedEffect(isUpPhase) {
        onPhaseUpChanged?.invoke(isUpPhase)
    }

    val pulseTransition = rememberInfiniteTransition(label = "chakra_pulse")
    val chakraGlow by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        RoyalIndigo,
                        RoyalIndigoMid,
                        Color(0xFF10152B)
                    )
                )
            )
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    autoOrbit = false
                    yawDeg = (yawDeg + dragAmount.x * 0.45f) % 360f
                    pitchDeg = (pitchDeg - dragAmount.y * 0.3f).coerceIn(-25f, 45f)
                }
            }
            .semantics {
                contentDescription = "Interactive 3D anatomical exercise animation. Drag to rotate camera."
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pose = computeRigPose(animationType, repWave, animTimeSec)
            drawStudioFloor(yawDeg, pitchDeg, chakraGlow)
            draw3DAvatar(pose, yawDeg, pitchDeg, chakraGlow)
        }

        // Top-left 3D badge
        Surface(
            color = Color.Black.copy(alpha = 0.35f),
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
        ) {
            Text(
                text = "3D BODY • DRAG TO ORBIT",
                style = MaterialTheme.typography.labelSmall,
                color = TempleGoldBright,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        if (showCameraControls) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp, start = 10.dp, end = 10.dp)
            ) {
                CameraPresetChip(
                    label = "3/4",
                    selected = !autoOrbit && yawDeg in 15f..45f,
                    onClick = { autoOrbit = false; yawDeg = 30f; pitchDeg = 12f }
                )
                CameraPresetChip(
                    label = "Front",
                    selected = !autoOrbit && (yawDeg < 15f || yawDeg > 345f),
                    onClick = { autoOrbit = false; yawDeg = 0f; pitchDeg = 10f }
                )
                CameraPresetChip(
                    label = "Side",
                    selected = !autoOrbit && yawDeg in 75f..105f,
                    onClick = { autoOrbit = false; yawDeg = 88f; pitchDeg = 10f }
                )
                CameraPresetChip(
                    label = "Spin",
                    selected = autoOrbit,
                    onClick = { autoOrbit = !autoOrbit }
                )
            }
        }
    }
}

@Composable
private fun CameraPresetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = Color.Black.copy(alpha = 0.35f),
            labelColor = Color.White.copy(alpha = 0.8f),
            selectedContainerColor = SaffronBright,
            selectedLabelColor = RoyalIndigo
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = Color.White.copy(alpha = 0.2f),
            selectedBorderColor = SaffronBright
        )
    )
}

private fun project3D(
    p: Vec3,
    yawDeg: Float,
    pitchDeg: Float,
    center: Offset,
    worldScale: Float
): ProjectedPoint {
    val yaw = yawDeg * (PI.toFloat() / 180f)
    val pitch = pitchDeg * (PI.toFloat() / 180f)

    // Rotate around Y (yaw)
    val cosY = cos(yaw)
    val sinY = sin(yaw)
    val x1 = p.x * cosY - p.z * sinY
    val z1 = p.x * sinY + p.z * cosY
    val y1 = p.y

    // Rotate around X (pitch)
    val cosP = cos(pitch)
    val sinP = sin(pitch)
    val y2 = y1 * cosP - z1 * sinP
    val z2 = y1 * sinP + z1 * cosP

    val cameraDist = 4.6f
    val zCam = (cameraDist + z2).coerceAtLeast(1.2f)
    val perspective = cameraDist / zCam

    return ProjectedPoint(
        x = center.x + x1 * worldScale * perspective,
        y = center.y - y2 * worldScale * perspective,
        depth = zCam,
        scale = perspective
    )
}

private fun DrawScope.drawStudioFloor(yawDeg: Float, pitchDeg: Float, chakraGlow: Float) {
    val center = Offset(size.width * 0.5f, size.height * 0.54f)
    val worldScale = size.minDimension * 0.37f
    val floorY = -0.96f

    // Subtle radial spotlight on the floor
    val floorCenter = project3D(Vec3(0f, floorY, 0f), yawDeg, pitchDeg, center, worldScale)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                SaffronBright.copy(alpha = 0.18f * chakraGlow),
                PeacockEmerald.copy(alpha = 0.08f),
                Color.Transparent
            ),
            center = Offset(floorCenter.x, floorCenter.y),
            radius = size.minDimension * 0.42f
        ),
        center = Offset(floorCenter.x, floorCenter.y),
        radius = size.minDimension * 0.42f
    )

    // Perspective floor grid lines
    val gridColor = Color.White.copy(alpha = 0.09f)
    for (i in -3..3) {
        val pos = i * 0.42f
        val p1 = project3D(Vec3(pos, floorY, -1.26f), yawDeg, pitchDeg, center, worldScale)
        val p2 = project3D(Vec3(pos, floorY, 1.26f), yawDeg, pitchDeg, center, worldScale)
        drawLine(gridColor, Offset(p1.x, p1.y), Offset(p2.x, p2.y), strokeWidth = 1.5f)

        val q1 = project3D(Vec3(-1.26f, floorY, pos), yawDeg, pitchDeg, center, worldScale)
        val q2 = project3D(Vec3(1.26f, floorY, pos), yawDeg, pitchDeg, center, worldScale)
        drawLine(gridColor, Offset(q1.x, q1.y), Offset(q2.x, q2.y), strokeWidth = 1.5f)
    }

    // Cultural lotus-chakra ring on floor
    val ringPts = (0..24).map { idx ->
        val angle = (idx / 24f) * 2f * PI.toFloat()
        project3D(Vec3(cos(angle) * 0.72f, floorY + 0.005f, sin(angle) * 0.72f), yawDeg, pitchDeg, center, worldScale)
    }
    val ringPath = Path().apply {
        ringPts.forEachIndexed { i, pt ->
            if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
        }
        close()
    }
    drawPath(ringPath, color = TempleGoldBright.copy(alpha = 0.28f), style = Stroke(width = 2.2f))
}

private fun DrawScope.draw3DAvatar(
    pose: RigPose,
    yawDeg: Float,
    pitchDeg: Float,
    chakraGlow: Float
) {
    val center = Offset(size.width * 0.5f, size.height * 0.54f)
    val worldScale = size.minDimension * 0.37f

    // Ground shadow beneath pelvis
    val shadowPos = project3D(Vec3(pose.pelvis.x, -0.95f, pose.pelvis.z), yawDeg, pitchDeg, center, worldScale)
    drawOval(
        color = Color.Black.copy(alpha = 0.42f),
        topLeft = Offset(shadowPos.x - worldScale * 0.36f, shadowPos.y - worldScale * 0.09f),
        size = androidx.compose.ui.geometry.Size(worldScale * 0.72f, worldScale * 0.18f)
    )

    val skinLight = Color(0xFFE9A57B)
    val skinDark = Color(0xFFA8643E)
    val jerseyLight = Color(0xFF2DD4BF)
    val jerseyDark = Color(0xFF0F766E)
    val shortsLight = Color(0xFF334155)
    val shortsDark = Color(0xFF1E293B)
    val activeLight = SaffronBright
    val activeDark = Color(0xFFB45309)

    fun armColors(active: Boolean) = if (active) activeLight to activeDark else skinLight to skinDark
    fun chestColors(active: Boolean) = if (active) activeLight to activeDark else jerseyLight to jerseyDark
    fun legColors(active: Boolean) = if (active) activeLight to activeDark else shortsLight to shortsDark

    val (armL, armD) = armColors(pose.highlightArms)
    val (chestL, chestD) = chestColors(pose.highlightChest)
    val (legL, legD) = legColors(pose.highlightLegs)
    val (coreL, coreD) = if (pose.highlightCore) activeLight to activeDark else jerseyLight to jerseyDark

    val segments = mutableListOf<CapsuleSegment>().apply {
        // Torso & pelvis
        add(CapsuleSegment(pose.pelvis, pose.chest, 0.16f, coreL, coreD, pose.highlightCore))
        add(CapsuleSegment(pose.lShoulder, pose.rShoulder, 0.11f, chestL, chestD, pose.highlightChest))
        add(CapsuleSegment(pose.lHip, pose.rHip, 0.10f, shortsLight, shortsDark))
        add(CapsuleSegment(pose.chest, pose.neck, 0.065f, skinLight, skinDark))

        // Left & right legs
        add(CapsuleSegment(pose.lHip, pose.lKnee, 0.085f, legL, legD, pose.highlightLegs))
        add(CapsuleSegment(pose.lKnee, pose.lAnkle, 0.065f, skinLight, skinDark))
        add(CapsuleSegment(pose.rHip, pose.rKnee, 0.085f, legL, legD, pose.highlightLegs))
        add(CapsuleSegment(pose.rKnee, pose.rAnkle, 0.065f, skinLight, skinDark))

        // Left & right arms
        add(CapsuleSegment(pose.lShoulder, pose.lElbow, 0.068f, armL, armD, pose.highlightArms))
        add(CapsuleSegment(pose.lElbow, pose.lWrist, 0.055f, skinLight, skinDark, pose.highlightArms))
        add(CapsuleSegment(pose.rShoulder, pose.rElbow, 0.068f, armL, armD, pose.highlightArms))
        add(CapsuleSegment(pose.rElbow, pose.rWrist, 0.055f, skinLight, skinDark, pose.highlightArms))
    }

    // Sort back-to-front by average projected Z depth
    val sorted = segments.map { seg ->
        val pA = project3D(seg.a, yawDeg, pitchDeg, center, worldScale)
        val pB = project3D(seg.b, yawDeg, pitchDeg, center, worldScale)
        val avgDepth = (pA.depth + pB.depth) * 0.5f
        Triple(seg, pA, pB) to avgDepth
    }.sortedByDescending { it.second }

    // Also compute head depth so head draws in proper z-order
    val headProj = project3D(pose.head, yawDeg, pitchDeg, center, worldScale)
    var headDrawn = false

    sorted.forEach { (item, depth) ->
        if (!headDrawn && headProj.depth >= depth) {
            draw3DHead(headProj, worldScale)
            headDrawn = true
        }
        val (seg, pA, pB) = item
        draw3DCapsule(pA, pB, seg.radius * worldScale, seg.colorLight, seg.colorDark, seg.isHighlighted, chakraGlow)
    }
    if (!headDrawn) {
        draw3DHead(headProj, worldScale)
    }

    // Draw 3D dumbbells at wrists if applicable
    if (pose.hasDumbbells) {
        draw3DDumbbell(pose.lWrist, pose.lElbow, yawDeg, pitchDeg, center, worldScale)
        draw3DDumbbell(pose.rWrist, pose.rElbow, yawDeg, pitchDeg, center, worldScale)
    }
}

private fun DrawScope.draw3DCapsule(
    pA: ProjectedPoint,
    pB: ProjectedPoint,
    baseRadius: Float,
    colorLight: Color,
    colorDark: Color,
    highlighted: Boolean,
    glow: Float
) {
    val avgScale = (pA.scale + pB.scale) * 0.5f
    val strokeW = (baseRadius * 2f * avgScale).coerceAtLeast(6f)

    if (highlighted) {
        drawLine(
            color = SaffronBright.copy(alpha = 0.25f * glow),
            start = Offset(pA.x, pA.y),
            end = Offset(pB.x, pB.y),
            strokeWidth = strokeW * 1.45f,
            cap = StrokeCap.Round
        )
    }

    // Dark under-shadow for 3D cylindrical volume
    drawLine(
        color = colorDark,
        start = Offset(pA.x + 2.5f, pA.y + 3f),
        end = Offset(pB.x + 2.5f, pB.y + 3f),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )

    // Main volumetric capsule gradient
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(colorLight, colorDark),
            start = Offset(pA.x - strokeW * 0.3f, pA.y - strokeW * 0.3f),
            end = Offset(pB.x + strokeW * 0.3f, pB.y + strokeW * 0.3f)
        ),
        start = Offset(pA.x, pA.y),
        end = Offset(pB.x, pB.y),
        strokeWidth = strokeW * 0.9f,
        cap = StrokeCap.Round
    )

    // Specular highlight ridge
    drawLine(
        color = Color.White.copy(alpha = 0.22f),
        start = Offset(pA.x - strokeW * 0.14f, pA.y - strokeW * 0.14f),
        end = Offset(pB.x - strokeW * 0.14f, pB.y - strokeW * 0.14f),
        strokeWidth = (strokeW * 0.22f).coerceAtLeast(2f),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.draw3DHead(headProj: ProjectedPoint, worldScale: Float) {
    val r = 0.145f * worldScale * headProj.scale
    // Subtle neck/head shadow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFF3BA93), Color(0xFFB56E45), Color(0xFF7C4426)),
            center = Offset(headProj.x - r * 0.25f, headProj.y - r * 0.25f),
            radius = r * 1.3f
        ),
        radius = r,
        center = Offset(headProj.x, headProj.y)
    )
    // Athletic headband in Saffron
    drawArc(
        color = SaffronBright,
        startAngle = 195f,
        sweepAngle = 150f,
        useCenter = false,
        topLeft = Offset(headProj.x - r * 0.95f, headProj.y - r * 0.9f),
        size = androidx.compose.ui.geometry.Size(r * 1.9f, r * 0.9f),
        style = Stroke(width = (r * 0.24f).coerceAtLeast(3f), cap = StrokeCap.Round)
    )
}

private fun DrawScope.draw3DDumbbell(
    wrist: Vec3,
    elbow: Vec3,
    yawDeg: Float,
    pitchDeg: Float,
    center: Offset,
    worldScale: Float
) {
    // Orient dumbbell handle perpendicular to forearm in horizontal plane
    val dx = wrist.x - elbow.x
    val dz = wrist.z - elbow.z
    val len = sqrt(dx * dx + dz * dz).coerceAtLeast(0.01f)
    val perpX = -dz / len
    val perpZ = dx / len
    val axis = if (absVal(perpX) + absVal(perpZ) < 0.2f) Vec3(1f, 0f, 0f) else Vec3(perpX, 0f, perpZ)

    val halfGrip = 0.11f
    val pLeft = Vec3(wrist.x - axis.x * halfGrip, wrist.y, wrist.z - axis.z * halfGrip)
    val pRight = Vec3(wrist.x + axis.x * halfGrip, wrist.y, wrist.z + axis.z * halfGrip)

    val projL = project3D(pLeft, yawDeg, pitchDeg, center, worldScale)
    val projR = project3D(pRight, yawDeg, pitchDeg, center, worldScale)
    val projW = project3D(wrist, yawDeg, pitchDeg, center, worldScale)

    // Chrome grip bar
    drawLine(
        color = Color(0xFFCBD5E1),
        start = Offset(projL.x, projL.y),
        end = Offset(projR.x, projR.y),
        strokeWidth = 7f * projW.scale,
        cap = StrokeCap.Round
    )

    // Gold/Saffron 3D hexagonal-style plates sorted by depth
    val plates = listOf(projL, projR).sortedByDescending { it.depth }
    plates.forEach { plate ->
        val plateR = 0.085f * worldScale * plate.scale
        drawCircle(
            color = Color(0xFF1E293B),
            radius = plateR,
            center = Offset(plate.x, plate.y)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(TempleGoldBright, SaffronBright, Color(0xFF9A3412)),
                center = Offset(plate.x - plateR * 0.25f, plate.y - plateR * 0.25f),
                radius = plateR
            ),
            radius = plateR * 0.82f,
            center = Offset(plate.x, plate.y)
        )
    }
}

private fun absVal(v: Float): Float = if (v < 0f) -v else v

private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
private fun lerpVec(a: Vec3, b: Vec3, t: Float): Vec3 =
    Vec3(lerp(a.x, b.x, t), lerp(a.y, b.y, t), lerp(a.z, b.z, t))

private fun computeRigPose(
    type: ExerciseAnimationType,
    wave: Float,
    timeSec: Float
): RigPose {
    val breath = sin(timeSec * 2.2f) * 0.012f
    return when (type) {
        ExerciseAnimationType.DUMBBELL_CURL -> {
            // Standing athletic pose; elbows pinned, forearms curl 0 -> 130 deg
            val curlAngle = lerp(-0.95f, 1.15f, wave) // radians from horizontal
            val forearmLen = 0.34f
            val lElbow = Vec3(-0.27f, 0.23f, 0.04f)
            val rElbow = Vec3(0.27f, 0.23f, 0.04f)
            val lWrist = Vec3(
                -0.27f,
                lElbow.y + sin(curlAngle) * forearmLen,
                lElbow.z + cos(curlAngle) * forearmLen
            )
            val rWrist = Vec3(
                0.27f,
                rElbow.y + sin(curlAngle) * forearmLen,
                rElbow.z + cos(curlAngle) * forearmLen
            )
            RigPose(
                head = Vec3(0f, 0.85f + breath, 0.02f),
                neck = Vec3(0f, 0.68f + breath, 0f),
                chest = Vec3(0f, 0.52f + breath, 0f),
                pelvis = Vec3(0f, 0.02f, 0f),
                lShoulder = Vec3(-0.23f, 0.56f + breath, 0f),
                rShoulder = Vec3(0.23f, 0.56f + breath, 0f),
                lElbow = lElbow,
                rElbow = rElbow,
                lWrist = lWrist,
                rWrist = rWrist,
                lHip = Vec3(-0.14f, 0.0f, 0f),
                rHip = Vec3(0.14f, 0.0f, 0f),
                lKnee = Vec3(-0.16f, -0.48f, 0.03f),
                rKnee = Vec3(0.16f, -0.48f, 0.03f),
                lAnkle = Vec3(-0.17f, -0.94f, 0f),
                rAnkle = Vec3(0.17f, -0.94f, 0f),
                hasDumbbells = true,
                highlightArms = true
            )
        }

        ExerciseAnimationType.DUMBBELL_PRESS -> {
            val pressT = wave
            val lElbow = lerpVec(Vec3(-0.36f, 0.44f, 0.04f), Vec3(-0.23f, 0.78f, 0.02f), pressT)
            val rElbow = lerpVec(Vec3(0.36f, 0.44f, 0.04f), Vec3(0.23f, 0.78f, 0.02f), pressT)
            val lWrist = lerpVec(Vec3(-0.34f, 0.76f, 0.06f), Vec3(-0.18f, 1.10f, 0.02f), pressT)
            val rWrist = lerpVec(Vec3(0.34f, 0.76f, 0.06f), Vec3(0.18f, 1.10f, 0.02f), pressT)
            RigPose(
                head = Vec3(0f, 0.85f + breath, 0f),
                neck = Vec3(0f, 0.68f + breath, 0f),
                chest = Vec3(0f, 0.52f + breath, 0f),
                pelvis = Vec3(0f, 0.02f, 0f),
                lShoulder = Vec3(-0.23f, 0.56f + breath, 0f),
                rShoulder = Vec3(0.23f, 0.56f + breath, 0f),
                lElbow = lElbow,
                rElbow = rElbow,
                lWrist = lWrist,
                rWrist = rWrist,
                lHip = Vec3(-0.14f, 0f, 0f),
                rHip = Vec3(0.14f, 0f, 0f),
                lKnee = Vec3(-0.16f, -0.48f, 0.02f),
                rKnee = Vec3(0.16f, -0.48f, 0.02f),
                lAnkle = Vec3(-0.17f, -0.94f, 0f),
                rAnkle = Vec3(0.17f, -0.94f, 0f),
                hasDumbbells = true,
                highlightArms = true,
                highlightChest = true
            )
        }

        ExerciseAnimationType.DUMBBELL_SQUAT -> {
            val drop = wave * 0.40f
            val kneeFwd = wave * 0.24f
            val hipBack = -wave * 0.22f
            RigPose(
                head = Vec3(0f, 0.84f - drop, 0.04f),
                neck = Vec3(0f, 0.67f - drop, 0.02f),
                chest = Vec3(0f, 0.50f - drop, -0.04f * wave),
                pelvis = Vec3(0f, 0.02f - drop * 1.05f, hipBack),
                lShoulder = Vec3(-0.23f, 0.54f - drop, 0.02f),
                rShoulder = Vec3(0.23f, 0.54f - drop, 0.02f),
                lElbow = Vec3(-0.20f, 0.34f - drop, 0.20f),
                rElbow = Vec3(0.20f, 0.34f - drop, 0.20f),
                lWrist = Vec3(-0.14f, 0.50f - drop, 0.28f),
                rWrist = Vec3(0.14f, 0.50f - drop, 0.28f),
                lHip = Vec3(-0.15f, 0f - drop * 1.05f, hipBack),
                rHip = Vec3(0.15f, 0f - drop * 1.05f, hipBack),
                lKnee = Vec3(-0.23f, -0.46f - drop * 0.25f, kneeFwd),
                rKnee = Vec3(0.23f, -0.46f - drop * 0.25f, kneeFwd),
                lAnkle = Vec3(-0.22f, -0.94f, 0f),
                rAnkle = Vec3(0.22f, -0.94f, 0f),
                hasDumbbells = true,
                highlightLegs = true,
                highlightCore = true
            )
        }

        ExerciseAnimationType.PUSHUP, ExerciseAnimationType.DIAMOND_PUSHUP -> {
            val isDiamond = type == ExerciseAnimationType.DIAMOND_PUSHUP
            val handX = if (isDiamond) 0.08f else 0.30f
            val elbowFlare = if (isDiamond) 0.16f else 0.42f
            // Horizontal body along Z axis (+Z head, -Z feet)
            val drop = wave * 0.28f
            val chestY = -0.42f - drop
            val pelvisY = -0.58f - drop * 0.65f
            RigPose(
                head = Vec3(0f, chestY + 0.13f, 0.62f),
                neck = Vec3(0f, chestY + 0.04f, 0.46f),
                chest = Vec3(0f, chestY, 0.32f),
                pelvis = Vec3(0f, pelvisY, -0.18f),
                lShoulder = Vec3(-0.22f, chestY, 0.32f),
                rShoulder = Vec3(0.22f, chestY, 0.32f),
                lElbow = Vec3(-handX - elbowFlare * wave, lerp(-0.66f, -0.78f, wave), 0.28f),
                rElbow = Vec3(handX + elbowFlare * wave, lerp(-0.66f, -0.78f, wave), 0.28f),
                lWrist = Vec3(-handX, -0.93f, 0.34f),
                rWrist = Vec3(handX, -0.93f, 0.34f),
                lHip = Vec3(-0.12f, pelvisY, -0.18f),
                rHip = Vec3(0.12f, pelvisY, -0.18f),
                lKnee = Vec3(-0.13f, lerp(-0.74f, -0.82f, wave), -0.54f),
                rKnee = Vec3(0.13f, lerp(-0.74f, -0.82f, wave), -0.54f),
                lAnkle = Vec3(-0.13f, -0.92f, -0.88f),
                rAnkle = Vec3(0.13f, -0.92f, -0.88f),
                hasDumbbells = false,
                highlightArms = true,
                highlightChest = true
            )
        }

        ExerciseAnimationType.PLANK -> {
            val micro = sin(timeSec * 3f) * 0.015f
            RigPose(
                head = Vec3(0f, -0.40f + micro, 0.60f),
                neck = Vec3(0f, -0.48f + micro, 0.45f),
                chest = Vec3(0f, -0.50f + micro, 0.30f),
                pelvis = Vec3(0f, -0.56f + micro, -0.20f),
                lShoulder = Vec3(-0.21f, -0.50f + micro, 0.30f),
                rShoulder = Vec3(0.21f, -0.50f + micro, 0.30f),
                lElbow = Vec3(-0.21f, -0.90f, 0.32f),
                rElbow = Vec3(0.21f, -0.90f, 0.32f),
                lWrist = Vec3(-0.14f, -0.92f, 0.56f),
                rWrist = Vec3(0.14f, -0.92f, 0.56f),
                lHip = Vec3(-0.12f, -0.56f + micro, -0.20f),
                rHip = Vec3(0.12f, -0.56f + micro, -0.20f),
                lKnee = Vec3(-0.12f, -0.74f, -0.54f),
                rKnee = Vec3(0.12f, -0.74f, -0.54f),
                lAnkle = Vec3(-0.12f, -0.91f, -0.88f),
                rAnkle = Vec3(0.12f, -0.91f, -0.88f),
                highlightCore = true
            )
        }

        ExerciseAnimationType.JUMPING_JACK -> {
            val jumpY = wave * 0.14f
            val legSpread = lerp(0.13f, 0.38f, wave)
            val armAngle = lerp(-1.35f, 1.35f, wave)
            val armR = 0.33f
            RigPose(
                head = Vec3(0f, 0.85f + jumpY, 0f),
                neck = Vec3(0f, 0.68f + jumpY, 0f),
                chest = Vec3(0f, 0.52f + jumpY, 0f),
                pelvis = Vec3(0f, 0.02f + jumpY, 0f),
                lShoulder = Vec3(-0.22f, 0.56f + jumpY, 0f),
                rShoulder = Vec3(0.22f, 0.56f + jumpY, 0f),
                lElbow = Vec3(-0.22f - cos(armAngle) * armR, 0.56f + jumpY + sin(armAngle) * armR, 0.03f),
                rElbow = Vec3(0.22f + cos(armAngle) * armR, 0.56f + jumpY + sin(armAngle) * armR, 0.03f),
                lWrist = Vec3(-0.22f - cos(armAngle) * (armR * 1.9f), 0.56f + jumpY + sin(armAngle) * (armR * 1.9f), 0.05f),
                rWrist = Vec3(0.22f + cos(armAngle) * (armR * 1.9f), 0.56f + jumpY + sin(armAngle) * (armR * 1.9f), 0.05f),
                lHip = Vec3(-0.13f, jumpY, 0f),
                rHip = Vec3(0.13f, jumpY, 0f),
                lKnee = Vec3(-legSpread * 0.7f, -0.46f + jumpY * 0.6f, 0.03f),
                rKnee = Vec3(legSpread * 0.7f, -0.46f + jumpY * 0.6f, 0.03f),
                lAnkle = Vec3(-legSpread, -0.94f + jumpY * 0.35f, 0f),
                rAnkle = Vec3(legSpread, -0.94f + jumpY * 0.35f, 0f),
                highlightArms = true,
                highlightLegs = true
            )
        }

        ExerciseAnimationType.LUNGE -> {
            // Alternating lunge using signed sin
            val alt = sin(timeSec * (2f * PI.toFloat() / 3.0f))
            val depth = absVal(alt)
            val dir = if (alt >= 0f) 1f else -1f
            val drop = depth * 0.32f
            RigPose(
                head = Vec3(0f, 0.85f - drop, 0.05f),
                neck = Vec3(0f, 0.68f - drop, 0.03f),
                chest = Vec3(0f, 0.52f - drop, 0.01f),
                pelvis = Vec3(0f, 0.02f - drop, 0f),
                lShoulder = Vec3(-0.22f, 0.56f - drop, 0f),
                rShoulder = Vec3(0.22f, 0.56f - drop, 0f),
                lElbow = Vec3(-0.28f, 0.30f - drop, -0.02f),
                rElbow = Vec3(0.28f, 0.30f - drop, -0.02f),
                lWrist = Vec3(-0.18f, 0.06f - drop, 0.06f),
                rWrist = Vec3(0.18f, 0.06f - drop, 0.06f),
                lHip = Vec3(-0.14f, -drop, 0f),
                rHip = Vec3(0.14f, -drop, 0f),
                lKnee = Vec3(-0.15f, -0.48f - drop * 0.5f, 0.32f * depth * dir),
                rKnee = Vec3(0.15f, -0.48f - drop * 0.5f, -0.32f * depth * dir),
                lAnkle = Vec3(-0.15f, -0.94f, 0.42f * depth * dir),
                rAnkle = Vec3(0.15f, -0.94f, -0.42f * depth * dir),
                highlightLegs = true
            )
        }

        ExerciseAnimationType.SURYA_FLOW -> {
            // Namaste hands at heart -> Hasta Uttanasana reach -> soft forward fold
            val p = wave
            val lWrist = lerpVec(Vec3(-0.04f, 0.45f, 0.24f), Vec3(-0.16f, 1.08f, 0.06f), p)
            val rWrist = lerpVec(Vec3(0.04f, 0.45f, 0.24f), Vec3(0.16f, 1.08f, 0.06f), p)
            val lElbow = lerpVec(Vec3(-0.26f, 0.35f, 0.14f), Vec3(-0.22f, 0.80f, 0.05f), p)
            val rElbow = lerpVec(Vec3(0.26f, 0.35f, 0.14f), Vec3(0.22f, 0.80f, 0.05f), p)
            RigPose(
                head = Vec3(0f, 0.85f + p * 0.03f, 0.02f),
                neck = Vec3(0f, 0.68f + p * 0.02f, 0f),
                chest = Vec3(0f, 0.52f + p * 0.02f, 0f),
                pelvis = Vec3(0f, 0.02f, 0f),
                lShoulder = Vec3(-0.22f, 0.56f, 0f),
                rShoulder = Vec3(0.22f, 0.56f, 0f),
                lElbow = lElbow,
                rElbow = rElbow,
                lWrist = lWrist,
                rWrist = rWrist,
                lHip = Vec3(-0.14f, 0f, 0f),
                rHip = Vec3(0.14f, 0f, 0f),
                lKnee = Vec3(-0.14f, -0.48f, 0.02f),
                rKnee = Vec3(0.14f, -0.48f, 0.02f),
                lAnkle = Vec3(-0.14f, -0.94f, 0f),
                rAnkle = Vec3(0.14f, -0.94f, 0f),
                highlightChest = true,
                highlightCore = true
            )
        }
    }
}
