import java.math.BigDecimal;
import java.sql.*;

/** Room and RoomType operations. */
public final class RoomService {
    private RoomService() { }

    public static void listRooms() throws SQLException {
        String sql = "SELECT r.RoomID, r.RoomNumber, rt.RoomTypeID, rt.TypeName, rt.Capacity, rt.NightlyPrice "
                + "FROM Room r JOIN RoomType rt ON rt.RoomTypeID = r.RoomTypeID ORDER BY r.RoomNumber";
        try (Connection c = Database.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            Console.printResultSet(rs);
        }
    }

    public static void updatePrice() throws SQLException {
        try (Connection c = Database.getConnection()) {
            try (Statement st = c.createStatement();
                 ResultSet rs = st.executeQuery("SELECT RoomTypeID, TypeName, Capacity, NightlyPrice FROM RoomType")) {
                Console.printResultSet(rs);
            }
            int id = Console.readInt("RoomTypeID to update: ");
            BigDecimal price;
            while (true) {
                try {
                    price = new BigDecimal(Console.readString("New nightly price: "));
                    if (price.signum() > 0) break;
                } catch (NumberFormatException ignored) { }
                System.out.println("  Enter a positive number.");
            }
            try (PreparedStatement ps = c.prepareStatement("UPDATE RoomType SET NightlyPrice=? WHERE RoomTypeID=?")) {
                ps.setBigDecimal(1, price);
                ps.setInt(2, id);
                int n = ps.executeUpdate();
                System.out.println(n == 0 ? "No such room type." : "Price updated.");
            }
        }
    }
}
