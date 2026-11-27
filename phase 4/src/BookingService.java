import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;

/** Booking operations: availability, create, view, update, complete, cancel. */
public final class BookingService {
    private static final LocalTime CHECK_IN_TIME = LocalTime.of(15, 0);
    private static final LocalTime CHECK_OUT_TIME = LocalTime.of(11, 0);
    private static final String[] PAYMENT_METHODS = {"Credit Card", "Debit Card", "Cash"};

    private static final String AVAILABLE_SQL =
            "SELECT r.RoomID, r.RoomNumber, rt.TypeName, rt.Capacity, rt.NightlyPrice "
            + "FROM Room r JOIN RoomType rt ON rt.RoomTypeID = r.RoomTypeID "
            + "WHERE NOT EXISTS (SELECT 1 FROM Booking b WHERE b.RoomID = r.RoomID "
            + "  AND b.Status <> 'Cancelled' AND b.CheckInDateTime < ? AND b.CheckOutDateTime > ?) "
            + "ORDER BY rt.NightlyPrice, r.RoomNumber";

    private BookingService() { }

    private static Timestamp checkIn(LocalDate d) { return Timestamp.valueOf(d.atTime(CHECK_IN_TIME)); }
    private static Timestamp checkOut(LocalDate d) { return Timestamp.valueOf(d.atTime(CHECK_OUT_TIME)); }

    private static int printAvailable(Connection c, Timestamp start, Timestamp end) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(AVAILABLE_SQL)) {
            ps.setTimestamp(1, end);
            ps.setTimestamp(2, start);
            try (ResultSet rs = ps.executeQuery()) {
                return Console.printResultSet(rs);
            }
        }
    }

    /** True if the room already has a non-cancelled booking overlapping [start, end). */
    private static boolean hasOverlap(Connection c, int roomId, Timestamp start, Timestamp end, int excludeBookingId)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM Booking WHERE RoomID = ? AND Status <> 'Cancelled' "
                + "AND BookingID <> ? AND CheckInDateTime < ? AND CheckOutDateTime > ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, roomId);
            ps.setInt(2, excludeBookingId);
            ps.setTimestamp(3, end);
            ps.setTimestamp(4, start);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    // ---------- Functional requirement 1: available rooms ----------
    public static void listAvailable() throws SQLException {
        LocalDate in = Console.readDate("Check-in date (yyyy-MM-dd): ");
        LocalDate out = Console.readDate("Check-out date (yyyy-MM-dd): ");
        if (!out.isAfter(in)) {
            System.out.println("Check-out must be after check-in.");
            return;
        }
        try (Connection c = Database.getConnection()) {
            printAvailable(c, checkIn(in), checkOut(out));
        }
    }

    // ---------- Create ----------
    public static void create() throws SQLException {
        int guestId = Console.readInt("Guest ID: ");
        LocalDate in = Console.readDate("Check-in date (yyyy-MM-dd): ");
        LocalDate out = Console.readDate("Check-out date (yyyy-MM-dd): ");
        if (!out.isAfter(in)) {
            System.out.println("Check-out must be after check-in.");
            return;
        }
        Timestamp start = checkIn(in), end = checkOut(out);

        try (Connection c = Database.getConnection()) {
            boolean staff;
            try (PreparedStatement ps = c.prepareStatement("SELECT IsUniversityStaff FROM Guest WHERE GuestID = ?")) {
                ps.setInt(1, guestId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        System.out.println("No guest with ID " + guestId + ". Add the guest first.");
                        return;
                    }
                    staff = rs.getInt(1) == 1;
                }
            }

            System.out.println("\nRooms available for that stay:");
            if (printAvailable(c, start, end) == 0) return;

            int roomId = Console.readInt("Room ID to book: ");
            System.out.println("Payment method: 1) Credit Card  2) Debit Card  3) Cash");
            int pm;
            do {
                pm = Console.readInt("Choose 1-3: ");
            } while (pm < 1 || pm > 3);

            // Transaction: lock the room row, re-check for overlap, then insert (prevents double booking).
            c.setAutoCommit(false);
            try {
                BigDecimal price;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT rt.NightlyPrice FROM Room r JOIN RoomType rt ON rt.RoomTypeID = r.RoomTypeID "
                                + "WHERE r.RoomID = ? FOR UPDATE")) {
                    ps.setInt(1, roomId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            c.rollback();
                            System.out.println("No room with ID " + roomId + ".");
                            return;
                        }
                        price = rs.getBigDecimal(1);
                    }
                }
                if (hasOverlap(c, roomId, start, end, 0)) {
                    c.rollback();
                    System.out.println("Room " + roomId + " is already booked for those dates. Booking rejected.");
                    return;
                }
                String sql = "INSERT INTO Booking (GuestID, RoomID, BookingDateTime, CheckInDateTime, "
                        + "CheckOutDateTime, PaymentMethod, Status) VALUES (?,?,NOW(),?,?,?, 'Active')";
                int newId;
                try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, guestId);
                    ps.setInt(2, roomId);
                    ps.setTimestamp(3, start);
                    ps.setTimestamp(4, end);
                    ps.setString(5, PAYMENT_METHODS[pm - 1]);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        newId = keys.getInt(1);
                    }
                }
                c.commit();
                long nights = ChronoUnit.DAYS.between(in, out);
                BigDecimal total = price.multiply(BigDecimal.valueOf(nights));
                System.out.println("Booking " + newId + " created (" + nights + " night(s), list price " + total + ").");
                if (staff) {
                    System.out.println("Guest is university staff: 10% staff discount -> "
                            + total.multiply(new BigDecimal("0.90")).setScale(2, RoundingMode.HALF_UP));
                }
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    // ---------- Read ----------
    public static void listAll() throws SQLException {
        String sql = "SELECT b.BookingID, CONCAT(g.FirstName,' ',g.LastName) AS Guest, r.RoomNumber, rt.TypeName, "
                + "b.CheckInDateTime, b.CheckOutDateTime, b.PaymentMethod, b.Status, b.CancellationDateTime "
                + "FROM Booking b JOIN Guest g ON g.GuestID = b.GuestID JOIN Room r ON r.RoomID = b.RoomID "
                + "JOIN RoomType rt ON rt.RoomTypeID = r.RoomTypeID ORDER BY b.BookingID";
        try (Connection c = Database.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            Console.printResultSet(rs);
        }
    }

    // ---------- Functional requirement 2: bookings for a guest ----------
    public static void listForGuest() throws SQLException {
        int guestId = Console.readInt("Guest ID: ");
        String sql = "SELECT b.BookingID, CONCAT(g.FirstName,' ',g.LastName) AS GuestName, r.RoomNumber, rt.TypeName, "
                + "b.CheckInDateTime, b.CheckOutDateTime, b.Status "
                + "FROM Booking b JOIN Guest g ON g.GuestID = b.GuestID JOIN Room r ON r.RoomID = b.RoomID "
                + "JOIN RoomType rt ON rt.RoomTypeID = r.RoomTypeID WHERE g.GuestID = ? "
                + "ORDER BY b.CheckInDateTime DESC";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, guestId);
            try (ResultSet rs = ps.executeQuery()) {
                Console.printResultSet(rs);
            }
        }
    }

    // ---------- Update dates ----------
    public static void updateDates() throws SQLException {
        int bookingId = Console.readInt("BookingID to change: ");
        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                int roomId;
                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT RoomID, Status FROM Booking WHERE BookingID = ? FOR UPDATE")) {
                    ps.setInt(1, bookingId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            c.rollback();
                            System.out.println("No booking with ID " + bookingId + ".");
                            return;
                        }
                        if (!"Active".equals(rs.getString("Status"))) {
                            c.rollback();
                            System.out.println("Only Active bookings can be changed.");
                            return;
                        }
                        roomId = rs.getInt("RoomID");
                    }
                }
                LocalDate in = Console.readDate("New check-in date (yyyy-MM-dd): ");
                LocalDate out = Console.readDate("New check-out date (yyyy-MM-dd): ");
                if (!out.isAfter(in)) {
                    c.rollback();
                    System.out.println("Check-out must be after check-in.");
                    return;
                }
                if (hasOverlap(c, roomId, checkIn(in), checkOut(out), bookingId)) {
                    c.rollback();
                    System.out.println("The room is not free for those dates. Booking unchanged.");
                    return;
                }
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE Booking SET CheckInDateTime=?, CheckOutDateTime=? WHERE BookingID=?")) {
                    ps.setTimestamp(1, checkIn(in));
                    ps.setTimestamp(2, checkOut(out));
                    ps.setInt(3, bookingId);
                    ps.executeUpdate();
                }
                c.commit();
                System.out.println("Booking dates updated.");
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    // ---------- Update status ----------
    public static void complete() throws SQLException {
        int id = Console.readInt("BookingID to mark Completed: ");
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE Booking SET Status='Completed' WHERE BookingID=? AND Status='Active'")) {
            ps.setInt(1, id);
            System.out.println(ps.executeUpdate() == 0
                    ? "Nothing changed: booking not found or not Active."
                    : "Booking " + id + " marked Completed.");
        }
    }

    public static void cancel() throws SQLException {
        int id = Console.readInt("BookingID to cancel: ");
        if (!Console.confirm("Cancel booking " + id + "?")) return;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE Booking SET Status='Cancelled', CancellationDateTime=NOW() "
                             + "WHERE BookingID=? AND Status='Active'")) {
            ps.setInt(1, id);
            System.out.println(ps.executeUpdate() == 0
                    ? "Nothing changed: booking not found or not Active."
                    : "Booking " + id + " cancelled.");
        }
    }
}
