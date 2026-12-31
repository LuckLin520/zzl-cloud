import java.sql.DriverManager;
import java.sql.Statement;

/** 一次性迁移：/ip/lookup(mmdb) 路由对调为 基础版 /ip/lookup + 增强版 /ip/lookup/pro，并更名 */
public class MigrateProducts {
    public static void main(String[] args) throws Exception {
        try (var conn = DriverManager.getConnection(
                System.getenv().getOrDefault("DB_URL", "jdbc:mysql://127.0.0.1:3306/geo?serverTimezone=Asia/Shanghai"),
                System.getenv().getOrDefault("DB_USERNAME", "root"),
                System.getenv().getOrDefault("DB_PASSWORD", ""));
             Statement st = conn.createStatement()) {
            int n1 = st.executeUpdate("UPDATE api_product SET code='ip.lookup.pro', path='/ip/lookup/pro'," +
                    " name_zh='域名/IP 归属地查询（增强版）', name_en='IP/Domain Geolocation (Pro)'," +
                    " desc_zh='GeoLite2 mmdb + 全球行政区划增强合并视图：payload 支持 IP 或域名；国家/省州/城市/经纬度/时区/ASN/货币/多语言名称'," +
                    " desc_en='GeoLite2 mmdb + administrative enhancement merged view: payload accepts IP or domain; country, subdivision, city, lat/lng, timezone, ASN, currency, localized names'" +
                    " WHERE code='ip.lookup'");
            int n2 = st.executeUpdate("UPDATE api_product SET code='ip.lookup', path='/ip/lookup'," +
                    " name_zh='域名/IP 归属地查询（基础版）', name_en='IP/Domain Geolocation (Lite)'," +
                    " desc_zh='仅 GeoLite2 mmdb 原生字段：payload 支持 IP 或域名；国家/省州/城市/经纬度/时区/邮编/ASN，零数据库开销'," +
                    " desc_en='Native GeoLite2 mmdb fields only: payload accepts IP or domain; country, subdivision, city, lat/lng, timezone, postal, ASN'" +
                    " WHERE code='ip.lookup.mmdb'");
            System.out.println("pro updated: " + n1 + ", lite updated: " + n2);
        }
    }
}
