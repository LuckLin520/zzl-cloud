import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

/** 一次性：api_user 增加 email 唯一索引（注册改为邮箱账号后防重） */
public class AddEmailIndex {
    public static void main(String[] args) throws Exception {
        try (Connection conn = DriverManager.getConnection(
                System.getenv().getOrDefault("DB_URL", "jdbc:mysql://127.0.0.1:3306/geo?serverTimezone=Asia/Shanghai"),
                System.getenv().getOrDefault("DB_USERNAME", "root"),
                System.getenv().getOrDefault("DB_PASSWORD", ""));
             Statement st = conn.createStatement()) {
            ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM api_user WHERE email IS NOT NULL GROUP BY email HAVING COUNT(*) > 1");
            if (rs.next()) {
                System.out.println("存在重复 email，先处理数据再加索引");
                return;
            }
            ResultSet idx = st.executeQuery("SHOW INDEX FROM api_user WHERE Key_name='uk_email'");
            if (idx.next()) {
                System.out.println("uk_email 已存在");
                return;
            }
            st.executeUpdate("ALTER TABLE api_user ADD UNIQUE KEY uk_email (email)");
            System.out.println("uk_email added");
        }
    }
}
