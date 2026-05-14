# Universal IR Remote — Plano de Implementação (Stages 9–11)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Refatorar o app para arquitetura modular (feature-based, DI manual, sem código morto), adicionar touchpad virtual via IR dinâmico e publicar no F-Droid.

**Architecture:** Feature-based packages. `IrTransport` encapsula `ConsumerIrManager`. `GestureCalculator` puro/testável. `ThrottledIrDispatcher` com `Mutex+cancelAndJoin`. `AppCompatDelegate` para i18n. DI manual via `App.kt`.

**Tech Stack:** Kotlin 1.9, Gradle 8.7 KTS, minSdk 21, targetSdk 35, XML Views, StateFlow, coroutines, AppCompat

---

## Mapa de arquivos

### Arquivos criados

| Arquivo | Responsabilidade |
|---|---|
| `core/ir/IrTransport.kt` | Interface — contrato de envio IR |
| `core/ir/ConsumerIrTransport.kt` | Impl — wraps `ConsumerIrManager` |
| `core/repository/IrCodeRepository.kt` | Interface — busca de comandos IR |
| `core/repository/JsonIrCodeRepository.kt` | Impl — lê assets, ConcurrentHashMap |
| `core/repository/BrandNotFoundException.kt` | Exceção de domínio |
| `core/model/Brand.kt` | Enum de marcas |
| `core/model/IrCommand.kt` | Data class com `List<Int>` |
| `core/model/CommandKey.kt` | Enum de funções IR |
| `core/model/AppLanguage.kt` | Enum de idiomas |
| `core/model/ViewMode.kt` | Enum DPAD/TOUCHPAD |
| `core/model/RawTouch.kt` | Sealed class emitida pela View |
| `core/model/GestureEvent.kt` | Sealed class de gestos interpretados |
| `core/model/TouchpadMode.kt` | Enum CURSOR/SCROLL |
| `core/prefs/AppPreferences.kt` | Interface — persistência unificada |
| `core/prefs/SharedAppPreferences.kt` | Impl — SharedPreferences |
| `App.kt` | DI manual + `Context.app` extension |
| `feature/brand/BrandActivity.kt` | Seleção de marca (migração) |
| `feature/brand/BrandViewModel.kt` | VM de seleção (migração) |
| `feature/remote/RemoteActivity.kt` | Controle remoto + toggle (migração) |
| `feature/remote/RemoteViewModel.kt` | VM com StateFlow + toggle (migração) |
| `feature/remote/RemoteState.kt` | Data class de estado |
| `feature/remote/DpadFragment.kt` | Extração dos botões d-pad |
| `feature/touchpad/TouchpadFragment.kt` | Fragment de touchpad |
| `feature/touchpad/TouchpadViewModel.kt` | VM do touchpad |
| `feature/touchpad/TouchpadState.kt` | Data class de estado |
| `feature/touchpad/view/TouchpadView.kt` | View que emite RawTouch |
| `feature/touchpad/gesture/GestureCalculator.kt` | Lógica pura, zero Android |
| `feature/touchpad/dispatcher/IrCommandDispatcher.kt` | Interface de disparo |
| `feature/touchpad/dispatcher/ThrottledIrDispatcher.kt` | Impl com Mutex |
| `feature/settings/SettingsActivity.kt` | Tela de configurações |
| `feature/settings/SettingsViewModel.kt` | VM de configurações |
| `feature/settings/SettingsState.kt` | Data class de estado |
| `.github/workflows/ci.yml` | CI com 4 guards |
| `fastlane/metadata/android/en-US/title.txt` | Metadata F-Droid EN |
| `fastlane/metadata/android/en-US/short_description.txt` | Descrição curta EN |
| `fastlane/metadata/android/en-US/full_description.txt` | Descrição longa EN |
| `fastlane/metadata/android/en-US/changelogs/1.txt` | Changelog v1.0.0 EN |
| `fastlane/metadata/android/pt-BR/title.txt` | Metadata F-Droid PT-BR |
| `fastlane/metadata/android/pt-BR/short_description.txt` | Descrição curta PT-BR |
| `fastlane/metadata/android/pt-BR/full_description.txt` | Descrição longa PT-BR |
| `fastlane/metadata/android/pt-BR/changelogs/1.txt` | Changelog v1.0.0 PT-BR |
| `CHANGELOG.md` | Histórico de versões |
| `CONTRIBUTING.md` | 5 contratos de contribuição |
| `app/src/main/res/values-en/strings.xml` | Strings em inglês |

### Arquivos modificados

| Arquivo | Mudança |
|---|---|
| `app/build.gradle.kts` | applicationId, namespace, signing condicional |
| `AndroidManifest.xml` | package rename |
| `app/src/main/res/values/strings.xml` | Chaves PT-BR faltando adicionadas |
| `README.md` | Atualizado com badge F-Droid (comentada) |

### Arquivos deletados (Stage 9)

- `ir/IrCode.kt` — substituído por `IrCommand.kt`
- `ir/IrManager.kt` — substituído por `ConsumerIrTransport.kt`
- `ir/IrCodeRepository.kt` — substituído por `JsonIrCodeRepository.kt`
- `data/BrandPreferences.kt` — subsumed em `SharedAppPreferences.kt`
- `ui/viewmodel/MainViewModel.kt` — avaliar na auditoria
- `ui/viewmodel/RemoteViewModel.kt` — substituído em `feature/remote/`
- `ui/MainActivity.kt` → migrado para `feature/brand/BrandActivity.kt`
- `ui/RemoteActivity.kt` → migrado para `feature/remote/RemoteActivity.kt`
- `ui/IrTestActivity.kt` → migrado para `feature/remote/IrTestActivity.kt`
- `ui/NoIrActivity.kt` → migrado para `feature/brand/NoIrActivity.kt`

---

## Stage 9 — Refatoração + Settings + Bilíngue

### Task 1: Auditoria de código morto

**Files:**
- Audit: todos os `.kt` em `app/src/main/kotlin/dev/ruam/irremote/`
- Audit: `app/src/main/res/values/strings.xml`

- [ ] **Step 1: Rodar lint baseline**

```bash
cd C:/Users/Ruam/Documents/universal-ir-remote
./gradlew lint 2>&1 | tee lint-before.txt
```

Expected: lista de warnings — anote quantos existem.

- [ ] **Step 2: Identificar strings mortas**

Abrir `strings.xml` e verificar se as chaves abaixo têm referência em `.kt` ou `.xml`:

```bash
# Para cada chave suspeita, procurar uso:
grep -rn "stage_status\|ir_status_" app/src/main/
```

Se retornar vazio → a chave é morta → deletar de `strings.xml`.

- [ ] **Step 3: Identificar imports não usados**

No Android Studio: Analyze → Inspect Code → selecionar "Unused imports" e "Unused declarations". Anotar todos.

- [ ] **Step 4: Identificar TODOs sem dono**

```bash
grep -rn "TODO\|FIXME\|HACK\|XXX" app/src/main/kotlin/
```

Para cada um: ou resolve agora ou abre issue no README (arquivo `ISSUES-PENDING.txt` temporário).

- [ ] **Step 5: Commit da auditoria**

```bash
git add -A
git commit -m "chore: audit — remove dead strings and unused imports pre-refactor"
```

---

### Task 2: Criar estrutura de diretórios nova

**Files:**
- Create directories (sem código ainda)

- [ ] **Step 1: Criar árvore de pacotes**

```bash
BASE=app/src/main/kotlin/dev/ruam/irremote
mkdir -p $BASE/core/ir
mkdir -p $BASE/core/repository
mkdir -p $BASE/core/model
mkdir -p $BASE/core/prefs
mkdir -p $BASE/feature/brand
mkdir -p $BASE/feature/remote
mkdir -p $BASE/feature/touchpad/view
mkdir -p $BASE/feature/touchpad/gesture
mkdir -p $BASE/feature/touchpad/dispatcher
mkdir -p $BASE/feature/settings
mkdir -p $BASE/util
```

- [ ] **Step 2: Verificar estrutura**

```bash
find $BASE -type d | sort
```

Expected: todas as 14 pastas listadas acima.

---

### Task 3: Modelos de domínio core

**Files:**
- Create: `core/model/Brand.kt`
- Create: `core/model/CommandKey.kt`
- Create: `core/model/IrCommand.kt`
- Create: `core/model/AppLanguage.kt`
- Create: `core/model/ViewMode.kt`

- [ ] **Step 1: Brand.kt**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/core/model/Brand.kt
package dev.ruam.irremote.core.model

enum class Brand(val displayName: String) {
    SAMSUNG("Samsung"),
    LG("LG"),
    SONY("Sony"),
    TCL("TCL"),
    PHILIPS("Philips"),
    PHILCO("Philco"),
    AOC("AOC")
}
```

- [ ] **Step 2: CommandKey.kt**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/core/model/CommandKey.kt
package dev.ruam.irremote.core.model

enum class CommandKey {
    POWER,
    VOL_UP, VOL_DOWN, MUTE,
    CH_UP, CH_DOWN,
    OK, BACK, HOME, MENU,
    NAV_UP, NAV_DOWN, NAV_LEFT, NAV_RIGHT,
    INPUT, INFO
}
```

- [ ] **Step 3: IrCommand.kt**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/core/model/IrCommand.kt
package dev.ruam.irremote.core.model

/**
 * List<Int> (não IntArray) garante equals/hashCode estrutural correto em data class.
 * Converter com toIntArray() apenas no momento de transmitir via ConsumerIrManager.
 */
data class IrCommand(
    val key: CommandKey,
    val frequency: Int,
    val pattern: List<Int>
)
```

- [ ] **Step 4: AppLanguage.kt**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/core/model/AppLanguage.kt
package dev.ruam.irremote.core.model

enum class AppLanguage(val code: String, val displayName: String) {
    PORTUGUESE("pt", "Português"),
    ENGLISH("en", "English")
}
```

- [ ] **Step 5: ViewMode.kt**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/core/model/ViewMode.kt
package dev.ruam.irremote.core.model

enum class ViewMode { DPAD, TOUCHPAD }
```

- [ ] **Step 6: Compilar para verificar**

```bash
./gradlew compileDebugKotlin 2>&1 | grep -E "error:|warning:"
```

Expected: zero erros.

---

### Task 4: Interface IrTransport + BrandNotFoundException

**Files:**
- Create: `core/ir/IrTransport.kt`
- Create: `core/repository/BrandNotFoundException.kt`

- [ ] **Step 1: IrTransport.kt**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/core/ir/IrTransport.kt
package dev.ruam.irremote.core.ir

import dev.ruam.irremote.core.model.IrCommand

interface IrTransport {
    fun isAvailable(): Boolean
    fun send(command: IrCommand)

    /**
     * Verifica se o hardware suporta a frequência dada.
     * Retorna false também quando [isAvailable] é false — sempre cheque
     * disponibilidade primeiro se precisar diferenciar "sem IR" de "frequência inválida".
     */
    fun supports(frequency: Int): Boolean
}
```

- [ ] **Step 2: BrandNotFoundException.kt**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/core/repository/BrandNotFoundException.kt
package dev.ruam.irremote.core.repository

import dev.ruam.irremote.core.model.Brand

class BrandNotFoundException(brand: Brand) :
    Exception("Arquivo de códigos IR não encontrado para: ${brand.name.lowercase()}.json")
```

---

### Task 5: Interface IrCodeRepository

**Files:**
- Create: `core/repository/IrCodeRepository.kt`

- [ ] **Step 1: Escrever a interface com suporte a multi-set**

O app atual suporta `samsung.json` … `samsung_14.json`. O parâmetro `setIndex` preserva esse comportamento no novo contrato.

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/core/repository/IrCodeRepository.kt
package dev.ruam.irremote.core.repository

import dev.ruam.irremote.core.model.Brand
import dev.ruam.irremote.core.model.CommandKey
import dev.ruam.irremote.core.model.IrCommand

/**
 * Implementações devem ser thread-safe.
 * [JsonIrCodeRepository] usa [ConcurrentHashMap] para garantir isso.
 *
 * Suporte a multi-set: cada marca pode ter múltiplos conjuntos de códigos
 * (samsung.json = set 0, samsung_1.json = set 1, …).
 * O usuário confirma qual set funciona no IrTestActivity; o índice é
 * salvo em [dev.ruam.irremote.core.prefs.AppPreferences].
 */
interface IrCodeRepository {
    fun getCommands(brand: Brand, setIndex: Int = 0): Map<CommandKey, IrCommand>
    fun getCommand(brand: Brand, key: CommandKey, setIndex: Int = 0): IrCommand?
    fun getSupportedBrands(): List<Brand>

    /**
     * Retorna quantos conjuntos existem para a marca.
     * brand.json = set 0; brand_1.json = set 1, etc.
     * Retorna 0 se nenhum arquivo existir para a marca.
     */
    fun getCodeSetCount(brand: Brand): Int
}
```

---

### Task 6: Interface AppPreferences

**Files:**
- Create: `core/prefs/AppPreferences.kt`

- [ ] **Step 1: Escrever a interface preservando codeSetIndex e isConfirmed**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/core/prefs/AppPreferences.kt
package dev.ruam.irremote.core.prefs

import dev.ruam.irremote.core.model.AppLanguage
import dev.ruam.irremote.core.model.Brand
import dev.ruam.irremote.core.model.ViewMode

interface AppPreferences {
    var selectedBrand: Brand?
    var language: AppLanguage
    /**
     * Configurável na SettingsActivity (Stage 9).
     * Consumido pelo TouchpadFragment (Stage 10).
     */
    var touchpadSensitivity: Float
    var lastViewMode: ViewMode

    /** Índice do conjunto de códigos IR que o usuário confirmou no IrTestActivity. */
    fun getCodeSetIndex(brand: Brand): Int
    fun setCodeSetIndex(brand: Brand, index: Int)

    /** True se o usuário já confirmou que este conjunto funciona para a marca. */
    fun isConfirmed(brand: Brand): Boolean
    fun setConfirmed(brand: Brand)
}
```

---

### Task 7: ConsumerIrTransport

**Files:**
- Create: `core/ir/ConsumerIrTransport.kt`

- [ ] **Step 1: Escrever a implementação**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/core/ir/ConsumerIrTransport.kt
package dev.ruam.irremote.core.ir

import android.content.Context
import android.hardware.ConsumerIrManager
import android.util.Log
import dev.ruam.irremote.core.model.IrCommand

class ConsumerIrTransport(context: Context) : IrTransport {

    companion object { private const val TAG = "ConsumerIrTransport" }

    private val manager =
        context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager

    override fun isAvailable(): Boolean = manager?.hasIrEmitter() == true

    override fun send(command: IrCommand) {
        if (!isAvailable()) return
        val arr = command.pattern.toIntArray()
        Log.d(TAG, "send key=${command.key} freq=${command.frequency} len=${arr.size}")
        try {
            manager?.transmit(command.frequency, arr)
        } catch (e: Exception) {
            Log.e(TAG, "transmit error: ${e.message}")
            // Erro de hardware — não propaga; UI não deve travar por falha IR
        }
    }

    override fun supports(frequency: Int): Boolean =
        manager?.carrierFrequencies
            ?.any { frequency in it.minFrequency..it.maxFrequency } == true
}
```

---

### Task 8: JsonIrCodeRepository

**Files:**
- Create: `core/repository/JsonIrCodeRepository.kt`

O JSON existente usa nomes de função em string ("power", "vol_up", "up"…). Este repositório mapeia para `CommandKey`.

- [ ] **Step 1: Escrever a implementação com cache e multi-set**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/core/repository/JsonIrCodeRepository.kt
package dev.ruam.irremote.core.repository

import android.content.res.AssetManager
import dev.ruam.irremote.core.model.Brand
import dev.ruam.irremote.core.model.CommandKey
import dev.ruam.irremote.core.model.IrCommand
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

class JsonIrCodeRepository(private val assets: AssetManager) : IrCodeRepository {

    // Chave do cache: "samsung_0", "samsung_1", etc.
    private val cache = ConcurrentHashMap<String, Map<CommandKey, IrCommand>>()

    override fun getCommands(brand: Brand, setIndex: Int): Map<CommandKey, IrCommand> {
        val cacheKey = "${brand.name}_$setIndex"
        return cache.getOrPut(cacheKey) { loadFromAssets(brand, setIndex) }
    }

    override fun getCommand(brand: Brand, key: CommandKey, setIndex: Int): IrCommand? =
        getCommands(brand, setIndex)[key]

    override fun getSupportedBrands(): List<Brand> = Brand.entries.toList()

    override fun getCodeSetCount(brand: Brand): Int {
        val files = try {
            assets.list("ir_codes") ?: return 0
        } catch (e: Exception) {
            return 0
        }
        if (!files.contains("${brand.name.lowercase()}.json")) return 0
        var count = 1
        while (files.contains("${brand.name.lowercase()}_$count.json")) count++
        return count
    }

    private fun assetFileFor(brand: Brand, setIndex: Int): String {
        val base = brand.name.lowercase()
        return if (setIndex == 0) "$base.json" else "${base}_$setIndex.json"
    }

    private fun loadFromAssets(brand: Brand, setIndex: Int): Map<CommandKey, IrCommand> {
        val fileName = assetFileFor(brand, setIndex)
        val json = try {
            assets.open("ir_codes/$fileName").bufferedReader().use { it.readText() }
        } catch (e: Exception) {
            throw BrandNotFoundException(brand)
        }

        val root = JSONObject(json)
        val frequency = root.getInt("frequency")
        val codesArray = root.getJSONArray("codes")

        val result = mutableMapOf<CommandKey, IrCommand>()
        for (i in 0 until codesArray.length()) {
            val obj = codesArray.getJSONObject(i)
            val key = parseCommandKey(obj.getString("function")) ?: continue
            val patternArr = obj.getJSONArray("pattern")
            val pattern = List(patternArr.length()) { j -> patternArr.getInt(j) }
            result[key] = IrCommand(key = key, frequency = frequency, pattern = pattern)
        }
        return result
    }

    private fun parseCommandKey(function: String): CommandKey? = when (function) {
        "power"     -> CommandKey.POWER
        "vol_up"    -> CommandKey.VOL_UP
        "vol_down"  -> CommandKey.VOL_DOWN
        "mute"      -> CommandKey.MUTE
        "ch_up"     -> CommandKey.CH_UP
        "ch_down"   -> CommandKey.CH_DOWN
        "ok"        -> CommandKey.OK
        "back"      -> CommandKey.BACK
        "home"      -> CommandKey.HOME
        "menu"      -> CommandKey.MENU
        "up"        -> CommandKey.NAV_UP
        "down"      -> CommandKey.NAV_DOWN
        "left"      -> CommandKey.NAV_LEFT
        "right"     -> CommandKey.NAV_RIGHT
        "input"     -> CommandKey.INPUT
        "info"      -> CommandKey.INFO
        else        -> null  // função desconhecida — ignora silenciosamente
    }
}
```

---

### Task 9: SharedAppPreferences

**Files:**
- Create: `core/prefs/SharedAppPreferences.kt`

- [ ] **Step 1: Escrever a implementação preservando todas as chaves de BrandPreferences**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/core/prefs/SharedAppPreferences.kt
package dev.ruam.irremote.core.prefs

import android.content.Context
import androidx.core.content.edit
import dev.ruam.irremote.core.model.AppLanguage
import dev.ruam.irremote.core.model.Brand
import dev.ruam.irremote.core.model.ViewMode

class SharedAppPreferences(context: Context) : AppPreferences {

    private val prefs = context.getSharedPreferences("ir_remote_prefs", Context.MODE_PRIVATE)

    override var selectedBrand: Brand?
        get() = prefs.getString("last_brand", null)?.let { runCatching { Brand.valueOf(it.uppercase()) }.getOrNull() }
        set(value) = prefs.edit { putString("last_brand", value?.name) }

    override var language: AppLanguage
        get() {
            val code = prefs.getString("language", AppLanguage.PORTUGUESE.code)
            return AppLanguage.entries.firstOrNull { it.code == code } ?: AppLanguage.PORTUGUESE
        }
        set(value) = prefs.edit { putString("language", value.code) }

    override var touchpadSensitivity: Float
        get() = prefs.getFloat("touchpad_sensitivity", 1.5f)
        set(value) = prefs.edit { putFloat("touchpad_sensitivity", value) }

    override var lastViewMode: ViewMode
        get() {
            val name = prefs.getString("view_mode", ViewMode.DPAD.name)
            return runCatching { ViewMode.valueOf(name!!) }.getOrDefault(ViewMode.DPAD)
        }
        set(value) = prefs.edit { putString("view_mode", value.name) }

    override fun getCodeSetIndex(brand: Brand): Int =
        prefs.getInt("codeset_${brand.name.lowercase()}", 0)

    override fun setCodeSetIndex(brand: Brand, index: Int) =
        prefs.edit { putInt("codeset_${brand.name.lowercase()}", index) }

    override fun isConfirmed(brand: Brand): Boolean =
        prefs.getBoolean("confirmed_${brand.name.lowercase()}", false)

    override fun setConfirmed(brand: Brand) =
        prefs.edit { putBoolean("confirmed_${brand.name.lowercase()}", true) }
}
```

**Nota:** As chaves de SharedPreferences (`"last_brand"`, `"codeset_*"`, `"confirmed_*"`) são idênticas às de `BrandPreferences`. Usuários não perdem dados ao atualizar.

---

### Task 10: App.kt + Context.app

**Files:**
- Create: `App.kt` (raiz do pacote)
- Modify: `AndroidManifest.xml` — registrar `App`

- [ ] **Step 1: Escrever App.kt**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/App.kt
package dev.ruam.irremote

import android.app.Application
import android.content.Context
import dev.ruam.irremote.core.ir.ConsumerIrTransport
import dev.ruam.irremote.core.ir.IrTransport
import dev.ruam.irremote.core.prefs.AppPreferences
import dev.ruam.irremote.core.prefs.SharedAppPreferences
import dev.ruam.irremote.core.repository.IrCodeRepository
import dev.ruam.irremote.core.repository.JsonIrCodeRepository

class App : Application() {
    val irTransport: IrTransport by lazy { ConsumerIrTransport(this) }
    val irRepository: IrCodeRepository by lazy { JsonIrCodeRepository(assets) }
    val appPreferences: AppPreferences by lazy { SharedAppPreferences(this) }
}

val Context.app: App get() = applicationContext as App
```

- [ ] **Step 2: Registrar em AndroidManifest.xml**

Adicionar `android:name=".App"` na tag `<application>`:

```xml
<application
    android:name=".App"
    ... >
```

- [ ] **Step 3: Compilar**

```bash
./gradlew assembleDebug 2>&1 | grep -E "error:|BUILD"
```

Expected: `BUILD SUCCESSFUL`

- [ ] **Step 4: Commit**

```bash
git add app/src/main/kotlin/dev/ruam/irremote/core/ \
        app/src/main/kotlin/dev/ruam/irremote/App.kt \
        app/src/main/AndroidManifest.xml
git commit -m "feat(core): add IrTransport, IrCodeRepository, AppPreferences + DI via App.kt"
```

---

### Task 11: SettingsActivity + SettingsViewModel

**Files:**
- Create: `feature/settings/SettingsState.kt`
- Create: `feature/settings/SettingsViewModel.kt`
- Create: `feature/settings/SettingsActivity.kt`
- Create: `res/layout/activity_settings.xml`
- Modify: `AndroidManifest.xml` — registrar `SettingsActivity`

- [ ] **Step 1: SettingsState.kt**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/feature/settings/SettingsState.kt
package dev.ruam.irremote.feature.settings

import dev.ruam.irremote.core.model.AppLanguage

data class SettingsState(
    val currentLanguage: AppLanguage,
    val touchpadSensitivity: Float,
    val availableLanguages: List<AppLanguage> = AppLanguage.entries
)
```

- [ ] **Step 2: SettingsViewModel.kt**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/feature/settings/SettingsViewModel.kt
package dev.ruam.irremote.feature.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import dev.ruam.irremote.core.model.AppLanguage
import dev.ruam.irremote.core.prefs.AppPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SettingsViewModel(private val prefs: AppPreferences) : ViewModel() {

    private val _state = MutableStateFlow(
        SettingsState(
            currentLanguage = prefs.language,
            touchpadSensitivity = prefs.touchpadSensitivity
        )
    )
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    fun setLanguage(language: AppLanguage) {
        prefs.language = language
        AppCompatDelegate.setApplicationLocales(
            LocaleListCompat.forLanguageTags(language.code)
        )
        // Android recria Activities automaticamente — sem FLAG_ACTIVITY_CLEAR_TASK
        _state.update { it.copy(currentLanguage = language) }
    }

    fun setSensitivity(value: Float) {
        prefs.touchpadSensitivity = value
        _state.update { it.copy(touchpadSensitivity = value) }
    }

    class Factory(private val prefs: AppPreferences) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SettingsViewModel(prefs) as T
    }
}
```

- [ ] **Step 3: activity_settings.xml**

```xml
<!-- app/src/main/res/layout/activity_settings.xml -->
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:padding="16dp">

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="@string/label_language"
        android:textAppearance="?attr/textAppearanceTitleMedium" />

    <RadioGroup
        android:id="@+id/rg_language"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="8dp">

        <RadioButton
            android:id="@+id/rb_portuguese"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="Português" />

        <RadioButton
            android:id="@+id/rb_english"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="English" />
    </RadioGroup>

    <TextView
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="24dp"
        android:text="@string/label_touchpad_sensitivity"
        android:textAppearance="?attr/textAppearanceTitleMedium" />

    <SeekBar
        android:id="@+id/seekbar_sensitivity"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="8dp"
        android:max="30"
        android:progress="15" />

</LinearLayout>
```

- [ ] **Step 4: SettingsActivity.kt**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/feature/settings/SettingsActivity.kt
package dev.ruam.irremote.feature.settings

import android.os.Bundle
import android.widget.RadioGroup
import android.widget.SeekBar
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import dev.ruam.irremote.R
import dev.ruam.irremote.app
import dev.ruam.irremote.core.model.AppLanguage
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class SettingsActivity : AppCompatActivity() {

    private val viewModel: SettingsViewModel by viewModels {
        SettingsViewModel.Factory(app.appPreferences)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val rgLanguage = findViewById<RadioGroup>(R.id.rg_language)
        val seekSensitivity = findViewById<SeekBar>(R.id.seekbar_sensitivity)

        viewModel.state.onEach { state ->
            rgLanguage.check(
                if (state.currentLanguage == AppLanguage.PORTUGUESE) R.id.rb_portuguese
                else R.id.rb_english
            )
            // SeekBar: 0-30 mapeado para 0.5-3.5 (step 0.1)
            seekSensitivity.progress = ((state.touchpadSensitivity - 0.5f) * 10).toInt()
        }.launchIn(lifecycleScope)

        rgLanguage.setOnCheckedChangeListener { _, checkedId ->
            val lang = if (checkedId == R.id.rb_portuguese) AppLanguage.PORTUGUESE
                       else AppLanguage.ENGLISH
            viewModel.setLanguage(lang)
        }

        seekSensitivity.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser) viewModel.setSensitivity(0.5f + progress * 0.1f)
            }
            override fun onStartTrackingTouch(sb: SeekBar) = Unit
            override fun onStopTrackingTouch(sb: SeekBar) = Unit
        })
    }
}
```

- [ ] **Step 5: Registrar em AndroidManifest.xml**

```xml
<activity android:name=".feature.settings.SettingsActivity" />
```

- [ ] **Step 6: Compilar**

```bash
./gradlew assembleDebug 2>&1 | grep -E "error:|BUILD"
```

Expected: `BUILD SUCCESSFUL`

---

### Task 12: Migrar RemoteViewModel para StateFlow + Factory

**Files:**
- Create: `feature/remote/RemoteState.kt`
- Create: `feature/remote/RemoteViewModel.kt` (novo, no novo pacote)
- Note: o antigo `ui/viewmodel/RemoteViewModel.kt` será deletado na Task 15

- [ ] **Step 1: RemoteState.kt**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/feature/remote/RemoteState.kt
package dev.ruam.irremote.feature.remote

import dev.ruam.irremote.core.model.Brand
import dev.ruam.irremote.core.model.ViewMode

data class RemoteState(
    val brand: Brand,
    val viewMode: ViewMode = ViewMode.DPAD
)
```

- [ ] **Step 2: RemoteViewModel.kt**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/feature/remote/RemoteViewModel.kt
package dev.ruam.irremote.feature.remote

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import dev.ruam.irremote.core.ir.IrTransport
import dev.ruam.irremote.core.model.Brand
import dev.ruam.irremote.core.model.CommandKey
import dev.ruam.irremote.core.model.ViewMode
import dev.ruam.irremote.core.prefs.AppPreferences
import dev.ruam.irremote.core.repository.IrCodeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class RemoteViewModel(
    private val transport: IrTransport,
    private val repository: IrCodeRepository,
    private val prefs: AppPreferences,
    brand: Brand
) : ViewModel() {

    private val _state = MutableStateFlow(RemoteState(brand = brand, viewMode = prefs.lastViewMode))
    val state: StateFlow<RemoteState> = _state.asStateFlow()

    fun sendCommand(key: CommandKey) {
        val brand = _state.value.brand
        val setIndex = prefs.getCodeSetIndex(brand)
        val command = repository.getCommand(brand, key, setIndex) ?: return
        if (!transport.supports(command.frequency)) return
        transport.send(command)
    }

    fun toggleViewMode() {
        val next = if (_state.value.viewMode == ViewMode.DPAD) ViewMode.TOUCHPAD else ViewMode.DPAD
        prefs.lastViewMode = next
        _state.update { it.copy(viewMode = next) }
    }

    class Factory(
        private val transport: IrTransport,
        private val repository: IrCodeRepository,
        private val prefs: AppPreferences,
        private val brand: Brand
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            RemoteViewModel(transport, repository, prefs, brand) as T
    }
}
```

---

### Task 13: Migrar Activities para novo pacote

**Files:**
- Create: `feature/brand/BrandActivity.kt` (ex-`ui/MainActivity.kt`)
- Create: `feature/brand/NoIrActivity.kt` (ex-`ui/NoIrActivity.kt`)
- Create: `feature/remote/RemoteActivity.kt` (ex-`ui/RemoteActivity.kt`, com toggle preparado)
- Create: `feature/remote/IrTestActivity.kt` (ex-`ui/IrTestActivity.kt`)

- [ ] **Step 1: Mover e atualizar package declarations**

Para cada arquivo, copiar o conteúdo para o novo caminho e:
1. Alterar `package dev.ruam.irremote.ui` → `package dev.ruam.irremote.feature.brand` (ou `.remote`)
2. Corrigir imports que referenciam `dev.ruam.irremote.ui.*`
3. Substituir `BrandPreferences` por `app.appPreferences`
4. Substituir `IrManager` por `app.irTransport`
5. Substituir `IrCodeRepository` (old) por `app.irRepository`

- [ ] **Step 2: RemoteActivity — adicionar stub de toggle para Stage 10**

Adicionar um `ToggleButton` no layout (ou `MaterialButton` com `android:checkable="true"`) com id `btn_toggle_mode`. Por ora, o click não faz nada além de chamar `viewModel.toggleViewMode()`. Os fragments serão conectados na Task 25.

- [ ] **Step 3: Atualizar AndroidManifest.xml**

Remover referências a `dev.ruam.irremote.ui.*` e substituir por `dev.ruam.irremote.feature.*`.

- [ ] **Step 4: Compilar**

```bash
./gradlew assembleDebug 2>&1 | grep -E "error:|BUILD"
```

Expected: `BUILD SUCCESSFUL`

---

### Task 14: Strings bilíngues

**Files:**
- Create: `app/src/main/res/values-en/strings.xml`
- Modify: `app/src/main/res/values/strings.xml` — adicionar chaves faltando

- [ ] **Step 1: Adicionar chaves faltando ao PT-BR (values/strings.xml)**

Abrir `values/strings.xml` e adicionar (se não existirem):

```xml
<!-- Settings -->
<string name="title_settings">Configurações</string>
<string name="label_language">Idioma</string>
<string name="label_touchpad_sensitivity">Sensibilidade do touchpad</string>

<!-- Remote toggle -->
<string name="action_change_tv">Trocar TV</string>
<string name="action_touchpad_mode">Modo Touchpad</string>
<string name="action_dpad_mode">Modo Botões</string>

<!-- Brand selection -->
<string name="title_remote">Controle Remoto</string>
<string name="subtitle_select_brand_en">Selecione a marca da sua TV para começar</string>

<!-- Accessibility -->
<string name="cd_brand_button">Selecionar %s</string>
```

- [ ] **Step 2: Criar values-en/strings.xml**

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <string name="app_name">Universal IR Remote</string>

    <!-- Brand selection -->
    <string name="title_select_brand">Choose your TV</string>
    <string name="subtitle_select_brand">Select your TV brand to start</string>

    <!-- Brands -->
    <string name="brand_lg">LG</string>
    <string name="brand_samsung">Samsung</string>
    <string name="brand_tcl">TCL</string>
    <string name="brand_aoc">AOC</string>
    <string name="brand_philips">Philips</string>
    <string name="brand_philco">Philco</string>
    <string name="brand_sony">Sony</string>

    <!-- Accessibility -->
    <string name="brand_lg_desc">Select LG brand</string>
    <string name="brand_samsung_desc">Select Samsung brand</string>
    <string name="brand_tcl_desc">Select TCL brand</string>
    <string name="brand_aoc_desc">Select AOC brand</string>
    <string name="brand_philips_desc">Select Philips brand</string>
    <string name="brand_philco_desc">Select Philco brand</string>
    <string name="brand_sony_desc">Select Sony brand</string>
    <string name="cd_brand_button">Select %s</string>

    <!-- IR buttons -->
    <string name="btn_power">Power</string>
    <string name="btn_vol_up">Vol +</string>
    <string name="btn_vol_down">Vol -</string>
    <string name="btn_mute">Mute</string>
    <string name="btn_ch_up">Ch +</string>
    <string name="btn_ch_down">Ch -</string>
    <string name="btn_ok">OK</string>
    <string name="btn_back">Back</string>
    <string name="btn_home">Home</string>
    <string name="btn_menu">Menu</string>
    <string name="btn_input">Input\nHDMI · AV</string>
    <string name="btn_up">Up</string>
    <string name="btn_down">Down</string>
    <string name="btn_left">Left</string>
    <string name="btn_right">Right</string>

    <!-- Streaming shortcuts -->
    <string name="streaming_netflix">Netflix</string>
    <string name="streaming_youtube">YouTube</string>
    <string name="streaming_prime">Prime</string>
    <string name="streaming_disney">Disney+</string>
    <string name="streaming_globoplay">Globo</string>
    <string name="streaming_max">Max</string>

    <!-- Errors / warnings -->
    <string name="error_no_ir">This device has no IR blaster. The app cannot work as a remote control.</string>
    <string name="streaming_open_manually">Open the app manually in the TV\'s menu</string>

    <!-- NoIrActivity -->
    <string name="no_ir_title">This device has no IR blaster</string>
    <string name="no_ir_subtitle">Universal IR Remote needs an IR blaster. Your device does not have this hardware.</string>
    <string name="no_ir_learn_more">Learn more</string>
    <string name="no_ir_dialog_title">What is an IR blaster?</string>
    <string name="no_ir_dialog_message">An IR blaster is an infrared transmitter that emits IR light to control devices like TVs. Devices without this component cannot send remote control commands.</string>
    <string name="no_ir_dialog_ok">Got it</string>

    <!-- Group labels -->
    <string name="group_label_channels">CHANNELS</string>
    <string name="group_label_navigation">NAVIGATION</string>
    <string name="group_label_volume">VOLUME</string>
    <string name="group_label_system">SYSTEM</string>
    <string name="group_label_streaming">STREAMING</string>

    <!-- RemoteActivity -->
    <string name="title_remote">Remote Control</string>
    <string name="action_trocar_tv">Change TV</string>
    <string name="action_touchpad_mode">Touchpad Mode</string>
    <string name="action_dpad_mode">Button Mode</string>

    <!-- Settings -->
    <string name="title_settings">Settings</string>
    <string name="label_language">Language</string>
    <string name="label_touchpad_sensitivity">Touchpad sensitivity</string>

    <!-- IrTestActivity -->
    <string name="ir_test_title">Test the IR blaster</string>
    <string name="ir_test_instruction">Let\'s find the right code for your TV</string>
    <string name="ir_test_subtitle">Code %1$d of %2$d — point the phone at the TV</string>
    <string name="ir_test_subtitle_single">Point the phone at the TV, less than 3 meters</string>
    <string name="ir_test_btn_test">TEST NOW</string>
    <string name="ir_test_btn_worked">It worked</string>
    <string name="ir_test_btn_not_worked">Didn\'t work</string>
    <string name="ir_test_btn_retry">Try again</string>
    <string name="ir_test_ask_tv_off_title">Is the TV off?</string>
    <string name="ir_test_ask_tv_off_msg">If it\'s off, we\'ll turn it on first to confirm the command reached it.</string>
    <string name="ir_test_tv_off_yes">Yes, it\'s off</string>
    <string name="ir_test_tv_off_no">No, it\'s already on</string>
    <string name="ir_test_vol_instruction">Point the phone at the TV and tap the button</string>
    <string name="ir_test_vol_btn">VOL +</string>
    <string name="ir_test_vol_question">Did the volume go up?</string>
    <string name="ir_test_vol_yes">Yes</string>
    <string name="ir_test_vol_no">No</string>
    <string name="ir_test_power_sent">Command sent — waiting for TV to turn on</string>
    <string name="ir_test_troubleshoot_title">Troubleshooting tips</string>
    <string name="ir_test_tip_1">• Check that the IR lens is unobstructed</string>
    <string name="ir_test_tip_2">• Try within 1 meter of the TV</string>
    <string name="ir_test_tip_3">• Make sure the TV is plugged in</string>
    <string name="ir_test_toast_confirmed">IR confirmed!</string>

    <!-- Confirmation -->
    <string name="confirm_power">Did the TV turn on / off?</string>
    <string name="confirm_vol_up">Did the volume go up?</string>
    <string name="confirm_vol_down">Did the volume go down?</string>
    <string name="confirm_mute">Was the sound muted?</string>
    <string name="confirm_ch_up">Did the channel go forward?</string>
    <string name="confirm_ch_down">Did the channel go back?</string>
    <string name="confirm_no">Didn\'t work</string>
</resources>
```

- [ ] **Step 3: Compilar + lint**

```bash
./gradlew assembleDebug lint 2>&1 | grep -E "error:|warning:|BUILD"
```

Expected: zero erros, lint warnings apenas sobre `missing translation` ou similares aceitáveis.

---

### Task 15: Deletar arquivos antigos + commit Stage 9

**Files:**
- Delete: `ir/IrCode.kt`, `ir/IrManager.kt`, `ir/IrCodeRepository.kt`
- Delete: `data/BrandPreferences.kt`
- Delete: `ui/viewmodel/RemoteViewModel.kt`, `ui/viewmodel/MainViewModel.kt`
- Delete: `ui/MainActivity.kt`, `ui/RemoteActivity.kt`, `ui/IrTestActivity.kt`, `ui/NoIrActivity.kt`

- [ ] **Step 1: Verificar que nada mais referencia os arquivos antigos**

```bash
grep -rn "dev.ruam.irremote.ir.IrCode\b\|dev.ruam.irremote.ir.IrManager\b\|dev.ruam.irremote.data.BrandPreferences" \
    app/src/main/kotlin/
```

Expected: zero resultados.

- [ ] **Step 2: Deletar**

```bash
rm app/src/main/kotlin/dev/ruam/irremote/ir/IrCode.kt
rm app/src/main/kotlin/dev/ruam/irremote/ir/IrManager.kt
rm app/src/main/kotlin/dev/ruam/irremote/ir/IrCodeRepository.kt
rm app/src/main/kotlin/dev/ruam/irremote/data/BrandPreferences.kt
rm -rf app/src/main/kotlin/dev/ruam/irremote/ui/
```

- [ ] **Step 3: Compilar final Stage 9**

```bash
./gradlew assembleDebug lint 2>&1 | grep -E "error:|BUILD SUCCESSFUL"
```

Expected: `BUILD SUCCESSFUL`

- [ ] **Step 4: Verificar Guard #1 localmente (caminhos antigos)**

```bash
grep -rq --include="*.kt" "^import android.hardware.ConsumerIrManager" \
    app/src/main/kotlin/dev/ruam/irremote/feature/ \
    && echo "VIOLAÇÃO" || echo "Guard 1 OK"
```

Expected: `Guard 1 OK`

- [ ] **Step 5: Commit Stage 9**

```bash
git add -A
git commit -m "feat(stage-9): feature-based arch, IrTransport, AppPreferences, Settings, bilingual strings"
```

---

## Stage 10 — Touchpad Virtual com IR Dinâmico

### Task 16: Modelos de domínio do touchpad

**Files:**
- Create: `core/model/RawTouch.kt`
- Create: `core/model/GestureEvent.kt`
- Create: `core/model/TouchpadMode.kt`

- [ ] **Step 1: RawTouch.kt**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/core/model/RawTouch.kt
package dev.ruam.irremote.core.model

/** Emitido pela TouchpadView. Nenhuma lógica de negócio — dados brutos de toque. */
sealed class RawTouch {
    data class Down(val x: Float, val y: Float, val timeMs: Long) : RawTouch()
    data class Move(val x: Float, val y: Float, val timeMs: Long) : RawTouch()
    data class Up(val x: Float, val y: Float, val timeMs: Long)   : RawTouch()
}
```

- [ ] **Step 2: GestureEvent.kt**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/core/model/GestureEvent.kt
package dev.ruam.irremote.core.model

sealed class GestureEvent {
    /**
     * Toque curto sem deslocamento — mapeado para CommandKey.OK.
     * Extensão futura: DoubleTap, LongPress — não implementar agora (YAGNI).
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
```

- [ ] **Step 3: TouchpadMode.kt**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/core/model/TouchpadMode.kt
package dev.ruam.irremote.core.model

enum class TouchpadMode {
    CURSOR,  // base 180ms, min 80ms — navegação precisa
    SCROLL   // base 100ms, min 40ms — rolagem de listas
}
```

---

### Task 17: GestureCalculator — testes primeiro (TDD)

**Files:**
- Create: `app/src/test/kotlin/dev/ruam/irremote/feature/touchpad/gesture/GestureCalculatorTest.kt`

- [ ] **Step 1: Escrever os testes antes da implementação**

```kotlin
// app/src/test/kotlin/dev/ruam/irremote/feature/touchpad/gesture/GestureCalculatorTest.kt
package dev.ruam.irremote.feature.touchpad.gesture

import dev.ruam.irremote.core.model.CommandKey
import dev.ruam.irremote.core.model.GestureEvent
import dev.ruam.irremote.core.model.TouchpadMode
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class GestureCalculatorTest {

    // deadZonePx = 4dp * 3 density = 12px, tapMaxDistancePx = 6dp * 3 = 18px
    private val density = 3f
    private lateinit var calculator: GestureCalculator

    @Before
    fun setUp() {
        calculator = GestureCalculator(
            sensitivity      = 1.5f,
            mode             = TouchpadMode.CURSOR,
            deadZonePx       = GestureCalculator.DEAD_ZONE_DP * density,
            tapMaxDistancePx = GestureCalculator.TAP_MAX_DISTANCE_DP * density
        )
    }

    @Test
    fun `tap within distance and time returns Tap`() {
        calculator.onDown(100f, 100f, 0L)
        val result = calculator.onUp(102f, 101f, 200L)
        assertTrue("Expected Tap, got $result", result is GestureEvent.Tap)
    }

    @Test
    fun `tap exceeding duration returns Release`() {
        calculator.onDown(100f, 100f, 0L)
        val result = calculator.onUp(100f, 100f, 300L)  // > TAP_MAX_DURATION_MS
        assertTrue("Expected Release, got $result", result is GestureEvent.Release)
    }

    @Test
    fun `tap exceeding distance returns Release`() {
        calculator.onDown(100f, 100f, 0L)
        val result = calculator.onUp(200f, 100f, 100L)  // 100px > 18px
        assertTrue("Expected Release, got $result", result is GestureEvent.Release)
    }

    @Test
    fun `onMove below deadZone returns null`() {
        calculator.onDown(100f, 100f, 0L)
        val result = calculator.onMove(105f, 100f, 50L)  // 5px < 12px deadZone
        assertNull("Expected null for sub-deadZone move", result)
    }

    @Test
    fun `horizontal drag right returns NAV_RIGHT`() {
        calculator.onDown(100f, 100f, 0L)
        val result = calculator.onMove(120f, 101f, 50L)  // dx=20 > dy=1
        assertNotNull(result)
        assertEquals(CommandKey.NAV_RIGHT, result!!.direction)
    }

    @Test
    fun `horizontal drag left returns NAV_LEFT`() {
        calculator.onDown(100f, 100f, 0L)
        val result = calculator.onMove(78f, 100f, 50L)  // dx=-22, dy=0
        assertNotNull(result)
        assertEquals(CommandKey.NAV_LEFT, result!!.direction)
    }

    @Test
    fun `vertical drag down returns NAV_DOWN`() {
        calculator.onDown(100f, 100f, 0L)
        val result = calculator.onMove(100f, 125f, 50L)  // dy=25 > dx=0
        assertNotNull(result)
        assertEquals(CommandKey.NAV_DOWN, result!!.direction)
    }

    @Test
    fun `vertical drag up returns NAV_UP`() {
        calculator.onDown(100f, 100f, 0L)
        val result = calculator.onMove(101f, 75f, 50L)  // dy=-25 > dx=1
        assertNotNull(result)
        assertEquals(CommandKey.NAV_UP, result!!.direction)
    }

    @Test
    fun `intervalMs respects minimum floor`() {
        calculator.onDown(100f, 100f, 0L)
        // velocidade muito alta → intervalo deve ser >= min (80ms para CURSOR)
        val result = calculator.onMove(1000f, 100f, 1L)  // 900px em 1ms = 900 px/ms
        assertNotNull(result)
        assertTrue("intervalMs deve ser >= 80ms", result!!.intervalMs >= 80L)
    }

    @Test
    fun `scroll mode has lower minimum interval than cursor`() {
        val scrollCalc = GestureCalculator(
            sensitivity      = 1.5f,
            mode             = TouchpadMode.SCROLL,
            deadZonePx       = GestureCalculator.DEAD_ZONE_DP * density,
            tapMaxDistancePx = GestureCalculator.TAP_MAX_DISTANCE_DP * density
        )
        scrollCalc.onDown(100f, 100f, 0L)
        val result = scrollCalc.onMove(1000f, 100f, 1L)
        assertNotNull(result)
        assertTrue("SCROLL min deve ser 40ms", result!!.intervalMs >= 40L)
        assertTrue("SCROLL min deve ser < 80ms (CURSOR min)", result.intervalMs < 80L || result.intervalMs == 40L)
    }

    @Test
    fun `velocity is positive`() {
        calculator.onDown(100f, 100f, 0L)
        val result = calculator.onMove(130f, 100f, 50L)
        assertNotNull(result)
        assertTrue("velocity deve ser positivo", result!!.velocity > 0f)
    }
}
```

- [ ] **Step 2: Rodar — deve falhar (classe não existe)**

```bash
./gradlew test --tests "*.GestureCalculatorTest" 2>&1 | tail -20
```

Expected: `FAILED` com `ClassNotFoundException` ou `unresolved reference`.

---

### Task 18: GestureCalculator — implementação

**Files:**
- Create: `feature/touchpad/gesture/GestureCalculator.kt`

- [ ] **Step 1: Implementar**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/feature/touchpad/gesture/GestureCalculator.kt
package dev.ruam.irremote.feature.touchpad.gesture

import dev.ruam.irremote.core.model.CommandKey
import dev.ruam.irremote.core.model.GestureEvent
import dev.ruam.irremote.core.model.TouchpadMode

/**
 * Lógica pura de interpretação de gestos — zero dependências Android.
 * Totalmente testável em unit tests sem device ou Robolectric.
 *
 * Dead zones e tap distance injetados em px pelo Fragment (dp * density),
 * preservando testabilidade sem depender de Resources.
 *
 * Usa event.eventTime (monotônico) — nunca System.currentTimeMillis().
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

    private var startX     = 0f; private var startY    = 0f; private var startTime    = 0L
    private var lastX      = 0f; private var lastY     = 0f; private var lastMoveTime = 0L

    fun onDown(x: Float, y: Float, timeMs: Long) {
        startX = x; startY = y; startTime = timeMs
        lastX  = x; lastY  = y; lastMoveTime = timeMs
    }

    fun onMove(x: Float, y: Float, timeMs: Long): GestureEvent.Drag? {
        val dx = x - lastX
        val dy = y - lastY
        val dt = (timeMs - lastMoveTime).coerceAtLeast(1L)
        lastX = x; lastY = y; lastMoveTime = timeMs

        val dist = distance(dx, dy)
        if (dist < deadZonePx) return null

        val velocityPxPerMs = dist / dt
        return GestureEvent.Drag(
            direction  = dominantDirection(dx, dy),
            velocity   = velocityPxPerMs,
            intervalMs = calculateInterval(velocityPxPerMs)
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
            if (dy > 0) CommandKey.NAV_DOWN  else CommandKey.NAV_UP

    private fun calculateInterval(velocityPxPerMs: Float): Long {
        val (base, min, factor) = when (mode) {
            TouchpadMode.CURSOR -> Triple(180L, 80L, 4f)
            TouchpadMode.SCROLL -> Triple(100L, 40L, 6f)
        }
        return maxOf(min, (base - velocityPxPerMs * sensitivity * factor).toLong())
    }
}
```

- [ ] **Step 2: Rodar testes — devem passar**

```bash
./gradlew test --tests "*.GestureCalculatorTest" 2>&1 | tail -10
```

Expected: `10 tests completed, 0 failed`

- [ ] **Step 3: Commit**

```bash
git add app/src/main/kotlin/dev/ruam/irremote/feature/touchpad/gesture/ \
        app/src/main/kotlin/dev/ruam/irremote/core/model/ \
        app/src/test/
git commit -m "feat(touchpad): GestureCalculator pure Kotlin, 10 unit tests passing"
```

---

### Task 19: IrCommandDispatcher interface

**Files:**
- Create: `feature/touchpad/dispatcher/IrCommandDispatcher.kt`

- [ ] **Step 1: Escrever a interface**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/feature/touchpad/dispatcher/IrCommandDispatcher.kt
package dev.ruam.irremote.feature.touchpad.dispatcher

import dev.ruam.irremote.core.model.CommandKey

/**
 * Contrato de disparo periódico de comandos IR.
 * - [start] é idempotente: nova chamada substitui a anterior (cancelAndJoin).
 * - [stop] é seguro sem disparo ativo.
 * Thread-safe obrigatório — implementações devem garantir isso.
 */
interface IrCommandDispatcher {
    fun start(key: CommandKey, intervalMs: Long)
    fun stop()
    fun sendOnce(key: CommandKey)
}
```

---

### Task 20: ThrottledIrDispatcher — testes primeiro (TDD)

**Files:**
- Create: `app/src/test/kotlin/dev/ruam/irremote/feature/touchpad/dispatcher/ThrottledIrDispatcherTest.kt`

- [ ] **Step 1: Escrever testes com TestScope**

```kotlin
// app/src/test/kotlin/dev/ruam/irremote/feature/touchpad/dispatcher/ThrottledIrDispatcherTest.kt
package dev.ruam.irremote.feature.touchpad.dispatcher

import dev.ruam.irremote.core.model.Brand
import dev.ruam.irremote.core.model.CommandKey
import dev.ruam.irremote.core.model.IrCommand
import dev.ruam.irremote.core.ir.IrTransport
import dev.ruam.irremote.core.repository.IrCodeRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ThrottledIrDispatcherTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private val sentCommands = mutableListOf<CommandKey>()

    private val fakeTransport = object : IrTransport {
        override fun isAvailable() = true
        override fun send(command: IrCommand) { sentCommands += command.key }
        override fun supports(frequency: Int) = true
    }

    private val fakeCommand = IrCommand(CommandKey.NAV_RIGHT, 38000, listOf(9000, 4500))

    private val fakeRepository = object : IrCodeRepository {
        override fun getCommands(brand: Brand, setIndex: Int) = mapOf(CommandKey.NAV_RIGHT to fakeCommand)
        override fun getCommand(brand: Brand, key: CommandKey, setIndex: Int) =
            if (key == CommandKey.NAV_RIGHT) fakeCommand else null
        override fun getSupportedBrands() = listOf(Brand.LG)
        override fun getCodeSetCount(brand: Brand) = 1
    }

    private lateinit var dispatcher: ThrottledIrDispatcher

    @Before
    fun setUp() {
        sentCommands.clear()
        dispatcher = ThrottledIrDispatcher(
            transport  = fakeTransport,
            repository = fakeRepository,
            brand      = Brand.LG,
            scope      = testScope
        )
    }

    @Test
    fun `start dispatches command repeatedly at interval`() = testScope.runTest {
        dispatcher.start(CommandKey.NAV_RIGHT, intervalMs = 100L)
        advanceTimeBy(350L)
        // t=0: dispatch, t=100: dispatch, t=200: dispatch, t=300: dispatch = 4 dispatches
        assertTrue("Expected >= 3 dispatches, got ${sentCommands.size}", sentCommands.size >= 3)
    }

    @Test
    fun `stop halts dispatching`() = testScope.runTest {
        dispatcher.start(CommandKey.NAV_RIGHT, intervalMs = 100L)
        advanceTimeBy(150L)
        val countAfterStart = sentCommands.size
        dispatcher.stop()
        advanceTimeBy(300L)
        assertEquals("No new dispatches after stop", countAfterStart, sentCommands.size)
    }

    @Test
    fun `second start replaces first`() = testScope.runTest {
        dispatcher.start(CommandKey.NAV_RIGHT, intervalMs = 100L)
        advanceTimeBy(50L)
        sentCommands.clear()
        dispatcher.start(CommandKey.NAV_RIGHT, intervalMs = 200L)
        advanceTimeBy(500L)
        // a ~200ms interval → ~3 dispatches in 500ms (t=0,200,400)
        assertTrue("Expected 2-3 dispatches, got ${sentCommands.size}", sentCommands.size in 2..4)
    }

    @Test
    fun `sendOnce dispatches exactly one command`() = testScope.runTest {
        dispatcher.sendOnce(CommandKey.NAV_RIGHT)
        advanceTimeBy(1L)
        assertEquals(1, sentCommands.size)
    }

    @Test
    fun `stop without start is safe`() = testScope.runTest {
        dispatcher.stop()  // não deve lançar exceção
        advanceTimeBy(100L)
        assertEquals(0, sentCommands.size)
    }
}
```

- [ ] **Step 2: Rodar — deve falhar**

```bash
./gradlew test --tests "*.ThrottledIrDispatcherTest" 2>&1 | tail -10
```

Expected: `FAILED` (classe não existe ainda).

---

### Task 21: ThrottledIrDispatcher — implementação

**Files:**
- Create: `feature/touchpad/dispatcher/ThrottledIrDispatcher.kt`

- [ ] **Step 1: Implementar com Mutex + cancelAndJoin**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/feature/touchpad/dispatcher/ThrottledIrDispatcher.kt
package dev.ruam.irremote.feature.touchpad.dispatcher

import dev.ruam.irremote.core.ir.IrTransport
import dev.ruam.irremote.core.model.Brand
import dev.ruam.irremote.core.model.CommandKey
import dev.ruam.irremote.core.repository.IrCodeRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Mutex + cancelAndJoin previne race condition quando o usuário muda
 * de direção rapidamente: o job anterior sempre termina antes do novo iniciar.
 */
class ThrottledIrDispatcher(
    private val transport:  IrTransport,
    private val repository: IrCodeRepository,
    private val brand:      Brand,
    private val scope:      CoroutineScope
) : IrCommandDispatcher {

    private val mutex = Mutex()
    private var job: Job? = null

    override fun start(key: CommandKey, intervalMs: Long) {
        scope.launch {
            mutex.withLock {
                job?.cancelAndJoin()
                job = scope.launch {
                    while (isActive) {
                        dispatch(key)
                        delay(intervalMs)
                    }
                }
            }
        }
    }

    override fun stop() {
        scope.launch {
            mutex.withLock {
                job?.cancelAndJoin()
                job = null
            }
        }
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

- [ ] **Step 2: Rodar testes — devem passar**

```bash
./gradlew test --tests "*.ThrottledIrDispatcherTest" 2>&1 | tail -10
```

Expected: `5 tests completed, 0 failed`

- [ ] **Step 3: Commit**

```bash
git add app/src/main/kotlin/dev/ruam/irremote/feature/touchpad/dispatcher/ \
        app/src/test/kotlin/dev/ruam/irremote/feature/touchpad/dispatcher/
git commit -m "feat(touchpad): ThrottledIrDispatcher with Mutex+cancelAndJoin, 5 tests passing"
```

---

### Task 22: TouchpadView + fragment_touchpad.xml

**Files:**
- Create: `feature/touchpad/view/TouchpadView.kt`
- Create: `res/layout/fragment_touchpad.xml`

- [ ] **Step 1: TouchpadView.kt**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/feature/touchpad/view/TouchpadView.kt
package dev.ruam.irremote.feature.touchpad.view

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import dev.ruam.irremote.core.model.RawTouch

/**
 * View que captura toque e emite [RawTouch] — zero lógica de negócio.
 * Usa event.eventTime (monotônico) — nunca System.currentTimeMillis().
 * Nenhuma importação de feature/ ou core/model/GestureEvent.
 */
class TouchpadView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    var onTouchRaw: ((RawTouch) -> Unit)? = null

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val t = event.eventTime  // monotônico — correto para gestos
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                onTouchRaw?.invoke(RawTouch.Down(event.x, event.y, t))
                performClick()
            }
            MotionEvent.ACTION_MOVE   -> onTouchRaw?.invoke(RawTouch.Move(event.x, event.y, t))
            MotionEvent.ACTION_UP,
            MotionEvent.ACTION_CANCEL -> onTouchRaw?.invoke(RawTouch.Up(event.x, event.y, t))
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }
}
```

- [ ] **Step 2: fragment_touchpad.xml**

```xml
<!-- app/src/main/res/layout/fragment_touchpad.xml -->
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical">

    <!-- Área de gesto — ocupa todo espaço disponível -->
    <dev.ruam.irremote.feature.touchpad.view.TouchpadView
        android:id="@+id/touchpad_view"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1"
        android:background="@color/touchpad_background"
        android:contentDescription="@string/cd_touchpad_area" />

    <!-- Barra fixa inferior — acessível sem sair do modo touchpad -->
    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="56dp"
        android:orientation="horizontal">

        <Button
            android:id="@+id/btn_back"
            style="@style/Widget.Material3.Button.TextButton"
            android:layout_width="0dp"
            android:layout_height="match_parent"
            android:layout_weight="1"
            android:text="@string/btn_back" />

        <Button
            android:id="@+id/btn_home"
            style="@style/Widget.Material3.Button.TextButton"
            android:layout_width="0dp"
            android:layout_height="match_parent"
            android:layout_weight="1"
            android:text="@string/btn_home" />

        <Button
            android:id="@+id/btn_menu"
            style="@style/Widget.Material3.Button.TextButton"
            android:layout_width="0dp"
            android:layout_height="match_parent"
            android:layout_weight="1"
            android:text="@string/btn_menu" />
    </LinearLayout>

</LinearLayout>
```

- [ ] **Step 3: Adicionar string de acessibilidade em values/strings.xml**

```xml
<string name="cd_touchpad_area">Área de touchpad — deslize para navegar</string>
```

Em values-en/strings.xml:

```xml
<string name="cd_touchpad_area">Touchpad area — swipe to navigate</string>
```

- [ ] **Step 4: Adicionar cor em colors.xml (se não existir)**

```xml
<color name="touchpad_background">#1A1A2E</color>
```

---

### Task 23: TouchpadState + TouchpadViewModel + Factory

**Files:**
- Create: `feature/touchpad/TouchpadState.kt`
- Create: `feature/touchpad/TouchpadViewModel.kt`

- [ ] **Step 1: TouchpadState.kt**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/feature/touchpad/TouchpadState.kt
package dev.ruam.irremote.feature.touchpad

import dev.ruam.irremote.core.model.TouchpadMode

data class TouchpadState(
    val mode: TouchpadMode     = TouchpadMode.CURSOR,
    val sensitivity: Float     = 1.5f,
    val isDispatching: Boolean = false
)
```

- [ ] **Step 2: TouchpadViewModel.kt**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/feature/touchpad/TouchpadViewModel.kt
package dev.ruam.irremote.feature.touchpad

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import dev.ruam.irremote.core.model.CommandKey
import dev.ruam.irremote.core.model.GestureEvent
import dev.ruam.irremote.core.model.RawTouch
import dev.ruam.irremote.core.model.TouchpadMode
import dev.ruam.irremote.core.prefs.AppPreferences
import dev.ruam.irremote.feature.touchpad.dispatcher.IrCommandDispatcher
import dev.ruam.irremote.feature.touchpad.gesture.GestureCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class TouchpadViewModel(
    private val dispatcher: IrCommandDispatcher,
    private val prefs:      AppPreferences,
    private val density:    Float   // injetado pelo Fragment — density da tela
) : ViewModel() {

    private val _state = MutableStateFlow(TouchpadState(sensitivity = prefs.touchpadSensitivity))
    val state: StateFlow<TouchpadState> = _state.asStateFlow()

    // GestureCalculator é propriedade interna — nenhum consumidor externo segura referência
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
        calculator = buildCalculator()  // recria com novo modo
    }

    override fun onCleared() = dispatcher.stop()

    private fun handleGesture(event: GestureEvent) = when (event) {
        is GestureEvent.Tap  -> {
            dispatcher.sendOnce(CommandKey.OK)
            _state.update { it.copy(isDispatching = false) }
        }
        is GestureEvent.Drag -> {
            dispatcher.start(event.direction, event.intervalMs)
            _state.update { it.copy(isDispatching = true) }
        }
        GestureEvent.Release -> {
            dispatcher.stop()
            _state.update { it.copy(isDispatching = false) }
        }
    }

    private fun buildCalculator() = GestureCalculator(
        sensitivity      = _state.value.sensitivity,
        mode             = _state.value.mode,
        deadZonePx       = GestureCalculator.DEAD_ZONE_DP        * density,
        tapMaxDistancePx = GestureCalculator.TAP_MAX_DISTANCE_DP * density
    )

    class Factory(
        private val dispatcher: IrCommandDispatcher,
        private val prefs:      AppPreferences,
        private val density:    Float
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            TouchpadViewModel(dispatcher, prefs, density) as T
    }
}
```

---

### Task 24: TouchpadFragment

**Files:**
- Create: `feature/touchpad/TouchpadFragment.kt`

- [ ] **Step 1: Implementar**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/feature/touchpad/TouchpadFragment.kt
package dev.ruam.irremote.feature.touchpad

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import dev.ruam.irremote.R
import dev.ruam.irremote.app
import dev.ruam.irremote.core.model.Brand
import dev.ruam.irremote.core.model.CommandKey
import dev.ruam.irremote.feature.touchpad.dispatcher.ThrottledIrDispatcher
import dev.ruam.irremote.feature.touchpad.view.TouchpadView
import androidx.lifecycle.lifecycleScope

class TouchpadFragment : Fragment() {

    companion object {
        private const val ARG_BRAND = "brand"

        fun newInstance(brand: Brand): TouchpadFragment {
            val fragment = TouchpadFragment()
            fragment.arguments = Bundle().apply { putString(ARG_BRAND, brand.name) }
            return fragment
        }
    }

    private val viewModel: TouchpadViewModel by viewModels {
        val brand = Brand.valueOf(requireArguments().getString(ARG_BRAND)!!)
        val dispatcher = ThrottledIrDispatcher(
            transport  = requireContext().app.irTransport,
            repository = requireContext().app.irRepository,
            brand      = brand,
            scope      = lifecycleScope
        )
        TouchpadViewModel.Factory(
            dispatcher = dispatcher,
            prefs      = requireContext().app.appPreferences,
            density    = resources.displayMetrics.density
        )
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_touchpad, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val touchpadView = view.findViewById<TouchpadView>(R.id.touchpad_view)
        val btnBack  = view.findViewById<View>(R.id.btn_back)
        val btnHome  = view.findViewById<View>(R.id.btn_home)
        val btnMenu  = view.findViewById<View>(R.id.btn_menu)

        touchpadView.onTouchRaw = { viewModel.onTouch(it) }

        btnBack.setOnClickListener  { viewModel.onButtonTap(CommandKey.BACK) }
        btnHome.setOnClickListener  { viewModel.onButtonTap(CommandKey.HOME) }
        btnMenu.setOnClickListener  { viewModel.onButtonTap(CommandKey.MENU) }
    }
}
```

---

### Task 25: DpadFragment + toggle no RemoteActivity

**Files:**
- Create: `feature/remote/DpadFragment.kt`
- Create: `res/layout/fragment_dpad.xml`
- Modify: `feature/remote/RemoteActivity.kt` — conectar toggle e `fragment_container`

- [ ] **Step 1: fragment_dpad.xml**

Mover todos os botões do layout atual de `RemoteActivity` para `fragment_dpad.xml`. O `RemoteActivity` fica com apenas o container + toolbar com toggle.

```xml
<!-- app/src/main/res/layout/fragment_dpad.xml -->
<?xml version="1.0" encoding="utf-8"?>
<!-- Copiar o conteúdo de botões do layout atual de activity_remote.xml para cá -->
<!-- (d-pad, volume, canais, streaming, etc.) -->
```

- [ ] **Step 2: DpadFragment.kt**

```kotlin
// app/src/main/kotlin/dev/ruam/irremote/feature/remote/DpadFragment.kt
package dev.ruam.irremote.feature.remote

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import dev.ruam.irremote.R
import dev.ruam.irremote.core.model.CommandKey

class DpadFragment : Fragment() {

    // Compartilha o mesmo RemoteViewModel da Activity
    private val viewModel: RemoteViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_dpad, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        // Mapear cada botão para seu CommandKey
        val buttonMap = mapOf(
            R.id.btn_power    to CommandKey.POWER,
            R.id.btn_vol_up   to CommandKey.VOL_UP,
            R.id.btn_vol_down to CommandKey.VOL_DOWN,
            R.id.btn_mute     to CommandKey.MUTE,
            R.id.btn_ch_up    to CommandKey.CH_UP,
            R.id.btn_ch_down  to CommandKey.CH_DOWN,
            R.id.btn_ok       to CommandKey.OK,
            R.id.btn_back     to CommandKey.BACK,
            R.id.btn_home     to CommandKey.HOME,
            R.id.btn_menu     to CommandKey.MENU,
            R.id.btn_up       to CommandKey.NAV_UP,
            R.id.btn_down     to CommandKey.NAV_DOWN,
            R.id.btn_left     to CommandKey.NAV_LEFT,
            R.id.btn_right    to CommandKey.NAV_RIGHT,
            R.id.btn_input    to CommandKey.INPUT
        )
        buttonMap.forEach { (id, key) ->
            view.findViewById<View>(id)?.setOnClickListener { viewModel.sendCommand(key) }
        }
    }
}
```

- [ ] **Step 3: RemoteActivity — conectar toggle com distinctUntilChanged**

```kotlin
// Dentro de onCreate, após setContentView:

viewModel.state
    .map { it.viewMode }
    .distinctUntilChanged()   // não recria fragment ao mudar outros campos do state
    .onEach { mode ->
        val brand = viewModel.state.value.brand
        val fragment = when (mode) {
            ViewMode.DPAD     -> DpadFragment()
            ViewMode.TOUCHPAD -> TouchpadFragment.newInstance(brand)
        }
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            // sem addToBackStack — voltar fecha o Remote inteiro (decisão consciente)
            .commit()
        btnToggleMode.isChecked = (mode == ViewMode.TOUCHPAD)
    }
    .launchIn(lifecycleScope)

btnToggleMode.setOnClickListener { viewModel.toggleViewMode() }
```

- [ ] **Step 4: Rodar todos os testes**

```bash
./gradlew test 2>&1 | tail -15
```

Expected: todos os testes passam.

- [ ] **Step 5: Compilar**

```bash
./gradlew assembleDebug 2>&1 | grep -E "error:|BUILD"
```

Expected: `BUILD SUCCESSFUL`

- [ ] **Step 6: Verificar critérios do Stage 10**

```bash
# TouchpadView não deve importar nada de feature/ ou GestureEvent
grep -n "import dev.ruam.irremote.feature\|import.*GestureEvent" \
    app/src/main/kotlin/dev/ruam/irremote/feature/touchpad/view/TouchpadView.kt
```

Expected: zero resultados.

- [ ] **Step 7: Commit Stage 10**

```bash
git add -A
git commit -m "feat(stage-10): touchpad virtual IR — GestureCalculator, ThrottledIrDispatcher, TouchpadFragment, toggle"
```

---

## Stage 11 — GitHub Público + F-Droid

### Task 26: Renomear applicationId e pacote Kotlin

**Files:**
- Modify: `app/build.gradle.kts`
- Modify: `app/src/main/AndroidManifest.xml`
- Rename: todos os arquivos `.kt` de `dev.ruam.irremote` → `io.github.ruamdev.irremote`

**ATENÇÃO:** Fazer este passo no Android Studio via Refactor → Rename para garantir que todos os imports sejam atualizados automaticamente.

- [ ] **Step 1: Android Studio — renomear pacote raiz**

1. No painel Project, clique com botão direito em `dev/ruam/irremote` (raiz do pacote)
2. Refactor → Rename → `io.github.ruamdev.irremote`
3. Selecionar "Search in comments and strings" e "Rename package"
4. Verificar preview — aceitar todas as mudanças

- [ ] **Step 2: Atualizar build.gradle.kts**

```kotlin
// app/build.gradle.kts
android {
    namespace    = "io.github.ruamdev.irremote"
    // ...
    defaultConfig {
        applicationId = "io.github.ruamdev.irremote"
        // ...
    }
}
```

- [ ] **Step 3: Verificar que nenhum arquivo .kt ainda usa o pacote antigo**

```bash
grep -rn "package dev.ruam.irremote" app/src/main/kotlin/
grep -rn "import dev.ruam.irremote" app/src/main/kotlin/
```

Expected: zero resultados.

- [ ] **Step 4: Compilar**

```bash
./gradlew assembleDebug 2>&1 | grep -E "error:|BUILD"
```

Expected: `BUILD SUCCESSFUL`

- [ ] **Step 5: Commit**

```bash
git add -A
git commit -m "refactor: rename package dev.ruam.irremote → io.github.ruamdev.irremote"
```

---

### Task 27: Corrigir signing config para não travar CI

**Files:**
- Modify: `app/build.gradle.kts`

O problema: `localProps["signing.storeFile"] as String` lança `NullPointerException` quando `local.properties` não existe (CI).

- [ ] **Step 1: Substituir signing config com guard condicional**

```kotlin
// app/build.gradle.kts

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) load(f.inputStream())
}

// Só cria signingConfig se todas as propriedades estiverem presentes
val hasSigningConfig = listOf(
    "signing.storeFile", "signing.storePassword",
    "signing.keyAlias", "signing.keyPassword"
).all { localProps.containsKey(it) }

android {
    // ...

    if (hasSigningConfig) {
        signingConfigs {
            create("release") {
                storeFile     = rootProject.file(localProps["signing.storeFile"] as String)
                storePassword = localProps["signing.storePassword"] as String
                keyAlias      = localProps["signing.keyAlias"] as String
                keyPassword   = localProps["signing.keyPassword"] as String
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            if (hasSigningConfig) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}
```

- [ ] **Step 2: Verificar que compila sem local.properties**

```bash
# Renomear temporariamente para simular CI
mv local.properties local.properties.bak 2>/dev/null || true
./gradlew assembleRelease 2>&1 | grep -E "error:|BUILD"
mv local.properties.bak local.properties 2>/dev/null || true
```

Expected: `BUILD SUCCESSFUL` (sem assinatura, mas sem crash).

- [ ] **Step 3: Commit**

```bash
git add app/build.gradle.kts
git commit -m "fix(ci): signing config conditional — no NPE when local.properties absent"
```

---

### Task 28: CI workflow

**Files:**
- Create: `.github/workflows/ci.yml`

- [ ] **Step 1: Criar ci.yml**

```yaml
# .github/workflows/ci.yml
name: CI

on:
  push:
    branches: [ main ]
    tags: [ 'v*.*.*' ]   # Guard 4 dispara em tags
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
             app/src/main/kotlin/io/github/ruamdev/irremote/feature/; then
            echo "VIOLAÇÃO: feature/ importou ConsumerIrManager — use IrTransport"
            grep -rn --include="*.kt" \
              "^import android.hardware.ConsumerIrManager" \
              app/src/main/kotlin/io/github/ruamdev/irremote/feature/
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
          if grep -rq \
               --include="*.kts" \
               --include="*.gradle" \
               --include="*.toml" \
             -E "com\.google\.(android\.gms|firebase|gms)|com\.huawei\.hms" .; then
            echo "VIOLAÇÃO: dependência proprietária — inelegível para F-Droid"
            grep -rn \
              --include="*.kts" --include="*.gradle" --include="*.toml" \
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
          echo "Guard 4 OK: tag v$TAG_VERSION == versionName $GRADLE_VERSION"
```

- [ ] **Step 2: Verificar Guard 1 localmente**

```bash
grep -rq --include="*.kt" "^import android.hardware.ConsumerIrManager" \
    app/src/main/kotlin/io/github/ruamdev/irremote/feature/ \
    && echo "VIOLAÇÃO" || echo "Guard 1 OK"
```

Expected: `Guard 1 OK`

- [ ] **Step 3: Verificar Guard 2 localmente**

```bash
git ls-files | grep -E "\.(keystore|jks|p12|pem|key)$" && echo "VIOLAÇÃO" || echo "Guard 2 OK"
```

Expected: `Guard 2 OK`

- [ ] **Step 4: Commit**

```bash
git add .github/
git commit -m "ci: add CI workflow with 4 guards (arch, keystore, deps, version)"
```

---

### Task 29: Fastlane metadata

**Files:**
- Create: toda a árvore `fastlane/metadata/android/`

- [ ] **Step 1: Criar diretórios**

```bash
mkdir -p fastlane/metadata/android/en-US/images/phoneScreenshots
mkdir -p fastlane/metadata/android/pt-BR/images/phoneScreenshots
mkdir -p fastlane/metadata/android/en-US/changelogs
mkdir -p fastlane/metadata/android/pt-BR/changelogs
```

- [ ] **Step 2: en-US/title.txt**

```
Universal IR Remote
```

- [ ] **Step 3: en-US/short_description.txt** (< 80 chars)

```
Control your TV with your phone's IR blaster. Offline. No ads.
```

- [ ] **Step 4: en-US/full_description.txt** (< 4000 chars)

```
Universal IR Remote turns your phone into a full TV remote control using the built-in IR blaster — no Wi-Fi, no Bluetooth, no internet required.

SUPPORTED BRANDS
Samsung, LG, Sony, TCL, Philips, Philco, AOC — with multiple IR code sets per brand, so you can find the one that works with your exact TV model.

FEATURES
• Traditional D-Pad remote with volume, channels, streaming shortcuts and navigation
• Virtual touchpad mode — swipe to navigate, tap for OK (similar to LG Magic Remote)
• Auto code detection — test codes until your TV responds
• Bilingual — English and Portuguese (Brazil)
• Settings screen with language and touchpad sensitivity control

PRIVACY
Zero telemetry. Zero ads. Zero accounts. No permissions beyond IR blaster access. The app never connects to the internet.

OPEN SOURCE
Licensed under GPL-3.0. Source code available at GitHub. Contributions welcome.

REQUIREMENTS
Your phone must have a hardware IR blaster (e.g. Xiaomi Poco X6 Pro, Redmi Note series, some Samsung Galaxy phones). The app will warn you on launch if your device is not compatible.
```

- [ ] **Step 5: en-US/changelogs/1.txt** (< 500 chars)

```
First release. Supports Samsung, LG, Sony, TCL, Philips, Philco and AOC TVs. Traditional D-Pad remote and virtual touchpad mode. Bilingual (English + Portuguese). No ads, no tracking.
```

- [ ] **Step 6: pt-BR/title.txt**

```
Universal IR Remote
```

- [ ] **Step 7: pt-BR/short_description.txt**

```
Controle sua TV com o IR blaster do celular. Offline. Sem anúncios.
```

- [ ] **Step 8: pt-BR/full_description.txt**

```
O Universal IR Remote transforma seu celular em um controle remoto completo usando o IR blaster embutido — sem Wi-Fi, sem Bluetooth, sem internet.

MARCAS SUPORTADAS
Samsung, LG, Sony, TCL, Philips, Philco, AOC — com múltiplos conjuntos de códigos IR por marca para encontrar o que funciona com seu modelo exato.

FUNCIONALIDADES
• Controle tradicional com D-Pad: volume, canais, atalhos de streaming e navegação
• Modo touchpad virtual — deslize para navegar, toque para OK (similar ao Magic Remote da LG)
• Detecção automática de código — testa até sua TV responder
• Bilíngue — Português e Inglês
• Tela de configurações com idioma e sensibilidade do touchpad

PRIVACIDADE
Zero telemetria. Zero anúncios. Zero contas. Sem permissões além do acesso ao IR blaster. O app nunca conecta à internet.

CÓDIGO ABERTO
Licenciado sob GPL-3.0. Código-fonte disponível no GitHub. Contribuições são bem-vindas.

REQUISITOS
Seu celular precisa ter um IR blaster de hardware (ex: Xiaomi Poco X6 Pro, Redmi Note, alguns Samsung Galaxy). O app avisa no início se o dispositivo não for compatível.
```

- [ ] **Step 9: pt-BR/changelogs/1.txt**

```
Primeira versão. Suporta TVs Samsung, LG, Sony, TCL, Philips, Philco e AOC. Controle tradicional e modo touchpad virtual. Bilíngue (Português + Inglês). Sem anúncios, sem rastreamento.
```

- [ ] **Step 10: Commit**

```bash
git add fastlane/
git commit -m "feat(fdroid): Fastlane metadata en-US + pt-BR"
```

---

### Task 30: CHANGELOG + CONTRIBUTING + README

**Files:**
- Create: `CHANGELOG.md`
- Create: `CONTRIBUTING.md`
- Modify: `README.md`

- [ ] **Step 1: CHANGELOG.md**

```markdown
# Changelog

All notable changes to this project will be documented in this file.
Format follows [Keep a Changelog](https://keepachangelog.com/en/1.0.0/).
Versions follow [Semantic Versioning](https://semver.org/).

## [1.0.0] - 2026-05-14

### Added
- Traditional D-Pad remote control for Samsung, LG, Sony, TCL, Philips, Philco, AOC
- Virtual touchpad mode (Cursor and Scroll sub-modes)
- IR code auto-detection with multi-set testing
- Bilingual support: Portuguese (Brazil) + English
- Settings screen: language switch and touchpad sensitivity
- F-Droid distribution — GPL-3.0, no proprietary dependencies
```

- [ ] **Step 2: CONTRIBUTING.md**

```markdown
# Contributing to Universal IR Remote

## Architecture contracts (enforced by CI)

**1. `feature/` never imports `ConsumerIrManager`**
Use `IrTransport` instead. CI Guard #1 blocks any PR that breaks this.

**2. Every visible string goes in both strings.xml files**
- `app/src/main/res/values/strings.xml` (Portuguese — base)
- `app/src/main/res/values-en/strings.xml` (English)
No hardcoded Portuguese strings in Kotlin code.

**3. New IR commands need two updates**
- Add the key to `core/model/CommandKey.kt`
- Add the mapping in `core/repository/JsonIrCodeRepository.parseCommandKey()`
- Update the JSON files for affected brands under `app/src/main/assets/ir_codes/`

**4. No proprietary dependencies**
Check the [F-Droid Anti-Features list](https://f-droid.org/en/docs/Anti-Features/) before adding any dependency.
CI Guard #3 blocks Google Mobile Services, Firebase, and HMS.

**5. Tags must be strict SemVer**
Format: `v1.0.0`, `v1.0.1`, `v2.0.0`
Suffixes `-rc`, `-beta`, `-alpha` are ignored by F-Droid's update checker (Guard #4).

## Development setup

```bash
git clone https://github.com/ruamdev/universal-ir-remote
cd universal-ir-remote
./gradlew assembleDebug
./gradlew test
```

IR blaster testing requires a physical device (emulators have no IR hardware).
Tested on Xiaomi Poco X6 Pro (MIUI 14, Android 13).

## Submitting changes

1. Fork the repository
2. Create a branch: `git checkout -b feat/my-feature`
3. Run `./gradlew lint test` — must pass with zero errors
4. Open a Pull Request against `main`
```

- [ ] **Step 3: Atualizar README.md — adicionar badge F-Droid comentada**

No topo do README, adicionar:

```markdown
<!-- F-Droid badge — uncomment after MR is approved
[![F-Droid](https://img.shields.io/f-droid/v/io.github.ruamdev.irremote)](https://f-droid.org/packages/io.github.ruamdev.irremote/)
-->

# Universal IR Remote

Control your TV with your phone's IR blaster. Offline. No ads. No tracking.

GPL-3.0 · [F-Droid](https://f-droid.org/packages/io.github.ruamdev.irremote/) (pending) · Android 5.0+
```

- [ ] **Step 4: Commit**

```bash
git add CHANGELOG.md CONTRIBUTING.md README.md
git commit -m "docs: CHANGELOG, CONTRIBUTING (5 contracts), README with F-Droid badge placeholder"
```

---

### Task 31: F-Droid metadata YAML

**Files:**
- Create: `metadata/io.github.ruamdev.irremote.yml`
- Note: este arquivo vai para o fork de `gitlab.com/fdroid/fdroiddata`, não para este repo. Criar aqui como rascunho antes de copiar.

- [ ] **Step 1: Criar o arquivo**

```yaml
# metadata/io.github.ruamdev.irremote.yml
# Este arquivo é submetido ao fork de gitlab.com/fdroid/fdroiddata
# NÃO commitar neste repositório — pertence ao fdroiddata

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

- [ ] **Step 2: Commitar como rascunho no repo**

```bash
git add metadata/
git commit -m "docs: F-Droid metadata YAML draft (to be submitted to fdroiddata)"
```

---

### Task 32: Checklist de passos manuais (não automatizáveis por Claude)

Estes passos requerem ação humana direta. Execute-os na ordem:

- [ ] **1. Criar conta GitHub com handle `ruamdev`**

Acessar github.com/join e criar a conta com username `ruamdev`.
Verificar e-mail antes de continuar.

- [ ] **2. Criar repositório público**

Nome: `universal-ir-remote`
Descrição: `Universal TV remote via IR blaster. Offline, no ads, no tracking. GPL-3.0.`
Topics: `android ir-remote infrared tv-remote fdroid open-source kotlin gpl-3`
Não inicializar com README (já temos um).

- [ ] **3. Conectar e fazer push**

```bash
cd C:/Users/Ruam/Documents/universal-ir-remote
git remote add origin https://github.com/ruamdev/universal-ir-remote.git
git push -u origin main
```

- [ ] **4. Verificar que CI passa (aguardar GitHub Actions)**

Acessar: `github.com/ruamdev/universal-ir-remote/actions`
Aguardar o build ficar verde. Até 3 iterações de ajuste é normal.

- [ ] **5. Tirar screenshots no Poco X6 Pro**

```bash
# Para cada tela (4 screenshots):
adb shell screencap -p /sdcard/screen.png
adb pull /sdcard/screen.png raw.png

# Redimensionar com ImageMagick:
magick raw.png -resize 1080x2400 fastlane/metadata/android/en-US/images/phoneScreenshots/1_brand_selection.png
```

Screenshots necessárias:
1. Tela de seleção de marca
2. Controle remoto D-Pad
3. Modo touchpad
4. Tela de configurações

- [ ] **6. Produzir icon e featureGraphic**

- `icon.png`: 512×512 px (sem cantos arredondados — F-Droid aplica máscara)
- `featureGraphic.png`: 1024×500 px

Salvar em:
- `fastlane/metadata/android/en-US/images/`
- `fastlane/metadata/android/pt-BR/images/` (duplicar — sem fallback ambíguo)

- [ ] **7. Commitar assets visuais**

```bash
git add fastlane/metadata/android/
git commit -m "feat(fdroid): screenshots, icon, featureGraphic for both locales"
git push origin main
```

- [ ] **8. Criar e fazer push da tag v1.0.0**

```bash
git tag v1.0.0
git push origin v1.0.0
```

Verificar que CI fica verde na tag (Guard #4 deve passar).

- [ ] **9. Fork de fdroiddata + Merge Request**

1. Acessar `gitlab.com/fdroid/fdroiddata`
2. Clicar em Fork
3. No fork, criar arquivo `metadata/io.github.ruamdev.irremote.yml` com o conteúdo da Task 31
4. Commitar: `"Add io.github.ruamdev.irremote"`
5. Abrir Merge Request para `fdroid/fdroiddata:master`
6. Aguardar: bot de build (~1–3 dias), revisão humana (~1–2 semanas)

- [ ] **10. Após aprovação do F-Droid MR**

Descomentar o badge F-Droid no `README.md`:

```markdown
[![F-Droid](https://img.shields.io/f-droid/v/io.github.ruamdev.irremote)](https://f-droid.org/packages/io.github.ruamdev.irremote/)
```

```bash
git add README.md
git commit -m "docs: uncomment F-Droid badge — package approved"
git push origin main
```

---

## Critérios de sucesso finais

### Stage 9
- [ ] `./gradlew lint` — zero warnings
- [ ] Guard #1 local: nenhuma feature importa `ConsumerIrManager`
- [ ] Troca de idioma via Settings → Activities recriam no idioma novo (API 21–35+)
- [ ] Nenhuma string hardcoded em português no código Kotlin
- [ ] Todos os arquivos antigos deletados — `dev.ruam.irremote.ui.*` e `dev.ruam.irremote.ir.*` inexistentes

### Stage 10
- [ ] `GestureCalculatorTest` — 10 testes passando
- [ ] `ThrottledIrDispatcherTest` — 5 testes passando
- [ ] `TouchpadView` não importa nada de `feature/` ou `GestureEvent`
- [ ] Toggle não recria fragment ao mudar outros campos do `RemoteState`
- [ ] Modo touchpad persiste entre sessões
- [ ] Barra BACK/HOME/MENU acessível sem sair do modo touchpad

### Stage 11
- [ ] Nenhum `.kt` com `package dev.ruam.irremote`
- [ ] `./gradlew assembleRelease` sem crash quando `local.properties` ausente
- [ ] CI verde com os 4 guards — incluindo Guard #4 na tag `v1.0.0`
- [ ] `git ls-files | grep -E "\.(keystore|jks)"` retorna vazio
- [ ] 4 screenshots + icon 512×512 + featureGraphic 1024×500 em `en-US/images/` e `pt-BR/images/`
- [ ] MR aberto no `fdroiddata` com bot de build passando
