# -*- coding: utf-8 -*-
import json, urllib.request

BASE = "http://localhost:8080"

def post(path, body, token=None):
    req = urllib.request.Request(BASE + path, data=json.dumps(body, ensure_ascii=False).encode("utf-8"), method="POST")
    req.add_header("Content-Type", "application/json")
    if token: req.add_header("Authorization", "Bearer " + token)
    with urllib.request.urlopen(req) as r: return json.loads(r.read().decode("utf-8"))

def get(path, token=None):
    req = urllib.request.Request(BASE + path, method="GET")
    if token: req.add_header("Authorization", "Bearer " + token)
    with urllib.request.urlopen(req) as r: return json.loads(r.read().decode("utf-8"))

# student login
lg = post("/api/auth/login", {"student_number": "S2026001", "password": "123456"})
print("student login code=", lg.get("code"), "role=", (lg.get("data") or {}).get("role") if lg.get("data") else None)
tok = (lg.get("data") or {}).get("token")
if not tok:
    print("NO TOKEN - abort"); raise SystemExit

H = lambda: {"Authorization": "Bearer " + tok}

def show(title, resp):
    d = resp.get("data")
    print("\n===", title, "code=", resp.get("code"), "===")
    print(json.dumps(d, ensure_ascii=False)[:1200])

# 1 units
show("GET /api/units", get("/api/units", tok))
# 2 words search (list) - check meanings nested
show("GET /api/words/search?page=1&size=5", get("/api/words/search?page=1&size=5", tok))
# 3 word detail - check meanings + tags
show("GET /api/words/1", get("/api/words/1", tok))