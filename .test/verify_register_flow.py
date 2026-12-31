import json, os, time, urllib.request, urllib.error

BASE = os.environ.get("GEO_API_BASE", "http://localhost:8084")
TEST_EMAIL = os.environ.get("TEST_EMAIL", "test@example.com")
E2E_PASSWORD = os.environ.get("E2E_PASSWORD", "")
ADMIN_PASSWORD = os.environ.get("GEO_ADMIN_INIT_PASSWORD", "")

def req(method, path, body=None, headers=None):
    r = urllib.request.Request(BASE + path, method=method,
                               data=json.dumps(body).encode() if body is not None else None)
    for k, v in (headers or {}).items():
        r.add_header(k, v)
    r.add_header("Content-Type", "application/json")
    try:
        with urllib.request.urlopen(r) as resp:
            return json.loads(resp.read())
    except urllib.error.HTTPError as e:
        return json.loads(e.read())

# 等后端就绪
for _ in range(20):
    try:
        req("GET", "/portal/products")
        break
    except Exception:
        time.sleep(1)

# 1) 发送验证码（发到发件邮箱自身，走真实 SMTP，结果看后端日志）
print("sendCode:", req("POST", "/portal/auth/sendCode?email=" + TEST_EMAIL))

# 2) 60 秒内重发 → 应被限频
print("resend:", req("POST", "/portal/auth/sendCode?email=" + TEST_EMAIL))

# 3) 错误验证码注册 → 2005
bad = req("POST", "/portal/auth/register", {"email": TEST_EMAIL, "password": E2E_PASSWORD, "emailCode": "000000"})
print("register wrong code:", bad.get("code"), bad.get("msg"))

# 4) 老用户名登录兼容（admin）
lg = req("POST", "/portal/auth/login", {"account": "admin", "password": ADMIN_PASSWORD})
print("admin login:", lg.get("code"), lg.get("data", {}).get("user", {}).get("username"))

# 5) 参数校验：非法邮箱
inv = req("POST", "/portal/auth/sendCode?email=not-an-email")
print("invalid email:", inv.get("code"), inv.get("msg"))
