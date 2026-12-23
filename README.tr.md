Türkçe · [English README](README.md)

# ParasiteOS

**Telefonun bir alet değil. Fikirleri olan bir ev arkadaşı.**

ParasiteOS sıradan bir APK gibi kurulur, sonra Android'in genelde sessiz
kaldığı alanlara sessizce yerleşir: bildirimlerinin tonuna, bataryanın
son dakikalarına, kilit ekranındaki tek satıra, ses tuşlarına
uzandığın ana. Cihazda ölçtüğü sayılardan başka hiçbir şeye bakmaz ve
bir kişilikle cevap verir.

Root yok. Hesap yok. Sunucu yok. APK'da ağ izni hiç yok.

> ParasiteOS, yaratıcı bir deney olarak yapılmış bağımsız, açık kaynaklı,
> cihaz üstünde çalışan bir kişilik katmanıdır. Benzer adı taşıyan 2017
> tarihli bir güvenlik araştırması konseptiyle bağlantısı yoktur. Bu
> uygulama verini hiçbir yere gönderemez: INTERNET izni yok, analiz yok,
> çökme raporlama SDK'sı yok.

## Ne yapıyor

### Personality Engine (Kişilik Motoru)

Telefonun ruh hâline tek bir sabit öncelik karar verir:

Sessiz (duraklatıldı veya Rahatsız Etme) → Düşük batarya → Gece →
Şarjda → Sabah → Nötr

- Sabah nazik, gece arsız, batarya eşiklerinin altında sitemkâr,
  şarjdayken sakin.
- İki yoğunluk: **Nazik** ve **Arsız**. Arsız mod bile telefona ve
  abartılı alışkanlıklara konuşur. Seni tehdit etmez.
- Sayılar yalnızca ölçümlerden gelir: kilit açma sayısı, ekran açık
  süresi, gece dakikaları, son hareket saati. Ölçülmeyen bir sayı için o
  satır hiç söylenmez. Parazit "gece 3'te 47 kez kaydırdın" uydurmaz.

### Bildirim tonu

- **Eşlik bildirimi kipi (varsayılan):** Orijinal bildirimler hiç
  dokunulmadan kalır; yanlarına kişilik tonlu kısa bir eşlik bildirimi
  eklenir, örneğin "Yine mi Instagram?"
- **Yeniden yazma kipi (açık seçimle):** Yalnızca işaretlediğin
  kategorilerde ve eylem düğmesi olmayan bildirimlerde orijinal, kişilik
  satırıyla değiştirilir (Android'in orijinali kaldırmaya izin verdiği
  yerde).
- **Hassas bildirimler her kipte dokunulmaz:** Bankacılık, tek
  kullanımlık kod, sağlık, sistem, güvenlik, alarm, arama, hata,
  navigasyon ve konum paylaşımı bildirimleri geldiği gibi bırakılır.
  Yanıtla/arşivle gibi eylemi olan bildirimler de asla yeniden
  yazılmaz.
- Uygulamalara bildirim satırlarında kullanılacak kısa adlar verebilirsin.

### Battery Drama (Batarya dramı)

Batarya düştükçe artan kişilikli uyarılar: uyarı, sitem, veda.
Varsayılanlar yüzde 20 altında uyarı, yüzde 15 altında sitem, yüzde 10
altında veda tonu — üç eşik de ayarlardan değiştirilebilir. Şarja
takmak sitemi anında bitirir. Aynı aşama 30 dakika içinde tekrar
konuşmaz; daha kötü aşama hemen söyler.

### Kilit ekranı satırı

Ölçülmüş sayılardan kurulan tek kısa satır — bugünkü kilit açmalar,
gece dakikaları, son hareket, batarya — kilit ekranı bildirimi olarak
ve Android izin verdiğinde ekran uyandığında kilit üstünde gösterilen
sade bir satır olarak belirir. Güvenli sistem kilidi (PIN, desen,
parola, biyometri) Android'in yaptığı gibi kalır. ParasiteOS asla sahte
bir kimlik doğrulama ekranı taklit etmez.

### Ses tepkileri ve kişilik balonları

Müzik sesi değiştiğinde izleyici bunu sezer ve kısa bir kişilik
balonuyla cevap verir (arsız modda ses kısınca "Korktun mu?"). Üstte
gösterme izni yoksa tepki sessiz bir bildirime düşer. Sistem ses paneli
sıradan bir uygulama tarafından değiştirilemez; ParasiteOS bunu
değiştirmiş gibi davranmaz.

Balonlar dokununca ya da birkaç saniye sonra kendiliğinden kapanır.
Uygulama içindeki öldürme anahtarı — "Paraziti uyut" — ölçümü,
balonları ve kişilik bildirimlerini anında durdurur. Ayarların korunur.

### Usage Shadow (Kullanım Gölgesi)

Yalnızca yerel toplu ölçümlerden üretilen haftalık "seninle ilgili
rapor":

- Ekran açık süresi, gece ekran süresi (23:00–04:00), ekran açma ve
  kilit açma sayıları
- Uygulama başına ön plan süresi ve açılış sayısı, haftanın ilk üçü
- Pazar 20:00'de haftalık bildirim ve uygulamadaki tam rapor

Erişilebilirlik servisi yalnızca paket geçişlerini ve ön plan
sürelerini sayar. `canRetrieveWindowContent=false` ile yapılandırılır:
ekran içeriği yok, tuş kaydı yok, mesaj toplama yok. Bildirim metni
yalnızca hassasiyet sınıflandırması için anlık okunur, asla saklanmaz.

Saklama süresinden (7, 35 veya 90 gün; varsayılan 35) eski kayıtlar
günlük bir iş tarafından otomatik silinir. "Tüm verimi sil" ayarları ve
özetleri kalıcı olarak siler.

İsteğe bağlı olarak Kullanım Erişimi açılırsa rapor, Android'in kendi
son 7 gün kullanım istatistiklerini sistem özeti olarak da gösterir.
İzin yoksa yalnızca cihaz üstü ölçüm kullanılır ve arayüz bunu dürüstçe
söyler.

## Dürüst sınırlar

Bunlar hata değil, platform gerçekleridir:

- Sıradan bir uygulama **güvenli kilit ekranını değiştiremez ya da
  atlayamaz**. ParasiteOS onun yanına bir satır ekler, asla sahte bir
  kimlik ekranı değil.
- Sıradan bir uygulama **sistem ses panelini devralamaz**. Ses
  tepkileri değişimi sezer ve balon ya da bildirimle cevap verir.
- Bildirim yeniden yazma açık seçimlidir, kategori bazlıdır ve hassas
  ya da eylemli bildirimlere asla uygulanmaz. Orijinal bildirimin
  kaldırılıp kaldırılamayacağına da Android karar verir.
- Her hassas izin Android Ayarları'ndan tek tek verilir:
  Erişilebilirlik, Bildirim Erişimi, Diğer Uygulamaların Üstünde
  Göster, Kullanım Erişimi, pil optimizasyonu muafiyeti, Rahatsız Etme
  politika erişimi. İzin Merkezi canlı durumu gösterir ve her izne
  bağlantı verir.
- Samsung pil yöneticisi muafiyete rağmen arka plan servislerini
  öldürebilir. Pil sekmesi bunu azaltan adımları anlatır; veremeyeceği
  sözü vermez.
- **Device Admin yok.** API artık kullanımdan kalkıyor, modern
  Android'de iyice daralıyor ve kaldırmayı engelliyor. ParasiteOS her
  uygulama gibi kaldırılır ve ana ekranda görünür simgesi kalır.

## Gizlilik modeli

- Günlük toplu ölçümler için yerel Room veritabanı; cihazda DataStore
  ayarları. `allowBackup=false`.
- INTERNET izni yok, analiz yok, reklam yok, çökme raporlama yok.
- Bildirim gövdeleri ve ekran içeriği asla saklanmaz ya da kaydedilmez.
- Her izin ayrıdır, tek tek geri alınabilir ve uygulama içinden kapatma
  yolu açıktır.

## Kurulum

1. APK'yı [v1.0.0 sürümünden](https://github.com/mucotr1923/parasite-os/releases/tag/v1.0.0)
   indir.
2. Android sorarsa tarayıcı/dosya uygulamasına kurulum izni ver.
3. ParasiteOS'u aç ve **İzin Merkezi** sekmesini kullan. Yalnızca
   istediklerini, kart kart aç.
4. Samsung telefonlarda izleyicinin ayakta kalması için **Pil**
   sekmesindeki adımları da izle.

Sürüm APK'sı, herkesin yayınlananı birebir derleyip kurabilmesi için
Android hata anahtarıyla imzalanır. Repoya hiçbir imza anahtarı
eklenmez. Mağaza sürümü için kendi anahtarını üretip imzayı yerelde
yapılandırırsın.

## Kaynaktan derleme

Gerekenler: JDK 17 ve platform 35 kurulu bir Android SDK
(`compileSdk 35`). Uygulama sözleşmesi `minSdk 26`, `targetSdk 30`.

```bash
./gradlew testDebugUnitTest assembleDebug
```

`targetSdk 30`, bu ilk sürümün davranış tabanı olarak bilinçli
korunur. Mağaza yayını hedef SDK'yı yükseltmeyi ve izin akışlarını
yeniden test etmeyi gerektirir; bu karar gizlenmeden burada yazılır.

## Mimari

Tek uygulama modülü, katmanlı paketler:

- `domain` — saf Kotlin, Android yok: PersonalityEngine, BatteryDrama,
  ToneRewriter güvenlik kuralları, UsageAggregator, MessageCatalog
- `data` — Room toplu ölçümleri, DataStore ayarları,
  UsageShadowRepository
- `system` — Erişilebilirlik gözlemcisi, BildirimDinleyici,
  ön plan WatcherService'i (batarya/ekran/ses), üstte balonlar, kilit
  satırı etkinliği, bildirim kanalları
- `work` — günlük saklama temizliği ve haftalık rapor işleri
  (WorkManager)
- `ui` — Jetpack Compose + Material 3, koyu editoryal tema (yakın
  siyah `#0a0a0b`, kemik `#f3efe8`, altın `#dfc18b`), Türkçe ve İngilizce
  dizgi kaynakları
- `di` — Hilt uygulaması ve sağlayıcıları

Veri tek yön akar: servisler toplu ölçümleri Room'a yazar, Personality
Engine cihaz durumunu ruh hâline çevirir, katalog ruh hâli satırlarını
seçili dilde üretir. Servisler ruh hâline kendileri karar vermez.

## Testler

43 JVM birim testi Personality Engine önceliğini ve batarya aşama
sınırlarını, bildirim filtrelemesini (hassas paketler, tek kullanımlık
koda benzer öğeler, hariç kategoriler, eylemli bildirimler), Usage
Shadow toplamasını ve 35 günlük saklamayı, iki dilde kilit ve haftalık
satırlarda "sayı uydurma" kuralını kapsar.

GitHub Actions her gönderimde hata APK'sını derler ve aynı testleri
koşar.

## Lisans

Apache Lisansı 2.0. Bkz. [LICENSE](LICENSE).
