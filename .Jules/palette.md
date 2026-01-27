## 2026-01-27 - Duplicate CSS Files
**Learning:** Found two `styles.css` files: `src/main/resources/css/styles.css` and `src/main/resources/com/pos/view/styles.css`. The app explicitly loads the latter in `App.java`.
**Action:** Always verify `App.java` or `Main.java` to confirm which resource path is active before editing styles to avoid modifying dead code.

## 2026-01-27 - Data File Isolation
**Learning:** Running `mvn test` touches real data files in `data/sales/`.
**Action:** Be extremely careful when running tests; always check `git status` and restore `data/` files before committing to prevent data loss or pollution.
