import json
import urllib.request

d = json.loads(urllib.request.urlopen('http://127.0.0.1:8084/v3/api-docs/open').read())
op = d['paths']['/division/states']['get']
ref = op['responses']['200']['content']['*/*']['schema']['$ref']
print('data ref:', ref)
page = d['components']['schemas'][ref.split('/')[-1]]
print('page keys:', list(page.get('properties', {}).keys()))
data_prop = page['properties']['data']
print('data prop:', json.dumps(data_prop, ensure_ascii=False)[:200])
inner_ref = (data_prop.get('$ref') or (data_prop.get('allOf') or [{}])[0].get('$ref')
             or (data_prop.get('oneOf') or [{}])[0].get('$ref'))
print('inner ref:', inner_ref)
if inner_ref:
    inner = d['components']['schemas'][inner_ref.split('/')[-1]]
    print('inner keys:', list(inner.get('properties', {}).keys()))
    print('records:', json.dumps(inner['properties'].get('records'), ensure_ascii=False)[:250])
