// ============================================================================
// File: Main.java (Modified from assignment-v1 for project-v2)
// Description: Console interface for Community Pantry Management System (V2).
// ============================================================================
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

public class Main {
    private static final PantrySystem system = new PantrySystem();
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        int choice = 0;
        do {
            System.out.println("\n=================================================");
            System.out.println("   COMMUNITY PANTRY MANAGEMENT SYSTEM (V2)");
            System.out.println("=================================================");
            System.out.println("1. Register Item");
            System.out.println("2. Find Item");
            System.out.println("3. Register Request");
            System.out.println("4. Process Pending Requests (FIFO / PRIORITY)");
            System.out.println("5. Display Request History / Statuses & Summary");
            System.out.println("6. Low-Stock Report");
            System.out.println("7. Save Snapshot to File (CSV)");
            System.out.println("8. Load Snapshot from File (CSV)");
            System.out.println("9. Exit");
            System.out.println("-------------------------------------------------");
            System.out.print("Enter your choice (1-9): ");

            String input = scanner.nextLine().trim();
            try {
                choice = Integer.parseInt(input);
            } catch (NumberFormatException e) {
                choice = 0;
            }

            switch (choice) {
                case 1 -> handleRegisterItem();
                case 2 -> handleFindItem();
                case 3 -> handleRegisterRequest();
                case 4 -> handleProcessRequests();
                case 5 -> handleDisplayHistory();
                case 6 -> handleLowStockReport();
                case 7 -> handleSaveSnapshot();
                case 8 -> handleLoadSnapshot();
                case 9 -> System.out.println("\nThank you for using Community Pantry Management System (V2). Goodbye!");
                default -> System.out.println("Invalid selection. Please enter a valid number from 1 to 9.");
            }
        } while (choice != 9);
    }

    private static void handleRegisterItem() {
        System.out.println("\n--- Register New Item ---");
        System.out.print("Enter Item ID (e.g., R001, O001): ");
        String id = scanner.nextLine();

        System.out.print("Enter Item Name (1-40 characters): ");
        String name = scanner.nextLine();

        System.out.print("Enter Initial Stock (0-1000): ");
        String stockInput = scanner.nextLine().trim();
        int stock;
        try {
            stock = Integer.parseInt(stockInput);
        } catch (NumberFormatException e) {
            System.out.println("Error: Invalid numeric input for stock.");
            return;
        }

        try {
            String savedId = system.registerItem(id, name, stock);
            Item item = system.findItem(savedId);
            System.out.println("Success: Item registered -> [" + item.getId() + "] " + item.getName()
                    + " (Stock: " + item.getStock() + ")");
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void handleFindItem() {
        System.out.println("\n--- Find Item ---");
        System.out.print("Enter Item ID to search: ");
        String id = scanner.nextLine();
        Item item = system.findItem(id);
        if (item == null) {
            System.out.println("Error: Item with ID '" + id.trim().toUpperCase() + "' not found.");
        } else {
            System.out.println("Item Found:");
            System.out.println("  ID    : " + item.getId());
            System.out.println("  Name  : " + item.getName());
            System.out.println("  Stock : " + item.getStock());
        }
    }

    private static void handleRegisterRequest() {
        System.out.println("\n--- Register Food Assistance Request ---");
        System.out.print("Enter Request ID (e.g., Q001): ");
        String reqId = scanner.nextLine();

        System.out.print("Enter Item ID to request: ");
        String itemId = scanner.nextLine();

        System.out.print("Enter Requested Quantity (1-1000): ");
        String qtyInput = scanner.nextLine().trim();
        int quantity;
        try {
            quantity = Integer.parseInt(qtyInput);
        } catch (NumberFormatException e) {
            System.out.println("Error: Invalid numeric input for quantity.");
            return;
        }

        System.out.print("Enter Priority (1=HIGH, 2=NORMAL, 3=LOW) [Default 2]: ");
        String prioInput = scanner.nextLine().trim();
        int priority;
        if (prioInput.isEmpty()) {
            priority = Request.PRIORITY_NORMAL;
        } else {
            try {
                priority = Integer.parseInt(prioInput);
            } catch (NumberFormatException e) {
                System.out.println("Error: Invalid numeric input for priority.");
                return;
            }
        }

        try {
            Request req = system.registerRequest(reqId, itemId, quantity, priority);
            System.out.println("Success: Request registered. Arrival #" + req.getArrivalNumber()
                    + " | Priority: " + req.getPriorityLabel() + " | Status: " + req.getStatus());
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void handleProcessRequests() {
        System.out.println("\n--- Process Pending Requests ---");
        System.out.println("Select Batch Mode:");
        System.out.println("  1. FIFO (Arrival Order)");
        System.out.println("  2. PRIORITY (Recursive Merge Sort: Priority, then Arrival)");
        System.out.print("Enter mode (1 or 2): ");

        String modeInput = scanner.nextLine().trim();
        PantrySystem.ProcessingMode mode;
        if (modeInput.equals("1")) {
            mode = PantrySystem.ProcessingMode.FIFO;
        } else if (modeInput.equals("2")) {
            mode = PantrySystem.ProcessingMode.PRIORITY;
        } else {
            System.out.println("Error: Invalid mode selection. Please enter 1 or 2.");
            return;
        }

        PantrySystem.BatchResult result = system.processPendingBatch(mode);
        if (result.processedOrder.isEmpty()) {
            System.out.println("Notice: No pending requests to process.");
            return;
        }

        System.out.println("\nItem Stock BEFORE Processing:");
        printStockMap(result.stockBefore);

        System.out.println("\nProcessing Order (" + result.mode + "):");
        for (Request req : result.processedOrder) {
            System.out.println("  [" + req.getRequestID() + "] Item: " + req.getItemID()
                    + " | Qty: " + req.getQuantity()
                    + " | Priority: " + req.getPriorityLabel()
                    + " | Arrival: #" + req.getArrivalNumber()
                    + " -> " + req.getStatus());
        }

        System.out.println("\nItem Stock AFTER Processing:");
        printStockMap(result.stockAfter);

        PantrySystem.StatusSummary summary = system.getStatusSummary();
        System.out.println("\nBatch Stock Checks: " + result.stockChecks
                + " | Overall Summary -> FULFILLED: " + summary.fulfilled
                + ", REJECTED: " + summary.rejected
                + ", PENDING: " + summary.pending);
    }

    private static void printStockMap(Map<String, Integer> stockMap) {
        if (stockMap.isEmpty()) {
            System.out.println("  (No items in inventory)");
            return;
        }
        for (Map.Entry<String, Integer> entry : stockMap.entrySet()) {
            Item item = system.findItem(entry.getKey());
            String name = (item != null) ? item.getName() : "";
            System.out.printf("  %-6s %-25s Stock: %d%n", entry.getKey(), "(" + name + ")", entry.getValue());
        }
    }

    private static void handleDisplayHistory() {
        System.out.println("\n--- Request History, Statuses & Summary ---");
        List<Request> history = system.getHistory();
        if (history.isEmpty()) {
            System.out.println("No requests recorded in this session.");
            return;
        }

        System.out.printf("%-9s %-11s %-8s %-6s %-10s %-10s%n",
                "Arrival#", "Request ID", "Item ID", "Qty", "Priority", "Status");
        System.out.println("------------------------------------------------------------");
        for (Request r : history) {
            System.out.printf("%-9d %-11s %-8s %-6d %-10s %-10s%n",
                    r.getArrivalNumber(), r.getRequestID(), r.getItemID(),
                    r.getQuantity(), r.getPriorityLabel(), r.getStatus());
        }

        PantrySystem.StatusSummary s = system.getStatusSummary();
        System.out.println("------------------------------------------------------------");
        System.out.println("Summary -> Total: " + history.size()
                + " | FULFILLED: " + s.fulfilled
                + " | REJECTED: " + s.rejected
                + " | PENDING: " + s.pending);
    }

    private static void handleLowStockReport() {
        System.out.println("\n--- Low-Stock Report ---");
        System.out.print("Enter low-stock threshold (non-negative integer): ");
        String thresholdInput = scanner.nextLine().trim();
        int threshold;
        try {
            threshold = Integer.parseInt(thresholdInput);
            List<Item> lowItems = system.getLowStockItems(threshold);

            System.out.println("\nItems with stock <= " + threshold + ":");
            System.out.printf("%-10s %-25s %-10s%n", "Item ID", "Item Name", "Stock");
            System.out.println("--------------------------------------------------");
            for (Item item : lowItems) {
                System.out.printf("%-10s %-25s %-10d%n", item.getId(), item.getName(), item.getStock());
            }
            if (lowItems.isEmpty()) {
                System.out.println("No items found at or below threshold " + threshold + ".");
            } else {
                System.out.println("Total low-stock items found: " + lowItems.size());
            }
        } catch (NumberFormatException e) {
            System.out.println("Error: Invalid numeric input for threshold.");
        } catch (IllegalArgumentException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static void handleSaveSnapshot() {
        System.out.println("\n--- Save Snapshot (CSV) ---");
        System.out.print("Enter file path to save (e.g., pantry_snapshot.csv): ");
        String rawPath = scanner.nextLine().trim();
        if (rawPath.isEmpty()) {
            System.out.println("Error: File path cannot be empty.");
            return;
        }
        try {
            Path path = Paths.get(rawPath);
            system.saveSnapshot(path);
            System.out.println("Success: Snapshot saved to " + path.toAbsolutePath());
        } catch (Exception e) {
            System.out.println("Error saving snapshot: " + e.getMessage());
        }
    }

    private static void handleLoadSnapshot() {
        System.out.println("\n--- Load Snapshot (CSV) ---");
        System.out.print("Enter file path to load (e.g., pantry_snapshot.csv): ");
        String rawPath = scanner.nextLine().trim();
        if (rawPath.isEmpty()) {
            System.out.println("Error: File path cannot be empty.");
            return;
        }
        try {
            Path path = Paths.get(rawPath);
            system.loadSnapshot(path);
            PantrySystem.StatusSummary s = system.getStatusSummary();
            System.out.println("Success: Snapshot loaded from " + path.toAbsolutePath());
            System.out.println("Loaded Items: " + system.getItemsMap().size()
                    + " | Requests: " + system.getHistory().size()
                    + " (FULFILLED: " + s.fulfilled + ", REJECTED: " + s.rejected + ", PENDING: " + s.pending + ")"
                    + " | Next Arrival#: " + system.getNextArrival());
        } catch (IOException e) {
            System.out.println("Error loading snapshot (current data unchanged): " + e.getMessage());
        } catch (Exception e) {
            System.out.println("Error loading snapshot (current data unchanged): " + e.getMessage());
        }
    }
}
