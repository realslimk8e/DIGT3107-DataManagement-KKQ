import java.sql.*;

/** CRUD operations for the Guest table. */
public final class GuestService {
    private GuestService() { }

    public static void add() throws SQLException {
        String first = Console.readString("First name: ");
        String last = Console.readString("Last name: ");
        String email = Console.readString("Email: ");
        String phone = Console.readOptional("Phone (optional): ");
        boolean staff = Console.confirm("Is Elmwood University staff?");

        String sql = "INSERT INTO Guest (FirstName, LastName, Email, Phone, IsUniversityStaff) VALUES (?,?,?,?,?)";
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, first);
            ps.setString(2, last);
            ps.setString(3, email);
            ps.setString(4, phone);
            ps.setInt(5, staff ? 1 : 0);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) System.out.println("Guest created with GuestID " + keys.getInt(1) + ".");
            }
        }
    }

    public static void list() throws SQLException {
        String sql = "SELECT GuestID, FirstName, LastName, Email, Phone, "
                + "IF(IsUniversityStaff=1,'Yes','No') AS Staff FROM Guest ORDER BY GuestID";
        try (Connection c = Database.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            Console.printResultSet(rs);
        }
    }

    public static void update() throws SQLException {
        int id = Console.readInt("GuestID to update: ");
        try (Connection c = Database.getConnection()) {
            String first, last, email, phone;
            boolean staff;
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM Guest WHERE GuestID = ?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        System.out.println("No guest with ID " + id + ".");
                        return;
                    }
                    first = rs.getString("FirstName");
                    last = rs.getString("LastName");
                    email = rs.getString("Email");
                    phone = rs.getString("Phone");
                    staff = rs.getInt("IsUniversityStaff") == 1;
                }
            }
            System.out.println("Press Enter to keep the current value.");
            String v;
            if ((v = Console.readOptional("First name [" + first + "]: ")) != null) first = v;
            if ((v = Console.readOptional("Last name [" + last + "]: ")) != null) last = v;
            if ((v = Console.readOptional("Email [" + email + "]: ")) != null) email = v;
            if ((v = Console.readOptional("Phone [" + (phone == null ? "" : phone) + "]: ")) != null) phone = v;
            if ((v = Console.readOptional("University staff y/n [" + (staff ? "y" : "n") + "]: ")) != null)
                staff = v.toLowerCase().startsWith("y");

            String sql = "UPDATE Guest SET FirstName=?, LastName=?, Email=?, Phone=?, IsUniversityStaff=? WHERE GuestID=?";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, first);
                ps.setString(2, last);
                ps.setString(3, email);
                ps.setString(4, phone);
                ps.setInt(5, staff ? 1 : 0);
                ps.setInt(6, id);
                System.out.println(ps.executeUpdate() + " guest record updated.");
            }
        }
    }
}
