# Kotlin Expense API

Personal finance REST API and installable PWA workspace for managing accounts, categories, transactions, and monthly spending goals.

## Language

**User**:
An authenticated individual who owns isolated accounts, categories, transactions, and monthly goals.
_Avoid_: Customer, member, profile

**Refresh Session**:
A revocable server-side credential allowing a user to rotate and renew short-lived access tokens without re-entering their password.
_Avoid_: Cookie, login state

**Account**:
A named financial container (`CHECKING`, `SAVINGS`, `CREDIT_CARD`, or `CASH`) denominated in a single currency (`BRL`, `EUR`, `GBP`, or `USD`) with an opening balance.
_Avoid_: Wallet, ledger, bank

**Category**:
A user-owned classification label (seeded with defaults on registration) used to group transactions and attach monthly spending limits.
_Avoid_: Tag, bucket, type

**Transaction**:
A strictly positive `INCOME` or `EXPENSE` financial movement recorded on a calendar date against one account and one category.
_Avoid_: Entry, payment, record

**Monthly Goal**:
A spending cap (`limitAmount`) configured for one category in a specific calendar month (`YYYY-MM`).
_Avoid_: Budget, target, quota

**Financial Summary**:
An aggregated period view reporting total income, total expenses, net cash flow, account balances, and per-category goal progress (`spent`, `limit`, `remaining`, `percentUsed`, `exceeded`).
_Avoid_: Statement, dashboard, report

**Problem Detail**:
A standardized RFC 7807 error payload conveying HTTP status, machine-readable type, human-readable detail, and optional field validation errors.
_Avoid_: Exception, error string
