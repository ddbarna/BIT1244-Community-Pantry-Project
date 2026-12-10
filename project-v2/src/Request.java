// ============================================================================
// File: Request.java (Modified from assignment-v1)
// Description: Represents a community assistance request record with priority.
// ============================================================================
public class Request {
    public static final int PRIORITY_HIGH = 1;
    public static final int PRIORITY_NORMAL = 2;
    public static final int PRIORITY_LOW = 3;

    private String requestID;    // Unique request ID (e.g., Q001)
    private String itemID;       // Target item ID
    private int quantity;        // Requested quantity (1-1000)
    private int arrivalNumber;   // Positive sequence number assigned on arrival
    private int priority;        // 1 = HIGH, 2 = NORMAL (default), 3 = LOW
    private String status;       // PENDING, FULFILLED, or REJECTED

    // Version 1 compatible constructor: defaults priority to 2 (NORMAL)
    public Request(String requestID, String itemID, int quantity, int arrivalNumber) {
        this(requestID, itemID, quantity, arrivalNumber, PRIORITY_NORMAL, "PENDING");
    }

    // Version 2 constructor with explicit priority
    public Request(String requestID, String itemID, int quantity, int arrivalNumber, int priority) {
        this(requestID, itemID, quantity, arrivalNumber, priority, "PENDING");
    }

    // Full constructor used during snapshot load
    public Request(String requestID, String itemID, int quantity, int arrivalNumber, int priority, String status) {
        this.requestID = requestID;
        this.itemID = itemID;
        this.quantity = quantity;
        this.arrivalNumber = arrivalNumber;
        this.priority = priority;
        this.status = status;
    }

    public String getRequestID() { return requestID; }
    public String getItemID() { return itemID; }
    public int getQuantity() { return quantity; }
    public int getArrivalNumber() { return arrivalNumber; }
    public int getPriority() { return priority; }
    public String getStatus() { return status; }

    public void setPriority(int priority) { this.priority = priority; }
    public void setStatus(String status) { this.status = status; }

    public String getPriorityLabel() {
        return switch (priority) {
            case PRIORITY_HIGH -> "1 HIGH";
            case PRIORITY_NORMAL -> "2 NORMAL";
            case PRIORITY_LOW -> "3 LOW";
            default -> String.valueOf(priority);
        };
    }
}
