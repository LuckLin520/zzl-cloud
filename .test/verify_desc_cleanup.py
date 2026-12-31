import json, os, urllib.request

BASE = os.environ.get("GEO_API_BASE", "http://localhost:8084")
E2E_PASSWORD = os.environ.get("E2E_PASSWORD", "")

def req(method, path, body=None, headers=None):
    r = urllib.request.Request(BASE + path, method=method,
                               data=json.dumps(body).encode() if body else None)
    for k, v in (headers or {}).items():
        r.add_header(k, v)
    r.add_header("Content-Type", "application/json")
    with urllib.request.urlopen(r) as resp:
        return json.loads(resp.read())

login = req("POST", "/portal/auth/login", {"username": "e2e_dev", "password": E2E_PASSWORD})
token = login["data"]["token"]
H = {"Authorization": "Bearer " + token}
k = req("POST", "/portal/keys", {"name": "desc-verify"}, H)
key = k["data"]["key"]
lk = req("GET", "/ip/lookup?payload=8.8.8.8&lang=zh-CN", None, {"X-API-Key": key})
print("lookup:", lk.get("code"), lk.get("data", {}).get("countryName"), lk.get("msg", ""))
sources = (lk.get("data") or {}).get("sources")
print("sources value:", sources)
