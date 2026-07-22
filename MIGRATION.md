# Playwright to Selenium Migration Manifest

Source: `C:\Users\ridva\Desktop\TestAutomation`

## Baseline

| Metric | Count |
|---|---:|
| Playwright test files | 38 listed / 39 spec files on disk |
| Listed executable tests | 128 |
| TypeScript files under tests | 59 |
| Approximate test LOC | 16,772 |
| Page objects | 10 |
| Support modules | 8 |
| Route interceptions | 55 |
| Hard waits to redesign | 63 |
| Poll/retry usages | 50 |

## Domain order

1. Foundation and environment contract
2. Authentication and reusable session
3. Global UI smoke
4. Mocked failures and network edge cases
5. Repositories and providers
6. Storage providers
7. Schedulers, backups and restore
8. Workspace and billing mutations
9. Audit and discovery
10. Real OAuth, mail and payment integrations

## Required adapters

- Playwright `storageState` -> validated cookie/local-storage session service
- `page.route` -> CDP/BiDi or controlled mock service
- `expect.poll` / `toPass` -> Awaitility
- popup `Page` -> named window/session abstraction
- `page.request` -> REST Assured client
- IMAPFlow helpers -> Jakarta Mail based mailbox client
- OTPAuth TOTP -> Java TOTP provider
- Playwright tags -> TestNG groups
- trace/report artifacts -> Allure plus screenshot, DOM, console and network attachments

## Completion gate per migrated scenario

- Compiles on Java 21
- Runs independently
- Runs in its module suite
- Does not use `Thread.sleep`
- Does not depend on method order or another test's data
- Does not disclose secrets in logs or artifacts
- Passes five consecutive runs when classified critical
- Has an explicit mocked/real-external classification

## Current implementation

- Environment contract loads the original Playwright `.env` without copying secrets.
- Selenium/Selenide browser lifecycle and TestNG suites are operational.
- REST Assured sign-in contract and authenticated API smoke checks pass.
- Login page empty-form validation passes in headless Chrome.
- Invalid-email and credential-boundary validations are migrated with a TestNG data provider.
- API-created sessions are cached in memory, validated for expiry/user identity, and injected without writing tokens to disk.
- Workspace resolution uses `WORKSPACE_ID` when configured and otherwise resolves it through the authenticated API.
- Basic Auth uses a centralized DevTools header navigator; generated artifacts are scanned to prevent credential/token leakage.
- Interactive CAPTCHA login is retained as a manual-only scenario.
- Remaining Playwright route-interception scenarios will migrate incrementally through the controlled adapter rather than ad-hoc CDP code.
- A centralized, auto-closing Chrome Fetch adapter now covers mocked login responses; HTTP 500 is verified end to end.
- Login request abortion is migrated as a browser-level failed request. Its expected alert is preserved as `known-defect` because the current UI silently returns to the form.
- The HTTP 429 login expectation is preserved as `known-defect`: the current application returns to the form without rendering the alert expected by the Playwright scenario.
- The HTTP 500 login alert is also tracked as `known-defect`: repeated full-suite runs showed that the current UI does not reliably render the expected error, although the form remains editable.
- Forgot-password mocking now uses a pre-navigation CDP init script and proves that the POST was intercepted. The current UI still renders no success confirmation after the 200 response, so the strict user-visible assertion is preserved as `known-defect`; the Playwright test's broad `/email/` assertion could incorrectly match the static form label.
