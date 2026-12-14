import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Bill.java
 * Generates itemized tax invoices with GST slabs, optional service charge,
 * equal bill splitting across guests, and payment mode recording.
 */
public class Bill {
    private String invoiceId;
    private String orderId;
    private String tableName;
    private String customerName;
    private String timestamp;
    private List<Order.OrderItem> items;

    private double subtotal;
    private String discountLabel;
    private double discountAmount;
    private double taxRatePercent;
    private double cgstAmount;
    private double sgstAmount;
    private double serviceChargeAmount;
    private double grandTotal;
    private int splitWays;
    private double perPersonShare;
    private String paymentMethod;

    public Bill(
        String invoiceId,
        Order order,
        DiscountPolicy discountPolicy,
        double taxRatePercent,
        boolean includeServiceCharge,
        int splitWays,
        String paymentMethod
    ) {
        this.invoiceId = invoiceId;
        this.orderId = order.getId();
        this.tableName = order.getTableName();
        this.customerName = order.getCustomerName();
        this.timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        this.items = new ArrayList<>(order.getItems());

        this.subtotal = order.calculateSubtotal();
        this.discountLabel = discountPolicy.getLabel();
        this.discountAmount = discountPolicy.calculateDiscount(this.subtotal);

        double taxableAmount = Math.max(0.0, this.subtotal - this.discountAmount);
        this.taxRatePercent = Math.max(0.0, taxRatePercent);
        double totalTax = taxableAmount * (this.taxRatePercent / 100.0);
        this.cgstAmount = Math.round((totalTax / 2.0) * 100.0) / 100.0;
        this.sgstAmount = Math.round((totalTax / 2.0) * 100.0) / 100.0;
        this.serviceChargeAmount = includeServiceCharge ? Math.round((taxableAmount * 0.05) * 100.0) / 100.0 : 0.0;

        this.grandTotal = Math.round(taxableAmount + this.cgstAmount + this.sgstAmount + this.serviceChargeAmount);
        this.splitWays = Math.max(1, splitWays);
        this.perPersonShare = Math.round((this.grandTotal / this.splitWays) * 100.0) / 100.0;
        this.paymentMethod = (paymentMethod == null || paymentMethod.isBlank()) ? "CASH" : paymentMethod.toUpperCase();
    }

    public String getInvoiceId() { return invoiceId; }
    public String getTimestamp() { return timestamp; }
    public String getTableName() { return tableName; }
    public String getCustomerName() { return customerName; }
    public String getPaymentMethod() { return paymentMethod; }
    public double getSubtotal() { return subtotal; }
    public double getDiscountAmount() { return discountAmount; }
    public double getCgstAmount() { return cgstAmount; }
    public double getSgstAmount() { return sgstAmount; }
    public double getServiceChargeAmount() { return serviceChargeAmount; }
    public double getGrandTotal() { return grandTotal; }
    public List<Order.OrderItem> getItems() { return items; }

    public String toJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"invoiceId\":\"").append(MenuItem.escapeJson(invoiceId)).append("\",");
        sb.append("\"orderId\":\"").append(MenuItem.escapeJson(orderId)).append("\",");
        sb.append("\"tableName\":\"").append(MenuItem.escapeJson(tableName)).append("\",");
        sb.append("\"customerName\":\"").append(MenuItem.escapeJson(customerName)).append("\",");
        sb.append("\"timestamp\":\"").append(MenuItem.escapeJson(timestamp)).append("\",");
        sb.append("\"subtotal\":").append(String.format("%.2f", subtotal)).append(",");
        sb.append("\"discountLabel\":\"").append(MenuItem.escapeJson(discountLabel)).append("\",");
        sb.append("\"discountAmount\":").append(String.format("%.2f", discountAmount)).append(",");
        sb.append("\"taxRatePercent\":").append(String.format("%.1f", taxRatePercent)).append(",");
        sb.append("\"cgstAmount\":").append(String.format("%.2f", cgstAmount)).append(",");
        sb.append("\"sgstAmount\":").append(String.format("%.2f", sgstAmount)).append(",");
        sb.append("\"serviceChargeAmount\":").append(String.format("%.2f", serviceChargeAmount)).append(",");
        sb.append("\"grandTotal\":").append(String.format("%.2f", grandTotal)).append(",");
        sb.append("\"splitWays\":").append(splitWays).append(",");
        sb.append("\"perPersonShare\":").append(String.format("%.2f", perPersonShare)).append(",");
        sb.append("\"paymentMethod\":\"").append(MenuItem.escapeJson(paymentMethod)).append("\",");
        sb.append("\"items\":[");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(items.get(i).toJson());
        }
        sb.append("]}");
        return sb.toString();
    }
}
