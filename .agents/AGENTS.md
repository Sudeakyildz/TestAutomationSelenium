# GitSec Selenium Test Automation — AI Agent & Developer Rules

> **ZORUNLU TALİMATLAR**: Bu dosyada tanımlanan kurallar bu repository'de çalışan tüm yapay zeka asistanları (Antigravity, Codex, Gemini, Claude vb.) ve geliştiriciler için **DEĞİŞTİRİLEMEZ KATI KURALLARDIR**.

---

## 1. Sıfır İskelet (No Skeleton Tests) Kuralı ❌
- Yalnızca `isDisplayed()` veya sayfa görünürlüğü kontrol eden yüzeysel/skelet testler yazmak **KESİNLİKLE YASAKTIR**.
- Kaynak Playwright (`C:\Users\ridva\Desktop\TestAutomation\tests\e2e\...`) testindeki **tüm form doldurma, buton tıklama, pop-up / modal aksiyonları ve `expect()` doğrulamaları** Java tarafına (`Selenide` / `AssertJ`) eksiksiz aktarılmalıdır.
- Assertion yapılmadan `StepLogger.pass()` veya başarı mesajı basılamaz.

## 2. Katı Katman Ayrımı (Page Object vs. Test Class) 🧱
- **Page Object / Component Sınıfları** (`*Page.java`, `*Component.java`): Sadece DOM elemanı bulma (`$`, `$$`) ve kullanıcı aksiyonlarını (`click`, `setValue`, `selectOption`) içerir. İçlerinde iş sonucu assertion'ı bulunmaz.
- **Test Sınıfları** (`*Test.java`): İş kuralları doğrulamasını (`assertThat(...)`), TestNG annotation'larını ve `StepLogger.step(...)` loglamalarını barındırır.

## 3. Sabit Bekleme (`Thread.sleep`) Yasaktır ⏳
- Testlerde ve helper sınıflarında kesinlikle `Thread.sleep(...)` kullanılmayacaktır.
- Tüm eleman ve sayfa beklemeleri Selenide'in akıllı dinamik bekleme API'sine (`shouldBe(visible, Duration.ofSeconds(...))`) ve Awaitility'ye bırakılacaktır.

## 4. Gizlilik ve `.env` Koruması 🔒
- `.env` dosyasındaki hiçbir parola, OTP, secret, reset token veya cookie loglara, Allure raporlarına veya konsol çıktılarına yazdırılamaz.
- `.env` dosyası hiçbir koşulda git commit'ine eklenemez (`.gitignore` ile korunmalıdır).

## 5. Anında Derleme Doğrulaması 🛠️
- Yapılan her kod değişikliğinin ardından terminalde `.\mvnw.cmd test-compile` koşturularak `BUILD SUCCESS` alındığı kanıtlanmalıdır.
- Derlenmeyen kod commit edilemez veya kullanıcıya tamamlandı denilemez.

## 6. Küçük ve Sık Commit'ler (Micro Commits) 📦
- Her modül veya test tamamlandığında anlamlı commit mesajlarıyla kaydedilmelidir (Örn: `feat(provider): implement github oauth popup flows`).
- Kodlar doğrudan `main` yerine ilgili `feature/` branch'ine push edilmelidir.

## 7. Şeffaf ve Adım Adım Loglama (StepLogger & Allure) 📊
- Her kullanıcı adımında `StepLogger.step("...")` çağrılarak Allure raporlarının teknik olmayan kullanıcılar için bile açıkça izlenebilir olması sağlanmalıdır.
