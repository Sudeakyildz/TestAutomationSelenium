# GitSec Selenium Test Automation — Geliştirme Kuralları (Development Rules)

Bu proje `C:\Users\ridva\Desktop\TestAutomation` (Playwright) senaryolarını Java Selenium/Selenide mimarisine eksiksiz aktarmak için geliştirilmektedir. 

Projeyi geliştiren tüm kişilerin ve yapay zeka asistanlarının uyması gereken **7 Katı Kural**:

---

### 1. Sıfır İskelet (No Skeleton Tests) Kuralı ❌
* Yalnızca sayfa yüklenmesini veya `main` konteynerini kontrol eden yüzeysel testler yazmak **YASAKTIR**.
* Referans Playwright (`.spec.ts`) testindeki **tüm form doldurma, buton tıklama, pop-up aksiyonları ve `expect()` doğrulamaları** Java tarafına (`Selenide` / `AssertJ`) eksiksiz aktarılmalıdır.

### 2. Katı Katman Ayrımı (Page Object vs. Test Class) 🧱
* **Page Object Sınıfları** (`*Page.java`): Sadece DOM elemanlarını bulur ve kullanıcı aksiyonlarını (`click`, `setValue`) tanımlar.
* **Test Sınıfları** (`*Test.java`): İş kuralları doğrulamasını (`assertThat(...)`) ve `StepLogger` loglamasını yürütür.

### 3. Sabit Bekleme (`Thread.sleep`) Yasaktır ⏳
* Testlerde `Thread.sleep(...)` kesinlikle kullanılmaz.
* Eleman ve sayfa beklemeleri Selenide'in akıllı dinamik bekleme API'sine (`shouldBe(visible, Duration.ofSeconds(...))`) bırakılır.

### 4. Gizlilik ve `.env` Koruması 🔒
* `.env` dosyasındaki hiçbir parola, OTP, secret veya token konsol loglarına, Allure raporlarına veya GitHub commit'lerine yazılmaz.

### 5. Anında Derleme Doğrulaması (`mvnw.cmd test-compile`) 🛠️
* Yazılan her yeni metot veya sınıfın ardından terminalde `.\mvnw.cmd test-compile` koşturularak derleme başarısı (`BUILD SUCCESS`) kanıtlanmalıdır.

### 6. Küçük ve Sık Commit'ler (Micro Commits) 📦
* Her tamamlanan test için anlamlı commit'ler atılır (`git commit -m "feat(provider): implement github oauth popup flows"`).
* Kodlar doğrudan `main` yerine ilgili `feature/` branch'ine push edilmelidir.

### 7. Şeffaf ve Adım Adım Loglama (StepLogger & Allure) 📊
* Kod yazılırken `StepLogger.step("...")` ve `StepLogger.pass("...")` kullanılarak Allure raporlarının izlenebilirliği sağlanır.
