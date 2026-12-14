import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Order.java
 * Represents an active dining table or takeaway order along with
 * Kitchen Display System (KDS) status tracking (PENDING -> PREPARING -> READY).
 */
public class Order {
    public enum KdsStatus {
        PENDING,
        PREPARING,
        READY
    }

    public static class OrderItem {
        private String menuItemId;
        private String name;
        private double unitPrice;
        private int quantity;
        private String notes;

        public OrderItem(String menuItemId, String name, double unitPrice, int quantity, String notes) {
            this.menuItemId = menuItemId;
            this.name = name;
            this.unitPrice = unitPrice;
            this.quantity = quantity;
            this.notes = notes == null ? "" : notes;
        }

        public String getMenuItemId() { return menuItemId; }
        public String getName() { return name; }
        public double getUnitPrice() { return unitPrice; }
        public int getQuantity() { return quantity; }
        public void setQuantity(int quantity) { this.quantity = quantity; }
        public String getNotes() { return notes; }

        public double getLineTotal() {
            return unitPrice * quantity;
        }

        public String toJson() {
            return String.format(
                "{\"menuItemId\":\"%s\",\"name\":\"%s\",\"unitPrice\":%.2f,\"quantity\":%d,\"notes\":\"%s\",\"lineTotal\":%.2f}",
                MenuItem.escapeJson(menuItemId),
                MenuItem.escapeJson(name),
                unitPrice,
                quantity,
                MenuItem.escapeJson(notes),
                getLineTotal()
            );
        }
    }

    private String id;
    private String tableId;
    private String tableName;
    private String customerName;
    private KdsStatus kdsStatus;
    private String createdAt;
    private List<OrderItem> items;

    public Order(String id, String tableId, String tableName, String customerName) {
        this.id = id;
        this.tableId = tableId;
        this.tableName = tableName;
        this.customerName = (customerName == null || customerName.isBlank()) ? "Walk-in Guest" : customerName;
        this.kdsStatus = KdsStatus.PENDING;
        this.createdAt = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        this.items = new ArrayList<>();
    }

    public String getId() { return id; }
    public String getTableId() { return tableId; }
    public void setTableId(String tableId) { this.tableId = tableId; }

    public String getTableName() { return tableName; }
    public void setTableName(String tableName) { this.tableName = tableName; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public KdsStatus getKdsStatus() { return kdsStatus; }
    public void setKdsStatus(KdsStatus kdsStatus) { this.kdsStatus = kdsStatus; }

    public String getCreatedAt() { return createdAt; }
    public List<OrderItem> getItems() { return items; }

    public void addOrUpdateItem(MenuItem menuItem, int quantity, String notes) {
        for (OrderItem existing : items) {
            if (existing.getMenuItemId().equals(menuItem.getId())) {
                existing.setQuantity(existing.getQuantity() + quantity);
                this.kdsStatus = KdsStatus.PENDING;
                return;
            }
        }
        items.add(new OrderItem(menuItem.getId(), menuItem.getName(), menuItem.getPrice(), quantity, notes));
        this.kdsStatus = KdsStatus.PENDING;
    }

    public double calculateSubtotal() {
        double sum = 0.0;
        for (OrderItem item : items) {
            sum += item.getLineTotal();
        }
        return sum;
    }

    public String toJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"id\":\"").append(MenuItem.escapeJson(id)).append("\",");
        sb.append("\"tableId\":").append(tableId == null ? "null" : "\"" + MenuItem.escapeJson(tableId) + "\"").append(",");
        sb.append("\"tableName\":\"").append(MenuItem.escapeJson(tableName)).append("\",");
        sb.append("\"customerName\":\"").append(MenuItem.escapeJson(customerName)).append("\",");
        sb.append("\"kdsStatus\":\"").append(kdsStatus.name()).append("\",");
        sb.append("\"createdAt\":\"").append(MenuItem.escapeJson(createdAt)).append("\",");
        sb.append("\"subtotal\":").append(String.format("%.2f", calculateSubtotal())).append(",");
        sb.append("\"items\":[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(items.get(i).toJson());
        }
        sb.append("]}");
        return sb.toString();
    }
}
