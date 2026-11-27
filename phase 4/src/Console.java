import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/** Input helpers and a generic ResultSet table printer. */
public final class Console {
    private static final Scanner IN = new Scanner(System.in);

    private Console() { }

    public static String readString(String prompt) {
        while (true) {
            System.out.print(prompt);
            String s = IN.nextLine().trim();
            if (!s.isEmpty()) return s;
            System.out.println("  Value is required.");
        }
    }

    /** Returns the typed text, or null if the user just pressed Enter. */
    public static String readOptional(String prompt) {
        System.out.print(prompt);
        String s = IN.nextLine().trim();
        return s.isEmpty() ? null : s;
    }

    public static int readInt(String prompt) {
        while (true) {
            try {
                return Integer.parseInt(readString(prompt));
            } catch (NumberFormatException e) {
                System.out.println("  Please enter a whole number.");
            }
        }
    }

    public static LocalDate readDate(String prompt) {
        while (true) {
            try {
                return LocalDate.parse(readString(prompt));
            } catch (DateTimeParseException e) {
                System.out.println("  Use the format yyyy-MM-dd (e.g. 2025-03-14).");
            }
        }
    }

    public static YearMonth readYearMonth(String prompt) {
        while (true) {
            try {
                return YearMonth.parse(readString(prompt));
            } catch (DateTimeParseException e) {
                System.out.println("  Use the format yyyy-MM (e.g. 2025-02).");
            }
        }
    }

    public static boolean confirm(String prompt) {
        return readString(prompt + " (y/n): ").toLowerCase().startsWith("y");
    }

    public static void pause() {
        System.out.print("\nPress Enter to continue...");
        IN.nextLine();
    }

    /** Prints a ResultSet as an aligned text table. Returns the number of rows printed. */
    public static int printResultSet(ResultSet rs) throws SQLException {
        ResultSetMetaData md = rs.getMetaData();
        int cols = md.getColumnCount();
        String[] headers = new String[cols];
        int[] widths = new int[cols];
        for (int i = 0; i < cols; i++) {
            headers[i] = md.getColumnLabel(i + 1);
            widths[i] = headers[i].length();
        }
        List<String[]> rows = new ArrayList<>();
        while (rs.next()) {
            String[] row = new String[cols];
            for (int i = 0; i < cols; i++) {
                String v = rs.getString(i + 1);
                row[i] = v == null ? "NULL" : v;
                widths[i] = Math.max(widths[i], row[i].length());
            }
            rows.add(row);
        }
        if (rows.isEmpty()) {
            System.out.println("  (no rows)");
            return 0;
        }
        printLine(headers, widths);
        StringBuilder sep = new StringBuilder();
        for (int i = 0; i < widths.length; i++) {
            sep.append("-".repeat(widths[i]));
            if (i < widths.length - 1) sep.append("-+-");
        }
        System.out.println(sep);
        for (String[] r : rows) printLine(r, widths);
        System.out.println("(" + rows.size() + " row" + (rows.size() == 1 ? "" : "s") + ")");
        return rows.size();
    }

    private static void printLine(String[] cells, int[] widths) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.length; i++) {
            sb.append(String.format("%-" + widths[i] + "s", cells[i]));
            if (i < cells.length - 1) sb.append(" | ");
        }
        System.out.println(sb);
    }
}
