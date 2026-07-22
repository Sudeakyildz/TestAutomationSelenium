# GitSec Playwright → Selenium Total Migration Planı

Plan tarihi: 19 Temmuz 2026

## Total hedef

`C:\Users\ridva\Desktop\TestAutomation` içindeki Playwright otomasyonunda test edilen
bütün GitSec senaryoları, `TestAutomationSelenium` projesine eksiksiz aktarılacaktır.

“Eksiksiz” kapsam şunları içerir:

- Happy path, validation, negative, edge-case ve mocked-failure senaryoları.
- Authentication, API bootstrap, session/cookie/localStorage davranışları.
- OAuth, e-posta aktivasyonu, OTP, storage ve payment gibi üçüncü taraf akışları.
- Kaynaktaki kullanıcı aksiyonları, ara durumlar ve gerçek iş sonucu assertion'ları.
- Test verisi üretimi, cleanup, idempotency ve tekrar çalıştırılabilirlik.
- Fixture, page object, helper, network mock ve recovery davranışlarının gerekli karşılıkları.
- Log, screenshot, browser console/network ve Allure kanıtları.
- Dashboard'da doğru Happy Path / Edge Case / Tümü eşlemesi.

Playwright kod görünümü kopyalanmayacak; Java/Selenium mimarisi korunacaktır. Ancak
test edilen davranış, beklenen sonuç ve kapsam Playwright ile eşdeğer olacaktır.

## Mevcut bulgular

- Playwright: 39 spec, 132 gerçek başlıklı test tanımı.
- Selenium: 35 test sınıfı, 43 `@Test` (20 Temmuz envanteri).
- Önceki 146 sayısı, test gövdelerindeki 14 koşullu `test.skip(...)` çağrısını yanlışlıkla
  bağımsız senaryo saydığı için düzeltilmiştir.
- Sayıların eşit olması zorunlu değil; her kaynak senaryonun izlenebilir Selenium
  karşılığı olması zorunlu.
- Repository, scheduler, storage, restore, workspace, audit ve billing sınıflarının
  önemli bölümü gerçek akış yerine yalnızca genel görünürlük kontrolü yapıyor.
- Bazı başarı logları, iddia edilen iş sonucunu kanıtlayan assertion içermiyor.
- Dashboard kartı bulunması testin tamamlandığını kanıtlamıyor.
- Test-sonu dashboard kilitlenmesi giderildi ve kısa koşuda 29 butonun yeniden aktif
  olduğu doğrulandı.

## Tek doğruluk kaynağı: coverage matrisi

Her Playwright `test(...)` kaydı matriste ayrı satır olacaktır:

| Alan | İçerik |
|---|---|
| Source | Spec yolu, test başlığı ve tag |
| Sınıf | Auth/repository vb.; happy/edge/mock/external |
| Preconditions | Env, session, provider ve test verisi |
| Actions | Kullanıcının yaptığı gerçek adımlar |
| Assertions | Ara durum ve nihai iş sonucu |
| Cleanup | Oluşturulan verinin geri alınması |
| Selenium target | Java class/metot |
| Dashboard target | Kart ve çalışma modu |
| Status | missing/skeleton/implemented/verified/blocked |
| Evidence | Son koşu ve Allure/artifact kanıtı |

Durumlar:

- `missing`: Karşılığı yok.
- `skeleton`: Kod var ama gerçek akış/assertion eksik.
- `implemented`: Kodlandı, hedef ortamda kanıtlanmadı.
- `verified`: Kaynakla karşılaştırıldı ve suite başarıyla çalıştı.
- `blocked`: Uygulama hatası, CAPTCHA, erişim veya üçüncü taraf engeli kanıtlı.

Yalnızca `verified` tamamlanmış sayılır. `SkipException`, sessiz `if visible` atlaması
ve yalnızca `<main>` görünürlüğü tamamlanma değildir.

## Toplu uygulama planı

### 0 — Envanter ve güvenlik kapıları

1. 39 spec içindeki 132 senaryoyu matrise otomatik çıkar.
2. Fixture, page object, helper, route mock ve `.env` gereksinimlerini ilişkilendir.
3. Selenium sınıfları ile dashboard hedeflerini aynı matrise bağla.
4. Mutation testlerini `safe`, `cleanup-required`, `destructive-opt-in` olarak ayır.
5. Secret değerleri kopyalamadan mevcut `.env` çözümlemesini doğrula.

Çıkış: Kaynakta matrise girmemiş test sayısı `0`.

### 1 — Authentication parity

- Login happy path, API login ve mocked login.
- Form validation, yanlış parola, 500, 429 ve disconnect.
- Forgot-password gerçek ve mocked akışları.
- Registration validation, dinamik kayıt, mail aktivasyonu ve login.
- Logout, session temizliği ve korumalı sayfaya geri dönüş.
- CAPTCHA akışını açık `manual-interactive` olarak etiketleme.

Çıkış: Auth senaryolarının tamamı `verified` veya kanıtlı `blocked`.

### 2 — Global UI ve workspace

- Sidebar, header, arama, tema, profil menüsü ve navigasyon.
- Dashboard lisans/tur/view-all/recent-activity davranışları.
- Workspace switcher, settings, üyeler, repository sekmeleri ve wizard.
- Rol/yetki ile tablet/mobil responsive davranışlar.

Çıkış: Yalnızca görünürlük kontrolü yapan iskelet kalmaması.

### 3 — Repository ve provider

- Navigasyon, refresh, grid/list, arama ve filtre dropdown'ları.
- Tablo seçimi, lisans switch'i, GitHub linki, backup modalı ve pagination.
- Include/exclude, backup options ve edge cases.
- GitHub/Bitbucket connect, popup, callback, cancel ve OTP dalları.

Çıkış: Her akışta gerçek aksiyon, iş sonucu assertion'ı ve gerekli cleanup.

### 4 — Storage, backup, restore ve scheduler

- Storage happy path, validation, API failure ve edge cases.
- Backup UI ve provider seçenekleri.
- Restore happy path, validation ve sonuç durumları.
- Daily/Weekly/Monthly/Cron scheduler oluşturma ve doğrulama.
- Enable/disable/delete, validation ve cleanup.

Çıkış: Her nesne benzersiz isimli, UI/API sonucuyla doğrulanmış ve temizlenmiş.

### 5 — Audit, activity ve full-flow

- Audit discovery ve full-flow auditor.
- Activity detayları, filtreler ve pagination.
- Gerçek download olayı, dosya varlığı ve içerik kontrolü.

### 6 — Billing, payment ve destructive operations

- Plan/billing cycle kontrolleri ve kaynak license-change akışı.
- Iyzico/payment popup, OTP ve sonuç doğrulaması.
- Destructive operation confirm/cancel koruması.
- Gerçek mutation yalnızca açık opt-in ve güvenli sandbox/test hesabıyla.

### 7 — System ve mocked edge cases

- `mocked-edge-cases.spec.ts` ve `system-edge-cases.spec.ts` içindeki bütün dallar.
- Network response/status, timeout, retry ve UI hata sonucu.
- Chunk-load recovery gibi fixture davranışlarının karşılığı.

### 8 — Dashboard ve CI parity

1. Her verified metoda doğru dashboard kartı/target bağla.
2. Happy/Edge/Tümü seçimlerinin farklı doğru suite'leri çalıştırdığını doğrula.
3. Bilinmeyen kartların global-layout testine düşmesini kaldır; açık hata döndür.
4. Success/failure/stop/timeout/disconnect sonrası buton lifecycle testleri ekle.
5. CI sırası: foundation → auth → domain suites → secret scan → report.
6. Coverage gate: `missing=0` ve `skeleton=0` olmadan migration tamamlanmasın.

## Selenium uygulama standartları

- Locator/aksiyon Page veya Component Object'te; iş sonucu assertion testte.
- Öncelik: `id`, `data-testid`, `name`, dayanıklı CSS, son çare göreli XPath.
- `Thread.sleep` yok; Selenide condition veya explicit `WebDriverWait`.
- DOM değişiminden sonra eski `WebElement` saklanmaz.
- Assertion'dan önce başarı logu yazılmaz.
- Zorunlu UI, `if visible` ile sessizce atlanmaz.
- Her mutation için worker-safe benzersiz veri ve teardown/finally cleanup.
- Retry ürün assertion hatasını gizlemez.
- Secret değerler log, exception, screenshot adı veya Allure'a yazılmaz.

## Her senaryo için çalışma yöntemi

1. Spec, fixture, page object ve helper birlikte okunur.
2. Preconditions, aksiyonlar, assertion'lar ve cleanup matrise yazılır.
3. Canlı DOM mümkünse incelenip dayanıklı locator belirlenir.
4. Page/Component Object uygulanır.
5. Selenium testi kaynak iş davranışına göre yazılır.
6. Tek test; ardından sınıf/domain suite çalıştırılır.
7. Aynı hedef dashboard kartından çalıştırılır.
8. Log, screenshot ve Allure kanıtları incelenir.
9. Matris ancak bunlar tamamlanınca `verified` yapılır.

## Total migration kabul kriterleri

- 132 kaynak senaryonun tamamı matriste.
- `missing=0`, `skeleton=0`.
- Her kaynak senaryonun Java class/metot karşılığı var.
- Happy, negative, validation, mock ve external ayrımı korunuyor.
- Kaynaktaki gerçek aksiyonlar ve iş sonucu assertion'ları karşılanıyor.
- Mutation cleanup'ları kanıtlanmış.
- Dashboard eşlemelerinde yanlış test/fallback yok.
- Foundation, domain ve full-regression sonuçları raporlanmış.
- Skip'ler gerekçeli ve görünür; hata başarı gibi raporlanmıyor.
- Secret artifact scan temiz.
- Guide, audit ve coverage matrisi güncel.

## Teslim sırası ve ilerleme raporu

1. Coverage matrisi + authentication kapanışı.
2. Global UI/workspace.
3. Repository/provider.
4. Storage/backup/restore.
5. Scheduler.
6. Audit/activity/full-flow.
7. Billing/payment/destructive.
8. System/mocked edge cases.
9. Dashboard parity, full regression ve CI coverage gate.

Her pakette dört sayı raporlanır: `missing`, `skeleton`, `implemented`, `verified`.
İlerleme sınıf sayısıyla değil, doğrulanmış kaynak senaryo sayısıyla ölçülür.
