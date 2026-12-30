"""Update existing Home scroll bridge to report consumed CSS pixels."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js';s=p.read_text()
def swap(a,b):
 global s
 assert s.count(a)==1,(a,s.count(a))
 s=s.replace(a,b,1)
swap('if(Number.isFinite(delta))homeScroll.nej(delta*density.r5m())','if(Number.isFinite(delta)){var scale=density.r5m();return homeScroll.nej(delta*scale)/scale}return 0')
swap('/technician-map-scroll.js?v=20261230','/technician-map-scroll.js?v=20261230-smooth')
p.write_text(s)
