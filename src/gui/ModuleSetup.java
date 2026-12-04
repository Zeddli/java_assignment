package gui;

import model.Role;
import model.User;

/**
 * Registers completed role modules with the dashboard.
 *
 * Each team contributes its own JPanel.
 * No modules are registered by default.
 */
public final class ModuleSetup {

    private ModuleSetup() {
        // Prevent object creation.
    }

    public static void register(DashboardFrame dashboard, User user) {

        // Everyone registers their modules here.

        // Manager Modules
        if (Role.MANAGER.equals(user.getRole())) {
            dashboard.registerModule(
                    "Revenue Report",
                    new RevenueReportPanel()
            );

            dashboard.registerModule(
                    "Manage Administrators",
                    new ManageAdministratorsPanel()
            );

            dashboard.registerModule(
                    "Manage Staff",
                    new StaffReportPanel()

            );
        }

        // Attendance Officer Modules (Overview, AO1, AO2, AO3)
        if (Role.ATTENDANCE.equals(user.getRole())) {
           AttendanceModules.register(dashboard, user);
        }

        // Administrator Modules (AD1, AD2, AD3)
        if (Role.ADMIN.equals(user.getRole())) {
            AdminModules.register(dashboard, user); // Overview, AD1, AD2, AD3, My Profile
        }

        if (Role.INSTRUCTOR.equals(user.getRole())) {
            dashboard.registerModule(
                "Manage Class Schedule",
                new InstructorSchedulePanel(user)
            );

            dashboard.registerModule(
                "Issue Facility Problem",
                new InstructorProblemsPanel(user)
            );

            dashboard.registerModule(
                "View Instructor Rating",
                new InstructorRatingsPanel(user)
            );
        }
        // Uncomment and update as team members finish their respective role screens:

        // Student Modules
        if (Role.STUDENT.equals(user.getRole())) {
            dashboard.registerModule(
                    "Book Classes",
                    new BookClassesPanel(user)
            );

            dashboard.registerModule(
                    "Manage Payment",
                    new ManagePaymentPanel(user)
            );

            dashboard.registerModule(
                    "Instructor Ratings",
                    new InstructorRatingPanel(user)
            );

            dashboard.registerModule(
                    "My Training Progress",
                    new TrainingProgressPanel(user)
            );
        }
        // if (Role.INSTRUCTOR.equals(user.getRole())) {
        //     dashboard.registerModule("View Schedule", new InstructorSchedulePanel());
        // }
        //Facilities Officer Modules
        if (Role.FACILITIES.equals(user.getRole())) {
            dashboard.registerModule("Equipment Inventory", new EquipmentInventoryPanel());
            dashboard.registerModule("Facility Problems", new FacilityProblemPanel());
            dashboard.registerModule("Equipment Stock Report", new EquipmentStockReportPanel());
        }
        //     dashboard.registerModule("Facility Slots", new FacilitiesPanel());
        // }
    }
}
