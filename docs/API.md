# REST API reference

Base URL: `http://localhost:8080/api`. All endpoints return and accept JSON, and every request only ever sees the
authenticated user's own data.

## Authentication

| Client | How to authenticate | CSRF |
|---|---|---|
| Browser (the app's own JavaScript) | Session cookie from the login form | Send the token from `<meta name="_csrf">` in the `X-CSRF-TOKEN` header on POST/PUT/DELETE |
| Postman, curl, scripts | HTTP Basic: `-u email:password` | Not needed (no cookie is involved) |

Without credentials, `/api/**` answers `401` with a JSON body. It never redirects to the login page.

```bash
curl -u demo@expensetracker.dev:Demo@12345 http://localhost:8080/api/me
```

## Error format

```json
{
  "timestamp": "2026-12-23T14:51:02.004Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/expenses",
  "fieldErrors": { "amount": "Amount must be greater than zero", "title": "Title is required" }
}
```

| Status | When |
|---|---|
| 400 | Bean Validation failed, malformed JSON, or a wrong parameter type |
| 401 | Not authenticated |
| 403 | Missing CSRF token on a cookie-authenticated write |
| 404 | The record does not exist **or belongs to another user**. Both look the same, so ids of other users' records can't be probed. |
| 409 | Duplicate (e.g. category name already used) |
| 422 | Business rule broken (e.g. income category on an expense, deleting a category in use, date range too long) |
| 500 | Unexpected error (details are logged server-side only) |

## Expenses

| Method | Path | Description |
|---|---|---|
| GET | `/api/expenses` | Paginated search |
| GET | `/api/expenses/{id}` | One expense |
| POST | `/api/expenses` | Create → `201 Created` + `Location` header |
| PUT | `/api/expenses/{id}` | Replace |
| DELETE | `/api/expenses/{id}` | Delete → `204 No Content` |

**Search parameters** (all optional): `keyword` (title/description), `categoryId`, `paymentMethod`,
`from`, `to` (ISO dates), `page` (0-based), `size` (max 100), `sort=field,dir` where field is one of
`date`, `amount`, `title`, `category`, `paymentMethod`, `createdAt`. Unknown sort fields are ignored.

```bash
curl -u demo@expensetracker.dev:Demo@12345 \
  "http://localhost:8080/api/expenses?keyword=uber&paymentMethod=UPI&from=2026-12-01&to=2026-12-31&sort=amount,desc"
```

**Request body** (POST/PUT):

```json
{
  "title": "Weekly groceries",
  "amount": 1249.50,
  "categoryId": 3,
  "description": "BigBasket order",
  "expenseDate": "2026-12-20",
  "paymentMethod": "UPI"
}
```

`paymentMethod` is one of `CASH`, `UPI`, `DEBIT_CARD`, `CREDIT_CARD`, `NET_BANKING`, `BANK_TRANSFER`, `WALLET`, `OTHER`.
Validation: title required (≤100), amount 0.01 to 9,999,999,999.99, category must be one of *your* EXPENSE
categories, the date can't be in the future, description ≤500.

**Response:**

```json
{
  "id": 241, "title": "Weekly groceries", "amount": 1249.50,
  "categoryId": 3, "categoryName": "Food", "categoryColor": "#f97316", "categoryIcon": "basket",
  "description": "BigBasket order", "expenseDate": "2026-12-20",
  "paymentMethod": "UPI", "paymentMethodLabel": "UPI",
  "createdAt": "2026-12-23T20:51:01.2", "updatedAt": "2026-12-23T20:51:01.2"
}
```

The list endpoint wraps results in: `{ "content": [...], "page": 0, "size": 10, "totalElements": 234, "totalPages": 24, "first": true, "last": false }`.

## Income

Same shape as expenses, at `/api/incomes`. Body fields: `source`, `amount`, `categoryId` (an INCOME category),
`description`, `incomeDate`. Search parameters: `keyword`, `categoryId`, `from`, `to`, plus paging and sorting
(`date`, `amount`, `source`, `category`, `createdAt`).

## Categories

| Method | Path | Description |
|---|---|---|
| GET | `/api/categories?type=EXPENSE\|INCOME` | List (type optional), each with `usageCount` |
| GET | `/api/categories/{id}` | One category |
| POST | `/api/categories` | `{"name":"Pets","type":"EXPENSE","color":"#22aa88","icon":"gift"}` |
| PUT | `/api/categories/{id}` | Rename / recolour (the type can't change) |
| DELETE | `/api/categories/{id}` | `422` if any record still uses it |

## Dashboard & reports

| Method | Path | Description |
|---|---|---|
| GET | `/api/me` | Current user's id, name and email |
| GET | `/api/dashboard/summary` | Totals, balance, this month, savings rate, change vs last month, top categories, recent transactions |
| GET | `/api/dashboard/charts` | This month's category distribution + 6-month income/expense trend |
| GET | `/api/reports?period=DAILY\|WEEKLY\|MONTHLY\|YEARLY&from=&to=` | Full report. Without dates, the defaults are the last 30 days / 12 weeks / 12 months / 5 years. |

Report response fields: `totalIncome`, `totalExpense`, `net`, `savingsRate`, `averageDailyExpense`,
`expenseCount`, `incomeCount`, `series` (one `{label,start,end,income,expense}` per day/week/month/year, empty
periods included as zero), `expenseByCategory` and `incomeByCategory` (`{name,color,total,percentage}`),
`topExpenses`.
