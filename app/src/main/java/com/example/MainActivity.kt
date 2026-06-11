package com.example

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import kotlinx.coroutines.delay
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.ui.*
import com.example.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppScreen()
            }
        }
    }
}

enum class NavigationTab {
    LOBBY,
    GEAR,
    VEHICLE,
    GRAPHICS
}

@Composable
fun MainAppScreen() {
    val viewModel: TacticalLobbyViewModel = viewModel()
    val context = LocalContext.current

    // Initialize Room Preset Database
    LaunchedEffect(Unit) {
        viewModel.initDatabase(context)
    }

    // PUBG Lobby Initial Loader (2-5 seconds)
    var isInitialLoading by remember { mutableStateOf(true) }
    var initialLoadingProgress by remember { mutableStateOf(0f) }
    var loadingStatusText by remember { mutableStateOf("INITIALIZING COMBAT ENCOUNTER MODULE...") }

    LaunchedEffect(Unit) {
        val steps = listOf(
            0.15f to "VERIFYING ONLINE BUNDLE SECURE SHIELD...",
            0.35f to "CONNECTING TO ASIA SOUTH SERVER RELAYS...",
            0.55f to "CRAWLING PERSISTENT DATABASE REPOSITORY LOADOUTS...",
            0.75f to "LOADING MILITARY CHARACTER OUTFIT ASSETS...",
            0.90f to "OPTIMIZING VULKAN Volumetric Shadows...",
            1.00f to "DEPLOYING USER PROFILE AT ACTIVE SECTOR..."
        )
        for (step in steps) {
            val target = step.first
            val text = step.second
            loadingStatusText = text
            while (initialLoadingProgress < target) {
                delay(30)
                initialLoadingProgress += 0.02f
            }
            delay(120)
        }
        initialLoadingProgress = 1.0f
        delay(400)
        isInitialLoading = false
    }

    val matchState by viewModel.matchmakingState.collectAsState()
    val searchTimer by viewModel.searchTimer.collectAsState()
    val ping by viewModel.ping.collectAsState()
    val matchedPlayers by viewModel.matchedPlayers.collectAsState()
    val combatLogs by viewModel.combatLogs.collectAsState()

    val playerName by viewModel.playerName.collectAsState()
    val playerPoints by viewModel.playerPoints.collectAsState()
    val playerCoins by viewModel.playerCoins.collectAsState()
    val playerCrystals by viewModel.playerCrystals.collectAsState()
    val customAvatarUri by viewModel.customAvatarUri.collectAsState()
    val selectedAvatarPreset by viewModel.selectedAvatarPreset.collectAsState()
    val serverRegion by viewModel.serverRegion.collectAsState()
    val selectedMap by viewModel.selectedMap.collectAsState()

    var currentTab by remember { mutableStateOf(NavigationTab.LOBBY) }

    if (isInitialLoading) {
        PubgInitialLoadingScreen(progress = initialLoadingProgress, statusText = loadingStatusText)
    } else {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(DeepBlack),
            bottomBar = {
                CustomBottomNavigation(
                    selectedTab = currentTab,
                    onTabSelected = { currentTab = it },
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(DeepBlack)
            ) {
                when (currentTab) {
                    NavigationTab.LOBBY -> {
                        LobbyScreen(
                            playerName = playerName,
                            playerPoints = playerPoints,
                            playerCoins = playerCoins,
                            playerCrystals = playerCrystals,
                            customAvatarUri = customAvatarUri,
                            selectedAvatarPreset = selectedAvatarPreset,
                            selectedMap = selectedMap,
                            onMapChange = { viewModel.setSelectedMap(it) },
                            onStartQueue = { viewModel.startQueue() }
                        )
                    }
                    NavigationTab.GEAR -> {
                        GearCustomizerScreen(
                            viewModel = viewModel,
                            playerName = playerName,
                            customAvatarUri = customAvatarUri,
                            selectedAvatarPreset = selectedAvatarPreset,
                            serverRegion = serverRegion,
                            onNameChange = { viewModel.setPlayerName(it) },
                            onPresetChange = { viewModel.setAvatarPreset(it) },
                            onRegionChange = { viewModel.setServerRegion(it) },
                            onAvatarSelect = { viewModel.setCustomAvatar(it) }
                        )
                    }
                    NavigationTab.VEHICLE -> {
                        PhysicsSandboxView(
                            viewModel = viewModel,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    NavigationTab.GRAPHICS -> {
                        GraphicsEngineView(
                            viewModel = viewModel,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Real-time Matchmaking overlay sequence matching lobby states
                if (matchState != TacticalLobbyViewModel.MatchState.IDLE) {
                    QueuingOverlay(
                        viewModel = viewModel,
                        matchState = matchState,
                        searchTimer = searchTimer,
                        ping = ping,
                        matchedPlayers = matchedPlayers,
                        combatLogs = combatLogs,
                        selectedMap = selectedMap,
                        onCancel = { viewModel.cancelQueue() }
                    )
                }
            }
        }
    }
}

@Composable
fun LobbyScreen(
    playerName: String,
    playerPoints: Int,
    playerCoins: Int,
    playerCrystals: Int,
    customAvatarUri: Uri?,
    selectedAvatarPreset: String,
    selectedMap: String,
    onMapChange: (String) -> Unit,
    onStartQueue: () -> Unit
) {
    val activeChar = CHARACTER_PRESETS.firstOrNull { it.id == selectedAvatarPreset } ?: CHARACTER_PRESETS.first()
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_lobby_bg),
            contentDescription = "Futuristic battlefield lobby background",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.5f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.95f)
                        )
                    )
                )
        )

        // HUD Header Area (Player, Coins)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .border(2.dp, Color(activeChar.primaryColorHex), CircleShape)
                        .background(Color.DarkGray)
                ) {
                    if (customAvatarUri != null) {
                        AsyncImage(
                            model = customAvatarUri,
                            contentDescription = "User customized picture portrait avatar preview",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_app_icon),
                            contentDescription = "Standard vector avatar fallback",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                Column {
                    Text(
                        text = playerName.uppercase(),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(Color(activeChar.primaryColorHex), RoundedCornerShape(2.dp))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                "PRO UNIT",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Text(
                            text = "${playerPoints} RP • ASIA",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Currency Wallet Values matching Tailwind Bold Look with PUBG equivalents (BP and LEO COINS)
            Row(
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                    .border(1.dp, GrayBorder, RoundedCornerShape(24.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(9.dp).background(YellowAccent, CircleShape))
                    Text(text = "$playerCoins BP", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(9.dp).background(Color(0xFFF97316), CircleShape)) // Premium LEO COINS orange color
                    Text(text = "$playerCrystals LEO COINS", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        // Showcases Character Center
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.72f),
            contentAlignment = Alignment.BottomCenter
        ) {
            CustomCharacterHologram(
                character = activeChar,
                customAvatarUri = customAvatarUri,
                modifier = Modifier.fillMaxSize()
            )

            // Dynamic Side HUD Overlay tags
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 16.dp, top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.End
            ) {
                DetailDossierTag(label = "COMPETITIVE STATUS", value = "RANKED SEASON")
                DetailDossierTag(label = "MAP REGISTERED", value = selectedMap)
                DetailDossierTag(label = "GAME ENGINE LOAD", value = "VULKAN RENDER")
            }

            // Start Actions Card Tray
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Match Map Selection list box
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .background(Color.Black.copy(alpha = 0.8f), RoundedCornerShape(16.dp))
                            .border(1.dp, GrayBorder, RoundedCornerShape(16.dp))
                            .clickable {
                                val nextMap = when (selectedMap) {
                                    "LAHORE METROPOLIS" -> "GULBERG URBAN FORCE"
                                    "GULBERG URBAN FORCE" -> "DHA MILITARY ENCLAVE"
                                    else -> "LAHORE METROPOLIS"
                                }
                                onMapChange(nextMap)
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(YellowAccent.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                .border(1.dp, YellowAccent, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = "Active deployed map marker icon",
                                tint = YellowAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Column {
                            Text("MAP DISPATCH", color = Color.Gray, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
                            Text(selectedMap, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)
                        }
                    }

                    Spacer(Modifier.width(12.dp))

                    // Heavy yellow action block START (Tactical CutCorner Shape!)
                    Button(
                        onClick = onStartQueue,
                        modifier = Modifier
                            .height(58.dp)
                            .testTag("submit_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = YellowAccent),
                        shape = CutCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 30.dp)
                    ) {
                        Text(
                            "START",
                            color = Color.Black,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            letterSpacing = (-0.5).sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DetailDossierTag(label: String, value: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, GrayBorder.copy(alpha = 0.4f)),
        modifier = Modifier.width(140.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(label, color = YellowAccent, fontSize = 8.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(2.dp))
            Text(value, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun GearCustomizerScreen(
    viewModel: TacticalLobbyViewModel,
    playerName: String,
    customAvatarUri: Uri?,
    selectedAvatarPreset: String,
    serverRegion: String,
    onNameChange: (String) -> Unit,
    onPresetChange: (String) -> Unit,
    onRegionChange: (String) -> Unit,
    onAvatarSelect: (Uri?) -> Unit
) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            onAvatarSelect(uri)
        }
    }

    val unlockedCharacters by viewModel.unlockedCharacters.collectAsState()
    val playerCrystals by viewModel.playerCrystals.collectAsState()
    var inspectedCharacterId by remember { mutableStateOf(selectedAvatarPreset) }
    var selectedResolution by remember { mutableStateOf("FHD") } // "HD", "FHD", "UHD"
    
    val characterPrices = remember {
        mapOf(
            "moiz" to 0,
            "hamza" to 0,
            "zain_suit" to 35,
            "huzaifa" to 50,
            "sherry" to 75,
            "shehbaz" to 100,
            "saad" to 60,
            "ahmad" to 80,
            "rhea" to 120,
            "sana" to 130,
            "farhan" to 90
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepBlack)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "SOLDIER GEAR CUSTOMIZATION",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                color = YellowAccent,
                letterSpacing = 1.sp
            )
            Text(
                text = "Configure custom gamertags, select server regions, and update character graphic portraits.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray
            )
        }

        // Dossier Setup Panel
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateBackground),
                border = BorderStroke(1.dp, GrayBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "MILITARY COMMAND IDENTIFICATION CODE",
                        color = YellowAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )

                    OutlinedTextField(
                        value = playerName,
                        onValueChange = onNameChange,
                        label = { Text("PLAYER GAMERTAG (IGN)", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = YellowAccent,
                            unfocusedBorderColor = GrayBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Region lists selections
                    Text("ACTIVE DISPATCH RELAY SERVER:", color = Color.LightGray, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    val regions = listOf("ASIA SOUTH", "PAKISTAN SHIELD", "EUROPE", "NORTH AMERICA")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        regions.forEach { region ->
                            val active = region == serverRegion
                            Box(
                                modifier = Modifier
                                    .background(if (active) YellowAccent else Color.Black, RoundedCornerShape(6.dp))
                                    .border(1.dp, if (active) YellowGlow else GrayBorder, RoundedCornerShape(6.dp))
                                    .clickable { onRegionChange(region) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = region,
                                    color = if (active) Color.Black else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
            }
        }

        // Custom image uploader panel
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateBackground),
                border = BorderStroke(1.dp, GrayBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "DOCK EXTERNAL PORTRAIT OR AVATAR PICTURE",
                        color = YellowAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, YellowAccent, RoundedCornerShape(8.dp))
                                .background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            if (customAvatarUri != null) {
                                AsyncImage(
                                    model = customAvatarUri,
                                    contentDescription = "Portrait selection preview",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(Icons.Default.Person, contentDescription = "Default avatar silhouette icon", tint = Color.Gray, modifier = Modifier.size(34.dp))
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { launcher.launch("image/*") },
                                colors = ButtonDefaults.buttonColors(containerColor = YellowAccent),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Launch selector icon", tint = Color.Black, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("CHOOSE FROM GALLERY", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            if (customAvatarUri != null) {
                                TextButton(
                                    onClick = { onAvatarSelect(null) },
                                    colors = ButtonDefaults.textButtonColors(contentColor = AccentRed)
                                ) {
                                    Text("REMOVE CUSTOM PICTURE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Text-based direct URL customizer
                    var directURLString by remember { mutableStateOf(customAvatarUri?.toString() ?: "") }
                    OutlinedTextField(
                        value = directURLString,
                        onValueChange = {
                            directURLString = it
                            onAvatarSelect(if (it.trim().isEmpty()) null else Uri.parse(it.trim()))
                        },
                        label = { Text("PASTE PORTRAIT IMAGE FILE PATH / URI / LINK", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = YellowAccent,
                            unfocusedBorderColor = GrayBorder
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Interactive character style selector
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SlateBackground),
                border = BorderStroke(1.dp, GrayBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "METAHUMAN COMMAND HUB",
                        color = YellowAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Inspect tactical special operatives inside a simulated premium flagship device. Choose between HD, FHD, and UHD graphics engine renders before unlocking.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )

                    val inspectedChar = CHARACTER_PRESETS.firstOrNull { it.id == inspectedCharacterId } ?: CHARACTER_PRESETS.first()
                    
                    // Flagship mobile simulation container
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Elegant bezel rounded outer framework
                        Box(
                            modifier = Modifier
                                .width(280.dp)
                                .height(480.dp)
                                .clip(RoundedCornerShape(36.dp))
                                .background(Color(0xFF0F172A))
                                .border(5.dp, Color(0xFF334155), RoundedCornerShape(36.dp))
                                .border(7.dp, Color(0xFF030712), RoundedCornerShape(36.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(36.dp))
                        ) {
                            // Virtual physical hardware rocker buttons for phone realism
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .offset(x = 6.dp, y = (-35).dp)
                                    .width(2.5.dp)
                                    .height(30.dp)
                                    .background(Color(0xFF475569))
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .offset(x = 6.dp, y = 15.dp)
                                    .width(2.5.dp)
                                    .height(50.dp)
                                    .background(Color(0xFF475569))
                            )

                            // Inner mobile screen viewport
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(30.dp))
                                    .background(Color.Black)
                            ) {
                                // Status bar
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text("5G LEO", color = Color.White.copy(alpha = 0.7f), fontSize = 6.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                        Box(modifier = Modifier.size(2.5.dp).background(Color(0xFF22C55E), CircleShape))
                                        Text("120 FPS", color = Color(0xFF22C55E), fontSize = 6.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                                    }

                                    // Phone Camera Pill Notch (Dynamic Island)
                                    Box(
                                        modifier = Modifier
                                            .width(55.dp)
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(0xFF020617))
                                    )

                                    // Handcrafted custom battery component in compose (avoids library dependency conflicts!)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text("UHD+" , color = Color.LightGray, fontSize = 6.sp, fontFamily = FontFamily.Monospace)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(10.dp)
                                                    .height(6.dp)
                                                    .border(0.5.dp, Color(0xFF22C55E), RoundedCornerShape(1.dp))
                                                    .padding(0.5.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxHeight()
                                                        .fillMaxWidth(0.85f)
                                                        .background(Color(0xFF22C55E))
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .width(1.dp)
                                                    .height(3.dp)
                                                    .background(Color(0xFF22C55E))
                                            )
                                        }
                                    }
                                }

                                // Interactive Viewport
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(Color(0xFF020617))
                                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
                                ) {
                                    // Custom character hologram rendering inside phone screen
                                    CustomCharacterHologram(
                                        character = inspectedChar,
                                        customAvatarUri = if (inspectedChar.id == selectedAvatarPreset) customAvatarUri else null,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    // Graphic Preview Overlays matching HD/FHD/UHD choice
                                    if (selectedResolution == "HD") {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val stepPixel = 8.dp.toPx()
                                            for (y in 0..size.height.toInt() step stepPixel.toInt()) {
                                                drawLine(
                                                    color = Color.White.copy(alpha = 0.05f),
                                                    start = androidx.compose.ui.geometry.Offset(0f, y.toFloat()),
                                                    end = androidx.compose.ui.geometry.Offset(size.width, y.toFloat()),
                                                    strokeWidth = 1f
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(10.dp)
                                                .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                                                .border(0.5.dp, Color.Gray, RoundedCornerShape(4.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text("STANDARD HD RESOLUTION", color = Color.Gray, fontSize = 6.sp, fontFamily = FontFamily.Monospace)
                                        }
                                    } else if (selectedResolution == "FHD") {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(10.dp)
                                                .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                                                .border(0.5.dp, Color(0xFF3B82F6), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text("FHD 1080p PREVIEW ACTIVE", color = Color(0xFF3B82F6), fontSize = 6.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                                        }
                                    } else if (selectedResolution == "UHD") {
                                        // Dynamic ultra-crisp golden filter
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .border(1.5.dp, Brush.verticalGradient(listOf(Color(0xFFFACC15), Color(0xFFF97316))), RoundedCornerShape(18.dp))
                                        )
                                        
                                        val infiniteTransition = rememberInfiniteTransition(label = "uhd")
                                        val filterAlpha by infiniteTransition.animateFloat(
                                            initialValue = 0.05f,
                                            targetValue = 0.16f,
                                            animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Reverse),
                                            label = "filterAlpha"
                                        )
                                        
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color(0xFFF97316).copy(alpha = filterAlpha))
                                        )

                                        // Scientific vector targeting grid marks on phone screen
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val m = 10.dp.toPx()
                                            val l = 15.dp.toPx()
                                            val s = 1.5f.dp.toPx()
                                            val gold = Color(0xFFFACC15)
                                            
                                            drawLine(gold, androidx.compose.ui.geometry.Offset(m, m), androidx.compose.ui.geometry.Offset(m + l, m), strokeWidth = s)
                                            drawLine(gold, androidx.compose.ui.geometry.Offset(m, m), androidx.compose.ui.geometry.Offset(m, m + l), strokeWidth = s)
                                            
                                            drawLine(gold, androidx.compose.ui.geometry.Offset(size.width - m, size.height - m), androidx.compose.ui.geometry.Offset(size.width - m - l, size.height - m), strokeWidth = s)
                                            drawLine(gold, androidx.compose.ui.geometry.Offset(size.width - m, size.height - m), androidx.compose.ui.geometry.Offset(size.width - m, size.height - m - l), strokeWidth = s)
                                        }

                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(10.dp)
                                                .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(4.dp))
                                                .border(0.5.dp, Color(0xFFFACC15), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text("UHD 4K TRACE-LINKED RENDER (MAX SHADERS)", color = Color(0xFFFACC15), fontSize = 6.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                        }
                                    }

                                    // Display padlock overlay inside the customized smartphone display if character is locked!
                                    val isUnlocked = unlockedCharacters.contains(inspectedChar.id)
                                    if (!isUnlocked) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.65f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .background(Color.Red.copy(alpha = 0.12f), CircleShape)
                                                        .border(1.dp, Color.Red, CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Lock,
                                                        contentDescription = "Portrait locked in profile",
                                                        tint = Color.Red,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Text(
                                                    text = "LOCKED COMMANDER",
                                                    color = Color.White,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Black,
                                                    letterSpacing = 0.5.sp,
                                                    fontFamily = FontFamily.Monospace
                                                )
                                                val cost = characterPrices[inspectedChar.id] ?: 0
                                                Text(
                                                    text = "UNLOCKED PRICE: $cost LC",
                                                    color = Color.LightGray,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = FontFamily.Monospace
                                                )
                                            }
                                        }
                                    }
                                }

                                // Interactive resolution bar within mobile frame
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp)
                                        .background(Color(0xFF1E293B), RoundedCornerShape(10.dp))
                                        .padding(3.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf("HD", "FHD", "UHD").forEach { res ->
                                        val isSelected = selectedResolution == res
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isSelected) Color(0xFF0F172A) else Color.Transparent)
                                                .border(1.dp, if (isSelected) Color(0xFFF97316) else Color.Transparent, RoundedCornerShape(6.dp))
                                                .clickable { selectedResolution = res }
                                                .padding(vertical = 5.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (res == "UHD") "🔥 UHD 4K" else res,
                                                color = if (isSelected) Color.White else Color.Gray,
                                                fontSize = 7.sp,
                                                fontWeight = FontWeight.Black,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                    }
                                }

                                // Hardware performance report bar at screen base
                                Spacer(modifier = Modifier.height(8.dp))
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 2.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    val logText = when (selectedResolution) {
                                        "HD" -> "HD RENDER: 720p Volumetric | GPU: 22% | Standard 30FPS"
                                        "FHD" -> "FHD RENDER: 1080p Multisample | GPU: 48% | Balanced 60FPS"
                                        else -> "UHD RENDER: 2160p Ray-Traced | GPU: 92% | Extreme 120FPS"
                                    }
                                    Text(
                                        text = logText,
                                        color = if (selectedResolution == "UHD") Color(0xFFFACC15) else Color.Gray,
                                        fontSize = 7.sp,
                                        fontFamily = FontFamily.Monospace,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                        }
                    }

                    // Selected Commander dossier card with animated progress sliders
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                        border = BorderStroke(1.dp, GrayBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = inspectedChar.name.uppercase(),
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Black
                                )
                                
                                val isUnlocked = unlockedCharacters.contains(inspectedChar.id)
                                Box(
                                    modifier = Modifier
                                        .background(if (isUnlocked) Color(0xFF16A34A).copy(alpha = 0.15f) else Color(0xFFDC2626).copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                        .border(0.5.dp, if (isUnlocked) Color(0xFF22C55E) else Color(0xFFEF4444), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = if (isUnlocked) "SUIT OWNING AUTHORIZED" else "CLASSIFIED - CONTRACT LOCKED",
                                        color = if (isUnlocked) Color(0xFF22C55E) else Color(0xFFEF4444),
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }

                            Text(
                                text = "ROLE: ${inspectedChar.role} • SIGNATURE WEAPON: ${inspectedChar.coreWeapon}",
                                color = Color(inspectedChar.primaryColorHex),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )

                            Text(
                                text = inspectedChar.description,
                                color = Color.LightGray,
                                fontSize = 11.sp
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "PASSIVE: ${inspectedChar.passiveSkill} - ${inspectedChar.skillDetail}",
                                        color = Color.Gray,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 9.sp
                                    )
                                }
                            }

                            Divider(color = Color.White.copy(alpha = 0.08f), thickness = 1.dp, modifier = Modifier.padding(vertical = 4.dp))

                            // Stats configuration bars per character
                            listOf(
                                "ROTATIONAL SPEED COEFF" to inspectedChar.speedStat,
                                "REINFORCED BALLISTIC ARMOR" to inspectedChar.armorStat,
                                "FIREARM TARGET PRECISION" to inspectedChar.precisionStat,
                                "TACTICAL FIELD LEADERSHIP" to inspectedChar.authorityStat
                            ).forEach { (statLabel, statVal) ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(statLabel, color = Color.Gray, fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                        Text("${(statVal * 100).toInt()}%", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black, fontFamily = FontFamily.Monospace)
                                    }
                                    
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(2.5.dp))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(statVal)
                                                .fillMaxHeight()
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(Color(inspectedChar.primaryColorHex), Color(inspectedChar.secondaryColorHex))
                                                    ),
                                                    RoundedCornerShape(2.5.dp)
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Equipping vs purchasing action button
                    val isOwned = unlockedCharacters.contains(inspectedChar.id)
                    val isCommitted = inspectedChar.id == selectedAvatarPreset
                    val costValue = characterPrices[inspectedChar.id] ?: 0

                    if (isOwned) {
                        if (isCommitted) {
                            Button(
                                onClick = {},
                                enabled = false,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF0F172A),
                                    disabledContainerColor = Color(0xFF0F172A).copy(alpha = 0.5f)
                                ),
                                border = BorderStroke(1.dp, Color(0xFF22C55E).copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = "Active", tint = Color(0xFF22C55E), modifier = Modifier.size(16.dp))
                                    Text("CURRENTLY DEPLOYED & COMMITTED", color = Color(0xFF22C55E), fontSize = 11.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        } else {
                            Button(
                                onClick = {
                                    onPresetChange(inspectedChar.id)
                                    Toast.makeText(context, "EQUIPPED NEW COMMANDER: ${inspectedChar.name.uppercase()}", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(inspectedChar.primaryColorHex)),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("EQUIP ${inspectedChar.name.uppercase()} AS MAIN COMMANDER", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    } else {
                        // Purchase button matching Leo Coins state
                        Button(
                            onClick = {
                                val success = viewModel.buyCharacter(inspectedChar.id, costValue)
                                if (success) {
                                    Toast.makeText(context, "CONGRATULATIONS! UNLOCKED ${inspectedChar.name.uppercase()}", Toast.LENGTH_LONG).show()
                                } else {
                                    Toast.makeText(context, "INSUFFICIENT FUNDS! DEPLOY TO MATCHES TO ACQUIRE MORE LEO COINS.", Toast.LENGTH_LONG).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF97316)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.ShoppingCart, contentDescription = "Buy Character", tint = Color.White, modifier = Modifier.size(16.dp))
                                Text("BUY SUIT FOR $costValue LEO COINS (LC) • YOUR WALLET: $playerCrystals LC", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "BROWSE COMMANDER ENLISTMENT LIST:",
                        color = Color.LightGray,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(top = 8.dp)
                    )

                    // Side-scrolling browser carousel
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        items(CHARACTER_PRESETS) { char ->
                            val isChosen = char.id == inspectedCharacterId
                            val charOwned = unlockedCharacters.contains(char.id)
                            val isEquippedOnMain = char.id == selectedAvatarPreset
                            val cost = characterPrices[char.id] ?: 0
                            val primeColor = Color(char.primaryColorHex)

                            Box(
                                modifier = Modifier
                                    .width(130.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isChosen) primeColor.copy(alpha = 0.12f) else Color.Black)
                                    .border(
                                        2.dp,
                                        if (isChosen) primeColor else if (isEquippedOnMain) Color(0xFFFACC15) else Color.Transparent,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { inspectedCharacterId = char.id }
                                    .padding(10.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(primeColor)
                                        )

                                        if (isEquippedOnMain) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Active",
                                                tint = Color(0xFF22C55E),
                                                modifier = Modifier.size(11.dp)
                                            )
                                        } else if (!charOwned) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = "Locked",
                                                tint = Color.Gray,
                                                modifier = Modifier.size(10.dp)
                                            )
                                        }
                                    }

                                    // Safely trim the parentheses for clean display inside card
                                    val displayName = if (char.name.contains(" (")) {
                                        char.name.substringBefore(" (")
                                    } else {
                                        char.name
                                    }

                                    Text(
                                        text = displayName.uppercase(),
                                        color = Color.White,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Text(
                                        text = char.role,
                                        color = Color.LightGray,
                                        fontSize = 8.sp,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Text(
                                        text = if (charOwned) "OWNED" else "$cost LC",
                                        color = if (charOwned) Color(0xFF22C55E) else Color(0xFFF97316),
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- Room Database Loadout presets panel ---
        item {
            var newPresetName by remember { mutableStateOf("") }
            var presetWeaponOption by remember { mutableStateOf("M416") }
            val savedPresets by viewModel.allPresets.collectAsState()
            
            val selectedVehicle by viewModel.selectedVehicle.collectAsState()
            val customVehicleColors by viewModel.customVehicleColors.collectAsState()
            val customVehicleWheels by viewModel.customVehicleWheels.collectAsState()
            val customVehicleEngineTuning by viewModel.customVehicleEngineTuning.collectAsState()

            Card(
                colors = CardDefaults.cardColors(containerColor = SlateBackground),
                border = BorderStroke(1.dp, YellowAccent.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "FAVORITE CONFIGURATION LOADOUTS (ROOM LOCAL DB)",
                        color = YellowAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )
                    
                    Text(
                        text = "Save your preferred military tactics, primary firearm choice, and specific tuned vehicle layouts as custom loading templates.",
                        color = Color.LightGray,
                        fontSize = 9.sp
                    )

                    // Form container
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .border(1.dp, GrayBorder, RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("1. NEW PRESET NAME", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = newPresetName,
                            onValueChange = { newPresetName = it },
                            placeholder = { Text("e.g. Desert Pochinki Rusher", color = Color.DarkGray, fontSize = 12.sp) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = YellowAccent,
                                unfocusedBorderColor = GrayBorder
                            ),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("2. SELECT PRIMARY WEAPON LOADOUT", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        val weapons = listOf("M416", "AKM", "AWM", "PAN")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            weapons.forEach { wep ->
                                val active = wep == presetWeaponOption
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(if (active) YellowAccent else Color.Black, RoundedCornerShape(6.dp))
                                        .border(1.dp, if (active) YellowGlow else GrayBorder, RoundedCornerShape(6.dp))
                                        .clickable { presetWeaponOption = wep }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = wep,
                                        color = if (active) Color.Black else Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Current vehicle values info text
                        val carColorHex = customVehicleColors[selectedVehicle] ?: 0xFFEAB308
                        val carWheels = customVehicleWheels[selectedVehicle] ?: WheelType.STANDARD
                        val carEngine = customVehicleEngineTuning[selectedVehicle] ?: EngineTuningLevel.STOCK
                        
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.DarkGray.copy(alpha = 0.2f), RoundedCornerShape(6.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = null,
                                tint = YellowAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Captured Vehicle Profile: ${selectedVehicle.label} [Color: #${java.lang.Long.toHexString(carColorHex).uppercase()}, Wheels: ${carWheels.label}, Engine: ${carEngine.label}]",
                                color = Color.LightGray,
                                fontSize = 8.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = {
                                if (newPresetName.isNotBlank()) {
                                    viewModel.savePreset(
                                        name = newPresetName,
                                        primaryWeapon = presetWeaponOption,
                                        secondaryWeapon = "Pistol-9R",
                                        vehicleModel = selectedVehicle.name,
                                        vehicleColorHex = carColorHex,
                                        wheelType = carWheels.name,
                                        engineTuningLevel = carEngine.name
                                    )
                                    newPresetName = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = YellowAccent),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.fillMaxWidth(),
                            enabled = newPresetName.isNotBlank()
                        ) {
                            Text("SAVE CURRENT CUSTOM PRESET", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Saved items list
                    if (savedPresets.isNotEmpty()) {
                        Text(
                            text = "SAVED PRESETS LOADOUTS SQUAD (${savedPresets.size})",
                            color = Color.LightGray,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )

                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            savedPresets.forEach { item ->
                                val itemColor = when (item.primaryWeapon) {
                                    "AWM" -> Color(0xFFEAB308)
                                    "AKM" -> Color(0xFFF97316)
                                    "M416" -> Color(0xFF22D3EE)
                                    else -> Color.LightGray
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                        .border(1.dp, itemColor.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.name.uppercase(),
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .background(itemColor, RoundedCornerShape(2.dp))
                                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                            ) {
                                                Text(item.primaryWeapon, color = Color.Black, fontSize = 7.sp, fontWeight = FontWeight.Black)
                                            }
                                            Text(
                                                text = "${item.vehicleModel.replace("TACTICAL_", "")} | Engine: ${item.engineTuningLevel}",
                                                color = Color.Gray,
                                                fontSize = 9.sp
                                            )
                                        }
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val isEquipped = viewModel.preferredWeapon.collectAsState().value == item.primaryWeapon &&
                                                viewModel.selectedVehicle.collectAsState().value.name == item.vehicleModel
                                        
                                        Button(
                                            onClick = { viewModel.loadPreset(item) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isEquipped) TacticalGreen else Color.DarkGray
                                            ),
                                            shape = RoundedCornerShape(4.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(28.dp)
                                        ) {
                                            Text(
                                                text = if (isEquipped) "EQUIPPED" else "EQUIP",
                                                color = Color.White,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                        }

                                        IconButton(
                                            onClick = { viewModel.deletePreset(item) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete preset loadout",
                                                tint = AccentRed,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "NO SAVED BATTLEGROUND LOADOUT PRESETS CONFIGURED.",
                            color = Color.DarkGray,
                            fontSize = 9.sp,
                            fontStyle = FontStyle.Italic,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QueuingOverlay(
    viewModel: TacticalLobbyViewModel,
    matchState: TacticalLobbyViewModel.MatchState,
    searchTimer: Int,
    ping: Int,
    matchedPlayers: List<MatchPlayer>,
    combatLogs: List<TacticalLog>,
    selectedMap: String,
    onCancel: () -> Unit
) {
    var activeCombatMode by remember(matchState) { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.96f))
            .clickable(enabled = false) {}, // Anti touches leaking out
        contentAlignment = Alignment.Center
    ) {
        when (matchState) {
            TacticalLobbyViewModel.MatchState.SEARCHING -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text(
                        "COMPETITIVE MATCHMAKING SEARCH QUEUE",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp
                    )

                    Box(contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            color = YellowAccent,
                            strokeWidth = 5.dp,
                            modifier = Modifier.size(80.dp)
                        )
                        Text(
                            text = "${searchTimer}s",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Text(
                        "DISPATCH CONNECTION DELAY: ${ping}ms • SUPERB",
                        color = TacticalGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Finding balanced lobby competitors matching your MMR...",
                        color = Color.LightGray,
                        fontSize = 13.sp,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(10.dp))

                    Button(
                        onClick = onCancel,
                        modifier = Modifier.height(44.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentRed),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text("CANCEL QUEUE", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            TacticalLobbyViewModel.MatchState.FOUND, TacticalLobbyViewModel.MatchState.CONNECTING, TacticalLobbyViewModel.MatchState.LOADING -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Check Success badge icon",
                        tint = YellowAccent,
                        modifier = Modifier.size(72.dp)
                    )

                    Text(
                        "TACTICAL BATTLEFIELD STAGED",
                        color = YellowAccent,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "READY TO INFILTRATE: $selectedMap",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "ALLOCATING ENGINE SHADER BUFFERS & VECTOR MESH LANDSCAPES...",
                        color = Color.Gray,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center
                    )
                }
            }

            TacticalLobbyViewModel.MatchState.IN_COMBAT -> {
                if (activeCombatMode == null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "FORCE ENCOUNTER INTERCEPTED",
                            color = YellowAccent,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            fontStyle = FontStyle.Italic,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "CHOOSE YOUR MILITARY ENGAGEMENT OPERATION MODE:",
                            color = Color.LightGray,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(0.95f),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = SlateBackground),
                                border = BorderStroke(2.dp, YellowAccent),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { activeCombatMode = "INTERACTIVE" }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = YellowAccent, modifier = Modifier.size(36.dp))
                                    Text("PLAY INTERACTIVE BATTLE", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                                    Text(
                                        "Jump from dropship, steer parachute, loot guns (M416, AKM, AWM/Scope), drive your customized buggy, trigger Urdu radio voice codes, and defeat hostile bots!",
                                        color = Color.LightGray,
                                        fontSize = 10.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Card(
                                colors = CardDefaults.cardColors(containerColor = SlateBackground.copy(alpha = 0.5f)),
                                border = BorderStroke(1.dp, GrayBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { activeCombatMode = "AUTOPLAY" }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.Info, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(36.dp))
                                    Text("VIEW SIMULATION STREAM", color = Color.Gray, fontSize = 14.sp, fontWeight = FontWeight.Black)
                                    Text(
                                        "Sit back and watch the AI battle telemetry simulator feed logs progress. Displays automated kills output and triggers default ranked completion rewards.",
                                        color = Color.Gray,
                                        fontSize = 10.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                } else if (activeCombatMode == "INTERACTIVE") {
                    val selectedVehicle by viewModel.selectedVehicle.collectAsState()
                    val customVehicleColors by viewModel.customVehicleColors.collectAsState()
                    val customVehicleWheels by viewModel.customVehicleWheels.collectAsState()
                    val customVehicleEngineTuning by viewModel.customVehicleEngineTuning.collectAsState()

                    val activeColorHex = customVehicleColors[selectedVehicle] ?: 0xFFEAB308
                    val activeWheelType = customVehicleWheels[selectedVehicle] ?: WheelType.STANDARD
                    val activeEngineLevel = customVehicleEngineTuning[selectedVehicle] ?: EngineTuningLevel.STOCK

                    BattlegroundGame(
                        viewModel = viewModel,
                        selectedVehicle = selectedVehicle,
                        activeColorHex = activeColorHex,
                        activeWheelType = activeWheelType,
                        activeEngineLevel = activeEngineLevel,
                        selectedMap = selectedMap,
                        onMatchFinish = { isVictory ->
                            viewModel.forceMatchResult(isVictory)
                        }
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().statusBarsPadding(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("BATTLEFIELD ENCOUNTER SEQUENCE (AUTOPLAY)", color = YellowAccent, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                Text("DEPLOYED ON: $selectedMap", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }

                            Surface(
                                color = SmokeSurface.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    "COMPETITION ACTIVE",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    color = YellowAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }

                        Text("LIVE FORCE REPORT FEEDS:", color = Color.Gray, fontSize = 11.sp, fontWeight = FontWeight.Black)

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .border(1.dp, GrayBorder, RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.5f))
                                .padding(12.dp)
                        ) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(combatLogs) { log ->
                                    val color = when (log.type) {
                                        LogType.SUCCESS -> TacticalGreen
                                        LogType.DANGER -> AccentRed
                                        LogType.SYSTEM -> Color(0xFF38BDF8)
                                        else -> Color.White
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("[${log.time}]", color = Color.Gray, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                                        Text(log.message, color = color, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            TacticalLobbyViewModel.MatchState.VICTORY, TacticalLobbyViewModel.MatchState.DEFEAT -> {
                val isWin = matchState == TacticalLobbyViewModel.MatchState.VICTORY
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = if (isWin) "WINNER WINNER CHICKEN DINNER!" else "COMBAT ENCOUNTER OVER",
                        color = YellowAccent,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        textAlign = TextAlign.Center,
                        letterSpacing = (-0.5).sp
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = if (isWin) "SPECTACULAR PERFORMANCE INDEED!" else "Better luck on the next tactical drop soldier.",
                        color = Color.White,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(24.dp))

                    Card(
                        colors = CardDefaults.cardColors(containerColor = SlateBackground),
                        border = BorderStroke(1.dp, GrayBorder),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("BATTLEFIELD EARNING STATISTICS", color = YellowAccent, fontSize = 11.sp, fontWeight = FontWeight.Black)

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("MAP COMPLETED", color = Color.Gray, fontSize = 12.sp)
                                Text(selectedMap, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("RATING ACCUMULATED", color = Color.Gray, fontSize = 12.sp)
                                Text(if (isWin) "+48 RP MMR" else "-18 RP MMR", color = if (isWin) TacticalGreen else AccentRed, fontSize = 12.sp, fontWeight = FontWeight.Black)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("ACQUIRED SPECIAL BP COINS", color = Color.Gray, fontSize = 12.sp)
                                Text(if (isWin) "+180 Coins" else "+40 Coins", color = YellowGlow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(Modifier.height(30.dp))

                    Button(
                        onClick = onCancel,
                        colors = ButtonDefaults.buttonColors(containerColor = YellowAccent),
                        shape = CutCornerShape(8.dp),
                        modifier = Modifier.width(200.dp)
                    ) {
                        Text("RETURN TO LOBBY", color = Color.Black, fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }
                }
            }
            else -> {}
        }
    }
}

@Composable
fun CustomBottomNavigation(
    selectedTab: NavigationTab,
    onTabSelected: (NavigationTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black)
            .drawBehind {
                drawLine(
                    color = GrayBorder,
                    start = androidx.compose.ui.geometry.Offset(0f, 0f),
                    end = androidx.compose.ui.geometry.Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BottomNavItem(
            label = "Lobby",
            icon = Icons.Default.Home,
            active = selectedTab == NavigationTab.LOBBY,
            onClick = { onTabSelected(NavigationTab.LOBBY) }
        )

        BottomNavItem(
            label = "Gear",
            icon = Icons.Default.Edit,
            active = selectedTab == NavigationTab.GEAR,
            onClick = { onTabSelected(NavigationTab.GEAR) }
        )

        BottomNavItem(
            label = "Vehicle",
            icon = Icons.Default.Settings,
            active = selectedTab == NavigationTab.VEHICLE,
            onClick = { onTabSelected(NavigationTab.VEHICLE) }
        )

        BottomNavItem(
            label = "Graphics",
            icon = Icons.Default.Star,
            active = selectedTab == NavigationTab.GRAPHICS,
            onClick = { onTabSelected(NavigationTab.GRAPHICS) }
        )
    }
}

@Composable
fun BottomNavItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val color = if (active) YellowAccent else Color.Gray
        Box(
            modifier = Modifier
                .background(
                    if (active) YellowAccent.copy(alpha = 0.12f) else Color.Transparent,
                    CutCornerShape(4.dp)
                )
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "$label Tab selection indicator icon",
                tint = color,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = label.uppercase(),
            color = color,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
fun CustomCharacterHologram(
    character: TacticalCharacter,
    customAvatarUri: Uri?,
    modifier: Modifier = Modifier
) {
    val primColor = Color(character.primaryColorHex)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .fillMaxHeight(0.95f)
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            primColor.copy(alpha = 0.22f),
                            Color.Black.copy(alpha = 0.88f)
                        )
                    )
                )
                .border(2.dp, primColor, RoundedCornerShape(20.dp))
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = character.characterGroup.uppercase(),
                        color = Color.LightGray,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                    
                    Box(
                        modifier = Modifier
                            .background(primColor, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = character.role,
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .border(1.dp, primColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (customAvatarUri != null) {
                        AsyncImage(
                            model = customAvatarUri,
                            contentDescription = "Custom picture for ${character.name}",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val linesCount = 8
                            for (i in 0..linesCount) {
                                val y = size.height * (i.toFloat() / linesCount)
                                drawLine(
                                    color = primColor.copy(alpha = 0.15f),
                                    start = androidx.compose.ui.geometry.Offset(0f, y),
                                    end = androidx.compose.ui.geometry.Offset(size.width, y),
                                    strokeWidth = 1.2f
                                )
                            }
                        }

                        Image(
                            painter = painterResource(id = R.drawable.img_custom_character),
                            contentDescription = "Character visual render model",
                            modifier = Modifier
                                .fillMaxHeight(0.85f)
                                .align(Alignment.BottomCenter)
                                .graphicsLayer(alpha = 0.9f),
                            contentScale = ContentScale.Fit,
                            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(
                                primColor.copy(alpha = 0.35f),
                                blendMode = androidx.compose.ui.graphics.BlendMode.ColorBurn
                            )
                        )

                        val infiniteTransition = rememberInfiniteTransition(label = "scanner")
                        val scannerY by infiniteTransition.animateFloat(
                            initialValue = 0f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(2800, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "scannerY"
                        )
                        
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val y = size.height * scannerY
                            drawLine(
                                color = primColor,
                                start = androidx.compose.ui.geometry.Offset(0f, y),
                                end = androidx.compose.ui.geometry.Offset(size.width, y),
                                strokeWidth = 2.5f,
                                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.95f))
                                    )
                                )
                                .padding(12.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = character.name.substringBefore(" (").uppercase(),
                                    color = primColor,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black,
                                    fontStyle = FontStyle.Italic,
                                    letterSpacing = (-0.5).sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(1.dp))
                                Text(
                                    text = character.title.uppercase(),
                                    color = Color.White.copy(alpha = 0.9f),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.5.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = character.description,
                                    color = Color.Gray,
                                    fontSize = 9.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "TACTICAL PERFORMANCE MATRIX",
                        color = Color.Gray,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )

                    TacticalStatBar(label = "SPEED CLASS", value = character.speedStat, color = primColor)
                    TacticalStatBar(label = "KINETIC ARMOR", value = character.armorStat, color = primColor)
                    TacticalStatBar(label = "PRECISION RATIO", value = character.precisionStat, color = primColor)
                    TacticalStatBar(label = "COMMAND POWER", value = character.authorityStat, color = primColor)
                }

                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                        .border(1.dp, primColor.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(primColor.copy(alpha = 0.15f), CircleShape)
                            .border(1.dp, primColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Active special passive aura symbol",
                            tint = primColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "${character.passiveSkill.uppercase()} (PASSIVE)",
                            color = primColor,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = character.skillDetail,
                            color = Color.LightGray,
                            fontSize = 8.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TacticalStatBar(label: String, value: Float, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(90.dp)
        )

        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(3.dp)
                    .background(Color.Gray.copy(alpha = 0.25f), RoundedCornerShape(2.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(value)
                        .fillMaxHeight()
                        .background(color, RoundedCornerShape(2.dp))
                )
            }
            Text(
                text = "${(value * 100).toInt()}%",
                color = color,
                fontSize = 8.sp,
                fontWeight = FontWeight.Black,
                modifier = Modifier.width(28.dp),
                textAlign = TextAlign.End
            )
        }
    }
}

@Composable
fun PubgInitialLoadingScreen(progress: Float, statusText: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_lobby_bg),
            contentDescription = "PUBG Loading Background",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.4f),
                            Color.Black.copy(alpha = 0.95f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .align(Alignment.BottomCenter)
                .padding(bottom = 60.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "FRONTLINE TACTICAL BATTLEGROUNDS",
                color = YellowAccent,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                fontStyle = FontStyle.Italic,
                letterSpacing = 1.5.sp,
                textAlign = TextAlign.Center
            )

            Text(
                text = "IMMERSIVE COMBAT SIMULATION • MOBILIZED FOR PROS",
                color = Color.LightGray,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = statusText.uppercase(),
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .background(Color.Gray.copy(alpha = 0.3f), RoundedCornerShape(3.dp))
                    .border(0.5.dp, Color.Gray.copy(alpha = 0.5f), RoundedCornerShape(3.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(YellowGlow, YellowAccent)
                            ),
                            RoundedCornerShape(3.dp)
                        )
                )
            }

            Text(
                text = "${(progress * 100).toInt()}% READY",
                color = YellowAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}
