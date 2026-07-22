# Playwright → Selenium Migration Doğruluk Denetimi

Denetim tarihi: 19 Temmuz 2026

## Sonuç

Selenium projesinde geniş bir sınıf envanteri var; fakat sınıfların bulunması gerçek
senaryo eşdeğerliği anlamına gelmiyor. Kaynak Playwright projesinde 39 spec ve 146 test,
Selenium projesinde 32 test sınıfı ve 39 `@Test` bulunuyor. Test sayısı tek başına kalite
ölçütü değildir; asıl açık, kullanıcı aksiyonları ve iş sonucu assertion'larının önemli
bir kısmının taşınmamış olmasıdır.

## Kanıtlanmış temel farklar

| Alan | Playwright akışı | Mevcut Selenium akışı | Durum |
|---|---|---|---|
| Repository UI | Sidebar navigasyonu, refresh, grid/list, arama, filtreler, tablo seçimi, lisans toggle, backup modalı, pagination ve provider aksiyonları | Session enjekte eder, dashboard'u açar ve yalnızca `main` görünürlüğünü kontrol eder | İskelet |
| Scheduler | Daily, Weekly, Monthly ve Cron oluşturur; repository/timezone/form alanlarını doldurur; kaydı tabloda doğrular; cleanup yapar | Session enjekte eder ve yalnızca `main` görünürlüğünü kontrol eder | İskelet |
| Storage | Provider yapılandırması, validation, API failure ve edge-case senaryoları | Genel dashboard görünürlük smoke kontrolü | İskelet |
| Restore | Happy path ile validation dalları, seçimler ve sonuç durumları | Genel dashboard görünürlük smoke kontrolü | İskelet |
| Workspace | Switcher, settings sekmeleri, üyeler, roller, responsive davranışlar | Çoğunlukla sayfa/ana alan görünürlüğü | Kısmi/iskelet |
| Audit & Activity | Keşif, filtre, pagination, activity detayları ve export | Genel görünürlük smoke kontrolleri | İskelet |
| Billing | Gerçek plan değişikliği ve ödeme sağlayıcı dalları | Salt-okunur/genel görünürlük kontrolleri | Kısmi; mutation doğrulanmadı |

## Yanlış başarı üretme riski

Bir test yalnızca `main` elementini görüp ardından “oluşturma, güncelleme ve silme
başarıyla doğrulandı” logu yazmamalıdır. Başarı logu assertion değildir. Her başarı
mesajından önce o mesajdaki iş sonucunu kanıtlayan bir assertion bulunmalıdır.

Örnek kabul kriteri:

1. Kullanıcı aksiyonu gerçekten uygulanır.
2. Beklenen API veya UI state transition gözlenir.
3. İş sonucu kalıcı/veriye bağlı bir assertion ile doğrulanır.
4. Test veri oluşturduysa `finally`/lifecycle cleanup uygulanır.
5. Allure ve konsol logu aksiyon, beklenen sonuç ve gerçek sonucu açıklar.

## Öncelikli düzeltme sırası

1. Authentication'ın kanıtlanmış akışlarını regression altında sabitle.
2. Repository UI ve include/exclude/provider akışlarını birebir taşı.
3. Storage ve restore happy path + validation + failure dallarını taşı.
4. Scheduler Daily/Weekly/Monthly/Cron akışlarını ve cleanup'ı taşı.
5. Audit/activity/export akışlarını gerçek veri ve download assertion'larıyla taşı.
6. Billing/payment mutation senaryolarını güvenli sandbox ve açık opt-in ile taşı.
7. Workspace, responsive ve system edge-case parity'sini tamamla.

## Dashboard yaşam döngüsü düzeltmesi

Test tamamlandıktan sonra `running=false` olmasına rağmen biten kartın kimliği
`runningCardIds` içinde kalıyordu. Arayüz worker limitini dolu görüp bütün `.btn-run`
butonlarını devre dışı bırakıyordu.

Düzeltmeler:

- Sunucu yalnızca süreç gerçekten çalışıyorsa aktif kart kimliği yayımlar.
- Süreç tamamlanınca `activeProcess`, `activeCardId` ve `activeTarget` temizlenir.
- Arayüz `running=false` durumunda gecikmiş kart kimliklerini yok sayar.
- `done` olayında kart aktif kümeden çıkarılır; butonlar ve worker sayacı yenilenir.

Doğrulama koşusunda `ParallelExecutionTest` exit code `0` ile tamamlandı. Son durumda
29 run butonunun 0'ı disabled, çalışan kart sayısı 0 ve worker göstergesi `0/1` idi.

## Canlı site inceleme notu

Gerçek hedef `https://staging.dashboard.gitsec.io` olarak `.env` ve kaynak proje ile
uyumludur. Bu denetim sırasında uygulama adresi yerleşik tarayıcı tarafından
`ERR_BLOCKED_BY_CLIENT` ile engellendiği için canlı DOM incelemesi tamamlanamadı.
Akış karşılaştırması kaynak Playwright kodu ve Selenium kodu üzerinden yapılmıştır.
Canlı parity onayı, erişim engeli kaldırıldıktan sonra ayrıca yürütülmelidir.
