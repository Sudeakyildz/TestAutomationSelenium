# Global Authentication Politikası

Bu proje, kaynak Playwright projesindeki `setup` bağımlılığı ve `testIgnore` ayrımını
TestNG `AuthenticationBootstrapListener` ile uygular.

- Audit, billing, provider, repository, scheduler, storage ve workspace paketleri ile
  oturum gerektiren authentication/system sınıfları seçilirse oturum koşumdan önce hazırlanır.
- Login, kayıt, şifre sıfırlama, API, environment ve diğer oturumsuz testlerden oluşan
  koşumlarda global hazırlık otomatik olarak atlanır.
- Arayüzdeki **Global authentication gerektiğinde hazırla** seçeneği kapatılırsa dashboard
  `SKIP_GLOBAL_SETUP=true` gönderir ve merkezi hazırlık açıkça atlanır.
- Bu tercih gizli bilgi yazdırmaz veya kopyalamaz. Ortam değerleri mevcut `.env` dosyasından
  `TestEnvironment` üzerinden okunur.
- Mevcut test sınıflarının `SessionManager.getOrCreate()` çağrıları korunmuştur. Listener
  yalnızca güvenli ön hazırlık yapar; sonraki çağrılar aynı geçerli session önbelleğini kullanır.

Log kararları `SETUP_START`, `SETUP_PASS` ve `SETUP_SKIP` olaylarıyla Türkçe görünür.

