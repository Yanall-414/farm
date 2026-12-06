# Harvest & Survival Horizons (TerraVale) — Master Multi-Step Blueprint & Architecture Constitution

A comprehensive, execution-ready 6-step engineering blueprint for **Harvest & Survival Horizons (TerraVale)**: a native Android 3D farming, survival, 60-floor cavern mining, crafting automation, and town-life RPG built with Kotlin, Jetpack Compose (Material 3), OpenGL ES 3.0, Google Sign-In, and Cloud Firestore. Designed specifically so separate Google AI Studio sessions/accounts can execute one Step at a time while preserving strict architectural integrity, visual polish, and zero regressions.

---

## User Review & Critical Decisions

> [!IMPORTANT]
> All core gameplay decisions from Phase 1 are locked below. Every Google AI Studio account executing a subsequent Step MUST treat these decisions and the Architecture Constitution as binding invariants.

- **Confirmed Decision 1 — Real-Time Day Duration**: Strictly **24 real minutes per in-game day** (`1 real minute = 1 in-game hour`; `10 real seconds = 10 in-game minutes`), starting at `06:00 AM`, with automatic clock pause during inventory, NPC dialogue, shop menus, and fish-reeling mini-games.
- **Confirmed Decision 2 — Maximum-Fidelity Starter 3D & Spatial Audio (Swappable Later)**: Build the strongest possible real-time OpenGL ES 3.0 graphics and spatialized audio immediately—featuring real-time directional shadow maps (PCF soft shadows), PBR-lite metallic/wetness shading, procedural diffuse/normal texture atlases, HDR bloom + filmic tone-mapping, animated reflective water, wind-swayed vegetation, articulated character/creature animations, dynamic point lights, and multi-layered spatial `AdaptiveAudioEngine` + haptics—behind clean asset-override interfaces so external `.glb`/`.obj`/`.png` and `.ogg`/`.wav` files drop in seamlessly later.
- **Confirmed Decision 3 — Cloud Persistence & Auth**: **Cloud Firestore** authenticated via **Google Sign-In (Credential Manager)**, utilizing Firestore offline persistence plus sharded per-user subcollections and strict zero-trust security rules.
- **Confirmed Decision 4 — Plan & Rules Language**: Written in **English** for maximum precision and zero ambiguity when handing off individual Steps across Google AI Studio accounts (while keeping player-facing in-app localization cleanly managed via Android string resources).
- **Confirmed Decision 5 — Landscape Orientation & Selectable/Unlocked Frame Rates**: Strictly **landscape orientation** (`sensorLandscape`) across the entire game experience, paired with independent **Graphics Quality (`Medium` / `High` / `Ultra`)** and **Frame Rate (`30 FPS` / `60 FPS` / `High Refresh 90–120+ FPS` / `Unlimited / Unlocked`)** selectors in Settings using pure delta-time (`dt`) decoupled simulation.
- **Confirmed Decision 6 — Realistic Metric World Scale & Proportions (`1.0 unit = 1.0 meter`)**: Reject compressed toy-box/chibi scaling; every character, building, tree, crop, animal, cavern chamber, and terrain slope MUST follow realistic length, width, and height proportions anchored to a `1.75 m` human scale and natural `45°–52°` camera perspective.

---

## Architecture Constitution (Mandatory Rules for Every AI Studio Account)

> [!CAUTION]
> **Multi-Account Handoff Protocol**: When switching to a new Google AI Studio account, that session MUST execute **Law 0 (Deep Planning & Audit)** completely before editing a single source line, follow Laws 1–4 strictly, implement ONLY its assigned Step, and pass **Law 5 (End-of-Step Handoff Gate)** before finishing.

### Law 0 — Mandatory Deep-Planning & Zero-Nonsense Protocol (Pre-Execution Gate)
1. **Inspect Before Designing or Coding (Zero Guessing)**: Every new AI Studio account MUST first read the existing Gradle build config, manifest, `Theme`/color tokens, domain models/registries, simulation managers, 3D renderer/shaders, `GameViewModel`, `firestore.rules`, and existing Step progress on disk. Never guess class names, method signatures, enum values, or Firestore paths from memory.
2. **Written Internal Deep-Plan Before First Edit**: Before modifying any source file, map out a complete integration checklist covering:
   - Exact existing modules and public interfaces consumed from prior Steps (and keeping all prior functionality 100% intact).
   - Every new model, registry entry, shader pass, audio cue, UI dialog/control, and sharded Firestore field required for the assigned Step.
   - Module decomposition plan ensuring every touched or newly created file remains cleanly under the 500-line cap.
   - Edge cases (orientation/cutouts, `dt` across 30–144+ FPS, mid-action save/reload, empty/invalid inputs, offline Firestore retry).
3. **Strict Scope Isolation (Stay in Your Lane)**: Implement ONLY the assigned Step (`Step N`) plus any missing invariants from Laws 1–4. Never refactor, "simplify", delete, or break working systems built by previous accounts, and never half-build future Steps (`Step N+1...`) with partial UI or stubs.
4. **Zero Stubs, Zero Mock Data, Zero Fake Placeholders**: Every button, tab, crafting station, shop counter, vital rule, sound cue, and Firestore field added in Step *N* MUST be 100% wired end-to-end. Leave zero `TODO` comments, zero `"Coming Soon"` dialogs, zero hardcoded mock returns, and zero unreferenced dead files.
5. **Single Source of Truth & Surgical Edits**: Never clone or fork existing classes under duplicate names (e.g., never create `GameModelsV2`, `NewRenderer`, or duplicate repositories). Extend existing registries cleanly and make surgical edits to shared files.
6. **Adaptive 3-Part Sub-Step Splitting (`Step NA + Step NB + Step NC` Across All 6 Steps)**:
   - Applies universally to **every Step (Steps 1 through 6)**: if during Law 0 deep planning the AI session determines that `Step N` is too large to deliver at maximum graphics, spatial audio, 1:1 scale, and zero-bug quality within a single session, it MUST cleanly split `Step N` into three self-contained phases—**`Step NA`**, **`Step NB`**, and **`Step NC`** (e.g., `Step 1A + 1B + 1C`, `Step 2A + 2B + 2C`, ..., `Step 6A + 6B + 6C`)—and execute ONLY the first uncompleted sub-step (`NA`) in that turn unless explicitly continuing.
   - **Standard `A / B / C` Split Boundary**:
     - `Step NA` — Data registries, simulation managers, and sharded Firestore schema + `firestore.rules` + emulator tests parity for Step *N*.
     - `Step NB` — Maximum-fidelity 3D meshes, shaders, articulated animations, spatial audio cues, and landscape UI/HUD integration for Step *N*.
     - `Step NC` — Remaining content tables, deep edge-case gameplay loops, haptics/juice polish, and full Step *N* regression & Law 5 verification.
   - **No Broken Intermediate States**: Every sub-step (`NA`, `NB`, `NC`) MUST compile cleanly, expose zero unimplemented UI dead-ends, preserve all prior Steps/sub-steps, and pass Law 5 before handoff.

### Law 1 — Identity, Build & Platform Invariants
1. **Immutable Project Identity**: Never modify `applicationId` (`com.aistudio.terravale.m4k9xp`), package namespace (`com.example`), signing configurations, `compileSdk`/`targetSdk`/`minSdk`, Kotlin/AGP plugin versions, or `MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API` in platform metadata. Never create or use `local.properties`.
2. **Landscape-First Android Execution**: Enforce **landscape orientation (`sensorLandscape`)** across activity configuration and UI composition. All UI uses Jetpack Compose Material 3 with `enableEdgeToEdge()`, explicit `WindowInsets.safeDrawing` / `displayCutout` / `navigationBars` padding for horizontal punch-hole/notch safety, minimum `48.dp` touch targets, `Modifier.testTag("snake_case_id")` on primary controls, and string resources for user-facing copy.
3. **No Dead-End Affordances**: Never render buttons, tabs, NPC portraits, or menu items for unimplemented features. Each Step exposes only the complete, working systems belonging to that Step and prior completed Steps.

### Law 2 — Modular Clean Architecture & File Size Limits
1. **Strict Layer Separation**:
   - **Domain & Registries**: Pure immutable Kotlin models (`GameModels`) and data-driven registries (`ItemDatabase`, `CropCatalog`, `RecipeCatalog`, `FishCatalog`, `NpcCatalog`).
   - **Simulation Managers**: Deterministic headless controllers (`TimeManager`, `VitalsManager`, `WeatherManager`, `FarmGridManager`, `InventoryManager`, `WorldZoneManager`, `CavernManager`, `CombatManager`, `CraftingManager`, `LivestockManager`, `SocialManager`).
   - **Data Layer**: `GameSaveRepository` and `FirestoreErrorHandler` handling sharded persistence and transaction logs.
   - **Presentation**: `GameViewModel` exposing immutable `StateFlow` UI states using sealed state classes (`Loading`, `SignedOut`, `Active`, `Error`).
   - **3D Engine & Audio**: `TerraValeRenderer`, `ShaderPipeline`, `MeshRegistry`, `CameraRig`, `ParticleSystem`, and `AdaptiveAudioEngine`.
   - **Compose UI**: Decoupled HUD (`GameHud`), modal sheets (`GameDialogs`), and Auth/Landing screens (`AuthScreen`).
2. **500-Line Module Cap**: Keep every individual Kotlin class/composable file concise and modular (under 500 lines). Split large dialogs, catalogs, or zone mesh builders into focused sub-modules rather than appending endlessly to existing files.
3. **Data-Driven Extensibility**: Never write parallel `when` switches scattered across UI, renderer, and economy for new crops, ores, fish, or recipes. Register every item once in `ItemDatabase` with metadata (`id`, `category`, `weightKg`, `basePrice`, `qualityMultiplier`, `vitalEffects`, `meshId`, `audioCue`).

### Law 3 — Maximum-Fidelity Audio, Visuals & Game-Feel Standards
1. **Unified Spatial Audio Engine & Tactile Haptics (`AdaptiveAudioEngine`)**:
   - Route all sound effects and music through semantic `AudioCue` keys (`AXE_WOOD`, `PICK_ORE`, `HOE_TILL`, `WATER_SPLASH`, `AUTO_SIP`, `STOMACH_GROWL`, `LOW_STAMINA_BREATH`, `FOOTSTEP_GRASS`, `FOOTSTEP_STONE`, `COIN_TRADE`, `UI_TAP`, `MONSTER_HIT`, `FISH_SPLASH`, `MUSIC_FARM`, `MUSIC_CAVE`, `MUSIC_TENSION`).
   - Synthesize high-craft starter audio using multi-harmonic envelopes, stereo panning & distance attenuation (rivers roar closer, campfires crackle spatially, cavern hits echo), low-pass/band-pass noise bursts, and layered pentatonic flute/harp ambient stems via `AudioTrack` + `SoundPool`.
   - Pair key impacts (tool strike, ore shatter, lightning, fish bite, damage hit) with crisp Android haptic micro-feedback (`HapticFeedback` / `VibrationEffect` one-shots, toggleable in Settings).
   - Provide an asset-resolution priority layer: if a matching raw resource (`res/raw/<cue_name>`) exists, play the external `.ogg`/`.wav` file automatically; otherwise fall back to procedural synthesis.
2. **Maximum-Fidelity OpenGL ES 3.0 Pipeline (`ShaderPipeline` + `PostFxPipeline` + `ProceduralTextureAtlas`)**:
   - **Real-Time Directional Shadow Mapping**: Render a dedicated sun/moon depth-map pass (`1024x1024` to `2048x2048` FBO with PCF soft-shadow filtering) so buildings, trees, crops, creatures, and the player cast crisp dynamic shadows across terrain—combined with grounded contact ambient occlusion.
   - **PBR-Lite Material & Procedural Texture Pipeline**: Generate rich procedural diffuse, normal-detail, and roughness/metallic GL textures (wood grain, bark, stone strata, wet tilled soil sheen, glossy water, metallic copper/iron/gold/iridium reflections, Fresnel rim highlights, and Winter snow-accumulation masks).
   - **HDR Post-Processing & Dynamic Point Lights**: Render to an offscreen HDR framebuffer with configurable Bloom/Glow (emissive crystals, oil lanterns, campfires, glowing mushrooms, lava veins, sunset horizons), Filmic/ACES tone-mapping, atmospheric depth scattering/fog, and low-HP/dehydration edge vignettes.
   - **Living World Shaders & Articulated Animation**: Animate foliage/crops with wind vertex-displacement shaders, render multi-layered rippling water with Fresnel sky reflections and shoreline foam, and animate multi-part articulated character/animal/monster rigs (walking limb cycles, swinging tool arcs, lantern sway, squash-and-stretch crop pops, camera micro-shake, and floating harvest/damage indicators).
   - **Unlocked FPS & Quality Presets**: Use continuous rendering (`RENDERMODE_CONTINUOUSLY`) driven by a monotonic nanosecond delta-time (`dt`) clock so gameplay speed is 100% independent of frame rate. Expose **Graphics Quality (`Medium` / `High` / `Ultra`)** alongside **Frame Rate (`30 FPS` / `60 FPS` / `High 90–120+ FPS` / `Unlimited / Unlocked`)** via `Surface.setFrameRate` / high-refresh detection.
   - **Lazy Geometry & Drop-In Swap**: Use indexed `VBO`/`IBO` batches, build distant zone/cave/crop meshes lazily on first visit, preserve EGL context on pause (`preserveEGLContextOnPause = true`), and route every model/texture through `MeshProvider` so external `.glb`/`.obj`/`.png` assets override procedural rigs seamlessly.
3. **Realistic Metric Scale & Proportion Law (`1.0 World Unit = 1.0 Meter`)**:
   - **Human & NPC Scale**: `1.75 m` height × `0.55 m` shoulder width (`0.38 m` collision radius), realistic head-to-body ratio (`~1:7.5`), stride length, and eye-level elevation.
   - **Architectural Dimensions (W × D × H)**: Farmhouse (`7.5 m × 6.0 m × 4.2 m`) with full `2.1 m × 1.1 m` doorways & porch steps; Coop (`4.5 m × 4.0 m × 2.8 m`); Barn (`8.5 m × 6.5 m × 5.2 m`); Town Shops & Tavern (`8–12 m` footprints × `4.5–6.5 m` heights); Camping Tent (`2.4 m × 2.0 m × 1.5 m`).
   - **Agriculture, Trees & Fauna Scale**: Farm grid cell `1.2 m × 1.2 m` (`0.08 m` tilled soil ridge); crops scale realistically by species (`0.35 m` radish/potato up to `1.6 m` corn/trellis, `~2.2 m` giant 3×3 crops); Oak/Pine (`6–11 m` tall, `3.5–5.5 m` canopy); Hardwood Maple (`9–13 m`); Fruit Trees (`3.8–4.5 m`); Livestock & Wildlife (`Chicken 0.45 m`, `Sheep 0.85 m`, `Cow 1.45 m H × 2.2 m L`, `Deer 1.35 m H`).
   - **Terrain Relief & Camera Perspective**: Real vertical depth across valley hills (`0–6 m`), sunken riverbeds (`-2.0 m`), cavern ceilings (`4.5–7.0 m` clear height), and Northern Peaks (`+12 m to +28 m`), framed with a natural `45°–52°` vertical FOV (`0.15 m` near / `280 m` far clip) and a `~4.8–6.0 m` trailing camera distance at `2.3–3.0 m` elevation.

### Law 4 — Zero-Trust Sharded Cloud Firestore & Security Gate
1. **Google Sign-In Only**: Gate all cloud reads and writes behind Credential Manager Google Sign-In (`GetSignInWithGoogleOption`). Anonymous sign-in is strictly prohibited. Always bind Firestore to the named database resource (`firestore_database_id`).
2. **Sharded Save Architecture** (prevents document size/rule limits as content grows across Steps 1–6):
   - Core Profile & Vitals (`users/{uid}/saves/primary`): wallet gold, current season/day/minute, weather, active zone/cave floor, player coordinates, 5 vitals, encumbrance limits, tool tiers, backpack tier, timestamps.
   - Inventory & Containers (`users/{uid}/saves/primary/chunks/inventory`): hotbar (10), backpack (20–40), placed chests, shipping bin queue.
   - World & Farm State (`users/{uid}/saves/primary/chunks/farm`): tilled/watered/fertilized grid tiles, crop IDs, growth stages, fruit trees, tappers, sprinklers, scarecrows, and lightning rods.
   - Cavern & Machines (`users/{uid}/saves/primary/chunks/world_progress`): unlocked cave elevators (every 5 floors), active furnaces/kegs/preserves jars/cheese presses/crystalariums with completion timestamps, placed tents.
   - Livestock & Buildings (`users/{uid}/saves/primary/chunks/livestock`): Coop/Barn upgrade tiers, hay levels, animal roster, growth days, daily feed/product status.
   - Social & Progression (`users/{uid}/saves/primary/chunks/social`): 20 NPC friendship hearts, weekly gift counts, mail recipes unlocked, festival wins, Greenhouse repair status.
   - Immutable Ledger (`users/{uid}/transactions/{txId}`): append-only audit log for `SELL`, `BUY`, `CRAFT`, `UPGRADE`, `CLINIC_FEE`, `RESCUE_FEE`.
3. **Mandatory Schema-Rules-Tests Parity**: Whenever ANY Step adds or alters fields in Firestore documents, that session MUST update the Firestore blueprint, `firestore.rules`, and local rules test suite (`firestore.test.js`), verify tests pass against the Firestore emulator, and deploy the rules before ending the turn.

### Law 5 — End-of-Step Verification & Handoff Contract
At the completion of each Step, the executing AI Studio account MUST verify and report:
1. **Build Gate**: Clean Android compilation succeeds with zero unresolved references, zero missing imports, and zero manifest/resource conflicts.
2. **Persistence & Security Gate**: Whenever any Firestore field or chunk changed, update the schema blueprint, `firestore.rules`, and `firestore.test.js`, pass 100% of Firestore emulator rules tests, and deploy updated rules.
3. **Regression & Invariant Gate**: Confirm zero regressions across all prior Steps—landscape lock (`sensorLandscape`), unlocked/selectable FPS `dt` invariance, 1:1 metric proportions, spatial audio/haptics, HUD safe insets/`48.dp` targets, and end-to-end save/reload integrity.
4. **Handoff Summary**: Conclude the session with a concise status record stating: exact completed unit (`Step N` or `Step NA` / `Step NB` / `Step NC`), remaining sub-steps if split (`e.g., Next: Step 1B, then Step 1C`), verified build/rules status, any schema changes deployed, and the exact next Step/Sub-Step prompt for the next AI Studio account.

---

## 1. Overview & Core Concept

- **What It Does**: A rich 3D mobile farming, survival, exploration, crafting, and social RPG (*Harvest & Survival Horizons / TerraVale*) set across four interconnected open zones and a 60-floor procedural cavern, balanced around a four-season 112-day calendar.
- **Target Audience**: Mobile RPG and cozy-survival players who want Stardew-style farming, ranching, and village relationships blended with authentic survival depth (hunger, thirst, body temperature, weight management, camping) without tedious micromanagement.
- **Key Value**: Three deliberate refinements make the massive scope genuinely fun on mobile:
  1. **Balanced Survival Math**: Hunger (`-2.5/hr`) and Thirst (`-3.5/hr`) paired with smart **Auto-Sip** (at `<20%` hydration from Water Canteen) keep exploration fluid.
  2. **Original World Identity**: Distinct characters and shops (*Arthur's General Store*, *Garrick's Smithy*, *Maya's Carpentry*, *Lynda's Tailor Shop*) avoid third-party IP overlap.
  3. **Phased 6-Step Engineering**: Every system stacks cleanly onto a modular, cloud-backed foundation.

---

## 2. User Experience & Visual Design

### Visual Identity & Theme
- **Aesthetic Direction**: **Warm Organic Stylized Low-Poly** — crisp hand-painted earth and foliage hues in the 3D world paired with rich dark-timber and forest-moss HUD panels inspired by weathered field journals.
- **Color Palette & Mood** (mapped to Material 3 semantic tokens in `Theme.kt`):
  - *Primary / Canopy*: Forest Deep (`#13261C`), Forest Primary (`#2B6B46`), Forest Container (`#1E422E`), Emerald Bright (`#5CE08E`)
  - *Secondary / Timber & Gold*: Warm Wood (`#231A14`), Warm Wood Surface (`#2E221A`), Warm Wood Card (`#3A2B21`), Harvest Gold (`#E9AE38`), Harvest Gold Dark (`#5D4107`)
  - *Semantic Vital & Biome Accents*: Crystal Cyan (`#42D7F5` — Thirst/Ice), Coral Crimson (`#F06458` — Health/Danger), Amethyst Glow (`#B57BFF` — Arcane/Iridium), Parchment Light (`#F6EFE2`), Parchment Muted (`#CBBFA9`), Outline Earth (`#5C4737`).
- **Typography & Hierarchy**:
  - *Display Headers*: `Cinzel` bold for zone titles, seasonal banners, and title screen branding.
  - *UI & Dialogue Copy*: `Cairo` (Normal, SemiBold, Bold) for clean bilingual readability and Arabic/English legibility.
  - *Numeric Telemetry & Prices*: `JetBrains Mono` bold for clock (`06:00 AM`), gold (`G`), floor depth (`F-35`), weight (`kg`), and vital readouts.
- **Spatial HUD Layout & Interaction (Horizontal Landscape Ergonomics)**:
  - **Landscape Dual-Thumb Layout**: Designed exclusively for horizontal play (`sensorLandscape`), keeping the central 3D viewport unobstructed while respecting left/right camera cutouts.
  - **Top-Left & Top-Right Clusters**: Top-left houses compact 5-vital micro-bars (HP, Stamina, Hunger, Thirst, Temp badge); top-right displays Season/Day/Weather pill, Real-time 24h Clock, Gold + Weight indicator (`kg / max kg`), plus quick Bag, Map, and Settings (including FPS selector) buttons.
  - **Bottom Horizontal Bar**: Bottom-left anchors the ergonomic virtual thumbstick; bottom-center holds the slim **10-slot Hotbar** with drag/tap selection and item durability/water-fill badges; bottom-right anchors the large contextual **Primary Action Button** (Till, Water, Sow, Harvest, Mine, Chop, Drink, Talk, Enter Cave, or Sleep) flanked by Sprint and Lock-on buttons.
  - **Hybrid Camera Transition**: Smooth spring interpolation (`300ms`) between 360° third-person orbit camera (exploration/combat) and elevated isometric-angled **3D Grid Mode** whenever holding Hoe, Seeds, Watering Can, Fertilizer, or Blueprints—highlighting tiles in glowing Green (tillable/plantable), Blue (watered), or Red (blocked).

### Key User Flows (Full Loop)
1. **Zero-State Entry**: Google Sign-In landing vista -> loads sharded Firestore save (or creates fresh Spring Day 1 Homestead state) -> spawns at `06:00 AM` outside Farmhouse.
2. **Morning Routine (`06:00–10:00`)**: Check vitals & weather -> auto-water check if raining -> Hoe/Water/Plant in 3D Grid Mode -> feed/collect Coop & Barn products -> top up Water Canteen at Well.
3. **Midday Exploration & Town (`10:00–16:00`)**: Cross into Willow Town shops (respecting store hours & Wednesday closure) to buy seeds/upgrades/tailoring, gift NPCs, or gather wood/herbs/wild game in Misty Woods.
4. **Evening Cavern Run (`16:00–21:00`)**: Head to Northern Peaks hot springs or take Cavern Elevator to deepest 5-floor checkpoint -> mine ores/gems, fight biome monsters with Lock-on combat, pitch Camping Tent if far from home.
5. **Night Processing & Sleep (`21:00–00:00`)**: Load Furnaces, Kegs, Preserves Jars, Cheese Press -> cook dinner at Campfire/Kitchen -> drop goods in Shipping Bin -> sleep before midnight for Deep Sleep (`+15%` efficiency) and automatic Firestore sync.

---

## 3. Key Product Decisions & Trade-Offs

- **Decision 1 — Native OpenGL ES 3.0 Pipeline vs. External 3D Engine**:
  - *Chosen Approach*: Modular Kotlin + OpenGL ES 3.0 engine with `MeshRegistry` and `ShaderPipeline`.
  - *Why*: Compiles natively in standard Android Gradle without external runtime bindings, keeps APK lightweight, and allows custom shaders (day/night atmospheric scattering, fog, winter snow accumulation masks, grid overlays).
  - *Trade-Off*: Requires careful lazy geometry caching and clean `MeshProvider` abstraction so external `.glb`/`.obj` meshes can drop in cleanly later.
- **Decision 2 — Sharded Firestore Save Chunks vs. Single Save Document**:
  - *Chosen Approach*: Root save document (`saves/primary`) + dedicated domain chunk documents (`inventory`, `farm`, `world_progress`, `livestock`, `social`) + `transactions` ledger.
  - *Why*: A full 6-step game with 100+ farm plots, chests, 60 cave floors, livestock, and 20 NPCs would exceed clean security-rule array bounds and waste write bandwidth if serialized into one giant document on every step.
  - *Trade-Off*: Requires batched atomic writes at day-end/auto-save and strict schema rule updates per Step.
- **Decision 3 — Hybrid Procedural + Asset-Override Audio**:
  - *Chosen Approach*: Real-time `AudioTrack`/`SoundPool` procedural synthesis paired with semantic `AudioCue` resource override hooks.
  - *Why*: Guarantees immediate, rich, zero-dependency Foley and adaptive music from Step 1 while enabling 1-file-drop replacement with studio `.ogg`/`.wav` recordings later.

---

## 4. Technical Architecture & Data Strategy *(Technical Reference)*

```
┌────────────────────────────────────────────────────────────────────────────┐
│                        Jetpack Compose M3 UI Layer                         │
│   AuthScreen (Google Sign-In)  │  GameHud (5 Vitals, Hotbar, 3D Controls)  │
│   Modal Sheets (Bag 30-40, Crafting, Shops, NPC Dialogue, Festival UI)     │
└────────────────────────────────────┬───────────────────────────────────────┘
                                     │ StateFlow<UiState> & UserIntents
┌────────────────────────────────────▼───────────────────────────────────────┐
│                         GameViewModel & GameLoop                           │
│   Delta-Time (dt) Loop (24m = 24h; 30/60/120+/Unlimited FPS; auto-pause)   │
└──────┬─────────────────────────────┬────────────────────────────┬──────────┘
       │                             │                            │
┌──────▼───────────────┐   ┌─────────▼──────────┐   ┌─────────────▼──────────┐
│  Simulation Managers │   │  3D & Audio Engine │   │  FirestoreRepository   │
│  • VitalsManager     │   │  • TerraValeGLView │   │  • Google Credential   │
│  • Time/WeatherMgr   │   │  • HybridCameraRig │   │  • Sharded Save Sync   │
│  • FarmGridManager   │   │  • Shadow+HDR/Bloom│   │    (primary + chunks)  │
│  • Inventory/Weight  │   │  • TextureAtlas/PBR│   │  • Offline Cache       │
│  • Cavern/CombatMgr  │   │  • ArticulatedRigs │   │  • Transaction Ledger  │
│  • Crafting/Livestock│   │  • SpatialAudio+Vib│   │  • Zero-Trust Rules    │
│  • Social/Festival   │   │    (Synth + Raw)   │   └────────────────────────┘
└──────┬───────────────┘   └────────────────────┘
       │
┌──────▼─────────────────────────────────────────────────────────────────────┐
│               Immutable Data Registries (Single Source of Truth)           │
│   ItemDatabase  │  CropCatalog (17)  │  ToolTiers (6)  │  FishCatalog (25) │
│   RecipeCatalog │  CavernBiomes (4)  │  Livestock (7)  │  NpcCatalog (20)  │
└────────────────────────────────────────────────────────────────────────────┘
```

### Interactive Component & State Mapping
- **Hotbar & Bag Drag/Tap** -> mutates `activeHotbarSlot`, recalculates `totalWeightKg` (`encumbranceRatio`), switches `CameraRig` automatically into `GRID_MODE` when selecting Hoe, Watering Can, Seed, Fertilizer, or Blueprint.
- **Primary Context Action** -> raycasts/queries nearest interactable target (`FarmTile`, `ResourceNode`, `Crop`, `Animal`, `Machine`, `Monster`, `Npc`, `ShopCounter`, `Bed`, `Tent`, `Well`, `ShippingBin`), validates Stamina & Tool Tier, emits `AudioCue` + `ParticleBurst`, updates `GameSaveDoc` dirty chunk flags.
- **Nightly / Camp Transition** -> runs end-of-day simulation pass (grows watered crops, processes overnight machines/kegs/preserves, sells Shipping Bin contents, applies Sleep Tier stamina/efficiency buffs, rolls next-day Season & Weather, triggers atomic Firestore batch commit).

---

## Detailed 6-Step Execution Roadmap (For Multi-Account Google AI Studio Handoff)

> [!NOTE]
> Give each Google AI Studio account **only one Step (or Sub-Step `NA / NB / NC`)** at a time along with the **Architecture Constitution (Laws 0–5)** above. Tell the account: *"Read implementation_plan.md carefully. Execute Law 0 deep audit and planning first; if Step N is too heavy for one high-craft pass, split it into Step NA + Step NB + Step NC and complete Step NA cleanly with zero stubs or regressions, passing all Law 5 gates before finishing."*

---

### Step 1: Maximum-Fidelity Landscape Engine, Unlocked FPS, Hybrid Camera, 5 Vitals, Inventory/Weight, 24-Min Clock & Spatial Audio
**Session Goal**: Upgrade the foundation into a flagship-quality, landscape-only survival/farming MVP featuring real-time shadows, HDR bloom, PBR-lite materials, articulated animation, unlocked/selectable FPS, complete 5-vital simulation, 24-minute time loop, hybrid 3D grid camera, 30-slot weighted bag, camping tent, and spatialized audio + haptics.

1. **Landscape Mode, Unlocked FPS & Maximum-Fidelity 3D Pipeline**:
   - Lock gameplay & auth presentation to **landscape (`sensorLandscape`)** with wide-screen Compose layouts (`AuthScreen` split hero vista + sign-in panel; `GameHud` horizontal dual-thumb console ergonomics) and safe display-cutout insets.
   - Implement **Settings -> Frame Rate (`30 FPS` / `60 FPS` / `High 90–120+ FPS` / `Unlimited`)** and **Graphics Quality (`Medium` / `High` / `Ultra`)** using `Surface.setFrameRate` / high-refresh detection and pure nanosecond `dt` simulation so physics, camera orbit, and world clock remain rock-steady across any refresh rate.
   - Build the full **OpenGL ES 3.0 Visual Stack**: real-time PCF directional shadow-map pass (`FBO` depth texture), procedural diffuse/normal/roughness texture atlases, PBR-lite metallic & wet-soil specular shading, Fresnel rim lighting, dynamic point lights (campfire, oil lantern, glowing ores), HDR offscreen framebuffer with bloom + Filmic/ACES tone mapping, animated reflective water with shoreline foam, vertex-wind foliage sway, atmospheric 24h sky/fog/rain/thunder shaders, articulated character & tool-swing animations, camera micro-shake, floating harvest/damage popups, and rich particle bursts (rock sparks, wood chips, soil clods, water droplets).
   - Enforce **1:1 Metric Proportions** across all initial meshes (`1.75 m` articulated player, `7.5×6.0×4.2 m` farmhouse, `2.4×2.0×1.5 m` tent, `6–11 m` trees, `1.2×1.2 m` farm grid tiles, `45°–52°` natural FOV, and realistic terrain elevation) so all future Steps snap seamlessly to true human scale.
2. **Spatial Audio Engine & Tactile Haptics (`AdaptiveAudioEngine`)**:
   - Synthesize rich, layered starter SFX & dynamic ambient stems via `AudioTrack`/`SoundPool` with distance attenuation & stereo panning: calm flute/harp farm melody, tense low-vital pulse (`HP`/`Hunger <25%`), deep cavern echo, plus crisp Foley for stomach growl, rapid breathing (`Stamina <=15`), rock clink, wood chop, water splash, campfire crackle, and coin chime—paired with toggleable haptic micro-feedback.
   - Wire raw-asset override support so later `.ogg`/`.wav` files automatically replace synthesized cues.
3. **Hybrid Camera & 3D Grid Mode**:
   - **Exploration/Combat Mode**: Smooth 360° third-person orbit camera with drag-rotate, pinch/button zoom, and target Lock-on indicator.
   - **3D Grid Mode**: Auto-triggered when equipping Hoe, Seeds, Watering Can, Fertilizer, or Tent/Machine blueprints—elevates camera tilt and projects a crisp 3D tile grid (`Green` = valid till/plant, `Red` = obstructed, `Blue` = watered).
4. **Inventory & Soft Encumbrance**:
   - **10-slot Hotbar** + **20-slot Backpack** (30 total starting slots); every item defines `weightKg`.
   - Default max weight **100 kg**; exceeding 100 kg triggers **Encumbered** debuff (`-30%` walk speed, `2x` sprint stamina drain) with clear HUD badge.
   - Backpack upgrade tiers purchasable in market (`30 bag + 10 hotbar = 40 total / 150 kg` for **2,000 G**; `40 bag + 10 hotbar = 50 total / 250 kg` for **10,000 G**—or exact total slots `30 -> 40` at **2,000 G / 150 kg** and **10,000 G / 250 kg** per spec).
5. **The 5 Core Vitals (`VitalsManager`)**:
   - **Health (HP)**: `100` base (scalable to `200` via armor/tonics). Drops from combat, fall hazard, poison, or `0` Hunger/Thirst/extreme Temp. At `0 HP`: wake at Village Clinic, deduct **15% Gold** and drop **3 random items** stored in Village Hunter's **Lost & Found** recovery service for gold repurchase.
   - **Stamina**: `100` base (scalable to `250` via rare *Fruit of Life*). Tool swing costs `4` stamina (reduced `15%` per tool tier). At `<=15`: yawn indicator + `-40%` tool speed. At `0`: immediate collapse.
   - **Hunger**: `100` base, drains **`2.5 / in-game hr`** (slightly higher during heavy labor/cold). `>80%`: *Satiated* (`+10%` passive stamina regen). `<25%`: pauses passive regen + stomach growl cue. `0%`: `-2 HP` every `10 in-game min`.
   - **Thirst / Hydration**: `100` base, drains **`3.5 / in-game hr`** (higher in summer heat/volcanic depths). Drink from river, well, or **Water Canteen** with smart **Auto-Sip** triggering automatically when `<20%` if canteen has charges. Drinking stagnant puddle water causes temporary *Sickness* (reduces max stamina regen). `0%`: screen vignette blur + `-3 HP` every `10 in-game min`.
   - **Body Temperature**: Dynamic ambient + weather + elevation + gear calculation (`15°C–40°C` comfort band); overheating or freezing drains HP until warmed (torch/campfire/wool) or cooled (shade/water/chilled juice).
6. **24-Minute Time, Sleep & Camping**:
   - `TimeManager` ticks **24 real min = 24 game hr** (`1 real min = 1 game hr`); pauses automatically in Inventory, Dialogue, Shops, and Fishing reel.
   - Sleep tiers: `<00:00` -> `06:00 AM` wake (`100%` HP & Stamina + **Deep Sleep** `+15%` work efficiency next day); `00:00–02:00` -> `06:00 AM` (`75%` Stamina); `>02:00` forced pass-out -> `08:00 AM` home (`50%` Stamina, `-10%` Gold capped at `1,000 G`).
   - Craftable **Portable Camping Tent** allows sleeping & saving at mountains or cavern entrance.
7. **Data & Rules Parity**:
   - Implement `ItemDatabase` and initial sharded Firestore schema (`saves/primary`, `chunks/inventory`, `chunks/farm`), update `firestore.rules` + `firestore.test.js`, run emulator tests, and deploy rules.

---

### Step 2: 4 Seasons (112 Days), Weather Hazards, Quality/Fertilizers, 17 Crops, 4 Fruit Trees & Cooking
**Session Goal**: Build the complete seasonal agriculture cycle, dynamic weather effects on soil/thirst/snow, crop quality tiers, all 17 crops, 4 fruit trees, and cooking system.

1. **4 Seasons & Dynamic Weather (28 Days/Season = 112 Days/Year)**:
   - **Spring**: 60% Sunny, 10% Cloudy, 25% Rainy (auto-waters crops), 5% Windy; wild flowers & medicinal herbs spawn.
   - **Summer**: 70% Hot Sun, 15% Thunderstorms (auto-waters + random lightning strikes can destroy crops unless protected by craftable **Lightning Rod** which converts strikes into **Battery Packs**), 15% Heatwaves (`2x` thirst drain, dries unplanted tilled soil).
   - **Autumn**: 40% Mild Sun, 40% High Wind, 20% Rain; wild edible and toxic mushrooms spawn.
   - **Winter**: 60% Snow, 25% Blizzard, 15% Freezing Clear; **Winter Snow Shader** accumulates visible snow layers on roofs, trees, and terrain; outdoor tilled soil freezes & non-greenhouse crops wither; rivers freeze over requiring Pickaxe ice-breaking to refill canteens or fish.
2. **Crop Quality & Fertilizers**:
   - 4 quality tiers: **Normal (100%)**, **Silver (125%)**, **Gold (150%)**, **Iridium (200%)**.
   - 3 fertilizers applied in 3D Grid Mode: **Basic Fertilizer** (`50 G` or `2 Sap` -> `+15%` silver/gold), **Quality Fertilizer** (`150 G` or `2 Sap + 1 Small Fish` -> `+35%` gold), **Speed-Gro** (`100 G` -> `-15%` growth days).
3. **Full 17 Seasonal Crops & Special Growth Mechanics**:
   - **Spring (5)**: *Radish* (20G, 4d, 60G/90G, +8H/+5E), *Potato* (50G, 6d, 120G/180G, 25% bonus potato), *Green Bean* (60G, 10d, regrows 3d, 80G/120G, **Trellis collision** blocking walk-through), *Cauliflower* (80G, 12d, 260G/390G, **3x3 Giant Crop** merge chance), *Strawberry* (100G Spring Festival Day 13 exclusive, 8d, regrows 4d, 140G/210G, +15H/+10T).
   - **Summer (7)**: *Wheat* (15G, 4d, 45G/67G, Summer+Autumn, **Scythe-harvested**, inedible raw), *Hot Pepper* (40G, 5d, regrows 3d, 65G/97G, +6H + warms body temp), *Tomato* (60G, 11d, regrows 4d, 85G/127G, chance for 2), *Blueberry* (80G, 13d, regrows 4d, 75G/112G, yields **3 per harvest**), *Watermelon* (120G, 12d, 350G/525G, +20H/+35T, **3x3 Giant Crop**), *Corn* (150G, 14d, regrows 4d, 110G/165G, **grows across Summer + Autumn**), *Starfruit* (400G rare seed, 13d, 850G/1,275G, +35H/+40E).
   - **Autumn (5)**: *Eggplant* (40G, 5d, regrows 5d, 75G/112G), *Yam* (60G, 10d, 180G/270G), *Pumpkin* (100G, 13d, 320G/480G, **3x3 Giant Crop**), *Grape* (60G, 10d, regrows 3d, 95G/142G, **Trellis**), *Cranberry* (240G, 7d, regrows 5d, 130G/195G, yields **2 per harvest**).
4. **4 Fruit Trees & Expanded Cooking**:
   - Trees take **28 days** to mature (no water/fertilizer needed), produce daily in season: **Cherry** (`3,400 G` -> `120 G`), **Orange** (`4,000 G` -> `150 G`), **Apple** (`4,000 G` -> `150 G`), **Pomegranate** (`6,000 G` -> `220 G`).
   - Campfire / Home Kitchen recipes: *Vegetable Soup* (`220 G`, +45H/+30HP/+25E), *Fresh Bread* (`130 G`, +35H/+20E), *Chilled Watermelon Juice* (`420 G`, +60T/+30E + lowers summer temp), *Pumpkin Pie* (`650 G`, +80H/+50HP/+50E + **+15% mining speed buff for 1 day**), *Warm Herbal Tea* (`90 G`, +30T + warms winter temp & cures cold).
5. **Data & Rules Parity**: Extend `chunks/farm` and `saves/primary` validation rules for season, weather, trellises, giant crops, lightning rods, and cooking buffs; verify emulator tests & deploy rules.

---

### Step 3: 4 Open-World 3D Zones, Forestry, 60-Floor Cavern, 13 Resources, 6-Tier Tools & Combat
**Session Goal**: Expand the map into 4 distinct zones with zone portals, build forestry/tapping, implement the full 60-floor cavern with 4 biomes and monsters, and add 6-tier tools plus weapons/armor.

1. **4 Interconnected 3D Zones**:
   - **The Homestead**: Player farmland, upgradeable farmhouse, water well, shipping bin.
   - **Willow Town**: Trade plaza, clinic, tavern, shop buildings (prepped for Step 5 NPC interiors/counters).
   - **Misty Woods**: Dense oak/pine canopy, early-morning volumetric fog, medicinal herbs, wild game spawns, ancient temple ruins.
   - **Northern Peaks**: High-altitude cold zone (requires warm gear/lantern/tea), Hardwood Maple groves, **Hot Springs** (free passive HP/Stamina restoration while standing in water), and **Deep Cavern Entrance**.
2. **Forestry & Tappers**:
   - **Oak** (`12–15` wood + sap + acorn), **Pine** (`12–15` wood + pine tar + pinecone), **Hardwood Maple** (requires Iron+ Axe, yields `8–10` Hardwood).
   - **Tapper**: Attachable to living trees to periodically harvest Oak Resin, Pine Tar, or **Maple Syrup (`200 G`)**.
3. **The 60-Floor Cavern & Combat AI**:
   - Hidden ladders spawned under broken rocks or on monster defeat; **Elevator unlocks every 5 floors** (`5, 10, 15... 60`).
   - 4 distinct cavern biomes (unique rock/crystal shaders, fog tints, and enemy AI):
     - *Floors 1–15 (Copper & Clay)*: Stone, Coal, Copper, Earth Quartz | Green Slimes, Cave Bugs.
     - *Floors 16–30 (Iron & Ice)*: Iron, rich Coal, Aquamarine, Pure Ice | Ice Bats, Skeletons, Blue Slimes.
     - *Floors 31–45 (Silver & Crystal)*: Silver, Amethyst, Topaz, Glowing Mushrooms | Shadow Ghosts, Fire Bats, Stone Golems.
     - *Floors 46–60 (Gold & Lava Depths)*: Gold, Ruby, Emerald, Diamond, **Iridium Ore (Floor 55+)** | Mini-Dragons, Cave Mummies, Golden Slimes.
4. **13-Resource Economy & 6-Tier Tool Upgrades**:
   - Complete raw/processed pricing & smelting times: Wood (`5G`->`15G` planks), Hardwood (`25G`->`60G`), Stone (`3G`->`10G` brick), Coal (`20G`), Copper (`15G`->`75G` bar, 2h), Iron (`30G`->`150G` bar, 3h), Silver (`65G`->`320G`, 4h), Gold (`120G`->`600G`, 5h), Iridium (`300G`->`1,500G`, 8h), Quartz (`35G`->`70G` refined, 1h), Amethyst/Topaz (`120G`), Emerald/Ruby (`300G`), Diamond (`850G`).
   - **6-Tier Tools (Primitive -> Copper -> Iron -> Silver -> Gold -> Iridium)** with 2-day blacksmith upgrade queue across **Axe, Pickaxe, Hoe, Watering Can** (capacity `20 -> 40 -> 60 -> 80 -> 100 -> Infinite`; AoE `1x1 -> 1x3 -> 1x5 -> 3x3 -> 3x6 -> 6x6`), and **Scythe** (`1x1` up to `7x7 + 25%` bonus seeds).
5. **Weapons, Armor & Survival Gear**:
   - Gear: Leather Water Canteen (4 sips), **Insulated Flask** (`1,500 G`, 10 sips + preserves beverage temp), **Oil Lantern** (`600 G`, belt-mounted dynamic point light in dark caves/night), **Medkit** (`+60 HP`, cures bleed/poison).
   - Weapons: Rusty Wood Sword (`6–10` dmg), Iron Sword (`1,200 G`, `18–25`), Silver Rapier (`4,000 G`, fast `35–45`), Golden Sun Sword (`12,000 G`, sweeping AoE `60–75`), Bow & Arrows (ranged hunting/combat).
   - Armor: Leather Armor (`-15%` dmg + cold protection), Iron/Silver Armor (`-30%` to `-50%` dmg).
6. **Data & Rules Parity**: Update `chunks/world_progress` and `saves/primary` rules for 4 zones, 60 cave floors, elevator checkpoints, tool upgrade timers, and equipped gear; test & deploy rules.

---

### Step 4: Livestock (Coop/Barn & 7 Animals), 25 Fish, Wild Hunting & Crafting Automation
**Session Goal**: Implement animal husbandry, deep fishing & wild hunting mechanics, and the full artisan/automation machine ecosystem.

1. **Livestock Buildings & 7 Farm Animals**:
   - **Coop** (`4,000 G` + 300 wood + 100 stone, 4->12 capacity) and **Barn** (`6,000 G` + 350 wood + 150 stone, 4->12 capacity); outdoor grazing or Hay feeding troughs.
   - All 7 animals with maturity timers, collection tools (Milk Pail, Shears), and raw vs. artisan values: **Chicken** (`800G`, 3d -> Egg `60G/100G` -> Mayo `200G/300G`), **Duck** (`1,200G`, 5d -> Duck Egg `110G` -> Duck Mayo `380G`), **Rabbit** (`8,000G`, 6d -> Rabbit Wool `350G` -> Fine Cloth `500G`), **Cow** (`1,500G`, 5d -> Milk `130G/200G` -> Cheese `250G/375G`), **Goat** (`4,000G`, 5d -> Goat Milk `230G/350G` -> Goat Cheese `420G`), **Sheep** (`8,000G`, 4d -> Wool `340G` -> Cloth `470G`), **Truffle Pig** (`16,000G`, 10d -> Truffle `625G` -> Truffle Oil `1,065G`).
2. **Fishing (25 Species) & Wild Hunting**:
   - **Fishing Mini-Game** (pauses world clock while reeling) across River, Mountain Lake, Sea, and Caves conditioned by time & weather (`40 G` common up to `1,500 G` legendary fish).
   - 3 Rods: Bamboo (`500 G`), Fiberglass (`1,800 G`, supports Bait), Iridium (`7,500 G`, supports Bait + Tackle).
   - **Wild Hunting** in Misty Woods / Peaks (Deer, Wild Rabbits, aggressive Wolves) using **Bow & Arrows** or **Snare Traps** -> Raw Meat (`50 G` or grilled `+50H/+25HP`) + Pelts (`80 G`, used for winter coats, armor, canteens).
3. **Full Crafting & Farm Automation Machines**:
   - Survival Gear: Campfire, Camping Tent, Rain Collector, Charcoal Kiln (`10 wood -> 1 coal` in 30m).
   - Artisan & Automation: Furnace, **Keg** (`3x` fruit juice / `200 G` ale over 4–7d), **Preserves Jar** (`2x + 50 G` over 2–3d), Cheese Press (3h), Mayonnaise Machine (3h), Loom (4h), Oil Maker (corn oil `240 G` / truffle oil `1,065 G`), **Sprinklers** (Basic `4 tiles`, Quality `8 tiles`, Iridium `24 tiles`), **Scarecrow** (protects 8-tile radius from crows), **Crystalarium** (duplicates inserted gem every 5 days).
4. **Data & Rules Parity**: Add `chunks/livestock` and machine timers to `firestore.rules` + `firestore.test.js`; test & deploy rules.

---

### Step 5: Willow Town Shops, 20 Villagers, 10-Heart Friendship, Gifts, Mail & 4 Festivals
**Session Goal**: Bring Willow Town to life with scheduled original shops, 20 distinct NPCs with daily routines and 10-heart relationships, Shipping Bin automation, and 4 seasonal festivals.

1. **4 Original Shops + Shipping Bin**:
   - **Arthur's General Store** (`09:00–17:00`, closed Wednesdays): Seeds, fertilizers, tree saplings, backpack upgrades.
   - **Garrick's Smithy** (`09:00–16:00`): 2-day tool upgrades, ore/coal sales, **Geode cracking (`25 G`/geode)** revealing minerals & artifacts.
   - **Maya's Carpentry** (`09:00–17:00`): Coop/Barn construction & upgrades, Silos, Farmhouse expansions (Kitchen, Nursery, **Cheese-Aging Cellar**).
   - **Lynda's Tailor Shop**: Seasonal clothing (warm wool winter coats/gloves, cool summer sun hats) affecting `Body Temperature`.
   - **Shipping Bin** beside Farmhouse: nightly itemized payout summary at sleep.
2. **20 NPCs, Schedules, 10-Heart Friendship & Mail**:
   - Populate `NpcCatalog` with 20 named townsfolk (merchants, farmers, fishers, scholars) featuring daily waypoint schedules across Willow Town, Woods, and Tavern.
   - **10-Heart Friendship System**: Daily dialogue + up to **2 gifts/week** per NPC with distinct Loved/Liked/Disliked item affinities.
   - Friendship milestones trigger **Mailbox deliveries**: secret cooking recipes, rare gifts, and shop discounts.
3. **4 Seasonal Festivals**:
   - **Spring 13 — Flower & Egg Festival**: Timed colored-egg hunt mini-game + exclusive **Strawberry Seed** stall.
   - **Summer 11 — Beach Luau**: Communal soup pot judging player's contributed crop quality to boost town-wide friendship.
   - **Fall 16 — Harvest Fair**: 9-slot farm produce showcase competition awarding festival tokens redeemable for rare rewards.
   - **Winter 25 — Winter Star Festival**: Secret gift exchange with assigned villager.
4. **Data & Rules Parity**: Add `chunks/social` (NPC hearts, weekly gift resets, mail inbox, festival flags, farmhouse upgrade tier) to `firestore.rules` + `firestore.test.js`; test & deploy rules.

---

### Step 6: Economic Tuning, Year 1 -> Year 2 Greenhouse Endgame & Full QA Release Gate
**Session Goal**: Balance the full-year economic curve, implement the Year 2 Greenhouse restoration, polish performance & audio-visual feedback, and execute end-to-end QA verification.

1. **Year 1 Progression & Year 2 Greenhouse**:
   - Validate full daily gameplay cadence (`06:00–10:00` Farm/Vitals -> `10:00–16:00` Town/Woods -> `16:00–21:00` Cavern -> `21:00–23:30` Process/Cook/Sleep).
   - Implement **Greenhouse Restoration** (`35,000 G` or Town Bundle completion) unlocking indoor **all-season, frost-immune farming** in Year 2+ (including off-season Starfruit & Strawberries).
2. **Economic & Vital Balance Audit**:
   - Audit artisan profit multipliers (Keg `3x`, Preserves `2x+50G`, Cheese/Mayo/Truffle Oil) and crop margins so Year 1 progression rewards specialization without trivializing mid-game goals.
   - Verify Hunger (`2.5/hr`), Thirst (`3.5/hr` + Auto-Sip `<20%`), and Body Temp curves across all 4 seasons and deep cavern tiers.
3. **Maximum Graphics, Unlocked FPS & Save Integrity QA Checklist**:
   - Stress-test frame pacing and thermal stability across **Medium / High / Ultra** graphics presets and **30 / 60 / 120 / Unlimited** FPS modes (verifying PCF shadow maps, HDR bloom, reflective water, wind shaders, and zero `dt` drift on movement or the 24-minute clock) with 100+ active crops, sprinklers, machines, weather particles, and 20 scheduled NPCs in landscape orientation.
   - Verify zero data loss across Camping Tent saves, forced pass-outs, midnight rollovers, season transitions, and cross-session Google Sign-In Firestore reloads.
   - Finalize `firestore.rules` audit, run full Robolectric/unit & emulator rules test suites, audit haptic/audio balance, and confirm clean release-ready Android build.
