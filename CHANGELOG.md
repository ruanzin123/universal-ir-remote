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

---

# Changelog — Universal IR Remote

## [v1.1.0 - Redesign Visual] - 2026-05-07

### Changed
- Redesign visual completo: Minimalismo Premium (abandono do Neumorphism)
- Nova paleta: preto profundo #0A0A0A + cinza Apple-style #1C1C1E + acento vermelho único #FF3B30
- Botões planos com bordas sutis 1dp (substituindo sombras 3D multicamada)
- Feedback de toque por color change instantâneo (substituindo animações de elevação)
- Chips de streaming com cor oficial de cada serviço (Netflix, YouTube, Prime, Disney+, Globo, Max)
- Botão Power com identidade visual destacada: borda e ícone vermelhos, único elemento colorido
- Tipografia: hierarquia por tamanho (28sp título → 12sp labels) sem uso de negrito extremo
- Sistema de tokens: colors.xml e dimens.xml completamente substituídos com aliases de compatibilidade

## [v1.0.0 - Core IR + Multi-Set Scanning] - 2026-05-07

### Added
- Suporte a IR blaster (ConsumerIrManager) com permissão TRANSMIT_IR
- Multi-code-set scanning: Samsung 15 configs, AOC 14, TCL 5, Philco 3, Philips 10 (sets RC5 + NEC)
- Botão Input/Fonte (HDMI · AV · RCA) em todas as marcas
- Confirmação única de funcionamento por marca (Snackbar com "Não funcionou")
- Teste de IR via vol_up (não desliga a TV durante scan)
- Suporte a 7 marcas: LG, Samsung, TCL, AOC, Philips, Philco, Sony

### Fixed
- Permissão TRANSMIT_IR ausente no AndroidManifest (causa raiz de falhas silenciosas)
- Códigos LG: endereço NEC corrigido (addr=0x10, cmdsB family confirmado pelo usuário)
- LG home (0xC4) e ch_down (0x80) com valores corretos
- IrTestActivity usava códigos Samsung hardcoded para testar qualquer marca
