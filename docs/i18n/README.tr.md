<p align="center">
  <img src="../assets/mewori_logo.png" alt="Mewori Logo" width="160" />
</p>

<h1 align="center">Mewori</h1>

<details align="center">
  <summary>🌐 <strong>Diller (13)</strong> — English · Türkçe · Deutsch · Español · Français · +8</summary>
  <br />
  <p align="center">
    <a href="../../README.md">English</a> ·
    <strong>Türkçe</strong> ·
    <a href="README.de.md">Deutsch</a> ·
    <a href="README.es.md">Español</a> ·
    <a href="README.fr.md">Français</a> ·
    <a href="README.it.md">Italiano</a> ·
    <a href="README.pt-BR.md">Português (Brasil)</a><br />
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
  <a href="https://github.com/tempestian/Mewori/releases/latest"><img src="https://img.shields.io/github/v/release/tempestian/Mewori?style=flat-square&color=D67A95&label=Release" alt="Son Sürüm" /></a>
  <a href="https://github.com/tempestian/Mewori/actions/workflows/ci.yml"><img src="https://img.shields.io/github/actions/workflow/status/tempestian/Mewori/ci.yml?branch=main&style=flat-square&label=Android%20CI" alt="Android CI" /></a>
  <a href="../../LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-7CB69D?style=flat-square" alt="Apache 2.0 Lisansı" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026–36)-7BA9D9?style=flat-square" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Languages-13-9C89C9?style=flat-square" alt="13 Dil" />
</p>

<p align="center">
  Sıcak Material 3 tasarımına sahip, tamamen cihaz içi çalışan bir Android <strong>günlük planlayıcı, alışkanlık takipçisi, hatırlatıcı ve kişisel hatıra defteri</strong>.<br />
  Hesap yok, reklam yok, bulut eşitleme yok, takip yok — tüm planların, alışkanlıkların, alarmların ve anıların yalnızca kendi cihazında kalır.
</p>

<p align="center">
  <a href="https://github.com/tempestian/Mewori/releases/latest">APK İndir</a> ·
  <a href="https://tempestian.com/mewori">Web Sitesi</a> ·
  <a href="https://github.com/tempestian/Mewori/issues">Hata Bildir</a> ·
  <a href="https://github.com/tempestian/Mewori/discussions">Tartışmalar</a>
</p>

---

## Ekran Görüntüleri

<table>
  <tr>
    <td align="center"><img src="../assets/screenshots/tr/01_calendar.webp" alt="Takvim" width="250" /><br /><sub><b>Takvim</b></sub></td>
    <td align="center"><img src="../assets/screenshots/tr/02_daily_planner.webp" alt="Ajanda Defteri" width="250" /><br /><sub><b>Ajanda Defteri</b></sub></td>
    <td align="center"><img src="../assets/screenshots/tr/03_diary_entry.webp" alt="Hatıra Defteri" width="250" /><br /><sub><b>Hatıra Defteri</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="../assets/screenshots/tr/04_planned_upcoming.webp" alt="Planlananlar ve Alışkanlıklar" width="250" /><br /><sub><b>Planlananlar &amp; Alışkanlıklar</b></sub></td>
    <td align="center"><img src="../assets/screenshots/tr/05_sticker_picker.webp" alt="Çıkartma Paketleri" width="250" /><br /><sub><b>7 Paket · 140 Çıkartma</b></sub></td>
    <td align="center"><img src="../assets/screenshots/tr/06_amoled_dark.webp" alt="AMOLED Koyu Mod" width="250" /><br /><sub><b>AMOLED Koyu Mod</b></sub></td>
  </tr>
</table>

## Özellikler

- **Birleşik Planlama, Alışkanlık ve Hatırlatıcı Sistemi:** **Takvim**, **Ajanda Defteri**, **Planlananlar** ekranı ve **5 Ana Ekran Widget'ı** kusursuz biçimde senkronize çalışır:
  - **Alışkanlık Takibi & İstatistikler:** Evet/Hayır ve Sayılabilir (birimli `≥` / `≤` hedefler) alışkanlıklar, sabit veya esnek haftalık/aylık hedefler, özel günlük durumlar, gün bazlı notlar, arşivleme, seri (streak) takibi, 30 günlük istatistikler, etkileşimli 8 haftalık ısı haritaları, 6 aylık ve haftanın günlerine göre tutarlılık grafikleri ve tek dokunuşla **Loop Habit Tracker** içe aktarma (`.db`, `.zip`, `.csv`).
  - **Görevler:** Her zaman tiklenebilir (`✓`), kesin alarmlar (`setAlarmClock`), tam ekran alarm uyarıları, varsayılan veya görev bazlı özel alarm sesleri (sistem zil sesi veya yerel ses dosyası) ve gün bazlı bağımsız tamamlama destekli esnek tekrarlama kuralları (günlük, hafta içi, hafta sonu, özel haftalık günler, aylık, yıllık).
  - **Hatırlatmalar:** Faturalar, kira, randevular ve rutinler için — ödenip halledildiğinde isteğe bağlı işaretlenebilir veya yalnızca uyarı odaklı hatırlatmalar, otomatik yeniden zamanlama ve canlı çalan/kapatılan/kaçırılan alarm geçmişi.
  - **Özel Günler & Döngü Takibi:** Doğum günleri, yıldönümleri ve özel tarihler için geri sayım (*"X gün kaldı"*) ve önceden hatırlatma; ayrıca evre tahminleri ve çoklu kayıtlı Döngü Geçmişi ile isteğe bağlı regl/döngü takibi.
- **İki Farklı Çok Sayfalı Defter Deneyimi:**
  - **Ajanda Defteri (Günlük Planlayıcı):** Çizgili, noktalı, kareli, lavanta ve sakura sayfa şablonlarıyla çok sayfalı günlük ajanda; satıra oturan yazım, çizim tuvali (kalem, kurşun kalem, fosforlu kalem, piksel ve tam çizgi silgisi, geri/ileri al), sesli notlar, basılı tutarak hızlı önizlemeli Polaroid medya kartları, isteğe bağlı bağlantı önizlemeleri ve 3D sayfa çevirme veya dikey kaydırma.
  - **Hatıra Defteri (Kişisel Günlük):** 6 farklı ruh hali ve ruh hali filtresine sahip sakin kronolojik anı akışı, *Tarihte Bugün* anıları, çok sayfalı günlük kayıtları, çizgili/noktalı/sade günlük kağıdı, çıkartmalar, medya ve ses ekleri ile ilgili günleri birbirine bağlayan **çift yönlü bağlı anılar**.
- **Takvim Sistemleri & Saat Biçimi:** **Miladi**, **Şemsi Hicri (Celâlî)** ve **Kameri Hicri** takvimleri arasında anında geçiş; ayarlanabilir hafta başlangıcı (Pazartesi/Pazar), yerel CJK tarih biçimlendirmesi ve 12 veya 24 saat seçimi.
- **7 Çıkartma Paketi · 140 Özel Vektör Çıkartma:** Hem Ajanda hem Hatıra Defteri'ni Açık ve AMOLED Koyu kağıtlar için özel tasarlanmış 140 keskin kenarlı vektör çıkartmayla süsle (*Mewori Kedileri, Anı & Ruh Hali, Ajanda & Washi, Mevsimsel & Sakura, Kafe & Fincanlar, Kurabiye Karakterler, Suratlı Pastalar*) — sürükle, boyutlandır, döndür, çevir, son kullanılanlar ve salt okunur düzenleme kilidi modu.
- **Temalar, Kağıt Tonları, Simgeler & 5 Widget:** 7 el yapımı renk paleti + Android 12+ Duvar Kağıdı dinamik rengiyle Açık, Koyu ve saf siyah AMOLED modlarında **Klasik Defter Kağıdı** (varsayılan) veya **Temaya Uyumlu Kağıt** seçimi; seçilebilir köşe kedisi çıkartmaları, 14 uyarlanabilir uygulama simgesi ve **5 tema uyumlu ana ekran widget'ı** (**Bugün**, **Planlananlar**, **Alışkanlıklar**, **Günlük & Haftalık Ruh Hali** ve **Döngü Takibi**).
- **Gizlilik, Arama & Doğrulamalı Yedekleme:** Görevler, alışkanlıklar, hatırlatmalar, günlük kayıtları, medya açıklamaları, sesli notlar ve `#etiket` içinde anlık arama; son uygulamalar ekran görüntüsü korumalı ve kilitli widget gizliliğine sahip isteğe bağlı biyometrik/PIN uygulama kilidi; yerel depolama ve geçici önbellek temizliği; SHA-256 bütünlük doğrulamalı, isteğe bağlı **AES-256-GCM** şifreli (600.000 PBKDF2 turu), **Otomatik Yedekleme Eşitleme Klasörü** destekli ve veritabanı sürüm düşürme kurtarmalı yerel `.mewori` yedekleme ve geri yükleme (eski `.zip` yedekleriyle uyumlu).
- **13 Dil & Tam RTL Desteği:** Uygulama içi dil seçiciyle **English**, **Türkçe**, **Deutsch**, **Español**, **Français**, **Italiano**, **Português (Brasil)**, **Bahasa Indonesia**, **Русский**, **العربية** (tam RTL), **日本語**, **한국어** ve **简体中文** desteği.

## Kurulum

En güncel imzalı APK dosyasını [GitHub Releases](https://github.com/tempestian/Mewori/releases/latest) sayfasından indirip Android 8.0 ve üzeri cihazınıza doğrudan kurabilirsiniz. Resmî sürümler kalıcı bir release anahtarıyla imzalandığı için gelecek güncellemeler uygulamayı silmeden üzerine kurulur.

## Teknik Bilgiler

- **Paket Adı (`applicationId`):** `com.tempestian.mewori`
- **Teknoloji Yığını:** Kotlin, Jetpack Compose, Material 3, Hilt, Room (`v19`), DataStore, Coroutines/Flow — %100 açık kaynak AndroidX bağımlılıkları, sıfır kapalı kaynak SDK veya analitik.
- **Uyumluluk:** Android 8.0+ (`minSdk 26`, `targetSdk 36`).
- **Mimari:** Detaylar için [docs/ARCHITECTURE.md](../ARCHITECTURE.md).

## Derleme

### Gereksinimler

Mewori güncel bir Android derleme zinciri kullanır — yerel derleme hatalarının çoğu eski bir JDK, eksik SDK 36 veya eski bir IDE/Gradle sürümünden kaynaklanır:

- **JDK 17** (ör. Eclipse Temurin 17) — `JAVA_HOME` değişkenini JDK 17'ye ayarlayın.
- **Android SDK Platform 36** ve **Build-Tools 36** (`compileSdk 36`, `targetSdk 36`) — `ANDROID_HOME` ortam değişkenini Android SDK dizininize yönlendirin veya proje kökünde `sdk.dir=/path/to/Android/Sdk` içeren yerel bir `local.properties` dosyası oluşturun.
- **Gradle Wrapper (`./gradlew`):** Sistemde kurulu Gradle yerine her zaman repodaki `./gradlew` betiğini kullanın (`Gradle 9.6.0`, `AGP 9.5.3`, `Kotlin 2.4.10`, `KSP 2.3.12`). Android Studio ile açacaksanız AGP `9.5+` destekleyen bir sürüm kullanın.

### Komutlar

Debug APK derlemek için:

```bash
./gradlew assembleDebug
```

Birim testlerini ve lint kontrollerini çalıştırmak için:

```bash
./gradlew testDebugUnitTest lintDebug
```

F-Droid uyumlu, imzasız bir Release APK derlemek için (tekrarlanabilir derlemeler için `dependenciesInfo` ve `vcsInfo` devre dışıdır):

```bash
./gradlew assembleRelease -PmeworiVersionName=0.6.2 -PmeworiVersionCode=32
```

> **Tekrarlanabilir Derlemeler (Reproducible Builds) & SHA-256 Notu:** `local.properties` veya imzalama keystore dosyaları gibi yerel dosyalar hiçbir zaman kaynak derleme girdilerine dahil edilmez (`local.properties` yalnızca Gradle'a Android SDK konumunu bildirir). Resmî GitHub Release APK'ları projenin özel release anahtarıyla imzalandığı için ham dosya özetleri (hash) imzasız yerel derlemelerden farklıdır; resmî bir Release APK'ya karşı bit-bit tekrarlanabilirliği doğrulamak için imzasız derlemeleri karşılaştırabilir veya `apksigcopier` aracıyla (F-Droid Reproducible Builds'ın kullandığı yöntem) resmî imzayı kendi derlediğiniz imzasız APK'ya kopyalayabilirsiniz.

GitHub Releases üzerinde imzalı bir APK yayınlamak için **Actions → Build & Publish APK Release → Run workflow** iş akışını `version_name` ve `version_code` parametreleriyle manuel olarak tetikleyin.

## Katkı, Gizlilik ve Güvenlik

- **Katkıda Bulunma:** Pull request açmadan önce [CONTRIBUTING.md](../../CONTRIBUTING.md) dosyasını okuyun.
- **Gizlilik Politikası:** Detaylar için [PRIVACY_POLICY.md](../../PRIVACY_POLICY.md).
- **Güvenlik Politikası:** Güvenlik açıklarını [SECURITY.md](../../SECURITY.md) yönergelerine göre gizli olarak bildirin.

## Teşekkürler

- Hata bildirimleri ve değerli özellik geri bildirimleri için **[mkkurisu](https://github.com/mkkurisu)**'ya özel teşekkürler.
- Çıkartma paketi fikirleri ve yaratıcı önerileri için **Elif ❤️**'e özel teşekkürler.

## Lisans

Apache License 2.0 — detaylar için [LICENSE](../../LICENSE) dosyasına bakın.
