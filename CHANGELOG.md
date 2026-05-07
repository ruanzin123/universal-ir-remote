# Changelog

Todas as mudanças notáveis são documentadas aqui.
Formato: [Stage X] — Descrição · Data

---

## [Stage 0] — Setup inicial · 2026-05-07

### Adicionado
- Scaffold completo do projeto Android com Kotlin DSL
- `IrManager.kt` — wrapper seguro para `ConsumerIrManager` (cast `as?`, Result API)
- `IrCode.kt` — data class com `equals/hashCode` manuais para `IntArray`
- `DebounceClickListener.kt` — anti-duplo clique (200ms, ACTION_DOWN only)
- Stubs: `IrCodeRepository`, `BrandPreferences`, `HapticFeedback`, `RemoteActivity`, ViewModels
- `MainActivity.kt` — exibe status do Stage 0 e disponibilidade de IR
- Paleta dark TDAH-first: Background #121212, Primary #4FC3F7
- Tema `Theme.UniversalIRRemote` com dark mode default (NoActionBar)
- `README.md`, `DECISIONS.md`, `LICENSE` (MIT)
- `.gitignore` padrão Android
- Git inicializado com commit inicial
