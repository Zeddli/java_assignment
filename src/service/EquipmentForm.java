package service;

public final class EquipmentForm {
    public static final String NAME = "name";
    public static final String CATEGORY = "category";
    public static final String QUANTITY = "quantity";
    public static final String MINIMUM_STOCK = "minimumStock";
    public static final String CONDITION = "condition";

    private final String name;
    private final String category;
    private final String quantity;
    private final String minimumStock;
    private final String condition;

    public EquipmentForm(String name, String category, String quantity, String minimumStock, String condition) {
        this.name = trim(name);
        this.category = trim(category);
        this.quantity = trim(quantity);
        this.minimumStock = trim(minimumStock);
        this.condition = trim(condition);
    }
    private static String trim(String value){
        return value == null ? "" : value.trim();
    }
    public String getName() { return (name); }
    public String getCategory() { return (category); }
    public String getQuantity() { return quantity; }
    public String getMinimumStock() { return minimumStock; }
    public String getCondition() { return condition; }

}
