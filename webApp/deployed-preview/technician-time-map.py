from pathlib import Path
import sys
if len(sys.argv)!=2: raise SystemExit('Usage: technician-time-map.py /path/to/copied-dist')
base=Path(sys.argv[1])
updates={}
def replace_once(s,a,b):
 assert s.count(a)==1,(a[:100],s.count(a));return s.replace(a,b,1)
p=base/'webApp.js';s=p.read_text()
s=replace_once(s,'var S=$===0?"12 AM":$<12?""+$+" AM":$===12?"12 PM":""+($-12|0)+" PM";','var S=String($).padStart(2,"0")+":00";')
s=replace_once(s,'var s=a===0?12:a>12?a-12|0:a;var u=a<12?"AM":"PM";return""+s+":"+Zn(i.toString(),2,Jn(48))+" "+u','return String(a).padStart(2,"0")+":"+Zn(i.toString(),2,Jn(48))')
s=replace_once(s,'setView(center, empty ? "+Oe(10)+" : 11)','setView(center, empty ? "+Oe(10)+" : 16)')
updates[p]=s
p=base/'portal.js';s=p.read_text()
s=replace_once(s,'  const closed = o=>','  const validCoordinates = o=>Number.isFinite(o?.latitude)&&Number.isFinite(o?.longitude)&&Math.abs(o.latitude)<=90&&Math.abs(o.longitude)<=180&&(o.latitude!==0||o.longitude!==0);\n  const closed = o=>')
s=replace_once(s,'    function assignmentForm(o){','    function addressPicker(value=""){return `<div class="wide"><label>Confirm exact map location *<input id="order-address" name="mapAddress" type="text" required maxlength="500" autocomplete="off" value="${clean(value)}" placeholder="Search a Canadian address" role="combobox" aria-autocomplete="list" aria-expanded="false" aria-controls="addresses"></label><div id="addresses" role="listbox" aria-label="Suggested addresses"></div><small id="address-status" role="status">Select the exact address from the suggestions so the technician gets a map pin.</small></div>`;}\n    function assignmentForm(o){')
s=replace_once(s,'      const ids=crewIds(o);','      const ids=crewIds(o);\n      const needsMapPin=!validCoordinates(o);\n      let selectedLocation;')
s=replace_once(s,'        field("end","End",local(end),"datetime-local",true),','        field("end","End",local(end),"datetime-local",true),\n        needsMapPin?addressPicker(o.address||""):info([["Map location","Confirmed coordinates available"]]),')
s=replace_once(s,'        await store.assignOrder({workOrderId:o.key,','        if(needsMapPin){\n          const location=await selectedLocation();\n          if(!validCoordinates(location))throw Error("Select the exact map address from the suggestions before assigning.");\n          await store.saveOrderLocation(current,location);\n        }\n        await store.assignOrder({workOrderId:o.key,')
s=replace_once(s,'      form.start.onchange=()=>','      if(needsMapPin){selectedLocation=addressAutocomplete();}\n      form.start.onchange=()=>')
s=replace_once(s,'return Number.isFinite(latitude)&&Number.isFinite(longitude)?{latitude,longitude}:{};','return validCoordinates({latitude,longitude})?{latitude,longitude}:{};')
s=replace_once(s,'      input.onblur=()=>{if(!selection){request?.abort();hide();}};','      input.onfocus=()=>{if(!selection&&input.value.trim().length>=3)input.oninput();};\n      input.onblur=()=>{if(!selection){request?.abort();hide();}};')
s=replace_once(s,'{customerId:b.customerId,buildingId:b.key,buildingName:b.name,address:address(b)}','{customerId:b.customerId,buildingId:b.key,buildingName:b.name,address:address(b),...(validCoordinates(b)?{latitude:b.latitude,longitude:b.longitude}:{})}')
updates[p]=s
p=base/'portal-store.js';s=p.read_text();s=replace_once(s,'    async assignOrder(payload) {','''    async saveOrderLocation(order, location) {
      checkSession();
      const {latitude,longitude,address}=location;
      if(!Number.isFinite(latitude)||!Number.isFinite(longitude)||Math.abs(latitude)>90||Math.abs(longitude)>180||(latitude===0&&longitude===0)||!address)throw Error("Select a valid map location.");
      const ref=reference("work_orders",order.key);
      await api.runTransaction(db,async tx=>{
        const snapshot=await tx.get(ref), current=snapshot.data();
        if(!snapshot.exists()||current.status!==order.status||current.assignedAt!==order.assignedAt||current.address!==order.address)throw Error("Work order changed. Reopen it before assigning.");
        tx.update(ref,{latitude,longitude,address});
      });
    },
    async assignOrder(payload) {''');updates[p]=s
for path,content in updates.items(): path.write_text(content)
print('Patched verified unique timeline labels, timeline clocks, single-site zoom, saved-building coordinates and assignment location confirmation.')
