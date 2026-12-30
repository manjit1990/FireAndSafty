"""Change installed web app branding only; retain manifest identity and auth data."""
from pathlib import Path
import json,sys,shutil
d=Path(sys.argv[1]);p=d/'manifest.webmanifest';m=json.loads(p.read_text())
assert m['id']=='/' and m['start_url']=='/' and m['scope']=='/' and m['name']=='FireSafety Service Management'
m['name']='TORBRAM';m['short_name']='TORBRAM';m['description']='TORBRAM Fire Protection Services — inspection and service management.'
p.write_text(json.dumps(m,indent=2)+'\n')
p=d/'index.html';s=p.read_text();assert '<title>FireSafety Service Management</title>' in s and 'name="apple-mobile-web-app-title" content="FireSafety"' in s
s=s.replace('<title>FireSafety Service Management</title>','<title>TORBRAM Fire Protection</title>').replace('name="apple-mobile-web-app-title" content="FireSafety"','name="apple-mobile-web-app-title" content="TORBRAM"')
assert 'href="/pwa-icons/app-180.png"' in s
# Safari default root icon location plus explicitly linked PNG. Exact same approved logo.
shutil.copyfile(d/'pwa-icons/app-180.png',d/'apple-touch-icon.png')
s=s.replace('href="/pwa-icons/app-180.png"','href="/apple-touch-icon.png?v=torbram-20261230"')
s=s.replace('<link rel="manifest" href="/manifest.webmanifest">','<link rel="manifest" href="/manifest.webmanifest">\n    <link rel="icon" type="image/png" sizes="192x192" href="/pwa-icons/app-192.png">',1)
p.write_text(s)
