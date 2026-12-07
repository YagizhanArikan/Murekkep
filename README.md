# Mürekkep

Mürekkep, ders programı hazırlamak, çalışma süresi ve soru sayısı kaydetmek, odaklanma sayacı kullanmak ve sınav tarihlerini takip etmek için geliştirilmiş bir Android uygulamasıdır. Veriler cihazda saklanır.

## Android telefona kurulum

Android 7.0 (API 24) veya üzeri gerekir.

1. [GitHub Releases](https://github.com/YagizhanArikan/Murekkep/releases) sayfasından yayımlanan sürümün **Assets** bölümündeki `Murekkep-1.0.apk` dosyasını indir. Sürüm henüz yayımlanmadıysa aşağıdaki adımlarla APK üretebilirsin.
2. Telefonda APK dosyasını aç. Android izin isterse dosyayı açtığın tarayıcı veya dosya yöneticisi için bu kaynaktan uygulama yüklemeye izin ver.
3. **Yükle** düğmesine dokun. Kurulumdan sonra Mürekkep’i uygulama listesinden aç.

## Kaynak koddan APK üretme

Projeyi Android Studio’da aç ve Android SDK 37’yi kur. Proje kökünde aşağıdaki komutu çalıştır:

```bash
./gradlew :app:assembleDebug
```

Windows’ta `gradlew.bat :app:assembleDebug` kullan. APK, `app/build/outputs/apk/debug/app-debug.apk` yolunda oluşur. Bu dosya Android Studio’nun hata ayıklama anahtarıyla imzalanmış deneme sürümüdür. Android, kurulu bir uygulamayı güncellemek için yeni APK’nın da aynı anahtarla imzalanmasını ister.

## APK’yı GitHub’da paylaşma

Kaynak kod GitHub’a gönderildikten sonra depoda **Releases → Draft a new release** bölümünü aç. `v1.0` etiketiyle bir sürüm oluştur, APK’yı `Murekkep-1.0.apk` adıyla **Assets** bölümüne ekle ve sürümü yayımla. APK sürüm dosyası olarak indirilir.
