// ============================================================================
// File: Item.java (assignment-v1 baseline - unchanged)
// Description: Represents a pantry item record in the system.
// ============================================================================
public class Item {
    private String id;    // Unique item ID (e.g., R001, O001)
    private String name;  // Item name (1-40 characters)
    private int stock;    // Current available stock (0-1000)

    public Item(String id, String name, int stock) {
        this.id = id;
        this.name = name;
        this.stock = stock;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
}
