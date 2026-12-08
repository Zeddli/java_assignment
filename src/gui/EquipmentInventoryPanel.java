package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ScrollPaneConstants;
import javax.swing.border.Border;

import model.Equipment;
import model.EquipmentCondition;
import service.EquipmentForm;
import service.EquipmentService;
import util.DataException;
import util.ValidationException;


public class EquipmentInventoryPanel extends JPanel{

    private static final Color ERROR_COLOR = new Color(185,0,0);
    private static final Color SUCCESS_COLOR = new Color(0,110,0);
    private static final Color NAVY = new Color(18,56,94);
    private static final Color DELETE_RED = new Color(192,57,43);
    
    private final EquipmentService service = new EquipmentService();

    // Header: title, subtitle, toolbar
    private final JLabel title = new JLabel("Equipment Inventory");
    private final JLabel subTitle = new JLabel("Add,view,search,update and delete martial arts equipment.");

    private final JComboBox<String> categoryFilter = new JComboBox<>(service.getSearchCategories());
    private final HintTextField searchText = new HintTextField("eg. EQP001, Punching Bag",18);
    private final JButton searchButton = new JButton("Search");
    private final JButton showAllButton = new JButton("Show All");

    private final JPanel header = new JPanel();
    private final JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT,10,4));
//Table 
    private final SortableTable table = new SortableTable("ID", "Name", "Category", "Qty", "Condition");
    private final JScrollPane tableScroll = new JScrollPane(table);
    private final JLabel countLabel = new JLabel("No records found.");
    private final JPanel tableArea = new JPanel(new BorderLayout(0,6));

    
//Details form
    private final JLabel detailsTitle = new JLabel("Equipment Details");
    private final JTextField nameField = new JTextField(16);
    private final JComboBox<String> equipmentCategory = new JComboBox<>(service.getCategories());
    private final JTextField quantityField = new JTextField(6);
    private final JTextField minimumStockField = new JTextField(6);
    private final JComboBox<String> conditionField = new JComboBox<>(conditionNames());
    private final JLabel errorLabel = new JLabel(" ");

//buttons
    private final JButton addButton = new JButton("Add");
    private final JButton updateButton = new JButton("Update");
    private final JButton deleteButton = new JButton("Delete");
    private final JButton clearButton = new JButton("Clear");
    private final JButton restockButton = new JButton("Restock");

    private final JPanel formContent = new JPanel();
    private final JPanel detailsForm = new JPanel(new BorderLayout());
    private final JScrollPane detailsScroll = new JScrollPane(detailsForm, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

    private final Border textBorder;
    private final Border comboBorder;

    private String selectedEquipmentId;

    public EquipmentInventoryPanel(){
        super(new BorderLayout(12,8));
        setBorder(BorderFactory.createEmptyBorder(12,14,12,14));
        setBackground(Color.WHITE);

        textBorder = nameField.getBorder();
        comboBorder = equipmentCategory.getBorder();

        title.setForeground(NAVY);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        subTitle.setForeground(Color.DARK_GRAY);
        countLabel.setForeground(Color.DARK_GRAY);
        detailsTitle.setForeground(NAVY);
        detailsTitle.setFont(detailsTitle.getFont().deriveFont(Font.BOLD, 15f));
        errorLabel.setForeground(Color.DARK_GRAY);

        //Toolbar: search, category, buttons
        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT,6,0));
        applyColor(searchButton, NAVY);
        buttonRow.add(searchButton);
        buttonRow.add(showAllButton);
        buttonRow.setOpaque(false);
        
        toolbar.setBackground(Color.WHITE);
        toolbar.add(labelled("Search by ID or Name:", searchText));
        toolbar.add(labelled("Category:", categoryFilter));
        toolbar.add(labelled(" ", buttonRow));

        //Header = title + subtitle + gap + toolbar
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        title.setAlignmentX(LEFT_ALIGNMENT);
        subTitle.setAlignmentX(LEFT_ALIGNMENT);
        toolbar.setAlignmentX(LEFT_ALIGNMENT);
        header.add(title);
        header.add(subTitle);
        header.add(Box.createVerticalStrut(8));
        header.add(toolbar);
        header.setBackground(Color.WHITE);

        
        table.setColumnWidths(70,200,130,50,90);
        tableScroll.getViewport().setBackground(Color.WHITE);
        tableArea.add(tableScroll, BorderLayout.CENTER);
        tableArea.add(countLabel, BorderLayout.SOUTH);
        tableArea.setBackground(Color.WHITE);
        
        buildDetailsForm();
        add(header, BorderLayout.NORTH);
        add(tableArea, BorderLayout.CENTER);
        add(detailsScroll, BorderLayout.EAST);

        searchButton.addActionListener(e -> refresh());
        searchText.addActionListener(e -> refresh());
        showAllButton.addActionListener(e -> {
            searchText.setText("");
            categoryFilter.setSelectedIndex(0);
            refresh();
        });

        addButton.addActionListener(e -> addEquipment());
        updateButton.addActionListener(e -> updateEquipment());
        deleteButton.addActionListener(e -> deleteEquipment());
        clearButton.addActionListener(e -> clearForm());
        restockButton.addActionListener(e -> restockEquipment());

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedEquipment();
            }
        });

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                refresh();
            }
        });

        updateButtonStates();
        refresh();
    }
    //Layout 
    private void buildDetailsForm() {
        formContent.setLayout(new BoxLayout(formContent, BoxLayout.Y_AXIS));
        formContent.setBackground(Color.WHITE);

        JPanel stockRow = new JPanel(new GridLayout(1,2,8,0));
        stockRow.setOpaque(false);
        stockRow.add(labelled("Quantity:", quantityField));
        stockRow.add(labelled("Minimum Stock:", minimumStockField));

        JPanel mainButtons = new JPanel(new GridLayout(1,3,6,0));
        mainButtons.add(addButton);
        mainButtons.add(updateButton);
        mainButtons.add(deleteButton);
        mainButtons.setOpaque(false);

        JPanel clearRow = new JPanel(new GridLayout(1,2,6,0));
        clearRow.add(clearButton);
        clearRow.add(restockButton);
        clearRow.setOpaque(false);

        addToForm(detailsTitle);
        addGap(10);
        addToForm(labelled("Name:", nameField));
        addGap(8);
        addToForm(labelled("Category:", equipmentCategory));
        addGap(8);
        addToForm(stockRow);
        addGap(8);
        addToForm(labelled("Condition:", conditionField));
        addGap(8);
        addToForm(errorLabel);
        addGap(8);
        addToForm(mainButtons);
        addGap(6);
        addToForm(clearRow);

        detailsForm.setBackground(Color.WHITE);
        detailsForm.add(formContent, BorderLayout.NORTH);
        detailsForm.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(205,216,228)),
            BorderFactory.createEmptyBorder(10,12,10,12)
        ));

        detailsScroll.setBorder(null);
        detailsScroll.setPreferredSize(new Dimension(300,0));
        detailsScroll.getVerticalScrollBar().setUnitIncrement(12);
    }

    private void addToForm(JComponent component) {
        component.setAlignmentX(LEFT_ALIGNMENT);
        formContent.add(component);
    }

    private void addGap(int height) {
        formContent.add(Box.createVerticalStrut(height));
    }
    //Label above a control.

    private static JPanel labelled(String text, JComponent component) {
        JPanel block = new JPanel();
        block.setOpaque(false);
        block.setLayout(new BoxLayout(block, BoxLayout.Y_AXIS));
        JLabel label = new JLabel(text);
        label.setAlignmentX(LEFT_ALIGNMENT);
        component.setAlignmentX(LEFT_ALIGNMENT);
        block.add(label);
        block.add(Box.createVerticalStrut(3));
        block.add(component);
        return block;
    }

    private static void applyColor(JButton button, Color color) {
        boolean enabled = button.isEnabled();
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBackground(enabled ? color : Color.LIGHT_GRAY);
        button.setForeground(enabled ? Color.WHITE : Color.DARK_GRAY);
    }

    //Table Loading
    //Searching/ Show All/ reload the table and clear the form

    private void refresh() {
        clearForm();
        reloadTable(null);
    }
    //Reload the table and select idtoSelect if it's in the results.
    private boolean reloadTable(String idToSelect) {
        table.clearRows();
        String category = (String) categoryFilter.getSelectedItem();

        try{
            List<Equipment> items = service.filter(searchText.getText(), category);
            for (Equipment item : items) {
                table.addRow(item.getId(), item.getEquipmentName(), item.getCategory(), item.getQuantity(), item.getEquipmentCondition().getDisplayName());
            }
            int count = items.size();
            countLabel.setForeground(Color.DARK_GRAY);
            countLabel.setText(count == 0 ? "No records found." : count + (count == 1 ? " record shown." : " records shown."));
        } catch (DataException e) {
            countLabel.setForeground(ERROR_COLOR);
            countLabel.setText("We could not read the equipment file: " + e.getMessage());
            return false;
        }
        return selectRowById(idToSelect);
    }

    //Loops over VIEW rows, so it stays conrect even if the table is sorted differently. Selects the row with the given ID, if it exists.
    private boolean selectRowById(String id) {
        if (id == null){
            return false;
        }
        for (int row = 0; row < table.getRowCount(); row++){
            if(id.equals(String.valueOf(table.getValueAt(row, 0)))){
                table.setRowSelectionInterval(row, row);
                table.scrollRectToVisible(table.getCellRect(row,0,true));
                return true;
            }
        }
        return false;
    }

    //After Add, update:Keep the saved row selected and clear filters if they hid it.

    private void reloadAndSelect(String id,String message){
        if(!reloadTable(id)){
            searchText.setText("");
            categoryFilter.setSelectedIndex(0);
            reloadTable(id);
        }
        showSuccess(message);
    }

    private void loadSelectedEquipment() {
        Object idValue = table.selectedValue(0);
        if (idValue == null) {
            return;
        }
        String id = String.valueOf(idValue);
        try {
            Equipment item = service.findById(id);
            if (item == null) {
                clearForm();
                showError("Equipment " + id + " no longer exists.");
                return;
            }

            selectedEquipmentId = item.getId();
            nameField.setText(item.getEquipmentName());
            equipmentCategory.setSelectedItem(item.getCategory());
            quantityField.setText(String.valueOf(item.getQuantity()));
            minimumStockField.setText(String.valueOf(item.getMinimumStock()));
            conditionField.setSelectedItem(item.getEquipmentCondition().getDisplayName());

            resetValidationDisplay();
            updateButtonStates();
        } catch (DataException e) {
            clearForm();
            showError("Data error: " + e.getMessage());
        }
    }
//Add/ Update/Delete states based on whether an equipment is selected.
    private void addEquipment() {
        resetValidationDisplay();
        try{
            Equipment saved = service.add(readForm());
            reloadAndSelect(saved.getId(), "Added " + saved.getId() + "."); 
        } catch(ValidationException e){
            showValidationError(e);
        } catch(DataException e){
            showError("Data error: " + e.getMessage());
        }
    }
    private void updateEquipment(){
        if (selectedEquipmentId == null){
            return;
        }
        resetValidationDisplay();
        try{
            Equipment updated = service.update(selectedEquipmentId, readForm());
            reloadAndSelect(updated.getId(), "Updated " + updated.getId() + ".");
        } catch(ValidationException e){
            showValidationError(e);
        } catch(DataException e){
            showError("Data error: " + e.getMessage());
        }
    }
    private void deleteEquipment(){
        if (selectedEquipmentId == null){
            return;
        }
        String id = selectedEquipmentId;
        Object nameValue = table.selectedValue(1);
        String name = nameValue == null ? "" : String.valueOf(nameValue);
        int choice = JOptionPane.showOptionDialog(this, "Delete \"" + name + "\" (" + id + ")?\n\nThis action cannot be undone.", "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE, null, new Object[]{"Delete", "Cancel"}, "Cancel");
        if (choice != 0){
            return;
        }

        try{
            service.delete(id);
            refresh();
            showSuccess("Deleted " + id + ".");
        } catch(ValidationException e){
            showValidationError(e);
        } catch(DataException e){
            showError("Data error: " + e.getMessage());
        }
    }
    
    private void restockEquipment() {
        if (selectedEquipmentId == null) {
            return;
        }
        try {
            Equipment item = service.findById(selectedEquipmentId);
            if (item == null) {
                clearForm();
                showError("Equipment " + selectedEquipmentId + " no longer exists.");
                return;
            }
            Integer added = RestockDialog.showDialog(this, item);
            if (added == null) {
                return; // User cancelled the dialog
            }
            int newQuantity = item.getQuantity() + added;
            EquipmentForm form = new EquipmentForm(
                item.getEquipmentName(),
                item.getCategory(),
                String.valueOf(newQuantity),
                String.valueOf(item.getMinimumStock()),
                item.getEquipmentCondition().getDisplayName()
            );
            Equipment updated = service.update(item.getId(), form);
            reloadAndSelect(updated.getId(), "Restocked " + updated.getId() + " (+" + added + " units).");
        } catch (ValidationException e) {
            showValidationError(e);
        } catch (DataException e) {
            showError("Data error: " + e.getMessage());
        }
    }

    private EquipmentForm readForm() {
        return new EquipmentForm(
            nameField.getText(),
            (String) equipmentCategory.getSelectedItem(),
            quantityField.getText(),
            minimumStockField.getText(),
            (String) conditionField.getSelectedItem()
        );
    }

    private void clearForm() {
        selectedEquipmentId = null;
        nameField.setText("");
        equipmentCategory.setSelectedIndex(0);
        quantityField.setText("");
        minimumStockField.setText("");
        conditionField.setSelectedIndex(0);

        table.clearSelection();
        resetValidationDisplay();
        updateButtonStates();
    }

    private void updateButtonStates() {
        boolean itemSelected = selectedEquipmentId != null;
        addButton.setEnabled(!itemSelected);
        updateButton.setEnabled(itemSelected);
        deleteButton.setEnabled(itemSelected);
        restockButton.setEnabled(itemSelected);

        applyColor(addButton, NAVY);
        applyColor(updateButton, NAVY);
        applyColor(deleteButton, DELETE_RED);
        applyColor(restockButton, SUCCESS_COLOR);
    }

    //Feedback messages
    private void showValidationError(ValidationException exception) {
        resetValidationDisplay();
        setFeedback(exception.getMessage(), ERROR_COLOR);

        JComponent field = fieldFor(exception.getField());
        if (field != null) {
            field.setBorder(BorderFactory.createLineBorder(ERROR_COLOR, 2));
        }
    }

    private JComponent fieldFor(String fieldName) {
        if (EquipmentForm.NAME.equals(fieldName)){
            return nameField;
        }
        if (EquipmentForm.CATEGORY.equals(fieldName)){
            return equipmentCategory;
        }
        if (EquipmentForm.QUANTITY.equals(fieldName)){
            return quantityField;
        }
        if (EquipmentForm.MINIMUM_STOCK.equals(fieldName)){
            return minimumStockField;
        }
        if (EquipmentForm.CONDITION.equals(fieldName)){
            return conditionField;
        }
        return null;
    }

    private void showError(String message) {
        resetValidationDisplay();
        setFeedback(message, ERROR_COLOR);
    }

    private void showSuccess(String message) {
        resetValidationDisplay();
        setFeedback(message, SUCCESS_COLOR);
    }

    private void setFeedback(String message, Color color) {
        String safe = message == null ? "" : message.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        errorLabel.setForeground(color);
        errorLabel.setText("<html><div style='width: 240px;'>" + safe + "</div></html>");
    }

    private void resetValidationDisplay() {
        errorLabel.setText(" ");
        errorLabel.setForeground(Color.DARK_GRAY);
        nameField.setBorder(textBorder);
        equipmentCategory.setBorder(comboBorder);
        quantityField.setBorder(textBorder);
        minimumStockField.setBorder(textBorder);
        conditionField.setBorder(comboBorder);
    }

    private static String[] conditionNames() {
        EquipmentCondition[] conditions = EquipmentCondition.values();
        String[] names = new String[conditions.length];
        for (int i = 0; i < conditions.length; i++) {
            names[i] = conditions[i].getDisplayName();
        }
        return names;
    }
}