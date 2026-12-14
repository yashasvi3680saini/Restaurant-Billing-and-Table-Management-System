import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * RestaurantService.java
 * Core thread-safe service layer managing MenuItems, Tables & Reservations,
 * Active Orders, Kitchen Display System (KDS) stages, Table Transfer/Merge,
 * Billing Settlement, and CSV Report generation.
 */
public class RestaurantService {
    private final Map<String, MenuItem> menu = new LinkedHashMap<>();
    private final Map<String, Table> tables = new LinkedHashMap<>();
    private final Map<String, Order> activeOrders = new LinkedHashMap<>();
    private final List<Bill> settledBills = new ArrayList<>();

    private final AtomicInteger menuSeq = new AtomicInteger(110);
    private final AtomicInteger tableSeq = new AtomicInteger(11);
    private final AtomicInteger orderSeq = new AtomicInteger(1001);
    private final AtomicInteger invoiceSeq = new AtomicInteger(5001);

    public RestaurantService() {
        seedInitialData();
    }

    public synchronized void seedInitialData() {
        menu.clear();
        tables.clear();
        activeOrders.clear();
        settledBills.clear();

        addMenuItemInternal(new MenuItem("M101", "Paneer Tikka Platter", "Starters", 280, true, 25));
        addMenuItemInternal(new MenuItem("M102", "Crispy Corn Salt & Pepper", "Starters", 210, true, 30));
        addMenuItemInternal(new MenuItem("M103", "Chicken Malai Kebab", "Starters", 340, false, 20));
        addMenuItemInternal(new MenuItem("M104", "Dal Makhani Royal", "Main Course", 310, true, 35));
        addMenuItemInternal(new MenuItem("M105", "Butter Chicken Classic", "Main Course", 390, false, 22));
        addMenuItemInternal(new MenuItem("M106", "Garlic Butter Naan", "Breads & Rice", 75, true, 80));
        addMenuItemInternal(new MenuItem("M107", "Subz Dum Biryani", "Breads & Rice", 320, true, 18));
        addMenuItemInternal(new MenuItem("M108", "Fresh Lime Soda", "Beverages", 110, true, 50));
        addMenuItemInternal(new MenuItem("M109", "Cold Brew Espresso Tonic", "Beverages", 160, true, 25));
        addMenuItemInternal(new MenuItem("M110", "Sizzling Chocolate Brownie", "Desserts", 220, true, 15));

        for (int i = 1; i <= 10; i++) {
            int cap = (i <= 4) ? 2 : (i <= 8 ? 4 : 6);
            String zone = (i <= 4) ? "Main Hall" : (i <= 7 ? "Window Side" : (i <= 9 ? "Patio / Garden" : "Private Lounge"));
            tables.put("T" + i, new Table("T" + i, "Table " + i, cap, zone));
        }

        tables.get("T3").reserve("Aarav Sharma", "+91 98765 43210", 2, "20:30", "Window table requested");

        Order sampleOrder = createOrUpdateOrder("T2", "Meera Nair", "M101", 1, "Less spicy");
        addItemToOrder(sampleOrder.getId(), "M104", 1, "");
        addItemToOrder(sampleOrder.getId(), "M106", 2, "");
        sampleOrder.setKdsStatus(Order.KdsStatus.PREPARING);
    }

    private void addMenuItemInternal(MenuItem item) {
        menu.put(item.getId(), item);
    }

    public synchronized MenuItem addMenuItem(String name, String category, double price, boolean veg, int stock) {
        String id = "M" + menuSeq.incrementAndGet();
        MenuItem item = new MenuItem(id, name, category, price, veg, stock);
        menu.put(id, item);
        return item;
    }

    public synchronized MenuItem updateMenuItem(String id, String name, String category, double price, boolean veg, int stock, boolean available) {
        MenuItem item = menu.get(id);
        if (item == null) throw new IllegalArgumentException("Menu item not found: " + id);
        item.setName(name);
        item.setCategory(category);
        item.setPrice(price);
        item.setVeg(veg);
        item.setStock(stock);
        item.setAvailable(available);
        return item;
    }

    public synchronized boolean deleteMenuItem(String id) {
        return menu.remove(id) != null;
    }

    public synchronized Table addTable(String name, int capacity, String zone) {
        String id = "T" + tableSeq.getAndIncrement();
        Table table = new Table(id, name, capacity, zone);
        tables.put(id, table);
        return table;
    }

    public synchronized Table reserveTable(String tableId, String customerName, String phone, int guests, String time, String notes) {
        Table table = tables.get(tableId);
        if (table == null) throw new IllegalArgumentException("Table not found: " + tableId);
        if (table.getStatus() == Table.Status.OCCUPIED) {
            throw new IllegalStateException("Cannot reserve an occupied table.");
        }
        table.reserve(customerName, phone, guests, time, notes);
        return table;
    }

    public synchronized Table cancelReservation(String tableId) {
        Table table = tables.get(tableId);
        if (table == null) throw new IllegalArgumentException("Table not found: " + tableId);
        table.clearReservation();
        return table;
    }

    public synchronized Order createOrUpdateOrder(String tableId, String customerName, String menuItemId, int qty, String notes) {
        MenuItem item = menu.get(menuItemId);
        if (item == null || !item.isAvailable() || item.getStock() < qty) {
            throw new IllegalStateException("Menu item unavailable or insufficient stock.");
        }

        Order order = null;
        String resolvedTableName = "Takeaway Counter";

        if (tableId != null && !tableId.isBlank() && !"TAKEAWAY".equalsIgnoreCase(tableId)) {
            Table table = tables.get(tableId);
            if (table == null) throw new IllegalArgumentException("Table not found: " + tableId);
            resolvedTableName = table.getName();

            if (table.getActiveOrderId() != null && activeOrders.containsKey(table.getActiveOrderId())) {
                order = activeOrders.get(table.getActiveOrderId());
            } else {
                String guest = (customerName == null || customerName.isBlank()) && table.getReservedCustomerName() != null
                        ? table.getReservedCustomerName() : customerName;
                String orderId = "ORD-" + orderSeq.getAndIncrement();
                order = new Order(orderId, table.getId(), table.getName(), guest);
                activeOrders.put(orderId, order);
                table.clearReservation();
                table.setStatus(Table.Status.OCCUPIED);
                table.setActiveOrderId(orderId);
            }
        } else {
            String orderId = "ORD-" + orderSeq.getAndIncrement();
            order = new Order(orderId, "TAKEAWAY", resolvedTableName, customerName);
            activeOrders.put(orderId, order);
        }

        item.deductStock(qty);
        order.addOrUpdateItem(item, qty, notes);
        return order;
    }

    public synchronized Order addItemToOrder(String orderId, String menuItemId, int qty, String notes) {
        Order order = activeOrders.get(orderId);
        if (order == null) throw new IllegalArgumentException("Active order not found: " + orderId);
        MenuItem item = menu.get(menuItemId);
        if (item == null || !item.isAvailable() || item.getStock() < qty) {
            throw new IllegalStateException("Menu item unavailable or insufficient stock.");
        }
        item.deductStock(qty);
        order.addOrUpdateItem(item, qty, notes);
        return order;
    }

    public synchronized Order updateKdsStatus(String orderId, String statusStr) {
        Order order = activeOrders.get(orderId);
        if (order == null) throw new IllegalArgumentException("Order not found: " + orderId);
        order.setKdsStatus(Order.KdsStatus.valueOf(statusStr.toUpperCase()));
        return order;
    }

    public synchronized Table transferOrMergeTable(String sourceTableId, String targetTableId) {
        Table source = tables.get(sourceTableId);
        Table target = tables.get(targetTableId);
        if (source == null || target == null) throw new IllegalArgumentException("Invalid source or target table.");
        if (source.getActiveOrderId() == null) throw new IllegalStateException("Source table has no active order.");

        Order sourceOrder = activeOrders.get(source.getActiveOrderId());
        if (target.getActiveOrderId() != null && activeOrders.containsKey(target.getActiveOrderId())) {
            Order targetOrder = activeOrders.get(target.getActiveOrderId());
            for (Order.OrderItem item : sourceOrder.getItems()) {
                MenuItem menuRef = menu.get(item.getMenuItemId());
                if (menuRef != null) {
                    targetOrder.addOrUpdateItem(menuRef, item.getQuantity(), item.getNotes());
                }
            }
            activeOrders.remove(sourceOrder.getId());
        } else {
            sourceOrder.setTableId(target.getId());
            sourceOrder.setTableName(target.getName());
            target.clearReservation();
            target.setStatus(Table.Status.OCCUPIED);
            target.setActiveOrderId(sourceOrder.getId());
        }
        source.releaseTable();
        return target;
    }

    public synchronized Bill settleBill(
        String orderId,
        String discountCode,
        double customDiscountVal,
        double taxRatePercent,
        boolean includeServiceCharge,
        int splitWays,
        String paymentMethod
    ) {
        Order order = activeOrders.get(orderId);
        if (order == null) throw new IllegalArgumentException("Active order not found: " + orderId);

        DiscountPolicy policy = DiscountPolicy.fromCode(discountCode, customDiscountVal);
        String invoiceId = "INV-" + invoiceSeq.getAndIncrement();
        Bill bill = new Bill(invoiceId, order, policy, taxRatePercent, includeServiceCharge, splitWays, paymentMethod);

        settledBills.add(0, bill);
        activeOrders.remove(orderId);

        if (order.getTableId() != null && tables.containsKey(order.getTableId())) {
            tables.get(order.getTableId()).releaseTable();
        }
        return bill;
    }

    public synchronized String exportSalesCsv() {
        StringBuilder csv = new StringBuilder();
        csv.append("InvoiceID,Timestamp,Table,Customer,PaymentMethod,Subtotal,Discount,CGST,SGST,ServiceCharge,GrandTotal\n");
        for (Bill b : settledBills) {
            csv.append(String.format(
                "\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",%.2f,%.2f,%.2f,%.2f,%.2f,%.2f\n",
                b.getInvoiceId(), b.getTimestamp(), b.getTableName(), b.getCustomerName(),
                b.getPaymentMethod(), b.getSubtotal(), b.getDiscountAmount(),
                b.getCgstAmount(), b.getSgstAmount(), b.getServiceChargeAmount(), b.getGrandTotal()
            ));
        }
        return csv.toString();
    }

    public synchronized String getFullStateJson() {
        StringBuilder sb = new StringBuilder("{");

        sb.append("\"menu\":[");
        int i = 0;
        for (MenuItem m : menu.values()) {
            if (i++ > 0) sb.append(",");
            sb.append(m.toJson());
        }
        sb.append("],");

        sb.append("\"tables\":[");
        i = 0;
        for (Table t : tables.values()) {
            if (i++ > 0) sb.append(",");
            sb.append(t.toJson());
        }
        sb.append("],");

        sb.append("\"activeOrders\":[");
        i = 0;
        for (Order o : activeOrders.values()) {
            if (i++ > 0) sb.append(",");
            sb.append(o.toJson());
        }
        sb.append("],");

        sb.append("\"bills\":[");
        for (int j = 0; j < settledBills.size(); j++) {
            if (j > 0) sb.append(",");
            sb.append(settledBills.get(j).toJson());
        }
        sb.append("]}");
        return sb.toString();
    }
}
