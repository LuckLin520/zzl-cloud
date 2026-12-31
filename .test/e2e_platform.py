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


reg = req('POST', BASE + '/portal/auth/register', {'username': 'e2e_dev', 'password': E2E_PASSWORD})
if reg.get('code') != 0:
    reg = req('POST', BASE + '/portal/auth/login', {'username': 'e2e_dev', 'password': E2E_PASSWORD})
print('login/register:', reg.get('code'), reg.get('msg'))
tok = reg['data']['token']
H = {'Authorization': 'Bearer ' + tok}

key = req('POST', BASE + '/portal/keys', {'name': 'e2e-key'}, H)
print('createKey:', key.get('code'), key['data']['key'] if key.get('code') == 0 else key.get('msg'))
k = key['data']['key']

me = req('POST', BASE + '/portal/auth/me', {}, H)
print('balance before:', me['data']['balance'])

lk = req('GET', BASE + '/ip/lookup/pro?payload=8.8.8.8&lang=zh-CN', None, {'X-API-Key': k})
print('lookup:', lk.get('code'), lk['data']['countryName'] if lk.get('code') == 0 else lk.get('msg'))

me2 = req('POST', BASE + '/portal/auth/me', {}, H)
print('balance after:', me2['data']['balance'])

nol = req('GET', BASE + '/ip/lookup?payload=8.8.8.8')
print('no-key:', nol.get('code'), nol.get('msg'))

bad = req('GET', BASE + '/ip/lookup?payload=8.8.8.8', None, {'X-API-Key': 'zzl-invalid'})
print('bad-key:', bad.get('code'), bad.get('msg'))

ov = req('POST', BASE + '/portal/overview', {}, H)
print('overview:', json.dumps(ov['data'], ensure_ascii=False))

tx = req('POST', BASE + '/portal/transactions', {}, H)
print('tx[0]:', tx['data']['records'][0]['type'], tx['data']['records'][0]['amount'], tx['data']['records'][0]['balanceAfter'])

logs = req('POST', BASE + '/portal/call-logs', {}, H)
print('calllog[0]:', logs['data']['records'][0]['productCode'], logs['data']['records'][0]['cost'], logs['data']['records'][0]['latencyMs'])

st = req('POST', BASE + '/portal/stats/products', {}, H)
print('prodStats:', json.dumps(st['data'], ensure_ascii=False))

adm = req('POST', BASE + '/portal/auth/login', {'username': 'admin', 'password': ADMIN_PASSWORD})
print('admin login:', adm.get('code'), adm.get('msg'))
atok = adm['data']['token']

uid = me['data']['id']
up = req('POST', BASE + '/portal/admin/users/%s/topup' % uid, {'amount': 100, 'remark': 'e2e test recharge'}, {'Authorization': 'Bearer ' + atok})
print('topup:', up.get('code'), up['data'] if up.get('code') == 0 else up.get('msg'))

me3 = req('POST', BASE + '/portal/auth/me', {}, H)
print('balance after topup:', me3['data']['balance'])

ao = req('POST', BASE + '/portal/admin/overview', {}, {'Authorization': 'Bearer ' + atok})
print('admin overview:', json.dumps(ao['data'], ensure_ascii=False))

au = req('POST', BASE + '/portal/admin/users', {}, {'Authorization': 'Bearer ' + atok})
print('admin users total:', au['data']['total'])

noauth = req('POST', BASE + '/portal/keys/list', {})
print('no-login keys:', noauth.get('code'), noauth.get('msg'))

wrong_role = req('POST', BASE + '/portal/admin/overview', {}, H)
print('user->admin api:', wrong_role.get('code'), wrong_role.get('msg'))

price = req('PUT', BASE + '/portal/admin/products/2', {'price': 0.003}, {'Authorization': 'Bearer ' + atok})
print('update price:', price.get('code'), price.get('msg'))
lk2 = req('GET', BASE + '/ip/lookup?payload=81.2.69.160', None, {'X-API-Key': k})
me4 = req('POST', BASE + '/portal/auth/me', {}, H)
print('mmdb lookup country:', lk2['data']['countryName'] if lk2.get('code') == 0 else lk2.get('msg'), '| balance now:', me4['data']['balance'])
