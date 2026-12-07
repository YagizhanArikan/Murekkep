# Testing strategy

Her yeni iş mantığı özelliğiyle unit test. Room/repository integration, sınırlı Compose UI testleri ve gerçek cihaz doğrulaması. Testler M10'a ertelenmez. Saf Kotlin hesaplamalarında kontrol edilebilir zaman girdisi kullan; gerçek zamana bağlı flaky test yazma.

| Alan | Minimum doğrulama |
|---|---|
| Program | Çakışma, bitiş=başlangıç, farklı gün, düzenlemede kendi ID, 5 dk adım, gece yarısı ve boş hedef |
| Kayıt | Pozitif sınırlar, null kombinasyonu, günlük 1440 dk, düzenleme eski süreyi çıkarır, 3 saat sınırı, silme/geri alma, gece yarısı |
| Ders | Benzersiz Türkçe isim, sabit hazır ders, arşiv/restore, kalıcı silme transaction, seed tekrar etmez |
| İstatistik | Program dışı, sıfır hedef, aynı ders birden fazla blok, fazla çalışma başka dersi kapatmaz, haftalık iki payda, geçmiş şablon değişimi |
| Sayaç | Start/pause/resume/cancel/finish, tek aktif, pomodoro döngüsü, ara uyarı, tekrarlı event, cihaz saati değişimi, process death/reboot politikası |
| Sınav | Türkiye saati, timezone değişimi, null tarih, geçen sınav, özel sınav düzenleme/silme |
| Hatırlatma | Saat penceresi, günlük limit, boş gün tercihi, kayıt sonrası susturma, izin reddi, duplicate önleme |
| DB | Foreign key, rollback, index, migration ile gerçek kayıt korunumu, iki reset türü |
| UI | Onboarding/atlama, navigasyon, kayıt/program dialog, hata ve boş durum, tarih seçimi, açık/koyu/sistem |

API 24 ve güncel Android sürümünde uyumluluk testleri. Gerçek cihazda ekran kilitli, arka plan, son uygulamalardan kaldırma, bildirim aksiyonları, Doze/pil kısıtları, runtime bildirim izni ve exact alarm reddi, saat dilimi, reboot sonrası sayaç iptali. Zorla durdurma veya OEM davranışı garanti edilmez. Uygulama güncellemesinde veri korunumu; offline kullanım, otomatik backup yapılandırması, kullanıcı reset onayları. Erişilebilirlik: font büyütme, 48dp hedef, kontrast, renk dışında durum işaretleri.

## Definition of Done
- Kod derleniyor.
- İlgili unit testler başarılı, ilgili integration/UI/lint kontrolleri çalıştırılmış veya engeli açıkça raporlanmış.
- Hata ve istisnalar ele alınmış.
- Mevcut mimari ve kapsam korunmuş.
- UI değişikliği açık/koyu temada doğrulanmış.
- Gerekli Android sürüm ve izin kontrolleri yapılmış.
- Kullanıcı kodu inceleyip kabul etmiş.
- Progress tracker onaylı biçimde güncellenmiş.

Test çalıştırılmadıysa Not run; zorunlu doğrulama veya kullanıcı kabulü bekliyorsa Done olarak işaretleme. Testi geçirmek için beklentiyi gevşetme. Kullanıcı manuel testleri de yapabilir.
