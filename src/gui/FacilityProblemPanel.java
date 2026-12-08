package gui;

import java.awt.Component;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.ScrollPaneConstants;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;

import model.FacilityProblem;
import model.ProblemStatus;
import repository.FacilityProblemRepository;
import repository.UserRepository;
import util.DataException;

public class FacilityProblemPanel extends JPanel {
    
    private static final Color NAVY = new Color(18,56,94);
    private static final Color ERROR_COLOR = new Color(185,0,0);
    private static final Color SUCCESS_COLOR = new Color(0,110,0);
    private static final Color READONLY_BG = new Color(240,245,250);
    private static final Color PROGRESS_AMBER = new Color(189,110,0);

    private static final String[] FILTER_STATUSES = {"All","OPEN","IN_PROGRESS","RESOLVED"};
    private static final String [] FORM_STATUS = {"OPEN","IN_PROGRESS","RESOLVED"};

    private final FacilityProblemRepository problemRepo = new FacilityProblemRepository();
    private final UserRepository userRepo = new UserRepository();

    //Header and search toolbar
    private final JLabel title = new JLabel("Facility Problem Management");
    private final JLabel subTitle = new JLabel("View,search and update problems reported by instructors");

    private final HintTextField searchText = new HintTextField("e.g. mats or Dojo 1", 18);
    private final JComboBox<String> statusFilter = new JComboBox<>(FILTER_STATUSES);
    private final JButton searchButton = new JButton("Search");
    private final JButton showAllButton = new JButton("Show all");

    //Table area
    private final SortableTable table = new SortableTable("ID","Category","Location","Reported by","Status");
    private final JLabel countLabel = new JLabel("No records found");

    //update panel (Status & remarks only)
    private final JLabel formTitle = new JLabel("Update problem");
    private final JLabel reportedAtLabel = new JLabel("Reported on: -");
    private final JTextArea descriptionArea = new JTextArea(4,20);
    private final JComboBox<String> statusBox = new JComboBox<>(FORM_STATUS);
    private final JTextArea remarksArea = new JTextArea(4,20);
    private final JLabel feedbackLabel = new JLabel(" ");
    private final JButton updateButton = new JButton("Update status");
    private final JButton clearButton = new JButton("Clear");

    private FacilityProblem selectedProblem;

    public FacilityProblemPanel(){
        super(new BorderLayout(12,8));
        setBorder(BorderFactory.createEmptyBorder(12,14,12,14));
        setBackground(Color.WHITE);

        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        title.setForeground(NAVY);
        subTitle.setForeground(Color.DARK_GRAY);
        countLabel.setForeground(Color.DARK_GRAY);
        formTitle.setForeground(NAVY);
        formTitle.setFont(formTitle.getFont().deriveFont(Font.BOLD, 15f));
        reportedAtLabel.setForeground(Color.DARK_GRAY);
        table.getColumnModel().getColumn(4).setCellRenderer(new StatusCellRenderer());

        //Search toolbar
        JPanel toolbarButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        toolbarButtons.setOpaque(false);
        searchButton.setOpaque(true);
        searchButton.setContentAreaFilled(true);
        searchButton.setBackground(NAVY);
        searchButton.setForeground(Color.WHITE);
        toolbarButtons.add(searchButton);
        toolbarButtons.add(showAllButton);

        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        toolbar.setOpaque(false);
        toolbar.add(labelled("Search by ID, category or location", searchText));
        toolbar.add(labelled("Status", statusFilter));
        toolbar.add(labelled(" ", toolbarButtons));

        //Header
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        title.setAlignmentX(LEFT_ALIGNMENT);
        subTitle.setAlignmentX(LEFT_ALIGNMENT);
        toolbar.setAlignmentX(LEFT_ALIGNMENT);
        header.add(title);
        header.add(subTitle);
        header.add(Box.createVerticalStrut(8));
        header.add(toolbar);

        //Table
        table.setColumnWidths(75,115,95,110,95);
        JPanel tableArea = new JPanel(new BorderLayout(0,6));
        tableArea.setOpaque(false);
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.getViewport().setBackground(Color.WHITE);
        tableArea.add(tableScroll,BorderLayout.CENTER);
        tableArea.add(countLabel,BorderLayout.SOUTH);

        add(header,BorderLayout.NORTH);
        add(tableArea,BorderLayout.CENTER);
        add(buildSideForm(),BorderLayout.EAST);

        //Event Listeners
        searchButton.addActionListener(e -> refresh());
        searchText.addActionListener(e -> refresh());
        showAllButton.addActionListener(e -> {
            searchText.setText("");
            statusFilter.setSelectedIndex(0);
            refresh();
        });

        updateButton.addActionListener(e -> updateProblemStatus());
        clearButton.addActionListener(e -> clearForm());
        
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()){
                loadSelectedProblem();
            }
        });

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                refresh();
            }
        });

        updateButtonState();
        refresh();
    }

    private JScrollPane buildSideForm(){
        descriptionArea.setEditable(false);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setBackground(READONLY_BG);

        remarksArea.setLineWrap(true);
        remarksArea.setWrapStyleWord(true);

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        buttonRow.setOpaque(false);
        buttonRow.add(updateButton);
        buttonRow.add(clearButton);

        JPanel formContent = new JPanel();
        formContent.setBackground(Color.WHITE);
        formContent.setLayout(new BoxLayout(formContent, BoxLayout.Y_AXIS));

        addToForm(formContent, formTitle);
        formContent.add(Box.createVerticalStrut(2));
        addToForm(formContent, reportedAtLabel);
        formContent.add(Box.createVerticalStrut(8));
        addToForm(formContent, labelled("Reported description(read-only)", new JScrollPane(descriptionArea)));
        formContent.add(Box.createVerticalStrut(8));
        addToForm(formContent, labelled("Status", statusBox));
        formContent.add(Box.createVerticalStrut(8));
        addToForm(formContent, labelled("Remarks", new JScrollPane(remarksArea)));
        formContent.add(Box.createVerticalStrut(8));
        addToForm(formContent, feedbackLabel);
        formContent.add(Box.createVerticalStrut(8));
        addToForm(formContent, buttonRow);

        JPanel formCard = new JPanel(new BorderLayout());
        formCard.add(formContent,BorderLayout.NORTH);
        formCard.setBackground(Color.WHITE);
        formCard.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(205,216,228)),
            BorderFactory.createEmptyBorder(10,12,10,12)));
        
        JScrollPane scroll = new JScrollPane(
            formCard,ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            scroll.setBorder(null);
            scroll.setPreferredSize(new Dimension(285,0));
            return scroll;
    }
    private void addToForm(JPanel container,JComponent component){
        component.setAlignmentX(LEFT_ALIGNMENT);
        container.add(component);
    }

    private static JPanel labelled(String text, JComponent control){
        JPanel block = new JPanel();
        block.setLayout(new BoxLayout(block, BoxLayout.Y_AXIS));
        block.setOpaque(false);
        JLabel label = new JLabel(text);
        label.setAlignmentX(LEFT_ALIGNMENT);
        control.setAlignmentX(LEFT_ALIGNMENT);
        block.add(label);
        block.add(Box.createVerticalStrut(3));
        block.add(control);
        return block;
    }
    private void refresh(){
        clearForm();
        reloadTable(null);
    }

    private boolean reloadTable(String idToSelect){
        table.clearRows();
        String keyword = searchText.getText() == null ? "" : searchText.getText().trim().toLowerCase(Locale.ROOT);
        String selectedStatus = (String) statusFilter.getSelectedItem();
        try {
            List<FacilityProblem> allProblems = problemRepo.findAll();
            List<FacilityProblem> filtered = new ArrayList<>();
            for (FacilityProblem p : allProblems){
                boolean matchesSearch = keyword.isEmpty() || p.getId().toLowerCase(Locale.ROOT).contains(keyword)
                        || p.getCategory().toLowerCase(Locale.ROOT).contains(keyword)
                        || p.getRoom().toLowerCase(Locale.ROOT).contains(keyword)
                        || p.getDescription().toLowerCase(Locale.ROOT).contains(keyword);
                        
                boolean matchesStatus = "All".equalsIgnoreCase(selectedStatus) || p.getStatus().equalsIgnoreCase(selectedStatus);
                if (matchesSearch && matchesStatus){
                    filtered.add(p);
                }
            }
            int openCount = 0;
            int inProgressCount = 0;
            int resolvedCount = 0;

            for (FacilityProblem p : filtered){
                String reporterName = userRepo.nameOf(p.getInstructorId());
                table.addRow(p.getId(),p.getCategory(),p.getRoom(),reporterName,p.getStatus());

                if("OPEN".equalsIgnoreCase(p.getStatus())){
                    openCount++;
                } else if("IN_PROGRESS".equalsIgnoreCase(p.getStatus())){
                    inProgressCount++;
                } else if("RESOLVED".equalsIgnoreCase(p.getStatus())){
                    resolvedCount++;
                }
            }
            int count = filtered.size();
            countLabel.setForeground(Color.DARK_GRAY);
            countLabel.setText(count == 0 ? "No records found" : count + (count == 1 ? " records shown" : " records shown") + " (" + openCount + " OPEN, " + inProgressCount + " IN_PROGRESS, " + resolvedCount + " RESOLVED)");
        } catch (DataException e){
            countLabel.setForeground(ERROR_COLOR);
            countLabel.setText("Could not load facility problems: " + e.getMessage());
            return false;
        }
        return selectRowById(idToSelect);
    }
    private void reloadAndSelect(String id, String message){
        if (!reloadTable(id)) {
            searchText.setText("");
            statusFilter.setSelectedIndex(0);
            reloadTable(id);
        }
        showSuccess(message);
    }
    private boolean selectRowById(String id){
        if (id == null) {
            return false;
        }
        for (int row = 0; row < table.getRowCount(); row++){
            if (id.equals(String.valueOf(table.getValueAt(row, 0)))){
                table.setRowSelectionInterval(row, row);
                table.scrollRectToVisible(table.getCellRect(row, 0, true));
                return true;
            }
        }
        return false;
    }

    private void loadSelectedProblem(){
        Object idValue = table.selectedValue(0);
        if (idValue == null){
            return;
        }

        String id = String.valueOf(idValue);
        try {
            FacilityProblem problem = problemRepo.findById(id);
            if (problem == null){
                clearForm();
                showError("Problem "+ id + " was not found.");
                return;
            }
            selectedProblem = problem;
            formTitle.setText("Update problem " + problem.getId());
            reportedAtLabel.setText("Reported on: " + problem.getReportedAt());
            descriptionArea.setText(problem.getDescription());
            statusBox.setSelectedItem(problem.getStatus());
            remarksArea.setText(problem.getResolution());

            boolean isResolved = ProblemStatus.RESOLVED.name().equalsIgnoreCase(problem.getStatus());
            statusBox.setEnabled(!isResolved);
            remarksArea.setEditable(!isResolved);

            feedbackLabel.setText(" ");
            updateButtonState();
        } catch (DataException e){
            clearForm();
            showError("Data error: "+ e.getMessage());
        }
    }
    private void updateProblemStatus(){
        if (selectedProblem == null){
            return;
        }
        ProblemStatus currentStatus;
        ProblemStatus newStatus;
        try {
            currentStatus = ProblemStatus.fromString(selectedProblem.getStatus());
            newStatus = ProblemStatus.fromString((String) statusBox.getSelectedItem());
        } catch (IllegalArgumentException e){
            showError(e.getMessage());
            return;
        }
        if (currentStatus == ProblemStatus.RESOLVED){
            showError("Resolved problems cannot be updated.");
            return;
        }

        //status can only move forward
        if (newStatus != currentStatus && !currentStatus.canTransitionTo(newStatus)){
            showError("Status can only move forward: OPEN -> IN_PROGRESS -> RESOLVED");
            return;
        }
        
        String remarks = remarksArea.getText().trim();
        if (remarks.contains("|") || remarks.contains("\n") || remarks.contains("\r")){
            showError("Remarks cannot contain the '|' or line breaks.");
            return;
        }
        if (newStatus == ProblemStatus.RESOLVED && remarks.isEmpty()){
            showError("Remarks are required when marking a problem as RESOLVED.");
            return;
        }

        FacilityProblem updated = new FacilityProblem(
            selectedProblem.getId(),
            selectedProblem.getInstructorId(),
            selectedProblem.getRoom(),
            selectedProblem.getCategory(),
            selectedProblem.getDescription(),
            newStatus.name(),
            selectedProblem.getReportedAt(),
            remarks
        );
        try{
            if (!problemRepo.update(updated)){
                showError("Problem " + updated.getId() + " no longer exists.");
                return;
            }
            selectedProblem = updated;
            reloadAndSelect(updated.getId(), "Updated " + updated.getId() + " to " + updated.getStatus() + ".");
        }catch (DataException e){
            showError("Could not save update: " + e.getMessage());
        }
    }
    private void clearForm() {
        selectedProblem = null;
        formTitle.setText("Update problem");
        reportedAtLabel.setText("Reported on: -");
        descriptionArea.setText("");
        statusBox.setSelectedIndex(0);
        statusBox.setEnabled(true);
        remarksArea.setText("");
        remarksArea.setEditable(true);
        feedbackLabel.setText(" ");
        table.clearSelection();
        updateButtonState();
    }
    private void updateButtonState(){
        boolean canUpdate = selectedProblem != null && !ProblemStatus.RESOLVED.name().equalsIgnoreCase(selectedProblem.getStatus());
        updateButton.setEnabled(canUpdate);
        updateButton.setOpaque(true);
        updateButton.setContentAreaFilled(true);
        updateButton.setBackground(canUpdate ? NAVY : Color.LIGHT_GRAY);
        updateButton.setForeground(canUpdate ? Color.WHITE : Color.DARK_GRAY);
    }

    private void showError(String message){
        setFeedback(message, ERROR_COLOR);
    }
    private void showSuccess(String message){
        setFeedback(message, SUCCESS_COLOR);
    }

    private void setFeedback(String message, Color color){
        String safe = message == null ? "" : message.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
        feedbackLabel.setForeground(color);
        feedbackLabel.setText("<html><div style='width: 225px;'>" + safe + "</div></html>");
    }
    private static class StatusCellRenderer extends DefaultTableCellRenderer {
        @Override 
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused, int row, int column){
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);

            String status = value == null ? "" : String.valueOf(value);
            setFont(table.getFont().deriveFont(Font.BOLD));

            if(selected){
                setForeground(table.getSelectionForeground());
            }else if ("OPEN".equalsIgnoreCase(status)){
                setForeground(ERROR_COLOR);
            } else if ("IN_PROGRESS".equalsIgnoreCase(status)){
                setForeground(PROGRESS_AMBER);
            } else if ("RESOLVED".equalsIgnoreCase(status)){
                setForeground(SUCCESS_COLOR);
            } else {
                setForeground(table.getForeground());
            }
            return this;
        }
    }

}
