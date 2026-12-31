/** 各语言接入示例（首页与文档页共用）：API 地址跟随部署环境（NEXT_PUBLIC_API_BASE，见 geo-portal/.env） */
export function codeExamples(base: string): [string, string][] {
  return [
    [
      "cURL",
      `curl "${base}/ip/lookup?payload=8.8.8.8&lang=zh-CN" \\
  -H "X-API-Key: zzl-your-key"`,
    ],
    [
      "JavaScript",
      `const res = await fetch(
  "${base}/ip/lookup/pro?payload=github.com&lang=zh-CN",
  { headers: { "X-API-Key": "zzl-your-key" } }
);
const { data } = await res.json();`,
    ],
    [
      "Java",
      `import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class GeoApiExample {
    public static void main(String[] args) throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("${base}/ip/lookup/pro?payload=github.com&lang=zh-CN"))
                .header("X-API-Key", "zzl-your-key")
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        System.out.println(response.body());
    }
}`,
    ],
    [
      "Python",
      `import requests

r = requests.get(
    "${base}/division/cities",
    params={"countryCode": "CN", "stateCode": "GD", "keyword": "Shen", "lang": "zh-CN"},
    headers={"X-API-Key": "zzl-your-key"},
)
print(r.json())`,
    ],
  ];
}
