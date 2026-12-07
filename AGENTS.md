# Mürekkep — Agent instructions

Bu repo Kotlin/Android, tek `app` modüllü, offline bir öğrenci uygulamasıdır. Kullanıcı mimari kararların ve nihai kabulün sahibidir. Küçük, okunabilir, doğrulanabilir değişiklikler yap.

## Context yönlendirmesi
Her görevde bu dosyayı ve `context/ai-workflow-rules.md`, `context/progress-tracker.md` dosyalarını oku. Görevle ilgili diğer belgeleri seç:
- Ürün kapsamı: `context/project-overview.md`
- Özellik davranışları: `context/functional-requirements.md`
- Mimari, bileşenler ve sistem diyagramları: `context/architecture-context.md`
- Kalıcı veri, şema ve migration: `context/database-design.md`
- UI, renkler, ekranlar: `context/ui-context.md`
- Kod değişikliği: `context/code-standards.md`
- Test/doğrulama: `context/testing-strategy.md`

## Zorunlu çalışma kuralları
- Önce mevcut repo, Gradle, Git diff ve ilgili kodu incele; mevcut projeyi sıfırlama.
- Küçük görevleri doğrudan uygula. Büyük/riskli görevlerde planı ve etkileri sun, onay bekle. Bir seferde tek küçük milestone; sonraki milestone'a kendiliğinden geçme.
- Mimari, kapsam, bağımlılık, SDK, refactoring, context belgeleri ve Git commit dahil onay gerektiren işlemleri gerekçelendir ve kullanıcı onayı al.
- `progress-tracker.md` için de düzenleme izni al; raporda önerilen güncellemeyi sun. Önceden açıkça verilmiş görev bazlı izin yeterlidir.
- Kullanıcının mevcut değişikliklerini koru. İlgisiz hataları raporla; yalnızca görev engeliyse kapsam içinde gider, korumalı değişikliklerde yine onay al.
- Testleri çalıştır; sonuçları dürüstçe raporla. Testleri geçirmek için doğrulama koşullarını gevşetme, silme veya devre dışı bırakma.
- Kod İngilizce, UI Türkçe, belgeler Türkçe. Açık adım adım Kotlin; gereksiz soyutlama yok.
- Çelişki veya eksik iş kuralı varsa sessizce yeni ürün kararı alma. Küçük geri alınabilir varsayımları raporla; önemli kararlar için onay al.
- Görev sonunda değişen dosyalar, nedenleri, yeni teknik kavramlar, test sonuçları, sınırlamalar ve sonraki küçük görev önerisini sun. Kullanıcı incelemesi olmadan tamamlandı sayma.
