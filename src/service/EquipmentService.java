package service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import model.Equipment;
import model.EquipmentCondition;
import repository.EquipmentRepository;
import util.ValidationException;

public class EquipmentService {
    private static final String ALL_OPTION= "All";
    private static final String EQUIPMENT_ID_PREFIX = "EQP";
    private static final int EQUIPMENT_ID_DIGITS = 3;

    //fixed list of categories for dropdowns in the GUI, and for validation of user input
    private static final List<String> CATEGORIES = List.of(
        "Mats",
        "Punching bags",
        "Gloves",
        "Uniforms",
        "Protective gear",
        "Pads and targets",
        "Training aids",
        "Other"
    );

    public static final List<String> STOCK_LEVELS = List.of(ALL_OPTION,"OK","LOW");

    private final EquipmentRepository equipmentRepo = new EquipmentRepository();

    //F01: Categories dropdowns
    public String[] getCategories(){
        return CATEGORIES.toArray(new String [0]);
    }

    public String[]getSearchCategories(){
        List<String> options = new ArrayList<>();
        options.add(ALL_OPTION);
        options.addAll(CATEGORIES);
        return options.toArray(new String[0]);
    }
    //F01: LIst, search and filter equipment items
    public List<Equipment> findAll() {
        return equipmentRepo.findAll();
    }

    public Equipment findById(String id){
        if (id == null || id.trim().isEmpty()){
            return null;
        }
        return equipmentRepo.findById(id.trim());
    }
    public List<Equipment> search(String text){
        return filter(text,null);
    }

    public List<Equipment> findByCategory(String category){
        return (filter(null,category));
    }

    public List<Equipment>filter(String text,String category){
        String query = normalizedSearch(text);
        String selectedCategory = category == null ? "" : category.trim();
        boolean anyCategory = selectedCategory.isEmpty() || isAllOption(selectedCategory);

        List<Equipment> result = new ArrayList<>();
        for (Equipment item : findAll()){
            boolean matchesSearch = normalizedSearch(item.getId()).contains(query) ||
                    normalizedSearch(item.getEquipmentName()).contains(query);
            boolean matchesCategory = anyCategory || item.getCategory().equalsIgnoreCase(selectedCategory);
            if (matchesSearch && matchesCategory){
                result.add(item);
            }
        }
        return result;
    }
    // F01: Add, update and delete equipment items

    public Equipment add(EquipmentForm form) throws ValidationException {
        Equipment item = buildEquipment(null,form);
        checkDuplicate(item, null);
        equipmentRepo.add(item);
        return item;
    }
    public Equipment update(String id, EquipmentForm form) throws ValidationException {
        Equipment existing = requireEquipment(id);
        Equipment updated = buildEquipment(existing.getId(),form);
        checkDuplicate(updated, existing.getId());

        if (!equipmentRepo.update(updated)){
            throw new ValidationException("Equipment " + existing.getId() + " no longer exists.");
        }
        return updated;
    }
    public void delete(String id) throws ValidationException{
        Equipment existing = requireEquipment(id);

        if(!equipmentRepo.delete(existing.getId())){
            throw new ValidationException("Equipment " + existing.getId() + " no longer exists.");
        }
    }
// F03: Stock report dropdown
    public String [] getStockLevelOptions(){
        return STOCK_LEVELS.toArray(new String[0]);
    }
    public List<Equipment> filterForStockReport(String idQuery,String nameQuery,String stockLevel){
        String idFilter = normalizedSearch(idQuery);
        String nameFilter = normalizedSearch(nameQuery);
        String levelFilter = stockLevel == null ? "" : stockLevel.trim();
        boolean anyLevel = levelFilter.isEmpty() || isAllOption(levelFilter);

        List<Equipment> result = new ArrayList<>();
        for (Equipment item : findAll()){
            boolean matchesId = normalizedSearch(item.getId()).contains(idFilter);
            boolean matchesName = normalizedSearch(item.getEquipmentName()).contains(nameFilter);
            boolean matchesLevel = anyLevel || item.getStockLevelLabel().equalsIgnoreCase(levelFilter);
            if (matchesId && matchesName && matchesLevel){
                result.add(item);
            }
        }
        return result;
    }
    public StockSummary summarize(List<Equipment> items){
        if (items == null) {
            throw new IllegalArgumentException("Equipment list cannot be null.");
        }
        long totalUnits = 0;
        int lowStockItems = 0;
        for (Equipment item : items){
            totalUnits += item.getQuantity();
            if(item.isLowStock()){
                lowStockItems++;
            }
        }
        return new StockSummary(items.size(),totalUnits, lowStockItems);
    }
    //private validation methods

    private Equipment requireEquipment(String id) throws ValidationException{
        if (id == null || id.trim().isEmpty()){
            throw new ValidationException("Equipment ID is required.");
        }
        Equipment item = findById(id);
        if (item == null){
            throw new ValidationException("Equipment "+ id.trim() + " was not found.");
        }
        return item;
    }

    private Equipment buildEquipment(String existingId, EquipmentForm form) throws ValidationException{
        String name = resolveName(form.getName());
        String category = resolveValidCategory(form.getCategory());
        int quantity = parseStockNumber(form.getQuantity(),EquipmentForm.QUANTITY, "Quantity", Equipment.MAX_QUANTITY);
        int minimumStock = parseStockNumber(form.getMinimumStock(),EquipmentForm.MINIMUM_STOCK, "Minimum stock", Equipment.MAX_MINIMUM_STOCK);
        EquipmentCondition condition = resolveCondition(form.getCondition());
        String id = existingId == null ? nextEquipmentId() : existingId;

        try {
            return new Equipment(id, name, category, quantity, minimumStock, condition, LocalDate.now());
        } catch (IllegalArgumentException e) {
            throw new ValidationException(e.getMessage());
        }
    }
    // check validity of name length and characters
    private static String resolveName(String name) throws ValidationException{
        String cleaned;
        try {
            cleaned = Equipment.validateEquipmentName(name);
        } catch (IllegalArgumentException e) {
            throw new ValidationException(EquipmentForm.NAME, e.getMessage());
        }
        cleaned = cleaned.replaceAll("\\s+", " ");

        if (cleaned.length() < 3){
            throw new ValidationException(EquipmentForm.NAME, "Equipment name must be at least 3 characters.");
        }
        if(!Character.isLetter(cleaned.charAt(0))){
            throw new ValidationException(EquipmentForm.NAME, "Equipment name must start with a letter.");
        }
        if (!cleaned.matches("[A-Za-z0-9\\s\\-()./\u00D7']+")){
            throw new ValidationException(EquipmentForm.NAME, "Equipment name contains invalid characters.");
        }
        if (!cleaned.matches(".*[A-Za-z].*[A-Za-z].*")){
            throw new ValidationException(EquipmentForm.NAME, "Equipment name must contain at least 2 letters.");
        }
        if (cleaned.toLowerCase(Locale.ROOT).matches(".*(.)\\1{3,}.*")){
            throw new ValidationException(EquipmentForm.NAME, "Equipment name cannot contain repeated characters.");
        }
        if (cleaned.length() >= 5 && cleaned.toLowerCase(Locale.ROOT).replace(" ", "").chars().distinct().count() < 3){
            throw new ValidationException(EquipmentForm.NAME, "Please enter a meaningful equipment name.");
        }
        for (String word : cleaned.split("\\s+")) {
            String lettersOnly = word.replaceAll("[^A-Za-z]", "");
            if (lettersOnly.length() >= 6 && !lettersOnly.toLowerCase(Locale.ROOT).matches(".*[aeiouy].*")){
                throw new ValidationException(EquipmentForm.NAME, "Please enter a valid equipment name.");
            }
        }
        return cleaned;
    }
    private static String resolveValidCategory(String category)throws ValidationException{
        rejectReservedCategory(category);
        if (category == null || category.trim().isEmpty()){
            throw new ValidationException(EquipmentForm.CATEGORY, "Choose an equipment category.");
        }
        String trimmedCategory = category.trim();
        for (String validCategory : CATEGORIES){
            if (validCategory.equalsIgnoreCase(trimmedCategory)){
                return validCategory;
            }
        }
        throw new ValidationException(EquipmentForm.CATEGORY, "Category must be one of: " + String.join(", ", CATEGORIES) + ".");
    }
    private static void rejectReservedCategory(String category) throws ValidationException{
        if (isAllOption(category)){
            throw new ValidationException(EquipmentForm.CATEGORY, "Choose a category other than '" + ALL_OPTION + "'.");
        }
    }
    private static int parseStockNumber(String text, String field, String label, int max) throws ValidationException{
        String value = text == null ? "" : text.trim();
        if(!value.matches("[+-]?[0-9]+")){
            throw new ValidationException(field, label + " must be a whole number.");
        }
        String rangeMessage = label + " must be between 0 and " + max + ".";
        int number;
        try {
            number = Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new ValidationException(field,rangeMessage);
        }
        if (number < 0 || number > max) {
            throw new ValidationException(field, rangeMessage);
        }
        return number;
    }
   
    private static EquipmentCondition resolveCondition(String condition) throws ValidationException{
        try{
            return EquipmentCondition.fromString(condition);
        } catch (IllegalArgumentException e) {
            throw new ValidationException(EquipmentForm.CONDITION,e.getMessage());
        }
    }
    
    private String nextEquipmentId() throws ValidationException{
        String id = equipmentRepo.nextId(EQUIPMENT_ID_PREFIX);
        int expectedLength = EQUIPMENT_ID_PREFIX.length() + EQUIPMENT_ID_DIGITS; // "EQP" + 3 digits
        if (id.length() > expectedLength){
            throw new ValidationException(
                "Cannot add equipment: the "+ EQUIPMENT_ID_DIGITS + "-digits equipment ID limit has been reached.");
        }
            return id;
    }
    
    private void checkDuplicate(Equipment candidate, String exceptId)throws ValidationException{
        for (Equipment existing : findAll()){
            if (existing.getId().equals(exceptId)){
                continue;
            }
            boolean sameName = existing.getEquipmentName().equalsIgnoreCase(candidate.getEquipmentName());
            boolean sameCategory = existing.getCategory().equalsIgnoreCase(candidate.getCategory());
            if (sameName && sameCategory){
                throw new ValidationException(EquipmentForm.NAME, "An equipment item with the same name already exists in this category.");
            }
        }
    }
    private static boolean isAllOption(String value){
        return value != null && ALL_OPTION.equalsIgnoreCase(value.trim());
    }
    private static String normalizedSearch(String text){
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
    }
    public static final class StockSummary{
        private final int typesInView;
        private final long totalUnits;
        private final int lowStockItems;

        private StockSummary(int typesInView, long totalUnits, int lowStockItems){
            this.typesInView = typesInView;
            this.totalUnits = totalUnits;
            this.lowStockItems = lowStockItems;
        }
        public int getTypesInView(){
            return typesInView;
        }
        public long getTotalUnits(){
            return totalUnits;
        }
        public int getLowStockItems(){
            return lowStockItems;
        }
    }
}
