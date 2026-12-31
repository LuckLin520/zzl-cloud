import java.sql.DriverManager;
import java.sql.Statement;

/** 一次性清理：api_product 商品描述移除 GeoLite2/mmdb 等数据源文案（用户端定价页/首页在用） */
public class UpdateProductDesc {
    public static void main(String[] args) throws Exception {
        try (var conn = DriverManager.getConnection(
                System.getenv().getOrDefault("DB_URL", "jdbc:mysql://127.0.0.1:3306/geo?serverTimezone=Asia/Shanghai"),
                System.getenv().getOrDefault("DB_USERNAME", "root"),
                System.getenv().getOrDefault("DB_PASSWORD", ""));
             Statement st = conn.createStatement()) {
            int n1 = st.executeUpdate("UPDATE api_product SET" +
                    " desc_zh='含行政区划增强信息：payload 支持 IP 或域名；国家/省州/城市/经纬度/时区/ASN/货币/多语言名称'," +
                    " desc_en='Enhanced geolocation view: payload accepts IP or domain; country, subdivision, city, lat/lng, timezone, ASN, currency, localized names'" +
                    " WHERE code='ip.lookup.pro'");
            int n2 = st.executeUpdate("UPDATE api_product SET" +
                    " desc_zh='归属地基础字段：payload 支持 IP 或域名；国家/省州/城市/经纬度/时区/邮编/ASN'," +
                    " desc_en='Essential geolocation fields: payload accepts IP or domain; country, subdivision, city, lat/lng, timezone, postal, ASN'" +
                    " WHERE code='ip.lookup'");
            System.out.println("pro updated: " + n1 + ", lite updated: " + n2);
        }
    }
}
