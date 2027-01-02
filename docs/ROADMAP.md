# Mewori Roadmap

This roadmap outlines Mewori's upcoming release milestones.  
Each `0.x.1`–`0.x.5` release focuses on a small, cohesive set of goals plus bug fixes, followed by a major `0.(x+1).0` milestone.

---

## Upcoming Releases

### `v0.6.4` — Notebook Templates, Planned Timeline & Alarm Polish
- Refine Daily Page and Diary paper templates (lined, dotted, grid, blank, sakura, and lavender clarity, spacing, mini preview pickers, and visual polish across Light, Dark, and AMOLED themes).
- Sort the *Planned & Upcoming* timeline chronologically by date and time with clear day/period grouping.
- Alarm reliability, pager crash fix on 3+ page notes, and community bug fixes.

### `v0.6.5` — Backup Reliability, Multi-Time Alarms, Minimal Mode & Calendar Clarity
- Raise backup archive size/entry limits (export & import), surface auto-backup failure states cleanly instead of failing silently, and skip redundant re-compression of already-compressed media inside `.mewori` archives (`Deflater.NO_COMPRESSION`) (`#62`).
- Support multiple alarm times per reminder and per-weekday alarm schedules, with a task time model prepared for optional task scheduling (`#28`).
- Add an optional **Minimal Mode (Diary-Only)** in Settings with Settings and a quick calendar popup in Diary's toolbar (`#29`).
- Improve calendar activity indicators to clearly distinguish journal/planner content, habit completions, and scheduled tasks/reminders (`#32`).

### `v0.7.0` — Today-Focused Home Dashboard, Task Time Scheduling & Planned Redesign
- Add optional start/end time and duration scheduling to Tasks (`#34`).
- Redesign Home into a calm, Today-focused Dashboard matching Mewori's cozy notebook and stationery aesthetic while keeping quick calendar access (`#30`).
- Redesign *Planned*'s All view with category grouping, compact category summary cards, and status filters (`#31`).

### `v0.7.1` — Recently Deleted & Data Recovery Safety
- Add a unified **Recently Deleted** section (soft-delete, restore with attachments/references, permanent delete, and configurable retention cleanup) across content types (`#55`).

### `v0.7.2` — Mewori Stationery Widget Overhaul & Cozy Sticker Expansion
- Redesign all home screen widgets (**Today**, **Planned**, **Habits**, **Diary & Mood**, and **Cycle**) to match Mewori's signature cozy notebook aesthetic and the updated Home/time model (`#23`, `#24`, `#25`):
  - Planner & diary paper textures (lined, dotted, and pastel stationery backgrounds),
  - Mewori cat accents,
  - Full visual harmony across all 7 palettes, Material You dynamic color, Light/Dark/AMOLED modes, and AppLock privacy redaction.
- Expand the built-in lightweight sticker catalog with new cozy sets while keeping `.mewori` backup archives compact (`#20`).

### `v0.7.3` — Diary Drawing & Free-Placement Photo/Sticker Gestures
- Add an optional **Free-Placement Photo Layout** mode in Diary alongside direct multi-touch gestures (pinch to resize, two-finger rotate, drag) for both stickers and free-placed photos (`#46`).
- Extend Daily Page's drawing tools into Diary while keeping the writing flow clean (`#37`).

### `v0.7.4` — Lightweight Rich Text Formatting & Human-Readable Export
- Add lightweight inline rich text formatting (bold, italic, underline, strikethrough, and theme-aware accents/highlights) across Daily Page and Diary while preserving lined-paper baseline alignment (`#36`).
- Expand local export options with batch/date-range PDF and Markdown/plain-text export (with optional media folder) alongside `.mewori` full backups (`#59`).

### `v0.7.5` — Local Media Optimization, Gallery Polish & 15+ Languages
- Add a local storage overview with user-initiated photo compression and FOSS on-device 720p video optimization (via AndroidX Media3 Transformer, preserving HDR and lossless `.mewori` backups) (`#47`).
- Improve the Media Gallery experience (`#48`) and add compact attachment previews to Diary list items (`#39`).
- Expand app localization to 15+ languages with 100% string parity and refresh localized Fastlane/F-Droid store metadata and screenshots on the finalized UI (`#21`, `#22`).

### `v0.8.0` — Search, Favorites, Extended Backlinks & On This Day
- Add optional advanced filters to Search (`#57`) and lightweight Favorites/Bookmarking (`#56`).
- Extend backlink/reference cards to Planned items (`#38`) and habit milestone snapshots (`#41`).
- Enhance the *On This Day* memory browsing experience across years (`#40`).

### `v0.8.x` — Habit Depth, Content Templates & Unified Life Overview
- Add a compact overall Habit summary inside Habits (`#50`) and duration units for countable habits (`#51`).
- Add reusable local writing templates for Diary and Daily Page (`#58`).
- Introduce a unified **Life Overview & Review** screen starting with weekly reflection and summaries (`#33`), plus optional shareable reflection image cards (`#42`).

---

## Release & Contribution Policy

- **F-Droid & Privacy First:** 100% open-source, offline-first, zero trackers, and zero proprietary Google Play Services dependencies.
- **Issues & PRs:** Critical bugs are shipped immediately as hotfixes; minor bugs join the active milestone; new feature requests are triaged into future milestones or the backlog.
- **Track Progress:** See [GitHub Milestones](https://github.com/tempestian/Mewori/milestones) for live issue and PR tracking.

---

<details>
<summary>🇹🇷 Türkçe Yol Haritası</summary>

### `v0.6.4` — Defter Şablonları, Planlananlar Zaman Çizelgesi & Alarm İyileştirmeleri
- Günlük Sayfa ve Hatıra Defteri kağıt şablonlarının (çizgili, noktalı, kareli, boş, sakura, lavanta) Açık, Koyu ve AMOLED temalarda görsel kalitesi, okunabilirliği ve mini önizlemeli seçicisi.
- *Planlananlar ve Yaklaşanlar* listesinin tarih ve saate göre kronolojik sıralanması ve dönem bazlı gruplanması.
- Alarm güvenilirliği, 3+ sayfalı notlarda çökme düzeltmesi ve topluluk hata düzeltmeleri.

### `v0.6.5` — Yedekleme Güvenilirliği, Çoklu Alarm, Minimal Mod & Takvim Netliği
- Yedekleme boyut/dosya sınırlarının (dışa ve içe aktarım) güvenli biçimde yükseltilmesi, sessiz yutulan otomatik yedekleme hatalarının kullanıcıya bildirilmesi ve `.mewori` paketi içinde zaten sıkıştırılmış medyaların gereksiz yeniden sıkıştırılmaması (`Deflater.NO_COMPRESSION`) (`#62`).
- Tek hatırlatıcıya çoklu alarm saati ve haftanın gününe göre farklı saat desteği (`#34` görev zamanlama modeline uyumlu şemayla) (`#28`).
- Ayarlardan açılabilen **Minimal Mod (Yalnızca Hatıra Defteri)**; Günlük üst çubuğunda Ayarlar ve hızlı takvim açılır penceresi (`#29`).
- Takvim aktivite göstergelerinin günlük/ajanda içeriği, tamamlanan alışkanlık ve görevleri net ayıracak şekilde iyileştirilmesi (`#32`).

### `v0.7.0` — Bugün Odaklı Ana Ekran, Görev Zamanlama & Planlananlar Yenilemesi
- Görevlere opsiyonel başlangıç/bitiş saati ve süre bloğu eklenmesi (`#34`).
- Ana Ekranın Mewori'nin sıcak defter ve kırtasiye estetiğine uygun, takvime hızlı erişimli bir **Bugün Panosu (Today Dashboard)** olarak yeniden tasarlanması (`#30`).
- *Planlananlar* "Tümü" görünümünün kategori grupları, özet kartları ve durum filtreleriyle yenilenmesi (`#31`).

### `v0.7.1` — Son Silinenler & Veri Kurtarma Güvenliği
- Tüm içerik türleri için birleşik **Son Silinenler** (soft-delete, ek ve referanslarla geri yükleme, kalıcı silme ve yapılandırılabilir otomatik temizleme) altyapısı (`#55`).

### `v0.7.2` — Mewori Estetiğinde Widget Yenilemesi & Cozy Çıkartma Setleri
- Tüm ana ekran widget'larının (**Bugün**, **Planlananlar**, **Alışkanlıklar**, **Günlük/Ruh Hali**, **Döngü**) Mewori'nin defter kimliğine ve yeni Ana Ekran/saat modeline kavuşturulması (`#23`, `#24`, `#25`):
  - Ajanda ve günlük kağıdı stili arka planlar,
  - Mewori kedisi dokunuşları,
  - 7 palet + Material You + Açık/Koyu/AMOLED ve AppLock gizlilik moduyla tam uyum.
- `.mewori` yedek boyutunu şişirmeyen yerleşik hafif çıkartma kataloğunu yeni cozy setlerle genişletme (`#20`).

### `v0.7.3` — Günlük Çizim Desteği & Serbest Fotoğraf/Çıkartma Jestleri
- Hatıra Defteri'nde opsiyonel **Serbest Fotoğraf Yerleşimi** modu ve hem çıkartmalar hem fotoğraflar için çoklu dokunma (pinch ile büyütme/küçültme, döndürme, sürükleme) hareketleri (`#46`).
- Günlük Sayfa çizim araçlarının yazma akışını bozmadan Hatıra Defteri'ne taşınması (`#37`).

### `v0.7.4` — Hafif Zengin Metin Biçimlendirme & İnsan Okunabilir Dışa Aktarım
- Günlük Sayfa ve Hatıra Defteri'nde çizgili kağıt satır hizalamasını koruyan hafif metin stilleri (kalın, italik, altı çizili, üstü çizili, tema uyumlu vurgulama) (`#36`).
- Mevcut `.mewori` yedeklemesinin yanında toplu/tarih aralıklı PDF ve Markdown/düz metin (+ medya klasörü) dışa aktarımı (`#59`).

### `v0.7.5` — Yerel Medya Optimizasyonu, Galeri Cilası & 15+ Dil
- Yerel depolama özeti ekranı, kullanıcı onaylı fotoğraf sıkıştırma ve FOSS AndroidX Media3 Transformer ile 720p video küçültme (HDR korunur, `.mewori` yedekleri daima kayıpsız kalır) (`#47`).
- Medya Galerisi deneyiminin geliştirilmesi (`#48`) ve Günlük listesinde kompakt ek önizlemeleri (`#39`).
- 15+ dil desteğine ulaşmak için yeni dillerin eklenmesi (%100 anahtar eşitliğiyle) ve yenilenen arayüzle Fastlane/F-Droid mağaza açıklamaları ile ekran görüntülerinin güncellenmesi (`#21`, `#22`).

### `v0.8.0` — Gelişmiş Arama, Favoriler, Genişletilmiş Bağlantılar & Geçmişte Bugün
- Aramaya opsiyonel gelişmiş filtreler (`#57`) ve hafif Favoriler/Yer İmleri eklenmesi (`#56`).
- Backlink/referans kartlarının Planlanan öğelere (`#38`) ve alışkanlık kilometre taşı anlık görüntülerine (`#41`) genişletilmesi.
- *Geçmişte Bugün (On This Day)* anı gezintisinin yıllar arası geliştirilmesi (`#40`).

### `v0.8.x` — Alışkanlık Derinliği, Yazım Şablonları & Birleşik Yaşam Özeti
- Alışkanlıklar içinde kompakt genel özet (`#50`) ve sayılabilir alışkanlıklarda süre birimi desteği (`#51`).
- Hatıra Defteri ve Günlük Sayfa için yerel yazım şablonları (`#58`).
- İlk aşamada haftalık özet ve yansıma odaklı birleşik **Yaşam Özeti (Life Overview)** ekranı (`#33`) ve isteğe bağlı paylaşılabilir görsel yansıma kartları (`#42`).

</details>
