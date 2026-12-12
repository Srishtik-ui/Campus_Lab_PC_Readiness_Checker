import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;

public class LabReadiness {
    public static void main(String[] args) {
        String url = System.getenv().getOrDefault(
                "LAB_DB_URL", "jdbc:mysql://localhost:3306/lab_readiness");
        String user = System.getenv().getOrDefault("LAB_DB_USER", "lab_app");
        String password = System.getenv("LAB_DB_PASSWORD");
        if (password == null) {
            System.err.println("Set LAB_DB_PASSWORD before starting the app.");
            return;
        }

        try (Connection db = DriverManager.getConnection(url, user, password);
             Scanner input = new Scanner(System.in)) {
            run(db, input);
        } catch (SQLException ex) {
            System.err.println("Database error: " + ex.getMessage());
            System.exit(1);
        }
    }

    private static void run(Connection db, Scanner input) throws SQLException {
        Map<Integer, String> software = new LinkedHashMap<>();
        try (PreparedStatement statement = db.prepareStatement(
                    "SELECT id, name FROM software ORDER BY id");
             ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                software.put(rows.getInt("id"), rows.getString("name"));
            }
        }
        if (software.isEmpty()) {
            System.out.println("Add software to the database before running a check.");
            return;
        }

        System.out.println("Available software");
        software.forEach((id, name) -> System.out.printf("%d. %s%n", id, name));
        while (true) {
            System.out.print("Required software IDs, separated by commas: ");
            if (!input.hasNextLine()) return;
            String selected = input.nextLine();
            System.out.print("Number of students: ");
            if (!input.hasNextLine()) return;
            String studentCount = input.nextLine();

            Set<Integer> required = new LinkedHashSet<>();
            int students;
            try {
                for (String part : selected.split(",", -1)) {
                    int id = Integer.parseInt(part.trim());
                    if (!software.containsKey(id)) {
                        throw new IllegalArgumentException("Unknown software ID: " + id);
                    }
                    required.add(id);
                }
                students = Integer.parseInt(studentCount.trim());
                if (students < 1) {
                    throw new IllegalArgumentException("Enter at least one student.");
                }
            } catch (NumberFormatException ex) {
                System.out.println("Enter valid numeric IDs and a whole student count.");
                continue;
            } catch (IllegalArgumentException ex) {
                System.out.println(ex.getMessage());
                continue;
            }

            printReport(readLabs(db, required), students);
            return;
        }
    }

    private static Map<String, Map<String, Computer>> readLabs(
            Connection db, Set<Integer> required) throws SQLException {
        String placeholders = String.join(", ", Collections.nCopies(required.size(), "?"));
        // Each row checks one required tool on one PC. LEFT JOIN keeps empty labs.
        String sql = """
                SELECT l.name AS lab, c.id AS computer_id, c.label, c.status,
                       s.name AS required_software, cs.software_id AS installed_id
                FROM labs l
                LEFT JOIN computers c ON c.lab_id = l.id
                LEFT JOIN software s ON c.id IS NOT NULL AND s.id IN (%s)
                LEFT JOIN computer_software cs
                       ON cs.computer_id = c.id AND cs.software_id = s.id
                ORDER BY l.name, c.label, s.name
                """.formatted(placeholders);

        Map<String, Map<String, Computer>> labs = new LinkedHashMap<>();
        try (PreparedStatement statement = db.prepareStatement(sql)) {
            int position = 1;
            for (int id : required) {
                statement.setInt(position++, id);
            }

            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    Map<String, Computer> computers = labs.computeIfAbsent(
                            rows.getString("lab"), name -> new LinkedHashMap<>());
                    String label = rows.getString("label");
                    if (label == null) continue;

                    Computer computer = computers.get(label);
                    if (computer == null) {
                        computer = new Computer(label, rows.getString("status"));
                        computers.put(label, computer);
                    }
                    if (rows.getObject("installed_id") == null) {
                        computer.missing.add(rows.getString("required_software"));
                    }
                }
            }
        }
        return labs;
    }

    private static void printReport(Map<String, Map<String, Computer>> labs, int students) {
        String recommended = null;
        int mostSeats = 0;
        for (var lab : labs.entrySet()) {
            int ready = 0;
            System.out.println("\n" + lab.getKey());
            for (Computer computer : lab.getValue().values()) {
                if (computer.isReady()) ready++;
                System.out.printf("  %s | %s | missing: %s%n", computer.label,
                        computer.status, computer.missing.isEmpty() ? "none"
                                : String.join(", ", computer.missing));
            }
            System.out.printf("  Ready seats: %d/%d%n", ready, lab.getValue().size());
            if (ready >= students && ready > mostSeats) {
                mostSeats = ready;
                recommended = lab.getKey();
            }
        }

        if (recommended == null) {
            System.out.printf("%nNo single lab can seat %d students.%n", students);
        } else {
            System.out.printf("%nRecommended: %s (%d ready seats for %d students).%n",
                    recommended, mostSeats, students);
        }
    }

    private static class Computer {
        final String label;
        final String status;
        final List<String> missing = new ArrayList<>();

        Computer(String label, String status) {
            this.label = label;
            this.status = status;
        }

        boolean isReady() {
            return "WORKING".equals(status) && missing.isEmpty();
        }
    }
}
