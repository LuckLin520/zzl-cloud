import json
import os
import urllib.request as u

BASE = os.environ.get('GEO_API_BASE', 'http://127.0.0.1:8084')
E2E_PASSWORD = os.environ.get('E2E_PASSWORD', '')
ADMIN_PASSWORD = os.environ.get('GEO_ADMIN_INIT_PASSWORD', '')


def req(method, url, data=None, headers=None):
    r = u.Request(url, data=json.dumps(data).encode() if data is not None else None,
                  headers={**(headers or {}), 'Content-Type': 'application/json'}, method=method)
    try:
        return json.loads(u.urlopen(r).read())
    except Exception as e:
        try:
            return json.loads(e.read())
        except Exception:
            return {'err': str(e)}


def user_login():
    r = req('POST', BASE + '/portal/auth/login', {'username': 'e2e_dev', 'password': E2E_PASSWORD})
    return r['data']['token'], r['data']['user']['id']


adm = req('POST', BASE + '/portal/auth/login', {'username': 'admin', 'password': ADMIN_PASSWORD})
ATOK = adm['data']['token']
A = {'satoken': ATOK}
UTOK, uid = user_login()
U = {'satoken': UTOK}

# 现建新 key（明文仅此一次）
created = req('POST', BASE + '/portal/keys', {'name': 'errcode-test'}, U)
key = created['data']['key']
key_id = created['data']['id']


def call():
    return req('GET', BASE + '/ip/lookup?payload=8.8.8.8', None, {'X-API-Key': key})


print('2100 missing:', end=' ')
r = req('GET', BASE + '/ip/lookup?payload=8.8.8.8')
print(r['code'], '|', r['msg'][:30])

print('2102 invalid:', end=' ')
r = req('GET', BASE + '/ip/lookup?payload=8.8.8.8', None, {'X-API-Key': 'zzl-not-exist'})
print(r['code'], '|', r['msg'][:30])

print('2103 key disabled:', end=' ')
req('PUT', BASE + '/portal/keys/%s/status' % key_id, {'status': 0}, U)
r = call()
print(r['code'], '|', r['msg'][:30])
req('PUT', BASE + '/portal/keys/%s/status' % key_id, {'status': 1}, U)

print('2105 account disabled:', end=' ')
req('PUT', BASE + '/portal/admin/users/%s/status' % uid, {'status': 0}, A)
r = call()
print(r['code'], '|', r['msg'][:30])
req('PUT', BASE + '/portal/admin/users/%s/status' % uid, {'status': 1}, A)
UTOK, uid = user_login()  # 禁用时被踢下线，重新登录
U = {'satoken': UTOK}

print('2101 insufficient:', end=' ')
bal = float(req('GET', BASE + '/portal/auth/me', None, U)['data']['balance'])
req('POST', BASE + '/portal/admin/users/%s/topup' % uid, {'amount': -bal, 'remark': 'test to zero'}, A)
r = call()
print(r['code'], '|', r['msg'][:70])
req('POST', BASE + '/portal/admin/users/%s/topup' % uid, {'amount': 50, 'remark': 'restore'}, A)

print('success:', end=' ')
r = call()
print(r['code'], '| balance after:', req('GET', BASE + '/portal/auth/me', None, U)['data']['balance'])
