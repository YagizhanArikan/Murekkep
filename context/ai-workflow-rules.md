# AI workflow rules

## Yetki ve küçük milestone döngüsü
1. Mevcut repo, git status/diff, proje yapılandırması ve görevle ilgili context/kodu incele.
2. Codex yol haritasından veya kullanıcının isteğinden tek küçük milestone belirler (örn. alt navigasyon, bir dialog, bir validator). Küçük, bağımsız doğrulanabilir kabul kriteri tanımlar. Küçük görev doğrudan yapılabilir; geniş kapsam, veri şeması, bağımlılık, SDK, refactoring, sistem davranışı gibi riskli işlerde önce plan/gerekçe/etki/alternatif sunup onay bekler.
3. Sadece görevin gerektirdiği dosyaları değiştir; katı dosya sayısı yok, her değişiklik açıklanabilir olmalı. İlgisiz sorunları raporla; yalnız engel oluşturan küçük düzeltmeleri kapsam içinde yap. Onay gerektiren engellerde dur.
4. Uygun derleme, unit, lint ve mümkünse cihaz testlerini otomatik çalıştır. Kendi değişikliğinden doğan hataları düzelt. Eski hatalara geniş çaplı müdahale yok. Test beklentilerini değiştirmek, silmek, skip etmek veya devre dışı bırakmak için izin gerekir. Çalıştırılmayan testi başarılı sayma.
5. Diff'i incele, görev raporunu sun, kullanıcıya kodu/uygulamayı kontrol etme fırsatı ver. Yeni milestone'a otomatik geçme. Kullanıcı kabulü olmadan Done değil; Review durumunda.

## UI görevleri

- Görsel değişiklikten önce `context/ui-context.md`, `context/ui-references/m_rekkep_design_system.md` ve varsa ilgili ekranın açık/koyu HTML örneklerini incele.
- Her görevde tek ekranı veya tek ortak bileşeni ele al. Referanstaki görsel hiyerarşiyi mevcut Compose bileşenlerine ve gerçek uygulama durumlarına uyarla.
- Açık ve koyu görünümü önizleme veya emülatörde kontrol et. İlgili etkileşimleri ve özellikle dar ekranda okunabilirliği doğrula. Raporda hangi referansın uygulandığını ve gerekiyorsa ondan hangi görsel kararın farklılaştığını belirt.

## Onay kapıları
Yeni bağımlılık, SDK değişikliği, mimari/veri şeması değişikliği, kapsam dışı iş ve refactor, tüm context dosyası düzenlemeleri (progress dahil) için neden ve etkileri açıklayıp izin iste. Görev bazında açık ön izin varsa aynı kapsamda tekrar isteme. Context değişikliği ile hatalı kodu meşrulaştırma; çelişkileri bildir. Kullanıcı değişikliklerini koru.

## Git
main + gerektiğinde feature branch. Conventional Commits İngilizce: `feat: add schedule dialog`, `fix: reject overlapping blocks`, `test: cover timer state`. Commit öncesi kullanıcı onayı gerekir. Push işlemini de açık istek olmadan yapma. `git reset --hard`, `git clean -fd`, force push, geçmiş değiştirme, kullanıcının değişikliklerini geri alma veya toplu dosya silme öncesinde açık izin iste, etkisini açıkla. Normal görevde bunlara başvurma.

## Doğrulama
Uygun görevlerde `./gradlew assembleDebug`, `./gradlew testDebugUnitTest`, `./gradlew lintDebug`, cihaz varsa `./gradlew connectedDebugAndroidTest`. Mevcut Gradle görev adlarını kontrol et. Eksik SDK/cihaz, baseline hatası, izin ya da test engelini raporla; başarı uydurma.

## Görev sonu raporu (Türkçe)
- Milestone adı ve kabul kriteri; ne yapıldı, ne yapılmadı.
- Modified files: path ve neden.
- Technical explanation: yeni Kotlin/Android kavramları ve veri akışı, kısa ve öğretici.
- Verification: gerçek komut ve Passed/Failed/Not run, hata/engel.
- Known limitations / decisions: bilinen riskler ve varsayımlar.
- Kullanıcının inceleyeceği noktalar ve sonraki küçük milestone önerisi.
- Progress tracker için önerilen güncelleme ve gerekiyorsa izin talebi; commit için ayrı onay.

Bütün context'i her görevde yükleme. AGENTS + workflow + progress ve görevle ilgili belgeler yeterli. Kullanıcı kaynak kodu okuyacak; büyük otonom milestone zincirleri yürütme.
