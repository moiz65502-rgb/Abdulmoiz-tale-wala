package com.example.ui

import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.*
import kotlin.random.Random

// Weather particle model
data class WeatherParticle(
    var x: Float,
    var y: Float,
    var vy: Float,
    var vx: Float,
    val length: Float,
    val size: Float,
    val color: Color
)

@Composable
fun GraphicsEngineView(
    viewModel: TacticalLobbyViewModel,
    modifier: Modifier = Modifier
) {
    val weather by viewModel.selectedWeather.collectAsState()
    val filter by viewModel.selectedPostFilter.collectAsState()
    val shadowAngle by viewModel.shadowDirectionIndex.collectAsState()
    val bloomIntensity by viewModel.bloomIntensity.collectAsState()
    val dynamicShadows by viewModel.isDynamicShadowsEnabled.collectAsState()
    val resolutionScale by viewModel.textureResolutionScale.collectAsState()
    
    val currentFps by viewModel.currentFPS.collectAsState()
    val pipeLoad by viewModel.renderingPipelineLoad.collectAsState()

    // Particles system
    val particles = remember { mutableStateListOf<WeatherParticle>() }
    
    // Simulate lightning timer during storms
    var lightningAlpha by remember { mutableStateOf(0f) }

    LaunchedEffect(weather) {
        particles.clear()
        val count = weather.particleCount
        val col = Color(weather.ambientColor)
        
        for (i in 0..count) {
            val length = when (weather) {
                WeatherPreset.RAINY -> Random.nextFloat() * 15f + 10f
                WeatherPreset.STORMY -> Random.nextFloat() * 22f + 12f
                else -> Random.nextFloat() * 4f + 2f // Fog dust is round or tiny
            }
            particles.add(
                WeatherParticle(
                    x = Random.nextFloat() * 800f,
                    y = Random.nextFloat() * 600f,
                    vy = when (weather) {
                        WeatherPreset.RAINY -> Random.nextFloat() * 300f + 350f
                        WeatherPreset.STORMY -> Random.nextFloat() * 450f + 400f
                        else -> Random.nextFloat() * 60f + 40f // slow drift
                    },
                    vx = when (weather) {
                        WeatherPreset.FOGGY -> Random.nextFloat() * 40f - 20f
                        WeatherPreset.STORMY -> Random.nextFloat() * 100f - 50f
                        else -> 0f
                    },
                    length = length,
                    size = if (weather == WeatherPreset.FOGGY) Random.nextFloat() * 3f + 1f else 1.5f,
                    color = when (weather) {
                        WeatherPreset.RAINY -> Color(0xFF60A5FA)
                        WeatherPreset.STORMY -> Color(0xFF818CF8)
                        else -> Color(0xFFFACC15).copy(alpha = 0.4f)
                    }
                )
            )
        }

        val dt = 1/60f
        while (isActive) {
            delay(16) // ~60fps
            
            // Stormy lightning simulation
            if (weather == WeatherPreset.STORMY) {
                if (Random.nextFloat() < 0.015f) {
                    lightningAlpha = 0.85f
                } else if (lightningAlpha > 0f) {
                    lightningAlpha -= 0.12f
                }
            } else {
                lightningAlpha = 0f
            }

            // Update particles
            val listCopy = particles.toList()
            listCopy.forEachIndexed { idx, particle ->
                particle.y += particle.vy * dt
                particle.x += particle.vx * dt
                
                // Wrap limits
                if (particle.y > 600f) {
                    particle.y = -20f
                    particle.x = Random.nextFloat() * 800f
                }
                if (particle.x > 800f) particle.x = 0f
                if (particle.x < 0f) particle.x = 800f
            }
            
            // Re-trigger visual updates
            if (particles.isNotEmpty()) {
                val p = particles[0]
                particles[0] = p.copy(y = p.y) // forces compose recomposition
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SlateBackground)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // TOP CONTROLS SECTION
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
                            .background(YellowAccent, RoundedCornerShape(2.dp))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "RAY CASTING SPECIALIST",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = YellowAccent,
                        letterSpacing = 1.sp
                    )
                }
                Text(
                    text = "Adjust directional sun, custom shader layers & weather matrices",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }

            Surface(
                color = SmokeSurface.copy(alpha = 0.5f),
                modifier = Modifier.border(BorderStroke(1.dp, GrayBorder), RoundedCornerShape(6.dp)),
                shape = RoundedCornerShape(6.dp)
            ) {
                Text(
                    text = "$currentFps FPS LOCKED",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    color = if (currentFps >= 59) TacticalGreen else YellowAccent
                )
            }
        }

        // RENDER SCREEN PORT
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(2.dp, GrayBorder, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp)),
            color = DeepBlack
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // RENDER CANVAS
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // 1. Draw Ambient Weather sky glow
                    val weatherGlow = Color(weather.ambientColor)
                    drawRect(color = Color(0xFF020617))
                    drawRect(color = weatherGlow.copy(alpha = weatherGlow.alpha * 0.7f))

                    // 2. Draw Lightning Flash
                    if (lightningAlpha > 0f) {
                        drawRect(color = Color.White.copy(alpha = lightningAlpha))
                    }

                    // 3. Render Simulated Terrain Objects
                    val obstacles = listOf(
                        // Compound 1: Watchtower Concrete (Center point 350, 250, width 70, height 70)
                        RenderObject("WATCHTOWER_BASE", Offset(250f, h/2 - 50f), Size(100f, 100f), Color(0xFF334155)),
                        // Compound 2: Tactical Defense barricade
                        RenderObject("BURIED_ROCK", Offset(w - 260f, h/2 + 20f), Size(65f, 65f), Color(0xFF475569)),
                        // Compound 3: Ammo Container crate
                        RenderObject("CRATE", Offset(w/2 - 120f, h/2 + 80f), Size(45f, 40f), Color(0xFFEAB308))
                    )

                    // 4. DRAW DYNAMIC VOLUMETRIC SHADOWS
                    if (dynamicShadows) {
                        // Project shadow vectors for each building based on sun angle!
                        obstacles.forEach { obj ->
                            val center = Offset(obj.pos.x + obj.size.width/2, obj.pos.y + obj.size.height/2)
                            val rad = Math.toRadians(shadowAngle.toDouble())
                            // Shadow projection unit vector
                            val sx = cos(rad).toFloat()
                            val sy = sin(rad).toFloat()
                            val shadowLength = 220f // Length of shadow cast

                            // For 3D styled box projection, project corner shadows
                            val c1 = obj.pos
                            val c2 = Offset(obj.pos.x + obj.size.width, obj.pos.y)
                            val c3 = Offset(obj.pos.x + obj.size.width, obj.pos.y + obj.size.height)
                            val c4 = Offset(obj.pos.x, obj.pos.y + obj.size.height)

                            // Projected shadow points
                            val p1 = Offset(c1.x + sx * shadowLength, c1.y + sy * shadowLength)
                            val p2 = Offset(c2.x + sx * shadowLength, c2.y + sy * shadowLength)
                            val p3 = Offset(c3.x + sx * shadowLength, c3.y + sy * shadowLength)
                            val p4 = Offset(c4.x + sx * shadowLength, c4.y + sy * shadowLength)

                            // Construct a smooth polygon path for shadow overlay
                            val shadowPath = Path().apply {
                                moveTo(c1.x, c1.y)
                                lineTo(c2.x, c2.y)
                                lineTo(p2.x, p2.y)
                                lineTo(p3.x, p3.y)
                                lineTo(p4.x, p4.y)
                                lineTo(c4.x, c4.y)
                                close()
                            }

                            // Dark transparent shade
                            drawPath(
                                path = shadowPath,
                                color = Color(0x99010408)
                            )
                        }
                    }

                    // 5. Raw Draw Building Objects above shadows
                    obstacles.forEach { obj ->
                        // Base box
                        drawRoundRect(
                            color = obj.color,
                            topLeft = obj.pos,
                            size = obj.size,
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
                        )
                        // Bevel edges (3D highlights)
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.15f),
                            topLeft = obj.pos,
                            size = obj.size,
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f),
                            style = Stroke(width = 2f)
                        )

                        // If watchtower base, draw top helipad structure
                        if (obj.id == "WATCHTOWER_BASE") {
                            drawCircle(
                                color = Color(0xFF1E293B),
                                radius = 30f,
                                center = Offset(obj.pos.x + obj.size.width/2, obj.pos.y + obj.size.height/2)
                            )
                            drawCircle(
                                color = YellowAccent,
                                radius = 25f,
                                center = Offset(obj.pos.x + obj.size.width/2, obj.pos.y + obj.size.height/2),
                                style = Stroke(width = 2f)
                            )
                        }
                    }

                    // 6. Draw Directional Sun Source Node Locator
                    val sunDistance = 250f
                    val sunRad = Math.toRadians(shadowAngle.toDouble() - 180f) // opposite to shadow!
                    val centerW = w / 2
                    val centerH = h / 2
                    val sunX = centerW + cos(sunRad).toFloat() * sunDistance
                    val sunY = centerH + sin(sunRad).toFloat() * sunDistance
                    
                    // Draw Sun starburst and rays
                    drawCircle(
                        color = YellowAccent.copy(alpha = 0.3f),
                        radius = 45f,
                        center = Offset(sunX, sunY)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 14f,
                        center = Offset(sunX, sunY)
                    )
                    
                    // Ray target lines
                    drawLine(
                        color = YellowAccent.copy(alpha = 0.15f),
                        start = Offset(sunX, sunY),
                        end = Offset(centerW, centerH),
                        strokeWidth = 3f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 10f))
                    )

                    // 7. Draw weather particles (Rains, Drops) on top
                    val scaleX = w / 800f
                    val scaleY = h / 600f
                    particles.forEach { particle ->
                        if (weather == WeatherPreset.RAINY || weather == WeatherPreset.STORMY) {
                            // Rain vectors
                            drawLine(
                                color = particle.color.copy(alpha = 0.65f),
                                start = Offset(particle.x * scaleX, particle.y * scaleY),
                                end = Offset((particle.x + particle.vx * 0.08f) * scaleX, (particle.y + particle.length) * scaleY),
                                strokeWidth = particle.size
                            )
                        } else if (weather == WeatherPreset.FOGGY) {
                            // Fog particles
                            drawCircle(
                                color = Color(0xFFF1F5F9).copy(alpha = 0.28f),
                                radius = particle.length * scaleX,
                                center = Offset(particle.x * scaleX, particle.y * scaleY)
                            )
                        }
                    }
                }

                // 8. GRAPHICS POST FILTER OVERLAYS (Nightvision, Thermal FLIR, Aberration)
                when (filter) {
                    PostFilter.NIGHT_VISION -> {
                        // Matrix style green tint with CRT noise scanlines
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0x3310B981))
                                .drawBehind {
                                    val rowCount = 200
                                    val rowHeight = size.height / rowCount
                                    for (i in 0..rowCount step 3) {
                                        drawRect(
                                            color = Color.Black.copy(alpha = 0.18f),
                                            topLeft = Offset(0f, i * rowHeight),
                                            size = Size(size.width, rowHeight)
                                        )
                                    }
                                }
                        ) {
                            // Thermal reticle
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .border(15.dp, Color(0x66065535))
                            )
                        }
                    }
                    PostFilter.THERMAL -> {
                        // Abstract FLIR thermal mapping: highlight edges and objects in infrared red
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        colorStops = arrayOf(
                                            0.0f to Color(0x59030712),
                                            0.5f to Color(0x4D1E3A8A),
                                            0.85f to Color(0x597E22CE),
                                            1.0f to Color(0x73DC2626)
                                        )
                                    )
                                )
                                .drawBehind {
                                    // Reticle targeting
                                    drawCircle(
                                        color = Color.Red.copy(0.4f),
                                        radius = 120f,
                                        center = center,
                                        style = Stroke(width = 2f)
                                    )
                                    drawLine(Color.Red.copy(0.4f), Offset(center.x - 150f, center.y), Offset(center.x + 150f, center.y), 1.5f)
                                    drawLine(Color.Red.copy(0.4f), Offset(center.x, center.y - 150f), Offset(center.x, center.y + 150f), 1.5f)
                                }
                        )
                    }
                    PostFilter.ABERRATION -> {
                        // Cyberpunk chromatic aberration mesh grid
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawBehind {
                                    // Cyan-magenta grid alignment
                                    val linesX = 14
                                    val cellW = size.width / linesX
                                    for (i in 1..linesX) {
                                        drawLine(Color(0x2B06B6D4), Offset(i * cellW, 0f), Offset(i * cellW, size.height), 1f)
                                        drawLine(Color(0x2BEC4899), Offset(i * cellW + 3f, 0f), Offset(i * cellW + 3f, size.height), 1f)
                                    }
                                    val linesY = 12
                                    val cellH = size.height / linesY
                                    for (j in 1..linesY) {
                                        drawLine(Color(0x2B06B6D4), Offset(0f, j * cellH), Offset(size.width, j * cellH), 1f)
                                        drawLine(Color(0x2BEC4899), Offset(0f, j * cellH + 3f), Offset(size.width, j * cellH + 3f), 1f)
                                    }
                                }
                        )
                    }
                    else -> {} // Direct Feed
                }

                // BOTTOM TELEMETRY BAR (HUD)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    contentAlignment = Alignment.BottomStart
                ) {
                    Column(
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(8.dp))
                            .border(1.dp, GrayBorder, RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Text("GPU LATENCY: 4.8 MS", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text("ACTIVE VERTICES: 254,410", color = YellowAccent, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text("DRAW CALLS: 48", color = TacticalGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                        Text("RAYCASTER PIPELINE: $pipeLoad%", color = BrightBlue, fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }
            }
        }

        // CONTROL SLIDERS DECK
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(SmokeSurface, RoundedCornerShape(16.dp))
                .border(1.dp, GrayBorder, RoundedCornerShape(16.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // WEATHER BUTTONS TAB ROW
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                WeatherPreset.values().forEach { preset ->
                    val isSelected = weather == preset
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) YellowAccent else DeepBlack)
                            .clickable { viewModel.setWeather(preset) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = preset.label.substringBefore(" (").uppercase(),
                            color = if (isSelected) Color.Black else Color.Gray,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            // POST FILTER DROPDOWN TAB ROW
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PostFilter.values().forEach { flt ->
                    val isSelected = filter == flt
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) BrightBlue else DeepBlack)
                            .clickable { viewModel.setPostFilter(flt) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = flt.name.uppercase(),
                            color = if (isSelected) Color.White else Color.Gray,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            // SUN DIRECTION SLIDER & CONFIG TOGGLES
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1.3f)) {
                    Text(
                        text = "RAY SUN POSITION: ${shadowAngle.toInt()}° DEG",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Slider(
                        value = shadowAngle,
                        onValueChange = { viewModel.setShadowDirection(it) },
                        valueRange = 0f..359f,
                        colors = SliderDefaults.colors(
                            thumbColor = YellowAccent,
                            activeTrackColor = YellowAccent
                        )
                    )
                }

                // Shadow enabled checkbox
                Column(
                    modifier = Modifier
                        .weight(0.7f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "RAY TRACING",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray
                    )
                    Switch(
                        checked = dynamicShadows,
                        onCheckedChange = { viewModel.setDynamicShadowsEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = YellowAccent,
                            checkedTrackColor = YellowAccent.copy(alpha = 0.5f)
                        )
                    )
                }
            }
        }
    }
}

data class RenderObject(
    val id: String,
    val pos: Offset,
    val size: Size,
    val color: Color
)
