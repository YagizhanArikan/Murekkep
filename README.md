# Mürekkep

**Öğrenciler için çevrimdışı çalışma planlayıcısı.**

Mürekkep, haftalık plan ile gerçekleşen çalışmayı aynı yerde görmeyi sağlar. Öğrenci derslere süre ve soru hedefi koyabilir, çalışmasını kaydedebilir, odaklanma sayacı kullanabilir ve sınavlarına kalan süreyi takip edebilir. Uygulama hesap açmayı gerektirmez ve verileri cihazda saklar.

## İndir ve kur

Android 7.0 (API 24) veya üzeri gerekir.

1. [Murekkep-1.0.apk dosyasını indir](https://github.com/YagizhanArikan/Murekkep/releases/download/v1.0/Murekkep-1.0.apk). Depo gizliyse erişim izni olan GitHub hesabınla oturum aç.
2. APK’yı telefonda aç. Android isterse tarayıcına veya dosya yöneticine bu kaynaktan uygulama yükleme izni ver.
3. **Yükle**’ye dokun ve uygulama listesinden Mürekkep’i aç.

## Kısa demo

1. **Program** ekranında bugün için Matematik dersi ekle. Bir başlangıç ve bitiş saati ile soru hedefi belirle.
2. **Kayıtlar** ekranında bugün çözdüğün soru sayısını veya çalıştığın süreyi kaydet.
3. **Ana sayfa** ekranında haftalık grafiği ve planlanan hedeflere ne kadar yaklaştığını incele.
4. **Zaman** ekranında bir odak oturumu başlat ya da **Sınavlar** ekranında geri sayımları incele.

## Derleme ve doğrulama

Projeyi Android Studio’da aç ve Android SDK 37’yi kur. Proje kökünde çalıştır:

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Windows’ta `./gradlew` yerine `gradlew.bat` kullan. APK, `app/build/outputs/apk/debug/app-debug.apk` yolunda oluşur.

Birim testleri program doğrulaması, çalışma kayıtları, istatistikler ve sayaç durumunu kapsar. Bağlı bir emülatörde veya cihazda gezinme ve veritabanı geçişi testlerini çalıştırmak için `./gradlew :app:connectedDebugAndroidTest` komutunu kullan.

## Teknoloji ve lisans

Kotlin, Jetpack Compose, Room ve Preferences DataStore. Kaynak kod depodaki GNU GPL v3 lisansı kapsamında dağıtılır. Uygulamadaki yazı tiplerinin lisans metinleri `app/src/main/assets/font_licenses/` dizinindedir.
