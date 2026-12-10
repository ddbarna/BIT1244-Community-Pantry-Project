# Change Log (Version 1 to Version 2)

## `assignment-v1` (Retained Baseline - Unchanged)
- Preserved original Version 1 source (`Item.java`, `Request.java`, `Main.java`) with in-memory `HashMap`, `ArrayDeque` (FIFO), and `ArrayList` history.

## `project-v2` (Extended Final System)
- **FIX-01 (Modular Structure):** Extracted registration, ordering, batch processing, CSV persistence, and reporting out of `Main.java` static methods into `PantrySystem.java`, `RequestSorter.java`, and `SnapshotManager.java`.
- **FIX-02 (Priority Support & Sorting):** Extended `Request.java` with `priority` (`1 HIGH`, `2 NORMAL` default, `3 LOW`) and implemented custom recursive merge sort (`RequestSorter.java`) sorting by `priority` ascending then `arrivalNumber` ascending.
- **FIX-03 (Persistence & Arrival Recovery):** Added `SnapshotManager.java` to save/load plain-text CSV snapshots, restore request ID uniqueness in a `HashSet`, keep current stock without re-deducting `FULFILLED` requests, and set `nextArrival = maxArrival + 1`.
- **FIX-04 (Batch Mode & Reporting):** Added `FIFO` / `PRIORITY` batch selection, before/after item stock tables, priority display in history, and `FULFILLED` / `REJECTED` / `PENDING` summary counts.
- **FIX-05 (Atomic Bad-File Protection):** `SnapshotManager.load()` validates every CSV row in temporary collections first and rejects malformed, duplicate, or unknown-item files without changing live data.
