# GitSec Selenium — Ajan Devir Teslim Sözleşmesi

Bu dosya Codex, Antigravity veya başka bir geliştirme ajanının çalışmaya aynı doğruluk
kaynağından devam etmesi içindir. Statik ilerleme özeti olarak kullanılmamalıdır; her
oturumda aşağıdaki dosyalar yeniden okunmalıdır.

## Zorunlu okuma sırası

1. `docs/MASTER_MIGRATION_PLAN.md`
2. `docs/migration/WORK_LOG.md`
3. `docs/migration/COVERAGE_INVENTORY_SUMMARY.md`
4. `docs/migration/PLAYWRIGHT_SCENARIO_INVENTORY.csv`
5. `docs/migration/SELENIUM_TEST_INVENTORY.csv`
6. Çalışılacak domainin coverage/queue dosyaları
7. İlgili Playwright spec, fixture, page object ve helper dosyalarının tamamı
8. İlgili Selenium Page/Component Object ve TestNG sınıfları

## Proje yolları

- Kaynak Playwright (salt okunur referans): `C:\Users\ridva\Desktop\TestAutomation`
- Geliştirilen Selenium projesi: bu repository (`TestAutomationSelenium`)
- Ortak ortam değerleri: `C:\Users\ridva\Desktop\TestAutomation\.env`
- `.env` hiçbir zaman kopyalanmaz, commit edilmez veya içeriği rapora/loga yazılmaz.
- Çalıştırırken `-Denv.file=C:\Users\ridva\Desktop\TestAutomation\.env` kullanılır.

## Değiştirilemez kararlar

- Java 21, Selenium 4/Selenide, TestNG, Maven, AssertJ, Awaitility, REST Assured,
  Allure ve SLF4J/Logback kullanılır.
- Playwright kod görünümü kopyalanmaz; davranış, aksiyon, assertion ve cleanup paritesi
  korunur.
- Page/Component Object locator ve aksiyonları taşır; iş sonucu assertion'ı testte olur.
- `Thread.sleep`, kırılgan absolute XPath ve zorunlu elementi sessizce atlayan
  `if (visible)` kullanılmaz.
- Başarı logu assertion tamamlanmadan yazılmaz.
- Secret, parola, OTP, reset link/token, cookie ve access token loglanmaz.
- `missing`, `skeleton`, `implemented`, `verified`, `blocked` durumları birbirine
  karıştırılmaz. Yalnız başarılı gerçek koşum ve kanıt sonrası `verified` yazılır.
- Kullanıcı değişiklikleri korunur; ilgisiz dosyalar geri alınmaz.

## Her tamamlanan adımın kapanış protokolü

1. İlgili tek test veya mümkün olan en dar test paketi çalıştırılır.
2. Ardından offline derleme çalıştırılır:
   `mvnw.cmd -o -DskipTests package` (gerekirse mevcut yerel Maven repo parametresiyle).
3. `outputs/migration/tools/build-coverage-inventory.ps1` çalışma kopyasına karşı çalıştırılır.
4. Coverage satırları gerçek kanıta göre güncellenir.
5. Yapılanlar, doğrulama komutu/sonucu, açık engel ve sonraki adım
   `docs/migration/WORK_LOG.md` dosyasına eklenir.
6. Rapor kopyaları workspace `outputs/migration` altında tutuluyorsa iki taraf senkronlanır.
7. Kullanıcıya; yapılan, doğrulanan, doğrulanamayan ve sıradaki iş kısa biçimde raporlanır.

## Tarayıcı sürüm standardı

- Tercih: eş sürümlü ve sabitlenmiş Chrome for Testing + ChromeDriver çifti.
- `CHROME_BINARY_PATH` Chrome for Testing `chrome.exe` dosyasını gösterir.
- `CHROMEDRIVER_PATH` aynı `MAJOR.MINOR.BUILD` sürümündeki `chromedriver.exe` dosyasını gösterir.
- `scripts/browser-driver-doctor.ps1` başarılı olmadan UI testleri `verified` sayılmaz.
- Sistem Chrome’unun otomatik güncellenmesine güvenilmez.

## Mevcut yön

Authentication kaynak karşılıkları uygulanmıştır; canlı doğrulama driver/dış erişim
beklemektedir. Sıradaki geliştirme Phase 2 Global UI/workspace’tir. İlk paket,
`global-layout.spec.ts` içindeki 4 ve `dashboard-ui.spec.ts` içindeki 5 senaryodur.
Güncel sayılar için mutlaka envanter ve WORK_LOG yeniden okunmalıdır.
