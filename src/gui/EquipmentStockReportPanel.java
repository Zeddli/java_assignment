package gui;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.List;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;


import javax.swing.border.TitledBorder;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;

import model.Equipment;
import model.EquipmentCondition;
import service.EquipmentService;
import util.DataException;

public class EquipmentStockReportPanel extends JPanel {
    private static final Color NAVY = new Color(18, 56, 94);
    private static final Color ERROR_RED = new Color(185, 0, 0);

    private final EquipmentService service = new EquipmentService();
    private List<Equipment> currentItems = new ArrayList<>();
    
    private final HintTextField idFilter = new HintTextField("eg. EQP001", 6);
    private final HintTextField nameFilter = new HintTextField("eg. Laptop", 9);
    private final JComboBox<String> stockLevelFilter = new JComboBox<>(service.getStockLevelOptions());
    private final SortableTable table = new SortableTable("Equipment ID", "Name", "Category", "In stock", "Minimum", "Stock level");
    
    private final JLabel typesInView = new JLabel("-");
    private final JLabel totalUnits = new JLabel ("-");
    private final JLabel atOrBelowMinimum = new JLabel("-");
    private final JLabel errorLabel = new JLabel(" ");

    //ConditionaChart
    private final ConditionChart conditionChart = new ConditionChart();

// EquipmentStockReportPanel constructor
    public EquipmentStockReportPanel() {
        super(new BorderLayout(0, 8));
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
// Header
        JLabel title = new JLabel("Equipment Inventory Stock Reports");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        setBackground(Color.WHITE);
        title.setForeground(NAVY);
        title.setAlignmentX(LEFT_ALIGNMENT);

        JLabel subtitle =  new JLabel("View and search stock levels summaries(read-only)");
        subtitle.setForeground(Color.DARK_GRAY);
        subtitle.setAlignmentX(LEFT_ALIGNMENT);

        JButton searchButton = new JButton("Search");
        searchButton.setContentAreaFilled(true);
        searchButton.setOpaque(true);
        searchButton.setBackground(NAVY);
        searchButton.setForeground(Color.WHITE);

        JButton resetButton = new JButton("Reset");
        JButton exportButton = new JButton("Export CSV");
        JButton orderSlipButton = new JButton("Restock Slip");

       

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttons.add(searchButton);
        buttons.add(resetButton);
        buttons.add(exportButton);
        buttons.add(orderSlipButton);
        buttons.setOpaque(false);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        toolbar.setBackground(Color.WHITE);
        toolbar.setAlignmentX(LEFT_ALIGNMENT);
        toolbar.add(labelled("Equipment ID:", idFilter));
        toolbar.add(labelled("Equipment Name:", nameFilter));
        toolbar.add(labelled("Stock Level:", stockLevelFilter));
        toolbar.add(labelled(" ", buttons));

        JPanel cards = new JPanel(new GridLayout(1, 3, 8, 0));
        cards.add(summaryCard("Equipment items in view", typesInView));
        cards.add(summaryCard("Total units", totalUnits));
        cards.add(summaryCard("Items below minimum", atOrBelowMinimum));
        cards.setOpaque(false);

        JPanel header = new JPanel();
        header.setBackground(Color.WHITE);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        addAligned(header,title);
        addAligned(header,subtitle);
        addAligned(header, Box.createVerticalStrut(8));
        addAligned(header, toolbar);
        addAligned(header, Box.createVerticalStrut(8));
        addAligned(header, cards);

        table.setColumnWidths(100,190,130,75,75,90);
        table.getColumnModel().getColumn(5).setCellRenderer(new StockLevelRenderer());

        errorLabel.setForeground(ERROR_RED);

        JPanel reportBody = new JPanel(new BorderLayout(0,8));
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.getViewport().setBackground(Color.WHITE);
        reportBody.add(tableScroll, BorderLayout.CENTER);
        reportBody.add(conditionChart, BorderLayout.SOUTH);
        reportBody.setOpaque(false);

        add(header,BorderLayout.NORTH);
        add(reportBody, BorderLayout.CENTER);
        add(errorLabel, BorderLayout.SOUTH);

        searchButton.addActionListener(e -> refresh());
        idFilter.addActionListener(e -> refresh());
        nameFilter.addActionListener(e -> refresh());
        resetButton.addActionListener(e -> {
            idFilter.setText("");
            nameFilter.setText("");
            stockLevelFilter.setSelectedIndex(0);
            refresh();
        });
        exportButton.addActionListener(e -> exportCsv());

        orderSlipButton.addActionListener(e -> {
            try {
                RestockOrderDialog.showDialog(this, service.findAll());
            } catch (DataException ex) {
                errorLabel.setForeground(ERROR_RED);
                errorLabel.setText("Could not generate restock order slip: " + ex.getMessage());
            }
        });

        addComponentListener(new ComponentAdapter(){
            @Override 
            public void componentShown(ComponentEvent e){
                refresh();
            }
        });
        refresh();
    }
    private void refresh(){
        List<Equipment> items;
        try {
            items = service.filterForStockReport(idFilter.getText(), nameFilter.getText(), (String) stockLevelFilter.getSelectedItem());
            currentItems = items;
        }catch(DataException e){
            errorLabel.setText("Could not refresh the stock report: " + e.getMessage());
            return;
        }

        int good = 0;
        int fair = 0;
        int damaged = 0;
        for (Equipment item : items){
            if (item.getEquipmentCondition() == EquipmentCondition.GOOD){
                good ++;
            } else if (item.getEquipmentCondition() == EquipmentCondition.FAIR) {
                fair ++;
            } else if (item.getEquipmentCondition() == EquipmentCondition.DAMAGED) {
                damaged ++;
            }
        }
        conditionChart.setCounts(good,fair,damaged);

        table.clearRows();
        for(Equipment item : items){
            table.addRow(
                item.getId(),
                item.getEquipmentName(),
                item.getCategory(),
                item.getQuantity(),
                item.getMinimumStock(),
                item.getStockLevelLabel());
        }

        EquipmentService.StockSummary summary = service.summarize(items);
        typesInView.setText(String.valueOf(summary.getTypesInView()));
        totalUnits.setText(String.valueOf(summary.getTotalUnits()));
        atOrBelowMinimum.setText(String.valueOf(summary.getLowStockItems()));

        errorLabel.setForeground(Color.DARK_GRAY);
        errorLabel.setText(" ");
    }
    private static void addAligned(JPanel panel, Component component){
        if (component instanceof JComponent){
            ((JComponent) component).setAlignmentX(LEFT_ALIGNMENT);
        }
        panel.add(component);
    }

    private static JPanel labelled(String text, JComponent control){
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JLabel label = new JLabel(text);
        label.setLabelFor(control);
        label.setAlignmentX(LEFT_ALIGNMENT);
        control.setAlignmentX(LEFT_ALIGNMENT);

        panel.add(label);
        panel.add(Box.createVerticalStrut(3));
        panel.add(control);
        return panel;
    }

    private static JPanel summaryCard(String title, JLabel value){

        JPanel card = new JPanel(new BorderLayout(0,4));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(205,216,228)),BorderFactory.createEmptyBorder(8,10,8,10)));
        value.setForeground(NAVY);

        value.setFont(value.getFont().deriveFont(Font.BOLD,20f));
        card.add(new JLabel(title), BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }
    private static class StockLevelRenderer extends DefaultTableCellRenderer {
        @Override 
        public Component getTableCellRendererComponent(
            JTable table, Object value, boolean selected,
            boolean focused, int row, int column) {
                super.getTableCellRendererComponent(table, value, selected, focused, row, column);

                boolean low = "LOW".equals(value);
                setFont(low ? table.getFont().deriveFont(Font.BOLD) : table.getFont());
                setForeground(selected ? table.getSelectionForeground() : low ? ERROR_RED : table.getForeground());
                return this;
        }
    }
    private static class ConditionChart extends JPanel {
        private int good;
        private int fair;
        private int damaged;

        ConditionChart(){
            setPreferredSize(new Dimension(420, 115));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 125));
            setAlignmentX(LEFT_ALIGNMENT);
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(new Color(205,216,228)), "Equipment by condition", TitledBorder.LEFT, TitledBorder.TOP,null, NAVY));
        }
        void setCounts(int good, int fair, int damaged){
            this.good = good;
            this.fair = fair;
            this.damaged = damaged;
            repaint();
        }
        protected void paintComponent(Graphics graphics){
            super.paintComponent(graphics);

            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);

                String[] labels = {"Good","Fair","Damaged"};
                int[] values = {good, fair, damaged};
                Color[] colors = {new Color (46,160,67),
                                   new Color (220,160,0),
                                   new Color(185,0,0)
                };
                int max = Math.max(1,Math.max(good,Math.max(fair,damaged)));
                int labelX = 12;
                int barX = 95;
                int barMaxWidth = Math.max(0, getWidth() - barX - 55);
                for (int i = 0; i < labels.length; i++ ){
                    int y = 24 + i * 26;
                    int barWidth = (int)((double) values[i] / max * barMaxWidth);

                    g.setColor(Color.DARK_GRAY);
                    g.drawString(labels[i],labelX,y + 11);

                    if(barWidth > 0){
                        g.setColor(colors[i]);
                        g.fillRoundRect(barX, y, barWidth, 14,7,7);
                    }

                    g.setColor(Color.DARK_GRAY);
                    g.drawString(String.valueOf(values[i]),barX + barWidth + 8, y + 11);
                }                
            }finally {
                g.dispose();
            }
        }
    }
        private void exportCsv() {
        if (currentItems.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No stock records in view to export.", "Export CSV", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Stock Report as CSV");
        chooser.setSelectedFile(new File("equipment_stock_report.csv"));
        chooser.setFileFilter(new FileNameExtensionFilter("CSV files (*.csv)", "csv"));

        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write("Equipment ID,Name,Category,In Stock,Minimum,Stock Level,Condition");
            writer.newLine();
            for (Equipment item : currentItems) {
                writer.write(
                        csvEscape(item.getId()) + ","
                        + csvEscape(item.getEquipmentName()) + ","
                        + csvEscape(item.getCategory()) + ","
                        + item.getQuantity() + ","
                        + item.getMinimumStock() + ","
                        + csvEscape(item.getStockLevelLabel()) + ","
                        + csvEscape(item.getEquipmentCondition().getDisplayName()));
                writer.newLine();
            }

            EquipmentService.StockSummary summary = service.summarize(currentItems);
            writer.newLine();
            writer.write("Equipment items in view," + summary.getTypesInView());
            writer.newLine();
            writer.write("Total units," + summary.getTotalUnits());
            writer.newLine();
            writer.write("Items at or below minimum," + summary.getLowStockItems());
            writer.newLine();

            JOptionPane.showMessageDialog(this, "Exported report to:\n" + file.getAbsolutePath(), "Export Successful", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            errorLabel.setForeground(ERROR_RED);
            errorLabel.setText("Could not export CSV: " + e.getMessage());
        }
    }

    private static String csvEscape(String value) {
        String text = value == null ? "" : value;
        if (text.contains(",") || text.contains("\"") || text.contains("\n")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }
}
