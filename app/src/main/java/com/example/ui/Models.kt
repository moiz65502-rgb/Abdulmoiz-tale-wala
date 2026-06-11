package com.example.ui

import android.net.Uri

enum class RankTier(val label: String, val pointsNeeded: Int, val colorHex: Long) {
    BRONZE("BRONZE V", 1000, 0xFFCD7F32),
    SILVER("SILVER III", 1500, 0xFFC0C0C0),
    GOLD("GOLD I", 2000, 0xFFFFD700),
    PLATINUM("PLATINUM IV", 2500, 0xFFE5E4E2),
    DIAMOND("DIAMOND II", 3200, 0xFFB9F2FF),
    CROWN("CROWN I", 3800, 0xFFFF7F50),
    ACE("ACE MASTER", 4200, 0xFFFF3333),
    CONQUEROR("CONQUEROR", 5000, 0xFFFFE700)
}

enum class VehicleModel(
    val label: String,
    val mass: Float, // kg
    val maxSpeed: Float, // px/s
    val accelerationForce: Float,
    val handlingTurnSpeed: Float,
    val colorHex: Long,
    val description: String
) {
    TACTICAL_BUGGY("Desert Buggy", 600f, 400f, 15f, 0.08f, 0xFFEAB308, "Lightweight, highly maneuverable buggy built for off-road speeds and quick drifts."),
    ARMORED_TRUCK("Armored SUV", 2400f, 250f, 8f, 0.04f, 0xFF475569, "Heavy military transport with thick armor plating. Low speed, but extreme traction and crash resilience."),
    TACTICAL_BIKE("Superbike Mk-9", 200f, 550f, 25f, 0.12f, 0xFF3B82F6, "Supersonic scout motorcycle. Exceptional speed and turning, but prone to high-speed drifting instability.")
}

enum class WeatherPreset(val label: String, val ambientColor: Long, val particleCount: Int) {
    SUNNY("Clear Sky (Sunny)", 0x1AEAB308, 0),
    RAINY("Neon Rainstorm", 0x333B82F6, 120),
    FOGGY("Desert Dust Storm", 0x4DFACC15, 60),
    STORMY("Midnight Apocalypse", 0x66EF4444, 180)
}

enum class PostFilter(val label: String, val description: String) {
    STANDARD("Direct Engine Feed", "Bilinear filtered raw 4K volumetric rendering with dynamic shadow mapping."),
    THERMAL("FLIR Thermal Vision", "High-contrast thermal heat signature tracking (Red = Hot, Blue = Cold)."),
    NIGHT_VISION("Green Phosphor NVG", "Gen-III tactical night-vision amplification with tube distortion and scanline bloom."),
    ABERRATION("Cybernetic Glitch", "High-frequency chroma shift with digital scanlines and holographic vector grid overlays.")
}

data class MatchPlayer(
    val name: String,
    val rank: String,
    val ping: Int,
    val ready: Boolean,
    val avatarRes: Int? = null,
    val isLocal: Boolean = false
)

data class TacticalLog(
    val time: String,
    val message: String,
    val type: LogType = LogType.INFO
)

enum class LogType {
    INFO, SUCCESS, DANGER, SYSTEM, MATCH
}

data class TacticalCharacter(
    val id: String,
    val name: String,
    val title: String,
    val role: String,
    val description: String,
    val coreWeapon: String,
    val passiveSkill: String,
    val skillDetail: String,
    val primaryColorHex: Long,
    val secondaryColorHex: Long,
    val speedStat: Float,
    val armorStat: Float,
    val precisionStat: Float,
    val authorityStat: Float,
    val characterGroup: String,
    val customImageDescription: String
)

val CHARACTER_PRESETS = listOf(
    TacticalCharacter(
        id = "moiz",
        name = "Moiz (Crimson Baron)",
        title = "Elite Commander",
        role = "TACTICAL LEADER",
        description = "Striking dapper poise in a precisely tailored custom crimson suit. Known for coordinate command control under pressure.",
        coreWeapon = "M416 Tactical Rifle",
        passiveSkill = "Crimson Fortitude",
        skillDetail = "Boosts strategic team defensive placement and increases lobby rating points by 15%.",
        primaryColorHex = 0xFF991B1B, // Crimson dark red
        secondaryColorHex = 0xFFF87171,
        speedStat = 0.90f,
        armorStat = 0.80f,
        precisionStat = 0.85f,
        authorityStat = 0.95f,
        characterGroup = "The Suit Elite",
        customImageDescription = "Handsome young man styled with premium sunglasses and a royal burgundy three-piece suit."
    ),
    TacticalCharacter(
        id = "hamza",
        name = "Hamza (Emerald Overlord)",
        title = "Infiltration Operative",
        role = "STEALTH RECON",
        description = "A dapper agent clad in a luxury dark emerald blazer. Master of stealthy rotations and visual camouflage.",
        coreWeapon = "Silenced AWM Sniper",
        passiveSkill = "Emerald Phantom",
        skillDetail = "Decreases opponent detection indexing by 20% in standard grass matches.",
        primaryColorHex = 0xFF065F46, // Emerald green
        secondaryColorHex = 0xFF34D399,
        speedStat = 0.95f,
        armorStat = 0.70f,
        precisionStat = 0.92f,
        authorityStat = 0.80f,
        characterGroup = "The Suit Elite",
        customImageDescription = "Sleek tactical operator sporting custom aviation shades and an emerald-green double-breasted suit."
    ),
    TacticalCharacter(
        id = "zain_suit",
        name = "Zain (The Indigo Rogue)",
        title = "Frontline Assaulter",
        role = "HEAVY ASSAULTER",
        description = "Dressed in a rich deep purple suit with sleek sunglasses, Zain commands the combat front with tactical precision.",
        coreWeapon = "AKM Gold-Plated",
        passiveSkill = "Indigo Rush",
        skillDetail = "Halves firearm swap times and stabilizes heavy side-recoil triggers.",
        primaryColorHex = 0xFF4C1D95, // Indigo purple
        secondaryColorHex = 0xFFA78BFA,
        speedStat = 0.85f,
        armorStat = 0.80f,
        precisionStat = 0.95f,
        authorityStat = 0.85f,
        characterGroup = "The Suit Elite",
        customImageDescription = "Confident vanguard with dark specs and a royal deep violet tailored suit."
    ),
    TacticalCharacter(
        id = "huzaifa",
        name = "Huzaifa (Blue Ranger)",
        title = "Tactical Intel Specialist",
        role = "INTEL SUPPORT",
        description = "The youngest prodigy in a sharply engineered royal-blue suit. Specializes in advanced comm systems.",
        coreWeapon = "UMP45 SMG",
        passiveSkill = "Blue Shield Protocol",
        skillDetail = "Maintains connection delay ping to absolute minimums and shields squad latency.",
        primaryColorHex = 0xFF1E3A8A, // Royal Blue
        secondaryColorHex = 0xFF60A5FA,
        speedStat = 0.92f,
        armorStat = 0.75f,
        precisionStat = 0.88f,
        authorityStat = 0.78f,
        characterGroup = "The Suit Elite",
        customImageDescription = "Young tactical analyst styled with glasses and an exquisite royal blue designer suit."
    ),
    TacticalCharacter(
        id = "sherry",
        name = "Sherry (The Royal Groom)",
        title = "Blessings Guardian",
        role = "SQUAD GUARDIAN",
        description = "Crowned in his traditional white groom sherwani, pagri (turban), and festive garlands. Exudes absolute prestige.",
        coreWeapon = "Ceremonial Talwar & Gold Eagle",
        passiveSkill = "Holy Aura Blessings",
        skillDetail = "Regenerates 5% health of full squad during active vehicle movements.",
        primaryColorHex = 0xFF854D0E, // Golden Sherwani hue
        secondaryColorHex = 0xFFFACC15,
        speedStat = 0.70f,
        armorStat = 0.95f,
        precisionStat = 0.80f,
        authorityStat = 0.90f,
        characterGroup = "The Wedding Assembly",
        customImageDescription = "Groom in a majestic ivory sherwani, gold turban, and rose floral garlands."
    ),
    TacticalCharacter(
        id = "shehbaz",
        name = "Commander Shehbaz (State Sovereign)",
        title = "Supreme Commander",
        role = "CHIEF OF STATE",
        description = "Adorned in state executive suit and tie, Shehbaz commands absolute compliance and logistics mobilization.",
        coreWeapon = "Executive Flag Decree & Pistol",
        passiveSkill = "State Sovereign Grant",
        skillDetail = "Awards 50% match coin bonuses and shortens map dispatch times.",
        primaryColorHex = 0xFF15803D, // National Green
        secondaryColorHex = 0xFF4ADE80,
        speedStat = 0.65f,
        armorStat = 0.75f,
        precisionStat = 0.70f,
        authorityStat = 1.00f,
        characterGroup = "The Federal Command",
        customImageDescription = "Dignified high-rank statesman in prime formal attire in front of national flags."
    ),
    TacticalCharacter(
        id = "saad",
        name = "Saad (Times Square Gent)",
        title = "Metropolitan Vanguard",
        role = "URBAN RAIDER",
        description = "Exquisite style, wearing a heavy winter chevron tweed overcoat amongst Times Square neon lights.",
        coreWeapon = "SCAR-L Neon-Chroma",
        passiveSkill = "Tweed Camouflage",
        skillDetail = "Bypasses infrared sensors and allows quick tactical dodges in building hallways.",
        primaryColorHex = 0xFF334155, // Charcoal/Tweed grey
        secondaryColorHex = 0xFF94A3B8,
        speedStat = 0.85f,
        armorStat = 0.82f,
        precisionStat = 0.80f,
        authorityStat = 0.80f,
        characterGroup = "The Global Moderns",
        customImageDescription = "Cool metropolitan man styled in a heavy tweed coat with city lights."
    ),
    TacticalCharacter(
        id = "ahmad",
        name = "Ahmad (Retro Prism)",
        title = "Cyber Neural Tech",
        role = "NEURAL SPECIALIST",
        description = "Bursting with color in a 90s geometric knit sweater and glowing retro gaming shades.",
        coreWeapon = "Vector Cyberpunk Build",
        passiveSkill = "Synthesized Neural tracking",
        skillDetail = "Widens radar tracking sweep range in the physics sandbox view by 10%.",
        primaryColorHex = 0xFFDB2777, // Vibrant Pink
        secondaryColorHex = 0xFFF472B6,
        speedStat = 0.88f,
        armorStat = 0.65f,
        precisionStat = 0.90f,
        authorityStat = 0.75f,
        characterGroup = "The Global Moderns",
        customImageDescription = "Creative gamer wearing pink neon sunglasses and a pixel geometric colorful sweater."
    ),
    TacticalCharacter(
        id = "rhea",
        name = "Rhea (Saree Sentinel)",
        title = "Traditional Heavy Fortress",
        role = "TACTICAL DEFENDER",
        description = "Royal elegance in a glowing pink and orange saree set with traditional gold jewelry. Master of defensive bastions.",
        coreWeapon = "M249 Heavy Suppressor",
        passiveSkill = "Silk Saree Fortification",
        skillDetail = "Increases heavy kinetic protection and shields against explosions.",
        primaryColorHex = 0xFFC026D3, // Magenta Saree
        secondaryColorHex = 0xFFF472B6,
        speedStat = 0.60f,
        armorStat = 1.00f,
        precisionStat = 0.85f,
        authorityStat = 0.88f,
        characterGroup = "The Royal Assembly",
        customImageDescription = "Traditional bride or lady clad in a luxury pink/orange saree and solid gold jewelry."
    ),
    TacticalCharacter(
        id = "sana",
        name = "Sana (Sparkling Gown)",
        title = "Prismatic Interceptor",
        role = "DODGE SPECIALIST",
        description = "Stunning in a glowing lavender ballroom gown. Creates brilliant lens flares that blind hostiles.",
        coreWeapon = "Kar98k Silenced Sniper",
        passiveSkill = "Prismatic Shimmer Gaze",
        skillDetail = "Forces enemy gunfire spread to double when caught in scoping stance.",
        primaryColorHex = 0xFF7C3AED, // Lavender purple
        secondaryColorHex = 0xFFC084FC,
        speedStat = 0.80f,
        armorStat = 0.70f,
        precisionStat = 0.95f,
        authorityStat = 0.82f,
        characterGroup = "The Royal Assembly",
        customImageDescription = "Glamorous lady looking in mirror wearing a beautiful pink sparkles ballgown."
    ),
    TacticalCharacter(
        id = "farhan",
        name = "Farhan (Stealth Streetwear)",
        title = "Urban Guerrilla Operator",
        role = "CQC SPECIALIST",
        description = "Leaning slickly in an all-black casual fit with a jacket draped. Specializes in rapid room sweeps.",
        coreWeapon = "Groza Bullpup Assault",
        passiveSkill = "Gatekeeper Raid",
        skillDetail = "Reveals dynamic high-value weapon loot locations on the active deployment map.",
        primaryColorHex = 0xFF0F172A, // Midnight Slate
        secondaryColorHex = 0xFF64748B,
        speedStat = 0.93f,
        armorStat = 0.82f,
        precisionStat = 0.85f,
        authorityStat = 0.72f,
        characterGroup = "The Global Moderns",
        customImageDescription = "Cool modern guy leaning leisurely against a design-concept black house gate."
    )
)

enum class WheelType(
    val label: String,
    val description: String,
    val frictionMod: Float,
    val speedMod: Float,
    val colorHex: Long
) {
    STANDARD("Standard Alloys", "Balanced factory wheels with standard compound friction.", 1.0f, 1.0f, 0xFF0F172A),
    OFFROAD("Off-Road Mud Claws", "Aggressive knobby lugs. Increases terrain traction, slightly drags speeds.", 1.35f, 0.88f, 0xFFEAB308),
    RACING("F1 Slick Compounds", "Smooth ultra-grip track racing tires. Extremes drift slides and top speeds on hard pavement.", 0.75f, 1.25f, 0xFFEF4444),
    CYBERPUNK("Prismatic Mag-Pulse", "Lightweight anti-grav core rings. Boosts handling turn angles with sleek visual feedback.", 1.15f, 1.12f, 0xFF06B6D4)
}

enum class EngineTuningLevel(
    val label: String,
    val description: String,
    val accelerationMod: Float,
    val speedMod: Float,
    val rpmBoost: Int
) {
    STOCK("Stock Factory Mapping", "Default fuel injection and stock compression system config.", 1.0f, 1.0f, 0),
    STAGE_1("Stage-1 ECU Reflash", "Optimized electronic fuel mapping. Boosts horse-power acceleration by 15%.", 1.15f, 1.04f, 250),
    STAGE_2("Stage-2 Twin Charger", "Advanced sports manifold and supercharger. Extreme torque spikes (+30% Accel).", 1.30f, 1.12f, 600),
    STAGE_3("Stage-3 Nitro Injection", "Aviation grade liquid nitrous-oxide cooling. Unlocks peak hyper-speeds (+50% Accel.", 1.50f, 1.25f, 1200)
}
