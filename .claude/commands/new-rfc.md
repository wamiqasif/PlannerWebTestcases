New RFC for testing: $ARGUMENTS
Inputs are in docs/rfc/$ARGUMENTS/ (RFC doc, screenshots, notes.md).
Follow CLAUDE.md (locator rules, OTP, Basic Auth). Work in phases and STOP after each phase for my review.

PHASE 1 - Test design (no code)
- Read the RFC fully. List requirements as REQ-01, REQ-02...
- Write test cases in docs/rfc/$ARGUMENTS/test-cases.md:
  TC ID | REQ | Title | Preconditions | Steps | Expected | Priority | Type (positive/negative/edge/UI/mobile) | Automate? (yes/no + reason)
- Add a traceability table: every REQ must have at least 1 TC.
- List open questions / ambiguities in the RFC separately.

PHASE 2 - Live exploration (after my OK)
- Use Playwright MCP on the environment in notes.md.
- For every element needed by automatable TCs, build a locator map in docs/rfc/$ARGUMENTS/locators.md:
  Element | Locator | Strategy | Match count | Desktop ok | Mobile ok | Notes
- Record actual behaviour vs RFC. Any mismatch = possible bug, list it.

PHASE 3 - Automation (after my OK)
- Page object(s) in com.vro.rfc.pages using only verified locators.
- Tests in com.vro.rfc.tests.rfc, one @Test per TC with the TC ID in the name/description.
- Explicit waits only, no Thread.sleep. No hardcoded credentials.
- Create src/test/resources/<rfc-id>.xml suite. Compile.

PHASE 4 - Run and report
- Run the suite, fix only real script issues (not product bugs).
- Report: TC | Status | Failure reason | Script issue or product bug?
