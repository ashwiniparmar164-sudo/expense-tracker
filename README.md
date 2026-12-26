# Expense Tracker

A full-stack personal finance application built with **Java 21, Spring Boot 3.5, Spring Security, Spring Data JPA
(Hibernate) and MySQL**, with a server-rendered **Thymeleaf + Bootstrap 5** UI and a documented **REST API**.

Users record expenses and income, organise them into their own categories, and see where their money goes on a
dashboard and in daily, weekly, monthly and yearly reports with Chart.js visualisations. Every figure is calculated
from the database, and each user can only ever see their own records.

![Dashboard](docs/screenshots/dashboard.png)

---

## Contents
1. [Features](#features)
2. [Technology stack](#technology-stack)
3. [Screenshots](#screenshots)
4. [Architecture](#architecture)
5. [Database schema](#database-schema)
6. [Installation](#installation)
7. [MySQL configuration](#mysql-configuration)
8. [Run the application](#run-the-application)
9. [Running the tests](#running-the-tests)
10. [API documentation](#api-documentation)
11. [Security design](#security-design)
12. [Future improvements](#future-improvements)

---

## Features

**Authentication & accounts**
- Registration with validation (email format, password strength, password confirmation via a custom `@PasswordMatches` constraint)
- Login and logout with Spring Security form login; passwords hashed with **BCrypt (cost 12)**
- Session protection: session-fixation defence, HTTP-only `SameSite=Lax` cookies, 30-minute timeout, max 3 concurrent sessions
- Each new account automatically receives the default categories

**Expenses**: add, edit, delete (with a confirmation dialog), view
- Fields: title, amount, category, description, date, payment method, created/updated timestamps
- Keyword search (title + description), filters by category, payment method and date range, all combinable
- Pagination (10/20/50 rows), sortable columns, and the total amount of the filtered results

**Income**: add, edit, delete, history with search, category and date-range filters, pagination and sorting

**Categories**
- Defaults. Expenses: Food, Transportation, Shopping, Entertainment, Education, Healthcare, Rent, Bills, Other. Income: Salary, Freelancing, Business, Investments, Other.
- Create, rename, recolour and change icons; duplicate names are rejected; a category still in use cannot be deleted

**Dashboard**
- Total income, total expenses, current balance
- This month's income, expenses, net and savings rate, plus the change in spending vs last month
- Highest-spending category and the runners-up
- Expense distribution doughnut chart and a 6-month income-vs-expense bar chart (Chart.js, fed by the REST API)
- Recent transactions (expenses and income merged)

**Reports & analytics**
- Daily, weekly (ISO weeks), monthly and yearly grouping over any date range
- Income vs expense chart with a net-savings line, period-by-period breakdown table
- Category-wise spending with percentages, income by source, largest expenses, average daily spend

**Quality-of-life**: success and error toast notifications, empty states, a responsive layout with a mobile drawer menu, custom 404/4xx/5xx pages, and a dev-only demo data seeder.

## Technology stack

| Layer | Technology |
|---|---|
| Language | Java 21 (compiled with `--release 21`; runs on JDK 21+) |
| Framework | Spring Boot 3.5.16 (Spring MVC, Spring Data JPA, Spring Security 6, Bean Validation) |
| Persistence | Hibernate 6.6, MySQL 8 (JDBC driver `mysql-connector-j`), HikariCP, **Flyway** migrations |
| Views | Thymeleaf 3.1 + Layout Dialect, Thymeleaf Spring Security extras |
| Frontend | HTML5, CSS3, vanilla JavaScript, Bootstrap 5.3, Bootstrap Icons, Chart.js 4 |
| Testing | JUnit 5, Mockito, AssertJ, Spring MockMvc, Spring Security Test, H2 (in-memory) |
| Build | Maven (via the included Maven Wrapper, so no Maven install is needed) |

## Screenshots

| Login | Expenses |
|---|---|
| ![Login](docs/screenshots/login.png) | ![Expenses](docs/screenshots/expenses.png) |

| Reports | Categories |
|---|---|
| ![Reports](docs/screenshots/reports.png) | ![Categories](docs/screenshots/categories.png) |

| Form validation | Mobile |
|---|---|
| ![Form](docs/screenshots/expense-form.png) | <img src="docs/screenshots/mobile-dashboard.png" width="260"> |

## Architecture

A classic layered Spring Boot architecture. Controllers stay thin, business rules live in services, and entities
never leave the service layer (controllers and the API work with DTOs).

```
Browser ──► Thymeleaf controllers (controller.web) ──┐
                                                     ├──► Services ──► Repositories ──► MySQL
JS / Postman ──► REST controllers (controller.api) ──┘   (business     (Spring Data JPA,
                                                          rules, DTO     JPQL, Criteria
        Spring Security filter chain in front of all      mapping,       Specifications)
        requests (auth, CSRF, headers, sessions)          ownership)
```

```
src/main/java/com/expensetracker
├── ExpenseTrackerApplication.java
├── config/            SecurityConfig, AppConfig (Clock), AppProperties, MoneyFormatter, DemoDataInitializer
├── controller/
│   ├── web/           Thymeleaf page controllers + ListParams (paging/sorting links) + GlobalModelAttributes
│   └── api/           REST controllers (expenses, incomes, categories, dashboard, reports)
├── dto/               Request/response records, filters, report & dashboard models
├── entity/            JPA entities: User, Category, Expense, Income (+ enums)
├── exception/         Custom exceptions, ApiExceptionHandler (JSON), WebExceptionHandler (error pages)
├── repository/        Spring Data repositories with aggregate JPQL queries
│   └── spec/          JPA Specifications for dynamic search + SpecificationAggregator (SUM)
├── security/          UserPrincipal, CustomUserDetailsService, JSON 401/403 entry point
├── service/           UserService, ExpenseService, IncomeService, CategoryService, DashboardService, ReportService
│   └── analytics/     PeriodBuckets (day/week/month/year grouping), FinanceMath (percentages, savings rate)
└── validation/        @PasswordMatches custom constraint

src/main/resources
├── application.yml, application-dev.yml, application-prod.yml
├── db/migration/V1__init_schema.sql      (Flyway)
├── templates/  layouts/, fragments/, auth/, expenses/, income/, categories/, reports/, error/, dashboard.html
└── static/     css/app.css, js/(app|charts|dashboard|reports|categories).js
```

**Design decisions worth discussing in an interview**
- **Data isolation is enforced in the query, not after it.** Every repository lookup includes the user id
  (`findByIdAndUserId`, specifications that always start with `user.id = :userId`). The user id comes from the
  authenticated principal, never from a request parameter. Another user's record returns **404**, the same as a missing one, so ids can't be probed.
- **Aggregation in SQL.** Totals, category breakdowns and daily sums use `SUM … GROUP BY` queries with JPQL
  constructor expressions (`select new CategoryTotal(...)`), so no rows are loaded into memory to be added up.
- **Calendar logic in plain Java.** The database only groups by date (portable between MySQL and H2);
  `PeriodBuckets` turns daily totals into weeks/months/years with zero-filled gaps, which makes it easy to unit test.
- **`BigDecimal` for money**, scale 2, never `double`.
- **Schema owned by Flyway**, with Hibernate set to `validate`: the app refuses to start if entities and tables drift apart.
- **Injectable `Clock`**, so date-dependent logic (this month, last 30 days) is deterministic in tests.
- **Whitelisted sorting** (`PageRequests.sanitize`): clients sort by public names; anything else is ignored, so a crafted `sort=user.password` does nothing.
- **N+1 avoided** with `@EntityGraph(attributePaths = "category")` on list queries.

## Database schema

```
users 1 ──< categories            users 1 ──< expenses >── 1 categories
                                  users 1 ──< incomes  >── 1 categories
```

| Table | Key columns | Constraints & indexes |
|---|---|---|
| `users` | `id` PK, `full_name`, `email`, `password` (BCrypt), `role`, `enabled`, `created_at` | `UNIQUE(email)` |
| `categories` | `id` PK, `name`, `type` (EXPENSE/INCOME), `color`, `icon`, `is_default`, `user_id` FK | `UNIQUE(user_id, type, name)`, `CHECK(type IN …)`, FK → users `ON DELETE CASCADE` |
| `expenses` | `id` PK, `title`, `amount DECIMAL(12,2)`, `description`, `expense_date`, `payment_method`, `category_id` FK, `user_id` FK, `created_at`, `updated_at` | `CHECK(amount > 0)`; FK → categories `ON DELETE RESTRICT`; indexes `(user_id, expense_date)`, `(user_id, category_id)`, `(user_id, payment_method)` |
| `incomes` | `id` PK, `source`, `amount DECIMAL(12,2)`, `description`, `income_date`, `category_id` FK, `user_id` FK, timestamps | `CHECK(amount > 0)`; indexes `(user_id, income_date)`, `(user_id, category_id)` |

Composite indexes lead with `user_id` because every query filters by the owner first. `ON DELETE RESTRICT` on
categories guarantees at the database level that a category in use cannot be deleted. The full DDL is in
[`V1__init_schema.sql`](src/main/resources/db/migration/V1__init_schema.sql).

## Installation

Prerequisites:
- **JDK 21 or newer** (`java -version`)
- **MySQL 8.0+**
- Git (optional, for cloning)

Maven is **not** required: the project ships with the Maven Wrapper (`mvnw` / `mvnw.cmd`), which downloads the right Maven version on first use.

```bash
git clone https://github.com/ashwiniparmar164-sudo/expense-tracker.git
cd expense-tracker
```

## MySQL configuration

1. Start MySQL and run the setup script as an admin user (first edit the password in the script):
   ```bash
   mysql -u root -p < docs/database-setup.sql
   ```
   This creates the `expense_tracker` database and a least-privilege `expense_user`.
2. **You don't create the tables.** Flyway runs `V1__init_schema.sql` automatically on the first start.

**Windows shortcut (no admin rights or MySQL service needed):** if MySQL Server 8 is installed but not configured, [`scripts/local-mysql.ps1`](scripts/local-mysql.ps1) runs a private instance on `127.0.0.1:3306`. The instance uses its own data folder in `%LOCALAPPDATA%\expense-tracker-mysql`:
```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\local-mysql.ps1 init    # one time: DB, user, random passwords, sets DB_PASSWORD
powershell -ExecutionPolicy Bypass -File .\scripts\local-mysql.ps1 start   # after each reboot
powershell -ExecutionPolicy Bypass -File .\scripts\local-mysql.ps1 stop
```
The generated passwords are saved in `%LOCALAPPDATA%\expense-tracker-mysql\credentials.txt`, never in the project.

All connection settings come from environment variables (see [`.env.example`](.env.example)):

| Variable | Default | Purpose |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/expense_tracker?serverTimezone=UTC&characterEncoding=UTF-8` | JDBC URL |
| `DB_USERNAME` | `expense_user` | DB user |
| `DB_PASSWORD` | *(none, required)* | DB password |
| `SPRING_PROFILES_ACTIVE` | `dev` | `dev` seeds demo data; `prod` enables secure cookies |
| `SERVER_PORT` | `8080` | HTTP port |
| `APP_CURRENCY` / `APP_LOCALE` | `INR` / `en-IN` | Currency display (e.g. `USD` / `en-US`) |

## Run the application

**Windows (PowerShell)**
```powershell
$env:DB_PASSWORD = "your-db-password"
.\mvnw.cmd spring-boot:run
```

**macOS / Linux**
```bash
export DB_PASSWORD='your-db-password'
./mvnw spring-boot:run
```

Then open **http://localhost:8080**.

With the default `dev` profile, a demo account with six months of sample data is created on first start:

> **Email:** `demo@expensetracker.dev` · **Password:** `Demo@12345`

Or register your own account at `/register`.

**Build and run a JAR (production style)**
```bash
./mvnw clean package
java -jar target/expense-tracker-1.0.0.jar --spring.profiles.active=prod
```

**In an IDE** (IntelliJ / VS Code): run `ExpenseTrackerApplication` and add `DB_PASSWORD` (and any other variables) to the run configuration's environment.

## Running the tests

```bash
./mvnw test          # Windows: .\mvnw.cmd test
```

The tests use an in-memory H2 database, so **MySQL is not needed** to run them. There are 87 tests:

| Test class | Type | Covers |
|---|---|---|
| `UserServiceTest` | Mockito unit | Registration, BCrypt hashing, email normalisation, duplicate emails |
| `ExpenseServiceTest` | Mockito unit | Create / update / delete, ownership checks, sort sanitising, date-range validation |
| `IncomeServiceTest` | Mockito unit | Income CRUD and cross-user protection |
| `CategoryServiceTest` | Mockito unit | Default categories, type checks, duplicates, in-use deletion rule |
| `DashboardServiceTest` | Mockito unit | Balance, savings rate, month-over-month change, top category, merged recent feed |
| `ReportServiceTest` | Mockito unit | Default ranges per period, totals, average daily spend, invalid ranges |
| `PeriodBucketsTest`, `FinanceMathTest`, `PageRequestsTest` | Pure unit | Week/month/year bucketing, leap years, percentages, sort whitelist |
| `RegistrationValidationTest` | Bean Validation | Password rules, `@PasswordMatches` |
| `RepositoryIsolationTest` | `@DataJpaTest` | Real JPQL/Criteria queries: per-user sums, grouping, filters, LIKE-wildcard escaping |
| `ApplicationIntegrationTest` | `@SpringBootTest` + MockMvc | Login/logout, CSRF, 401 JSON, HTTP Basic, form CRUD, API validation, **user data isolation**, rendering of every page |

## API documentation

See **[docs/API.md](docs/API.md)** for every endpoint with request and response examples. Quick taste:

```bash
curl -u demo@expensetracker.dev:Demo@12345 "http://localhost:8080/api/dashboard/summary"

curl -u demo@expensetracker.dev:Demo@12345 -H "Content-Type: application/json" \
     -d '{"title":"Coffee","amount":180,"categoryId":1,"expenseDate":"2026-12-20","paymentMethod":"UPI"}' \
     http://localhost:8080/api/expenses
```

| Resource | Endpoints |
|---|---|
| Expenses | `GET/POST /api/expenses`, `GET/PUT/DELETE /api/expenses/{id}` |
| Income | `GET/POST /api/incomes`, `GET/PUT/DELETE /api/incomes/{id}` |
| Categories | `GET/POST /api/categories`, `GET/PUT/DELETE /api/categories/{id}` |
| Analytics | `GET /api/dashboard/summary`, `GET /api/dashboard/charts`, `GET /api/reports`, `GET /api/me` |

## Security design

- **Passwords**: BCrypt (cost 12); the login page never reveals whether an email is registered.
- **CSRF**: enabled for every cookie-authenticated state change. Thymeleaf adds the token to forms automatically;
  JavaScript reads it from a meta tag. Requests authenticated with HTTP Basic carry no cookie, so CSRF doesn't apply
  to them. The API's 401 response sends no `WWW-Authenticate` header, so browsers never cache Basic credentials.
- **Authorisation**: every route except login, registration and static files requires authentication; ownership is enforced in every query.
- **Headers**: a strict Content-Security-Policy (no inline scripts anywhere in the app), `X-Frame-Options: DENY`,
  `nosniff`, `Referrer-Policy`; CDN assets are pinned with Subresource Integrity hashes.
- **Errors**: no stack traces or exception messages reach clients (`server.error.include-* = never`); details are logged.
- **Secrets**: no credentials in source control; everything sensitive comes from environment variables.
- **Injection**: all queries are parameterised (JPQL / Criteria API); LIKE wildcards in search terms are escaped; Thymeleaf escapes output by default.

## Future improvements

- Monthly budgets per category with alerts when approaching the limit
- Recurring transactions (rent, subscriptions) generated by a scheduler
- CSV / PDF export of reports, and CSV import of bank statements
- JWT or OAuth2 login (Google) for a separate SPA or mobile client
- Multi-currency support with exchange rates
- Login rate limiting / account lockout, email verification and password reset
- OpenAPI (springdoc) interactive docs, Docker Compose (app + MySQL), GitHub Actions CI, Testcontainers-based MySQL tests
- Dark mode

---

Built as a portfolio project to demonstrate production-style Spring Boot development.
