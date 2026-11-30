package model;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
public final class Equipment implements Storable{
    public static final int MAX_QUANTITY = 100000;
    public static final int MAX_MINIMUM_STOCK = 100000;
    private final String equipmentId;
    private String equipmentName;
    private String category;
    private int quantity;
    private int minimumStock;
    private EquipmentCondition equipmentCondition;
    private LocalDate updatedAt;

    public Equipment(String equipmentId, String equipmentName, String category, int quantity, int minimumStock, EquipmentCondition equipmentCondition, LocalDate updatedAt) {
        if(equipmentId == null)
        {
            throw new IllegalArgumentException("Equipment ID cannot be null");
        }
        equipmentId = equipmentId.trim();
        if (!equipmentId.matches("^EQP\\d{3}$")) {
            throw new IllegalArgumentException("Equipment ID must start with 'EQP' followed by exactly three digits.(eg. EQP001)");
        }
        this.equipmentId = equipmentId;
        this.equipmentName = validateEquipmentName(equipmentName);
        this.category = setCategory(category);
        this.quantity = setQuantity(quantity);
        this.minimumStock = setMinimumStock(minimumStock);
        this.equipmentCondition = setEquipmentCondition(equipmentCondition);
        this.updatedAt = setUpdatedAt(updatedAt);
    }
    public static String validateEquipmentName(String equipmentName) {
        if (equipmentName == null) {
            throw new IllegalArgumentException("Equipment name cannot be null");
        }
        String cleanedName = equipmentName.trim();
        if (cleanedName.isEmpty()) {
            throw new IllegalArgumentException("Equipment name cannot be empty");
        }
        if (cleanedName.contains("|")) {
            throw new IllegalArgumentException("Equipment name cannot contain the '|' character.");
        }
        if (cleanedName.contains("\n") || cleanedName.contains("\r")) {
            throw new IllegalArgumentException("Equipment name cannot contain newline characters.");
        }
        if (cleanedName.length() > 50) {
            throw new IllegalArgumentException("Equipment name cannot exceed 50 characters.");
        }
        return cleanedName;
    }
    
        
    private String setCategory(String category) {
        if (category == null) {
            throw new IllegalArgumentException("Category cannot be null");
        }
        String cleanedCategory = category.trim();
        if (cleanedCategory.isEmpty()) {
            throw new IllegalArgumentException("Category cannot be empty");
        }
        if (cleanedCategory.contains("|")) {
            throw new IllegalArgumentException("Category cannot contain the '|' character.");
        }
        if (cleanedCategory.contains("\n") || cleanedCategory.contains("\r")) {
            throw new IllegalArgumentException("Category cannot contain newline characters.");
        }
        return cleanedCategory;
    }
    
    private int setQuantity(int quantity) {
        if (quantity < 0 || quantity > MAX_QUANTITY) {
            throw new IllegalArgumentException("Quantity must be a non-negative integer and cannot exceed " + MAX_QUANTITY + ".");
        }
        return quantity;
    }
    

    private int setMinimumStock(int minimumStock){
        if (minimumStock < 0 || minimumStock > MAX_MINIMUM_STOCK) {
            throw new IllegalArgumentException("Minimum stock must be a non-negative integer and cannot exceed " + MAX_MINIMUM_STOCK + ".");
        }
        return minimumStock;
    }
    

    private EquipmentCondition setEquipmentCondition(EquipmentCondition equipmentCondition) {
        if (equipmentCondition == null) {
            throw new IllegalArgumentException("Equipment condition cannot be null");
        }
        return equipmentCondition;
    }
    private LocalDate setUpdatedAt(LocalDate updatedAt){
        if (updatedAt == null){
            throw new IllegalArgumentException("Updated date cannot be null.");
        }
        return updatedAt;
    }

    public void updateDetails(String equipmentName, String category, int quantity, int minimumStock, EquipmentCondition equipmentCondition) {
        String equipmentName1 = validateEquipmentName(equipmentName);
        String category1 = this.setCategory(category);
        int quantity1 = this.setQuantity(quantity);
        int minimumStock1 = this.setMinimumStock(minimumStock);
        EquipmentCondition equipmentCondition1 = this.setEquipmentCondition(equipmentCondition);
        this.equipmentName = equipmentName1;
        this.category = category1;
        this.quantity = quantity1;
        this.minimumStock = minimumStock1;
        this.equipmentCondition = equipmentCondition1;
        this.updatedAt = LocalDate.now();

    }
    public boolean isLowStock(){
        return this.quantity <= this.minimumStock;
    }
    public String getStockLevelLabel(){
        if (isLowStock()) {
            return "LOW";
        } else {
            return "OK";
        }
    }

    public String getEquipmentId(){
        return this.equipmentId;
    }
    @Override 
    public String getId(){
        return getEquipmentId();
    }

    public String getEquipmentName(){
        return this.equipmentName;
    }

    public String getCategory(){
        return this.category;
    }

    public int getQuantity(){
        return this.quantity;
    }

    public int getMinimumStock(){
        return this.minimumStock;
    }
    
    public EquipmentCondition getEquipmentCondition(){
        return this.equipmentCondition;
    }

    public LocalDate getUpdatedAt(){
        return updatedAt;
    }

    public static Equipment fromFileString(String fileString) {
        if (fileString == null) {
            throw new IllegalArgumentException("Input string cannot be null.");
        }
        if (fileString.trim().isEmpty()) {
            throw new IllegalArgumentException("Input string cannot be empty.");
        }
        return fromFields(fileString.split("\\|", -1));    
    }
    public static Equipment fromFields(String[]parts){
        if (parts == null) {
            throw new IllegalArgumentException("Input array cannot be null.");
        }
        if (parts.length != 7) {
            throw new IllegalArgumentException("Invalid file string format.Expected 7 parts but got " + parts.length);
        }
        
        try {
            int quantity = Integer.parseInt(parts[3].trim());
            int minimumStock = Integer.parseInt(parts[4].trim());
            return new Equipment(parts[0], parts[1], parts[2], quantity, minimumStock, EquipmentCondition.fromString(parts[5]), LocalDate.parse(parts[6].trim()));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Quantity and minimum stock must be valid integers.", e);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Updated date must be in the format YYYY-MM-DD.", e);
        }
    }

    public String toFileString() {
        return equipmentId + "|" + equipmentName + "|" + category + "|" + quantity + "|" + minimumStock + "|" + equipmentCondition.getDisplayName() + "|" + updatedAt;
    }
    public String toLine() {
        return toFileString();
    }
}
        
 

