<p align="center">
  <img src="../assets/mewori_logo.png" alt="Mewori 로고" width="160" />
</p>

<h1 align="center">Mewori</h1>

<details align="center">
  <summary>🌐 <strong>언어 (13)</strong> — 한국어 · English · Türkçe · Deutsch · Español · +8</summary>
  <br />
  <p align="center">
    <a href="../../README.md">English</a> ·
    <a href="README.tr.md">Türkçe</a> ·
    <a href="README.de.md">Deutsch</a> ·
    <a href="README.es.md">Español</a> ·
    <a href="README.fr.md">Français</a> ·
    <a href="README.it.md">Italiano</a> ·
    <a href="README.pt-BR.md">Português (Brasil)</a><br />
    <a href="README.id.md">Bahasa Indonesia</a> ·
    <a href="README.ru.md">Русский</a> ·
    <a href="README.ar.md">العربية</a> ·
    <a href="README.ja.md">日本語</a> ·
    <strong>한국어</strong> ·
    <a href="README.zh-CN.md">简体中文</a>
  </p>
</details>

<br />

<p align="center">
  <a href="https://github.com/tempestian/Mewori/releases/latest"><img src="https://img.shields.io/github/v/release/tempestian/Mewori?style=flat-square&color=D67A95&label=Release" alt="최신 릴리스" /></a>
  <a href="https://github.com/tempestian/Mewori/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/tempestian/Mewori/ci.yml?branch=main&style=flat-square&label=Android%20CI" alt="Android CI" /></a>
  <a href="../../LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-7CB69D?style=flat-square" alt="Apache 2.0 라이선스" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026–36)-7BA9D9?style=flat-square" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Languages-13-9C89C9?style=flat-square" alt="13개 언어 지원" />
</p>

<p align="center">
  따뜻한 Material 3 디자인으로 완성한 로컬 퍼스트 Android <strong>데일리 플래너, 습관 트래커, 알림 앱, 개인 추억 일기장</strong>.<br />
  계정도, 광고도, 클라우드 동기화도, 추적도 없습니다 — 모든 계획과 습관, 알람, 추억은 오직 내 기기에만 안전하게 보관됩니다.
</p>

<p align="center">
  <a href="https://github.com/tempestian/Mewori/releases/latest">APK 다운로드</a> ·
  <a href="https://tempestian.com/mewori">웹사이트</a> ·
  <a href="https://github.com/tempestian/Mewori/issues">버그 제보</a> ·
  <a href="https://github.com/tempestian/Mewori/discussions">토론</a>
</p>

---

## 스크린샷

<table>
  <tr>
    <td align="center"><img src="../assets/screenshots/ko/01_calendar.webp" alt="달력" width="250" /><br /><sub><b>달력</b></sub></td>
    <td align="center"><img src="../assets/screenshots/ko/02_daily_planner.webp" alt="데일리 플래너" width="250" /><br /><sub><b>데일리 플래너</b></sub></td>
    <td align="center"><img src="../assets/screenshots/ko/03_diary_entry.webp" alt="개인 일기장" width="250" /><br /><sub><b>개인 일기장</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="../assets/screenshots/ko/04_planned_upcoming.webp" alt="예정 및 습관" width="250" /><br /><sub><b>예정 및 습관</b></sub></td>
    <td align="center"><img src="../assets/screenshots/ko/05_sticker_picker.webp" alt="스티커 팩" width="250" /><br /><sub><b>7개 팩 · 140종 스티커</b></sub></td>
    <td align="center"><img src="../assets/screenshots/ko/06_amoled_dark.webp" alt="AMOLED 다크 모드" width="250" /><br /><sub><b>AMOLED 다크 모드</b></sub></td>
  </tr>
</table>

## 주요 기능

- **통합 플래닝 · 습관 · 알림 엔진:** **달력**, **데일리 플래너**, **예정 허브**, 그리고 **홈 화면 위젯 5종**이 끊김 없이 하나로 동기화됩니다.
  - **습관 트래킹 및 분석:** 예/아니오 습관과 수치 기록형(단위 지정 가능한 `≥` / `≤` 목표) 습관을 모두 지원합니다. 고정 또는 유연한 주간·월간 목표, 사용자 지정 일별 상태, 날짜별 메모, 보관 처리, 연속 달성 기록(스트릭), 30일 통계, 인터랙티브 8주 히트맵, 6개월 및 요일별 달성 차트는 물론, **Loop Habit Tracker** 원탭 가져오기(`.db`, `.zip`, `.csv`)까지 제공합니다.
  - **할 일:** 언제든 완료 체크(`✓`)할 수 있으며, 정확한 알람(`setAlarmClock`), 전체 화면 알림, 기본 또는 할 일별 맞춤 알람음(시스템 벨소리 또는 로컬 오디오), 날짜별 독립 완료가 가능한 유연한 반복 규칙(매일, 평일, 주말, 요일 지정, 매월, 매년)을 지원합니다.
  - **알림(리마인더):** 공과금, 월세, 약속, 루틴에 최적화되어 있습니다. 결제·처리 후 체크할 수 있는 선택형 체크와 순수 알림 전용 모드를 모두 지원하며, 자동 재예약과 울림/해제/놓친 알람 실시간 기록을 제공합니다.
  - **기념일 및 생리 주기 트래커:** 생일, 기념일, 중요한 날을 디데이 카운트다운(*"X일 후"*) 및 사전 알림과 함께 관리하고, 단계별 예측과 다중 주기 기록을 지원하는 선택형 **생리 주기 트래커**도 함께 사용할 수 있습니다.
- **성격이 뚜렷한 두 가지 멀티 페이지 노트북:**
  - **데일리 플래너 (`Ajanda`):** 줄노트, 도트, 모눈, 라벤더, 벚꽃 속지 템플릿을 지원하는 다중 페이지 일일 플래너입니다. 줄 간격에 딱 맞춘 글쓰기, 드로잉 캔버스(펜, 연필, 형광펜, 픽셀·획 단위 지우개, 실행 취소/다시 실행), 음성 메모, 길게 눌러 미리 보는 폴라로이드 미디어 카드, 선택형 링크 미리 보기, 3D 페이지 넘김 또는 세로 스크롤을 지원합니다.
  - **개인 일기장 (`Hatıra Defteri`):** 6가지 기분과 기분별 필터링, *과거의 오늘* 추억 회상, 다중 페이지 일기, 줄노트/도트/무지 일기 속지, 스티커, 사진 및 음성 첨부, 그리고 서로 연관된 날을 연결하는 **양방향 백링크**를 갖춘 차분한 시간순 추억 피드입니다.
- **다양한 역법과 시간 표시:** **그레고리력**, **태양 히즈라력(잘랄리력)**, **태음 히즈라력**을 자유롭게 전환할 수 있으며, 주 시작 요일(월요일/일요일), 자연스러운 CJK 날짜 표기, 12시간/24시간 형식을 지원합니다.
- **7개 스티커 팩 · 140종 맞춤 벡터 스티커:** 라이트 속지와 AMOLED 다크 속지 모두에 선명하게 어우러지는 140종의 다이컷 벡터 스티커(*Mewori Cats, Memories & Mood, Planner & Washi, Seasonal & Sakura, Cafe & Cups, Cookie Buddies, Cake Faces*)로 데일리 플래너와 일기장을 꾸며 보세요. 드래그, 크기 조절, 회전, 좌우 반전, 최근 사용 스티커, 실수 방지를 위한 읽기 전용 잠금 모드를 지원합니다.
- **테마, 속지 톤, 앱 아이콘 & 5종 위젯:** **클래식 노트 속지**(기본값) 또는 **테마 맞춤 속지** 중에서 선택할 수 있으며, 엄선된 7가지 팔레트와 Android 12+ 배경화면 동적 컬러를 라이트, 다크, 완전 블랙 AMOLED 모드로 즐길 수 있습니다. 모서리 고양이 스티커, 14종의 어댑티브 앱 아이콘, 그리고 테마에 맞춰 변하는 **홈 화면 위젯 5종**(**Mewori 오늘**, **Mewori 예정**, **Mewori 습관**, **Mewori 일기장 및 주간 기분**, **Mewori 생리 주기 트래커**)을 제공합니다.
- **프라이버시, 즉시 검색 & 검증된 백업:** 할 일, 습관, 알림, 일기, 캡션, 음성 메모, `#태그` 전체를 즉시 검색할 수 있습니다. 생체 인증/PIN 앱 잠금(최근 앱 화면 캡처 방지 및 잠금 시 위젯 내용 보호 포함), 로컬 저장 공간 및 임시 캐시 정리, 그리고 SHA-256 무결성 검증, 선택형 **AES-256-GCM** 암호화(PBKDF2 600,000회 반복), **자동 백업 동기화 폴더**, 데이터베이스 다운그레이드 복구를 지원하는 로컬 `.mewori` 백업 및 복원(`.zip` 하위 호환)을 제공합니다.
- **13개 언어 및 완전한 RTL 지원:** 앱 내 언어 선택기로 **English**, **Türkçe**, **Deutsch**, **Español**, **Français**, **Italiano**, **Português (Brasil)**, **Bahasa Indonesia**, **Русский**, **العربية**(완전한 RTL 지원), **日本語**, **한국어**, **简体中文**을 지원합니다.

## 설치 방법

[GitHub Releases](https://github.com/tempestian/Mewori/releases/latest)에서 최신 서명된 APK를 다운로드하여 Android 8.0 이상 기기에 바로 설치하세요. 공식 릴리스는 영구 릴리스 키로 서명되므로, 향후 업데이트 시 앱을 삭제하지 않고 그대로 덮어써 업데이트할 수 있습니다.

## 기술 사양

- **패키지 ID:** `com.tempestian.mewori`
- **기술 스택:** Kotlin, Jetpack Compose, Material 3, Hilt, Room(`v19`), DataStore, Coroutines/Flow — 100% 오픈소스 AndroidX 의존성만 사용하며 독점 SDK나 분석 도구는 전혀 포함하지 않습니다.
- **호환성:** Android 8.0 이상 (`minSdk 26`, `targetSdk 36`)
- **아키텍처:** [docs/ARCHITECTURE.md](../ARCHITECTURE.md)를 참고하세요.

## 직접 빌드하기

### 사전 요구 사항

Mewori는 최신 Android 툴체인을 사용합니다. 로컬 빌드 오류의 대부분은 구버전 JDK, SDK 36 누락, 또는 구버전 IDE/Gradle에서 발생합니다.

- **JDK 17** (예: Eclipse Temurin 17) — `JAVA_HOME`을 JDK 17로 설정하세요.
- **Android SDK Platform 36** 및 **Build-Tools 36** (`compileSdk 36`, `targetSdk 36`) — `ANDROID_HOME`을 Android SDK 경로로 지정하거나, `sdk.dir=/path/to/Android/Sdk`가 담긴 로컬 `local.properties` 파일을 생성하세요.
- **Gradle Wrapper (`./gradlew`):** 시스템에 설치된 Gradle 대신 반드시 프로젝트에 포함된 `./gradlew`(`Gradle 9.6.0`, `AGP 9.5.3`, `Kotlin 2.4.10`, `KSP 2.3.12`)를 사용하세요. Android Studio에서 열 때는 `AGP 9.5+`를 지원하는 버전을 사용해야 합니다.

### 빌드 명령어

디버그 APK 빌드:

```bash
./gradlew assembleDebug
```

유닛 테스트 및 Lint 실행:

```bash
./gradlew testDebugUnitTest lintDebug
```

미서명 F-Droid 친화적 릴리스 APK 빌드(재현 가능한 빌드를 위해 `dependenciesInfo` 및 `vcsInfo` 비활성화):

```bash
./gradlew assembleRelease -PmeworiVersionName=0.6.2 -PmeworiVersionCode=32
```

> **재현 가능한 빌드(Reproducible Builds) 및 SHA-256 안내:** `local.properties`나 서명 키스토어 같은 로컬 파일은 소스 빌드 입력에 포함되지 않습니다(`local.properties`는 Gradle에 Android SDK 위치만 알려줍니다). 공식 GitHub Release APK는 프로젝트의 비공개 릴리스 키로 서명되므로, 원본 파일 해시값은 로컬의 미서명 빌드와 다릅니다. 공식 릴리스 APK와 비트 단위 재현성을 검증하려면 미서명 빌드끼리 비교하거나 `apksigcopier`(F-Droid Reproducible Builds와 동일한 방식)로 공식 릴리스 서명을 직접 빌드한 미서명 APK에 복사해 비교하세요.

GitHub Releases에 서명된 APK를 배포하려면 **Actions → Build & Publish APK Release → Run workflow**에서 `version_name`과 `version_code`를 입력해 수동 실행합니다.

## 기여, 개인정보 보호 및 보안

- **기여하기:** Pull Request를 열기 전에 [CONTRIBUTING.md](../../CONTRIBUTING.md)를 읽어 주세요.
- **개인정보 처리방침:** [PRIVACY_POLICY.md](../../PRIVACY_POLICY.md)를 확인하세요.
- **보안 정책:** 보안 취약점은 [SECURITY.md](../../SECURITY.md)의 안내에 따라 비공개로 제보해 주세요.

## 감사의 말

- 버그 제보와 세심한 기능 피드백을 보내주신 **[mkkurisu](https://github.com/mkkurisu)** 님께 깊이 감사드립니다.
- 스티커 팩 아이디어와 창의적인 제안을 함께해 준 **Elif ❤️**에게 특별한 감사를 전합니다.

## 라이선스

Apache License 2.0 — 자세한 내용은 [LICENSE](../../LICENSE)를 참고하세요.
