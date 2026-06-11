package com.example.ui

import java.util.Locale
import android.graphics.PointF
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.*
import kotlin.random.Random

// --- Weapon Data Model ---
enum class InteractiveWeapon(
    val label: String,
    val damage: Float,
    val fireRateMs: Long,
    val range: Float,
    val colorHex: Long,
    val description: String
) {
    M416("M416 Rifle", 22f, 180, 450f, 0xFF22D3EE, "Cyan tactical rifle. High fire rate, low recoil."),
    AKM("AKM 7.62", 35f, 260, 380f, 0xFFF97316, "Heavy assault gun. Devastating close-range power."),
    AWM("AWM Sniper", 100f, 1500, 750f, 0xFFEAB308, "Golden tier custom sniper. Legendary one-shot precision."),
    PAN("Frying Pan", 15f, 500, 70f, 0xFF94A3B8, "Blocks incoming damage from rear guards.")
}

// --- Bot/Enemy Entity ---
data class CombatBot(
    val id: Int,
    val name: String,
    var x: Float,
    var y: Float,
    var hp: Float,
    var maxHp: Float,
    var weapon: InteractiveWeapon,
    var angleRad: Float = 0f,
    var speed: Float = 1.4f,
    var patrolTarget: Offset = Offset(0f, 0f),
    var isAlert: Boolean = false,
    var isShooting: Boolean = false,
    var alive: Boolean = true
)

// --- Loot Crate Entity ---
data class LootDrop(
    val id: Int,
    val x: Float,
    val y: Float,
    val type: String, // "CRATE", "MEDKIT", "DRINK", "HELMET3", "GHILLIE", "M416", "AKM", "AWM"
    var collected: Boolean = false,
    val isAirdrop: Boolean = false
)

// --- Bullet Trace Entity ---
data class BulletTrace(
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    var progress: Float = 0f,
    val color: Color,
    val isPlayerBullet: Boolean,
    var alive: Boolean = true
)

// --- Damage Text Indicator ---
data class DamageIndicator(
    val text: String,
    val x: Float,
    val y: Float,
    var opacity: Float = 1f,
    var offsetUp: Float = 0f,
    val isHeal: Boolean = false
)

@Composable
fun BattlegroundGame(
    viewModel: TacticalLobbyViewModel,
    selectedVehicle: VehicleModel,
    activeColorHex: Long,
    activeWheelType: WheelType,
    activeEngineLevel: EngineTuningLevel,
    selectedMap: String,
    onMatchFinish: (Boolean) -> Unit
) {
    // --- Phase & Environment State ---
    var playPhase by remember { mutableStateOf("READY") } // "READY", "DROPSHIP", "PARACHUTE", "LANDED"
    var timerCountdown by remember { mutableStateOf(3) }
    
    // Virtual Arena properties
    val arenaSize = 1000f // 1000x1000 logical grid
    
    // Player status state
    var playerX by remember { mutableStateOf(500f) }
    var playerY by remember { mutableStateOf(500f) }
    var playerAngle by remember { mutableStateOf(0f) } // radians
    var playerHp by remember { mutableStateOf(100f) }
    var playerShield by remember { mutableStateOf(40f) }
    var scoreKills by remember { mutableStateOf(0) }
    var survivalRemaining by remember { mutableStateOf(12) } // starts with 12 alive inside server
    
    // Backpack inventory items
    val prefWeapon by viewModel.preferredWeapon.collectAsState()
    var inventoryItemM416 by remember(prefWeapon) { mutableStateOf(prefWeapon == "M416") }
    var inventoryItemAKM by remember(prefWeapon) { mutableStateOf(prefWeapon == "AKM") }
    var inventoryItemAWM by remember(prefWeapon) { mutableStateOf(prefWeapon == "AWM") }
    var inventoryHHelmet3 by remember { mutableStateOf(false) }
    var inventoryHGhillie by remember { mutableStateOf(false) }
    var healsMedkitCount by remember { mutableStateOf(2) }
    var healsDrinkCount by remember { mutableStateOf(3) }
    
    var selectedGun by remember(prefWeapon) { 
        mutableStateOf(
            when (prefWeapon) {
                "M416" -> InteractiveWeapon.M416
                "AKM" -> InteractiveWeapon.AKM
                "AWM" -> InteractiveWeapon.AWM
                "PAN" -> InteractiveWeapon.PAN
                else -> InteractiveWeapon.M416 // default fallback
            }
        )
    }
    var currentAmmo by remember(prefWeapon) { 
        mutableStateOf(
            when (prefWeapon) {
                "M416" -> 120
                "AKM" -> 120
                "AWM" -> 25
                else -> 0
            }
        ) 
    }
    
    // Scope aim state
    var isScopeActive by remember { mutableStateOf(false) }
    
    // Healing action timer progress
    var healInProgress by remember { mutableStateOf(false) }
    var healTimerLeft by remember { mutableStateOf(0f) }
    
    // Vehicles tracking state
    var vehicleSpawnedX by remember { mutableStateOf(420f) }
    var vehicleSpawnedY by remember { mutableStateOf(380f) }
    var isDrivingVehicle by remember { mutableStateOf(false) }
    
    // Parachute descent state
    var parachuteAltitude by remember { mutableStateOf(1000f) }
    var parachuteRegion by remember { mutableStateOf("POCHINKI SECTOR") }
    
    // Safe Zone coordinates
    var safeZoneCenterX by remember { mutableStateOf(500f) }
    var safeZoneCenterY by remember { mutableStateOf(500f) }
    var safeZoneRadius by remember { mutableStateOf(400f) }
    var blueZoneRadius by remember { mutableStateOf(600f) }
    
    // Quick Chat radio text
    var activeRadioAnnouncement by remember { mutableStateOf("") }
    var activeRadioDuration by remember { mutableStateOf(0) }
    
    // Dual Joysticks touches
    var isMoveActive by remember { mutableStateOf(false) }
    var moveJoystickX by remember { mutableStateOf(0f) }
    var moveJoystickY by remember { mutableStateOf(0f) }
    
    // Bot lists
    val botsList = remember { mutableStateListOf<CombatBot>() }
    // Loot lists
    val lootList = remember { mutableStateListOf<LootDrop>() }
    // Bullet trace lines lists
    val bulletTraces = remember { mutableStateListOf<BulletTrace>() }
    // Floating damage texts lists
    val damageTexts = remember { mutableStateListOf<DamageIndicator>() }
    
    // Timing ticks for automated bullet refire
    var lastPlayerFireTime by remember { mutableStateOf(0L) }
    var isFiringButtonPressed by remember { mutableStateOf(false) }

    // Display density size config
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    // --- Sound FX triggers represented as a screen vibration trigger ---
    var screenShakeAmount by remember { mutableStateOf(0f) }
    
    // --- 1. Initial State Initialization ---
    LaunchedEffect(Unit) {
        // Build 11 bots with funny names and spawn coords
        val botNames = listOf(
            "Shroud_Clone", "Dynamo_OP", "Ninja_Bot", "Camp_Master[NP]", "Mortal_Vibe",
            "Pochinki_King", "Loot_Goblin", "Sniper_Zafar", "AWM_Legit", "Rush_Hours", "Gabu_Slayer"
        )
        botNames.forEachIndexed { idx, name ->
            botsList.add(
                CombatBot(
                    id = idx,
                    name = name,
                    x = Random.nextInt(150, 850).toFloat(),
                    y = Random.nextInt(150, 850).toFloat(),
                    hp = 100f,
                    maxHp = 100f,
                    weapon = if (idx % 3 == 0) InteractiveWeapon.M416 else if (idx % 3 == 1) InteractiveWeapon.AKM else InteractiveWeapon.AWM,
                    patrolTarget = Offset(Random.nextInt(50, 950).toFloat(), Random.nextInt(50, 950).toFloat()),
                    speed = Random.nextDouble(1.0, 1.8).toFloat()
                )
            )
        }
        
        // Spawn loot items around Pochinki landscape
        val lootPositions = listOf(
            Offset(520f, 480f) to "M416",
            Offset(460f, 530f) to "MEDKIT",
            Offset(440f, 410f) to "DRINK",
            Offset(380f, 620f) to "AKM",
            Offset(210f, 210f) to "AWM",
            Offset(680f, 320f) to "HELMET3",
            Offset(750f, 750f) to "GHILLIE",
            Offset(280f, 820f) to "DRINK",
            Offset(890f, 180f) to "MEDKIT",
            Offset(610f, 580f) to "M416"
        )
        lootPositions.forEachIndexed { idx, (pos, type) ->
            lootList.add(LootDrop(id = idx, x = pos.x, y = pos.y, type = type))
        }

        // Add 3 airdrop crates marked with Red/Blue special aura
        lootList.add(LootDrop(id = 100, x = 600f, y = 450f, type = "AWM", isAirdrop = true))
        lootList.add(LootDrop(id = 101, x = 320f, y = 700f, type = "GHILLIE", isAirdrop = true))
        
        // Start readiness count down
        while (timerCountdown > 0) {
            delay(1000)
            timerCountdown--
        }
        playPhase = "DROPSHIP"
    }

    // --- 2. Parachute Simulation Timeline Ticker ---
    LaunchedEffect(playPhase) {
        if (playPhase == "PARACHUTE") {
            while (parachuteAltitude > 0f) {
                delay(80)
                parachuteAltitude -= 18f
                // Move player around slightly while parachuting
                if (isMoveActive) {
                    playerX += (moveJoystickX * 0.15f)
                    playerY += (moveJoystickY * 0.15f)
                }
                
                // Identify landing sector
                parachuteRegion = when (selectedMap) {
                    "LAHORE METROPOLIS" -> {
                        when {
                            playerX in 400f..650f && playerY in 400f..650f -> "BADSHAHI MOSQUE PLAZA (HOT-ZONE!)"
                            playerX < 350f && playerY < 350f -> "MINAR-E-PAKISTAN RAMPS (HIGH LOOT)"
                            playerX > 700f -> "WALLED CITY ANCIENT GATES"
                            else -> "LAHORE SHALIMAR RECREATION OUTPOST"
                        }
                    }
                    "GULBERG URBAN FORCE" -> {
                        when {
                            playerX in 400f..650f && playerY in 400f..650f -> "M.M. ALAM STRIP (HIGH-END LOOT!)"
                            playerX < 350f && playerY < 350f -> "LIBERTY ROUNDABOUT FORCE TRAP"
                            playerX > 700f -> "MAIN BOULEVARD TACTICAL ROOFS"
                            else -> "GULBERG COZY OUTPOSTS"
                        }
                    }
                    "DHA MILITARY ENCLAVE" -> {
                        when {
                            playerX in 400f..650f && playerY in 400f..650f -> "SECTOR Y BARRACKS (AMMUNITION ARSENAL)"
                            playerX < 350f && playerY < 350f -> "DHA CANTONMENT HEADQUARTERS"
                            playerX > 700f -> "RING ROAD MILITARY GATEWAY"
                            else -> "DEFENSE SUBURB COVERS"
                        }
                    }
                    else -> {
                        when {
                            playerX in 400f..650f && playerY in 400f..650f -> "BADSHAHI MOSQUE PLAZA (HOT-ZONE!)"
                            playerX < 350f && playerY < 350f -> "MINAR-E-PAKISTAN RAMPS (HIGH LOOT)"
                            playerX > 700f -> "WALLED CITY ANCIENT GATES"
                            else -> "LAHORE SHALIMAR RECREATION OUTPOST"
                        }
                    }
                }
            }
            // Altitude hits 0 -> Land!
            playPhase = "LANDED"
            activeRadioAnnouncement = "LANDED IN $parachuteRegion! QUICK! ACQUIRE LOOT!"
            activeRadioDuration = 5
        }
    }

    // --- 3. Main Live Ticker (The Game Loop at 60 FPS) ---
    LaunchedEffect(playPhase) {
        if (playPhase == "LANDED" || playPhase == "DROPSHIP") {
            var loopTickCount = 0
            while (isActive) {
                delay(16) // ~60fps
                loopTickCount++

                // Decline screen shake factor over time
                if (screenShakeAmount > 0f) {
                    screenShakeAmount = (screenShakeAmount - 0.4f).coerceAtLeast(0f)
                }

                // Decay voice notification timers
                if (loopTickCount % 60 == 0) { // every 1 second
                    if (activeRadioDuration > 0) {
                        activeRadioDuration--
                        if (activeRadioDuration == 0) activeRadioAnnouncement = ""
                    }
                    
                    // Increment points or count down surviving bots
                    val alive = botsList.count { it.alive } + 1 // bots + player
                    survivalRemaining = alive
                    
                    if (alive == 1 && playerHp > 0) {
                        // Winner winner chicken dinner!
                        onMatchFinish(true)
                        break
                    }
                    if (playerHp <= 0) {
                        // Defeated
                        onMatchFinish(false)
                        break
                    }
                }

                if (playPhase == "LANDED") {
                    // 1. Shrink Safe Zone electrical fields
                    if (loopTickCount % 5 == 0) {
                        blueZoneRadius = (blueZoneRadius - 0.25f).coerceAtLeast(safeZoneRadius - 20f)
                    }
                    
                    // Check if player is stuck in electric blue zone outside the safe radius
                    val dx = playerX - safeZoneCenterX
                    val dy = playerY - safeZoneCenterY
                    val distanceToCenter = sqrt(dx * dx + dy * dy)
                    if (distanceToCenter > blueZoneRadius) {
                        playerHp = (playerHp - 0.35f).coerceAtLeast(0f)
                        if (loopTickCount % 30 == 0) {
                            damageTexts.add(DamageIndicator("BLUE ZONE OUTSIDE!", playerX + Random.nextInt(-20, 20), playerY - 30f, opacity = 1.0f))
                        }
                    }

                    // 2. Process Player Movement Joystick Input
                    if (isMoveActive) {
                        val activeSpeed = if (isDrivingVehicle) {
                            val engineMod = activeEngineLevel.accelerationMod * 6.5f
                            engineMod
                        } else {
                            val bootMod = if (inventoryHGhillie) 1.15f else 1.0f
                            2.4f * bootMod * (if (isScopeActive) 0.5f else 1.0f)
                        }
                        
                        val speedMod = activeWheelType.frictionMod
                        playerX = (playerX + moveJoystickX * activeSpeed * speedMod).coerceIn(10f, arenaSize - 10f)
                        playerY = (playerY + moveJoystickY * activeSpeed * speedMod).coerceIn(10f, arenaSize - 10f)
                        playerAngle = atan2(moveJoystickY, moveJoystickX)

                        // Update driving vehicle coordinates together
                        if (isDrivingVehicle) {
                            vehicleSpawnedX = playerX
                            vehicleSpawnedY = playerY
                        }
                    }

                    // 3. Process Automatic Gun Fire Ticks if shooting triggers
                    if (isFiringButtonPressed) {
                        val now = System.currentTimeMillis()
                        val gun = selectedGun
                        if (gun != null) {
                            if (now - lastPlayerFireTime >= gun.fireRateMs) {
                                lastPlayerFireTime = now
                                if (currentAmmo > 0 || gun == InteractiveWeapon.PAN) {
                                    if (gun != InteractiveWeapon.PAN) currentAmmo--
                                    
                                    // Generate player muzzle fire
                                    screenShakeAmount = if (gun == InteractiveWeapon.AWM) 7f else 3f
                                    val recoilRad = playerAngle + Random.nextDouble(-0.06, 0.06).toFloat() * (if (isScopeActive) 0.15f else 1.0f)
                                    val endX = playerX + cos(recoilRad) * gun.range
                                    val endY = playerY + sin(recoilRad) * gun.range
                                    
                                    bulletTraces.add(
                                        BulletTrace(
                                            startX = playerX,
                                            startY = playerY,
                                            endX = endX,
                                            endY = endY,
                                            color = Color(gun.colorHex),
                                            isPlayerBullet = true
                                        )
                                    )

                                    // Bullet Collision detection logic with enemies
                                    botsList.forEach { bot ->
                                        if (bot.alive) {
                                            val bDx = bot.x - playerX
                                            val bDy = bot.y - playerY
                                            val botCenterDist = sqrt(bDx * bDx + bDy * bDy)
                                            if (botCenterDist <= gun.range) {
                                                // Check if bullet line intersects bot circle
                                                val toBotAngle = atan2(bDy, bDx)
                                                val angleDifference = abs(recoilRad - toBotAngle)
                                                if (angleDifference < 0.15f) {
                                                    // High Precision Hit!
                                                    val randomSpreadFactor = Random.nextFloat()
                                                    val finalDmg = if (randomSpreadFactor > 0.85f && gun == InteractiveWeapon.AWM) {
                                                        bot.hp = 0f
                                                        damageTexts.add(DamageIndicator("💥 HEADSHOT 100 HP!", bot.x, bot.y - 40f))
                                                        100f
                                                    } else {
                                                        bot.hp = (bot.hp - gun.damage).coerceAtLeast(0f)
                                                        damageTexts.add(DamageIndicator("-${gun.damage.toInt()} HP", bot.x, bot.y - 20f))
                                                        gun.damage
                                                    }
                                                    
                                                    if (bot.hp <= 0f) {
                                                        bot.alive = false
                                                        scoreKills++
                                                        activeRadioAnnouncement = "ELIMINATED ${bot.name} WITH ${gun.name}!"
                                                        activeRadioDuration = 4
                                                        
                                                        // Spawn dead crate loot box
                                                        lootList.add(LootDrop(id = Random.nextInt(1000, 9999), x = bot.x, y = bot.y, type = "CRATE"))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    // Out of Ammo warn
                                    activeRadioAnnouncement = "NEED AMMO! RELOAD!"
                                    activeRadioDuration = 2
                                    isFiringButtonPressed = false
                                }
                            }
                        }
                    }

                    // 4. Process Healing Progression tick
                    if (healInProgress) {
                        healTimerLeft -= 0.016f
                        if (healTimerLeft <= 0f) {
                            healInProgress = false
                            playerHp = (playerHp + 45f).coerceIn(0f, 100f)
                            damageTexts.add(DamageIndicator("+45 HP REVIVED!", playerX, playerY - 35f, isHeal = true))
                        }
                    }

                    // 5. Update Bullet Traces and Fade Damage indicators
                    val traceIterator = bulletTraces.iterator()
                    while (traceIterator.hasNext()) {
                        val trace = traceIterator.next()
                        trace.progress += 0.22f // swift travel
                        if (trace.progress >= 1.0f) {
                            trace.alive = false
                        }
                    }
                    bulletTraces.removeAll { !it.alive }

                    // Fade text counters
                    damageTexts.forEach { text ->
                        text.opacity -= 0.024f
                        text.offsetUp += 0.9f
                    }
                    damageTexts.removeIf { it.opacity <= 0f }

                    // 6. Process Bot Movements & Combat Behaviors AI
                    botsList.forEach { bot ->
                        if (bot.alive) {
                            val toPlayerX = playerX - bot.x
                            val toPlayerY = playerY - bot.y
                            val distToPlayer = sqrt(toPlayerX * toPlayerX + toPlayerY * toPlayerY)

                            // If player driving SUV / Buggy runs over a bot, squash them!
                            if (isDrivingVehicle && distToPlayer <= 26f) {
                                bot.hp = 0f
                                bot.alive = false
                                scoreKills++
                                activeRadioAnnouncement = "VEHICULAR CRUSH SECURED ON ${bot.name}!"
                                activeRadioDuration = 4
                                damageTexts.add(DamageIndicator("🚗 CRUSHED 150 DMG!", bot.x, bot.y - 35f))
                                lootList.add(LootDrop(id = Random.nextInt(2000, 9999), x = bot.x, y = bot.y, type = "CRATE"))
                            }

                            // Range scan: if alert, bot targets player. Otherwise patrol randomly.
                            if (distToPlayer <= 220f && !inventoryHGhillie) {
                                bot.isAlert = true
                                bot.angleRad = atan2(toPlayerY, toPlayerX)
                                
                                // Face target player and crawl/walk slowly
                                bot.x += cos(bot.angleRad) * bot.speed * 0.7f
                                bot.y += sin(bot.angleRad) * bot.speed * 0.7f

                                // Check if fire rate tick triggers for bot
                                if (loopTickCount % 90 == 0) {
                                    bot.isShooting = true
                                    
                                    // Trace bot fire line
                                    bulletTraces.add(
                                        BulletTrace(
                                            startX = bot.x,
                                            startY = bot.y,
                                            endX = playerX + Random.nextInt(-15, 15),
                                            endY = playerY + Random.nextInt(-15, 15),
                                            color = Color.Red,
                                            isPlayerBullet = false
                                        )
                                    )

                                    // Deal damage to player with helmet mitigation!
                                    val helmetFactor = if (inventoryHHelmet3) 0.45f else 1.0f
                                    val vestFactor = 0.75f
                                    val finalPlayerDamage = bot.weapon.damage * helmetFactor * vestFactor
                                    
                                    if (playerShield > 0) {
                                        playerShield = (playerShield - finalPlayerDamage * 0.5f).coerceAtLeast(0f)
                                        playerHp = (playerHp - finalPlayerDamage * 0.5f).coerceAtLeast(0f)
                                    } else {
                                        playerHp = (playerHp - finalPlayerDamage).coerceAtLeast(0f)
                                    }
                                    
                                    damageTexts.add(DamageIndicator("-${finalPlayerDamage.toInt()} HP", playerX, playerY - 20f))
                                    screenShakeAmount = 3.5f
                                } else {
                                    bot.isShooting = false
                                }
                            } else {
                                bot.isAlert = false
                                bot.isShooting = false
                                // Move towards patrol coordinates
                                val toPatrolDx = bot.patrolTarget.x - bot.x
                                val toPatrolDy = bot.patrolTarget.y - bot.y
                                val distPatrol = sqrt(toPatrolDx * toPatrolDx + toPatrolDy * toPatrolDy)
                                if (distPatrol > 15f) {
                                    bot.angleRad = atan2(toPatrolDy, toPatrolDx)
                                    bot.x += cos(bot.angleRad) * bot.speed
                                    bot.y += sin(bot.angleRad) * bot.speed
                                } else {
                                    // Choose a new random coordinate
                                    bot.patrolTarget = Offset(Random.nextInt(50, 950).toFloat(), Random.nextInt(50, 950).toFloat())
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Capture Local Screen orientation dimensions to map offset positions dynamically
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onGloballyPositioned { coordinates ->
                canvasSize = coordinates.size
            }
    ) {
        when (playPhase) {
            "READY" -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "FRONTLINE BATTLEGROUND LIVE",
                        color = YellowAccent,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        letterSpacing = 1.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "CONNECTING TO MATCH SERVERS • ESTABLISHING SECURE PING",
                        color = Color.LightGray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(20.dp))
                    CircularProgressIndicator(color = YellowAccent, strokeWidth = 3.dp)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "PREPARING DROPSHIP ALTITUDE MATRIX...",
                        color = Color.Gray,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
            
            "DROPSHIP" -> {
                // Drop phase display map
                Box(modifier = Modifier.fillMaxSize()) {
                    // Sky canvas with rotating layout paths
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Drawing isometric Erangel map background grid
                        drawRect(Color(0xFF1E293B))
                        
                        // Green spots matching high loot areas
                        drawCircle(Color(0xFF0F5132).copy(alpha = 0.5f), radius = 100f, center = Offset(size.width * 0.5f, size.height * 0.5f)) // Pochinki
                        drawCircle(Color(0xFF198754).copy(alpha = 0.4f), radius = 80f, center = Offset(size.width * 0.25f, size.height * 0.3f)) // Military
                        drawCircle(Color(0xFF198754).copy(alpha = 0.4f), radius = 75f, center = Offset(size.width * 0.8f, size.height * 0.65f)) // Yasnaya
                        
                        // Map labels
                        // Dropship route
                        drawLine(
                            color = Color(0xFF38BDF8),
                            start = Offset(0f, size.height * 0.5f),
                            end = Offset(size.width, size.height * 0.5f),
                            strokeWidth = 2f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 10f), 0f)
                        )
                    }

                    // Top header details
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.7f))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("BATTLE DROPSHIP FLYING - $selectedMap", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                            Text("ALTITUDE: 1500m • SPEED: MACH 1.8", color = TacticalGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                        
                        Button(
                            onClick = { playPhase = "PARACHUTE" },
                            colors = ButtonDefaults.buttonColors(containerColor = YellowAccent),
                            shape = CutCornerShape(8.dp),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = "Eject", tint = Color.Black)
                            Spacer(Modifier.width(6.dp))
                            Text("EJECT / JUMP", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 14.sp)
                        }
                    }

                    // Visual tips footer
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DeepBlack.copy(alpha = 0.8f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(16.dp)
                            .border(1.dp, GrayBorder, RoundedCornerShape(8.dp))
                    ) {
                        Text(
                            text = "💡 STRATEGY TIP: Eject immediately to land inside POCHINKI for epic automatic weapons, or go stealthy near Yasnaya outskirts!",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            "PARACHUTE" -> {
                // Parachute steering control
                Box(modifier = Modifier.fillMaxSize()) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(Color(0xFF0F172A))
                        
                        // Circle terrain expand effect base on altitude
                        val scale = (1000f - parachuteAltitude) / 1000f
                        drawCircle(
                            color = Color(0xFF1E3A8A).copy(alpha = 0.2f),
                            radius = (150f + scale * 300f),
                            center = Offset(size.width * 0.5f, size.height * 0.5f)
                        )
                    }

                    // Parachute visual elements overlay
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Box(
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape)
                                    .background(Color(activeColorHex)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
                            }
                            Spacer(Modifier.height(8.dp))
                            Text("DESCENDING BY PARACHUTE", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                            Text("STEER JOYSTICK TO SELECT TARGET SECTOR", color = YellowAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Left touch Joystick block for parachute steering
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(24.dp)
                            .size(130.dp)
                            .background(Color.Black.copy(alpha = 0.4f), CircleShape)
                            .border(1.5.dp, Color.LightGray.copy(alpha = 0.5f), CircleShape)
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { isMoveActive = true },
                                    onDragEnd = {
                                        isMoveActive = false
                                        moveJoystickX = 0f
                                        moveJoystickY = 0f
                                    },
                                    onDragCancel = {
                                        isMoveActive = false
                                        moveJoystickX = 0f
                                        moveJoystickY = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        moveJoystickX = (moveJoystickX + dragAmount.x).coerceIn(-60f, 60f)
                                        moveJoystickY = (moveJoystickY + dragAmount.y).coerceIn(-60f, 60f)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(
                                    x = (moveJoystickX / 60f * 40f).dp,
                                    y = (moveJoystickY / 60f * 40f).dp
                                )
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(YellowAccent)
                                .border(2.dp, Color.Black, CircleShape)
                        )
                    }

                    // Dashboard stats right
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SlateBackground.copy(alpha = 0.85f)),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(24.dp)
                            .width(220.dp)
                            .border(1.dp, GrayBorder, RoundedCornerShape(10.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("ALTIMETER TELEMETRY", color = YellowAccent, fontSize = 10.sp, fontWeight = FontWeight.Black)
                            
                            LinearProgressIndicator(
                                progress = { parachuteAltitude / 1000f },
                                modifier = Modifier.fillMaxWidth().height(6.dp),
                                color = TacticalGreen,
                                trackColor = Color.DarkGray,
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("ALTITUDE:", color = Color.Gray, fontSize = 11.sp)
                                Text("${parachuteAltitude.toInt()}m", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("LANDING SITE:", color = Color.Gray, fontSize = 11.sp)
                                Text(parachuteRegion, color = YellowGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            "LANDED" -> {
                // Interactive Battleground screen container
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { offset ->
                                    // Clicking screen checks if looting an item or entering vehicle
                                    val logX = offset.x / size.width * arenaSize
                                    val logY = offset.y / size.height * arenaSize
                                    
                                    // Check vehicles enter
                                    val vehDx = logX - vehicleSpawnedX
                                    val vehDy = logY - vehicleSpawnedY
                                    val vehDist = sqrt(vehDx * vehDx + vehDy * vehDy)
                                    if (vehDist < 50f) {
                                        isDrivingVehicle = !isDrivingVehicle
                                        if (isDrivingVehicle) {
                                            activeRadioAnnouncement = "BOARDED TACTICAL VEHICLE! DISPATCH AT SPEEDS!"
                                            activeRadioDuration = 4
                                        } else {
                                            activeRadioAnnouncement = "LEFT VEHICLE COMPOUND."
                                            activeRadioDuration = 2
                                        }
                                    }

                                    // Check Loot collecting
                                    lootList.filter { !it.collected }.forEach { loot ->
                                        val lDx = logX - loot.x
                                        val lDy = logY - loot.y
                                        val lDist = sqrt(lDx * lDx + lDy * lDy)
                                        if (lDist < 45f) {
                                            loot.collected = true
                                            activeRadioAnnouncement = "COLLECTED LOOT: ${loot.type}"
                                            activeRadioDuration = 3
                                            damageTexts.add(DamageIndicator("+ LOOTED ${loot.type}", playerX, playerY - 35f, isHeal = true))

                                            when (loot.type) {
                                                "M416" -> {
                                                    inventoryItemM416 = true
                                                    selectedGun = InteractiveWeapon.M416
                                                    currentAmmo += 90
                                                }
                                                "AKM" -> {
                                                    inventoryItemAKM = true
                                                    selectedGun = InteractiveWeapon.AKM
                                                    currentAmmo += 75
                                                }
                                                "AWM" -> {
                                                    inventoryItemAWM = true
                                                    selectedGun = InteractiveWeapon.AWM
                                                    currentAmmo += 15
                                                }
                                                "HELMET3" -> inventoryHHelmet3 = true
                                                "GHILLIE" -> inventoryHGhillie = true
                                                "MEDKIT" -> healsMedkitCount++
                                                "DRINK" -> healsDrinkCount++
                                            }
                                        }
                                    }
                                }
                            )
                        }
                ) {
                    // 1. Rendering actual Battleground arena map via custom Canvas
                    val screenShakeDx = if (screenShakeAmount > 0f) Random.nextInt(-screenShakeAmount.toInt(), screenShakeAmount.toInt()) else 0
                    val screenShakeDy = if (screenShakeAmount > 0f) Random.nextInt(-screenShakeAmount.toInt(), screenShakeAmount.toInt()) else 0

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .offset(screenShakeDx.dp, screenShakeDy.dp)
                    ) {
                        val ratioX = size.width / arenaSize
                        val ratioY = size.height / arenaSize

                        // Draw Grassland grass turf
                        drawRect(Color(0xFF14532D))

                        // Draw asphalt road crossing Pochinki
                        drawRect(
                            color = Color(0xFF334155),
                            topLeft = Offset(0f, size.height * 0.42f),
                            size = Size(size.width, size.height * 0.16f)
                        )
                        drawLine(
                            color = Color.White,
                            start = Offset(0f, size.height * 0.5f),
                            end = Offset(size.width, size.height * 0.5f),
                            strokeWidth = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(30f, 20f), 0f)
                        )

                        // Draw compounds (barracks)
                        val buildings = listOf(
                            RectDetails(150f, 150f, 150f, 100f, "SCHOOL LABS"),
                            RectDetails(720f, 120f, 160f, 100f, "YASNAYA BLOCK"),
                            RectDetails(300f, 680f, 180f, 120f, "POCHINKI COMPOUND"),
                            RectDetails(700f, 700f, 140f, 140f, "MILITARY DEFENSE")
                        )
                        buildings.forEach { b ->
                            val drawX = b.x * ratioX
                            val drawY = b.y * ratioY
                            val drawW = b.w * ratioX
                            val drawH = b.h * ratioY
                            drawRect(
                                color = Color(0xFF451A03), // brick red barracks
                                topLeft = Offset(drawX, drawY),
                                size = Size(drawW, drawH)
                            )
                            drawRect(
                                color = Color(0xFFB45309),
                                topLeft = Offset(drawX + 4f, drawY + 4f),
                                size = Size(drawW - 8f, drawH - 8f),
                                style = Stroke(width = 2f)
                            )
                        }

                        // Render active vehicles on map
                        val vehSizeW = 42f * ratioX
                        val vehSizeH = 26f * ratioY
                        if (!isDrivingVehicle) {
                            // Draw static buggy shell on vehicle Spawn locations
                            val pColor = Color(activeColorHex)
                            rotate(degrees = 35f, pivot = Offset(vehicleSpawnedX * ratioX, vehicleSpawnedY * ratioY)) {
                                drawRoundRect(
                                    color = Color.Black,
                                    topLeft = Offset((vehicleSpawnedX - 21f) * ratioX, (vehicleSpawnedY - 13f) * ratioY),
                                    size = Size(vehSizeW, vehSizeH),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                                )
                                drawRoundRect(
                                    color = pColor,
                                    topLeft = Offset((vehicleSpawnedX - 17f) * ratioX, (vehicleSpawnedY - 10f) * ratioY),
                                    size = Size(vehSizeW - 8f, vehSizeH - 6f),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
                                )
                                // Draw wheels on static buggy
                                val wColor = Color(activeWheelType.colorHex)
                                drawCircle(wColor, radius = 4f * ratioX, center = Offset((vehicleSpawnedX - 12f) * ratioX, (vehicleSpawnedY - 13f) * ratioY))
                                drawCircle(wColor, radius = 4f * ratioX, center = Offset((vehicleSpawnedX + 12f) * ratioX, (vehicleSpawnedY - 13f) * ratioY))
                                drawCircle(wColor, radius = 4f * ratioX, center = Offset((vehicleSpawnedX - 12f) * ratioX, (vehicleSpawnedY + 13f) * ratioY))
                                drawCircle(wColor, radius = 4f * ratioX, center = Offset((vehicleSpawnedX + 12f) * ratioX, (vehicleSpawnedY + 13f) * ratioY))
                            }
                        }

                        // Draw loot crates on map
                        lootList.filter { !it.collected }.forEach { loot ->
                            val lX = loot.x * ratioX
                            val lY = loot.y * ratioY
                            val lColor = if (loot.isAirdrop) Color(0xFFEF4444) else Color(0xFFF59E0B) // Red airdrop or Golden crate
                            
                            // Pulse circle indicator
                            drawCircle(
                                color = lColor.copy(alpha = 0.35f),
                                radius = 10f * ratioX,
                                center = Offset(lX, lY)
                            )
                            drawRect(
                                color = lColor,
                                topLeft = Offset(lX - 6f, lY - 6f),
                                size = Size(12f, 12f)
                            )
                            if (loot.isAirdrop) {
                                // Draw typical dark blue tarpaulin canvas cover
                                drawRect(
                                    color = Color(0xFF1D4ED8),
                                    topLeft = Offset(lX - 6f, lY - 6f),
                                    size = Size(12f, 4f)
                                )
                                // Draw red smoking trace effect
                                drawCircle(lColor.copy(alpha = 0.6f), radius = 3f * ratioX, center = Offset(lX + Random.nextInt(-4, 4), lY - 10f))
                            }
                        }

                        // Draw bots on map
                        botsList.filter { it.alive }.forEach { bot ->
                            val botScX = bot.x * ratioX
                            val botScY = bot.y * ratioY
                            val botCol = if (bot.isAlert) Color.Red else Color(0xFFF43F5E)
                            
                            // Patrol indicator
                            drawCircle(botCol.copy(alpha = 0.15f), radius = 24f * ratioX, center = Offset(botScX, botScY))
                            
                            // Aim direction gun vector
                            rotate(degrees = Math.toDegrees(bot.angleRad.toDouble()).toFloat(), pivot = Offset(botScX, botScY)) {
                                drawLine(
                                    color = Color.Black,
                                    start = Offset(botScX, botScY),
                                    end = Offset(botScX + 18f, botScY),
                                    strokeWidth = 3f
                                )
                            }
                            
                            // Bot Body unit circle
                            drawCircle(
                                color = Color.Black,
                                radius = 11f * ratioX,
                                center = Offset(botScX, botScY)
                            )
                            drawCircle(
                                color = botCol,
                                radius = 8f * ratioX,
                                center = Offset(botScX, botScY)
                            )

                            // Display mini bot nametag & small HP bar
                            val textPaint = android.graphics.Paint().apply {
                                color = android.graphics.Color.WHITE
                                textSize = 8f * ratioX
                                isFakeBoldText = true
                                textAlign = android.graphics.Paint.Align.CENTER
                            }
                            drawContext.canvas.nativeCanvas.drawText(
                                bot.name.uppercase(),
                                botScX,
                                botScY - 18f,
                                textPaint
                            )
                            
                            // Draw HP mini bar
                            val barW = 20f * ratioX
                            val barH = 3f * ratioY
                            val hpRatio = bot.hp / bot.maxHp
                            drawRect(
                                color = Color.Gray,
                                topLeft = Offset(botScX - 10f * ratioX, botScY - 14f * ratioY),
                                size = Size(barW, barH)
                            )
                            drawRect(
                                color = Color.Green,
                                topLeft = Offset(botScX - 10f * ratioX, botScY - 14f * ratioY),
                                size = Size(barW * hpRatio, barH)
                            )
                        }

                        // Draw Player soldier circle on map
                        val pScX = playerX * ratioX
                        val pScY = playerY * ratioY
                        val playerPrimaryColor = Color(0xFFEF4444) // Fallback crimson

                        // If player is driving the active buggy
                        if (isDrivingVehicle) {
                            val vehCol = Color(activeColorHex)
                            rotate(degrees = Math.toDegrees(playerAngle.toDouble()).toFloat(), pivot = Offset(pScX, pScY)) {
                                // Chassis Draw
                                drawRoundRect(
                                    color = Color.Black,
                                    topLeft = Offset(pScX - 22f * ratioX, pScY - 13f * ratioY),
                                    size = Size(vehSizeW, vehSizeH),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f)
                                )
                                drawRoundRect(
                                    color = vehCol,
                                    topLeft = Offset(pScX - 18f * ratioX, pScY - 10f * ratioY),
                                    size = Size(vehSizeW - 8f, vehSizeH - 6f),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
                                )
                                // Highlight spoiler accent
                                drawRect(
                                    color = Color.White,
                                    topLeft = Offset(pScX - 15f * ratioX, pScY - 4f * ratioY),
                                    size = Size(6f, 8f)
                                )
                                // Draw moving customized tires
                                val tireColor = Color(activeWheelType.colorHex)
                                drawCircle(tireColor, radius = 5f * ratioX, center = Offset(pScX - 12f * ratioX, pScY - 13f * ratioY))
                                drawCircle(tireColor, radius = 5f * ratioX, center = Offset(pScX + 12f * ratioX, pScY - 13f * ratioY))
                                drawCircle(tireColor, radius = 5f * ratioX, center = Offset(pScX - 12f * ratioX, pScY + 13f * ratioY))
                                drawCircle(tireColor, radius = 5f * ratioX, center = Offset(pScX + 12f * ratioX, pScY + 13f * ratioY))
                            }
                        } else {
                            // Draw standard top down soldier
                            val activeBrush = if (inventoryHGhillie) Color(0xFF15803D) else Color(activeColorHex)
                            
                            // Aim guide vector line
                            rotate(degrees = Math.toDegrees(playerAngle.toDouble()).toFloat(), pivot = Offset(pScX, pScY)) {
                                drawLine(
                                    color = Color.White,
                                    start = Offset(pScX, pScY),
                                    end = Offset(pScX + (if (isScopeActive) 40f else 22f), pScY),
                                    strokeWidth = 3f
                                )
                                // Draw muzzle flash if shooting triggers
                                if (isFiringButtonPressed && selectedGun != null) {
                                    drawCircle(
                                        color = Color(0xFFFBBF24),
                                        radius = 6f,
                                        center = Offset(pScX + 22f, pScY)
                                    )
                                }
                            }
                            
                            // Body shell
                            drawCircle(
                                color = Color.White,
                                radius = 12f * ratioX,
                                center = Offset(pScX, pScY)
                            )
                            drawCircle(
                                color = activeBrush,
                                radius = 9f * ratioX,
                                center = Offset(pScX, pScY)
                            )
                            // Draw Helmet visual indicator
                            if (inventoryHHelmet3) {
                                drawCircle(
                                    color = Color(0xFF0F172A),
                                    radius = 5f * ratioX,
                                    center = Offset(pScX - 3f * ratioX, pScY)
                                )
                            }
                        }

                        // Drawing live bullet laser traces on map
                        bulletTraces.forEach { trace ->
                            val stX = trace.startX * ratioX
                            val stY = trace.startY * ratioY
                            val etX = trace.endX * ratioX
                            val etY = trace.endY * ratioY
                            
                            drawLine(
                                color = trace.color,
                                start = Offset(stX, stY),
                                end = Offset(stX + (etX - stX) * trace.progress, stY + (etY - stY) * trace.progress),
                                strokeWidth = 3f,
                                cap = StrokeCap.Round
                            )
                        }

                        // 2. Render Shrinking Zone Borders
                        val szX = safeZoneCenterX * ratioX
                        val szY = safeZoneCenterY * ratioY
                        val szRad = safeZoneRadius * ratioX
                        val bzRad = blueZoneRadius * ratioX

                        // Draw White Safe Circle
                        drawCircle(
                            color = Color.White,
                            radius = szRad,
                            center = Offset(szX, szY),
                            style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 5f), 0f))
                        )

                        // Draw Blue Electric Ring outer
                        drawCircle(
                            color = Color(0xFF22D3EE),
                            radius = bzRad,
                            center = Offset(szX, szY),
                            style = Stroke(width = 3f)
                        )
                    }

                    // --- 3. DynamicFloating Damage texts floating overlay ---
                    damageTexts.forEach { text ->
                        Box(
                            modifier = Modifier
                                .offset(
                                    x = (text.x / arenaSize * canvasSize.width / LocalDensity.current.density).dp,
                                    y = ((text.y - text.offsetUp) / arenaSize * canvasSize.height / LocalDensity.current.density).dp
                                )
                        ) {
                            Text(
                                text = text.text,
                                color = if (text.isHeal) TacticalGreen else Color.Yellow,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    shadow = Shadow(color = Color.Black, blurRadius = 3f)
                                )
                            )
                        }
                    }

                    // --- 4. Virtual Joysticks & Controls Overlay ---
                    // Left touch control coordinates Joystick
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 24.dp, bottom = 24.dp)
                            .size(130.dp)
                            .background(Color.Black.copy(alpha = 0.45f), CircleShape)
                            .border(1.5.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { isMoveActive = true },
                                    onDragEnd = {
                                        isMoveActive = false
                                        moveJoystickX = 0f
                                        moveJoystickY = 0f
                                    },
                                    onDragCancel = {
                                        isMoveActive = false
                                        moveJoystickX = 0f
                                        moveJoystickY = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        // Compute relative coordinates offsets
                                        moveJoystickX = (moveJoystickX + dragAmount.x).coerceIn(-65f, 65f)
                                        moveJoystickY = (moveJoystickY + dragAmount.y).coerceIn(-65f, 65f)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(
                                    x = (moveJoystickX / 65f * 40f).dp,
                                    y = (moveJoystickY / 65f * 40f).dp
                                )
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(YellowAccent)
                                .border(2.dp, Color.Black, CircleShape)
                        )
                    }

                    // Right Side Action Buttons Panel (FIRE, SCOPE, REPLENISH)
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 24.dp, bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        // Scope Zoom Toggle Button
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(if (isScopeActive) Color(0xFF0284C7) else Color.Black.copy(alpha = 0.6f))
                                .border(1.5.dp, Color.White, CircleShape)
                                .clickable { isScopeActive = !isScopeActive },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isScopeActive) "8x ON" else "AIM",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        // FIRING BUTTON HUD
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(CircleShape)
                                .background(if (isFiringButtonPressed) Color(0xFFEF4444) else YellowAccent)
                                .border(3.dp, Color.Black, CircleShape)
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onPress = {
                                            isFiringButtonPressed = true
                                            tryAwaitRelease()
                                            isFiringButtonPressed = false
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Icon(Icons.Default.Star, contentDescription = "Fire gun symbol icon", tint = Color.Black, modifier = Modifier.size(34.dp))
                                Text("FIRE (" + (if (selectedGun == null) "PAN" else currentAmmo) + ")", color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }

                    // Bottom Center Weapon & Heals Inventory docking Trays
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp)
                            .background(Color.Black.copy(alpha = 0.82f), RoundedCornerShape(12.dp))
                            .border(1.dp, GrayBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 1. Weapon swapping selectors
                        WeaponTrItem(
                            label = "M416",
                            hasW = inventoryItemM416,
                            active = selectedGun == InteractiveWeapon.M416,
                            onClick = {
                                if (inventoryItemM416) {
                                    selectedGun = InteractiveWeapon.M416
                                    currentAmmo = 90
                                }
                            }
                        )

                        WeaponTrItem(
                            label = "AKM",
                            hasW = inventoryItemAKM,
                            active = selectedGun == InteractiveWeapon.AKM,
                            onClick = {
                                if (inventoryItemAKM) {
                                    selectedGun = InteractiveWeapon.AKM
                                    currentAmmo = 75
                                }
                            }
                        )

                        WeaponTrItem(
                            label = "AWM",
                            hasW = inventoryItemAWM,
                            active = selectedGun == InteractiveWeapon.AWM,
                            onClick = {
                                if (inventoryItemAWM) {
                                    selectedGun = InteractiveWeapon.AWM
                                    currentAmmo = 10
                                }
                            }
                        )

                        WeaponTrItem(
                            label = "PAN",
                            hasW = true,
                            active = selectedGun == InteractiveWeapon.PAN || selectedGun == null,
                            onClick = {
                                selectedGun = InteractiveWeapon.PAN
                            }
                        )

                        Spacer(Modifier.width(4.dp))
                        Box(modifier = Modifier.width(1.dp).height(24.dp).background(Color.DarkGray))
                        Spacer(Modifier.width(4.dp))

                        // 2. Medkits & drinks healer quick HUD
                        HealerQuickHUD(
                            label = "FirstAid",
                            count = healsMedkitCount,
                            onClick = {
                                if (healsMedkitCount > 0 && !healInProgress && playerHp < 100f) {
                                    healsMedkitCount--
                                    healInProgress = true
                                    healTimerLeft = 3.0f
                                }
                            }
                        )

                        HealerQuickHUD(
                            label = "Drink",
                            count = healsDrinkCount,
                            onClick = {
                                if (healsDrinkCount > 0 && !healInProgress && playerHp < 100f) {
                                    healsDrinkCount--
                                    playerShield = (playerShield + 30f).coerceAtMost(100f)
                                    damageTexts.add(DamageIndicator("+30 BOOST!", playerX, playerY - 30f, isHeal = true))
                                }
                            }
                        )
                    }

                    // --- 5. Interactive Top Battle status and Mini-Map panels (Real PUBG Style HUD!) ---
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                            .statusBarsPadding(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        // Left HUD: Survivor ranks & kills counts
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.75f)),
                            border = BorderStroke(1.dp, GrayBorder),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Column {
                                    Text("ALIVE", color = Color.Gray, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                    Text("$survivalRemaining / 100", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                                }
                                Column {
                                    Text("KILLS", color = AccentRed, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                    Text("$scoreKills", color = TacticalGreen, fontSize = 14.sp, fontWeight = FontWeight.Black)
                                }
                                Column {
                                    Text("ZONE SYNC", color = Color(0xFF22D3EE), fontSize = 8.sp, fontWeight = FontWeight.Black)
                                    Text("${(blueZoneRadius).toInt()}m", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }

                        // Middle: Urdu Quick-Chat Broadcast radio triggers center
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.width(340.dp)
                        ) {
                            if (activeRadioAnnouncement.isNotBlank()) {
                                Surface(
                                    color = Color(0xFF0F172A).copy(alpha = 0.9f),
                                    border = BorderStroke(1.dp, YellowAccent),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = activeRadioAnnouncement.uppercase(),
                                        color = YellowAccent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        fontStyle = FontStyle.Italic,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            // Urdu Voice Comms Menu Row
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                VoiceOptionPill(label = "Enemy Ahead!") {
                                    activeRadioAnnouncement = "🔥 [RADIO] MOIZ: DUSHMAN SAMNE HAI! COVER DO!"
                                    activeRadioDuration = 4
                                }
                                VoiceOptionPill(label = "Need Medic") {
                                    activeRadioAnnouncement = "💊 [RADIO] MOIZ: JALDI AAO HEAL DO YAAR!"
                                    activeRadioDuration = 4
                                }
                                VoiceOptionPill(label = "Rush Pochinki") {
                                    activeRadioAnnouncement = "🚗 [RADIO] MOIZ: CHALO BHAI POCHINKI RUSH KAREIN!"
                                    activeRadioDuration = 4
                                }
                                VoiceOptionPill(label = "Winner Dinner") {
                                    activeRadioAnnouncement = "🏆 [RADIO] MOIZ: MEIN PRO HOON CHICKEN DINNER PAKKA!"
                                    activeRadioDuration = 4
                                }
                            }
                        }

                        // Right: Floating Boarding vehicle / enter door trigger and mini Map
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // ENTER VEHICLE BUTTON
                            val pX = playerX
                            val pY = playerY
                            val dx = pX - vehicleSpawnedX
                            val dy = pY - vehicleSpawnedY
                            val distToBuggy = sqrt(dx * dx + dy * dy)
                            if (distToBuggy < 55f) {
                                Button(
                                    onClick = { isDrivingVehicle = !isDrivingVehicle },
                                    colors = ButtonDefaults.buttonColors(containerColor = TacticalGreen),
                                    shape = CutCornerShape(6.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(12.dp), tint = Color.Black)
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isDrivingVehicle) "EXIT CAR" else "DRIVE BUGGY", color = Color.Black, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // High-fidelity active Minimap layout
                            Box(
                                modifier = Modifier
                                    .size(90.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = 0.85f))
                                    .border(1.5.dp, YellowAccent, RoundedCornerShape(8.dp))
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val mapScale = size.width / arenaSize
                                    
                                    // Grass zone
                                    drawRect(Color(0xFF166534))
                                    
                                    // Safe Zone Mini Dot
                                    drawCircle(
                                        color = Color.White,
                                        radius = safeZoneRadius * mapScale,
                                        center = Offset(safeZoneCenterX * mapScale, safeZoneCenterY * mapScale),
                                        style = Stroke(width = 1f)
                                    )
                                    
                                    // Player dot pointer
                                    drawCircle(
                                        color = Color(0xFF22D3EE),
                                        radius = 3f,
                                        center = Offset(playerX * mapScale, playerY * mapScale)
                                    )

                                    // Render active bots dots
                                    botsList.filter { it.alive }.forEach { bot ->
                                        drawCircle(
                                            color = Color.Red,
                                            radius = 2f,
                                            center = Offset(bot.x * mapScale, bot.y * mapScale)
                                        )
                                    }
                                }
                                Text(
                                    selectedMap,
                                    color = Color.White,
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.align(Alignment.BottomCenter).background(Color.Black.copy(alpha = 0.5f)).fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // HUD Player Health Bar overlay
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 95.dp)
                            .width(280.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Progress bar heals
                        if (healInProgress) {
                            Text("HEALING FIRST AID IN PROGRESS: ${String.format(Locale.US, "%.1f", healTimerLeft)}s", color = YellowAccent, fontSize = 9.sp, fontWeight = FontWeight.Black)
                            LinearProgressIndicator(
                                progress = { (3.0f - healTimerLeft) / 3.0f },
                                modifier = Modifier.fillMaxWidth().height(4.dp),
                                color = YellowAccent,
                                trackColor = Color.DarkGray
                            )
                        }

                        // Shield and HP double progress row
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // HP green bar
                            Column(modifier = Modifier.weight(1f)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("HEALTH BAR (HP)", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Black)
                                    Text("${playerHp.toInt()} HP", color = TacticalGreen, fontSize = 7.sp, fontWeight = FontWeight.Black)
                                }
                                Box(modifier = Modifier.fillMaxWidth().height(5.dp).background(Color.Black, RoundedCornerShape(2.dp))) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(playerHp / 100f)
                                            .fillMaxHeight()
                                            .background(TacticalGreen, RoundedCornerShape(2.dp))
                                    )
                                }
                            }

                            // Shield blue bar
                            Column(modifier = Modifier.weight(1f)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("BODY SHIELD / VEST", color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Black)
                                    Text("${playerShield.toInt()} AP", color = Color(0xFF38BDF8), fontSize = 7.sp, fontWeight = FontWeight.Black)
                                }
                                Box(modifier = Modifier.fillMaxWidth().height(5.dp).background(Color.Black, RoundedCornerShape(2.dp))) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(playerShield / 100f)
                                            .fillMaxHeight()
                                            .background(Color(0xFF38BDF8), RoundedCornerShape(2.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Map building helper class
data class RectDetails(val x: Float, val y: Float, val w: Float, val h: Float, val label: String)

@Composable
fun WeaponTrItem(
    label: String,
    hasW: Boolean,
    active: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = 54.dp, height = 34.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) YellowAccent.copy(alpha = 0.22f) else if (!hasW) Color.DarkGray.copy(alpha = 0.3f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (active) YellowAccent else if (!hasW) Color.DarkGray else Color.Gray,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(enabled = hasW, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) YellowAccent else if (!hasW) Color.DarkGray else Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
fun HealerQuickHUD(
    label: String,
    count: Int,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = 54.dp, height = 34.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (count > 0) Color(0xFF1E3A8A).copy(alpha = 0.3f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (count > 0) Color(0xFF38BDF8) else Color.DarkGray,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(enabled = count > 0, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(label, color = if (count > 0) Color.White else Color.Gray, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            Text("x$count", color = if (count > 0) Color(0xFF38BDF8) else Color.Gray, fontSize = 10.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun VoiceOptionPill(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.LightGray,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
