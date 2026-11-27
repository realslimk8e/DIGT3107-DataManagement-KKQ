import java.sql.*;
import java.time.LocalDate;
import java.time.YearMonth;

/** Management reports (functional requirements 3-6 plus extra cancellation trends). */
public final class ReportService {
    private ReportService() { }

    private static void run(String sql) throws SQLException {
        try (Connection c = Database.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            Console.printResultSet(rs);
        }
    }

    public static void mostBookedRoomTypes() throws SQLException {
        run("SELECT rt.TypeName, COUNT(b.BookingID) AS TotalBookings, "
                + "RANK() OVER (ORDER BY COUNT(b.BookingID) DESC) AS PopularityRank "
                + "FROM RoomType rt LEFT JOIN Room r ON r.RoomTypeID = rt.RoomTypeID "
                + "LEFT JOIN Booking b ON b.RoomID = r.RoomID AND b.Status <> 'Cancelled' "
                + "GROUP BY rt.RoomTypeID, rt.TypeName ORDER BY TotalBookings DESC, rt.TypeName");
    }

    public static void revenue2025() throws SQLException {
        run("SELECT COUNT(*) AS TotalBookings, "
                + "ROUND(SUM(DATEDIFF(b.CheckOutDateTime, b.CheckInDateTime) * rt.NightlyPrice * 0.90), 2) AS TotalRevenue "
                + "FROM Booking b JOIN Room r ON r.RoomID = b.RoomID JOIN RoomType rt ON rt.RoomTypeID = r.RoomTypeID "
                + "WHERE b.Status <> 'Cancelled' AND b.CheckInDateTime >= '2025-01-01' AND b.CheckInDateTime < '2026-01-01'");
    }

    public static void monthlyRevenueByType() throws SQLException {
        YearMonth ym = Console.readYearMonth("Month (yyyy-MM): ");
        LocalDate first = ym.atDay(1);
        LocalDate next = ym.plusMonths(1).atDay(1);
        String sql = "SELECT rt.TypeName, ROUND(COALESCE(SUM(DATEDIFF(b.CheckOutDateTime, b.CheckInDateTime) "
                + "* rt.NightlyPrice), 0), 2) AS TotalEarnings "
                + "FROM RoomType rt LEFT JOIN Room r ON r.RoomTypeID = rt.RoomTypeID "
                + "LEFT JOIN Booking b ON b.RoomID = r.RoomID AND b.Status = 'Completed' "
                + "AND b.CheckInDateTime >= ? AND b.CheckInDateTime < ? "
                + "GROUP BY rt.RoomTypeID, rt.TypeName ORDER BY TotalEarnings DESC, rt.TypeName";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(first.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(next.atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                Console.printResultSet(rs);
            }
        }
    }

    public static void cancellationsByMonth() throws SQLException {
        run("SELECT DATE_FORMAT(CancellationDateTime, '%Y-%m') AS CancelMonth, COUNT(*) AS Cancellations "
                + "FROM Booking WHERE Status = 'Cancelled' "
                + "GROUP BY DATE_FORMAT(CancellationDateTime, '%Y-%m') ORDER BY CancelMonth");
    }

    public static void cancellationsByRoomType() throws SQLException {
        run("SELECT rt.TypeName, SUM(b.Status = 'Cancelled') AS Cancellations, COUNT(b.BookingID) AS TotalBookings, "
                + "ROUND(100.0 * SUM(b.Status = 'Cancelled') / COUNT(b.BookingID), 1) AS CancelRatePct "
                + "FROM RoomType rt JOIN Room r ON r.RoomTypeID = rt.RoomTypeID JOIN Booking b ON b.RoomID = r.RoomID "
                + "GROUP BY rt.RoomTypeID, rt.TypeName ORDER BY Cancellations DESC, rt.TypeName");
    }

    public static void cancellationsByMonthAndType() throws SQLException {
        run("SELECT DATE_FORMAT(b.CancellationDateTime, '%Y-%m') AS CancelMonth, rt.TypeName, COUNT(*) AS Cancellations "
                + "FROM Booking b JOIN Room r ON r.RoomID = b.RoomID JOIN RoomType rt ON rt.RoomTypeID = r.RoomTypeID "
                + "WHERE b.Status = 'Cancelled' "
                + "GROUP BY DATE_FORMAT(b.CancellationDateTime, '%Y-%m'), rt.RoomTypeID, rt.TypeName "
                + "ORDER BY CancelMonth, rt.TypeName");
    }
}
