package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import model.Equipment;



public class RestockDialog extends JDialog {
    
    private static final Color NAVY = new Color(18, 56, 94);
    private static final Color ERROR_RED = new Color(185,0,0);

    private final Equipment item;
    private final JTextField addUnitsField = new JTextField(10);
    private final JLabel errorLabel = new JLabel(" ");
    private Integer unitsToAdd = null;

    private RestockDialog(Window owner, Equipment item) {
        super(owner, "Quick Restock - " + item.getId(), ModalityType.APPLICATION_MODAL);
        this.item = item;

        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBackground(Color.WHITE);
        content.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JLabel title = new JLabel(item.getId() + " - " + item.getEquipmentName());
        title.setFont(title.getFont().deriveFont(Font.BOLD, 14f));
        title.setForeground(NAVY);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel stockInfo = new JLabel("Current stock: " + item.getQuantity()
                + "   |   Minimum stock: " + item.getMinimumStock());
        stockInfo.setForeground(Color.DARK_GRAY);
        stockInfo.setAlignmentX(LEFT_ALIGNMENT);

        JLabel statusHint = new JLabel();
        statusHint.setAlignmentX(LEFT_ALIGNMENT);
        if (item.isLowStock()) {
            // use maths to calculate the number of units needed to reach minimum stock
            int needed = Math.max(1,item.getMinimumStock() - item.getQuantity());
            statusHint.setText("Status: LOW - add at least " + needed + " unit(s) to restock.");
            statusHint.setForeground(ERROR_RED);

            addUnitsField.setText(String.valueOf(needed));
            addUnitsField.selectAll();
        }else {
            statusHint.setForeground(new Color(0,110,0));
            statusHint.setText("Status: OK - adding extra buffer stock.");
        }

        JPanel inputRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        inputRow.setOpaque(false);
        inputRow.setAlignmentX(LEFT_ALIGNMENT);
        inputRow.add(new JLabel("Units to add:"));
        inputRow.add(addUnitsField);

        errorLabel.setForeground(ERROR_RED);
        errorLabel.setAlignmentX(LEFT_ALIGNMENT);

        JButton confirmButton = new JButton("Confirm Restock");
        confirmButton.setOpaque(true);
        confirmButton.setContentAreaFilled(true);
        confirmButton.setBackground(NAVY);
        confirmButton.setForeground(Color.WHITE);

        JButton cancelButton = new JButton("Cancel");

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.setAlignmentX(LEFT_ALIGNMENT);
        buttons.add(cancelButton);
        buttons.add(confirmButton);

        content.add(title);
        content.add(Box.createVerticalStrut(6));
        content.add(stockInfo);
        content.add(Box.createVerticalStrut(4));
        content.add(statusHint);
        content.add(Box.createVerticalStrut(12));
        content.add(inputRow);
        content.add(Box.createVerticalStrut(6));
        content.add(errorLabel);
        content.add(Box.createVerticalStrut(10));
        content.add(buttons);

        confirmButton.addActionListener(e -> confirm());
        addUnitsField.addActionListener(e -> confirm());
        cancelButton.addActionListener(e -> dispose());

        setLayout(new BorderLayout());
        add(content, BorderLayout.CENTER);
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private void confirm() {
        String text = addUnitsField.getText().trim();
        if (!text.matches("[0-9]+")) {
            errorLabel.setText("Enter a whole number greater than 0.");
            return;
        }

        int added;
        try {
            added = Integer.parseInt(text);
        } catch (NumberFormatException e) {
            errorLabel.setText("Number is too large.");
            return;
        }

        if (added <= 0) {
            errorLabel.setText("Units to add must be at least 1.");
            return;
        }
        if ((long) item.getQuantity() + added > Equipment.MAX_QUANTITY) {
            errorLabel.setText("Total stock cannot exceed " + Equipment.MAX_QUANTITY + ".");
            return;
        }

        unitsToAdd = added;
        dispose();
    }

    public static Integer showDialog(Component parent, Equipment item) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        RestockDialog dialog = new RestockDialog(owner, item);
        dialog.setVisible(true);
        return dialog.unitsToAdd;
    }
}

    
    

