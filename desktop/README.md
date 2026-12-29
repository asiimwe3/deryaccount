# DeryAccount for Windows

The desktop edition of DeryAccount: the same business, the same books, on a shop
computer instead of a phone. Kotlin + Compose Desktop, packaged as a Windows MSI,
fully offline — one SQLite file holds the whole business.

```
cd desktop
gradle run                     # launch it
gradle test                    # 11 money-flow tests against a real database
gradle packageMsi              # Windows installer (run on Windows)
gradle shots -PshotsDir=out    # render every screen to PNG, no window needed
```

## What is inside

| Area | What it does |
| --- | --- |
| Sell / POS | Barcode or search, favourites, wholesale prices, per-bill discount, MTN / Airtel / credit / bank, change, held bills, PDF receipts |
| Sales register | Every receipt, its lines and payment, PDF reprint, returns with goods back on the shelf |
| Stock | Products, deliveries, physical counts, write-offs, branch transfers, batches with expiry, serial numbers, low-stock alerts |
| Purchases | Supplier deliveries, purchase orders (receive into stock), returns to supplier |
| Customers & suppliers | Credit limits, balances, statements, aging (0-30 / 31-60 / 60+), receipts and payments |
| Expenses | Categorised expenses that post straight to the right ledger account |
| Books of account | Chart of accounts, journal, trial balance, income statement, balance sheet, VAT, manual journal |
| Reports | Daily and monthly sales charts, best sellers, profit by product and category, dead stock, stock valuation, branch comparison |
| Assets & staff | Fixed assets with monthly straight-line depreciation, employees, payroll with deductions, budgets against actual, bank reconciliation |
| Shift & cash | Open a shift with a float, cash in/out, Z-report, close with counted cash and a variance |
| Data | CSV export of any table, CSV import, backup and restore, sample shop |

The hotel front desk that older builds carried is gone from this edition. A
database from an older build keeps its room tables untouched; nothing is dropped.

## Signing in

First run creates an owner account: **owner / 1234**. Change the PIN (and add a
cashier with the CASHIER role, which hides the books, reports and settings) in
Settings → Users.

## Where the data lives

`Documents/DeryAccount/deryaccount.db` on Windows, `~/.deryaccount/deryaccount.db`
elsewhere. Data & backup copies it anywhere you like; Restore loads it back.

## Screenshots

![Dashboard](docs/screenshots/dashboard.png)
![Sell / POS](docs/screenshots/pos.png)

`docs/screenshots/` holds a render of every main screen, produced by the app
itself (`gradle shots`) with the sample shop loaded.

## Size

The installer is kept under 100 MB. The big saving is the icon set: the app draws
51 icons, so `libs/material-icons-min.jar` (446 KB) replaces the full
`material-icons-extended` jar (36 MB). `tools/icons.sh` rebuilds that subset from
the current sources.
