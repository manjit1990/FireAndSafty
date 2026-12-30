"""Apply the technician-only current-location control to the exact deployed web bundle."""
from pathlib import Path
import sys
root=Path(sys.argv[1]); file=root/'webApp.js'; s=file.read_text()
start=s.index('function Clr(r){'); end=s.index('function $lr(r)',start); section=s[start:end]
anchor=r'          <script src="./leaflet/leaflet.js"><\/script>\n'
assert section.count(anchor)==1
section=section.replace(anchor,anchor+r'          <script src="/technician-current-location.js?v=20261230"><\/script>\n')
anchor=r'              if (markers.length > 1) map.fitBounds(group.getBounds().pad(0.2));\n'
assert section.count(anchor)==1
section=section.replace(anchor,anchor+r'              window.addTechnicianCurrentLocation(map);\n')
file.write_text(s[:start]+section+s[end:])
