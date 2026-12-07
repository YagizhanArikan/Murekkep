# Code standards

Kotlin kodu, isimler ve yorumlar İngilizce; kullanıcı metinleri Türkçe, belgeler Türkçe. PascalCase sınıf/Composable, camelCase fonksiyon/alan, UPPER_SNAKE_CASE sabit. Anlamlı isimler, küçük ve tek amaçlı fonksiyonlar. Dosya uzunluğuna katı limit yok; sorumluluk ve okunabilirlik esas.

Kullanıcının tercihi: C benzeri açık, adım adım kod. Basit döngüler, açık koşullar, ara değişkenler; karmaşık lambda zincirleri ve kısa olmak uğruna gizlenen kontrol akışından kaçın. Kotlin'in null safety, data class, enum, sealed state ve coroutine gibi doğal araçlarını gerektiğinde kullan; C taklidi için güvenlikten vazgeçme.

```kotlin
fun calculateTotal(records: List<StudyRecord>): Long {
    var total = 0L
    for (record in records) {
        total += (record.questionCount ?: 0).toLong()
    }
    return total
}
```

Signed Int kimlik/girdi, açık aralık kontrolü; uzun zaman damgaları ve taşabilecek toplamlar Long. Anlamlı business sabitleri isimlendirilir (ör. EDIT_WINDOW_MINUTES); her ufak UI dp değeri için sabit gerekmez. Yorumlar nedenleri ve karmaşık davranışları açıklar, kodu tekrar etmez. `!!` ve sessiz exception yutma yok; hatayı uygun katmanda ele al, cancellation'ı yutma. UI'da DB sorgusu ve iş mantığı yok. IO main thread'i bloke etmez. Lifecycle-aware coroutine ve Flow; global scope yok. State için tek kaynak, gereksiz mutable state yok. Form girdilerini ve repository kurallarını doğrula. Transaction gereken işlemleri bölme. Güvenli loglar; kullanıcı çalışma verilerini veya isimlerini loglama.

Gereksiz interface, UseCase sınıfı, generic framework, pattern, geleceğe yönelik kullanılmayan altyapı ve ölü kod yok. Yeni bağımlılık/refactor/mimari değişiklik önceden onaylanır. Mevcut kod formatına uy, ilgisiz biçimlendirme yapma. Testler kodla birlikte yazılır.
