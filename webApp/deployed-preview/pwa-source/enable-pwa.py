from pathlib import Path
import sys,hashlib,shutil
root=Path(sys.argv[1]).resolve()
src=Path(__file__).resolve().parent
index=root/'index.html'
data=index.read_bytes()
if hashlib.sha256(data).hexdigest()!='ef027bff12669455fbcf5006448ca06f043a03bb2a1bddb1e9fa40bc4489e9f3':
    raise SystemExit('Expected exact verified iOS demo base index; refusing unknown version')
s=data.decode()
s=s.replace('<title>FireSafety Admin Portal – iPhone keyboard test</title>','''<title>FireSafety Service Management</title>
    <link rel="manifest" href="/manifest.webmanifest">
    <link rel="apple-touch-icon" sizes="180x180" href="/pwa-icons/app-180.png">
    <meta name="apple-mobile-web-app-capable" content="yes">
    <meta name="apple-mobile-web-app-status-bar-style" content="default">
    <meta name="apple-mobile-web-app-title" content="FireSafety">
    <meta name="mobile-web-app-capable" content="yes">''')
s=s.replace('</body>','    <script src="/pwa-register.js"></script>\n</body>')
for name in ['manifest.webmanifest','pwa-register.js','pwa-sw.js']:
    shutil.copyfile(src/name,root/name)
shutil.copytree(src/'pwa-icons',root/'pwa-icons',dirs_exist_ok=True)
index.write_text(s)
