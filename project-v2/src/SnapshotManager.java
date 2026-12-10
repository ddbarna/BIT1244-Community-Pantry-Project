// ============================================================================
// File: SnapshotManager.java (New in project-v2)
// Description: Saves and loads full pantry state using a plain-text CSV format.
//              Validates all records before replacing live state.
// ============================================================================
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class SnapshotManager {

    public static class SnapshotData {
        public final Map<String, Item> items;
        public final List<Request> history;
        public final Set<String> requestIds;
        public final int nextArrival;

        public SnapshotData(Map<String, Item> items, List<Request> history, Set<String> requestIds, int nextArrival) {
            this.items = items;
            this.history = history;
            this.requestIds = requestIds;
            this.nextArrival = nextArrival;
        }
    }

    public static void save(Path filePath, Map<String, Item> items, List<Request> history) throws IOException {
        if (filePath.getParent() != null) {
            Files.createDirectories(filePath.getParent());
        }
        try (BufferedWriter writer = Files.newBufferedWriter(filePath, StandardCharsets.UTF_8)) {
            writer.write("# Community Pantry Snapshot CSV v2");
            writer.newLine();
            writer.write("RECORD_TYPE,ID,FIELD2,FIELD3,ARRIVAL,PRIORITY,STATUS");
            writer.newLine();

            for (Item item : items.values()) {
                writer.write("ITEM,"
                        + escapeCsv(item.getId()) + ","
                        + escapeCsv(item.getName()) + ","
                        + item.getStock());
                writer.newLine();
            }

            for (Request req : history) {
                writer.write("REQUEST,"
                        + escapeCsv(req.getRequestID()) + ","
                        + escapeCsv(req.getItemID()) + ","
                        + req.getQuantity() + ","
                        + req.getArrivalNumber() + ","
                        + req.getPriority() + ","
                        + escapeCsv(req.getStatus()));
                writer.newLine();
            }
        }
    }

    public static SnapshotData load(Path filePath) throws IOException {
        if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            throw new IOException("Snapshot file not found: " + filePath);
        }

        Map<String, Item> tempItems = new HashMap<>();
        List<Request> tempHistory = new ArrayList<>();
        Set<String> tempRequestIds = new HashSet<>();
        Set<Integer> usedArrivals = new HashSet<>();
        int maxArrival = 0;
        boolean hasHeader = false;

        try (BufferedReader reader = Files.newBufferedReader(filePath, StandardCharsets.UTF_8)) {
            String line;
            int lineNum = 0;
            while ((line = reader.readLine()) != null) {
                lineNum++;
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }

                List<String> cols = parseCsvLine(line);
                if (cols.isEmpty()) {
                    throw new IOException("Line " + lineNum + ": Empty or malformed CSV row.");
                }

                String type = cols.get(0).trim().toUpperCase();
                if (type.equals("RECORD_TYPE")) {
                    hasHeader = true;
                    continue;
                }

                if (type.equals("ITEM")) {
                    if (cols.size() != 4) {
                        throw new IOException("Line " + lineNum + ": ITEM row must have 4 columns.");
                    }
                    String itemId = cols.get(1).trim().toUpperCase();
                    String name = cols.get(2).trim();
                    if (!itemId.matches("^[A-Z][0-9]{3}$")) {
                        throw new IOException("Line " + lineNum + ": Invalid Item ID '" + itemId + "'.");
                    }
                    if (tempItems.containsKey(itemId)) {
                        throw new IOException("Line " + lineNum + ": Duplicate Item ID '" + itemId + "'.");
                    }
                    if (name.length() < 1 || name.length() > 40) {
                        throw new IOException("Line " + lineNum + ": Invalid item name length for '" + itemId + "'.");
                    }
                    int stock = parseIntRange(cols.get(3).trim(), 0, 1000, "Line " + lineNum + ": Invalid stock");
                    tempItems.put(itemId, new Item(itemId, name, stock));
                } else if (type.equals("REQUEST")) {
                    if (cols.size() != 7) {
                        throw new IOException("Line " + lineNum + ": REQUEST row must have 7 columns.");
                    }
                    String reqId = cols.get(1).trim().toUpperCase();
                    String itemId = cols.get(2).trim().toUpperCase();
                    if (!reqId.matches("^Q[0-9]{3}$")) {
                        throw new IOException("Line " + lineNum + ": Invalid Request ID '" + reqId + "'.");
                    }
                    if (tempRequestIds.contains(reqId)) {
                        throw new IOException("Line " + lineNum + ": Duplicate Request ID '" + reqId + "'.");
                    }
                    if (!tempItems.containsKey(itemId)) {
                        throw new IOException("Line " + lineNum + ": Unknown Item ID '" + itemId + "' in request '" + reqId + "'.");
                    }

                    int qty = parseIntRange(cols.get(3).trim(), 1, 1000, "Line " + lineNum + ": Invalid quantity");
                    int arrival = parseIntRange(cols.get(4).trim(), 1, Integer.MAX_VALUE, "Line " + lineNum + ": Invalid arrival number");
                    if (usedArrivals.contains(arrival)) {
                        throw new IOException("Line " + lineNum + ": Duplicate arrival number " + arrival + ".");
                    }
                    int priority = parseIntRange(cols.get(5).trim(), 1, 3, "Line " + lineNum + ": Invalid priority");
                    String status = cols.get(6).trim().toUpperCase();
                    if (!status.equals("PENDING") && !status.equals("FULFILLED") && !status.equals("REJECTED")) {
                        throw new IOException("Line " + lineNum + ": Invalid status '" + status + "'.");
                    }

                    usedArrivals.add(arrival);
                    if (arrival > maxArrival) {
                        maxArrival = arrival;
                    }
                    tempRequestIds.add(reqId);
                    tempHistory.add(new Request(reqId, itemId, qty, arrival, priority, status));
                } else {
                    throw new IOException("Line " + lineNum + ": Unknown record type '" + type + "'.");
                }
            }
        }

        if (!hasHeader && tempItems.isEmpty() && tempHistory.isEmpty()) {
            throw new IOException("Snapshot file is empty or invalid.");
        }

        return new SnapshotData(tempItems, tempHistory, tempRequestIds, maxArrival + 1);
    }

    private static int parseIntRange(String raw, int min, int max, String errPrefix) throws IOException {
        try {
            int val = Integer.parseInt(raw);
            if (val < min || val > max) {
                throw new IOException(errPrefix + " (" + val + " out of range " + min + "-" + max + ").");
            }
            return val;
        } catch (NumberFormatException e) {
            throw new IOException(errPrefix + " ('" + raw + "' is not an integer).");
        }
    }

    private static String escapeCsv(String value) {
        if (value.contains(",") || value.contains("\"")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    private static List<String> parseCsvLine(String line) throws IOException {
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(ch);
                }
            } else {
                if (ch == '"') {
                    inQuotes = true;
                } else if (ch == ',') {
                    fields.add(current.toString());
                    current.setLength(0);
                } else {
                    current.append(ch);
                }
            }
        }

        if (inQuotes) {
            throw new IOException("Unclosed quote in CSV line.");
        }
        fields.add(current.toString());
        return fields;
    }
}
