package gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.datatransfer.StringSelection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import model.Equipment;
import model.EquipmentCondition;

public class RestockOrderDialog extends JDialog{
    private static final Color NAVY = new Color(18, 56, 94);
    private static final Color SUCCESS_GREEN = new Color(0, 110, 0);

    private RestockOrderDialog(Window owner, List<Equipment> allEquipment) {
        super(owner, "Equipment Shopping List", ModalityType.APPLICATION_MODAL);

        List<Equipment> urgentItems = new ArrayList<>();
        for (Equipment item : allEquipment) {
            boolean isLow = item.isLowStock();
            boolean isDamaged = item.getEquipmentCondition() == EquipmentCondition.DAMAGED;
            if (isLow || isDamaged) {
                urgentItems.add(item);
            }
        }

        String slipText = buildOrderSlip(urgentItems);

        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBackground(Color.WHITE);
        root.setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        // Top header
        JPanel top = new JPanel(new BorderLayout(0, 4));
        top.setOpaque(false);

        JLabel title = new JLabel("Items to Restock or Replace");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 16f));
        title.setForeground(NAVY);

        JLabel subtitle = new JLabel(urgentItems.isEmpty()
                ? "Everything is well-stocked and in good condition."
                : urgentItems.size() + " item(s) need attention.Click 'Copy List' to send to your manager or supplier.");
        subtitle.setForeground(Color.DARK_GRAY);

        top.add(title, BorderLayout.NORTH);
        top.add(subtitle, BorderLayout.SOUTH);

        // Order slip preview area
        JTextArea slipArea = new JTextArea(slipText);
        slipArea.setEditable(false);
        slipArea.setFont(new Font("SansSerif", Font.PLAIN, 13));
        slipArea.setLineWrap(true);
        slipArea.setWrapStyleWord(true);
        slipArea.setBackground(new Color(248, 250, 252));
        slipArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        slipArea.setCaretPosition(0);

        JScrollPane scroll = new JScrollPane(slipArea);
        scroll.setPreferredSize(new Dimension(560, 290));

        // Bottom bar: status feedback + Copy + Close
        JLabel statusLabel = new JLabel(" ");
        statusLabel.setForeground(SUCCESS_GREEN);

        JButton copyButton = new JButton("Copy List");
        copyButton.setOpaque(true);
        copyButton.setContentAreaFilled(true);
        copyButton.setBackground(NAVY);
        copyButton.setForeground(Color.WHITE);
        copyButton.setEnabled(!urgentItems.isEmpty());

        JButton closeButton = new JButton("Done");

        copyButton.addActionListener(e -> {
            StringSelection selection = new StringSelection(slipText);
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(selection, null);
            statusLabel.setText("Copied! Ready to paste into email or WhatsApp.");
        });
        closeButton.addActionListener(e -> dispose());

        JPanel buttonGroup = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttonGroup.setOpaque(false);
        buttonGroup.add(copyButton);
        buttonGroup.add(closeButton);

        JPanel bottom = new JPanel(new BorderLayout(8, 0));
        bottom.setOpaque(false);
        bottom.add(statusLabel, BorderLayout.WEST);
        bottom.add(buttonGroup, BorderLayout.EAST);

        root.add(top, BorderLayout.NORTH);
        root.add(scroll, BorderLayout.CENTER);
        root.add(bottom, BorderLayout.SOUTH);

        setContentPane(root);
        pack();
        setLocationRelativeTo(owner);
    }

    private static String buildOrderSlip(List<Equipment> urgentItems) {
        StringBuilder sb = new StringBuilder();
        sb.append("==========================================================\n");
        sb.append("  SDAMS - SELF DEFENCE ACADEMY \n");
        sb.append("  Equipment Shopping List\n");
        sb.append("  Date: ").append(LocalDate.now()).append("\n");
        sb.append("---------------------------------------------------------\n\n");

        if (urgentItems.isEmpty()) {
            sb.append("All equipment is currently well-stocked and in good condition.\n");
            sb.append("Nothing needs to be bought or replaced right now.\n");
            return sb.toString();
        }

        int totalRecommendedUnits = 0;
        int index = 1;
        for (Equipment item : urgentItems) {
            boolean isLow = item.isLowStock();
            boolean isDamaged = item.getEquipmentCondition() == EquipmentCondition.DAMAGED;

            String reason;
            if (isLow && isDamaged) {
                reason = "LOW STOCK & DAMAGED";
            } else if (isLow) {
                reason = "LOW STOCK";
            } else {
                reason = "DAMAGED (needs replacement)";
            }

            int orderQty = calculateOrderQty(item, isLow);
            totalRecommendedUnits += orderQty;

            sb.append(index++).append(". ")
              .append(item.getId()).append(" - ").append(item.getEquipmentName())
              .append(" - ").append(item.getCategory()).append("\n");
            sb.append("   Current Qty: ").append(item.getQuantity())
              .append("  |  Minimum needed: ").append(item.getMinimumStock())
              .append("  |  Condition: ").append(item.getEquipmentCondition().getDisplayName()).append("\n");
            sb.append("   Reason: ").append(reason)
              .append("  -->  Suggested Units to buy: ").append(orderQty).append(" units\n\n");
        }

        sb.append("----------------------------------------------------------\n");
        sb.append("Items needing attention:       ").append(urgentItems.size()).append("\n");
        sb.append("Suggested total to buy:   ").append(totalRecommendedUnits).append("\n");
        sb.append("==========================================================\n");
        return sb.toString();
    }

    // for DAMAGED items that aren't low, suggests replacing half of minStock (at least 1).
    private static int calculateOrderQty(Equipment item, boolean isLow) {
        if (isLow) {
            int deficit = Math.max(1, item.getMinimumStock() - item.getQuantity());
            int safetyBuffer = Math.max(5, item.getMinimumStock() / 5);
            return deficit + safetyBuffer;
        }
        return Math.max(1, item.getMinimumStock() / 2);
    }

    public static void showDialog(Component parent, List<Equipment> allEquipment) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        RestockOrderDialog dialog = new RestockOrderDialog(owner, allEquipment);
        dialog.setVisible(true);
    }
}


