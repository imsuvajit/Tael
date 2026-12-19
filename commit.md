fix: security hardening, bug fixes, and performance optimizations

Security & Sync:
- Prevent Android Keystore errors from silently wiping saved sync credentials
- Add FLAG_SECURE when App Lock or Privacy Mode is enabled
- Replace open-ended external picker relock bypass with 2-minute grace window
- Sanitize remote media filenames against path traversal and write atomically
- Enforce E2E plaintext-downgrade protection and fix empty-payload decryption
- Make WebDAV MKCOL caching thread-safe and cap WorkManager retry loops

Bugs & UI:
- Fix duplicate active budgets when reassigning a budget's category
- Preserve pending import format and dialog inputs across screen rotations
- Fix CSV formula injection, Long overflow, and false-positive title matching
- Respect Privacy Mode in LoanRepaymentDialog and pass currentDate to overdue checks
- Remove -₹0.00 glitches and show full All-Time range in ChartsTab

Performance & Formatting:
- Decouple display/form prefs from Room hydration in MoneyViewModel
- Move frequent category/tag sorting off the main thread
- Replace full-table scans with targeted SQL queries in MoneyDao
- Add shared Indian number grouping (₹1,00,000.00) across app and widget
