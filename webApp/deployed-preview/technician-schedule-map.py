"""Schedule-only carousel overlay for the tested deployed bundle, leaving Home unchanged."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js';s=p.read_text()
def swap(a,b):
 global s
 assert s.count(a)==1,(a[:100],s.count(a))
 s=s.replace(a,b,1)
# Route the existing Schedule map to the module-scoped helper (prevent hoisted local alias collisions).
swap('ylr(bs,d,xs,gs,0,0);gs.p30()', 'fsRenderScheduleMap(ms,d,c,gs);gs.p30()')
swap('if(Mi==null){gs.o30(-1571777057)', 'if(_||Mi==null){gs.o30(-1571777057)')
swap('function ylr(r,n,t,e,a,i){','var fsScheduleMapLists=new WeakMap();function fsRenderScheduleMap(modifier,orders,openOrder,composer){var mapOrders=fsScheduleMapLists.get(orders);if(!mapOrders){mapOrders={__fsScheduleCarousel:true,l:function(){return orders.l()}};fsScheduleMapLists.set(orders,mapOrders)}ylr(modifier,mapOrders,function(id){var it=orders.l();while(it.m()){var order=it.n();if(order.ps5_1===id){openOrder(order);break}}return ir},composer,0,0)}function ylr(r,n,t,e,a,i){')
# HTML renderer uses a separate mode flag, same escaped order payload and existing pin data.
swap('var fsOrders=[];if(r.__fsUpcoming){var fsIt=r.__fsUpcoming.l();','var fsOrders=[];var fsSchedule=!!r.__fsScheduleCarousel;var fsSource=fsSchedule?r:r.__fsUpcoming;if(fsSource){var fsIt=fsSource.l();')
swap(r'          <script src="/technician-up-next.js?v=20261230-details"><\/script>\n',r'          <script src="/technician-up-next.js?v=20261230-details"><\/script>\n          <script src="/technician-schedule-map.js?v=20261230-map-cards"><\/script>\n')
swap(r'const upcoming = ["+fsUpcoming+"];\n',r'const upcoming = ["+fsUpcoming+"];\n            const scheduleCarousel = "+(fsSchedule?"true":"false")+";\n')
swap(r'              const group = L.featureGroup().addTo(map);\n',r'              const group = L.featureGroup().addTo(map);\n              const pins = new Map(); let selectScheduleCard = null;\n')
swap(r"                marker.on('click', () => window.frameElement.selectPin(item.id));\n",r"                pins.set(String(item.id), marker);\n                marker.on('click', () => scheduleCarousel ? selectScheduleCard?.(item.id) : window.frameElement.selectPin(item.id));\n")
swap(r'              if (upcoming.length) window.mountTechnicianUpNext(map, upcoming, markers);\n',r'              if (scheduleCarousel) selectScheduleCard=window.mountTechnicianScheduleMap(map, upcoming, markers, group, pins);\n              else if (upcoming.length) window.mountTechnicianUpNext(map, upcoming, markers);\n')
p.write_text(s)
