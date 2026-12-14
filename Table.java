/**
 * Table.java
 * Represents a physical dining table with capacity, dining zone,
 * live status (AVAILABLE, OCCUPIED, RESERVED), and reservation details.
 */
public class Table {
    public enum Status {
        AVAILABLE,
        OCCUPIED,
        RESERVED
    }

    private String id;
    private String name;
    private int capacity;
    private String zone;
    private Status status;
    private String activeOrderId;

    private String reservedCustomerName;
    private String reservedPhone;
    private int reservedGuests;
    private String reservedTime;
    private String reservedNotes;

    public Table(String id, String name, int capacity, String zone) {
        this.id = id;
        this.name = name;
        this.capacity = capacity;
        this.zone = zone;
        this.status = Status.AVAILABLE;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public int getCapacity() { return capacity; }
    public String getZone() { return zone; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public String getActiveOrderId() { return activeOrderId; }
    public void setActiveOrderId(String activeOrderId) { this.activeOrderId = activeOrderId; }

    public String getReservedCustomerName() { return reservedCustomerName; }

    public void reserve(String customerName, String phone, int guests, String time, String notes) {
        this.status = Status.RESERVED;
        this.reservedCustomerName = customerName;
        this.reservedPhone = phone;
        this.reservedGuests = guests;
        this.reservedTime = time;
        this.reservedNotes = notes;
    }

    public void clearReservation() {
        this.reservedCustomerName = null;
        this.reservedPhone = null;
        this.reservedGuests = 0;
        this.reservedTime = null;
        this.reservedNotes = null;
        if (this.activeOrderId == null) {
            this.status = Status.AVAILABLE;
        }
    }

    public void releaseTable() {
        this.activeOrderId = null;
        clearReservation();
        this.status = Status.AVAILABLE;
    }

    public String toJson() {
        return String.format(
            "{\"id\":\"%s\",\"name\":\"%s\",\"capacity\":%d,\"zone\":\"%s\",\"status\":\"%s\",\"activeOrderId\":%s,\"reservation\":%s}",
            MenuItem.escapeJson(id),
            MenuItem.escapeJson(name),
            capacity,
            MenuItem.escapeJson(zone),
            status.name(),
            activeOrderId == null ? "null" : "\"" + MenuItem.escapeJson(activeOrderId) + "\"",
            reservedCustomerName == null ? "null" : String.format(
                "{\"customerName\":\"%s\",\"phone\":\"%s\",\"guests\":%d,\"time\":\"%s\",\"notes\":\"%s\"}",
                MenuItem.escapeJson(reservedCustomerName),
                MenuItem.escapeJson(reservedPhone),
                reservedGuests,
                MenuItem.escapeJson(reservedTime),
                MenuItem.escapeJson(reservedNotes)
            )
        );
    }
}
