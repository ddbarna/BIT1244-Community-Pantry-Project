// ============================================================================
// File: Request.java (assignment-v1 baseline - unchanged)
// Description: Represents a community assistance request record.
// ============================================================================
public class Request {
    private String requestID;    // Unique request ID (e.g., Q001)
    private String itemID;       // Target item ID
    private int quantity;        // Requested quantity (1-1000)
    private int arrivalNumber;   // Sequence number assigned upon arrival
    private String status;       // Status: PENDING, FULFILLED, or REJECTED

    public Request(String requestID, String itemID, int quantity, int arrivalNumber) {
        this.requestID = requestID;
        this.itemID = itemID;
        this.quantity = quantity;
        this.arrivalNumber = arrivalNumber;
        this.status = "PENDING";
    }

    public String getRequestID() { return requestID; }
    public String getItemID() { return itemID; }
    public int getQuantity() { return quantity; }
    public int getArrivalNumber() { return arrivalNumber; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
