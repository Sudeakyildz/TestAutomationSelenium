# GitSec Selenium Test Automation — Proje Rehberi

> Bu dosya projenin amacı, kapsamı, teknik kararları, kullanım biçimi, mevcut durumu,
> güvenlik kuralları ve yol haritası için ana başvuru kaynağıdır. Kod veya kapsam
> değiştiğinde bu belge de aynı değişiklik içinde güncellenmelidir.

## 1. Projenin amacı

Bu proje, `C:\Users\ridva\Desktop\TestAutomation` konumundaki mevcut Playwright +
TypeScript otomasyonunda bulunan GitSec iş senaryolarını bağımsız bir Selenium + Java
projesine taşımak için oluşturuldu.

Temel hedefler:

- **Total hedef:** Kaynak Playwright projesinde test edilen bütün senaryoları; happy
  path, validation, edge case, mocked failure, üçüncü taraf entegrasyonu, assertion ve
  cleanup davranışlarıyla Selenium projesine eksiksiz eklemek ve eşdeğerliği kanıtlamak.
- Playwright projesindeki iş davranışlarını Selenium tarafında aynı sonuçları
  doğrulayacak şekilde yeniden üretmek.
- Kaynak projeyi birebir kopyalamadan Java ekosistemine uygun, sürdürülebilir ve farklı
  bir mimari kurmak.
- UI, API, authentication, üçüncü taraf servis ve hata senaryolarını tek otomasyon
  projesinden yönetmek.
- Testleri terminale bağımlı kalmadan yerel web arayüzünden seçip çalıştırabilmek.
- Test sonuçlarını teknik Maven gürültüsünün yanında kullanıcı tarafından anlaşılır
  bir senaryo günlüğüyle göstermek.
- Gizli bilgileri kaynak koda, raporlara veya artifact dosyalarına yazmadan mevcut
  güvenli `.env` değerlerini kullanmak.
- Playwright kapsamının tamamını kontrollü biçimde Selenium'a taşımak; kaynakta karşılığı
  olan hiçbir senaryoyu gerekçesiz biçimde dışarıda bırakmamak.

Bu projenin amacı Playwright kodunu satır satır Java'ya çevirmek değildir. Amaç,
senaryoların doğruladığı kullanıcı ve iş sonuçlarını Selenium mimarisinde güvenilir
şekilde yeniden kurmaktır.

Total hedefin aşamaları ve kabul kapıları `docs/MASTER_MIGRATION_PLAN.md`; güncel kanıt
ve ilerleme kayıtları `docs/migration/WORK_LOG.md` içinde tutulur.

## 2. Proje konumları

| Kaynak | Konum |
|---|---|
| Referans Playwright projesi | `C:\Users\ridva\Desktop\TestAutomation` |
| Yeni Selenium projesi | `C:\Users\ridva\Desktop\TestAutomationSelenium` |
| Varsayılan güvenli environment dosyası | `C:\Users\ridva\Desktop\TestAutomation\.env` |
| Yönetim arayüzü | `http://127.0.0.1:4317` |

İki proje aynı GitSec ürününü test eder ancak kod, klasör yapısı, test yaşam döngüsü,
raporlama ve arayüz tasarımı birbirinden bağımsızdır.

## 3. Temel teknik kararlar

### 3.1 Dil: Java

Java seçilme nedenleri:

- Selenium'un en olgun ve geniş kurumsal kullanım alanlarından birine sahip olması.
- TestNG, Maven, REST Assured, Awaitility ve Allure ile güçlü entegrasyon.
- Büyük ve uzun ömürlü otomasyon projelerinde katmanlı mimari ve tip güvenliği.
- Paralel execution, listener, CI/CD ve Selenium Grid desteğinin olgun olması.
- Ekip büyüdüğünde ortak standartların daha kolay uygulanabilmesi.

Kaynak/bytecode hedefi Java 21'dir. Bu Windows makinede iki farklı JDK 21 dağıtımında
yerel `javac` resource-close problemi görüldüğü için `mvnw.cmd`, doğrulanmış JDK 25 ile
`--release 21` derleme yapar. Üretilen bytecode ve kullanılabilen API seviyesi Java 21
uyumludur. Linux CI ortamında doğrudan JDK 21 doğrulaması yapılmalıdır.

### 3.2 Kullanılan ana teknolojiler

| Teknoloji | Sürüm | Amaç |
|---|---:|---|
| Java | 21 hedefi | Ana programlama dili |
| Selenium | 4.46.0 | WebDriver ve tarayıcı otomasyonu |
| Selenium DevTools v150 | 4.46.0 | Chrome 150 CDP, network mock ve auth |
| Selenide | 7.16.2 | Akıllı explicit wait ve daha okunabilir UI API'si |
| TestNG | 7.12.0 | Test lifecycle, group, suite ve listener |
| Maven | Wrapper ile | Build, dependency ve test çalıştırma |
| REST Assured | 6.0.0 | API testleri ve authentication bootstrap |
| Awaitility | 4.3.0 | Koşul tabanlı polling ve asenkron doğrulama |
| AssertJ | 3.27.6 | Okunabilir assertion API'si |
| Allure | 2.31.0 | Raporlama ve test metadata |
| Jackson | 2.20.1 | JSON/JWT response işleme |
| SLF4J + Logback | 1.5.21 | Uygulama/test loglama |
| Java HttpServer | JDK | Yerel Selenium Control Deck sunucusu |

### 3.3 Neden doğrudan Selenium yerine Selenide de var?

Selenide, Selenium WebDriver üzerinde çalışır. Selenium'un explicit wait ihtiyacını
koşul tabanlı ve okunabilir bir API ile yönetir. Bu projede:

- Driver ve DevTools işlemleri Selenium ile,
- Sayfa elementleri ve UI koşulları Selenide ile,
- API işlemleri REST Assured ile yürütülür.

Bu yaklaşım `Thread.sleep` kullanımını azaltır, flakiness riskini düşürür ve testlerin
okunabilirliğini artırır.

## 4. Mimari

```text
src/
├── main/
│   ├── java/io/gitsec/dashboard/
│   │   └── AutomationDashboardServer.java
│   └── resources/dashboard/
│       └── index.html
└── test/
    ├── java/io/gitsec/
    │   ├── automation/
    │   │   ├── api/            # GitSec API istemcileri
    │   │   ├── auth/           # Session oluşturma ve browser injection
    │   │   ├── browser/        # Driver, navigation, CDP/network adapter
    │   │   ├── config/         # .env ve config yönetimi
    │   │   ├── reporting/      # Lifecycle ve anlaşılır TestNG logları
    │   │   └── ui/             # Page Object'ler
    │   └── tests/
    │       ├── authentication/  # Authentication senaryoları
    │       └── foundation/      # Environment ve erişilebilirlik
    └── resources/
        ├── suites/              # TestNG XML suite'leri
        ├── schemas/             # API JSON schema'ları
        └── META-INF/services/   # TestNG listener kaydı
```

### 4.1 Katman sorumlulukları

- **Tests:** Kullanıcı/iş sonucunu ifade eder. Altyapı detayını minimumda tutar.
- **Page Objects:** Locator, action ve sayfa koşullarını kapsüller.
- **Auth services:** API login, JWT doğrulama, workspace çözümleme ve session cache.
- **Browser services:** Driver kurulumu, Basic Auth, CDP, network stubbing.
- **API clients:** Endpoint çağrıları ve request hazırlığı.
- **Config:** `.env`, environment ve system property önceliğini yönetir.
- **Reporting:** Test başlangıç/sonuç/süre/skip/hata olaylarını üretir.
- **Dashboard:** Yalnızca whitelist'te bulunan Maven hedeflerini çalıştırır.

## 5. Configuration ve `.env`

Proje gerçek secret değerlerini kendi klasörüne kopyalamaz. Varsayılan olarak kaynak
Playwright projesinin aşağıdaki dosyasını okur:

```text
C:\Users\ridva\Desktop\TestAutomation\.env
```

Farklı bir dosya kullanmak için:

```powershell
.\mvnw.cmd test -Denv.file="D:\secure\gitsec.env"
```

Öncelik sırası:

1. System property: `-Denv.KEY=value`
2. İşletim sistemi environment variable
3. Seçilen `.env` dosyası
4. Kod içindeki güvenli varsayılan değer

### 5.1 Temel environment anahtarları

| Anahtar | Kullanım |
|---|---|
| `DASHBOARD_BASE_URL` | GitSec dashboard adresi |
| `API_BASE_URL` | GitSec API adresi |
| `E2E_BASIC_AUTH_USER` | Staging Basic Auth kullanıcısı |
| `E2E_BASIC_AUTH_PASS` | Staging Basic Auth parolası |
| `E2E_USER_EMAIL` | Mevcut test kullanıcısı |
| `E2E_USER_PASSWORD` | Test kullanıcı parolası |
| `WORKSPACE_ID` | Tercihli workspace; yoksa API'den çözülür |
| `E2E_CODE_PROVIDER` | Varsayılan `github` |
| `E2E_STORAGE_PROVIDER` | Varsayılan storage sağlayıcısı |
| `RUN_EXTERNAL` | Gerçek staging/API erişimini açar |
| `RUN_MANUAL_INTERACTIVE` | Manuel CAPTCHA/OAuth akışını açar |

Gelecek üçüncü taraf senaryoları için GitHub, Gmail/IMAP, Google/TOTP, storage ve ödeme
anahtarları `.env.example` içinde belgelenmiştir.

### 5.2 Secret güvenliği

- Gerçek `.env` commit edilmez.
- Token, parola ve Basic Auth değeri loglanmaz.
- JWT veya auth state diske yazılmaz; session cache yalnızca memory'dedir.
- Test artifact'ları secret pattern taramasından geçirilmelidir.
- Hata mesajlarında request header veya credential body gösterilmez.
- Dashboard API'si `.env` değerlerini frontend'e göndermez.
- Arayüz yalnızca `127.0.0.1` üzerinde dinler.

## 6. Authentication mimarisi

### 6.1 Authentication Happy Path

UI login CAPTCHA'ya bağlı olduğundan, UI login davranışı özel olarak test edilmiyorsa
setup işlemi API üzerinden yapılır:

1. `AuthApi`, gerçek sign-in endpoint'ine istek gönderir.
2. `SessionManager`, response ve JWT'yi işler.
3. Token expiry ve kullanıcı identity bilgisi doğrulanır.
4. `WORKSPACE_ID` yoksa workspace API üzerinden çözülür.
5. Session memory'de cache edilir.
6. `BrowserSessionInjector`, gerekli cookie ve localStorage state'ini tarayıcıya ekler.
7. Workspace dashboard açılır.
8. `DashboardPage`, kullanıcı tarafından görülen dashboard sonucunu doğrular.

Bu akış `AuthenticatedSessionUiTest` sınıfındadır ve Control Deck'te
**Authentication Happy Path** olarak gösterilir.

### 6.2 Basic Auth

Basic Auth credential'ı URL içine yazılmaz ve global `Authorization` header olarak
eklenmez. `BrowserNavigator`, Chrome DevTools Fetch auth challenge mekanizmasını yalnızca
dashboard origin'i için geçici olarak etkinleştirir. Böylece credential'ın üçüncü taraf
isteklere sızması engellenir.

### 6.3 Network mocking

Playwright `page.route` karşılığı olarak `NetworkStub` kullanılır:

- JSON POST response üretme,
- HTTP 500/429 gibi response'ları taklit etme,
- Browser seviyesinde network request failure oluşturma,
- Eşleşen POST sayısını izleme,
- Test sonunda Fetch domain ve listener temizliği.

Adapter `AutoCloseable` olduğu için `try-with-resources` ile kullanılmalıdır.

### 6.4 CAPTCHA

- Gerçek CAPTCHA otomatik olarak bypass edilmez.
- Kullanıcı etkileşimli testler `manual-interactive` grubundadır.
- Mocked failure testlerinde yalnızca test kapsamını açmak için init-script/test double
  kullanılabilir.
- Init-script, Playwright `addInitScript` davranışına eşdeğer biçimde navigasyondan önce
  kurulmalıdır.

## 7. Mevcut test kapsamı

### 7.1 Foundation

| Test | Amaç |
|---|---|
| `EnvironmentContractTest` | Kaynak `.env` dosyasını secret göstermeden yükler |
| `DashboardAvailabilityTest` | Dış erişim açıldığında dashboard erişilebilirliğini doğrular |

### 7.2 Login API

`LoginApiTest`:

- Gerçek sign-in çağrısını yapar.
- HTTP success durumunu doğrular.
- Response contract/schema doğrulaması yapar.
- Token/authentication response yapısını kontrol eder.

### 7.3 Login UI

`LoginUiTest`:

- Boş formda submit düğmesinin kapalı kalması.
- Geçersiz e-posta formatı.
- Çok uzun e-posta ve kısa parola boundary değerleri.
- Manuel CAPTCHA sonrası gerçek UI login akışı.

### 7.4 Reusable session

`AuthenticatedSessionUiTest`:

- API üzerinden gerçek session oluşturur.
- Session'ı cookie/localStorage olarak browser'a enjekte eder.
- Workspace dashboard'un açıldığını doğrular.

### 7.5 Login failure senaryoları

`LoginFailureUiTest`:

- HTTP 500.
- HTTP 429 rate limit.
- Browser-level network failure.
- Hata sonrası formun kullanılabilir kalması.

Bu senaryoların kullanıcı uyarısı beklentileri mevcut staging UI'da güvenilir şekilde
render edilmediği için `known-defect` olarak tutulur.

### 7.6 Forgot password

`ForgotPasswordUiTest`:

- CAPTCHA mock'unu navigasyondan önce kurar.
- Reset POST isteğini CDP ile yakalar.
- 200 JSON response döndürür.
- Request'in gerçekten oluştuğunu sayaçla doğrular.
- Kullanıcıya başarı bildirimi gösterilmesini bekler.

Staging UI POST 200 sonrası başarı bildirimi göstermediği için senaryo
`known-defect` durumundadır. Kaynak Playwright testindeki geniş `/email/` assertion'ı,
statik form etiketini başarı sanarak yanlış pozitif üretebiliyordu; Selenium testi bu
yanlış pozitifi kabul etmez.

### 7.7 Registration validation

`RegisterValidationUiTest`:

- Boş kayıt formu.
- Geçersiz e-posta.
- Terms/privacy onayı olmadan submit.
- Çok uzun değerler ve kısa/geçersiz parola boundary kontrolü.

Mevcut otomatik kayıt kapsamı edge/validation odaklıdır. Gerçek kullanıcı oluşturma,
mail doğrulama ve başarılı registration happy path henüz tamamlanmamıştır.

### 7.8 Logout security

`LogoutUiTest`:

- API session ile dashboard açar.
- Kullanıcı menüsünden logout işlemini gerçekleştirir.
- Cookie'leri temizler.
- Korumalı dashboard'a tekrar erişmeye çalışır.
- Kullanıcının sign-in sayfasına yönlendirildiğini doğrular.

## 8. Test sınıflandırmaları

### 8.1 TestNG grupları

| Grup | Anlamı |
|---|---|
| `foundation` | Config ve altyapı kontratı |
| `smoke` | Hızlı temel güven kontrolü |
| `critical` | Ürün için kritik iş davranışı |
| `api` | API seviyesinde test |
| `ui` | Browser/UI testi |
| `external` | Staging veya gerçek dış servise bağlanır |
| `authenticated` | Authenticated session gerektirir |
| `validation` | Form/boundary doğrulaması |
| `mocked` | Network veya dependency mock kullanır |
| `regression` | Daha geniş regresyon kapsamı |
| `known-defect` | Doğrulanmış mevcut ürün kusuru |
| `manual-interactive` | CAPTCHA/OAuth gibi insan etkileşimi ister |

### 8.2 Happy path, edge case ve tüm kapsam

Control Deck her özellik kutusunda üç seçenek sunar:

- **Başarılı Akış:** Beklenen normal kullanıcı sonucunu doğrular.
- **Sınır Durumları:** Validation, hata, network ve boundary senaryolarını çalıştırır.
- **Tümünü Çalıştır:** Özellik için mevcut bütün otomatik senaryoları çalıştırır.

Henüz otomatik testi bulunmayan kapsamlar arayüzde pasif gösterilir. Pasif butonlar test
varmış gibi davranmamalı ve yanlış güven vermemelidir.

## 9. Test suite'leri ve komutlar

### 9.1 Foundation

```powershell
.\mvnw.cmd test -Pfoundation
```

Browser veya gerçek dış istek gerektirmez.

### 9.2 Smoke

```powershell
.\mvnw.cmd test -Psmoke
```

Gerçek staging kontrollerini açmak için:

```powershell
$env:RUN_EXTERNAL='true'
.\mvnw.cmd test -Psmoke
```

### 9.3 API smoke

```powershell
$env:RUN_EXTERNAL='true'
.\mvnw.cmd test -Papi-smoke
```

### 9.4 UI authentication smoke

```powershell
$env:RUN_EXTERNAL='true'
.\mvnw.cmd test -Pui-smoke -Dheadless=true
```

### 9.5 Tek test sınıfı

```powershell
.\mvnw.cmd test -Dtest=RegisterValidationUiTest
```

### 9.6 Known defect testleri

```powershell
$env:RUN_EXTERNAL='true'
.\mvnw.cmd test -Pui-smoke -Drun.known.defects=true
```

Known-defect testleri normal CI sonucuna dahil edilmemelidir. Ürün düzeltmesinden sonra
beklentiler tekrar çalıştırılıp group kaldırılmalıdır.

### 9.7 Manuel CAPTCHA

```powershell
$env:RUN_EXTERNAL='true'
$env:RUN_MANUAL_INTERACTIVE='true'
.\mvnw.cmd test -Dtest=LoginUiTest -Dheadless=false
```

## 10. Selenium Control Deck

### 10.1 Başlatma

- **PowerShell / CMD**: `.\launch-dashboard.cmd` veya `launch-dashboard.cmd` dosyasına çift tıklayın.
- **Git Bash (MINGW64)**: `./launch-dashboard.cmd` veya `./launch-dashboard.sh`

Alternatif terminal komutu:

```powershell
.\mvnw.cmd -DskipTests compile exec:java
```

Arayüz:

```text
http://127.0.0.1:4317
```

Sunucu kodu değiştirildiğinde çalışan dashboard prosesi yeniden başlatılmalıdır.
HTML resource değişikliği de güvenilir doğrulama için compile + restart sonrasında
kontrol edilmelidir.

### 10.2 Arayüz özellikleri

- Modern, responsive ve koyu tema (glassmorphism/Inter font) görsel tasarım.
- Açılıp kapanabilen ve tercihini localStorage'da saklayan sidebar.
- Türkçe GitSec uyumlu modüler arayüz (Kimlik Doğrulama, API, Güvenlik, Test Paketleri).
- Canlı arama (search bar) ve filtreleme çipleri.
- Feature bazlı test kutuları ve 3 farklı kapsama seçeneği (Başarılı Akış, Sınır Durumları, Tümünü Çalıştır).
- Headed/headless (Chrome görünürlük) seçimi.
- Staging/dış sistem erişimi seçimi (`RUN_EXTERNAL`).
- Known-defect çalıştırma seçimi (`run.known.defects`).
- Tek tıkla Allure Raporu başlatma ve tarayıcıda açma (`/api/allure`).
- Tek tıkla terminal loglarını temizleme (`/api/clear-logs`).
- Log içi kelime arama ve canlı filtreleme.
- Oto-kaydır (Auto-scroll lock) açma/kapatma.
- Logları panoya kopyalama (Copy log).
- Çalışan testi durdurma (`/api/stop`).
- Playwright benzeri adım adım ikonlu senaryo zaman çizelgesi (Event & Step Timeline).
- Ham Maven terminal çıktısı sekmesi.
- Canlı durum rozetleri (Running pulse animation, Pass/Fail sayaçları).

### 10.3 Dashboard güvenliği

- Yalnızca `127.0.0.1` üzerinde dinler.
- Kullanıcıdan ham Maven argümanı almaz.
- Çalıştırılabilir hedefler Java tarafında whitelist olarak tanımlıdır.
- `.env` veya secret içerikleri API response'a eklenmez.
- Aynı anda bir aktif test prosesi çalıştırılır.
- Frontend'in verdiği target id whitelist'te yoksa request reddedilir.
- Test prosesleri UTF-8 kodlaması (`-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8`) ile çalıştırılarak Türkçe karakter bozulmaları engellenir.

## 11. Loglama ve raporlama

### 11.1 Anlaşılır test ve adım günlüğü (Step Logging)

Projede iki seviyeli dinamik loglama mekanizması mevcuttur:

1. **Test Seviyesi (ExecutionNarratorListener)**:
   TestNG olaylarını dinler ve yüksek seviyeli senaryo durumlarını üretir:
   ```text
   GITSEC_EVENT|TEST_START|Authentication Happy Path — API oturumu ile dashboard açılır|Senaryo çalıştırılıyor
   GITSEC_EVENT|PASS|Authentication Happy Path — API oturumu ile dashboard açılır|2841 ms
   ```

2. **Adım Seviyesi (SelenideStepListener & StepLogger)**:
   Selenide üzerindeki tüm UI işlemlerini (`open`, `click`, `setValue`, `shouldBe`) ve özel iş adımlarını Playwright benzeri detaylı adımlara dönüştürür:
   ```text
     [STEP] open(http://staging.dashboard.gitsec.io/login) (312 ms)
     GITSEC_STEP|STEP_PASS|open(http://staging.dashboard.gitsec.io/login)|312 ms
     [STEP] $(By.id: email).setValue(user@example.com) (45 ms)
     GITSEC_STEP|STEP_PASS|$(By.id: email).setValue(user@example.com)|45 ms
   ```

Arayüz bunları aşağıdaki simgelerle adım adım zaman çizelgesine dönüştürür:
- 🌐 **Sayfa Yönlendirmeleri (`open`)**
- ✏️ **Form Doldurma (`setValue / fill`)**
- 🔘 **Tıklamalar (`click`)**
- 🔍 **Doğrulamalar (`shouldBe / expect`)**
- 🔌 **API Çağrıları (`AuthApi`)**

Yeni test metotları eklendiğinde `ExecutionNarratorListener.TITLES` haritasına kullanıcı
tarafından anlaşılır bir başlık eklenmelidir.

### 11.2 Artifact konumları

| Çıktı | Konum |
|---|---|
| Allure sonuçları | `allure-results` |
| Surefire/TestNG raporları | `target/surefire-reports` |
| Selenide screenshot/HTML | `target/selenide-artifacts` |
| Derlenen sınıflar | `target/classes`, `target/test-classes` |

### 11.3 Artifact güvenliği

Test bitiminde en az şu pattern'ler taranmalıdır:

- `gs_token=eyJ`
- JSON içinde JWT biçimli `gs_token`
- `Authorization: Bearer eyJ...`
- `Authorization: Basic ...`

Secret bulunduğunda artifact paylaşılmamalı; önce log/attachment kaynağı düzeltilmelidir.

## 12. Best practice kuralları

### 12.1 Wait stratejisi

- `Thread.sleep` kullanılmaz.
- UI beklemeleri Selenide condition veya Selenium explicit wait ile yapılır.
- API/mail/asenkron business event beklemeleri Awaitility ile yapılır.
- Sabit süre yerine görünür kullanıcı/iş durumu beklenir.

### 12.2 Locator stratejisi

Tercih sırası:

1. Stabil `id`
2. Stabil `name`
3. `data-testid` veya stabil data attribute
4. Kısa ve anlamlı CSS
5. Mecbur kalınırsa scoped XPath

Kaçınılacaklar:

- Absolute XPath.
- `nth-child` tabanlı kırılgan locator.
- Generated/dinamik class zinciri.
- Sayfa değişiminden sonra eski element referansı tutmak.

### 12.3 Assertion stratejisi

- Implementation detail yerine kullanıcı/iş sonucu doğrulanır.
- HTTP 200 tek başına UI başarı sonucu değildir.
- Statik bir label, toast/başarı mesajı yerine kabul edilmez.
- Her anlamlı action sonrasında uygun validation bulunmalıdır.
- Bir test birbirinden bağımsız birden fazla iş amacını doğrulamamalıdır.

### 12.4 Test izolasyonu

- Testler method order'a bağlı değildir.
- `priority` ile bağımlı test zinciri kurulmaz.
- Testler tek başına çalıştırılabilir olmalıdır.
- Shared mutable state kullanılmaz.
- Session cache yalnızca doğrulanmış kullanıcı/expiry koşulunda reuse edilir.
- Test verisi benzersizleştirilmeden paralel mutation testleri açılmaz.

### 12.5 API ile setup

UI login testin konusu değilse setup API ile yapılır. Bu yaklaşım:

- CAPTCHA bağımlılığını azaltır.
- Test süresini kısaltır.
- UI testini gerçek amacına odaklar.
- Flakiness'i düşürür.

Ancak login ekranının kendisi test ediliyorsa gerçek UI akışı veya kontrollü network mock
kullanılmalıdır.

## 13. Bilinen kusurlar ve riskler

### 13.1 Mevcut staging kusurları

- Mock HTTP 500 sonrası login error alert güvenilir görünmüyor.
- HTTP 429 sonrası beklenen rate-limit mesajı görünmüyor.
- Browser network failure sonrası beklenen hata uyarısı görünmüyor.
- Forgot-password POST 200 olmasına rağmen başarı bildirimi görünmüyor.
- Logout sonrası workspace içermeyen `/dashboard` yönlendirmesi staging'de 404 üretebilir.

Bu davranışlar testi gevşeterek gizlenmemeli; `known-defect` olarak takip edilmelidir.

### 13.2 Paralel çalışma riski

Şu anda TestNG suite'leri `parallel="none"` kullanır. Paralellik açılmadan önce:

- `ThreadLocal` driver doğrulanmalı.
- Her worker'a benzersiz test verisi sağlanmalı.
- Aynı kullanıcı/workspace üzerinde mutation çakışması engellenmeli.
- Mailbox ve ödeme doğrulamaları correlation id ile ayrılmalı.
- Cleanup işlemleri idempotent olmalı.

### 13.3 Üçüncü taraf ve destructive testler

Aşağıdaki işlemler normal smoke paketinde varsayılan çalışmamalıdır:

- Gerçek kullanıcı oluşturma.
- Mail doğrulama.
- OAuth hesap bağlama/ayırma.
- Repository/storage mutation.
- Backup/restore.
- Scheduler oluşturma/silme.
- Lisans veya ödeme işlemi.

Bu testler dedicated group, explicit environment flag ve güvenli cleanup gerektirir.

## 14. Playwright'tan Selenium'a dönüşüm kuralları

| Playwright | Selenium projesi |
|---|---|
| `storageState` | `SessionManager` + `BrowserSessionInjector` |
| `page.route` | `NetworkStub` / CDP Fetch |
| `expect.poll` / `toPass` | Awaitility |
| `page.request` | REST Assured |
| Playwright tags | TestNG groups |
| Fixture lifecycle | `UiTestLifecycle` + TestNG annotations |
| Page Object | Selenide tabanlı Page Object |
| Trace/screenshot | Allure + Selenide artifacts |
| `addInitScript` | CDP `Page.addScriptToEvaluateOnNewDocument` |
| Popup `Page` | Selenium window handle abstraction (yapılacak) |

Playwright'taki `waitForTimeout` veya geniş/yanlış pozitif assertion'lar birebir taşınmaz;
koşul tabanlı wait ve gerçek kullanıcı sonucu ile yeniden tasarlanır.

## 15. Bir senaryonun tamamlanmış sayılması için kabul kriterleri

Bir Playwright senaryosu Selenium'a taşındı kabul edilmeden önce:

- Java 21 release target ile compile olmalı.
- Tek başına çalışmalı.
- İlgili TestNG suite içinde çalışmalı.
- `Thread.sleep` içermemeli.
- Test sırasına veya önceki test verisine bağlı olmamalı.
- Secret loglamamalı.
- Kullanıcı/iş sonucunu güçlü assertion ile doğrulamalı.
- Real external veya mocked sınıflandırması açık olmalı.
- Oluşturduğu dış veriyi güvenli biçimde temizlemeli.
- Kritik ise art arda beş başarılı koşu hedeflenmeli.
- Dashboard kataloğu ve listener açıklaması güncellenmeli.
- Bu rehberdeki kapsam/yol haritası güncellenmeli.

## 16. Mevcut doğrulama durumu

Son tam Authentication UI çalıştırmasında:

```text
Tests run: 14
Failures: 0
Errors: 0
Skipped: 5
Passed: 9
```

Skip edilen testler hata olarak gizlenmemiştir; manuel CAPTCHA veya doğrulanmış
known-defect gate'leridir. Registration validation ayrıca 4/4 başarılı çalışmıştır.
Artifact secret taraması `SECRET_SCAN_CLEAN` sonucu vermiştir.

Dashboard ve structured TestNG listener değişikliklerinden sonra foundation regression
testi başarılı çalışmış ve `GITSEC_EVENT` logları doğrulanmıştır.

## 16.1 Migration doğruluk denetimi — 19 Temmuz 2026

> Önemli: Bir Java test sınıfının bulunması, Playwright senaryosunun taşındığı anlamına
> gelmez. `[x]` yalnızca aynı kullanıcı aksiyonları, iş sonucu assertion'ları, hata
> dalları ve cleanup davranışı Selenium ile çalıştırılıp kanıtlandığında kullanılabilir.

Son karşılaştırmada kaynak projede 39 spec içinde 146 Playwright testi, Selenium
projesinde ise 32 sınıf içinde 39 `@Test` bulundu. Test sayılarının eşit olması zorunlu
değildir; ancak repository, scheduler, storage, restore, workspace, audit ve billing
sınıflarının çoğu şu anda yalnızca oturum açma + dashboard/`main` görünürlük smoke
kontrolü yapmaktadır. Bu sınıflar migration iskeletidir; ilgili Playwright akışlarıyla
davranış eşdeğerliği henüz doğrulanmamıştır.

Ayrıntılı kanıt, örnek farklar ve öncelik sırası için `MIGRATION_AUDIT.md` dosyasına
bakın.

## 17. Yol haritası

### Aşama 1 — Authentication'ı dış servislerle tamamlamak

- [x] Şifre sıfırlama e-posta talebinin gönderildiğini doğrulama (`ForgotPasswordUiTest`).
- [x] Mail.tm servisi ile dinamik benzersiz kullanıcı hesabı oluşturma (`TempEmailService`).
- [x] Dinamik e-posta ile kayıt formu doldurma ve gönderme (`RegistrationHappyPathTest`).
- [x] Oluşturulan geçici e-posta hesabı için otomatik silme (auto-cleanup) stratejisi.
- [x] Gelen kutusundan aktivasyon mailini dinleme/yakalama (`TempEmailService.waitForActivationLink`).
- [x] Aktivasyon bağlantısını tarayıcıda açıp hesabı onaylama.
- [x] Yeni oluşturulan dinamik kullanıcı bilgileriyle giriş yapma (`RegistrationActivationAndLoginUiTest`).
- [x] Gmail/IMAP üzerinden şifre sıfırlama maili dinleme/polling (`ImapEmailService`).

### Aşama 2 — Global UI ve workspace (migration parity bekliyor)

- [ ] Global layout ve navigasyon davranış eşdeğerliği (`DashboardLayoutUiTest`).
- [ ] Dashboard UI aksiyonları ve sonuç assertion'ları.
- [ ] Workspace switcher ve aktif çalışma alanı davranış eşdeğerliği (`WorkspaceSwitcherUiTest`).
- [ ] Workspace settings ve alan tercihleri (`WorkspaceSettingsUiTest`).
- [ ] Yetki/rol erişim kontrolleri (`WorkspaceRoleUiTest`).
- [ ] Responsive ekran davranışları: Tablet & Mobil (`ResponsiveLayoutUiTest`).

### Aşama 3 — Repository ve provider (migration iskeleti mevcut)

- [ ] Repository navigasyon, liste, arama, görünüm, filtre ve satır aksiyonları (`RepositoryListUiTest`).
- [ ] Repository include/exclude tarama filtre kuralları (`RepositoryFilterUiTest`).
- [ ] GitHub provider OAuth ve bağlantı sonucu (`GitHubProviderUiTest`).
- [ ] Bitbucket provider OAuth ve bağlantı sonucu (`BitbucketProviderUiTest`).
- [x] OAuth popup ve sekme yönlendirme katmanı (`OAuthWindowHandler`).
- [x] TOTP / 2FA zamana dayalı OTP doğrulama servisi (`OtpService`).

### Aşama 4 — Storage, backup ve scheduler (migration iskeleti mevcut)

- [ ] Storage provider yapılandırma, validation, API failure ve edge-case eşdeğerliği (`StorageUiTest`).
- [ ] Sistem yedekleme aksiyonu, sonucu ve yetkileri.
- [ ] Restore happy-path ve validation eşdeğerliği (`BackupRestoreUiTest`).
- [ ] Daily/Weekly/Monthly/Cron oluşturma ve sonuç doğrulaması (`SchedulerUiTest`).
- [ ] Oluşturulan scheduler/backup verileri için kanıtlanmış cleanup ve idempotency.

### Aşama 5 — Audit ve activity (migration iskeleti mevcut)

- [ ] Güvenlik ve sistem denetim izleri davranış doğrulaması (`AuditDiscoveryUiTest`).
- [ ] Kullanıcı ve sistem aktivite günlükleri kontrolleri (`ActivityLogsUiTest`).
- [ ] Tarih, kullanıcı, işlem tipi filtreleri ve pagination.
- [ ] Büyük veri seti polling mekanizması.
- [ ] Gerçek download olayı ve dosya içeriği doğrulaması (`ArtifactDownloadUiTest`).

### Aşama 6 — Billing, lisans ve ödeme (güvenli parity bekliyor)

- [ ] Lisans planı salt-okunur kontrolleri ve kontrollü mutation akışı (`SubscriptionBillingUiTest`).
- [ ] Billing cycle ve faturalama dönemi davranış doğrulaması.
- [ ] Ödeme sağlayıcı sandbox akışı ve sonuç doğrulaması (`PaymentProviderUiTest`).
- [x] SMS/OTP kontrollü manuel veya sandbox entegrasyon altyapısı.
- [ ] Yıkıcı işlem onay diyaloğu ve iptal/koruma sonucu (`DestructiveOperationUiTest`).

### Aşama 7 — Framework olgunlaştırma

- [x] Test data factory — Worker-safe thread-safe benzersiz veri üretimi (`TestDataFactory`).
- [x] Güvenli TestNG paralellik ve veri izolasyonu testi (`ParallelExecutionTest`).
- [x] Browser matrix — Selenide/WebDriver matrisi ve Grid opsiyonu (`BrowserMatrixTest`).
- [x] Console/network log attachment ve listener yapılandırması (`ExecutionNarratorListener`).
- [x] Allure raporunu Control Deck'ten tek tıkla başlatma (`launch-allure.sh` & Dashboard button).
- [x] Geçmiş run listesi ve canlı zaman çizelgesi (Timeline UI).
- [x] Flaky test gözlemleme, otomatik yeniden deneme (Retry Analyzer) ve root-cause politikası (`FlakyRetryAnalyzer` & `FrameworkMaturityTest`).
- [x] CI/CD pipeline hazırlığı ve Playwright–Selenium coverage matrisi.

## 18. CI/CD hedef durumu

Planlanan pipeline aşamaları:

1. Java 21 kurulumu.
2. Maven dependency cache.
3. Compile ve static kontroller.
4. Foundation suite.
5. API smoke.
6. Headless UI smoke.
7. Secret artifact scan.
8. Surefire ve Selenide artifact upload.
9. Allure result upload/generation.
10. Scheduled external/third-party suite.

Known-defect ve manual-interactive testleri pull request zorunlu gate'ine dahil
edilmemelidir. Kritik stable testler merge gate olmalıdır.

## 19. Yeni test ekleme kontrol listesi

1. Senaryonun Playwright kaynak dosyasını ve iş amacını belirle.
2. Happy path mi, edge case mi, destructive mı sınıflandır.
3. Uygun test class ve Page Object'i seç veya oluştur.
4. Stabil locator kullan.
5. Condition-based wait kullan.
6. User-visible sonucu assert et.
7. Gerekirse REST Assured ile setup yap.
8. Gerekirse `NetworkStub` ile kontrollü mock yap.
9. TestNG group'larını ekle.
10. `ExecutionNarratorListener` için anlaşılır Türkçe başlık ekle.
11. İlgili suite'i güncelle.
12. Control Deck whitelist ve feature kartını güncelle.
13. Tekil testi çalıştır.
14. Suite'i çalıştır.
15. Artifact secret taraması yap.
16. Bu dosyadaki kapsam ve yol haritasını güncelle.

## 20. Yapılmaması gerekenler

- Secret değerini debug amacıyla terminale yazdırmak.
- Token veya auth state'i dosyada saklamak.
- CAPTCHA'yı izinsiz veya production benzeri ortamda bypass etmek.
- `Thread.sleep` ile flaky testi susturmak.
- Retry sayısını artırarak gerçek hatayı gizlemek.
- Ürün kusurunu assertion'ı gevşeterek yeşile çevirmek.
- Statik metni başarı mesajı sanan geniş assertion kullanmak.
- Bir testin başka testten sonra çalışmasına güvenmek.
- Aynı shared kullanıcıyla paralel mutation testi çalıştırmak.
- Dashboard API'sinden serbest shell/Maven komutu kabul etmek.
- Gerçek kullanıcı, ödeme, repository veya storage mutation işlemini explicit flag ve
  cleanup olmadan smoke paketine eklemek.

## 21. Dokümantasyon bakım kuralı

Aşağıdaki değişikliklerde `PROJECT_GUIDE.md` güncellenmelidir:

- Yeni domain veya test sınıfı eklendiğinde.
- Environment anahtarı eklendiğinde/değiştiğinde.
- Yeni known defect tespit edildiğinde veya düzeltildiğinde.
- Dashboard target/kart yapısı değiştiğinde.
- Dependency veya sürüm değiştiğinde.
- Suite/CI kapsamı değiştiğinde.
- Yol haritasındaki bir madde tamamlandığında.
- Güvenlik veya cleanup politikası değiştiğinde.

Bu belge güncel tutulmadığında proje gerçek durumunu temsil etmez; bu nedenle kod
review sırasında dokümantasyon değişikliği de kontrol edilmelidir.
