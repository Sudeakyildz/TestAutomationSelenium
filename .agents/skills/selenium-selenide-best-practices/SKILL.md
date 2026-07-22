---
name: selenium-selenide-best-practices
description: Best practices for Java 21, Selenium 4, Selenide, TestNG, REST Assured, and Allure test automation frameworks. Use when creating or modifying Java Selenium/Selenide page objects, test classes, locators, API bootstrapping, and parallel execution.
---

# Java Selenium & Selenide Best Practices Guide

This skill provides mandatory architectural patterns and performance optimizations for enterprise-grade Java 21, Selenide, Selenium 4, and TestNG test automation repositories.

## 1. Selenide Locator & Element Handling Rules

### 1.1 Use Smart Dynamic Waits (Never Use `Thread.sleep`)
- **ALWAYS** rely on Selenide's built-in explicit conditions:
  ```java
  // CORRECT
  $("#submit-btn").shouldBe(visible, Duration.ofSeconds(15)).click();
  $(".loading-spinner").should(disappear, Duration.ofSeconds(20));
  ```
- **NEVER** use `Thread.sleep()` or raw `WebDriverWait` loops that block threads arbitrarily.

### 1.2 Locator Strategy Priority
Use locators in order of resilience:
1. `data-testid` or unique IDs: `$("[data-testid='login-button']")`
2. Semantic Selenide matchers: `$(byText("Kaydet"))`, `$(byTagAndText("button", "Submit"))`
3. Relative CSS selectors: `aside nav a[href*='/repositories']`
4. Relative XPath (only if CSS is inadequate): `$(byXpath("//button[contains(text(),'Dis-connect')]"))`
5. ❌ **NEVER** use rigid absolute XPaths like `/html/body/div[2]/div[1]/button[3]`.

### 1.3 Collections & Lazy Filtering
- Use `$$()` for element collections and filter with Selenide conditions:
  ```java
  ElementsCollection activeRows = $$("table tbody tr").filterBy(text("Active"));
  activeRows.first().find("button.action-btn").click();
  ```

---

## 2. Page Object & Component Object Design

### 2.1 Fluent Page Methods
- Methods that transition to a new page or remain on the same page should return page object instances for method chaining:
  ```java
  public RepositoriesPage searchRepository(String query) {
      $("[placeholder*='Search']").shouldBe(editable).setValue(query);
      return this;
  }
  ```

### 2.2 Component Object Extraction
- Extract recurring UI elements (Navigation bar, Sidebar, Modals, Toast notifications) into dedicated Component classes rather than duplicating them in Page Objects:
  ```java
  // WorkspaceSwitcherComponent.java
  public final class WorkspaceSwitcherComponent {
      public void switchWorkspace(String workspaceId) { ... }
  }
  ```

### 2.3 No Assertions in Page Objects
- Page Objects perform **actions** and return **states**.
- Assertions (`assertThat(...)`) belong **exclusively** in `@Test` methods inside `*Test.java` classes.

---

## 3. Hybrid Testing (API Seeding & Fast Authentication)

### 3.1 REST Assured Session Injection
- Avoid logging in via UI for every single test.
- Use REST Assured to authenticate via API, retrieve JWT tokens/cookies, and inject them into the Selenide WebDriver session via `BrowserSessionInjector`:
  ```java
  AuthenticatedSession session = new SessionManager(environment).getOrCreate();
  new BrowserSessionInjector(environment).apply(session);
  open("/" + session.workspaceId() + "/repositories");
  ```

### 3.2 Instant Test Teardown
- Clean up test artifacts (created repos, schedulers, test users) via API in `@AfterMethod` or `finally` blocks to ensure test repeatability.

---

## 4. TestNG & AssertJ Best Practices

### 4.1 Soft Assertions for Multi-Field Validations
- When verifying multiple fields or UI components on a page without stopping on the first failure, use AssertJ `SoftAssertions`:
  ```java
  SoftAssertions soft = new SoftAssertions();
  soft.assertThat(page.getTitle()).isEqualTo("Repositories");
  soft.assertThat(page.getRepoCount()).isGreaterThan(0);
  soft.assertAll();
  ```

### 4.2 TestNG Groups & Metadata
- Group tests logically (`smoke`, `regression`, `external`, `provider`, `ui`, `api`) to allow targeted runs:
  ```java
  @Test(groups = {"smoke", "ui", "provider", "github"}, description = "PW-107: GitHub Provider Connection Verification")
  ```

---

## 5. Allure Reporting & Logging Standard

### 5.1 Clear Step Documentation
- Every user action or logical check must be logged using `StepLogger.step(...)`:
  ```java
  StepLogger.step("GitHub sağlayıcı ekleme sayfasına gidiliyor");
  repositoriesPage.navigateToAddProvider(workspaceId);
  StepLogger.step("GitHub OAuth bağlantı butonu doğrulanıyor");
  assertThat(repositoriesPage.isGithubConnectButtonVisible()).isTrue();
  StepLogger.pass("GitHub entegrasyonu başarıyla doğrulandı");
  ```

### 5.2 Failure Artifacts
- Ensure automatic screenshot and HTML source code attachment on failure via Selenide/Allure listeners.

---

## 6. Execution Protocol Checklist Before Merge
1. Offline compilation check: `.\mvnw.cmd test-compile`
2. No secret credentials, OTPs, or reset tokens outputted to logs.
3. Clean execution under target profile without thread memory leaks.
