import java.sql.Connection;
import java.sql.SQLException;

/** Elmwood University Guest House - console front end. */
public class Main {

    @FunctionalInterface
    private interface Action { void run() throws SQLException; }

    public static void main(String[] args) {
        System.out.println("=== Elmwood University Guest House Booking System ===");
        try (Connection c = Database.getConnection()) {
            System.out.println("Connected to database: " + c.getCatalog());
        } catch (SQLException e) {
            System.out.println("Could not connect to the database: " + e.getMessage());
            System.out.println("Check that MySQL is running, the SQL scripts were loaded, and db.properties is correct.");
            return;
        }

        boolean running = true;
        while (running) {
            printMenu();
            int choice = Console.readInt("Select an option: ");
            System.out.println();
            switch (choice) {
                case 1 -> exec(GuestService::add);
                case 2 -> exec(GuestService::list);
                case 3 -> exec(GuestService::update);
                case 4 -> exec(RoomService::listRooms);
                case 5 -> exec(RoomService::updatePrice);
                case 6 -> exec(BookingService::listAvailable);
                case 7 -> exec(BookingService::create);
                case 8 -> exec(BookingService::listAll);
                case 9 -> exec(BookingService::listForGuest);
                case 10 -> exec(BookingService::updateDates);
                case 11 -> exec(BookingService::complete);
                case 12 -> exec(BookingService::cancel);
                case 13 -> exec(ReportService::mostBookedRoomTypes);
                case 14 -> exec(ReportService::revenue2025);
                case 15 -> exec(ReportService::monthlyRevenueByType);
                case 16 -> exec(ReportService::cancellationsByMonth);
                case 17 -> exec(ReportService::cancellationsByRoomType);
                case 18 -> exec(ReportService::cancellationsByMonthAndType);
                case 0 -> running = false;
                default -> System.out.println("Invalid option.");
            }
            if (running) Console.pause();
        }
        System.out.println("Goodbye.");
    }

    private static void exec(Action a) {
        try {
            a.run();
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                System.out.println("Error: that value already exists (e.g. duplicate email).");
            } else if (e.getErrorCode() == 3819 || e.getErrorCode() == 4025) {
                System.out.println("Error: data violates a table CHECK constraint.");
            } else {
                System.out.println("Database error [" + e.getErrorCode() + "]: " + e.getMessage());
            }
        }
    }

    private static void printMenu() {
        System.out.println("""

                ---------------- MAIN MENU ----------------
                GUESTS
                  1. Add guest
                  2. View all guests
                  3. Update guest
                ROOMS
                  4. View rooms and room types
                  5. Update nightly price of a room type
                  6. List available rooms for a date range
                BOOKINGS
                  7. Create booking
                  8. View all bookings
                  9. View bookings for a guest
                 10. Change booking dates
                 11. Mark booking Completed
                 12. Cancel booking
                REPORTS
                 13. Most-booked room types
                 14. 2025 bookings and revenue (10% discount)
                 15. Monthly revenue by room type (Completed only)
                 16. Cancellations by month
                 17. Cancellations by room type
                 18. Cancellations by month and room type
                  0. Exit
                -------------------------------------------""");
    }
}
