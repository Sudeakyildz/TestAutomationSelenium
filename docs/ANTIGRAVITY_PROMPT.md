# Antigravity’ye Verilecek Başlangıç Promptu

Aşağıdaki metni tek parça halinde Antigravity’ye ver:

```text
Bu GitSec Playwright → Java Selenium total migration çalışmasına kaldığı yerden devam et.

Selenium proje kökü:
C:\Users\ridva\Documents\Codex\2026-07-18\c-users-ridva-desktop-testautomation\work\TestAutomationSelenium

Kaynak/referans Playwright projesi (değiştirme):
C:\Users\ridva\Desktop\TestAutomation

Ortam dosyası (okunabilir fakat kopyalanamaz, commit/log edilemez):
C:\Users\ridva\Desktop\TestAutomation\.env

İlk işlem olarak docs/AGENT_HANDOFF.md dosyasını tamamen oku ve oradaki zorunlu okuma
sırasını uygula. Özellikle MASTER_MIGRATION_PLAN, WORK_LOG ve iki envanter CSV dosyasını
okumadan kod değiştirme. Statik prompttaki sayı veya ilerleme bilgisini doğru kabul etme;
dosyalardaki en güncel kanıtı esas al.

Hedef, Playwright’taki 132 gerçek test senaryosunun davranış, aksiyon, assertion, test
verisi ve cleanup bakımından eksiksiz Selenium karşılığını üretmektir. Test sınıfının
varlığı tamamlanma kanıtı değildir. missing/skeleton/implemented/verified/blocked
durumlarını titizlikle ayır; yalnız başarılı gerçek koşumdan sonra verified kullan.

Şu anki çalışma yönü Phase 2 Global UI/workspace’tir. Önce global-layout.spec.ts içindeki
4 ve dashboard-ui.spec.ts içindeki 5 senaryoyu; fixture ve helper’larıyla birlikte incele.
Mevcut Selenium testleriyle assertion düzeyinde kıyasla. GlobalLayoutComponent ve
DashboardWidgetsPage gibi Java/Selenide bileşenleriyle her kaynak davranışı ayrı,
izlenebilir TestNG metoduna uygula. Playwright’ın kod görünümünü kopyalama.

Her küçük adım sonunda:
1) en dar testi/derlemeyi çalıştır,
2) sonucu kanıtla,
3) coverage durumunu güncelle,
4) docs/migration/WORK_LOG.md dosyasına ne yaptığını, komutu, sonucu, engeli ve sonraki
   adımı ekle,
5) kullanıcıya kısa ara rapor ver.

Thread.sleep, absolute XPath, zorunlu kontrolü sessiz atlama, assertion öncesi başarı
logu ve secret loglama yasaktır. Mevcut kullanıcı değişikliklerini silme. Bir şey
çalıştırılamıyorsa başarılı varsayma; infrastructure-blocked olarak kanıtla.

Tarayıcı koşumundan önce scripts/browser-driver-doctor.ps1 çalıştır. CHROME_BINARY_PATH
ve CHROMEDRIVER_PATH aynı MAJOR.MINOR.BUILD sürümündeki sabit Chrome for Testing çiftini
göstermiyorsa UI testini verified yapma.

Önce okuduğun güncel durumu ve yapacağın ilk dar adımı raporla; sonra uygulamaya başla.
```

## Codex’e geri dönüş promptu

Antigravity çalışması bittikten sonra Codex’e şunu ver:

```text
Antigravity projede değişiklik yaptı. Önce docs/AGENT_HANDOFF.md,
docs/migration/WORK_LOG.md, güncel coverage/enventory dosyalarını ve çalışma ağacındaki
değişiklikleri incele. Antigravity’nin raporuna körü körüne güvenme; kaynak Playwright
spec’leriyle ve üretilen test/derleme kanıtlarıyla doğrula. Eksik veya yanlış durum
etiketlerini düzelt, yaptığın doğrulamayı WORK_LOG’a ekle ve master migration planındaki
sıradaki güvenli adımdan devam et. .env içeriğini gösterme veya kopyalama.
```
