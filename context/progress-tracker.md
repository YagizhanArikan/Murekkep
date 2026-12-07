# Progress tracker

## Durum
M0 başlangıç incelemesi kullanıcı onayıyla kapatıldı. Tek `app` modülü, Gradle/Kotlin yapılandırması ve `minSdk 24` doğrulandı. Git deposu `main` dalıyla başlatıldı. İlk commit için ayrı onay gerekiyor.

## Yol haritası (üst seviye, otonom yürütme değil)
| ID | Alan | Durum |
|---|---|---|
| M0 | Project Initialization — repo, Gradle, context, baseline | Done |
| M1 | Application Foundation — tema, navigasyon, ortak UI | Done |
| M2 | Persistence Foundation — Room, DataStore, AppContainer | Done |
| M3 | Onboarding & Subjects | Done |
| M4 | Weekly Schedule | Done |
| M5 | Study Records | Done |
| M6 | Home & Statistics | Done |
| M7 | Timer System | Done |
| M8 | Exam Calendar | Pending |
| M9 | Notification System | Pending |
| M10 | Quality & Release — bütünleşik doğrulama | Pending |

Codex her seferinde küçük milestone belirler (M1.1 tema, M1.2 alt navigasyon gibi); kapsamı kullanıcı göreviyle uyumlu olmalı. Tamamladıktan sonra test/rapor, kullanıcı incelemesi; kendi başına sonraki göreve geçmez. Tracker değişikliği gerekçesiyle izin alır.

## Aktif görev
M7 Zamanlayıcı Sistemi kapatıldı. Sıradaki öneri, M8 için sınav ekranı ve doğrulanmış resmî tarih kataloğunun temel akışını kurmak.

## Tamamlanan görevler
- M7 — Zamanlayıcı Sistemi (**Done**). Pomodoro ve saat/dakika geri sayımı tek etkin sayaç üzerinden çalışır. Ayarlar DataStore’da saklanır. Kalan süre `elapsedRealtime` ile hesaplanır ve aynı cihaz açılışında süreç yeniden başlarsa geri yüklenir. Cihazın açılış sayısı değiştiğinde eski oturum yüklenmez. Özel kullanım türünde foreground service ve AlarmManager ekran kapalıyken sayacı destekler. Kullanıcı hassas alarm erişimi vermediğinde yaklaşık alarm planlanır. Bildirim izni olan cihazlarda panelden duraklatma, devam etme ve sonlandırma yapılabilir. Ara/bitiş uyarısı, ses/titreşim ve otomatik Pomodoro geçişleri ayrı ayarlanır.
- M6 — Ana Sayfa ve İstatistikler (**Done**). Ana Sayfa tarih seçimi, günlük soru/süre hedefleri, ders bazında ilerleme, program dışı çalışmalar ve bugün için sıradaki çalışma bloğunu gösterir. Haftalık ayrıntıda Pazartesi–Pazar aralığı, soru/süre seçimi, gerçekleşen ve hedef çubukları, günlük ortalama ve iki hedef oranı vardır. Gerçekleşen toplam tüm kayıtları kapsar. Yüzdeye katkı her gün, ders ve ölçüt için hedefle sınırlanır. Haftalık ortalama geçen takvim günlerine bölünür, geçmiş haftalarda yedi gün kullanılır. Geçmiş tarihler güncel haftalık program şablonuyla tekrar hesaplanır. Room şeması kullanıldığı biçimde korundu.
- M5 — Çalışma Kayıtları (**Done**). Bugünün kaydı etkin bir ders, soru sayısı veya süre, isteğe bağlı konu ve notla eklenir. Kayıt günü kaydetme anında cihaz saat diliminden hesaplanır. Takvim ve gün düğmeleriyle geçmiş kayıtlar ve günlük toplamlar görüntülenir. Kayıt üç saat dolana kadar düzenlenebilir ve her zaman silinebilir. Geri alma fırsatı beş saniye sürer, özgün ID ve zaman değerleri korunur. Günlük 1440 dakika sınırı, düzenleme ve geri alma sırasında tek Room işlemi içinde yeniden doğrulanır. Kaydedilmemiş form kapanırken onay gösterilir. Mevcut Room şeması kullanıldı.
- M4 — Haftalık Program (**Done**). Program sekmesinde Pazartesi–Pazar gün seçimi ve süreye orantılı renkli zaman çizelgesi hazır. Etkin derslerden blok ekleme, düzenleme ve onaylı silme kullanılabiliyor. Kısa bloklar, zaman çizelgesinin yanı sıra geniş dokunma alanı olan bir listeden açılabilir. Soru hedefi ile açıklama isteğe bağlı. Saatler beş dakikalık adımlara uyar, bitiş en geç 24:00 olabilir. Aynı gün çakışmaları Room işlemi içinde denetlenir ve hata ilgili bloğu gösterir. Mevcut Room şeması kullanıldı. Geçmiş istatistikler M6’da güncel haftalık şablonu kullanacak.
- M3 — İlk Açılış ve Ders Yönetimi (**Done**). İsteğe bağlı hitap adı ve eğitim durumunun ardından tema ile çalışma hatırlatması tercihi kaydedilir. İlk açılış program oluşturmayı önerir ve kullanıcı Ana Sayfa’ya geçebilir. Önceden tamamlanmış profiller ilk açılışa dönmez. Ayarlar’dan hitap adı, eğitim durumu ve hatırlatma tercihi düzenlenebilir. Hazır dersler arşivlenip geri yüklenebilir. Kimlik, renk ve çalışma kayıtları korunur, program blokları arşivlemede kaldırılır. Özel ders düzenleme, arşiv, geri yükleme ve onaylı silme akışları doğrulandı. Program düzenleyicisi M4’te, bildirim izinleri ve planlama M9’da, veri sıfırlama ise ilgili bileşenler hazır olduğunda ele alınacak.
- M2 — Veri Altyapısı (**Done**). [Room](../app/src/main/java/com/example/murekkep/data/database/MurekkepDatabase.kt) dersleri ve ilişkili program/kayıt tablolarını, Preferences DataStore profil ve tema tercihlerini saklar. [AppContainer](../app/src/main/java/com/example/murekkep/AppContainer.kt) uygulama kapsamındaki Room örneğini ve repository’yi paylaşır. İlk açılışta 12 hazır ders kararlı kimliklerle eklenir. Room şemalarının 1 ve 2 dışa aktarımları mevcut. 1 → 2 geçişinde eski ders verisi korunur. İlgili tablolarda `RESTRICT` foreign key ve sorgu indeksleri vardır. Program ve çalışma kaydı arayüzleri ilgili kilometre taşlarına aittir.
- M1 — Uygulama Temeli (**Done**). Paper & Ink açık ve koyu paletleri, sistem temasını izleme ve Ayarlar’dan kaydedilen tema tercihi, beş ana sekme, her sekmeden Ayarlar’a erişim ve geri dönüş, ortak panel/başlık/onay penceresi doğrulandı. Ana Sayfa varsayılan sekmedir. Kompakt ekranda beş sekme eşit genişliktedir, geniş ekranda gezinme yandadır. Zaman, Program, Kayıtlar ve Sınavlar için gezinme hazır. Ekran içerikleri ilgili özellik kilometre taşlarında geliştirilecek. Kullanıcının kabul ettiği uygulama koduyla kapatıldı.
- M6 — Ana Sayfa karşılama ve tarih alt adımı (**Done**). Kayıtlı adla karşılama, isim atlandığında genel selamlama ve cihazın yerel tarihini Türkçe gösteren Paper & Ink tarih paneli kullanıcı tarafından kabul edildi. [Ana Sayfa ekranı](../app/src/main/java/com/example/murekkep/ui/home/HomeScreen.kt) ve [ilk açılış testleri](../app/src/androidTest/java/com/example/murekkep/OnboardingNameTest.kt) güncellendi. Sonraki öneri, geçmiş günlere önceki ve sonraki gün düğmeleriyle erişim.

M0 — başlangıç derlemesi ve testleri, Git kurulumu, otomatik yedeklemenin kapatılması. APK manifestinde `allowBackup=false` doğrulandı. Yedekleme ve aktarma davranışı cihazda ayrıca doğrulanacak.

## Bilinen riskler ve açık kararlar
- Sayaç için üreticiye özgü pil kısıtları ve gerçek cihaz Doze davranışı sürüm doğrulamasında ayrıca ölçülecek.
- Bildirim tekilleştirme, kontrol saatleri, retention ve yeniden planlama M9'da kesinleştirilecek.
- Gerçek sınav tarihleri henüz toplanmadı.
- Geçmiş istatistik güncel programdan değişir (kabul edilen ürün tercihi).
- Yedekleme yok; uninstall veri kaybı beklenir. Kalıcı özel ders silme ilişkili kayıtları da siler.
- Renk kontrastı ilgili ekranlar geliştirildikçe doğrulanacak.

## Teknik borçlar
Şablon ekranı ve Gradle lint uyarıları mevcut. Özellik testleri ilgili kilometre taşlarında eklenecek.

## Son doğrulama
M7 — `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug` ve `:app:assembleDebugAndroidTest` başarılı. API 24 ve API 37 emülatörlerinin her birinde 31 cihaz testi geçti. Testler sayaç geçişlerini, Pomodoro turunu, ara uyarıların yinelenmemesini ve başka cihaz açılışına ait oturumun reddedilmesini doğruladı. API 37’de ekran kapalıyken foreground service ve yaklaşık alarm denetlendi. Süreç kapatılıp aynı açılışta yeniden çalıştırıldığında kalan süre geri geldi. Bildirim panelinden duraklatma, devam ve sonlandırma denendi. Zaman ekranı açık ve koyu temada önizlendi.

M6 — `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug` ve `:app:assembleDebugAndroidTest` başarılı. API 24 ve API 37 emülatörlerinin her birinde 28 cihaz testi geçti ve uygulama açıldı. Birim testleri program dışı veriyi, çoklu blok/kayıt, ders ve gün bazında sınır, sıfır hedef ve iki haftalık paydayı kapsar. Room ve ekran testleri canlı veri değişimini, geçmiş gün görünümünü, haftalık ayrıntıya geçişi ve ölçüt seçimini doğruladı. Ana Sayfa ve haftalık istatistik ekranları açık ve koyu temada önizlendi.

M5 — `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug` ve `:app:assembleDebugAndroidTest` başarılı. API 24 ve API 37 emülatörlerinin her birinde 26 cihaz testi geçti ve uygulama açıldı. Cihaz testleri kayıt ekleme, düzenleme, takvim, geçmiş gün, düzenleme kilidi, geri alma ve süresinin dolmasını kapsar. Repository testlerinde günlük süre sınırı, art arda gelen yazmalar, yerel gece yarısı ve geri alma bütünlüğü doğrulandı. Kayıtlar ekranı açık ve koyu temada önizlendi.

M4 — `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug` ve `:app:assembleDebugAndroidTest` başarılı. API 24 ve API 37 emülatörlerinin her birinde 22 cihaz testi geçti ve uygulama açıldı. Testler normal gezinmeden blok ekleme, düzenleme ve silmeyi, bitişik blokları, farklı günleri, eşzamanlı çakışmayı ve arşivlenmiş dersin yeniden seçilememesini doğruladı. Program ekranı Paper Light ve Ink Dark temalarında önizlendi.

M3 — `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug` ve `:app:assembleDebugAndroidTest` başarılı. API 24 ve API 37 emülatörlerinin her birinde 19 cihaz testi geçti ve uygulama açıldı. Testler kurulum kesintisinden sonra tercih adımına dönmeyi, kayıtlı tema ve hatırlatma tercihini, profil düzenlemeyi, hazır dersi arşivleyip çalışma kaydını saklamayı ve geri yüklemeyi doğruladı. Tercihler ve Ayarlar ekranları açık ve koyu temada önizlendi.

M2 — `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug` ve `:app:assembleDebugAndroidTest` başarılı. API 24 ve API 37 emülatörlerinin her birinde 17 cihaz testi geçti ve uygulama açıldı. Testler Room verilerinin yeniden açılışta korunduğunu, hazır derslerin yeniden eklenmediğini, 1 → 2 geçişini, iki foreign key kısıtını, silme hatasında işlemin geri alındığını ve Activity yeniden oluşturulunca aynı veritabanı örneğinin kullanıldığını doğruladı. Profil ve tema tercihlerinin saklanması mevcut ilk açılış ve gezinme testleriyle doğrulandı.

M1 — `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug` ve `:app:assembleDebugAndroidTest` başarılı. API 24 ve API 37 emülatörlerinin her birinde 17 cihaz testi geçti ve uygulama açıldı. Gezinme testleri eşit sekme genişliğini, Ayarlar’dan önceki sekmeye dönüşü, Activity yeniden oluşturulduğunda seçili sekmeyi ve tema tercihinin korunmasını doğruladı. Telefonun açık ve koyu tema önizlemeleri ve geniş ekranın yan gezinme yerleşimi kontrol edildi.

Ana Sayfa karşılama ve tarih — `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug` ve `:app:assembleDebugAndroidTest` başarılı. AndroidJUnitRunner ile API 24 ve API 37 emülatörlerinin her birinde 17 test geçti. Uygulama iki emülatörde açıldı. Açık ve koyu tema önizlemeleri kontrol edildi.

M0 — `assembleDebug`, `testDebugUnitTest` ve `lintDebug` başarılı. Örnek cihaz testi ve uygulama açılışı API 24 ve API 37 emülatörlerinde başarılı. API 37 cihaz testi doğrudan AndroidJUnitRunner ile doğrulandı.

## Onay bekleyen değişiklikler
İlk Git commit’i ayrı kullanıcı onayı bekliyor.

## Görev kaydı şablonu
ID / Scope / Status (Pending, In progress, Review, Done, Blocked) / Files / Acceptance criteria / Tests (komut, sonuç) / Known issues / User acceptance / Next proposal.
