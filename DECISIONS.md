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
