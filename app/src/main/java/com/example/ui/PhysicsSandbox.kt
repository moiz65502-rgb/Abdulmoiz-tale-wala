package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import java.util.Locale
import kotlin.random.Random
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.*

// Smoke Drift Particle
data class DriftSmoke(
    var x: Float,
    var y: Float,
    var radius: Float,
    var alpha: Float,
    val maxAge: Int,
    var age: Int = 0
)

// Tire skid trail node
data class SkidmarkNode(
    val posL: Offset,
    val posR: Offset,
    val opacity: Float
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhysicsSandboxView(
    viewModel: TacticalLobbyViewModel,
    modifier: Modifier = Modifier
) {
    val selectedVehicle by viewModel.selectedVehicle.collectAsState()
    val frictionMultiplier by viewModel.physicsFrictionMultiplier.collectAsState()
    val powerMultiplier by viewModel.physicsPowerMultiplier.collectAsState()
    val showVectors by viewModel.showPhysicsVectorOverlay.collectAsState()

    val customColors by viewModel.customVehicleColors.collectAsState()
    val customWheels by viewModel.customVehicleWheels.collectAsState()
    val customEngineTunings by viewModel.customVehicleEngineTuning.collectAsState()

    var showCustomizer by remember { mutableStateOf(false) }

    val activeColorHex = customColors[selectedVehicle] ?: selectedVehicle.colorHex
    val activeWheelType = customWheels[selectedVehicle] ?: WheelType.STANDARD
    val activeEngineLevel = customEngineTunings[selectedVehicle] ?: EngineTuningLevel.STOCK

    // --- State variables for the simulation ---
    var posX by remember { mutableStateOf(350f) }
    var posY by remember { mutableStateOf(400f) }
    var velocityX by remember { mutableStateOf(0f) }
    var velocityY by remember { mutableStateOf(0f) }
    var speed by remember { mutableStateOf(0f) }
    var angleRad by remember { mutableStateOf(0f) } // vehicle facing direction
    
    // Steering & Throttle control state
    var isGasPressed by remember { mutableStateOf(false) }
    var isReversePressed by remember { mutableStateOf(false) }
    var isSteerLeftPressed by remember { mutableStateOf(false) }
    var isSteerRightPressed by remember { mutableStateOf(false) }
    var isHandbrakePressed by remember { mutableStateOf(false) }

    // Particles & Skidmarks
    val smokeParticles = remember { mutableStateListOf<DriftSmoke>() }
    val skidTrail = remember { mutableStateListOf<SkidmarkNode>() }

    // Dashboard Telemetry
    var currentSpeedKph by remember { mutableStateOf(0f) }
    var activeEngineRpm by remember { mutableStateOf(800) }
    var activeGForce by remember { mutableStateOf(1.0f) }
    var collisionPulse by remember { mutableStateOf(false) }

    // Simulation Loop (Ticker running at ~60 FPS)
    LaunchedEffect(selectedVehicle, frictionMultiplier, powerMultiplier) {
        val dt = 1 / 60f
        while (isActive) {
            delay(16) // tick

            val activeWT = viewModel.customVehicleWheels.value[selectedVehicle] ?: WheelType.STANDARD
            val activeET = viewModel.customVehicleEngineTuning.value[selectedVehicle] ?: EngineTuningLevel.STOCK

            // 1. Calculate throttle engine force
            val baseAcceleration = selectedVehicle.accelerationForce * powerMultiplier * 200f * activeET.accelerationMod
            val maxEngineSpeed = selectedVehicle.maxSpeed * powerMultiplier * activeET.speedMod * activeWT.speedMod
            var engineForce = 0f
            if (isGasPressed) {
                engineForce = baseAcceleration
            } else if (isReversePressed) {
                engineForce = -baseAcceleration * 0.6f
            }

            // 2. Deceleration / Air resistance / Braking
            val airResistance = 1.8f
            val standardBraking = if (isHandbrakePressed) 12.0f else 0.8f
            val frictionDecel = speed * (airResistance + standardBraking)

            // Adjust speed
            speed += (engineForce - frictionDecel) * dt

            // Limit speed caps
            if (speed > maxEngineSpeed) speed = maxEngineSpeed
            if (speed < -maxEngineSpeed * 0.3f) speed = -maxEngineSpeed * 0.3f

            // 3. Handling & Steering
            val baseTurning = selectedVehicle.handlingTurnSpeed
            var turningFactor = baseTurning
            
            // Adjust steering depending on speed (faster speed = lower turning radius; drift makes it turn wide!)
            if (abs(speed) > 10f) {
                val speedNormalized = (abs(speed) / maxEngineSpeed).coerceIn(0.1f, 1.0f)
                turningFactor = baseTurning * (1.1f - speedNormalized * 0.4f)
            }
            
            if (isHandbrakePressed) {
                turningFactor *= 2.2f // drift/spin out!
            }

            if (isSteerLeftPressed) {
                angleRad -= turningFactor * (speed / maxEngineSpeed.coerceAtLeast(100f)) * 4f
            }
            if (isSteerRightPressed) {
                angleRad += turningFactor * (speed / maxEngineSpeed.coerceAtLeast(100f)) * 4f
            }

            // 4. Drift & Tire Lateral slip calculation (Lateral Drift Force)
            // Forward/Lateral unit vectors
            val cosAngle = cos(angleRad)
            val sinAngle = sin(angleRad)
            val forwardVectorX = cosAngle
            val forwardVectorY = sinAngle
            
            // Calculate actual direction of movement (incorporate drift momentum/friction)
            val effectiveFriction = frictionMultiplier * activeWT.frictionMod
            val tireGripThreshold = 180f * effectiveFriction
            val forwardVelX = forwardVectorX * speed
            val forwardVelY = forwardVectorY * speed

            // Blend current velocity towards desired forward heading based on tire grip (friction multiplier)
            // Lower friction means vehicle slides sideways (momentum carries it longer!)
            val slipRatio = (0.05f * (2.2f - effectiveFriction)).coerceIn(0.01f, 0.45f)
            val targetBlend = if (isHandbrakePressed) 0.02f else slipRatio

            velocityX = velocityX + (forwardVelX - velocityX) * targetBlend
            velocityY = velocityY + (forwardVelY - velocityY) * targetBlend

            // 5. Update Position
            posX += velocityX * dt * 2f
            posY += velocityY * dt * 2f

            // Bound checking & elastic bounce collision
            val boundsMargin = 40f
            val canvasWidth = 800f  // Simulated canvas logical coordinate space
            val canvasHeight = 700f

            if (posX < boundsMargin) { posX = boundsMargin; velocityX = -velocityX * 0.4f; speed = -speed * 0.3f; collisionPulse = true }
            if (posX > canvasWidth - boundsMargin) { posX = canvasWidth - boundsMargin; velocityX = -velocityX * 0.4f; speed = -speed * 0.3f; collisionPulse = true }
            if (posY < boundsMargin) { posY = boundsMargin; velocityY = -velocityY * 0.4f; speed = -speed * 0.3f; collisionPulse = true }
            if (posY > canvasHeight - boundsMargin) { posY = canvasHeight - boundsMargin; velocityY = -velocityY * 0.4f; speed = -speed * 0.3f; collisionPulse = true }

            if (collisionPulse) {
                delay(50)
                collisionPulse = false
            }

            // 6. Drift skidmarks & particles emission
            val speedMagnitude = sqrt(velocityX * velocityX + velocityY * velocityY)
            val driftSlideAngle = abs(atan2(velocityY, velocityX) - angleRad) % PI.toFloat()
            val isDrifting = (speedMagnitude > 80f && (driftSlideAngle > 0.15f || isHandbrakePressed)) || isHandbrakePressed

            if (isDrifting && speedMagnitude > 40f) {
                // Spawn smoke particles
                if (smokeParticles.size < 40) {
                    // Spawn smoke on car tires locations
                    val perpX = -sinAngle * 12f
                    val perpY = cosAngle * 12f
                    smokeParticles.add(
                        DriftSmoke(
                            x = posX - forwardVectorX * 20f + perpX,
                            y = posY - forwardVectorY * 20f + perpY,
                            radius = Random.nextFloat() * 6f + 4f,
                            alpha = 0.8f,
                            maxAge = 15 + Random.nextInt(12)
                        )
                    )
                    smokeParticles.add(
                        DriftSmoke(
                            x = posX - forwardVectorX * 20f - perpX,
                            y = posY - forwardVectorY * 20f - perpY,
                            radius = Random.nextFloat() * 6f + 4f,
                            alpha = 0.8f,
                            maxAge = 15 + Random.nextInt(12)
                        )
                    )
                }

                // Append tire tracks positions
                val trackOffX = -sinAngle * 14f
                val trackOffY = cosAngle * 14f
                val rearLeft = Offset(posX - forwardVectorX * 16f + trackOffX, posY - forwardVectorY * 16f + trackOffY)
                val rearRight = Offset(posX - forwardVectorX * 16f - trackOffX, posY - forwardVectorY * 16f - trackOffY)
                
                skidTrail.add(SkidmarkNode(rearLeft, rearRight, if (isHandbrakePressed) 0.6f else 0.35f))
                if (skidTrail.size > 250) {
                    skidTrail.removeAt(0)
                }
            }

            // Age & update particles
            val iterator = smokeParticles.listIterator()
            while (iterator.hasNext()) {
                val particle = iterator.next()
                particle.age++
                particle.radius += 0.6f
                particle.alpha = 1.0f - (particle.age.toFloat() / particle.maxAge.toFloat())
                // drift slightly
                particle.x += Random.nextFloat() * 2f - 1f
                particle.y -= Random.nextFloat() * 1.5f + 0.5f // hot smoke rises up on screen
                if (particle.age >= particle.maxAge) {
                    iterator.remove()
                }
            }

            // 7. Calculate Visual Telemetry
            currentSpeedKph = (speedMagnitude * 0.35f).roundToInt().toFloat()
            val maxRpm = 6500 + activeET.rpmBoost
            activeEngineRpm = (800 + (abs(speed) / maxEngineSpeed) * maxRpm + if (isGasPressed) Random.nextInt(150, 400) else 0).roundToInt()
            
            // Lateral force (turns)
            val lateralForce = (speedMagnitude * turningFactor * 0.15f).coerceIn(1.0f, 4.5f)
            activeGForce = if (isDrifting) lateralForce * 1.2f else lateralForce
        }
    }

    // Main Control column
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SlateBackground)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // LAB HEADER
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(TacticalGreen, RoundedCornerShape(2.dp))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "VEHICLE PHYSICS ENGINE",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = YellowAccent,
                        letterSpacing = 1.sp
                    )
                }
                Text(
                    text = "Aero-friction, drifting mechanics, & tire side slip vectors",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }

            Surface(
                color = DeepBlack.copy(alpha = 0.6f),
                modifier = Modifier.border(BorderStroke(1.dp, GrayBorder), RoundedCornerShape(6.dp)),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = "VER 2.4 / REAL-TIME",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = TacticalGreen
                )
            }
        }

        // SANDBOX FIELD CANVAS
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(2.dp, if (collisionPulse) AccentRed else GrayBorder, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(DeepBlack),
            tonalElevation = 6.dp
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val constraints = this
                val density = LocalDensity.current
                
                val scaleWidth = maxWidth.value
                val scaleHeight = maxHeight.value

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            // Touch dragging on vehicle acts as a magnetic grapple/tow test!
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                posX = (posX + dragAmount.x).coerceIn(50f, 750f)
                                posY = (posY + dragAmount.y).coerceIn(50f, 650f)
                                speed = 100f
                            }
                        }
                ) {
                    val logicalWidth = 800f
                    val logicalHeight = 700f
                    
                    // Map visual resolution scale
                    val ratioX = size.width / logicalWidth
                    val ratioY = size.height / logicalHeight

                    // 1. Draw Grid Background (High tech HUD look)
                    val gridGap = 40f
                    for (x in 0..(logicalWidth / gridGap).toInt()) {
                        drawLine(
                            color = Color(0xFF0F172A),
                            start = Offset(x * gridGap * ratioX, 0f),
                            end = Offset(x * gridGap * ratioX, size.height),
                            strokeWidth = 1f
                        )
                    }
                    for (y in 0..(logicalHeight / gridGap).toInt()) {
                        drawLine(
                            color = Color(0xFF0F172A),
                            start = Offset(0f, y * gridGap * ratioY),
                            end = Offset(size.width, y * gridGap * ratioY),
                            strokeWidth = 1f
                        )
                    }

                    // 2. Draw Obstacles inside sandbox
                    drawTacticalBoulders(ratioX, ratioY)

                    // 3. Draw Tire Track Skidmarks
                    skidTrail.forEach { node ->
                        drawLine(
                            color = Color(0xFF1E293B).copy(alpha = node.opacity),
                            start = Offset(node.posL.x * ratioX, node.posL.y * ratioY),
                            end = Offset(node.posL.x * ratioX, node.posL.y * ratioY),
                            strokeWidth = 3f * ratioX
                        )
                        drawLine(
                            color = Color(0xFF1E293B).copy(alpha = node.opacity),
                            start = Offset(node.posR.x * ratioX, node.posR.y * ratioY),
                            end = Offset(node.posR.x * ratioX, node.posR.y * ratioY),
                            strokeWidth = 3f * ratioX
                        )
                    }

                    // 4. Draw Drift Particles (Smoke)
                    smokeParticles.forEach { particle ->
                        drawCircle(
                            color = Color(0xFF94A3B8).copy(alpha = particle.alpha),
                            radius = particle.radius * ratioX,
                            center = Offset(particle.x * ratioX, particle.y * ratioY)
                        )
                    }

                    // 5. Render Active Tactical Vehicle
                    val vehCol = Color(activeColorHex)
                    translate(left = posX * ratioX, top = posY * ratioY) {
                        rotate(degrees = Math.toDegrees(angleRad.toDouble()).toFloat()) {
                            // Chassis/Base
                            drawRoundRect(
                                color = Color(0xFF1E293B),
                                size = Size(42f * ratioX, 22f * ratioY),
                                topLeft = Offset(-21f * ratioX, -11f * ratioY),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
                            )
                            
                            // Tires (4 tires) customized based on WheelType!
                            val tireColor = Color(activeWheelType.colorHex)
                            val tireW = if (activeWheelType == WheelType.OFFROAD) 13f * ratioX else 10f * ratioX
                            val tireH = if (activeWheelType == WheelType.OFFROAD) 7f * ratioY else 5f * ratioY
                            
                            // Front Left
                            drawRect(tireColor, Offset(10f * ratioX, -15f * ratioY), Size(tireW, tireH))
                            // Front Right
                            drawRect(tireColor, Offset(10f * ratioX, 10f * ratioY), Size(tireW, tireH))
                            // Rear Left
                            drawRect(tireColor, Offset(-18f * ratioX, -15f * ratioY), Size(tireW, tireH))
                            // Rear Right
                            drawRect(tireColor, Offset(-18f * ratioX, 10f * ratioY), Size(tireW, tireH))

                            // Draw specialized internal wheel details/glow rings for cool feedback
                            if (activeWheelType == WheelType.CYBERPUNK) {
                                val neonCyan = Color(0xFF22D3EE)
                                drawCircle(neonCyan, radius = 2f * ratioX, center = Offset(15f * ratioX, -12.5f * ratioY))
                                drawCircle(neonCyan, radius = 2f * ratioX, center = Offset(15f * ratioX, 12.5f * ratioY))
                                drawCircle(neonCyan, radius = 2f * ratioX, center = Offset(-13f * ratioX, -12.5f * ratioY))
                                drawCircle(neonCyan, radius = 2f * ratioX, center = Offset(-13f * ratioX, 12.5f * ratioY))
                            } else if (activeWheelType == WheelType.RACING) {
                                val redRim = Color(0xFFF87171)
                                drawCircle(redRim, radius = 1.5f * ratioX, center = Offset(15f * ratioX, -12.5f * ratioY))
                                drawCircle(redRim, radius = 1.5f * ratioX, center = Offset(15f * ratioX, 12.5f * ratioY))
                                drawCircle(redRim, radius = 1.5f * ratioX, center = Offset(-13f * ratioX, -12.5f * ratioY))
                                drawCircle(redRim, radius = 1.5f * ratioX, center = Offset(-13f * ratioX, 12.5f * ratioY))
                            }

                            // Highlight Accent shell
                            drawRoundRect(
                                color = vehCol,
                                size = Size(30f * ratioX, 16f * ratioY),
                                topLeft = Offset(-15f * ratioX, -8f * ratioY),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                            )

                            // Cockpit dome / windshield (tactical contrast)
                            drawCircle(
                                color = Color.Black,
                                radius = 6f * ratioX,
                                center = Offset(-2f * ratioX, 0f)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.5f),
                                radius = 2f * ratioX,
                                center = Offset(1f * ratioX, -1f * ratioY)
                            )

                            // Spoiler or Armor plating
                            if (selectedVehicle == VehicleModel.ARMORED_TRUCK) {
                                drawRect(
                                    color = Color(0xFF475569),
                                    topLeft = Offset(-18f * ratioX, -11f * ratioY),
                                    size = Size(6f * ratioX, 22f * ratioY)
                                )
                            } else if (selectedVehicle == VehicleModel.TACTICAL_BIKE) {
                                // Draw slimmer aerodynamic shape instead
                                drawRoundRect(
                                    color = Color.Black,
                                    topLeft = Offset(-18f * ratioX, -4f * ratioY),
                                    size = Size(36f * ratioX, 8f * ratioY),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f, 2f)
                                )
                            }
                        }

                        // 6. DRAW VECTOR ARROWS (Physics visualizer overlay)
                        if (showVectors) {
                            // Forward vector
                            val fwdLength = 50f + speed * 0.15f
                            drawLine(
                                color = TacticalGreen,
                                start = Offset(0f, 0f),
                                end = Offset(cos(angleRad) * fwdLength * ratioX, sin(angleRad) * fwdLength * ratioY),
                                strokeWidth = 3f
                            )
                            // Slide vector
                            drawLine(
                                color = BrightBlue,
                                start = Offset(0f, 0f),
                                end = Offset(velocityX * 0.2f * ratioX, velocityY * 0.2f * ratioY),
                                strokeWidth = 2f
                            )
                        }
                    }
                }

                // Sandbox boundaries details (Visual UI elements overlay inside box)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                    contentAlignment = Alignment.TopStart
                ) {
                    Column(
                        modifier = Modifier
                            .background(Color.Black.copy(0.6f), RoundedCornerShape(8.dp))
                            .border(1.dp, GrayBorder, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text("VELOCITY: ${currentSpeedKph.toInt()} KPH", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text("MOTOR RPM: $activeEngineRpm", color = YellowAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text("DRIFT G-FORCE: ${String.format(Locale.US, "%.2f", activeGForce)}G", color = BrightBlue, fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }

        // PHYSICAL CONTROLS PLATFORM
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SmokeSurface, RoundedCornerShape(16.dp))
                .border(1.dp, GrayBorder, RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // TUNING SELECTORS ROW
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Vehicle selection buttons
                VehicleModel.values().forEach { veh ->
                    val isSelected = selectedVehicle == veh
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) YellowAccent else DeepBlack)
                            .clickable { viewModel.setVehicleModel(veh) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = veh.label.uppercase(),
                            color = if (isSelected) Color.Black else Color.Gray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                // CUSTOM GARAGE TOGGLE BUTTON
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (showCustomizer) YellowAccent else DeepBlack)
                        .border(1.dp, if (showCustomizer) Color.Transparent else GrayBorder, RoundedCornerShape(8.dp))
                        .clickable { showCustomizer = !showCustomizer },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Garage Customization Menu",
                        tint = if (showCustomizer) Color.Black else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // COLLAPSIBLE VEHICLE CUSTOMIZATION SUB-MENU
            AnimatedVisibility(
                visible = showCustomizer,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DeepBlack, RoundedCornerShape(12.dp))
                        .border(1.dp, GrayBorder, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Build,
                                contentDescription = null,
                                tint = YellowAccent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "TACTICAL GARAGE CUSTOMIZER",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White
                            )
                        }
                        
                        Text(
                            text = selectedVehicle.label.uppercase(),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = YellowAccent
                        )
                    }

                    HorizontalDivider(color = GrayBorder, thickness = 0.5.dp)

                    // 1. Color Customizer Selector
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "CHASSIS PAINT & GLOSS DECALS",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.Gray,
                            letterSpacing = 0.5.sp
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val paintColors = listOf(
                                0xFFEF4444 to "Crimson",
                                0xFF22C55E to "Acid Green",
                                0xFFA855F7 to "Neon Purple",
                                0xFFEAB308 to "Desert Gold",
                                0xFF06B6D4 to "Cyan Drift",
                                0xFF3B82F6 to "Supersonic",
                                0xFFF97316 to "Apex Orange"
                            )

                            paintColors.forEach { (colorVal, name) ->
                                val isSelected = activeColorHex == colorVal
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color(colorVal))
                                        .border(2.dp, if (isSelected) Color.White else Color.Transparent, CircleShape)
                                        .clickable { viewModel.setVehicleColor(selectedVehicle, colorVal) }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    // 2. Wheel Type customizer Selector
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "TIRE COMPOUND (AFFECTS PHYSICS & GRIP)",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.Gray,
                            letterSpacing = 0.5.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            WheelType.values().forEach { wt ->
                                val isSelected = activeWheelType == wt
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) Color(wt.colorHex).copy(alpha = 0.15f) else Color.Transparent)
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) Color(wt.colorHex) else GrayBorder,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { viewModel.setVehicleWheel(selectedVehicle, wt) }
                                        .padding(horizontal = 4.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = wt.label,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            color = if (isSelected) Color.White else Color.Gray,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = "Grip: ${if (wt.frictionMod > 1.0f) "+" else ""}${((wt.frictionMod - 1f) * 100).toInt()}%",
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color(wt.colorHex) else Color.DarkGray
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    // 3. Engine Performance tuning mapping
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "CHASSIS ENGINE PERFORMANCE TUNING (ECU REFLASH)",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.Gray,
                            letterSpacing = 0.5.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            EngineTuningLevel.values().forEach { tuning ->
                                val isSelected = activeEngineLevel == tuning
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSelected) TacticalGreen.copy(alpha = 0.12f) else Color.Transparent)
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) TacticalGreen else GrayBorder,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable { viewModel.setVehicleEngineTuning(selectedVehicle, tuning) }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = tuning.name,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            color = if (isSelected) TacticalGreen else Color.White
                                        )
                                        Text(
                                            text = "Boost: +${((tuning.accelerationMod - 1f) * 100).toInt()}%HP",
                                            fontSize = 8.sp,
                                            color = Color.Gray,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Real-Time Math Configuration Sliders
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TERRAIN FRICTION (TIRE GRIP): ${String.format(Locale.US, "%.1f", frictionMultiplier)}x",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Slider(
                        value = frictionMultiplier,
                        onValueChange = { viewModel.setPhysicsFriction(it) },
                        valueRange = 0.3f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = YellowAccent,
                            activeTrackColor = YellowAccent
                        )
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ENGINE BOOSTER FORCE: ${String.format(Locale.US, "%.1f", powerMultiplier)}x",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Slider(
                        value = powerMultiplier,
                        onValueChange = { viewModel.setPhysicsPower(it) },
                        valueRange = 0.5f..2.5f,
                        colors = SliderDefaults.colors(
                            thumbColor = BrightBlue,
                            activeTrackColor = BrightBlue
                        )
                    )
                }
            }

            // CONTROLLER BUTTONS (Steering & Pedals)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // STEERING BUTTON GROUP
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButtonDownUp(
                        icon = Icons.Default.ArrowBack,
                        onPressStateChanged = { isSteerLeftPressed = it }
                    )

                    IconButtonDownUp(
                        icon = Icons.Default.ArrowForward,
                        onPressStateChanged = { isSteerRightPressed = it }
                    )
                }

                // DRIFT EMERGENCY HANDBRAKE
                Button(
                    onClick = {},
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isHandbrakePressed) AccentRed else Color(0xFF334155)
                    ),
                    modifier = Modifier
                        .pointerInput(Unit) {
                            detectPressGesture(
                                onPressStateChanged = { isHandbrakePressed = it }
                            )
                        }
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Waves, contentDescription = "Drift", tint = Color.White)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("DRIFT STRAP", color = Color.White, fontWeight = FontWeight.Black, fontSize = 11.sp)
                }

                // PEDALS GROUP (Gas & Brake)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // REVERSE pedal
                    Button(
                        onClick = {},
                        colors = ButtonDefaults.buttonColors(containerColor = if (isReversePressed) AccentRed else Color(0xFF1E293B)),
                        modifier = Modifier
                            .pointerInput(Unit) {
                                detectPressGesture(
                                    onPressStateChanged = { isReversePressed = it }
                                )
                            }
                            .size(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("REV", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp)
                    }

                    // ACCELERATOR Pedal
                    Button(
                        onClick = {},
                        colors = ButtonDefaults.buttonColors(containerColor = if (isGasPressed) TacticalGreen else YellowAccent),
                        modifier = Modifier
                            .pointerInput(Unit) {
                                detectPressGesture(
                                    onPressStateChanged = { isGasPressed = it }
                                )
                            }
                            .size(60.dp),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("GAS", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                }
            }
        }
    }
}

// Draw rocks obstacle course on terrain
fun DrawScope.drawTacticalBoulders(ratioX: Float, ratioY: Float) {
    val stoneBrush = Brush.linearGradient(listOf(Color(0xFF475569), Color(0xFF1E293B)))
    
    // Watchtower bunker platform (center-right)
    drawRect(
        brush = stoneBrush,
        topLeft = Offset(450f * ratioX, 220f * ratioY),
        size = Size(80f * ratioX, 80f * ratioY)
    )
    drawRect(
        color = YellowAccent,
        topLeft = Offset(450f * ratioX, 220f * ratioY),
        size = Size(80f * ratioX, 80f * ratioY),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2f)
    )
    
    // Boulder 2 (left bottom)
    drawCircle(
        brush = stoneBrush,
        radius = 28f * ratioX,
        center = Offset(200f * ratioX, 480f * ratioY)
    )
    
    // Top protective wall
    drawRect(
        brush = stoneBrush,
        topLeft = Offset(150f * ratioX, 100f * ratioY),
        size = Size(160f * ratioX, 15f * ratioY)
    )
}

// Touch gesture capture helper
suspend fun androidx.compose.ui.input.pointer.PointerInputScope.detectPressGesture(
    onPressStateChanged: (Boolean) -> Unit
) {
    awaitPointerEventScope {
        while (true) {
            val down = awaitFirstDown()
            onPressStateChanged(true)
            
            // Wait for pointer release or cancellation
            var released = false
            while (!released) {
                val event = awaitPointerEvent()
                val anyActive = event.changes.any { it.pressed }
                if (!anyActive) {
                    released = true
                }
            }
            onPressStateChanged(false)
        }
    }
}

// Pressable custom button matching Compose rules
@Composable
fun IconButtonDownUp(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onPressStateChanged: (Boolean) -> Unit
) {
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1E293B))
            .border(1.dp, GrayBorder, RoundedCornerShape(12.dp))
            .pointerInput(Unit) {
                detectPressGesture(onPressStateChanged)
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = Color.White)
    }
}

// Extension to float bouncing size animation
val Int.bouncedIndicator: Double
    get() = this.toDouble()
