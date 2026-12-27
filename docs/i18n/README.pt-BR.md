<p align="center">
  <img src="../assets/mewori_logo.png" alt="Logo do Mewori" width="160" />
</p>

<h1 align="center">Mewori</h1>

<details align="center">
  <summary>🌐 <strong>Idiomas (13)</strong> — Português (Brasil) · English · Türkçe · Deutsch · Español · +8</summary>
  <br />
  <p align="center">
    <a href="../../README.md">English</a> ·
    <a href="README.tr.md">Türkçe</a> ·
    <a href="README.de.md">Deutsch</a> ·
    <a href="README.es.md">Español</a> ·
    <a href="README.fr.md">Français</a> ·
    <a href="README.it.md">Italiano</a> ·
    <strong>Português (Brasil)</strong><br />
    <a href="README.id.md">Bahasa Indonesia</a> ·
    <a href="README.ru.md">Русский</a> ·
    <a href="README.ar.md">العربية</a> ·
    <a href="README.ja.md">日本語</a> ·
    <a href="README.ko.md">한국어</a> ·
    <a href="README.zh-CN.md">简体中文</a>
  </p>
</details>

<br />

<p align="center">
  <a href="https://github.com/tempestian/Mewori/releases/latest"><img src="https://img.shields.io/github/v/release/tempestian/Mewori?style=flat-square&color=D67A95&label=Release" alt="Última versão" /></a>
  <a href="https://github.com/tempestian/Mewori/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/tempestian/Mewori/ci.yml?branch=main&style=flat-square&label=Android%20CI" alt="Android CI" /></a>
  <a href="../../LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-7CB69D?style=flat-square" alt="Licença Apache 2.0" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026–36)-7BA9D9?style=flat-square" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Languages-13-9C89C9?style=flat-square" alt="13 idiomas" />
</p>

<p align="center">
  Um aplicativo Android local-first de <strong>agenda diária, rastreador de hábitos, lembretes e diário pessoal de memórias</strong> com um visual acolhedor em Material 3.<br />
  Sem contas, sem anúncios, sem sincronização em nuvem e sem rastreamento — seus planos, hábitos, alarmes e memórias ficam estritamente no seu dispositivo.
</p>

<p align="center">
  <a href="https://github.com/tempestian/Mewori/releases/latest">Baixar APK</a> ·
  <a href="https://tempestian.com/mewori">Site</a> ·
  <a href="https://github.com/tempestian/Mewori/issues">Relatar um bug</a> ·
  <a href="https://github.com/tempestian/Mewori/discussions">Discussões</a>
</p>

---

## Capturas de tela

<table>
  <tr>
    <td align="center"><img src="../assets/screenshots/pt-BR/01_calendar.webp" alt="Calendário" width="250" /><br /><sub><b>Calendário</b></sub></td>
    <td align="center"><img src="../assets/screenshots/pt-BR/02_daily_planner.webp" alt="Agenda diária" width="250" /><br /><sub><b>Agenda diária</b></sub></td>
    <td align="center"><img src="../assets/screenshots/pt-BR/03_diary_entry.webp" alt="Diário pessoal" width="250" /><br /><sub><b>Diário pessoal</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="../assets/screenshots/pt-BR/04_planned_upcoming.webp" alt="Planejados e hábitos" width="250" /><br /><sub><b>Planejados e hábitos</b></sub></td>
    <td align="center"><img src="../assets/screenshots/pt-BR/05_sticker_picker.webp" alt="Pacotes de adesivos" width="250" /><br /><sub><b>7 pacotes · 140 adesivos</b></sub></td>
    <td align="center"><img src="../assets/screenshots/pt-BR/06_amoled_dark.webp" alt="Modo escuro AMOLED" width="250" /><br /><sub><b>Modo escuro AMOLED</b></sub></td>
  </tr>
</table>

## Recursos

- **Motor unificado de planejamento, hábitos e lembretes:** Mantenha o **Calendário**, a **Agenda diária**, a central de **Planejados** e **5 widgets na tela inicial** sempre sincronizados:
  - **Rastreamento de hábitos e estatísticas:** Hábitos de Sim/Não e contáveis (metas `≥` / `≤` com unidades), metas semanais/mensais fixas ou flexíveis, estados diários personalizados, notas por dia, arquivamento, contagem de sequências (streaks), estatísticas de 30 dias, mapas de calor interativos de 8 semanas, gráficos de consistência de 6 meses e por dia da semana, além de importação com um toque do **Loop Habit Tracker** (`.db`, `.zip`, `.csv`).
  - **Tarefas:** Sempre marcáveis (`✓`), com alarmes exatos (`setAlarmClock`), alertas em tela cheia, sons de alarme padrão ou personalizados por tarefa (toque do sistema ou áudio local) e regras flexíveis de repetição (diário, dias úteis, fins de semana, dias personalizados da semana, mensal, anual) com conclusão independente para cada dia.
  - **Lembretes:** Feitos para contas, aluguel, compromissos e rotinas — opcionalmente marcáveis após pagar ou resolver, ou apenas como alertas puros, com reagendamento automático e histórico ao vivo de alarmes tocados, dispensados ou perdidos.
  - **Datas especiais e acompanhamento de ciclo:** Aniversários, datas comemorativas e marcos personalizados com contagem regressiva (*"em X dias"*) e lembretes antecipados, além de acompanhamento opcional do ciclo menstrual com previsão de fases e histórico com múltiplos registros.
- **Dois cadernos multipáginas distintos:**
  - **Agenda diária (`Ajanda`):** Agenda diária multipáginas com modelos de papel pautado, pontilhado, quadriculado, lavanda e sakura, escrita alinhada às linhas, tela de desenho (caneta, lápis, marca-texto, borracha por pixel e por traço inteiro, desfazer/refazer), notas de voz, cartões de mídia estilo Polaroid com prévia ao pressionar e segurar, prévias opcionais de links e virada de página em 3D ou rolagem vertical.
  - **Diário pessoal (`Hatıra Defteri`):** Linha do tempo tranquila de memórias com 6 humores, filtro por humor, lembranças de *Neste dia*, entradas de diário multipáginas, papel pautado/pontilhado/liso, adesivos, anexos de mídia e voz e **backlinks bidirecionais** conectando dias relacionados.
- **Sistemas de calendário e formato de hora:** Alterne livremente entre os calendários **Gregoriano**, **Hégira Solar (Jalali)** e **Hégira Lunar**, início de semana configurável (segunda/domingo), formatação nativa de datas CJK e formato de hora em 12h ou 24h.
- **7 pacotes de adesivos · 140 adesivos vetoriais exclusivos:** Decore tanto a Agenda diária quanto o Diário com 140 adesivos vetoriais recortados e nítidos, criados para papel Claro e Escuro AMOLED (*Gatinhos Mewori, Memórias e Humor, Agenda e Washi, Estações e Sakura, Café e Xícaras, Biscoitinhos, Bolinhos*) — com arrastar, redimensionar, girar, espelhar, adesivos recentes e modo estrito de bloqueio de edição (somente leitura).
- **Temas, tons de papel, ícones e 5 widgets:** Escolha entre **Papel de caderno clássico** (padrão) ou **Papel combinado com o tema** em 7 paletas artesanais + cores dinâmicas do papel de parede no Android 12+ nos modos Claro, Escuro e AMOLED preto puro, com adesivos de gatinho selecionáveis no canto, 14 ícones adaptáveis do aplicativo e **5 widgets na tela inicial adaptados ao tema** (**Hoje**, **Planejados**, **Hábitos**, **Humor semanal e diário** e **Acompanhamento de ciclo**).
- **Privacidade, busca e backups verificados:** Busca instantânea em tarefas, hábitos, lembretes, entradas do diário, legendas, notas de voz e `#tags`; bloqueio opcional do app por biometria/PIN com proteção contra capturas de tela nos apps recentes e privacidade nos widgets bloqueados; limpeza de armazenamento local e cache temporário; backup e restauração locais no formato `.mewori` com validação de integridade SHA-256, criptografia opcional **AES-256-GCM** (600.000 iterações PBKDF2), suporte a **Pasta de sincronização de backup automático** e recuperação de downgrade do banco de dados (retrocompatível com `.zip`).
- **13 idiomas e suporte completo a RTL:** Seletor de idioma integrado no app com suporte para **English**, **Türkçe**, **Deutsch**, **Español**, **Français**, **Italiano**, **Português (Brasil)**, **Bahasa Indonesia**, **Русский**, **العربية** (RTL completo), **日本語**, **한국어** e **简体中文**.

## Instalação

Baixe o APK assinado mais recente em [GitHub Releases](https://github.com/tempestian/Mewori/releases/latest) e instale-o diretamente no Android 8.0 ou superior. As versões oficiais são assinadas com uma chave de lançamento permanente para que futuras atualizações sejam instaladas por cima, sem precisar desinstalar.

## Detalhes técnicos

- **ID do pacote:** `com.tempestian.mewori`
- **Stack:** Kotlin, Jetpack Compose, Material 3, Hilt, Room (`v19`), DataStore, Coroutines/Flow — dependências AndroidX 100% open source, zero SDKs proprietários ou telemetria.
- **Compatibilidade:** Android 8.0+ (`minSdk 26`, `targetSdk 36`).
- **Arquitetura:** Veja [docs/ARCHITECTURE.md](../ARCHITECTURE.md).

## Compilação

### Pré-requisitos

O Mewori usa uma toolchain Android moderna — a maioria das falhas de build local ocorre por causa de um JDK antigo, SDK 36 ausente ou versão desatualizada da IDE/Gradle:

- **JDK 17** (por exemplo, Eclipse Temurin 17) — defina `JAVA_HOME` apontando para o JDK 17.
- **Android SDK Platform 36** e **Build-Tools 36** (`compileSdk 36`, `targetSdk 36`) — aponte `ANDROID_HOME` para o seu Android SDK ou crie um arquivo local `local.properties` com `sdk.dir=/path/to/Android/Sdk`.
- **Gradle Wrapper (`./gradlew`):** Use sempre o `./gradlew` incluído (`Gradle 9.6.0`, `AGP 9.5.3`, `Kotlin 2.4.10`, `KSP 2.3.12`) em vez de uma instalação global do Gradle. Se abrir o projeto no Android Studio, use uma versão compatível com AGP `9.5+`.

### Comandos

Compilar um APK de depuração (debug):

```bash
./gradlew assembleDebug
```

Executar testes unitários e lint:

```bash
./gradlew testDebugUnitTest lintDebug
```

Compilar um APK de lançamento não assinado, compatível com F-Droid (com `dependenciesInfo` e `vcsInfo` desativados para builds reproduzíveis):

```bash
./gradlew assembleRelease -PmeworiVersionName=0.6.2 -PmeworiVersionCode=32
```

> **Nota sobre builds reproduzíveis e SHA-256:** Arquivos locais como `local.properties` ou keystores de assinatura nunca fazem parte das entradas de código-fonte do build (`local.properties` apenas informa ao Gradle onde está o Android SDK). Os APKs oficiais do GitHub Releases são assinados com a chave privada de lançamento do projeto, por isso os hashes brutos diferem dos builds locais não assinados; para verificar a reprodutibilidade bit a bit em relação a um APK oficial, compare os builds não assinados ou copie a assinatura do lançamento para o seu APK não assinado recém-compilado usando `apksigcopier` (o mesmo método usado pelo F-Droid Reproducible Builds).

Para publicar um APK assinado no GitHub Releases, acione manualmente **Actions → Build & Publish APK Release → Run workflow** informando `version_name` e `version_code`.

## Contribuição, privacidade e segurança

- **Contribuição:** Leia [CONTRIBUTING.md](../../CONTRIBUTING.md) antes de abrir um pull request.
- **Política de Privacidade:** Veja [PRIVACY_POLICY.md](../../PRIVACY_POLICY.md).
- **Política de Segurança:** Relate vulnerabilidades de forma privada seguindo [SECURITY.md](../../SECURITY.md).

## Agradecimentos

- Agradecimento especial a **[mkkurisu](https://github.com/mkkurisu)** pelos relatos de bugs e sugestões cuidadosas de recursos.
- Agradecimento especial a **Elif ❤️** pelas ideias de pacotes de adesivos e sugestões criativas.

## Licença

Apache License 2.0 — veja [LICENSE](../../LICENSE).
