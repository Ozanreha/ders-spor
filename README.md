# Ders & Spor

Ders programını, çalışmalarını, sınav/ödev tarihlerini ve antrenman planını takip eden kişisel Android uygulaması.
Veriler sadece telefonda durur; hesap ya da internet gerekmez.

## Özellikler

**Ders**
- **Program:** haftalık ders saatleri, her ders kendi rengiyle
- **Çalışma:** Pomodoro ya da kronometre ile çalışma, elle süre ekleme, haftalık grafik
- **Sınavlar:** sınav ve ödevler, geri sayım
- **Yapılacaklar:** günlük çalışılacak konular, bitmeyenleri ertesi güne taşıma

**Spor**
- **Plan:** haftanın her günü için antrenman (hareket, set × tekrar)
- **Antrenman:** bugünkü planı başlat, her set için tekrar ve kilo gir (son kullandığın kilo otomatik gelir)
- **İlerleme:** haftalık antrenman sayısı, seri, hareket bazında kilo grafiği

**Ayarlar**
- Türkçe / English / telefonun dili
- Bildirimler: ders öncesi, sınav/ödev yaklaşınca, antrenman günü (her biri ayrı açılıp kapanır)
- Pomodoro süreleri
- Yedek alma / geri yükleme (JSON dosyası)

---

## 1) GitHub'a yükleme (ilk sefer)

1. GitHub'da yeni bir depo (repository) oluştur. Adı örneğin `ders-spor`.
   **Private (özel) seçmen önerilir**, çünkü uygulamanın imza anahtarı da projede duruyor.
2. Depo sayfasında **"uploading an existing file"** bağlantısına tıkla.
3. Bu zip'ten çıkan `DersSpor` klasörünün **içindeki her şeyi** (`.github` klasörü dahil) sürükleyip bırak.
   `.github` klasörü görünmüyorsa: Windows'ta Dosya Gezgini → Görünüm → Gizli öğeler.
4. **Commit changes** düğmesine bas.

## 2) APK'yı indirme

1. Yükledikten sonra depoda **Actions** sekmesine gir. "APK oluştur" işi çalışmaya başlar (5–8 dakika sürer).
2. İş yeşil tik ile bitince depo ana sayfasının sağındaki **Releases** bölümünde `Sürüm 1` belirir.
3. Telefondan bu sayfayı aç (GitHub hesabına giriş yapmış olarak), `DersSpor-1.apk` dosyasını indir ve aç.
4. İlk seferde telefon "bilinmeyen uygulamaları yükle" izni ister; tarayıcına bu izni ver.

Her yeni yüklemede (commit) GitHub yeni bir sürüm üretir. Yeni APK'yı eskisinin üzerine kurabilirsin; **veriler silinmez**.

> Actions kırmızı çarpı ile biterse işe tıkla, "APK derle" adımındaki hata mesajını kopyalayıp Claude'a gönder.

## 3) İlk açılışta (Samsung / One UI)

- **Bildirim iznine** "İzin ver" de.
- Hatırlatmalar geç gelirse: Ayarlar sekmesi → *Uygulama ayarları* → **Pil** → **Kısıtlanmamış**.
- Ayarlar sekmesindeki **Test bildirimi gönder** düğmesiyle bildirimlerin çalıştığını kontrol et.

## 4) Bilgisayardan geliştirme

1. [Android Studio](https://developer.android.com/studio)'yu kur.
2. [GitHub Desktop](https://desktop.github.com/) ile depoyu bilgisayarına klonla (ya da `git clone`).
3. Android Studio'da **Open** → klonladığın klasörü seç. İlk açılışta gerekli her şeyi kendisi indirir.
4. Telefonu USB ile bağlayıp (Geliştirici seçenekleri → USB hata ayıklama) ▶ **Run** ile doğrudan telefona kurabilirsin.
5. Değişikliklerini GitHub Desktop'tan **Commit** + **Push** yaparsan GitHub yeni APK'yı yine kendisi üretir.

### Proje yapısı

```
app/src/main/java/com/dersspor/app/
├── App.kt, MainActivity.kt      Uygulama girişi, alt menü
├── data/
│   ├── Models.kt                Tüm veri tipleri (ders, oturum, antrenman...)
│   ├── Repository.kt            Verinin telefonda saklanması, pomodoro mantığı
│   └── Time.kt                  Tarih/saat yardımcıları
├── notify/
│   ├── Reminders.kt             Hangi bildirim ne zaman gelecek, alarm kurma
│   ├── Notifications.kt         Bildirim kanalları ve gösterme
│   └── Receivers.kt             Alarm çalınca / telefon açılınca
└── ui/
    ├── Theme.kt, Components.kt, Charts.kt   Ortak tasarım parçaları
    ├── study/                   Ders sekmesi (Program, Çalışma, Sınavlar, Yapılacaklar)
    ├── gym/                     Spor sekmesi (Plan, Antrenman, İlerleme)
    └── settings/                Ayarlar
app/src/main/res/values/strings.xml      İngilizce metinler
app/src/main/res/values-tr/strings.xml   Türkçe metinler
```

Teknolojiler: Kotlin, Jetpack Compose (Material 3), kotlinx.serialization. Minimum Android 13.
