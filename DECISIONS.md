# Decisões Técnicas — Universal IR Remote

Registro de decisões arquiteturais, trade-offs e raciocínios. Mantido pelo @learner.

---

## [Stage 0] Setup do Projeto

### D1 — Kotlin nativo em vez de React Native / Flutter

**Decisão:** App nativo Android em Kotlin puro.

**Por quê:**
- `ConsumerIrManager` é uma API Android exclusiva — não há equivalente no React Native sem módulo nativo customizado.
- Latência mínima no disparo IR é crítica (o timing do padrão on/off precisa ser preciso).
- Zero dependência de bridge JS/Dart que poderia introduzir jitter nos sinais IR.
- App 100% offline — nenhuma vantagem de cross-platform justifica a complexidade extra.

---

### D2 — XML clássico em vez de Jetpack Compose

**Decisão:** View system baseado em XML (ConstraintLayout + MaterialComponents).

**Por quê:**
- Compose adiciona curva de aprendizado e debugging mais complexo para este MVP específico.
- Layouts de controle remoto são majoritariamente estáticos — não há ganho real de composabilidade.
- `minSdk 21` funciona com XML sem ressalvas; Compose tem comportamentos ligeiramente diferentes abaixo de API 26.
- Decisão revisável na v2.0 após o MVP estar estável.

---

### D3 — minSdk 21 (Android 5.0 Lollipop)

**Decisão:** minSdk = 21.

**Por quê:**
- Cobre ~99%+ dos dispositivos Android ativos mundialmente (dados 2024).
- `ConsumerIrManager` foi introduzido na API 19 — API 21 dá margem confortável.
- Dispositivos mais antigos com IR blaster (LG G3, HTC One M7) rodam API 19-21.

---

### D4 — `android:required="false"` na feature IR

**Decisão:** A feature `android.hardware.consumerir` é declarada como `required="false"`.

**Por quê:**
- Se fosse `required="true"`, o app seria filtrável na Play Store para APENAS dispositivos com IR — bloqueando instalação em 90%+ dos aparelhos.
- Com `required="false"`, o app instala em qualquer Android, mas exibe uma tela de aviso clara se o IR não estiver disponível.
- Isso permite que usuários testem o app em dispositivos secundários e que o app seja distribuído normalmente.

---

### D5 — `IntArray` em data class com `equals/hashCode` manuais

**Decisão:** `IrCode.pattern: IntArray` com overrides manuais de `equals` e `hashCode`.

**Por quê:**
- Kotlin `data class` não gera `equals/hashCode` estrutural para arrays — usa identidade de objeto.
- Dois `IrCode` com o mesmo padrão seriam considerados diferentes sem os overrides.
- Alternativa considerada: `List<Int>` — descartada por alocação de memória (boxing de Int) e porque a API `ConsumerIrManager.transmit()` já recebe `IntArray`.
- Solução: `pattern.contentEquals()` e `pattern.contentHashCode()` nos overrides manuais.

---

### D6 — Package `dev.ruam.irremote`

**Decisão:** Package separado do WispNex (`com.wispnex.*`).

**Por quê:**
- Este app é open source e sem fins comerciais — separar do domínio WispNex evita confusão de branding.
- Permite publicar na Play Store com conta pessoal independente da conta do SaaS.
- Convenção: `dev.` para projetos pessoais/open source, `com.wispnex.` para produtos comerciais.

---

### D7 — ConsumerIrManager via cast `as?` (nullable)

**Decisão:** `context.getSystemService(...) as? ConsumerIrManager` com operador nullable.

**Por quê:**
- `as ConsumerIrManager` (sem `?`) lança `ClassCastException` em dispositivos sem IR.
- `as?` retorna `null` em vez de crashar — o app continua funcional com aviso ao usuário.
- Todos os métodos de `IrManager` verificam `consumerIrManager != null` antes de operar.

---

## [2026-05-07] — Neumorphism Híbrido + TDAH-First

**Contexto:** O app usa dark mode obrigatório. A paleta original (#121212 / #1F1F1F / #4FC3F7) estava em uso durante os estágios iniciais. Ao avançar para o design visual, a equipe avaliou o neumorphism como linguagem de UI porque remetes a hardware físico (botões de controle remoto com profundidade táctil) — alinhado à proposta do app. A paleta foi substituída por tons mais quentes (#1A1D24 / #16181E) que aceitam sombras duplas com contraste suficiente.

**Decisão:** Neumorphism Híbrido — extrai apenas a estética 3D (sombras, profundidade, camadas) do neumorphism, mas mantém texto branco puro (#FFFFFF) e respeita WCAG AAA. Chamado de "híbrido" porque rejeita a característica mais problemática do neumorphism puro (texto cinza sobre superfície sutil de baixo contraste).

**Alternativas consideradas:**
- Neumorphism puro — rejeitada porque texto cinza sobre superfícies sutis falha WCAG AA/AAA. Especialmente crítico para usuários com TDAH que já têm dificuldade de foco; baixo contraste aumenta carga cognitiva.
- Manter paleta Material Design plana (#121212 / #1F1F1F) — rejeitada porque não comunica a metáfora de hardware físico que é central ao app de controle remoto. Botões sem profundidade parecem genéricos.
- Glassmorphism — considerado brevemente, descartado porque requer blur de fundo (RenderScript depreciado no Android, alternativas lentas em minSdk 21).

**Consequências esperadas:**
- Profundidade visual coerente com a metáfora de controle remoto físico (botões parecem pressionáveis).
- Contraste WCAG AAA garantido em todo texto — acessível para TDAH e baixa visão.
- Sombras duplas em XML são aproximações geométricas (layer-list com offsets), não gaussianas reais. A fidelidade visual é aceitável para Stage 0-6 mas será refinada.
- Cor `primary` (#4FC3F7) mantida como alias transitional — uma substituição prematura mapearia todos os botões existentes para vermelho (`accent_power`), quebrando layouts. Substituição individual planejada para Stage 7.
- Modo claro adiado indefinidamente: neumorphism em fundo claro tem contraste ainda pior do que em dark. Será retrabalhado do zero se necessário, planejado para v1.5.
- Animações de transição removidas via `overrideActivityTransition(0, 0)` — previne flash de tela branca entre activities, que causa desorientação em usuários com TDAH.

**Gatilhos de revisão:** Quando iniciar Stage 7 (refinamento visual), revisar D8 para substituir `btn_neumorphic_bg.xml` por `NeumorphicButton` custom view com `Paint.setShadowLayer()`. Revisar alias `primary` para fazer a substituição individual por `accent_power` onde aplicável.

**Arquivos afetados:**
- `app/src/main/res/values/colors.xml` — 12 canonical tokens + aliases legacy
- `app/src/main/res/values/themes.xml` — `bg_base` aplicado a statusBar, navBar e windowBackground
- `app/src/main/res/values/dimens.xml` — 11 novos tokens de dimensão
- `app/src/main/res/drawable/btn_neumorphic_bg.xml` — layer-list neumorphic (aproximação Stage 0, substituir em Stage 7)

---

## 2026-05-07: Transição visual Neumorphism Híbrido → Minimalismo Premium

**Contexto:** O app Universal IR Remote (controle remoto IR para Android) passou por
redesign completo da camada visual após validação funcional da lógica IR (LG confirmado
funcionando na sessão anterior).

**Decisão:** Abandonar neumorphism híbrido (sombras multicamada, gradientes de profundidade)
em favor de Minimalismo Premium inspirado no app Controlla.

**Alternativas consideradas:**
- Neumorphism híbrido (estado anterior) — rejeitado porque sombras multicamada com alpha baixo (<10%) são imperceptíveis em OLED calibrado, e o estilo gera fadiga visual em uso repetitivo (controle remoto implica sessões longas).
- Glassmorphism — rejeitado anteriormente (ver decisão acima); razões permanecem válidas.
- Material Design 3 (Dynamic Color) — rejeitado porque o sistema de cores dinâmico do M3 dilui o acento único (#FF3B30), que é uma regra de design intencional do Minimalismo Premium.

**Justificativa:**
- Neumorphism gera fadiga visual em uso repetitivo (controle remoto = sessões longas)
- Sombras multicamada com alpha baixo (<10%) são imperceptíveis em OLED calibrado
- TDAH-first: hierarquia por tamanho/cor é mais legível que por profundidade 3D
- Um único acento (vermelho #FF3B30) vs paleta multi-cor anterior = menos distração cognitiva

**Sistema novo:**
- Paleta: #0A0A0A (base) / #1C1C1E (surface) / #FF3B30 (accent único)
- Bordas sutis 1dp #2C2C2E substituindo sombras
- Pressed state por color change (#2C2C2E) substituindo animações de elevação
- Chips de streaming com cor oficial de cada marca no texto/borda

**Consequências esperadas:**
- Score visual subiu de 38/80 para 61/80 após a migração
- Hierarquia visual mais clara sem dependência de percepção de profundidade
- Pressed states instantâneos (color change) vs animações de elevação = resposta mais rápida percebida
- tokens anteriores (colors.xml, dimens.xml) precisaram de aliases de compatibilidade para não quebrar layouts existentes

**Gatilhos de revisão:** Reconsiderar se OLED puro (#000000) causar burn-in perceptível em uso intenso; nesse caso avaliar #0D0D0D como base. Revisar acento único se o app expandir para múltiplos contextos de uso além de controle remoto.

**Princípio adotado:** "Hierarquia por tamanho e cor, não por sombra"
**Inspiração:** Controlla (app de controle remoto premium)
