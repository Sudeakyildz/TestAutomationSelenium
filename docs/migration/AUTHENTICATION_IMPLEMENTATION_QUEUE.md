# Authentication Uygulama ve Doğrulama Kuyruğu

Kaynak: `AUTHENTICATION_COVERAGE.csv`  
Kaynak senaryo sayısı: 21  
Başlangıç: 13 implemented, 5 missing, 3 blocked, 0 verified

## Paket A — Deterministik mevcut testleri doğrula

Önce dış servise ve CAPTCHA'ya ihtiyaç duymayan testler çalıştırılacak:

1. `RegisterValidationUiTest` — 4 kaynak validation senaryosu.
2. `ForgotPasswordUiTest` — mocked POST ve UI başarı davranışı.
3. Login form validation DataProvider — boş, geçersiz e-posta ve sınır değerler.

Her testte kaynak Playwright assertion'ı ile Java assertion'ı karşılaştırılacak. Sadece
exit code `0` yeterli olmayacak; log ve Allure sonucu incelenecek.

## Paket B — Eksik deterministik mocked senaryoları uygula

1. `PW-022`: Login form submit + mocked başarı cevabı + istemci session oluşumu.
2. `PW-031`: Registration API 429 cevabı ve UI hata mesajı/formun açılması.
3. `PW-032`: Registration API 500 cevabı ve UI hata mesajı/formun açılması.

Gerekli geliştirmeler:

- `RegisterPage` hata sonucu koşulları.
- `NetworkStub` için registration endpoint eşleşmeleri.
- Mock login sonrası cookie/localStorage yerine kullanıcı tarafından görülen korumalı
  sayfa sonucunu doğrulayan assertion.
- Başarı/hata loglarının assertion sonrasında yazılması.

## Paket C — External ve lifecycle akışları

1. API login smoke.
2. Logout sonrası redirect ve korumalı rota engeli.
3. Dinamik Mail.tm registration → activation → login → workspace.
4. `PW-013`: Gerçek forgot-password backend talebi ve Gmail/IMAP mail teslimatı.
5. `PW-026`: Zaten kayıtlı kullanıcı registration hatası.

Bu pakette mevcut `.env` değerleri yeniden yazılmadan kullanılacak. Oluşturulan geçici
mail/test verisi cleanup ile kaldırılacak.

## Paket D — Manuel ve blocked davranışlar

1. CAPTCHA login, yalnızca headed `RUN_MANUAL_INTERACTIVE=true` ile.
2. Login network failure.
3. Login HTTP 500.
4. Login HTTP 429.

Son üç senaryo mevcut kodda known-defect gate arkasındadır. Güncel uygulamada hata UI'ı
görünmüyorsa test “başarılı” yapılmayacak; ekran görüntüsü, response ve konsol kanıtıyla
`blocked` kalacaktır.

## Authentication kapanış kriteri

- 21 satırın tamamında Java karşılığı veya kanıtlı blocker.
- `missing=0`, `skeleton=0`.
- Deterministik ve external otomatik testlerin tamamı `verified`.
- Manuel CAPTCHA açıkça ayrılmış.
- Dashboard Happy/Edge/Tümü seçimleri doğru TestNG hedeflerini çalıştırıyor.
- Secret scan temiz ve test verisi cleanup kanıtlı.

