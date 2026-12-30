"""TEST ONLY. Copy deployed assets to a local fixture, then open fixtureVisit=1.
The generated screen uses synthetic data and callbacks that write window flags only.
Never deploy the fixture directory."""
import shutil,sys
from pathlib import Path
source=Path(sys.argv[1]);target=Path(sys.argv[2]);assert source.resolve()!=target.resolve()
target.mkdir(parents=True,exist_ok=True)
for p in source.iterdir():
 if p.is_dir():shutil.copytree(p,target/p.name,dirs_exist_ok=True)
 else:shutil.copy2(p,target/p.name)
bundle=target/'webApp.js'
s=bundle.read_text();anchor='function xB(r,n,t,e,a,i){var s={_v:t};'
assert s.count(anchor)==1
hook=Path(__file__).with_name('fixture-hook.txt').read_text()
bundle.write_text(s.replace(anchor,hook+'var s={_v:t};'))
