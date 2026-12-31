import json, os, urllib.request

BASE = os.environ.get("GEO_GATEWAY_BASE", "http://localhost:888")  # 网关
E2E_PASSWORD = os.environ.get("E2E_PASSWORD", "")

def req(method, path, body=None, headers=None):
    r = urllib.request.Request(BASE + path, method=method,
                               data=json.dumps(body).encode() if body else None)
    for k, v in (headers or {}).items():
        r.add_header(k, v)
    r.add_header("Content-Type", "application/json")
    with urllib.request.urlopen(r) as resp:
        return json.loads(resp.read())

login = req("POST", "/portal/auth/login", {"account": "e2e_dev", "password": E2E_PASSWORD})
H = {"Authorization": "Bearer " + login["data"]["token"]}
key = req("POST", "/portal/keys", {"name": "gw-check"}, H)["data"]["key"]
lk = req("GET", "/ip/lookup?payload=8.8.8.8&lang=zh-CN", None, {"X-API-Key": key})
print("计费调用经网关:", lk.get("code"), lk.get("data", {}).get("countryName"))
me = req("GET", "/portal/auth/me", None, H)
print("调用后余额:", me["data"]["balance"])
