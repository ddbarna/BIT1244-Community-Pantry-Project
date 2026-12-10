// ============================================================================
// File: PantryTests.java (Verification & Regression Test Runner for project-v2)
// Description: Runs TC01-TC13 covering baseline regression, FIFO vs PRIORITY
//              fresh datasets, sorting edge cases, round-trip persistence,
//              bad-file atomic rejection, repeated runs, end-to-end flow,
//              and two measurable non-functional checks.
// ============================================================================
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class PantryTests {

    private static int passed = 0;
    private static int failed = 0;

    private static void check(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError(msg);
        }
    }

    @FunctionalInterface
    private interface TestBody {
        void run() throws Exception;
    }

    private static void runTest(String id, String name, TestBody testFn) {
        try {
            testFn.run();
            passed++;
            System.out.println("[PASS] " + id + " - " + name);
        } catch (Throwable t) {
            failed++;
            System.out.println("[FAIL] " + id + " - " + name + " -> " + t.getMessage());
        }
    }

    public static void main(String[] args) {
        System.out.println("=== BIT1244 PROJECT V2 TEST SUITE ===");

        // TC01: Baseline Regression - Original V1 Dataset (FIFO & PRIORITY with priority=2)
        runTest("TC01", "Baseline regression (V1 dataset Q003=7, no Q004, default priority 2)", () -> {
            for (PantrySystem.ProcessingMode mode : PantrySystem.ProcessingMode.values()) {
                PantrySystem sys = new PantrySystem();
                sys.registerItem("R001", "Rice packs", 10);
                sys.registerItem("O001", "Oil bottles", 4);
                sys.registerRequest("Q001", "R001", 3, 2);
                sys.registerRequest("Q002", "O001", 5, 2);
                sys.registerRequest("Q003", "R001", 7, 2);

                PantrySystem.BatchResult res = sys.processPendingBatch(mode);
                check(res.processedOrder.size() == 3, "Expected 3 processed requests");
                check(res.processedOrder.get(0).getRequestID().equals("Q001"), "Order 1 must be Q001");
                check(res.processedOrder.get(1).getRequestID().equals("Q002"), "Order 2 must be Q002");
                check(res.processedOrder.get(2).getRequestID().equals("Q003"), "Order 3 must be Q003");
                check("FULFILLED".equals(res.processedOrder.get(0).getStatus()), "Q001 FULFILLED");
                check("REJECTED".equals(res.processedOrder.get(1).getStatus()), "Q002 REJECTED");
                check("FULFILLED".equals(res.processedOrder.get(2).getStatus()), "Q003 FULFILLED");
                check(sys.findItem("R001").getStock() == 0, "Final R001 stock must be 0");
                check(sys.findItem("O001").getStock() == 4, "Final O001 stock must be 4");
                check(sys.getLowStockItems(2).size() == 1, "Only R001 at threshold <= 2");
            }
        });

        // TC02: Baseline Regression - Original V1 Validation Rules
        runTest("TC02", "Baseline regression (ID trimming/uppercase, duplicate ID block, negative threshold)", () -> {
            PantrySystem sys = new PantrySystem();
            String id = sys.registerItem("  r001 ", " Rice packs ", 10);
            check("R001".equals(id), "Trim and uppercase failed");
            check(sys.findItem(" r001 ") != null, "Find item trim/uppercase failed");

            boolean dupBlocked = false;
            try { sys.registerItem("R001", "Other", 5); } catch (IllegalArgumentException e) { dupBlocked = true; }
            check(dupBlocked, "Duplicate item ID should be rejected");

            sys.registerRequest(" q001 ", " r001 ", 3, 2);
            boolean dupReqBlocked = false;
            try { sys.registerRequest("Q001", "R001", 1, 2); } catch (IllegalArgumentException e) { dupReqBlocked = true; }
            check(dupReqBlocked, "Duplicate request ID should be rejected");

            boolean negThreshBlocked = false;
            try { sys.getLowStockItems(-1); } catch (IllegalArgumentException e) { negThreshBlocked = true; }
            check(negThreshBlocked, "Negative threshold should be rejected");
        });

        // TC03: Fresh Project Dataset - FIFO Mode
        runTest("TC03", "Fresh project dataset FIFO mode (Q003=8, Q004 added)", () -> {
            PantrySystem sys = new PantrySystem();
            sys.registerItem("R001", "Rice packs", 10);
            sys.registerItem("O001", "Oil bottles", 4);
            sys.registerRequest("Q001", "R001", 3, 2);
            sys.registerRequest("Q002", "O001", 5, 1);
            sys.registerRequest("Q003", "R001", 8, 1);
            sys.registerRequest("Q004", "R001", 2, 3);

            PantrySystem.BatchResult res = sys.processPendingBatch(PantrySystem.ProcessingMode.FIFO);
            check(res.stockChecks == 4, "Expected 4 stock checks");
            check(res.processedOrder.get(0).getRequestID().equals("Q001"), "FIFO 1: Q001");
            check(res.processedOrder.get(1).getRequestID().equals("Q002"), "FIFO 2: Q002");
            check(res.processedOrder.get(2).getRequestID().equals("Q003"), "FIFO 3: Q003");
            check(res.processedOrder.get(3).getRequestID().equals("Q004"), "FIFO 4: Q004");

            check("FULFILLED".equals(res.processedOrder.get(0).getStatus()), "Q001 FULFILLED");
            check("REJECTED".equals(res.processedOrder.get(1).getStatus()), "Q002 REJECTED");
            check("REJECTED".equals(res.processedOrder.get(2).getStatus()), "Q003 REJECTED");
            check("FULFILLED".equals(res.processedOrder.get(3).getStatus()), "Q004 FULFILLED");
            check(sys.findItem("R001").getStock() == 5, "FIFO final R001 = 5");
            check(sys.findItem("O001").getStock() == 4, "FIFO final O001 = 4");
            System.out.println("       -> FIFO stockChecks=" + res.stockChecks + ", R001=" + sys.findItem("R001").getStock() + ", O001=" + sys.findItem("O001").getStock());
        });

        // TC04: Fresh Project Dataset - PRIORITY Mode + Save/Load + Repeated Run
        runTest("TC04", "Fresh project dataset PRIORITY mode + Save/Load + Repeated Run", () -> {
            PantrySystem sys = new PantrySystem();
            sys.registerItem("R001", "Rice packs", 10);
            sys.registerItem("O001", "Oil bottles", 4);
            sys.registerRequest("Q001", "R001", 3, 2);
            sys.registerRequest("Q002", "O001", 5, 1);
            sys.registerRequest("Q003", "R001", 8, 1);
            sys.registerRequest("Q004", "R001", 2, 3);

            PantrySystem.BatchResult res = sys.processPendingBatch(PantrySystem.ProcessingMode.PRIORITY);
            check(res.stockChecks == 4, "Expected 4 stock checks");
            check(res.processedOrder.get(0).getRequestID().equals("Q002"), "PRIORITY 1: Q002");
            check(res.processedOrder.get(1).getRequestID().equals("Q003"), "PRIORITY 2: Q003");
            check(res.processedOrder.get(2).getRequestID().equals("Q001"), "PRIORITY 3: Q001");
            check(res.processedOrder.get(3).getRequestID().equals("Q004"), "PRIORITY 4: Q004");

            check("REJECTED".equals(res.processedOrder.get(0).getStatus()), "Q002 REJECTED");
            check("FULFILLED".equals(res.processedOrder.get(1).getStatus()), "Q003 FULFILLED");
            check("REJECTED".equals(res.processedOrder.get(2).getStatus()), "Q001 REJECTED");
            check("FULFILLED".equals(res.processedOrder.get(3).getStatus()), "Q004 FULFILLED");
            check(sys.findItem("R001").getStock() == 0, "PRIORITY final R001 = 0");
            check(sys.findItem("O001").getStock() == 4, "PRIORITY final O001 = 4");
            System.out.println("       -> PRIORITY sortComparisons=" + res.sortComparisons + ", stockChecks=" + res.stockChecks + ", R001=" + sys.findItem("R001").getStock() + ", O001=" + sys.findItem("O001").getStock());

            Path snap = Paths.get("priority_dataset_snapshot.csv");
            sys.saveSnapshot(snap);

            // Restart simulation in fresh PantrySystem instance
            PantrySystem reloaded = new PantrySystem();
            reloaded.loadSnapshot(snap);
            check(reloaded.getNextArrival() == 5, "Next arrival after load must be 5");
            PantrySystem.BatchResult secondRun = reloaded.processPendingBatch(PantrySystem.ProcessingMode.PRIORITY);
            check(secondRun.processedOrder.isEmpty(), "No pending requests after reload");
            check(secondRun.stockChecks == 0, "Zero stock checks on repeated processing");
            check(reloaded.findItem("R001").getStock() == 0, "R001 remains 0 after reload+process");
            check(reloaded.findItem("O001").getStock() == 4, "O001 remains 4 after reload+process");
            Files.deleteIfExists(snap);
        });

        // TC05: Merge Sort Priority Ties
        runTest("TC05", "Recursive merge sort tie-breaking by arrivalNumber", () -> {
            List<Request> list = Arrays.asList(
                    new Request("Q001", "R001", 1, 1, 2),
                    new Request("Q002", "R001", 1, 2, 1),
                    new Request("Q003", "R001", 1, 3, 1),
                    new Request("Q004", "R001", 1, 4, 2),
                    new Request("Q005", "R001", 1, 5, 1)
            );
            List<Request> sorted = RequestSorter.mergeSortByPriority(list);
            check(sorted.get(0).getRequestID().equals("Q002"), "Tie P1 #1 -> Q002");
            check(sorted.get(1).getRequestID().equals("Q003"), "Tie P1 #2 -> Q003");
            check(sorted.get(2).getRequestID().equals("Q005"), "Tie P1 #3 -> Q005");
            check(sorted.get(3).getRequestID().equals("Q001"), "Tie P2 #1 -> Q001");
            check(sorted.get(4).getRequestID().equals("Q004"), "Tie P2 #2 -> Q004");
        });

        // TC06: Empty and One-Element Lists
        runTest("TC06", "Recursive merge sort on empty and one-element lists", () -> {
            List<Request> empty = RequestSorter.mergeSortByPriority(new ArrayList<>());
            check(empty.isEmpty(), "Empty list should stay empty");

            List<Request> single = Arrays.asList(new Request("Q010", "R001", 2, 1, 3));
            List<Request> singleSorted = RequestSorter.mergeSortByPriority(single);
            check(singleSorted.size() == 1 && singleSorted.get(0).getRequestID().equals("Q010"), "Single-element list unchanged");
        });

        // TC07: Invalid Inputs & Boundary Rejection
        runTest("TC07", "Reject invalid IDs, names, stock/qty bounds, priority, unknown item", () -> {
            PantrySystem sys = new PantrySystem();
            sys.registerItem("R001", "Rice", 10);

            int rejectedCount = 0;
            try { sys.registerItem("R1", "Bad ID", 5); } catch (IllegalArgumentException e) { rejectedCount++; }
            try { sys.registerItem("1234", "Bad ID", 5); } catch (IllegalArgumentException e) { rejectedCount++; }
            try { sys.registerItem("A001", "   ", 5); } catch (IllegalArgumentException e) { rejectedCount++; }
            try { sys.registerItem("A002", "X".repeat(41), 5); } catch (IllegalArgumentException e) { rejectedCount++; }
            try { sys.registerItem("A003", "Sugar", -1); } catch (IllegalArgumentException e) { rejectedCount++; }
            try { sys.registerItem("A004", "Sugar", 1001); } catch (IllegalArgumentException e) { rejectedCount++; }
            try { sys.registerRequest("R001", "R001", 1, 2); } catch (IllegalArgumentException e) { rejectedCount++; }
            try { sys.registerRequest("Q001", "Z999", 1, 2); } catch (IllegalArgumentException e) { rejectedCount++; }
            try { sys.registerRequest("Q001", "R001", 0, 2); } catch (IllegalArgumentException e) { rejectedCount++; }
            try { sys.registerRequest("Q001", "R001", 1, 4); } catch (IllegalArgumentException e) { rejectedCount++; }
            check(rejectedCount == 10, "All 10 invalid cases must throw IllegalArgumentException");
            check(sys.getItemsMap().size() == 1 && sys.getHistory().isEmpty(), "Invalid inputs must not alter state");
        });

        // TC08: File Round-Trip Preserves Stock, History, ID Uniqueness & nextArrival
        runTest("TC08", "File round-trip preserves stock, statuses, ID uniqueness and nextArrival", () -> {
            PantrySystem sys = new PantrySystem();
            sys.registerItem("R001", "Rice, White", 15);
            sys.registerRequest("Q001", "R001", 5, 1);
            sys.processPendingBatch(PantrySystem.ProcessingMode.PRIORITY);

            Path f = Paths.get("roundtrip_test.csv");
            sys.saveSnapshot(f);

            PantrySystem restored = new PantrySystem();
            restored.loadSnapshot(f);
            check(restored.findItem("R001").getStock() == 10, "Stock must stay 10 (no double deduction on load)");
            check("Rice, White".equals(restored.findItem("R001").getName()), "Item name with comma preserved");
            check(restored.getNextArrival() == 2, "nextArrival restored to 2");

            boolean reuseBlocked = false;
            try { restored.registerRequest("Q001", "R001", 1, 2); } catch (IllegalArgumentException e) { reuseBlocked = true; }
            check(reuseBlocked, "Loaded request ID Q001 cannot be reused");
            Files.deleteIfExists(f);
        });

        // TC09: Bad-File Rejection Leaves Current State Unchanged
        runTest("TC09", "Bad-file rejection keeps live state completely unchanged", () -> {
            PantrySystem sys = new PantrySystem();
            sys.registerItem("R001", "Rice", 20);
            sys.registerRequest("Q001", "R001", 4, 2);

            String[] badPayloads = new String[] {
                "RECORD_TYPE,ID,FIELD2,FIELD3,ARRIVAL,PRIORITY,STATUS\nITEM,BADID,Milk,10\n",
                "RECORD_TYPE,ID,FIELD2,FIELD3,ARRIVAL,PRIORITY,STATUS\nITEM,R001,Rice,10\nITEM,R001,Rice,5\n",
                "RECORD_TYPE,ID,FIELD2,FIELD3,ARRIVAL,PRIORITY,STATUS\nITEM,R001,Rice,10\nREQUEST,Q009,X999,2,1,2,PENDING\n",
                "RECORD_TYPE,ID,FIELD2,FIELD3,ARRIVAL,PRIORITY,STATUS\nITEM,R001,Rice,10\nREQUEST,Q009,R001,2,1,9,PENDING\n"
            };

            Path badFile = Paths.get("bad_snapshot.csv");
            for (String payload : badPayloads) {
                Files.writeString(badFile, payload, StandardCharsets.UTF_8);
                boolean failedLoad = false;
                try {
                    sys.loadSnapshot(badFile);
                } catch (IOException e) {
                    failedLoad = true;
                }
                check(failedLoad, "Malformed snapshot must throw IOException");
                check(sys.findItem("R001").getStock() == 20, "Live item stock must remain 20");
                check(sys.getHistory().size() == 1 && "PENDING".equals(sys.getHistory().get(0).getStatus()), "Live history untouched");
            }
            Files.deleteIfExists(badFile);
        });

        // TC10: Repeated Processing With New Request Added Later
        runTest("TC10", "Repeated processing skips FULFILLED/REJECTED and processes only new PENDING", () -> {
            PantrySystem sys = new PantrySystem();
            sys.registerItem("R001", "Rice", 10);
            sys.registerRequest("Q001", "R001", 6, 1);
            sys.processPendingBatch(PantrySystem.ProcessingMode.PRIORITY);
            check(sys.findItem("R001").getStock() == 4, "Stock after Q001 = 4");

            sys.registerRequest("Q002", "R001", 3, 2);
            PantrySystem.BatchResult r2 = sys.processPendingBatch(PantrySystem.ProcessingMode.PRIORITY);
            check(r2.processedOrder.size() == 1 && r2.stockChecks == 1, "Only Q002 processed");
            check(sys.findItem("R001").getStock() == 1, "Stock after Q002 = 1 (Q001 not re-deducted)");
        });

        // TC11: End-to-End Integration Test
        runTest("TC11", "End-to-end workflow (register, process, summary, save, reload, continue)", () -> {
            PantrySystem sys = new PantrySystem();
            sys.registerItem("R001", "Rice", 12);
            sys.registerItem("B001", "Beans", 2);
            sys.registerRequest("Q001", "R001", 5, 3);
            sys.registerRequest("Q002", "R001", 6, 1);
            sys.registerRequest("Q003", "B001", 2, 2);

            sys.processPendingBatch(PantrySystem.ProcessingMode.PRIORITY);
            // Order: Q002 (P1, R001: 12->6), Q003 (P2, B001: 2->0), Q001 (P3, R001: 6->1)
            PantrySystem.StatusSummary s1 = sys.getStatusSummary();
            check(s1.fulfilled == 3 && s1.rejected == 0 && s1.pending == 0, "All 3 fulfilled");
            check(sys.getLowStockItems(1).size() == 2, "Both R001 (1) and B001 (0) at <= 1");

            Path e2e = Paths.get("e2e_snap.csv");
            sys.saveSnapshot(e2e);

            PantrySystem sys2 = new PantrySystem();
            sys2.loadSnapshot(e2e);
            Request q4 = sys2.registerRequest("Q004", "R001", 2, 1);
            check(q4.getArrivalNumber() == 4, "Q004 gets arrival #4");
            sys2.processPendingBatch(PantrySystem.ProcessingMode.PRIORITY);
            check("REJECTED".equals(q4.getStatus()), "Q004 rejected (1 < 2)");
            check(sys2.findItem("R001").getStock() == 1, "R001 remains 1");
            Files.deleteIfExists(e2e);
        });

        // TC12: Non-Functional Check 1 - Sorting & Batch Processing Speed (999 requests = max Q001-Q999)
        runTest("TC12", "Non-functional check: sort & process 999 requests under 200 ms", () -> {
            PantrySystem sys = new PantrySystem();
            sys.registerItem("R001", "Rice", 1000);
            for (int i = 1; i <= 999; i++) {
                String reqId = String.format("Q%03d", i);
                int prio = (i % 3) + 1;
                sys.registerRequest(reqId, "R001", 1, prio);
            }
            long startNs = System.nanoTime();
            PantrySystem.BatchResult res = sys.processPendingBatch(PantrySystem.ProcessingMode.PRIORITY);
            long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
            check(res.processedOrder.size() == 999, "All 999 requests processed");
            check(elapsedMs < 200, "Took too long: " + elapsedMs + " ms");
            System.out.println("       -> Measured 999-request merge sort + process time: " + elapsedMs + " ms (comparisons=" + res.sortComparisons + ")");
        });

        // TC13: Non-Functional Check 2 - Snapshot Save/Load Speed (999 requests + 100 items)
        runTest("TC13", "Non-functional check: save & load 999 requests + 100 items under 300 ms", () -> {
            PantrySystem sys = new PantrySystem();
            for (int i = 0; i < 100; i++) {
                String id = String.format("A%03d", i);
                sys.registerItem(id, "Item " + i, 500);
            }
            for (int i = 1; i <= 999; i++) {
                String reqId = String.format("Q%03d", i);
                String itemId = String.format("A%03d", i % 100);
                sys.registerRequest(reqId, itemId, 2, (i % 3) + 1);
            }
            Path perfFile = Paths.get("perf_snapshot.csv");
            long startNs = System.nanoTime();
            sys.saveSnapshot(perfFile);
            PantrySystem loaded = new PantrySystem();
            loaded.loadSnapshot(perfFile);
            long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
            check(loaded.getItemsMap().size() == 100 && loaded.getHistory().size() == 999, "All 100 items and 999 requests loaded");
            check(elapsedMs < 300, "Save/load took too long: " + elapsedMs + " ms");
            System.out.println("       -> Measured 100-item + 999-request CSV save+load time: " + elapsedMs + " ms");
            Files.deleteIfExists(perfFile);
        });

        System.out.println("=====================================");
        System.out.println("TOTAL: " + (passed + failed) + " | PASSED: " + passed + " | FAILED: " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }
}
