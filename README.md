# Community Pantry Management System (BIT1244 Individual Project - Version 2)

## Project Structure
- `assignment-v1/src/` — Unchanged Version 1 baseline (`Item.java`, `Request.java`, `Main.java`).
- `project-v2/src/` — Extended Version 2 source (`Item.java`, `Request.java`, `RequestSorter.java`, `SnapshotManager.java`, `PantrySystem.java`, `Main.java`, `PantryTests.java`).

## Environment Details
- **Main Class:** `Main` (inside `project-v2/src/Main.java`)
- **Test Runner Class:** `PantryTests` (inside `project-v2/src/PantryTests.java`)
- **JDK Version:** OpenJDK `25.0.4` (Eclipse JustJ)

## How to Compile and Run (CLI / Eclipse)
1. Compile Version 2:
   ```bash
   javac -d project-v2/bin project-v2/src/*.java
   ```
2. Run the interactive console system:
   ```bash
   java -cp project-v2/bin Main
   ```
3. Run the automated test suite (`TC01`–`TC13`):
   ```bash
   java -cp project-v2/bin PantryTests
   ```

## Documented Snapshot Format (CSV)
- Line 1: `# Community Pantry Snapshot CSV v2`
- Line 2: `RECORD_TYPE,ID,FIELD2,FIELD3,ARRIVAL,PRIORITY,STATUS`
- Item rows: `ITEM,<ItemID>,<ItemName>,<CurrentStock>`
- Request rows: `REQUEST,<RequestID>,<ItemID>,<Quantity>,<ArrivalNumber>,<Priority>,<Status>`
- On load, all records are validated before replacing live data; `nextArrival` is restored to `(max arrivalNumber) + 1`, request IDs remain locked against reuse, and fulfilled stock is never deducted again.
