/**
 * DiscountPolicy.java
 * Encapsulates promotional, loyalty, custom percentage, and flat discount calculations.
 */
public class DiscountPolicy {
    public enum PolicyType {
        NONE,
        WELCOME10,
        FESTIVE20,
        LOYALTY15,
        CUSTOM_PERCENT,
        CUSTOM_FLAT
    }

    private final PolicyType type;
    private final double customValue;

    public DiscountPolicy(PolicyType type, double customValue) {
        this.type = type == null ? PolicyType.NONE : type;
        this.customValue = Math.max(0.0, customValue);
    }

    public static DiscountPolicy fromCode(String code, double customValue) {
        if (code == null || code.isBlank()) {
            return new DiscountPolicy(PolicyType.NONE, 0.0);
        }
        try {
            return new DiscountPolicy(PolicyType.valueOf(code.trim().toUpperCase()), customValue);
        } catch (IllegalArgumentException ex) {
            return new DiscountPolicy(PolicyType.NONE, 0.0);
        }
    }

    public String getLabel() {
        switch (type) {
            case WELCOME10: return "Welcome Offer (10%)";
            case FESTIVE20: return "Festive Special (20%)";
            case LOYALTY15: return "Loyalty Member (15%)";
            case CUSTOM_PERCENT: return String.format("Custom Discount (%.0f%%)", customValue);
            case CUSTOM_FLAT: return "Flat Discount";
            default: return "No Discount";
        }
    }

    public double calculateDiscount(double subtotal) {
        if (subtotal <= 0) return 0.0;
        double discount = 0.0;
        switch (type) {
            case WELCOME10:
                discount = subtotal * 0.10;
                break;
            case FESTIVE20:
                discount = subtotal * 0.20;
                break;
            case LOYALTY15:
                discount = subtotal * 0.15;
                break;
            case CUSTOM_PERCENT:
                discount = subtotal * (Math.min(100.0, customValue) / 100.0);
                break;
            case CUSTOM_FLAT:
                discount = Math.min(subtotal, customValue);
                break;
            default:
                discount = 0.0;
        }
        return Math.round(discount * 100.0) / 100.0;
    }
}
