package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class TacticalLobbyViewModel : ViewModel() {

    // --- Room Preset Database Integration ---
    private var presetDao: PresetDao? = null
    private val _allPresets = MutableStateFlow<List<PresetEntity>>(emptyList())
    val allPresets: StateFlow<List<PresetEntity>> = _allPresets.asStateFlow()

    private val _preferredWeapon = MutableStateFlow("M416")
    val preferredWeapon: StateFlow<String> = _preferredWeapon.asStateFlow()

    fun initDatabase(context: Context) {
        if (presetDao != null) return
        val db = PresetDatabase.getDatabase(context)
        presetDao = db.presetDao()
        viewModelScope.launch(Dispatchers.IO) {
            db.presetDao().getAllPresets().collect { list ->
                _allPresets.value = list
            }
        }
    }

    fun savePreset(
        name: String,
        primaryWeapon: String,
        secondaryWeapon: String,
        vehicleModel: String,
        vehicleColorHex: Long,
        wheelType: String,
        engineTuningLevel: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            presetDao?.insertPreset(
                PresetEntity(
                    name = name,
                    primaryWeapon = primaryWeapon,
                    secondaryWeapon = secondaryWeapon,
                    vehicleModel = vehicleModel,
                    vehicleColorHex = vehicleColorHex,
                    wheelType = wheelType,
                    engineTuningLevel = engineTuningLevel,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    fun deletePreset(preset: PresetEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            presetDao?.deletePreset(preset)
        }
    }

    fun loadPreset(preset: PresetEntity) {
        _preferredWeapon.value = preset.primaryWeapon
        try {
            val vModel = VehicleModel.valueOf(preset.vehicleModel)
            setVehicleModel(vModel)
            setVehicleColor(vModel, preset.vehicleColorHex)
            setVehicleWheel(vModel, WheelType.valueOf(preset.wheelType))
            setVehicleEngineTuning(vModel, EngineTuningLevel.valueOf(preset.engineTuningLevel))
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun setPreferredWeapon(weapon: String) {
        _preferredWeapon.value = weapon
    }

    // --- Player Profile State ---
    private val _playerName = MutableStateFlow("Ghost_01")
    val playerName: StateFlow<String> = _playerName.asStateFlow()

    private val _playerPoints = MutableStateFlow(4260) // Ace/Conqueror league
    val playerPoints: StateFlow<Int> = _playerPoints.asStateFlow()

    private val _playerCoins = MutableStateFlow(1240)
    val playerCoins: StateFlow<Int> = _playerCoins.asStateFlow()

    private val _playerCrystals = MutableStateFlow(320)
    val playerCrystals: StateFlow<Int> = _playerCrystals.asStateFlow()

    private val _unlockedCharacters = MutableStateFlow<Set<String>>(setOf("moiz", "hamza"))
    val unlockedCharacters: StateFlow<Set<String>> = _unlockedCharacters.asStateFlow()

    fun buyCharacter(charId: String, cost: Int): Boolean {
        val currentCrystals = _playerCrystals.value
        if (currentCrystals >= cost && !_unlockedCharacters.value.contains(charId)) {
            _playerCrystals.value = currentCrystals - cost
            _unlockedCharacters.value = _unlockedCharacters.value + charId
            addCombatLog("[SHOP] UNLOCKED character ${charId.uppercase()} for $cost LEO COINS!", LogType.SUCCESS)
            return true
        }
        return false
    }

    private val _customAvatarUri = MutableStateFlow<Uri?>(null)
    val customAvatarUri: StateFlow<Uri?> = _customAvatarUri.asStateFlow()

    private val _selectedAvatarPreset = MutableStateFlow("moiz")
    val selectedAvatarPreset: StateFlow<String> = _selectedAvatarPreset.asStateFlow()

    private val _serverRegion = MutableStateFlow("ASIA SOUTH")
    val serverRegion: StateFlow<String> = _serverRegion.asStateFlow()

    private val _selectedMap = MutableStateFlow("LAHORE METROPOLIS")
    val selectedMap: StateFlow<String> = _selectedMap.asStateFlow()

    // --- Matchmaking State ---
    enum class MatchState { IDLE, SEARCHING, FOUND, CONNECTING, LOADING, IN_COMBAT, VICTORY, DEFEAT }
    
    private val _matchmakingState = MutableStateFlow(MatchState.IDLE)
    val matchmakingState: StateFlow<MatchState> = _matchmakingState.asStateFlow()

    private val _searchTimer = MutableStateFlow(0)
    val searchTimer: StateFlow<Int> = _searchTimer.asStateFlow()

    private val _ping = MutableStateFlow(24)
    val ping: StateFlow<Int> = _ping.asStateFlow()

    private val _matchedPlayers = MutableStateFlow<List<MatchPlayer>>(emptyList())
    val matchedPlayers: StateFlow<List<MatchPlayer>> = _matchedPlayers.asStateFlow()

    private val _combatLogs = MutableStateFlow<List<TacticalLog>>(emptyList())
    val combatLogs: StateFlow<List<TacticalLog>> = _combatLogs.asStateFlow()

    // --- Graphics Engine Simulation Configuration ---
    private val _selectedWeather = MutableStateFlow(WeatherPreset.SUNNY)
    val selectedWeather: StateFlow<WeatherPreset> = _selectedWeather.asStateFlow()

    private val _selectedPostFilter = MutableStateFlow(PostFilter.STANDARD)
    val selectedPostFilter: StateFlow<PostFilter> = _selectedPostFilter.asStateFlow()

    private val _shadowDirectionIndex = MutableStateFlow(135f) // Sun angle in degrees
    val shadowDirectionIndex: StateFlow<Float> = _shadowDirectionIndex.asStateFlow()

    private val _bloomIntensity = MutableStateFlow(40f)
    val bloomIntensity: StateFlow<Float> = _bloomIntensity.asStateFlow()

    private val _isDynamicShadowsEnabled = MutableStateFlow(true)
    val isDynamicShadowsEnabled: StateFlow<Boolean> = _isDynamicShadowsEnabled.asStateFlow()

    private val _textureResolutionScale = MutableStateFlow(100) // 100% -> 4K rendering
    val textureResolutionScale: StateFlow<Int> = _textureResolutionScale.asStateFlow()

    // --- Vehicle Physics Config ---
    private val _selectedVehicle = MutableStateFlow(VehicleModel.TACTICAL_BUGGY)
    val selectedVehicle: StateFlow<VehicleModel> = _selectedVehicle.asStateFlow()

    private val _customVehicleColors = MutableStateFlow(mapOf(
        VehicleModel.TACTICAL_BUGGY to 0xFFEAB308,
        VehicleModel.ARMORED_TRUCK to 0xFF475569,
        VehicleModel.TACTICAL_BIKE to 0xFF3B82F6
    ))
    val customVehicleColors: StateFlow<Map<VehicleModel, Long>> = _customVehicleColors.asStateFlow()

    private val _customVehicleWheels = MutableStateFlow(mapOf(
        VehicleModel.TACTICAL_BUGGY to WheelType.STANDARD,
        VehicleModel.ARMORED_TRUCK to WheelType.STANDARD,
        VehicleModel.TACTICAL_BIKE to WheelType.STANDARD
    ))
    val customVehicleWheels: StateFlow<Map<VehicleModel, WheelType>> = _customVehicleWheels.asStateFlow()

    private val _customVehicleEngineTuning = MutableStateFlow(mapOf(
        VehicleModel.TACTICAL_BUGGY to EngineTuningLevel.STOCK,
        VehicleModel.ARMORED_TRUCK to EngineTuningLevel.STOCK,
        VehicleModel.TACTICAL_BIKE to EngineTuningLevel.STOCK
    ))
    val customVehicleEngineTuning: StateFlow<Map<VehicleModel, EngineTuningLevel>> = _customVehicleEngineTuning.asStateFlow()

    private val _physicsFrictionMultiplier = MutableStateFlow(1.0f) // Grip tuning
    val physicsFrictionMultiplier: StateFlow<Float> = _physicsFrictionMultiplier.asStateFlow()

    private val _physicsPowerMultiplier = MutableStateFlow(1.0f) // Engine power
    val physicsPowerMultiplier: StateFlow<Float> = _physicsPowerMultiplier.asStateFlow()

    private val _showPhysicsVectorOverlay = MutableStateFlow(true)
    val showPhysicsVectorOverlay: StateFlow<Boolean> = _showPhysicsVectorOverlay.asStateFlow()

    // Simulated Graphics Metrics
    private val _currentFPS = MutableStateFlow(60)
    val currentFPS: StateFlow<Int> = _currentFPS.asStateFlow()

    private val _renderingPipelineLoad = MutableStateFlow(12.5f) // simulated load %
    val renderingPipelineLoad: StateFlow<Float> = _renderingPipelineLoad.asStateFlow()

    // Coroutine Job for Game Loops (matchmaking / rendering FPS tick)
    private var matchmakingJob: Job? = null
    private var shaderTimingJob: Job? = null

    init {
        startGraphicsEngineMetricsTicker()
    }

    private fun startGraphicsEngineMetricsTicker() {
        shaderTimingJob?.cancel()
        shaderTimingJob = viewModelScope.launch(Dispatchers.Default) {
            while (isActive) {
                delay(400)
                // Simulate standard game FPS drift (e.g. 58-61 fps) and pipeline loads
                val shadowComplexityFactor = if (_isDynamicShadowsEnabled.value) 2.5f else 0.5f
                val weatherLoad = _selectedWeather.value.particleCount / 60f
                val postProcessingLoad = when (_selectedPostFilter.value) {
                    PostFilter.STANDARD -> 1.0f
                    PostFilter.THERMAL -> 4.5f
                    PostFilter.NIGHT_VISION -> 3.2f
                    PostFilter.ABERRATION -> 5.0f
                }
                
                val calculatedLoad = (10f + shadowComplexityFactor + weatherLoad + postProcessingLoad) * (_textureResolutionScale.value / 100f)
                _renderingPipelineLoad.value = String.format(Locale.US, "%.1f", calculatedLoad).toFloat()

                val baseFps = if (calculatedLoad > 22f) 57 else 60
                _currentFPS.value = baseFps + Random.nextInt(-1, 2)
                
                // Jitter ping slightly based on regional latency
                val basePing = when (_serverRegion.value) {
                    "NORTH AMERICA" -> 160
                    "EUROPE" -> 120
                    "ASIA SOUTH" -> 22
                    "PAKISTAN SHIELD" -> 12
                    else -> 48
                }
                _ping.value = basePing + Random.nextInt(-2, 3)
            }
        }
    }

    // --- Actions ---

    fun setPlayerName(name: String) {
        if (name.isNotBlank()) {
            _playerName.value = name
        }
    }

    fun setCustomAvatar(uri: Uri?) {
        _customAvatarUri.value = uri
    }

    fun setAvatarPreset(preset: String) {
        _selectedAvatarPreset.value = preset
    }

    fun setServerRegion(region: String) {
        _serverRegion.value = region
    }

    fun setSelectedMap(map: String) {
        _selectedMap.value = map
    }

    fun setWeather(weather: WeatherPreset) {
        _selectedWeather.value = weather
    }

    fun setPostFilter(filter: PostFilter) {
        _selectedPostFilter.value = filter
    }

    fun setShadowDirection(angle: Float) {
        _shadowDirectionIndex.value = angle
    }

    fun setBloomIntensity(intensity: Float) {
        _bloomIntensity.value = intensity
    }

    fun setDynamicShadowsEnabled(enabled: Boolean) {
        _isDynamicShadowsEnabled.value = enabled
    }

    fun setTextureResolutionScale(scale: Int) {
        _textureResolutionScale.value = scale
    }

    fun setVehicleModel(vehicle: VehicleModel) {
        _selectedVehicle.value = vehicle
    }

    fun setVehicleColor(vehicle: VehicleModel, colorHex: Long) {
        val current = _customVehicleColors.value.toMutableMap()
        current[vehicle] = colorHex
        _customVehicleColors.value = current
    }

    fun setVehicleWheel(vehicle: VehicleModel, wheelType: WheelType) {
        val current = _customVehicleWheels.value.toMutableMap()
        current[vehicle] = wheelType
        _customVehicleWheels.value = current
    }

    fun setVehicleEngineTuning(vehicle: VehicleModel, level: EngineTuningLevel) {
        val current = _customVehicleEngineTuning.value.toMutableMap()
        current[vehicle] = level
        _customVehicleEngineTuning.value = current
    }

    fun setPhysicsFriction(value: Float) {
        _physicsFrictionMultiplier.value = value
    }

    fun setPhysicsPower(value: Float) {
        _physicsPowerMultiplier.value = value
    }

    fun setPhysicsVectorOverlay(show: Boolean) {
        _showPhysicsVectorOverlay.value = show
    }

    fun addCoins(coins: Int) {
        _playerCoins.value += coins
    }

    fun addCrystals(crystals: Int) {
        _playerCrystals.value += crystals
    }

    // --- Battle Matchmaking Engine Simulator ---

    fun cancelQueue() {
        matchmakingJob?.cancel()
        _matchmakingState.value = MatchState.IDLE
        _searchTimer.value = 0
        _combatLogs.value = emptyList()
    }

    fun startQueue() {
        matchmakingJob?.cancel()
        _matchmakingState.value = MatchState.SEARCHING
        _searchTimer.value = 0
        _combatLogs.value = listOf(
            TacticalLog(getCurrentTime(), "[SYSTEM] Initializing matchmaking engine node...", LogType.SYSTEM),
            TacticalLog(getCurrentTime(), "[SYSTEM] Matching filters: DUO-SQUAD / COMPETITIVE RANKED.", LogType.SYSTEM)
        )

        matchmakingJob = viewModelScope.launch(Dispatchers.Default) {
            // Step 1: Searching (0 to 4s)
            for (i in 1..4) {
                delay(1000)
                _searchTimer.value = i
                val logText = when (i) {
                    1 -> "[QUEUE] Searching ASIA-SOUTH relays for combatants with similar MMR (${_playerPoints.value})..."
                    2 -> "[QUEUE] 16/100 players matched. Latency check: ${_ping.value}ms. Ping optimal."
                    3 -> "[QUEUE] 64/100 players matched. Synchronous team balancing active."
                    else -> "[QUEUE] 98/100 players matched. Closing gateway. Registering lobby."
                }
                addCombatLog(logText, LogType.INFO)
            }

            // Step 2: Match Found! Setup teams
            _matchmakingState.value = MatchState.FOUND
            addCombatLog("[GATEWAY] MATCH FOUND! Deploying combat roster.", LogType.SUCCESS)
            
            val activeChar = CHARACTER_PRESETS.firstOrNull { it.id == _selectedAvatarPreset.value } ?: CHARACTER_PRESETS.first()
            val availableOpponents = CHARACTER_PRESETS.filter { it.id != activeChar.id }.shuffled()
            val opponentNames = availableOpponents.map { it.name }

            val mockPlayers = listOf(
                MatchPlayer(activeChar.name, activeChar.role, _ping.value, true, isLocal = true),
                MatchPlayer(opponentNames[0], "ACE SQUAD", _ping.value + 4, true),
                MatchPlayer(opponentNames[1], "CONQUEROR II", _ping.value + 11, true),
                MatchPlayer(opponentNames[2], "ELITE FORCE", _ping.value + 3, true)
            )
            _matchedPlayers.value = mockPlayers

            delay(2000)
            
            // Step 3: Connecting & Loading Environment
            _matchmakingState.value = MatchState.CONNECTING
            addCombatLog("[NETWORK] Handshaking secure tactical sub-channel. Allocating RAM buffers.", LogType.INFO)
            delay(1500)
            
            _matchmakingState.value = MatchState.LOADING
            addCombatLog("[ENGINE] Loading graphics layout. Map pre-caching: ${_selectedMap.value}.", LogType.SYSTEM)
            addCombatLog("[ENGINE] Compiling pre-computed light maps & anisotropic micro-terrain textures.", LogType.SYSTEM)
            delay(1800)

            // Step 4: Live Combat Simulation
            _matchmakingState.value = MatchState.IN_COMBAT
            addCombatLog("[COMBAT] MATCH STARTED! Transiting on military dropship at speed Mach 2.", LogType.MATCH)
            
            val charCleanName = activeChar.name.substringBefore(" (")
            val combatPhases = listOf(
                "[DROP] $charCleanName and squad drop-committed near hot-zone. Decelerating parachute rotors.",
                "[LOOT] Loot acquired! $charCleanName equipped high-grade ${activeChar.coreWeapon} (4K Textures loaded).",
                "[AURA] Passive trigger: ${activeChar.passiveSkill} is active - ${activeChar.skillDetail}",
                "[VEHICLE] Squad boarded ${_selectedVehicle.value.label} (Power factor: x${_physicsPowerMultiplier.value}) to rotate through Erangel compounds.",
                "[COMBAT] Visual contact made! Enemy tactical squad moving behind ridge. Engaging FLIR thermal vision.",
                "[CONFIRMED] $charCleanName eliminated opponent's vanguard squad, earning +200 Battle Points!",
                "[TACTICAL] Volumetric smoke cover deployed. Relocating buggy inside compressed play-zone circle boundary.",
                "[SUCCESS] Victory secured! $charCleanName executed supreme tactics to conquer the remaining hostile sector!"
            )

            for (phase in combatPhases) {
                delay(2200)
                val type = when {
                    phase.contains("CONFIRMED") || phase.contains("SUCCESS") -> LogType.SUCCESS
                    phase.contains("COMBAT") -> LogType.DANGER
                    else -> LogType.INFO
                }
                addCombatLog(phase, type)
            }

            // Step 5: Match Conclusion! Win or lose randomly (say 80% Win chance because Ghost is a pro launcher!)
            delay(2000)
            val isVictory = Random.nextFloat() <= 0.85f
            if (isVictory) {
                _matchmakingState.value = MatchState.VICTORY
                val pointGain = Random.nextInt(35, 55)
                val coinGain = Random.nextInt(120, 240)
                val lcGain = Random.nextInt(8, 18)
                _playerPoints.value += pointGain
                _playerCoins.value += coinGain
                _playerCrystals.value += lcGain
                addCombatLog("[VICTORY] WINNER WINNER CHICKEN DINNER! Ranked points gain: +$pointGain MMR.", LogType.SUCCESS)
                addCombatLog("[VICTORY] Acquired +$coinGain Standard Battle Points (BP).", LogType.SUCCESS)
                addCombatLog("[VICTORY] Acquired +$lcGain Premium LEO COINS (LC).", LogType.SUCCESS)
            } else {
                _matchmakingState.value = MatchState.DEFEAT
                val pointLoss = Random.nextInt(15, 30)
                _playerPoints.value = (playerPoints.value - pointLoss).coerceAtLeast(1000)
                addCombatLog("[DEFEAT] ELIMINATED in Top 5. Ranked points penalty: -$pointLoss MMR.", LogType.DANGER)
            }
        }
    }

    private fun addCombatLog(msg: String, type: LogType) {
        val current = _combatLogs.value.toMutableList()
        current.add(TacticalLog(getCurrentTime(), msg, type))
        _combatLogs.value = current
    }

    fun forceMatchResult(victory: Boolean) {
        matchmakingJob?.cancel()
        if (victory) {
            _matchmakingState.value = MatchState.VICTORY
            val pointGain = Random.nextInt(40, 60)
            val coinGain = Random.nextInt(150, 250)
            val lcGain = Random.nextInt(10, 20)
            _playerPoints.value += pointGain
            _playerCoins.value += coinGain
            _playerCrystals.value += lcGain
            addCombatLog("[VICTORY] WINNER WINNER CHICKEN DINNER! Ranked points gain: +$pointGain MMR.", LogType.SUCCESS)
            addCombatLog("[VICTORY] Acquired +$coinGain Standard Battle Points (BP).", LogType.SUCCESS)
            addCombatLog("[VICTORY] Acquired +$lcGain Premium LEO COINS (LC).", LogType.SUCCESS)
        } else {
            _matchmakingState.value = MatchState.DEFEAT
            val pointLoss = Random.nextInt(15, 30)
            _playerPoints.value = (playerPoints.value - pointLoss).coerceAtLeast(1000)
            addCombatLog("[DEFEAT] ELIMINATED! Ranked points penalty: -$pointLoss MMR.", LogType.DANGER)
        }
    }

    private fun getCurrentTime(): String {
        return SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
    }

    override fun onCleared() {
        super.onCleared()
        matchmakingJob?.cancel()
        shaderTimingJob?.cancel()
    }
}
