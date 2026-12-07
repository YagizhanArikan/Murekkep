# Architecture context

## Teknoloji ve sınırlar
Kotlin, Gradle Kotlin DSL, minSdk 24, tek app modülü; Compose + Material 3 + Navigation Compose, ViewModel, Coroutines/Flow/StateFlow, Room/SQLite, Preferences DataStore, manuel DI, java.time (core library desugaring), JUnit ve Android test araçları. Git. Mevcut Gradle ve version catalog incelenmeden sürüm seçme; tüm bağımlılıkların API 24 uyumunu doğrula, SDK veya bağımlılık değişikliğinde izin al. Hilt/Dagger, ağ kütüphanesi, Firebase, çoklu modül, kapsamlı Clean Architecture, MVI framework, event bus, harici grafik kütüphanesi ve native bileşen yok.

## Sistem diyagramı
```mermaid
flowchart TD
  U[Öğrenci] --> UI[Compose ekranları ve navigasyon]
  UI --> VM[ViewModels / StateFlow]
  VM --> R[Repositories]
  VM --> L[Saf Kotlin iş mantığı]
  R --> L
  R --> DB[(Room / SQLite)]
  R --> DS[(Preferences DataStore)]
  R --> JSON[Resmî sınav JSON]
  DB --> R
  R --> VM
  VM --> UI
  VM --> TC[TimerController]
  TC --> S[Android foreground service]
  TC --> A[AlarmManager]
  S --> N[Android bildirimleri]
  A --> TC
  N --> TC
  W[WorkManager] --> RP[ReminderPolicy]
  RP --> R
  RP --> N
  AC[AppContainer / manuel DI] -.-> VM
  AC -.-> R
  AC -.-> TC
```
UI yalnız state render eder ve event iletir. ViewModel lifecycle-aware state ve işlemleri yönetir; Repository kalıcı veriye erişir ve çoklu işlem bütünlüğünü sağlar. Saf iş kuralları gerektiğinde bağımsız Kotlin fonksiyon/sınıflarıdır; zorunlu domain katmanı yok. UI başka ekranın ViewModel'ına erişmez. Room tek kalıcı çalışma veri kaynağıdır; Flow güncellemeleri UI'a ulaşır. Compose lifecycle-aware collection kullanır. AppContainer application scope ortak bağımlılıkları üretir; Activity referansı tutmaz.

```mermaid
sequenceDiagram
  participant U as Kullanıcı
  participant V as RecordsViewModel
  participant R as Repository
  participant D as Room
  participant H as HomeViewModel
  U->>V: Kaydı kaydet
  V->>R: Girdileri doğrula ve ekle
  R->>D: Transaction
  D-->>R: Başarı / hata
  R-->>V: İşlem sonucu
  D-->>H: Flow ile güncel veri (Repository üzerinden)
  H->>H: StatisticsCalculator ile yeniden hesapla
  H-->>U: Güncel istatistik UI state
```

## Önerilen paket yerleşimi
Gerçek package adı mevcut projeden okunacak. Boş sınıflar topluca oluşturulmayacak.
```text
app/src/main/
  java/<package>/
    MainActivity.kt
    MurekkepApplication.kt
    AppContainer.kt
    data/
      database/          # entities, DAO, converters, migrations
      repository/
      preferences/
      exams/
    logic/               # StatisticsCalculator, ScheduleValidator, StudyRecordValidator
    ui/
      home/ schedule/ records/ timer/ exams/
      settings/ onboarding/ components/ navigation/ theme/
    timer/               # controller, state, service, receiver
    notification/        # worker, policy, channel, scheduling
  assets/exam_dates.json
  res/values/strings.xml
```
Her feature içinde Screen, ViewModel, UiState ve gerektiğinde yerel bileşenler. Ortak bileşeni gerçekten tekrar kullanıldığında çıkar. Repository interface'leri zorunlu değil; test edilebilirlik için gerçek ihtiyaç varsa öner.

## Zaman ve Android entegrasyonu
Program ve kayıt tarihleri cihaz yerel takviminde; kaydın createdAt ve sınav başlangıcı Instant; sayaç süresi SystemClock.elapsedRealtime ile monotonik (deep sleep dahil). UI her saniye son tarihten kalan süreyi türetir, azaltılan sayaç kalıcı kaynak değildir. Aktif sayaç tek controller tarafından yönetilir; event'ler seri ve idempotent işlenir; bitiş/ara uyarı tekrarları önlenir. Paused durumunda remainingMillis, running durumunda deadlineElapsed saklanır. Reboot sonrası aktif sayaç iptal; process death aynı boot içinde kurtarma hedefi. Reboot tespiti ve state saklama tasarımı implementasyondan önce doğrulanmalı.

```mermaid
stateDiagram-v2
  [*] --> Idle
  Idle --> Running: Start
  Running --> Paused: Pause
  Paused --> Running: Resume
  Running --> Finished: Deadline
  Running --> Idle: Cancel
  Paused --> Idle: Cancel
  Finished --> Idle: Dismiss
  Finished --> Running: Next phase (auto/manual)
  Running --> Idle: Reboot / reset
  Paused --> Idle: Reboot / reset
```
Pomodoro fazları focus/short break/long break; döngü sayacı, otomatik geçiş ayarları, uyarı sınırları. Notification action ve UI aynı controller'a komut verir. Foreground Service aktif sayaç kontrolü için aday; hedef SDK'ya uygun service type, izinler, başlatma kısıtları ve pil davranışı doğrulanmadan seçimi kesinleştirme. AlarmManager hassas bitiş/ara uyarı için aday; exact izin yoksa inexact fallback ve kullanıcıya açıklama. WorkManager motivasyon ve periyodik değerlendirme içindir, saniyelik hassasiyet için değil. Program hatırlatması için zaman penceresi/yeniden planlama yaklaşımını M9'da doğrula. Bildirim kanalları API 26+, runtime izin API 33+, eski SDK fallback. Zorla durdurma/OEM kısıtları aşılacağı garanti edilmez. Sürekli wake lock veya her saniye DB yazımı yok.

## Veri bağımlılıkları
```mermaid
flowchart LR
  S[Dersler] --> P[Haftalık program]
  S --> K[Çalışma kayıtları]
  P --> I[İstatistik hesaplayıcı]
  K --> I
  I --> H[Ana sayfa]
  P --> B[Hatırlatma politikası]
  K --> B
  A[Tercihler / son kullanım] --> B
  B --> N[Bildirimler]
  T[Sayaç] --> N
  E[Resmî + özel sınavlar] --> C[Takvim geri sayımı]
```
Sayaçtan kayıtlara/istatistiklere bağlantı özellikle yoktur. Sınav ekranı açıkken saniyelik UI güncellemesi yeterli; arka plan servisi gereksiz.
