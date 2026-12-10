// ============================================================================
// File: PantrySystem.java (Refactored & extended core engine for project-v2)
// Description: Implements registration, ordering, batch allocation,
//              persistence integration, and reporting.
// ============================================================================
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

public class PantrySystem {

    public enum ProcessingMode {
        FIFO,
        PRIORITY
    }

    public static class BatchResult {
        public final ProcessingMode mode;
        public final List<Request> processedOrder;
        public final Map<String, Integer> stockBefore;
        public final Map<String, Integer> stockAfter;
        public final int stockChecks;
        public final int sortComparisons;
        public final int fulfilledInBatch;
        public final int rejectedInBatch;

        public BatchResult(ProcessingMode mode, List<Request> processedOrder,
                           Map<String, Integer> stockBefore, Map<String, Integer> stockAfter,
                           int stockChecks, int sortComparisons,
                           int fulfilledInBatch, int rejectedInBatch) {
            this.mode = mode;
            this.processedOrder = processedOrder;
            this.stockBefore = stockBefore;
            this.stockAfter = stockAfter;
            this.stockChecks = stockChecks;
            this.sortComparisons = sortComparisons;
            this.fulfilledInBatch = fulfilledInBatch;
            this.rejectedInBatch = rejectedInBatch;
        }
    }

    public static class StatusSummary {
        public final int fulfilled;
        public final int rejected;
        public final int pending;

        public StatusSummary(int fulfilled, int rejected, int pending) {
            this.fulfilled = fulfilled;
            this.rejected = rejected;
            this.pending = pending;
        }
    }

    private Map<String, Item> items = new HashMap<>();
    private List<Request> history = new ArrayList<>();
    private Set<String> requestIds = new HashSet<>();
    private int nextArrival = 1;

    // --- Registration Interface ---

    public String registerItem(String rawId, String rawName, int stock) {
        String id = rawId == null ? "" : rawId.trim().toUpperCase();
        if (!id.matches("^[A-Z][0-9]{3}$")) {
            throw new IllegalArgumentException("Invalid Item ID format. Must be 1 letter followed by 3 digits (e.g., R001).");
        }
        if (items.containsKey(id)) {
            throw new IllegalArgumentException("Item ID '" + id + "' already exists. Duplicate IDs are not allowed.");
        }
        String name = rawName == null ? "" : rawName.trim();
        if (name.length() < 1 || name.length() > 40) {
            throw new IllegalArgumentException("Item name must be between 1 and 40 characters.");
        }
        if (stock < 0 || stock > 1000) {
            throw new IllegalArgumentException("Stock quantity must be an integer between 0 and 1000.");
        }

        items.put(id, new Item(id, name, stock));
        return id;
    }

    public Item findItem(String rawId) {
        String id = rawId == null ? "" : rawId.trim().toUpperCase();
        return items.get(id);
    }

    public Request registerRequest(String rawReqId, String rawItemId, int quantity, int priority) {
        String reqId = rawReqId == null ? "" : rawReqId.trim().toUpperCase();
        if (!reqId.matches("^Q[0-9]{3}$")) {
            throw new IllegalArgumentException("Invalid Request ID format. Must start with 'Q' followed by 3 digits (e.g., Q001).");
        }
        if (requestIds.contains(reqId)) {
            throw new IllegalArgumentException("Request ID '" + reqId + "' already exists in this session.");
        }
        String itemId = rawItemId == null ? "" : rawItemId.trim().toUpperCase();
        if (!items.containsKey(itemId)) {
            throw new IllegalArgumentException("Target Item ID '" + itemId + "' does not exist in inventory.");
        }
        if (quantity < 1 || quantity > 1000) {
            throw new IllegalArgumentException("Quantity must be an integer between 1 and 1000.");
        }
        if (priority < 1 || priority > 3) {
            throw new IllegalArgumentException("Priority must be 1 (HIGH), 2 (NORMAL), or 3 (LOW).");
        }

        int arrival = nextArrival++;
        Request req = new Request(reqId, itemId, quantity, arrival, priority);
        history.add(req);
        requestIds.add(reqId);
        return req;
    }

    // --- Ordering Interface ---

    public List<Request> getOrderedPending(ProcessingMode mode) {
        List<Request> pendingOnly = new ArrayList<>();
        for (Request r : history) {
            if ("PENDING".equals(r.getStatus())) {
                pendingOnly.add(r);
            }
        }

        if (mode == ProcessingMode.PRIORITY) {
            return RequestSorter.mergeSortByPriority(pendingOnly);
        }

        // FIFO: preserve increasing arrivalNumber using Queue / insertion order
        Queue<Request> fifoQueue = new ArrayDeque<>();
        for (Request r : pendingOnly) {
            fifoQueue.add(r);
        }
        List<Request> fifoOrder = new ArrayList<>(fifoQueue.size());
        while (!fifoQueue.isEmpty()) {
            fifoOrder.add(fifoQueue.poll());
        }
        // Ensure FIFO order by arrivalNumber even if loaded out of order
        fifoOrder.sort((a, b) -> Integer.compare(a.getArrivalNumber(), b.getArrivalNumber()));
        return fifoOrder;
    }

    // --- Processing Interface ---

    public BatchResult processPendingBatch(ProcessingMode mode) {
        Map<String, Integer> before = captureStockSnapshot();
        List<Request> ordered = getOrderedPending(mode);
        int sortComparisons = (mode == ProcessingMode.PRIORITY) ? RequestSorter.getLastComparisonCount() : 0;

        int stockChecks = 0;
        int fulfilled = 0;
        int rejected = 0;

        for (Request req : ordered) {
            if (!"PENDING".equals(req.getStatus())) {
                continue;
            }
            Item item = items.get(req.getItemID());
            stockChecks++;
            if (item != null && item.getStock() >= req.getQuantity()) {
                item.setStock(item.getStock() - req.getQuantity());
                req.setStatus("FULFILLED");
                fulfilled++;
            } else {
                req.setStatus("REJECTED");
                rejected++;
            }
        }

        Map<String, Integer> after = captureStockSnapshot();
        return new BatchResult(mode, ordered, before, after, stockChecks, sortComparisons, fulfilled, rejected);
    }

    private Map<String, Integer> captureStockSnapshot() {
        Map<String, Integer> snap = new LinkedHashMap<>();
        List<String> keys = new ArrayList<>(items.keySet());
        keys.sort(String::compareTo);
        for (String key : keys) {
            snap.put(key, items.get(key).getStock());
        }
        return snap;
    }

    // --- Persistence Interface ---

    public void saveSnapshot(Path filePath) throws IOException {
        SnapshotManager.save(filePath, items, history);
    }

    public void loadSnapshot(Path filePath) throws IOException {
        // Atomic replacement: SnapshotManager validates everything before returning
        SnapshotManager.SnapshotData loaded = SnapshotManager.load(filePath);
        this.items = loaded.items;
        this.history = loaded.history;
        this.requestIds = loaded.requestIds;
        this.nextArrival = loaded.nextArrival;
    }

    // --- Reporting Interface ---

    public List<Request> getHistory() {
        return new ArrayList<>(history);
    }

    public StatusSummary getStatusSummary() {
        int f = 0, r = 0, p = 0;
        for (Request req : history) {
            switch (req.getStatus()) {
                case "FULFILLED" -> f++;
                case "REJECTED" -> r++;
                case "PENDING" -> p++;
            }
        }
        return new StatusSummary(f, r, p);
    }

    public List<Item> getLowStockItems(int threshold) {
        if (threshold < 0) {
            throw new IllegalArgumentException("Threshold must be a non-negative number (0 or higher).");
        }
        List<Item> low = new ArrayList<>();
        List<String> keys = new ArrayList<>(items.keySet());
        keys.sort(String::compareTo);
        for (String key : keys) {
            Item item = items.get(key);
            if (item.getStock() <= threshold) {
                low.add(item);
            }
        }
        return low;
    }

    public int getNextArrival() {
        return nextArrival;
    }

    public Map<String, Item> getItemsMap() {
        return items;
    }
}
