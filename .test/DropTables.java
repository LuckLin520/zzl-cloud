import java.sql.DriverManager;
import java.sql.Statement;

public class DropTables {
    public static void main(String[] args) throws Exception {
        try (var conn = DriverManager.getConnection(
                System.getenv().getOrDefault("DB_URL", "jdbc:mysql://127.0.0.1:3306/geo?serverTimezone=Asia/Shanghai"),
                System.getenv().getOrDefault("DB_USERNAME", "root"),
                System.getenv().getOrDefault("DB_PASSWORD", ""));
             Statement st = conn.createStatement()) {
            st.execute("DROP TABLE IF EXISTS api_balance_tx");
            st.execute("DROP TABLE IF EXISTS api_call_log");
            System.out.println("dropped api_balance_tx, api_call_log");
        }
    }
}
