# حالة المشروع (Project State)

- **المرجع المعماري:** وثيقة المواصفات الفنية والمعمارية الموحدة — الإصدار `2.1` (13 ديسمبر 2026)
- **النموذج البصري المعتمد:** شاشات `HG-DEV` المرفقة (مُكيّفة للغتين العربية RTL افتراضيًا والإنجليزية LTR)
- **المرحلة الحالية:** المرحلة 0 — الهيكل والتحقق والمواصفات
- **الشريحة الحالية:** `0.5` (تفعيل `spring-boot-starter-liquibase` + Outbox/Inbox + ArchUnit Boundaries)

## حالة شرائح المرحلة 0
| الشريحة | الوصف | الحالة |
|---|---|---|
| `0.1` | تأسيس جذر المستودع، ملفات التوثيق والحوكمة، ADR-001 | مكتمل |
| `0.2` | تصليب إعدادات `frontend/` فوق Nx Monorepo المرفق | مكتمل |
| `0.3` | تأسيس `backend/` (Maven Parent + Java 21 + Enforcer لمنع Lombok + `platform-app` + 4 libs + 15 modules) | مكتمل |
| `0.4` | PostgreSQL 17 + Docker Compose + Liquibase Master + قيمة `Money` مع ISO 4217 وMapStruct | مكتمل |
| `0.5` | تفعيل `spring-boot-starter-liquibase` لـ Spring Boot 4.2 + Outbox/Inbox + ArchUnit Boundaries | قيد التحقق |
| `0.6` | بناء نواة `frontend/` (`shared/i18n` العربية RTL/الإنجليزية LTR + الثيم + Tailwind v4 Logical Properties) | التالي |
| `0.7` | بوابة مكتبة الواجهة (Gate 5) + هياكل `storefront` (SSR) و`admin` (CSR + `noindex`) | مخطط |
| `0.8` | springdoc OpenAPI artifact + `ng-openapi-gen` + CI drift check + XHR Upload Progress + `verify-all` | مخطط |

## بوابات التوافق السبع للمرحلة 0
| البوابة | الهدف | الحالة |
|---|---|---|
| Gate 1 — Backend/JDK | Java 21.0.10 + Spring Boot 4.2.0 + Security + Hibernate 7.4 + Actuator | **مغلق (ناجح)** |
| Gate 2 — Database | PostgreSQL 17.12 + `spring-boot-starter-liquibase` + 15 Schema | **قيد التحقق الآن في 0.5** |
| Gate 3 — Java Mapping | MapStruct + Java Records + `Money` ISO 4217 | **مغلق (ناجح)** |
| Gate 4 — Angular Toolchain | Node 24.20 + TypeScript 6.0.3 + Angular 22.3.x + Build/Vitest/SSR | التالي في `0.6` |
| Gate 5 — UI Library | التحقق من توافق مكتبة الواجهة خلف `shared/ui` | مخطط في `0.7` |
| Gate 6 — Media Upload | إثبات تتبع تقدم الرفع عبر XHR option في `HttpClient` | مخطط في `0.8` |
| Gate 7 — API Contract | توليد OpenAPI artifact + `ng-openapi-gen` وإثبات فشل CI عند الـ drift | مخطط في `0.8` |