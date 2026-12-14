/**
 * MenuItem.java
 * Domain model representing a dish or beverage on the restaurant menu,
 * including stock tracking and JSON serialization for the REST API.
 */
public class MenuItem {
    private String id;
    private String name;
    private String category;
    private double price;
    private boolean veg;
    private int stock;
    private boolean available;

    public MenuItem(String id, String name, String category, double price, boolean veg, int stock) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.price = price;
        this.veg = veg;
        this.stock = Math.max(0, stock);
        this.available = this.stock > 0;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    public boolean isVeg() { return veg; }
    public void setVeg(boolean veg) { this.veg = veg; }

    public int getStock() { return stock; }
    public void setStock(int stock) {
        this.stock = Math.max(0, stock);
        if (this.stock == 0) {
            this.available = false;
        }
    }

    public boolean isAvailable() { return available && stock > 0; }
    public void setAvailable(boolean available) { this.available = available; }

    /**
     * Deducts ordered quantity from stock and auto-marks out of stock at 0.
     */
    public synchronized void deductStock(int quantity) {
        this.stock = Math.max(0, this.stock - quantity);
        if (this.stock == 0) {
            this.available = false;
        }
    }

    public String toJson() {
        return String.format(
            "{\"id\":\"%s\",\"name\":\"%s\",\"category\":\"%s\",\"price\":%.2f,\"veg\":%b,\"stock\":%d,\"available\":%b}",
            escapeJson(id), escapeJson(name), escapeJson(category), price, veg, stock, isAvailable()
        );
    }

    public static String escapeJson(String val) {
        if (val == null) return "";
        return val.replace("\\", "\\\\")
                  .replace("\"", "\\\"")
                  .replace("\n", "\\n")
                  .replace("\r", "");
    }
}
