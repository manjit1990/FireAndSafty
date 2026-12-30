from pathlib import Path
import sys,hashlib
root=Path(sys.argv[1]).resolve()
expected={'index.html': 'e2d43108ec6dc5ed2ff7022f3148389caf88057564f3666cfc06b41450e30551', 'portal.js': 'f5746e251d3384c5a37fb360927999e6d618b137f88743f292818c56711a1c4f', 'webApp.js': 'c855ade82de9e66d7be6e4ffd8caf772bc52c439123ae4f9a06dce2f84ec5852'}
for filename,digest in expected.items():
    if hashlib.sha256((root/filename).read_bytes()).hexdigest()!=digest: raise SystemExit('Unexpected input version: '+filename)
p=root/'portal.js'
s=p.read_text()
def one(a,b):
 global s
 assert s.count(a)==1,(a[:100],s.count(a))
 s=s.replace(a,b,1)
one('const address = b=>[b.street,b.city,[b.province,b.postalCode].filter(Boolean).join(" ")].filter(Boolean).join(", ");','const address = b=>b.mapAddress||[b.street,b.city,[b.province,b.postalCode].filter(Boolean).join(" ")].filter(Boolean).join(", ");')
one('const c=customer();\n      modal(b?"Edit building":"Add building"', 'const c=customer();\n      let selectedLocation;\n      modal(b?"Edit building":"Add building"')
one('field("instructions","Site instructions",b?.instructions,"textarea",false,true)\n      ),"Save building",async values=>{\n        const id=await store.save("buildings",b,{...values,customerId:c.key});','''field("instructions","Site instructions",b?.instructions,"textarea",false,true),
        !b?addressPicker(""):""
      ),"Save building",async values=>{
        const {mapAddress,...buildingValues}=values;
        let location={};
        if(!b){
          const selected=await selectedLocation();
          if(!validCoordinates(selected))throw Error("Select the exact building address from the suggestions to save its map pin.");
          location={mapAddress:selected.address,latitude:selected.latitude,longitude:selected.longitude};
        }else if(["street","city","province","postalCode"].some(k=>buildingValues[k]!==String(b[k]??""))){
          // An edited old address must never retain coordinates for a different site.
          location={mapAddress:null,latitude:null,longitude:null};
        }
        const id=await store.save("buildings",b,{...buildingValues,...location,customerId:c.key});''')
one('return ()=>{state.site=id;state.tab="overview";notice("Building saved");};\n      });\n    }\n    function editEntry','''return ()=>{state.site=id;state.tab="overview";notice("Building saved");};
      });
      if(!b){
        selectedLocation=addressAutocomplete();
        const form=dialog.querySelector("form").elements,input=form.mapAddress;
        input.addEventListener("focus",()=>{
          if(!input.value.trim()){
            input.value=[form.street.value,form.city.value,[form.province.value,form.postalCode.value].filter(Boolean).join(" ")].filter(Boolean).join(", ");
            if(input.value.trim().length>=3)input.oninput();
          }
        });
        for(const k of ["street","city","province","postalCode"]){form[k].addEventListener("input",()=>{
          input.value=[form.street.value,form.city.value,[form.province.value,form.postalCode.value].filter(Boolean).join(" ")].filter(Boolean).join(", ");
          input.oninput();
        });}
      }
    }
    function editEntry''')
one('''      input.onblur=()=>{if(!selection){request?.abort();hide();}};
      list.onmousedown=e=>e.preventDefault();
      list.onclick=e=>{''','''      input.onblur=()=>{if(!selection){request?.abort();hide();}};
      // Choose before blur on iOS touch and pointer input, without relying on a later click.
      list.onpointerdown=e=>{
        const row=e.target.closest("[data-index]");
        if(row){e.preventDefault();choose(Number(row.dataset.index));}
      };
      list.onmousedown=e=>e.preventDefault();
      list.onclick=e=>{''')
one('''        '<div class="wide" id="site-preview"></div>']),''','''        '<div class="wide" id="site-preview"></div>',
          '<div class="wide" id="site-map-confirm">'+addressPicker("")+'</div>']),''')
one('''        const id="WO-"+crypto.randomUUID();
        const order={id,...(manual?{buildingName:v.buildingName,...await selectedAddress()}:{customerId:b.customerId,buildingId:b.key,buildingName:b.name,address:address(b),...(validCoordinates(b)?{latitude:b.latitude,longitude:b.longitude}:{})}),''','''        const id="WO-"+crypto.randomUUID();
        const location=manual||!validCoordinates(b)?await selectedAddress():{address:address(b),latitude:b.latitude,longitude:b.longitude};
        if(!validCoordinates(location))throw Error("Choose the exact address from the suggestions before creating this work order.");
        const order={id,...(manual?{buildingName:v.buildingName,...location}:{customerId:b.customerId,buildingId:b.key,buildingName:b.name,...location}),''')
one('''      if(manual){selectedAddress=addressAutocomplete();return;}
      const form=dialog.querySelector("form").elements;''','''      selectedAddress=addressAutocomplete();
      if(manual)return;
      const form=dialog.querySelector("form").elements;''')
one('''        selectedRevision=b?.revision;
        form.instructions.value=b?.instructions||"";''','''        selectedRevision=b?.revision;
        const needsLocation=!!b&&!validCoordinates(b);
        $("#site-map-confirm").hidden=!needsLocation;
        form.mapAddress.required=needsLocation;
        form.mapAddress.value=needsLocation?address(b):"";
        form.mapAddress.oninput();
        form.instructions.value=b?.instructions||"";''')
# Show clear confirmation state for new selection.
one('''          status.textContent="";
          const {latitude,longitude}=result;
          return validCoordinates({latitude,longitude})?{latitude,longitude}:{};''','''          const {latitude,longitude}=result;
          if(!validCoordinates({latitude,longitude})){status.textContent="No valid map location returned. Select another exact address.";return {};}
          status.textContent="Map location confirmed ✓";
          return {latitude,longitude};''')
p.write_text(s)
# Explicit, self-contained marker image avoiding Safari srcdoc's default relative image URL logic.
p=root/'webApp.js'
s=p.read_text()
a="const marker = L.marker([item.lat, item.lng]).addTo(group);"
b="""const pinIcon = L.icon({iconUrl: new URL('/leaflet/images/marker-icon.png', window.parent.location.origin).href, iconRetinaUrl: new URL('/leaflet/images/marker-icon-2x.png', window.parent.location.origin).href, shadowUrl: new URL('/leaflet/images/marker-shadow.png', window.parent.location.origin).href, iconSize:[25,41], iconAnchor:[12,41], popupAnchor:[1,-34], shadowSize:[41,41]});\\n                const marker = L.marker([item.lat, item.lng], {icon: pinIcon}).addTo(group);"""
assert s.count(a)==1
s=s.replace(a,b,1)
p.write_text(s)
p=root/'index.html'
s=p.read_text().replace('v=20261230-technician','v=20261230-map-confirmed')
p.write_text(s)
