# Database design

Room SQLite. Kimlik ve foreign key `Int`, sayılar signed Int + doğrulama; epoch değerleri Long, süre hesabı gerektiğinde Long. LocalDate epochDay veya ISO biçimi, Instant epoch millis: seçimi tek converter standardında belgeleyip test et. Toplamların taşmasına karşı geniş aritmetik kullan. Aşağıdaki alanlar mantıksal şemadır; mevcut repo henüz incelenmedi.

```mermaid
erDiagram
  SUBJECT ||--o{ SCHEDULE_BLOCK : has
  SUBJECT ||--o{ STUDY_RECORD : has
  SUBJECT {
    int id PK
    string name
    int colorKey
    boolean isDefault
    boolean isArchived
  }
  SCHEDULE_BLOCK {
    int id PK
    int subjectId FK
    int dayOfWeek
    int startMinute
    int endMinute
    int questionTarget "nullable"
    string note "nullable"
  }
  STUDY_RECORD {
    int id PK
    int subjectId FK
    date studyDate
    long createdAt
    int questionCount "nullable"
    int studyMinutes "nullable"
    string topic "nullable"
    string note "nullable"
  }
  CUSTOM_EXAM {
    int id PK
    string name
    long startsAt
  }
  REMINDER_HISTORY {
    int id PK
    string type
    long sentAt
  }
```

## Kurallar
- subjects: isDefault immutable; isArchived erişilebilirlik. colorKey sabit palette eşlenir (ARGB yerine). Benzersiz trim/normalize isim kontrolü; eşzamanlı eklemeyi transaction içinde doğrula. Hazır ders seed id'leri kararlı; ilk kurulumda bir kez; migration ile yeni katalog eklenirse mevcut kullanıcı tercihlerini koru. Etkin ders seçimi isArchived ile temsil edilebilir.
- schedule_blocks: dayOfWeek 1..7, startMinute 0..1435, endMinute 5..1440, 5'in katları; start < end. questionTarget null veya 1..9999 (kayıtla tutarlı önerilen sınır). Aynı gün `newStart < oldEnd && newEnd > oldStart` çakışmadır; düzenlemede kendi ID hariç. Aktif ders gerekli.
- study_records: nullable soru/süre, en az biri dolu; 1..9999 ve 1..1440. Gün toplamı <=1440; düzenlemede eski kayıt hariç; createdAt değişmez. Kayıt oluştururken yerel gün belirlenir; tarih sonradan timezone değişse bile saklanır. Edit <3 saat, silme serbest. Geri alma silinmiş kaydın kimliğini korur, artık ders yoksa veya limit aşılırsa güvenli hata verir.
- custom_exams: ad, startsAt Instant; yerel saat girdisi kaydetme anında mutlak zamana çevrilir. Düzenleme/silme serbest.
- reminder_history: type ve sentAt ile günlük limit ve tekrar kontrolü. Ders bloklarına özel tekilleştirme gerekiyorsa M9'da onaylı şema genişlemesi (örn. dedupeKey); gereksiz geçmiş tutulmaz, saklama süresi M9'da doğrulanır.
- Foreign key'ler, subjectId index, studyDate index, dayOfWeek index. RESTRICT ile kazara silmeyi önle; onaylı özel ders silme işleminde ilişkili kayıt/blok ve ders explicit transaction ile kaldırılır. Arşivleme transaction ile blokları kaldırır. Hazır ders silme repository seviyesinde reddedilir.
- Soru/süre toplamları, istatistikler, geçmiş program ve bitmiş sayaçlar ayrı tablo değildir.

## DataStore
Hitap adı, eğitim durumu, tema, onboarding tamamlandı, bildirim türleri ve zaman penceresi, üslup, süre/limitler, son uygulama açılışı, pomodoro/geri sayım tercihleri, aktif sayaç state. Tutarlı grup güncellemeleri atomik edit ile. Sayaç state her saniye yazılmaz. Reset tüm veride DB + DataStore + worker/alarm/service koordinasyonu gerektirir; işlem tamamlanmadan başarı gösterilmez.

## Statik veri
`assets/exam_dates.json`: examType, stable id, title, startsAt (ISO-8601 offset veya null), source/reference ve katalog güncellik tarihi. Gerçek tarih resmî kaynaktan doğrulanmalı, tahmin yok. Tarih değişiminde stabil kimlik ve geçmiş kart davranışı korunur. Bu paket gerçek sınav verisi sağlamaz.

## Migration
Room schema export Git'te. Destructive migration yasak; şema değişikliği onay ve migration testi gerektirir. DB reset yalnız açık kullanıcı isteğiyle. IO hatasında kullanıcıya hata, veriyi silerek otomatik kurtarma yok.
