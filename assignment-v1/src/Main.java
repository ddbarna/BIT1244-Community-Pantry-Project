// ============================================================================
// File: Main.java (assignment-v1 baseline - unchanged)
// Description: Console interface for Community Pantry Management System (Version 1)
// ============================================================================
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Queue;
import java.util.Scanner;

public class Main {
    static HashMap<String, Item> items = new HashMap<>();
    static Queue<Request> pendingRequests = new ArrayDeque<>();
    static ArrayList<Request> history = new ArrayList<>();
    static Scanner scanner = new Scanner(System.in);
    static int nextArrival = 1;

    public static void main(String[] args) {
        int choice = 0;
        do {
            System.out.println("\n==========================================");
            System.out.println(" COMMUNITY PANTRY MANAGEMENT SYSTEM (V1) ");
            System.out.println("==========================================");
            System.out.println("1. Register Item");
            System.out.println("2. Find Item");
            System.out.println("3. Register Request");
            System.out.println("4. Process Pending Requests (FIFO)");
            System.out.println("5. Display Request History / Statuses");
            System.out.println("6. Low-Stock Report");
            System.out.println("7. Exit");
            System.out.println("------------------------------------------");
            System.out.print("Enter your choice (1-7): ");

            String input = scanner.nextLine().trim();
            try {
                choice = Integer.parseInt(input);
            } catch (NumberFormatException e) {
                choice = 0;
            }

            switch (choice) {
                case 1 -> registerItem();
                case 2 -> findItem();
                case 3 -> registerRequest();
                case 4 -> processRequests();
                case 5 -> displayHistory();
                case 6 -> lowStockReport();
                case 7 -> System.out.println("\nThank you for using Community Pantry Management System. Goodbye!");
                default -> System.out.println("Invalid selection. Please enter a valid number from 1 to 7.");
            }
        } while (choice != 7);
    }

    static void registerItem() {
        System.out.println("\n--- Register New Item ---");
        System.out.print("Enter Item ID (e.g., R001, O001): ");
        String id = scanner.nextLine().trim().toUpperCase();

        if (!id.matches("^[A-Z][0-9]{3}$")) {
            System.out.println("Error: Invalid Item ID format. Must be 1 letter followed by 3 digits (e.g., R001).");
            return;
        }
        if (items.containsKey(id)) {
            System.out.println("Error: Item ID '" + id + "' already exists. Duplicate IDs are not allowed.");
            return;
        }

        System.out.print("Enter Item Name (1-40 characters): ");
        String name = scanner.nextLine().trim();
        if (name.length() < 1 || name.length() > 40) {
            System.out.println("Error: Item name must be between 1 and 40 characters.");
            return;
        }

        System.out.print("Enter Initial Stock (0-1000): ");
        String stockInput = scanner.nextLine().trim();
        int stock;
        try {
            stock = Integer.parseInt(stockInput);
            if (stock < 0 || stock > 1000) {
                System.out.println("Error: Stock quantity must be an integer between 0 and 1000.");
                return;
            }
        } catch (NumberFormatException e) {
            System.out.println("Error: Invalid numeric input for stock.");
            return;
        }

        Item newItem = new Item(id, name, stock);
        items.put(id, newItem);
        System.out.println("Success: Item registered successfully -> [" + id + "] " + name + " (Stock: " + stock + ")");
    }

    static void findItem() {
        System.out.println("\n--- Find Item ---");
        System.out.print("Enter Item ID to search: ");
        String id = scanner.nextLine().trim().toUpperCase();
        Item item = items.get(id);
        if (item == null) {
            System.out.println("Error: Item with ID '" + id + "' not found.");
        } else {
            System.out.println("Item Found:");
            System.out.println(" ID : " + item.getId());
            System.out.println(" Name : " + item.getName());
            System.out.println(" Stock : " + item.getStock());
        }
    }

    static void registerRequest() {
        System.out.println("\n--- Register Food Assistance Request ---");
        System.out.print("Enter Request ID (e.g., Q001): ");
        String reqID = scanner.nextLine().trim().toUpperCase();

        if (!reqID.matches("^Q[0-9]{3}$")) {
            System.out.println("Error: Invalid Request ID format. Must start with 'Q' followed by 3 digits (e.g., Q001).");
            return;
        }
        for (Request r : history) {
            if (r.getRequestID().equals(reqID)) {
                System.out.println("Error: Request ID '" + reqID + "' already exists in this session.");
                return;
            }
        }

        System.out.print("Enter Item ID to request: ");
        String itemID = scanner.nextLine().trim().toUpperCase();
        if (!items.containsKey(itemID)) {
            System.out.println("Error: Target Item ID '" + itemID + "' does not exist in inventory.");
            return;
        }

        System.out.print("Enter Requested Quantity (1-1000): ");
        String qtyInput = scanner.nextLine().trim();
        int quantity;
        try {
            quantity = Integer.parseInt(qtyInput);
            if (quantity < 1 || quantity > 1000) {
                System.out.println("Error: Quantity must be an integer between 1 and 1000.");
                return;
            }
        } catch (NumberFormatException e) {
            System.out.println("Error: Invalid numeric input for quantity.");
            return;
        }

        int arrivalNumber = nextArrival++;
        Request request = new Request(reqID, itemID, quantity, arrivalNumber);
        pendingRequests.add(request);
        history.add(request);
        System.out.println("Success: Request registered. Arrival Order: #" + arrivalNumber + " | Status: PENDING");
    }

    static void processRequests() {
        System.out.println("\n--- Processing Pending FIFO Requests ---");
        if (pendingRequests.isEmpty()) {
            System.out.println("Notice: No pending requests in queue to process.");
            return;
        }
        while (!pendingRequests.isEmpty()) {
            Request request = pendingRequests.poll();
            if (!request.getStatus().equals("PENDING")) continue;
            Item item = items.get(request.getItemID());
            if (item != null && item.getStock() >= request.getQuantity()) {
                item.setStock(item.getStock() - request.getQuantity());
                request.setStatus("FULFILLED");
                System.out.println("Request [" + request.getRequestID() + "] for Item " + request.getItemID()
                        + " (" + item.getName() + ") - Qty: " + request.getQuantity()
                        + " -> Status: FULFILLED | Remaining Stock: " + item.getStock());
            } else {
                request.setStatus("REJECTED");
                int currentStock = (item != null) ? item.getStock() : 0;
                System.out.println("Request [" + request.getRequestID() + "] for Item " + request.getItemID()
                        + " - Qty: " + request.getQuantity()
                        + " -> Status: REJECTED (Insufficient Stock) | Stock Unchanged: " + currentStock);
            }
        }
        System.out.println("All pending requests processed.");
    }

    static void displayHistory() {
        System.out.println("\n--- Request History and Statuses ---");
        if (history.isEmpty()) {
            System.out.println("No requests recorded in this session.");
            return;
        }
        System.out.printf("%-10s %-12s %-10s %-10s %-12s%n", "Arrival#", "Request ID", "Item ID", "Quantity", "Status");
        System.out.println("---------------------------------------------------------");
        for (Request r : history) {
            System.out.printf("%-10d %-12s %-10s %-10d %-12s%n",
                    r.getArrivalNumber(), r.getRequestID(), r.getItemID(), r.getQuantity(), r.getStatus());
        }
    }

    static void lowStockReport() {
        System.out.println("\n--- Low-Stock Report ---");
        System.out.print("Enter low-stock threshold (non-negative integer): ");
        String thresholdInput = scanner.nextLine().trim();
        int threshold;
        try {
            threshold = Integer.parseInt(thresholdInput);
            if (threshold < 0) {
                System.out.println("Error: Threshold must be a non-negative number (0 or higher).");
                return;
            }
        } catch (NumberFormatException e) {
            System.out.println("Error: Invalid numeric input for threshold.");
            return;
        }

        System.out.println("\nItems with stock less than or equal to " + threshold + ":");
        System.out.printf("%-10s %-25s %-10s%n", "Item ID", "Item Name", "Stock");
        System.out.println("--------------------------------------------------");
        int count = 0;
        for (Item item : items.values()) {
            if (item.getStock() <= threshold) {
                System.out.printf("%-10s %-25s %-10d%n", item.getId(), item.getName(), item.getStock());
                count++;
            }
        }
        if (count == 0) {
            System.out.println("No items found at or below threshold " + threshold + ".");
        } else {
            System.out.println("Total low-stock items found: " + count);
        }
    }
}
