# MFI Anniversary Landing Pages: PRD traceability

PRD: "MFI Anniversary Landing Pages (LP1, LP2, LP3)", 6 Oct 2026. Default target is now QA: https://shopqa.valueresearch.in (override with -Dmfi.base.url). Live checks on shopqa and shopdev8, 2026-12-08, via Playwright MCP.

Legend: PASS = executable test (TC-MFI-001..031). DEV-GAP = live build differs from PRD (disabled test TC-MFI-103..119, enable once dev matches). N/A = not automatable via web UI.

| PRD | Requirement | Coverage |
|---|---|---|
| s1 | Masthead, Subscribe, footer (VRIPL, legal links, refund dialog) | PASS 002, 013, 014, 030 |
| s1 | Tagline "Since 1990" exactly twice | DEV-GAP 111 (live: once, "Since 1992") |
| s1 | Archive pause control / reduced motion | DEV-GAP 112 |
| s1 | FAQ accordion; per-variant FAQ sets | PASS 010-012 (accordion); DEV-GAP 113 |
| s2 | Digital/Print tabs, 3y first, default Digital 3y, Print -> 1y, term switch | PASS 004, 005 |
| s2 | Price table (80/60/135/115) | PASS 103, 004, 005, 016, 017 on QA (shopdev8 showed 55/160/130, i.e. different) |
| s2 | No strikethrough/discount; "from Rs 60" line; equal weight | DEV-GAP 105-107 |
| s3 | Gift states A/B, LP2 copy | DEV-GAP 108, 109; 122 needs clock control |
| s4 | Right SIP picker | DEV-GAP 110 (live: static list of nine, PASS 008) |
| s5 | ?seg= lp1/lp2/lp3, unknown falls to LP1, noindex on LP2/LP3 | PASS 018-021 |
| s5 | Login-state resolution, active subscriber message | N/A 120 (needs seeded accounts) |
| s6 | Drawer title/subhead, fields, Digital vs Print fields | PASS 016, 017, 022 |
| s6 | PIN lookup, unknown PIN fields | DEV-GAP 126 (works on shopdev8; on shopqa no lookup fires for an anonymous user). Inline address errors PASS 026 |
| s6 | Auto renewal / WhatsApp ticked, order summary, SSL, terms links | PASS 022, 023 |
| s6 | Inline errors, drawer stays open | PASS 024, 025 |
| s6 | Pay disabled until valid; name 2-80; +91 prefix; PRD error copy | DEV-GAP 114-117 |
| s6 | OTP login, payment success/failure | N/A 121, 125 (real transaction) |
| s6 | Drawer renders on mobile | PASS 029 |
| s7 | App / IAP | N/A 123 |
| s8 | SEO meta/canonical, noindex | PASS 015, 018-021 |
| s8 | Copy rules (em dash, "find your fund") | PASS 031 |
| s8 | Alt text, focus trap, aria-modal | DEV-GAP 118, 119 |
| s8 | Performance, browsers/devices | N/A |
| s10, s11 | Analytics events, Grafana | N/A 124 |

No "Ask dev to add data-testid" items: all new locators use ids (mfi-checkout-*), role/aria attributes or visible text. Auto-renew/WhatsApp toggles are `button[role=checkbox]` matched by text (no id).

Note: on QA the auto-renew line renews at Rs 1,500 (Digital 3y) / Rs 3,800 (Print+Digital 3y), not the same amount as the PRD example: TC-MFI-127, confirm with product. Gaps 105-125 were observed on shopdev8; re-check them on QA (111-119 etc.) before raising bugs.

## Added 2026-12-08 (QA sandbox, signed-in checkout, extra UI checks)

- TC-MFI-032 prices same on LP1/2/3, 033 closing CTA repeats plan, 034 Indian digit grouping, 035 skip link via keyboard, 036 FAQ keyboard, 037 preference toggles.
- TC-MFI-038 new user buys Digital 3y in the QA sandbox (Razorpay test mode, click the QR) and gets the confirmation page.
- MfiLoggedInTest (own isolated, signed-in browser): TC-MFI-040 prefilled email/mobile/name, 041 saved addresses (open on desktop, selectable). TC-042 (signed-in purchase) is disabled: Razorpay shows a different screen for known contacts and the QR click does not simulate success there.
- Confirmed QA gaps (disabled tests with evidence): LP2/LP3 still show "first subscription" (109); the 24 archive covers have alt="" (118); signed-in Email/Mobile/Name are disabled rather than editable and there is no "Add a new address" (128); confirmation says "Order placed successfully!" with no gifts (129).
- Sandbox purchases create real QA accounts/orders (plus-addressed emails `+mfi<epoch>`), run after run.
