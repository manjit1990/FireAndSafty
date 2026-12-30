"""Web-only fix for Schedule List assigned-team contact rendering."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js';s=p.read_text()
def change(a,b):
 global s
 assert s.count(a)==1,(a,s.count(a))
 s=s.replace(a,b,1)
# Remove the font-dependent tiny triangle; visible ASCII affordance stays clickable.
change('kr="Assigned to ▾"','kr="Assigned to >"')
# Actual Assigned Team & Contacts dialog uses two Call button composables, not chat.
for name,anchor,end in [('R9','function R9(r,n,t){var e=n;ha(e,"C133','function N9(r)'),('F9','function F9(r,n,t){var e=n;ha(e,"C173','function O9(r)')]:
 i=s.index(anchor);j=s.index(end,i);section=s[i:j]
 old='var a=Au(bs().qru_1);var i=Ma.ans(e,Aa()).jns_1;var s=Pa;var u=Xa(16);var l=Qa(s,u);js(a,null,l,i,e,432,0);'
 new='var a=Mo(bs().qru_1);var i=Ma.ans(e,Aa()).jns_1;var s=Pa;var u=Xa(18);var l=Qa(s,u);js(a,"Call",l,i,e,432,0);'
 assert section.count(old)==1,name
 s=s[:i]+section.replace(old,new,1)+s[j:]
p.write_text(s)
