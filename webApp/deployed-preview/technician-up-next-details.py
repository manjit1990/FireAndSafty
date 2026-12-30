"""Update the exact Home-only compiled overlay to preserve existing navigation."""
from pathlib import Path
import sys
p=Path(sys.argv[1])/'webApp.js';s=p.read_text()
def swap(a,b):
 global s
 assert s.count(a)==1,(a,s.count(a))
 s=s.replace(a,b,1)
swap('her(n,r),Fr,54)','her(n,r,s),Fr,54)')
swap('function her(r,n){','function her(r,n,openOrder){')
swap('n.buc_1.__fsUpcoming=n.auc_1;ylr(u,n.buc_1,null,i,6,4);','n.buc_1.__fsUpcoming=n.auc_1;ylr(u,n.buc_1,function(id){var orders=n.auc_1.l();while(orders.m()){var order=orders.n();if(order.ps5_1===id){openOrder(order);break}}return ir},i,6,0);')
swap('n&&!r.auc_1.s()?Xa(t+166):t','n&&!r.auc_1.s()?Xa(t+212):t')
swap('/technician-up-next.js?v=20261230','/technician-up-next.js?v=20261230-details')
p.write_text(s)
