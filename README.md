# Universal IR Remote

Controle remoto universal via IR blaster para Android. 100% offline, sem conta, sem anúncios, sem telemetria.

Desenvolvido especificamente para usuários com TDAH: interface minimalista, botões grandes, sem animações automáticas, dark mode por padrão.

## Status dos Stages

| Stage | Descrição | Status |
|-------|-----------|--------|
| Stage 0 | Setup do projeto (scaffold, build, estrutura) | Concluído |
| Stage 1 | Detecção de IR Blaster + tela de teste | Concluído |
| Stage 2 | Primeiro disparo IR (Power hardcoded) | Concluído |
| Stage 3 | LG completa | Concluído |
| Stage 4 | Samsung completa | Concluído |
| Stage 5 | TCL / AOC / Philips / Philco / Sony | Concluído |
| Stage 6 | SharedPreferences (memória de marca) | Concluído |
| Stage 7 | Polimento visual TDAH-first | Concluído |
| Stage 8 | APK assinado para distribuição | Concluído |

## Stack Técnica

| Camada | Tecnologia |
|--------|-----------|
| Linguagem | Kotlin 1.9+ |
| Build | Gradle 8.7 + Kotlin DSL |
| Min SDK | 21 (Android 5.0) |
| Target SDK | 34 (Android 14) |
| Java | 17 |
| View System | XML clássico (sem Jetpack Compose) |
| Arquitetura | MVVM lite |
| Hardware | ConsumerIrManager |
| Persistência | SharedPreferences |

## Marcas Suportadas (MVP v1.0)

LG · Samsung · TCL · AOC · Philips · Philco · Sony

## Fora do Escopo MVP (v2.0)

- Multilaser, Positivo, CCE
- Modo scan automático
- Ar-condicionado, projetor, soundbar
- Modo touchpad (cursor virtual)
- Sincronização Smart TV via Wi-Fi

## Como Buildar Localmente

**Pré-requisitos:**
- Java 17+ (`java -version`)
- Android SDK com API 34+ (`ANDROID_HOME` configurado)
- Criar `local.properties` na raiz com: `sdk.dir=/caminho/para/android/sdk`

```bash
# Debug APK
./gradlew assembleDebug

# Instalar no dispositivo conectado
./gradlew installDebug
```

**Dispositivo de referência:** Xiaomi Poco X6 Pro 5G (codename: duchamp) — IR blaster confirmado.

## Licença

MIT — veja [LICENSE](LICENSE).
