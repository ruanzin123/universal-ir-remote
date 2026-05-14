# Universal IR Remote — Spec de Redesign
**Data:** 2026-05-14
**Status:** Aprovado — pronto para implementação
**Autor:** Ruam Alexandre

---

## Contexto

App Android de controle remoto via IR blaster (Xiaomi Poco X6 Pro). Stages 0–8 concluídos.
Este documento especifica os Stages 9, 10 e 11: refatoração arquitetural, touchpad virtual e publicação no F-Droid.

---

## Decisões globais

| Decisão | Escolha | Motivo |
|---|---|---|
| applicationId | `io.github.ruamdev.irremote` | Handle GitHub `ruamdev` disponível, sem hífen |
| GitHub handle | `ruamdev` | Consistência com applicationId |
| Distribuição | Só F-Droid | v1.0.0 sem usuários — momento certo; Reproducible Builds é overkill |
| Identidade | Pessoal (não WispNex) | App solo open-source |
| UI toolkit | XML + Views (sem Compose) | Manter padrão existente |
| DI | Manual via `App.kt` | Zero dependências externas — requisito F-Droid |
| Idiomas | PT-BR (base) + EN | Switchable via `AppCompatDelegate` |
| Touchpad transport | IR dinâmico | Sem Wi-Fi/WebSocket — gestos → comandos direcionais IR |

---

## Arquitetura geral

### Estrutura de pacotes (feature-based)

```
io.github.ruamdev.irremote/
├── core/
│   ├── ir/
│   │   ├── IrTransport.kt              (interface)
│   │   └── ConsumerIrTransport.kt      (impl)
│   ├── repository/
│   │   ├── IrCodeRepository.kt         (interface)
│   │   ├── JsonIrCodeRepository.kt     (impl — ConcurrentHashMap)
│   │   └── BrandNotFoundException.kt
│   ├── model/
│   │   ├── Brand.kt
│   │   ├── IrCommand.kt                (pattern: List<Int>)
│   │   ├── CommandKey.kt
│   │   ├── AppLanguage.kt
│   │   ├── RawTouch.kt
│   │   ├── GestureEvent.kt
│   │   └── TouchpadMode.kt
│   └── prefs/
│       ├── AppPreferences.kt           (interface)
│       └── SharedAppPreferences.kt
├── feature/
│   ├── brand/
│   │   ├── BrandActivity.kt
│   │   └── BrandViewModel.kt
│   ├── remote/
│   │   ├── RemoteActivity.kt
│   │   ├── RemoteViewModel.kt
│   │   ├── RemoteState.kt
│   │   └── DpadFragment.kt
│   ├── touchpad/
│   │   ├── TouchpadFragment.kt
│   │   ├── TouchpadViewModel.kt
│   │   ├── TouchpadState.kt
│   │   ├── view/
│   │   │   └── TouchpadView.kt
│   │   ├── gesture/
│   │   │   ├── GestureCalculator.kt
│   │   │   └── GestureEvent.kt
│   │   └── dispatcher/
│   │       ├── IrCommandDispatcher.kt
│   │       └── ThrottledIrDispatcher.kt
│   └── settings/
│       ├── SettingsActivity.kt
│       ├── SettingsViewModel.kt
│       └── SettingsState.kt
└── util/
    (extensions Kotlin — sem lógica de negócio)

App.kt                                  (DI manual + Context.app extension)
```

### Princípio central

Nenhuma `Activity` ou `Fragment` importa `ConsumerIrManager` diretamente.
Toda comunicação IR passa por `IrTransport`. Verificado por CI Guard #1.

---

## Stage 9 — Refatoração + Settings + Bilíngue

### Ordem de execução

1. Auditoria de código morto
2. Reorganização de pacotes
3. Interfaces de contrato
4. Implementações
5. `SettingsActivity` + `SettingsViewModel`
6. Strings bilíngues

### Auditoria (pré-refatoração)

| Item | Ação |
|---|---|
| Strings mortas (`stage_status`, `ir_status_*`) | Deletar |
| Comentários `// Stage X` obsoletos | Deletar |
| Imports não usados | Deletar |
| TODOs sem dono | Resolver ou criar issue |

Critério: `./gradlew lint` zero warnings após auditoria.

### Modelos de domínio

```kotlin
// Brand.kt — sem assetFile (pertence ao repo, não ao modelo)
enum class Brand(val displayName: String) {
    SAMSUNG("Samsung"), LG("LG"), SONY("Sony"),
    TCL("TCL"), PHILIPS("Philips"), PHILCO("Philco"), AOC("AOC")
}

// IrCommand.kt — List<Int> para equals/hashCode corretos
data class IrCommand(
    val key: CommandKey,
    val frequency: Int,
    val pattern: List<Int>   // toIntArray() na hora de transmitir
)

// CommandKey.kt
enum class CommandKey {
    POWER,
    VOL_UP, VOL_DOWN, MUTE,
    CH_UP, CH_DOWN,
    OK, BACK, HOME, MENU,
    NAV_UP, NAV_DOWN, NAV_LEFT, NAV_RIGHT,
    INPUT, INFO
}

// AppLanguage.kt
enum class AppLanguage(val code: String, val displayName: String) {
    PORTUGUESE("pt", "Português"),
    ENGLISH("en", "English")
}
```

### Interfaces de contrato

```kotlin
// core/ir/IrTransport.kt
interface IrTransport {
    fun isAvailable(): Boolean
    fun send(command: IrCommand)

    /**
     * Verifica se o hardware suporta a frequência.
     * Retorna false também quando [isAvailable] é false — sempre cheque
     * disponibilidade primeiro se precisar diferenciar "sem IR" de "frequência inválida".
     */
    fun supports(frequency: Int): Boolean
}

// core/repository/IrCodeRepository.kt
/**
 * Implementações devem ser thread-safe.
 * [JsonIrCodeRepository] usa [ConcurrentHashMap] para garantir isso.
 */
interface IrCodeRepository {
    fun getCommands(brand: Brand): Map<CommandKey, IrCommand>
    fun getCommand(brand: Brand, key: CommandKey): IrCommand?
    fun getSupportedBrands(): List<Brand>
}

// core/prefs/AppPreferences.kt
interface AppPreferences {
    var selectedBrand: Brand?
    var language: AppLanguage
    var touchpadSensitivity: Float
        // Configurável na SettingsActivity (Stage 9).
        // Consumido pelo TouchpadFragment (Stage 10).
    var lastViewMode: ViewMode
}
```

### Implementações

```kotlin
// ConsumerIrTransport.kt
class ConsumerIrTransport(context: Context) : IrTransport {
    private val manager = context
        .getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    override fun isAvailable() = manager?.hasIrEmitter() == true

    override fun send(command: IrCommand) {
        if (!isAvailable()) return
        try { manager?.transmit(command.frequency, command.pattern.toIntArray()) }
        catch (e: Exception) { /* hardware error — não propaga */ }
    }

    override fun supports(frequency: Int): Boolean =
        manager?.carrierFrequencies
            ?.any { frequency in it.minFrequency..it.maxFrequency } == true
}

// JsonIrCodeRepository.kt
class JsonIrCodeRepository(private val assets: AssetManager) : IrCodeRepository {
    private val cache = ConcurrentHashMap<Brand, Map<CommandKey, IrCommand>>()

    override fun getCommands(brand: Brand): Map<CommandKey, IrCommand> =
        cache.getOrPut(brand) { loadFromAssets(brand) }

    override fun getCommand(brand: Brand, key: CommandKey): IrCommand? =
        getCommands(brand)[key]

    override fun getSupportedBrands(): List<Brand> = Brand.entries.toList()

    private fun assetFileFor(brand: Brand) = "${brand.name.lowercase()}.json"

    private fun loadFromAssets(brand: Brand): Map<CommandKey, IrCommand> {
        // parse JSON → Map<CommandKey, IrCommand>
        // lança BrandNotFoundException se arquivo não existir
    }
}

// SharedAppPreferences.kt
class SharedAppPreferences(context: Context) : AppPreferences {
    private val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

    override var selectedBrand: Brand?
        get() = prefs.getString("brand", null)?.let { Brand.valueOf(it) }
        set(value) = prefs.edit { putString("brand", value?.name) }

    override var language: AppLanguage
        get() = prefs.getString("language", AppLanguage.PORTUGUESE.code)
            .let { code -> AppLanguage.entries.first { it.code == code } }
        set(value) = prefs.edit { putString("language", value.code) }

    override var touchpadSensitivity: Float
        get() = prefs.getFloat("touchpad_sensitivity", 1.5f)
        set(value) = prefs.edit { putFloat("touchpad_sensitivity", value) }

    override var lastViewMode: ViewMode
        get() = prefs.getString("view_mode", ViewMode.DPAD.name)
            .let { ViewMode.valueOf(it!!) }
        set(value) = prefs.edit { putString("view_mode", value.name) }
}
```

### DI manual

```kotlin
// App.kt
class App : Application() {
    val irTransport: IrTransport by lazy { ConsumerIrTransport(this) }
    val irRepository: IrCodeRepository by lazy { JsonIrCodeRepository(assets) }
    val appPreferences: AppPreferences by lazy { SharedAppPreferences(this) }
}

val Context.app: App get() = applicationContext as App
```

### Settings

```kotlin
// SettingsState.kt
data class SettingsState(
    val currentLanguage: AppLanguage,
    val touchpadSensitivity: Float,
    val availableLanguages: List<AppLanguage> = AppLanguage.entries
)

// SettingsViewModel.kt
class SettingsViewModel(private val prefs: AppPreferences) : ViewModel() {
    private val _state = MutableStateFlow(
        SettingsState(
            currentLanguage = prefs.language,
            touchpadSensitivity = prefs.touchpadSensitivity
        )
    )
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    fun setLanguage(language: AppLanguage) {
        prefs.language = language  // espelho síncrono para leitura no SettingsState
        AppCompatDelegate.setApplicationLocales(
            LocaleListCompat.forLanguageTags(language.code)
        )
        // Android recria Activities automaticamente — sem FLAG_ACTIVITY_CLEAR_TASK
    }

    fun setSensitivity(value: Float) {
        prefs.touchpadSensitivity = value
        _state.update { it.copy(touchpadSensitivity = value) }
    }
}
```

### Strings bilíngues — chaves obrigatórias

| Chave | PT-BR | EN |
|---|---|---|
| `title_select_brand` | Escolha sua TV | Choose your TV |
| `title_remote` | Controle Remoto | Remote Control |
| `title_settings` | Configurações | Settings |
| `label_language` | Idioma | Language |
| `label_touchpad_sensitivity` | Sensibilidade do touchpad | Touchpad sensitivity |
| `action_change_tv` | Trocar TV | Change TV |
| `action_touchpad_mode` | Modo Touchpad | Touchpad Mode |
| `action_dpad_mode` | Modo Botões | Button Mode |
| `error_no_ir` | Dispositivo sem infravermelho | Device has no IR blaster |
| `cd_brand_button` | Selecionar %s | Select %s |

### Critérios de sucesso do Stage 9

- `./gradlew lint` — zero warnings
- CI Guard #1 passa — nenhuma feature importa `ConsumerIrManager`
- Troca de idioma via `AppCompatDelegate` — funciona do API 21 ao 35+
- Em Android 13+ o idioma aparece em Configurações → Apps → IR Remote → Idioma
- Nenhuma string em português hardcoded em Kotlin
- Um dev novo lê qualquer interface e entende o contrato sem abrir a implementação

---

## Stage 10 — Touchpad Virtual com IR Dinâmico

### Decisões

| Decisão | Escolha |
|---|---|
| Transport | IR puro — gestos → comandos direcionais IR com frequência dinâmica |
| Posição | Substitui d-pad via toggle no topo do RemoteActivity |
| Tap | OK/Enter — contrato documentado, extensível (DoubleTap, LongPress futuros) |
| Barra inferior | BACK + HOME + MENU fixos — touchpad não esconde navegação essencial |
| ViewMode persistido | Sim — `lastViewMode` em `AppPreferences` |
| Back stack no toggle | Não — pressionar voltar fecha o Remote inteiro (decisão consciente) |

### Modelos de domínio

```kotlin
// RawTouch.kt — emitido pela View, sem lógica
sealed class RawTouch {
    data class Down(val x: Float, val y: Float, val timeMs: Long) : RawTouch()
    data class Move(val x: Float, val y: Float, val timeMs: Long) : RawTouch()
    data class Up(val x: Float, val y: Float, val timeMs: Long)   : RawTouch()
}

// GestureEvent.kt
sealed class GestureEvent {
    /**
     * Toque curto sem deslocamento — mapeado para OK no Stage 10.
     * Extensão futura: DoubleTap, LongPress (não implementar agora).
     */
    object Tap : GestureEvent()

    /**
     * @param velocity px/ms — reservado para intensidade do indicador visual.
     *   Não usar para lógica de disparo (intervalMs já codifica a velocidade).
     */
    data class Drag(
        val direction: CommandKey,
        val velocity: Float,
        val intervalMs: Long
    ) : GestureEvent()

    object Release : GestureEvent()
}

// TouchpadMode.kt
enum class TouchpadMode {
    CURSOR,  // base 180ms, min 80ms — navegação precisa
    SCROLL   // base 100ms, min 40ms — rolagem de listas
}
```

### GestureCalculator (lógica pura, zero Android)

```kotlin
/**
 * Dead zones e tap distance injetados em px pelo Fragment (convertidos da densidade).
 * Pureza preservada — 100% testável em unit test sem device.
 */
class GestureCalculator(
    private val sensitivity: Float,
    private val mode: TouchpadMode,
    private val deadZonePx: Float,
    private val tapMaxDistancePx: Float
) {
    companion object {
        const val DEAD_ZONE_DP        = 4f
        const val TAP_MAX_DISTANCE_DP = 6f
        const val TAP_MAX_DURATION_MS = 250L
    }

    private var startX = 0f; private var startY = 0f; private var startTime = 0L
    private var lastX  = 0f; private var lastY  = 0f; private var lastMoveTime = 0L

    fun onDown(x: Float, y: Float, timeMs: Long) {
        startX = x; startY = y; startTime = timeMs
        lastX  = x; lastY  = y; lastMoveTime = timeMs
    }

    fun onMove(x: Float, y: Float, timeMs: Long): GestureEvent.Drag? {
        val dx = x - lastX; val dy = y - lastY
        val dt = (timeMs - lastMoveTime).coerceAtLeast(1L)
        lastX = x; lastY = y; lastMoveTime = timeMs

        val dist = distance(dx, dy)
        if (dist < deadZonePx) return null

        val velocityPxPerMs = dist / dt
        return GestureEvent.Drag(
            direction   = dominantDirection(dx, dy),
            velocity    = velocityPxPerMs,
            intervalMs  = calculateInterval(velocityPxPerMs)
        )
    }

    fun onUp(x: Float, y: Float, timeMs: Long): GestureEvent {
        val dist     = distance(x - startX, y - startY)
        val duration = timeMs - startTime
        return if (dist < tapMaxDistancePx && duration < TAP_MAX_DURATION_MS)
            GestureEvent.Tap else GestureEvent.Release
    }

    private fun distance(dx: Float, dy: Float): Float = kotlin.math.hypot(dx, dy)

    private fun dominantDirection(dx: Float, dy: Float): CommandKey =
        if (kotlin.math.abs(dx) >= kotlin.math.abs(dy))
            if (dx > 0) CommandKey.NAV_RIGHT else CommandKey.NAV_LEFT
        else
            if (dy > 0) CommandKey.NAV_DOWN else CommandKey.NAV_UP

    // Fórmula: interval = max(min, base - velocity * sensitivity * factor)
    private fun calculateInterval(velocityPxPerMs: Float): Long {
        val (base, min, factor) = when (mode) {
            TouchpadMode.CURSOR -> Triple(180L, 80L, 4f)
            TouchpadMode.SCROLL -> Triple(100L, 40L, 6f)
        }
        return maxOf(min, (base - velocityPxPerMs * sensitivity * factor).toLong())
    }
}
```

### IrCommandDispatcher

```kotlin
/**
 * Contrato:
 * - [start] é idempotente: nova chamada substitui a anterior.
 * - [stop] é seguro sem disparo ativo.
 * Thread-safe obrigatório.
 */
interface IrCommandDispatcher {
    fun start(key: CommandKey, intervalMs: Long)
    fun stop()
    fun sendOnce(key: CommandKey)
}

// ThrottledIrDispatcher.kt — Mutex + cancelAndJoin previne race condition
class ThrottledIrDispatcher(
    private val transport: IrTransport,
    private val repository: IrCodeRepository,
    private val brand: Brand,
    private val scope: CoroutineScope
) : IrCommandDispatcher {

    private val mutex = Mutex()
    private var job: Job? = null

    override fun start(key: CommandKey, intervalMs: Long) {
        scope.launch {
            mutex.withLock {
                job?.cancelAndJoin()
                job = scope.launch {
                    while (isActive) { dispatch(key); delay(intervalMs) }
                }
            }
        }
    }

    override fun stop() {
        scope.launch { mutex.withLock { job?.cancelAndJoin(); job = null } }
    }

    override fun sendOnce(key: CommandKey) {
        scope.launch { dispatch(key) }
    }

    private fun dispatch(key: CommandKey) {
        val command = repository.getCommand(brand, key) ?: return
        if (!transport.supports(command.frequency)) return
        transport.send(command)
    }
}
```

### TouchpadView — emite RawTouch, zero lógica

```kotlin
class TouchpadView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    var onTouchRaw: ((RawTouch) -> Unit)? = null

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val t = event.eventTime   // monotônico — correto para gestos
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN  -> { onTouchRaw?.invoke(RawTouch.Down(event.x, event.y, t)); performClick() }
            MotionEvent.ACTION_MOVE  -> onTouchRaw?.invoke(RawTouch.Move(event.x, event.y, t))
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> onTouchRaw?.invoke(RawTouch.Up(event.x, event.y, t))
        }
        return true
    }

    override fun performClick(): Boolean { super.performClick(); return true }
}
```

### TouchpadViewModel

```kotlin
data class TouchpadState(
    val mode: TouchpadMode     = TouchpadMode.CURSOR,
    val sensitivity: Float     = 1.5f,
    val isDispatching: Boolean = false
)

class TouchpadViewModel(
    private val dispatcher: IrCommandDispatcher,
    private val prefs: AppPreferences,
    private val density: Float          // injetado pelo Fragment
) : ViewModel() {

    private val _state = MutableStateFlow(TouchpadState(sensitivity = prefs.touchpadSensitivity))
    val state: StateFlow<TouchpadState> = _state.asStateFlow()

    // GestureCalculator é propriedade interna — ninguém de fora segura referência
    private var calculator = buildCalculator()

    fun onTouch(touch: RawTouch) {
        val event: GestureEvent? = when (touch) {
            is RawTouch.Down -> { calculator.onDown(touch.x, touch.y, touch.timeMs); null }
            is RawTouch.Move -> calculator.onMove(touch.x, touch.y, touch.timeMs)
            is RawTouch.Up   -> calculator.onUp(touch.x, touch.y, touch.timeMs)
        }
        event?.let(::handleGesture)
    }

    fun onButtonTap(key: CommandKey) = dispatcher.sendOnce(key)

    fun setMode(mode: TouchpadMode) {
        _state.update { it.copy(mode = mode) }
        calculator = buildCalculator()
    }

    override fun onCleared() = dispatcher.stop()

    private fun handleGesture(event: GestureEvent) = when (event) {
        is GestureEvent.Tap     -> { dispatcher.sendOnce(CommandKey.OK); _state.update { it.copy(isDispatching = false) } }
        is GestureEvent.Drag    -> { dispatcher.start(event.direction, event.intervalMs); _state.update { it.copy(isDispatching = true) } }
        GestureEvent.Release    -> { dispatcher.stop(); _state.update { it.copy(isDispatching = false) } }
    }

    private fun buildCalculator() = GestureCalculator(
        sensitivity      = _state.value.sensitivity,
        mode             = _state.value.mode,
        deadZonePx       = GestureCalculator.DEAD_ZONE_DP        * density,
        tapMaxDistancePx = GestureCalculator.TAP_MAX_DISTANCE_DP * density
    )
}
```

### Layout fragment_touchpad.xml

```
LinearLayout vertical
├── TouchpadView (weight=1)          ← área de gesto, ocupa todo espaço disponível
└── LinearLayout horizontal (56dp)   ← barra fixa inferior
    ├── Button id=btn_back
    ├── Button id=btn_home
    └── Button id=btn_menu
```

### Toggle no RemoteActivity

```kotlin
// RemoteViewModel.kt
enum class ViewMode { DPAD, TOUCHPAD }

data class RemoteState(
    val brand: Brand,
    val viewMode: ViewMode = ViewMode.DPAD
)

fun toggleViewMode() {
    val next = if (_state.value.viewMode == ViewMode.DPAD) ViewMode.TOUCHPAD else ViewMode.DPAD
    prefs.lastViewMode = next
    _state.update { it.copy(viewMode = next) }
}

// RemoteActivity.kt
viewModel.state
    .map { it.viewMode }
    .distinctUntilChanged()              // não recria fragment a cada emissão de state
    .onEach { mode ->
        val fragment = when (mode) {
            ViewMode.DPAD     -> DpadFragment()
            ViewMode.TOUCHPAD -> TouchpadFragment()
        }
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            // sem addToBackStack — voltar fecha o Remote inteiro (decisão consciente)
            .commit()
        toggleButton.isChecked = (mode == ViewMode.TOUCHPAD)
    }
    .launchIn(lifecycleScope)
```

### Critérios de sucesso do Stage 10

- `GestureCalculator` tem 100% de cobertura em unit tests puros
- `ThrottledIrDispatcher` testado com `TestScope + advanceTimeBy`
- `TouchpadView` não importa nenhuma classe de `feature/` ou `core/model/GestureEvent`
- Toggle não recria fragment ao mudar outros campos do `RemoteState`
- Modo touchpad persiste entre sessões
- Barra BACK/HOME/MENU acessível sem sair do modo touchpad
- `./gradlew lint` zero warnings

---

## Stage 11 — GitHub Público + F-Droid

### Decisões

| Decisão | Escolha |
|---|---|
| Handle GitHub | `ruamdev` |
| applicationId | `io.github.ruamdev.irremote` |
| release.yml | Não existe — F-Droid compila do zero |
| GitHub Secrets | Não necessários |
| featureGraphic | Sim — 1024×500 |
| Screenshots | 4 capturas reais no Poco X6 Pro, redimensionadas para 1080×2400 |

### Sequência de execução

```
1.  Criar conta GitHub com handle ruamdev
2a. Atualizar applicationId: "dev.ruam.irremote" → "io.github.ruamdev.irremote"
2b. Renomear packages Kotlin (Android Studio Refactor → Rename):
      app/src/main/java/dev/ruam/irremote/ → app/src/main/java/io/github/ruamdev/irremote/
    Verificar AndroidManifest.xml e todos os imports .kt
2c. ./gradlew assembleDebug deve compilar sem erro
3.  Verificar LICENSE: "or (at your option) any later version"?
      Sim → GPL-3.0-or-later | Não → GPL-3.0-only
4.  git update-index --chmod=+x gradlew
5.  Criar .github/workflows/ci.yml
6.  Criar fastlane/metadata/android/ (textos en-US + pt-BR)
7.  Criar CHANGELOG.md, CONTRIBUTING.md, atualizar README.md
8.  Criar repositório público github.com/ruamdev/universal-ir-remote
      Description: "Universal TV remote via IR blaster. Offline, no ads, no tracking. GPL-3.0."
      Topics: android, ir-remote, infrared, tv-remote, fdroid, open-source, kotlin, gpl-3
9.  git remote add origin https://github.com/ruamdev/universal-ir-remote
10. git push origin main
11. CI deve passar (até 3 iterações de ajuste — normal)
12. Tirar 4 screenshots no Poco X6 Pro + produzir icon 512×512 + featureGraphic 1024×500
      adb shell screencap -p /sdcard/screen.png && adb pull /sdcard/screen.png raw.png
      convert raw.png -resize 1080x2400 1_brand_selection.png   # ImageMagick
    Salvar em en-US/images/ e pt-BR/images/ (duplicar ambas as pastas)
13. git tag v1.0.0 && git push origin v1.0.0
14. Verificar CI verde na tag (Guard #4 ativa)
15. Fork gitlab.com/fdroid/fdroiddata
16. Criar metadata/io.github.ruamdev.irremote.yml
17. Abrir Merge Request — bot ~1–3 dias, revisão humana ~1–2 semanas
18. Após aprovação: descomentar badge F-Droid no README
```

### .github/workflows/ci.yml

```yaml
name: CI

on:
  push:
    branches: [ main ]
    tags: [ 'v*.*.*' ]
  pull_request:
    branches: [ main ]

jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
        with:
          fetch-depth: 0

      - uses: actions/setup-java@v4
        with:
          java-version: '17'
          distribution: 'temurin'

      - uses: gradle/actions/setup-gradle@v4

      - name: Build debug
        run: ./gradlew assembleDebug

      - name: Lint
        run: ./gradlew lint

      - name: Unit tests
        run: ./gradlew test

      - name: Guard 1 — feature/ não importa ConsumerIrManager
        run: |
          if grep -rq --include="*.kt" \
             "^import android.hardware.ConsumerIrManager" \
             app/src/main/java/io/github/ruamdev/irremote/feature/; then
            echo "VIOLAÇÃO: feature/ importou ConsumerIrManager — use IrTransport"
            grep -rn --include="*.kt" \
              "^import android.hardware.ConsumerIrManager" \
              app/src/main/java/io/github/ruamdev/irremote/feature/
            exit 1
          fi

      - name: Guard 2 — nenhum arquivo de chave commitado
        run: |
          if git ls-files | grep -E "\.(keystore|jks|p12|pem|key)$"; then
            echo "VIOLAÇÃO: arquivo de chave no repositório"
            exit 1
          fi

      - name: Guard 3 — sem dependências proprietárias
        run: |
          if grep -rq --include="build.gradle.kts" \
                      --include="build.gradle" \
                      --include="*.toml" \
             -E "com\.google\.(android\.gms|firebase|gms)|com\.huawei\.hms" .; then
            echo "VIOLAÇÃO: dependência proprietária — inelegível para F-Droid"
            grep -rn --include="build.gradle.kts" --include="build.gradle" \
              --include="*.toml" \
              -E "com\.google\.(android\.gms|firebase|gms)|com\.huawei\.hms" .
            exit 1
          fi

      - name: Guard 4 — tag e versionName consistentes
        if: startsWith(github.ref, 'refs/tags/v')
        run: |
          TAG_VERSION="${GITHUB_REF#refs/tags/v}"
          GRADLE_VERSION=$(grep -E 'versionName\s*=' app/build.gradle.kts \
            | head -1 | sed -E 's/.*"([^"]+)".*/\1/')
          if [ "$TAG_VERSION" != "$GRADLE_VERSION" ]; then
            echo "ERRO: tag v$TAG_VERSION ≠ versionName $GRADLE_VERSION"
            exit 1
          fi
```

### Metadata F-Droid

```yaml
# metadata/io.github.ruamdev.irremote.yml
# Submetido ao fork de gitlab.com/fdroid/fdroiddata

Categories:
  - Multimedia

License: GPL-3.0-only

AuthorName: Ruam Alexandre
AuthorEmail: ruamalexandre773@gmail.com
SourceCode: https://github.com/ruamdev/universal-ir-remote
IssueTracker: https://github.com/ruamdev/universal-ir-remote/issues
Changelog: https://github.com/ruamdev/universal-ir-remote/blob/main/CHANGELOG.md

AutoName: Universal IR Remote

RepoType: git
Repo: https://github.com/ruamdev/universal-ir-remote

Builds:
  - versionName: 1.0.0
    versionCode: 1
    commit: v1.0.0
    subdir: app
    gradle:
      - release

AutoUpdateMode: Version v%v
UpdateCheckMode: Tags ^v[0-9]+\.[0-9]+\.[0-9]+$
```

### Estrutura Fastlane

```
fastlane/metadata/android/
├── en-US/
│   ├── title.txt                    "Universal IR Remote"
│   ├── short_description.txt        < 80 chars
│   ├── full_description.txt         < 4000 chars
│   ├── changelogs/1.txt             < 500 chars
│   └── images/
│       ├── icon.png                 512×512
│       ├── featureGraphic.png       1024×500
│       └── phoneScreenshots/        1080×2400 PNG
│           ├── 1_brand_selection.png
│           ├── 2_dpad_remote.png
│           ├── 3_touchpad.png
│           └── 4_settings.png
└── pt-BR/
    ├── title.txt
    ├── short_description.txt
    ├── full_description.txt
    ├── changelogs/1.txt
    └── images/
        ├── icon.png                 ← duplicar (sem fallback ambíguo)
        ├── featureGraphic.png       ← duplicar
        └── phoneScreenshots/        ← mesmas 4 screenshots
```

### CONTRIBUTING.md — 5 contratos

1. `feature/` nunca importa `ConsumerIrManager` — usar `IrTransport` (Guard 1)
2. Toda string visível em `values/strings.xml` + `values-en/strings.xml`
3. Novos comandos IR: `CommandKey.kt` + JSONs das marcas afetadas
4. Nenhuma dependência proprietária — conferir Anti-Features list do F-Droid (Guard 3)
5. Tags SemVer estrito: `v1.0.0`, `v1.0.1` — sufixos `-rc`, `-beta` ignorados pelo F-Droid (Guard 4)

### Critérios de sucesso do Stage 11

- Handle GitHub `ruamdev` criado antes do primeiro push
- Nenhum arquivo `.kt` permanece sob `app/src/main/java/dev/ruam/`
- Todos os imports referenciam `io.github.ruamdev.irremote.*`
- `git ls-files | grep -E "\.(keystore|jks)"` retorna vazio
- CI passa com os 4 guards — incluindo Guard #4 na tag
- 4 screenshots + icon 512×512 + featureGraphic 1024×500 em ambas as pastas
- `fdroid lint metadata/io.github.ruamdev.irremote.yml` sem erros
- MR aberto no `fdroiddata` com bot de build passando
- Badge F-Droid comentada no README — descomenta após aprovação

---

## Resumo dos 3 stages

| Stage | Entrega | Pré-requisito |
|---|---|---|
| 9 | Refatoração + Settings + Bilíngue | Auditoria de código morto primeiro |
| 10 | Touchpad virtual IR dinâmico | Stage 9 concluído (Settings pronta) |
| 11 | GitHub público + F-Droid | Stage 9 + 10 concluídos + screenshots reais |
