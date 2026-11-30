# volley-match-state

Android için voleybol skorboard uygulaması (Kotlin, Jetpack Compose, Android 7.0+).

## Özellikler

- Takım adları, 3 veya 5 set üzerinden maç; setler 25, karar seti 15 sayı, 2 sayı farkla.
- Skor paneline dokununca sayı eklenir, **Geri Al** ile son işlem geri alınır.
- Servisteki takım ve servis atan bölge gösterilir.
- Her takım için 5-1 veya 4-2 sistemine göre, sayılarla birlikte dönen saha içi diziliş.
- Set sonunda skor ve set özeti; sonraki sette taraflar yer değiştirir.
  Karar setinde 8. sayıda saha değişir.
- Set sonuçları cihazda saklanır. Yarım kalan maç uygulama yeniden açılınca devam eder.
- İsteğe bağlı oyuncu listesi (forma no ve pozisyon).
- İsteğe bağlı libero: **Libero girişi** arka hattaki orta oyuncuyla liberoyu değiştirir.
- Açılış ekranı ve ana menü: Skorboard, Yeni Maç, Kayıtlı Sonuçlar, Ayarlar.
- Telefon ve tablet ekranına uyan skorboard (dikey ve yatay).
- Türkçe ve İngilizce arayüz (**Ayarlar > Dil**).
- **Ayarlar**: dil, ekranın açık kalması ve oyuncu değişikliği kurallarının açıklaması.

## Libero

Düğme kullanılmazsa takım iki orta oyuncuyla oynar. Libero değişimi oyuncu değişikliği sayılmaz.

- Libero ön hatta döndüğünde veya servis atması gerekeceğinde otomatik çıkar.
- Servis atacak orta oyuncunun yerine giremez.
- Elle yapılan iki libero değişimi arasında bir ralli oynanmalıdır.
- Libero sahadayken yerine girdiği oyuncu için oyuncu değişikliği yapılamaz.
- Listede libero varsa onun numarası kullanılır (birden fazlaysa seçilir); yoksa "L" gösterilir.

## Oyuncu değişikliği kuralları

| Kural | Uygulama |
| --- | --- |
| Takım başına sette en fazla 6 değişiklik | 7. değişiklik reddedilir |
| 15.6.1: Başlangıç oyuncusu bir kez çıkar, bir kez ve yalnız kendi yerine döner | Zorunlu |
| 15.6.2: Yedek bir kez girer, yalnız aynı başlangıç oyuncusuyla değişir | Zorunlu |
| Libero normal oyuncu değişikliğine katılamaz | Listede libero olarak işaretlenen numara reddedilir |

Değişiklik yapabilmek için o setin 6 başlangıç numarası girilmelidir. İlk değişiklikten sonra
başlangıç dizilişi kilitlenir. Oyuncu listesi girildiyse yalnız listedeki numaralar kullanılabilir.

### Kapsam dışı

- Sakatlık veya diskalifiye nedeniyle istisnai değişiklik (15.7, 15.8)
- Mola ve ceza kartı takibi
- Değişiklik talebinin zamanlamasına ilişkin kurallar

## Derleme

JDK 17 ve Android SDK (platform 35) gerekir. SDK yolu `ANDROID_HOME` veya `local.properties`
içindeki `sdk.dir` ile verilir.

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

APK: `app/build/outputs/apk/debug/volley-match-state-debug.apk` (debug imzalıdır, mağaza yayını için değildir).
