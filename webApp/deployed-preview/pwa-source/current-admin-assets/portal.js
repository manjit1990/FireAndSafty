(() => {
  "use strict";
  const paths = {
    dashboard: "M3 3h7v8H3z M14 3h7v5h-7z M3 15h7v6H3z M14 12h7v9h-7z",
    orders: "M9 5H5v16h14V5h-4 M9 3h6v4H9z M9 12h6 M9 16h4",
    customers: "M15 21v-2a5 5 0 0 0-5-5H7a5 5 0 0 0-5 5v2 M12 7a3.5 3.5 0 1 1-7 0 3.5 3.5 0 1 1 7 0 M16 4a3 3 0 0 1 0 6 M18 14q4 1 4 6",
    buildings: "M3 21h18 M5 21V4l10-2v19 M15 9h5v12 M9 7h2 M9 11h2 M9 15h2",
    techs: "M3 13h18 M5 13v-2a7 7 0 0 1 4-6 M15 5a7 7 0 0 1 4 6v2 M10 9V3h4v6 M6 16a6 6 0 0 0 12 0",
    invoices: "M5 3l3 2 4-2 4 2 3-2v18l-3-2-4 2-4-2-3 2z M9 9h6 M9 13h6",
    reports: "M3 3v18h18 M8 16v-5 M13 16V6 M18 16V9",
    settings: "M3 6h5m4 0h9M3 18h9m4 0h5M3 12h11m4 0h3 M12 6a2 2 0 1 1-4 0 2 2 0 0 1 4 0 M18 12a2 2 0 1 1-4 0 2 2 0 0 1 4 0 M16 18a2 2 0 1 1-4 0 2 2 0 0 1 4 0",
    chat: "M21 11a9 8 0 0 1-9 8 11 11 0 0 1-4-1L3 20l1.5-5A9 8 0 1 1 21 11 M8 10h8m-8 4h5",
    expand: "M9 4H4v5 M15 4h5v5 M4 15v5h5 M20 15v5h-5",
    shrink: "M4 9h5V4 M20 9h-5V4 M9 20v-5H4 M15 20v-5h5",
    plus: "M12 5v14M5 12h14", right: "M9 6l6 6-6 6", left: "M15 6l-6 6 6 6",
    close: "M6 6l12 12M6 18 18 6", menu: "M3 6h18M3 12h18M3 18h18",
    search: "M17 10a7 7 0 1 1-14 0 7 7 0 1 1 14 0 M15 15l6 6",
    done: "M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0M7 12l3 3 7-7",
    alert: "M12 3 1 21h22zM12 9v4m0 4h.01",
    calendar: "M3 5h18v16H3zM3 10h18M7 3v4m10-4v4M7 14h2m3 0h2m3 0h.1M7 17h2m3 0h2",
    clock: "M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0M12 6v6l4 2",
    logout: "M10 4H4v16h6M10 12h11m-4-4 4 4-4 4",
    edit: "M4 16 17 3l4 4L8 20l-5 1zM14 6l4 4",
    download: "M12 3v12m-5-5 5 5 5-5M4 16v5h16v-5",
    link: "M9 15 15 9M8 9l4-4a5 5 0 0 1 7 7l-3 3M16 15l-4 4a5 5 0 0 1-7-7l3-3",
  };
  const pages = { dashboard:"Dashboard", orders:"Work orders", customers:"Customers", techs:"Technicians",
    invoices:"Invoices", reports:"Reports", settings:"Settings" };
  const sources = ["work_orders", "customers", "buildings", "users", "invoices", "time_entries"];
  const clean = value => String(value ?? "").replace(/[&<>"']/g, c => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"})[c]);
  const icon = name => `<svg aria-hidden="true" viewBox="0 0 24 24"><path d="${paths[name]}"/></svg>`;
  const label = s => String(s || "").replaceAll("_", " ").toLowerCase().replace(/^./, x => x.toUpperCase());
  const initials = s => clean(String(s || "?").split(/\s+/).slice(0,2).map(x=>x[0]).join("").toUpperCase());
  const dateKey = (offset=0) => {
    const d = new Date(); d.setDate(d.getDate()+offset);
    return [d.getFullYear(),String(d.getMonth()+1).padStart(2,"0"),String(d.getDate()).padStart(2,"0")].join("-");
  };
  const date = (value, opts={month:"short", day:"numeric",year:"numeric"}) => {
    if (!value) return "—";
    const d = new Date(String(value).slice(0,10)+"T12:00:00");
    return Number.isNaN(d.valueOf()) ? "—" : d.toLocaleDateString("en-US",opts);
  };
  const money = amount => Number(amount||0).toLocaleString("en-CA",{style:"currency",currency:"CAD"});
  const action = (cmd,id="") => `data-action="${cmd}" data-id="${clean(id)}"`;
  const button = (cmd, title, symbol="", id="", kind="") =>
    `<button type="button" class="${kind}" ${action(cmd,id)}>${symbol?icon(symbol):""}${clean(title)}</button>`;
  const small = (cmd,title,symbol,id="") => `<button type="button" class="icon" aria-label="${clean(title)}" title="${clean(title)}" ${action(cmd,id)}>${icon(symbol)}</button>`;
  const badge = status => `<span class="badge ${clean(String(status||"").toLowerCase().replace(/[^\w]/g,""))}">${clean(status==="NEW"?"Unassigned":label(status))}</span>`;
  const cell = (title,sub="") => `<strong>${clean(title||"—")}</strong>${sub?`<small>${clean(sub)}</small>`:""}`;
  const fullName = user=>[user.firstName,user.lastName].filter(Boolean).join(" ") || user.email || "Team member";
  const address = b=>b.mapAddress||[b.street,b.city,[b.province,b.postalCode].filter(Boolean).join(" ")].filter(Boolean).join(", ");
  const validCoordinates = o=>Number.isFinite(o?.latitude)&&Number.isFinite(o?.longitude)&&Math.abs(o.latitude)<=90&&Math.abs(o.longitude)<=180&&(o.latitude!==0||o.longitude!==0);
  const closed = o=>["COMPLETED","CANCELLED"].includes(o.status);
  const overdue = o=>{
    const inProgress=["STARTED","IN_PROGRESS"].includes(o.status);
    const deadline=inProgress?o.scheduledEnd:o.scheduledAt;
    const millis=inProgress?o.scheduledEndEpochMs:o.scheduledStartEpochMs;
    return !closed(o) && (millis>0?Number(millis):Date.parse(deadline))<Date.now();
  };
  const needsAttention = o=>o.status==="NEW"||o.status==="REPAIR_REQUIRED"||overdue(o);
  const orderDate = o=>o.scheduledAt?.slice(0,10);
  const visitStart = o=>o.scheduledStartEpochMs>0?Number(o.scheduledStartEpochMs):Date.parse(o.scheduledAt);
  const upcomingVisit = o=>["ASSIGNED","ACCEPTED","EN_ROUTE","ON_SITE"].includes(o.status) && visitStart(o)>Date.now();
  const when = o=>o.scheduledAt?cell(date(o.scheduledAt),o.scheduledAt.slice(11,16)+(o.scheduledEnd?" – "+o.scheduledEnd.slice(11,16):"")):"Unscheduled";
  const status = o=>overdue(o)?"OVERDUE":o.status;
  const table = (head,rows,empty="No matching records") => rows.length ?
    `<div class="tablewrap"><table><thead><tr>${head.map(h=>`<th>${h}</th>`).join("")}</tr></thead><tbody>${rows.join("")}</tbody></table></div>` :
    `<div class="empty">${icon("orders")}<strong>${clean(empty)}</strong></div>`;
  const card = (title,body,actions="")=>`<section class="panel"><div class="section-title"><h2>${clean(title)}</h2>${actions}</div>${body}</section>`;
  const info = pairs=>`<dl>${pairs.map(([k,v])=>`<div><dt>${k}</dt><dd>${clean(v||"—")}</dd></div>`).join("")}</dl>`;
  const choices=(values,current)=>values.map(([value,text])=>`<option value="${clean(value)}" ${value===current?"selected":""}>${clean(text)}</option>`).join("");
  const titleBar=(title,sub,actions="")=>`<div class="headline"><div><h1>${clean(title)}</h1><p>${clean(sub)}</p></div><div class="actions">${actions}</div></div>`;
  const newOrder = (key="")=>button("new-order","New work order","plus",key,"primary");
  const buildingTabs = {overview:"Overview",equipment:"Equipment",history:"Inspections",deficiencies:"Deficiencies",upcoming:"Upcoming",documents:"Documents",invoices:"Invoices"};
  const itemTitles = {contacts:"Emergency contact",equipment:"Equipment",deficiencies:"Deficiency",documents:"Document",contracts:"Service contract"};
  const serviceTypes = ["MONTHLY INSPECTION","ANNUAL INSPECTION","INSPECTION","REPAIR","MAINTENANCE","EMERGENCY"];
  const orderFilters = {all:"All orders",attention:"Needs attention",due:"Overdue",new:"Unassigned",active:"Active orders",repair:"Repair required",completed:"Completed",cancelled:"Cancelled"};
  Object.assign(orderFilters,{assigned:"Assigned",accepted:"Accepted",en_route:"En route",on_site:"On site",started:"Started",in_progress:"In progress",upcoming:"Upcoming",unscheduled:"Unscheduled"});
  const crew=o=>(o.assignedTechnicians||[]).filter(Boolean);
  const crewIds=o=>[...new Set([o.technicianId,...(o.assignedTechnicianIds||[]),...crew(o).map(t=>t.id)].filter(Boolean))];
  const orderMatches = (o,f)=>({
    upcoming:upcomingVisit(o),unscheduled:!closed(o)&&!o.scheduledAt,
    all:true, attention:needsAttention(o), due:overdue(o), new:o.status==="NEW", active:!closed(o),
    repair:o.status==="REPAIR_REQUIRED",completed:o.status==="COMPLETED",cancelled:o.status==="CANCELLED"
  })[f] ?? (o.status===f.toUpperCase());
  const themeKey="torbram.admin.theme";
  let destroy, updateUnread;
  // Only navigation survives a round trip to a shared screen. Never cache customer data here.
  let previous;
  function mount(root,store,uid,name,dispatch) {
    destroy?.();
    const state = previous?.uid===uid ? previous : {uid,page:"dashboard",customer:"",site:"",tab:"overview",filter:"all",query:"",day:0};
    previous=null;
    const data=Object.fromEntries(sources.map(key=>[key,[]]));
    const loading=new Set(sources);
    const failed=new Set();
    const listeners=new Map();
    const controller=new AbortController();
    const listen=(node,event,fn)=>node.addEventListener(event,fn,{signal:controller.signal});
    // Keep scrolling inside the HTML workspace independent of Compose's input handlers.
    for(const event of ["wheel","touchstart","touchmove","touchend","touchcancel"]){
      root.addEventListener(event,e=>e.stopPropagation(),{passive:true,signal:controller.signal});
    }
    const get=(table,key)=>data[table].find(x=>x.key===key);
    const customer=()=>get("customers",state.customer);
    const buildings=()=>data.buildings.filter(b=>b.customerId===state.customer);
    const site=()=>buildings().find(b=>b.key===state.site) || buildings()[0];
    const siteOrders=b=>data.work_orders.filter(o=>o.buildingId===b.key && o.customerId===b.customerId);
    const techs=()=>data.users.filter(u=>String(u.role).toUpperCase()==="TECHNICIAN");
    const matches=(...values)=>values.join(" ").toLowerCase().includes(state.query.trim().toLowerCase());
    const open = (cmd,id="")=>dispatch(cmd,id);
    const sortedOrders=()=>data.work_orders.slice().sort((a,b)=>Number(closed(a))-Number(closed(b))||String(a.scheduledAt||"").localeCompare(b.scheduledAt||"")||b.key.localeCompare(a.key));
    const theme=()=>root.dataset.theme=localStorage.getItem(themeKey)||"system";
    theme();
    root.innerHTML=`<div class="shell">
      <aside><div class="brand"><svg class="logo" viewBox="0 0 40 46" aria-hidden="true"><path fill="currentColor" d="M20 1C23 15 38 17 38 29a18 18 0 0 1-36 0C2 20 8 15 11 10c1 6 4 8 4 8S21 10 20 1Z"/><path fill="#fff" d="M20 20c1 7 9 9 8 16a8 8 0 0 1-16 0c0-5 6-8 8-16"/></svg><div>TORBRAM<small>FIRE PROTECTION</small></div></div>
      <nav><div class="navtitle">Workspace</div>${Object.entries(pages).map(([key,text])=>
        (key==="invoices"?'<div class="navtitle">Business</div>':"")+button("nav",text,key,key,"navlink")).join("")}</nav>
      <div class="identity"><span class="avatar">${initials(name)}</span><div>${cell(name,"Administrator")}</div>${small("logout","Sign out","logout")}</div></aside>
      <div class="workspace"><header>${small("menu","Toggle menu","menu")}<div class="crumb"></div><div class="head-actions">
      <button type="button" class="chat" data-action="messages" title="Messages">${icon("chat")}<span>Messages</span> <b hidden></b></button>
      <button type="button" data-action="fullscreen"></button></div></header>
      <main tabindex="-1"><div class="page"></div></main></div></div>
      <dialog></dialog><div class="toast" role="status" hidden></div>`;
    const $=selector=>root.querySelector(selector);
    const dialog=$("dialog");
    let timeout, disposed=false, saving=false;
    updateUnread=n=>{const pill=$(".chat b"); pill.hidden=!n; pill.textContent=n>99?"99+":n;};
    function notice(text){
      const toast=$(".toast"); toast.textContent=text; toast.hidden=false;
      clearTimeout(timeout);timeout=setTimeout(()=>toast.hidden=true,3500);
    }
    // Keep the shared Compose screens and dialogs visible in the same full-screen document.
    const screenRoot=document.documentElement;
    const enterScreen=screenRoot.requestFullscreen || screenRoot.webkitRequestFullscreen;
    const exitScreen=document.exitFullscreen || document.webkitExitFullscreen;
    const inFullScreen=()=>(document.fullscreenElement || document.webkitFullscreenElement)===screenRoot;
    const screenButton=$('[data-action="fullscreen"]');
    function syncScreen(){
      const active=inFullScreen();
      const title=active?"Exit full screen":"Full screen";
      screenButton.title=title;
      screenButton.setAttribute("aria-label",title);
      screenButton.innerHTML=icon(active?"shrink":"expand")+'<span>'+title+'</span>';
      $(".shell").classList.toggle("fullscreen",active);
    }
    function screenError(){
      if(!disposed)notice("Full screen is unavailable. Try your browser’s full screen option.");
    }
    async function toggleScreen(){
      try {
        if(inFullScreen())await exitScreen.call(document);
        else await enterScreen.call(screenRoot);
      } catch {screenError();}
    }
    if(enterScreen && exitScreen && (document.fullscreenEnabled ?? document.webkitFullscreenEnabled)){
      listen(document,"fullscreenchange",syncScreen);
      listen(document,"webkitfullscreenchange",syncScreen);
      listen(document,"webkitfullscreenerror",screenError);
      syncScreen();
    }else screenButton.remove();
    function navigate(page,filter="all"){
      Object.assign(state,{page,filter,tech:"",date:"",query:"",customer:"",site:"",tab:"overview"});
      $(".shell").classList.remove("expanded");
      draw(true);
    }
    function search(hint){
      return `<label class="search">${icon("search")}<input aria-label="${hint}" type="search" placeholder="${hint}" value="${clean(state.query)}"></label>`;
    }
    const orderAddress=o=>o.address?'<button type="button" class="text order-address" '+action("order-map",o.key)+' aria-label="Show site location on map: '+clean(o.address)+'">'+clean(o.address)+'</button>':'<small class="order-address">Address not provided</small>';
    function orderTable(orders,empty){
      return table(["Work order","Service","Schedule","Technician","Status",""],orders.map(o=>`<tr>
        <td><button class="text" ${action("order",o.key)}>${clean(o.buildingName||o.key)}</button>${orderAddress(o)}<small>${clean(o.key)}</small></td>
        <td>${cell(label(o.type),label(o.priority)+" priority")}</td><td>${when(o)}</td>
        <td>${clean(crew(o).map(t=>t.name).join(", ")||o.technicianName||"—")}</td>
        <td>${badge(o.status)}${overdue(o)?badge("OVERDUE"):""}</td><td>${assignButton(o)}${small("order","Open work order","right",o.key)}</td></tr>`),empty);
    }
    function invoiceTable(list){
      return table(["Invoice","Customer","Due date","Total","Status",""],list.map(i=>`<tr>
        <td>${clean(i.id)}</td><td>${cell(i.customerName,i.buildingName)}</td><td>${date(i.dueDate)}</td>
        <td>${money(i.totalAmount)}</td><td>${badge(i.status)}</td>
        <td>${button("invoice","Open","",i.workOrderId,"text")}</td></tr>`),"No invoices found");
    }
    const tiles=stats=>`<div class="metrics">${stats.map(([text,count,symbol,tone,cmd,id])=>`<button class="metric ${tone}" ${action(cmd,id)}>
      <span class="symbol">${icon(symbol)}</span><span><small>${text}</small><b>${count}</b></span>${icon("right")}</button>`).join("")}</div>`;
    function dashboard(){
      const orders=sortedOrders(), active=orders.filter(o=>!closed(o)), assigned=active.filter(o=>o.status!=="NEW");
      const count=f=>orders.filter(o=>orderMatches(o,f)).length;
      const upcoming=orders.filter(o=>orderDate(o)===dateKey(state.day)&&o.status!=="CANCELLED").sort((a,b)=>a.scheduledAt.localeCompare(b.scheduledAt));
      const days=Array.from({length:7},(_,i)=>Math.floor(state.day/7)*7+i);
      const queue=active.filter(needsAttention)
        .sort((a,b)=>Number(overdue(b))-Number(overdue(a))||Number(b.priority==="CRITICAL")-Number(a.priority==="CRITICAL"));
      const overview=tiles([
        ["Active orders",active.length,"orders","blue","orders-filter","active"],
        ["Unassigned",count("new"),"clock","amber","orders-filter","new"],
        ["Overdue",count("due"),"alert","red","orders-filter","due"],
        ["Completed",count("completed"),"done","green","orders-filter","completed"]
      ]);
      const calendar=`<div class="week">${days.map(n=>{
        const key=dateKey(n), total=orders.filter(o=>orderDate(o)===key&&o.status!=="CANCELLED").length;
        return `<button class="${state.day===n?"selected":""}" ${action("day",n)}>
          <span>${n===0?"Today":date(key,{weekday:"short"})}</span><b>${date(key,{day:"numeric"})}</b><small>${total} visit${total===1?"":"s"}</small></button>`;
      }).join("")}</div>`;
      const schedule=card("Service schedule",calendar+`<div class="agenda">${upcoming.length?upcoming.map(o=>`<div class="visit-row"><button class="visit" ${action("order",o.key)}>
        <time>${clean(o.scheduledAt.slice(11,16))}</time><span>${cell(o.buildingName,[label(o.type),o.technicianName].filter(Boolean).join(" · "))}</span>
        ${badge(status(o))}${icon("right")}</button>${orderAddress(o)}</div>`).join(""):`<div class="empty">${icon("calendar")}<strong>No visits scheduled for ${date(dateKey(state.day),{month:"short",day:"numeric"})}</strong>${button("orders-filter","View unassigned orders","","new","text")}</div>`}</div>`,
        `<div class="actions">${small("day","Previous week","left",state.day-7)}${button("day",date(dateKey(state.day),{month:"long",year:"numeric"}),"",0,"text")}${small("day","Next week","right",state.day+7)}</div>`);
      const attention=card("Needs attention",queue.length?queue.slice(0,5).map(o=>`<div class="issue-row"><button class="issue" ${action("order",o.key)}>
        <span class="dot ${overdue(o)?"red":"amber"}"></span><span>${cell(o.buildingName,label(status(o)==="NEW"?"Unassigned":status(o))+" · "+label(o.priority)+" priority")}</span>${icon("right")}</button>${orderAddress(o)}</div>`).join(""):'<div class="empty">All caught up</div>',`<div class="actions">${queue.length>5?button("orders-filter","View all","right","attention","text"):""}<span class="count">${queue.length}</span></div>`);
      return titleBar("Dashboard",date(dateKey(),{weekday:"long",month:"long",day:"numeric",year:"numeric"}),newOrder())+overview+
        `<div class="dashboard-grid">${schedule}${attention}</div>`+
        card("Work orders",orderTable([...queue,...assigned.filter(o=>!queue.includes(o))].slice(0,6),"No active work orders"),button("nav","View all","right","orders","text"));
    }
    function ordersPage(){
      const rows=sortedOrders().filter(o=>orderMatches(o,state.filter)&&
        (!state.tech||crewIds(o).includes(state.tech))&&(!state.date||orderDate(o)===state.date)&&
        matches(o.key,o.buildingName,o.address,o.technicianName,...crew(o).map(t=>t.name),o.type,o.priority,label(o.status),orderDate(o),get("customers",o.customerId)?.name));
      return titleBar("Work orders","Schedule visits and track work through completion.",newOrder())+
        `<section class="panel"><div class="toolbar">${search("Search orders, sites or technicians")}<select id="filter" aria-label="Order status">${choices(Object.entries(orderFilters),state.filter)}</select>
          <select id="tech-filter" aria-label="Technician">${choices([["","All technicians"],...techs().map(t=>[t.key,fullName(t)])],state.tech)}</select>
          <input id="date-filter" type="date" aria-label="Visit date" value="${clean(state.date)}">
          ${button("nav","Clear filters","","orders","text")}<small>${rows.length} results</small></div>${orderTable(rows)}</section>`;
    }
    function customersPage(){
      const c=customer();
      if(c) return profile(c);
      const rows=data.customers.filter(x=>matches(x.name,x.contact,x.email,x.phone,
        ...data.buildings.filter(b=>b.customerId===x.key).map(b=>b.name+" "+address(b))));
      return titleBar("Customers",`${data.customers.length} customers · ${data.buildings.length} buildings`,button("customer-form","Add customer","plus","","primary"))+
        `<section class="panel"><div class="toolbar">${search("Search customers, contacts or buildings")}</div>`+
        table(["Customer","Primary contact","Buildings","Open orders",""],rows.map(x=>{
          const sites=data.buildings.filter(b=>b.customerId===x.key);
          const active=data.work_orders.filter(o=>o.customerId===x.key&&!closed(o));
          return `<tr><td><button class="person text" ${action("customer",x.key)}><span class="avatar" aria-hidden="true">${initials(x.name)}</span>${clean(x.name)}</button></td>
            <td>${cell(x.contact,x.email||x.phone)}</td><td>${sites.length}</td><td>${active.length}</td><td>${small("customer","Open customer","right",x.key)}</td></tr>`;
        }),state.query?"No matching customers":"Add a customer to start a building directory")+"</section>";
    }
    function profile(c){
      const list=buildings(), b=site();
      const details=card("Customer information",info([["Contact",c.contact],["Phone",c.phone],["Email",c.email]])+
        '<h3>Billing information</h3>'+info([["Billing email",c.billingEmail||c.email],["Address",c.billingAddress]])+
        '<h3>Service contracts</h3>'+entries(c,"contracts"));
      const directory=card("Buildings",list.length?list.map(x=>`<button class="issue site ${x.key===b.key?"current":""}" ${action("site",x.key)}>
        ${icon("buildings")}<span>${cell(x.name,x.city)}</span>${icon("right")}</button>`).join(""):'<p class="inset">No buildings yet</p>',small("building-form","Add building","plus"));
      return titleBar(c.name,"Customer profile",button("customer-form","Edit customer","edit",c.key)+button("building-form","Add building","plus","","primary"))+
        `<div class="profile"><div class="stack">${directory}${details}</div>
         <div class="stack">${b?sitePanel(b):card("Building details",'<div class="empty">Add the first building to manage site information and service records.</div>')}</div></div>`;
    }
    function entries(parent,kind){
      const items=parent[kind]||[];
      const rows=items.map((x,i)=>{
        const meta={
          equipment:[x.type,x.serial,x.location,x.due?"Next service "+date(x.due):""],
          contacts:[x.position,x.phone],deficiencies:[x.location,x.description,x.due?"Due "+date(x.due):""],
          contracts:[x.terms,x.due?"Ends "+date(x.due):""],documents:[x.description]
        }[kind];
        const title=kind==="documents" && /^https:\/\//i.test(x.url)?
          `<a href="${clean(x.url)}" target="_blank" rel="noopener noreferrer">${clean(x.name)}</a>`:`<strong>${clean(x.name)}</strong>`;
        return `<div class="entry"><div>${title}<small>${clean(meta.filter(Boolean).join(" · "))}</small></div>
          ${x.status?badge(x.status):""}${small("entry","Edit "+itemTitles[kind],"edit",kind+":"+i)}</div>`;
      });
      return rows.join("")+`<div class="inset">${button("entry","Add "+itemTitles[kind].toLowerCase(),"plus",kind,"text")}</div>`;
    }
    function sitePanel(b){
      const orders=siteOrders(b).sort((a,b)=>String(b.scheduledAt||"").localeCompare(a.scheduledAt||""));
      const active=orders.filter(o=>!closed(o));
      const history=orders.filter(o=>o.status==="COMPLETED"||Object.keys(o.completionQuestions||{}).some(k=>k.startsWith("form_")));
      const issues=(b.deficiencies||[]).filter(x=>x && x.status!=="RESOLVED");
      let body;
      switch(state.tab){
        case "overview":
          body=info([["Equipment",String((b.equipment||[]).length)],["Open deficiencies",String(issues.length)],
            ["Open work orders",String(active.length)],["Site instructions",b.instructions]])+
            '<h3>Emergency contacts</h3>'+entries(b,"contacts");break;
        case "history": body=orderTable(history,"No recorded inspections or completed visits");break;
        case "upcoming": body=orderTable(active.filter(upcomingVisit).sort((a,b)=>visitStart(a)-visitStart(b)),"No upcoming visits");break;
        case "invoices": body=invoiceTable(data.invoices.filter(i=>orders.some(o=>o.key===i.workOrderId)));break;
        case "documents": body=entries(b,"documents")+'<h3>Visit reports</h3>'+orderTable(history,"No visit reports");break;
        case "deficiencies":{
          const findings=orders.filter(o=>o.status==="REPAIR_REQUIRED"||Object.entries(o.completionQuestions||{}).some(([k,v])=>k.startsWith("deficiency_")&&v));
          body=entries(b,"deficiencies")+(findings.length?'<h3>Related inspection findings</h3>'+orderTable(findings):"");break;
        }
        default: body=entries(b,state.tab);
      }
      return `<section class="panel"><div class="site-head"><span class="symbol">${icon("buildings")}</span><div>${cell(b.name,address(b))}</div>
        ${small("building-form","Edit building","edit",b.key)}</div><div class="site-actions">${newOrder(b.key)}${button("link","Link existing order","link")}</div>
        <div class="tabs">${Object.entries(buildingTabs).map(([key,text])=>button("tab",text,"",key,state.tab===key?"current":"")).join("")}</div>
        ${body}</section>`;
    }
    let locationPanel;
    function teams(){
      const active=new Set(data.time_entries.filter(e=>!e.clockOutTime).map(e=>e.userId));
      const rows=techs().filter(t=>matches(fullName(t),t.email,t.phoneNumber,...(t.certifications||[])));
      return titleBar("Technicians","Team availability, qualifications and current workload.",button("team","Manage users","customers","","primary"))+
        '<div id="shift-locations"></div>'+
        `<section class="panel"><div class="toolbar">${search("Search technicians or certifications")}</div>`+
        table(["Technician","Phone","Certifications","Open jobs","Shift"],rows.map(t=>`<tr>
        <td>${cell(fullName(t),t.email)}</td><td>${clean(t.phoneNumber||"—")}</td><td>${clean(t.certifications?.join(", ")||"—")}</td>
        <td>${data.work_orders.filter(o=>!closed(o)&&(o.technicianId===t.key||o.assignedTechnicianIds?.includes(t.key))).length}</td>
        <td>${failed.has("time_entries")?"Unavailable":badge(active.has(t.key)?"CLOCKED_IN":"OFF_SHIFT")}</td></tr>`))+"</section>";
    }
    const reportRows=()=>sortedOrders().filter(o=>matches(o.key,o.buildingName,o.address,o.technicianName,o.type)&&
      (o.status==="COMPLETED"||o.status==="REPAIR_REQUIRED"||Object.keys(o.completionQuestions||{}).length));
    function reports(){
      return titleBar("Reports","Visit outcomes, inspection responses and follow-up work.",button("export","Export CSV","download"))+
        `<section class="panel"><div class="toolbar">${search("Search reports")}</div>`+
        table(["Building","Work order","Technician","Visit","Status",""],reportRows().map(o=>`<tr>
        <td>${cell(o.buildingName,o.address)}</td><td>${cell(o.key,label(o.type))}</td><td>${clean(o.technicianName||"—")}</td>
        <td>${date(o.completedAt||o.scheduledAt)}</td><td>${badge(o.status)}</td><td>${button("report","View","",""+o.key,"text")}</td></tr>`),"No visit reports found")+"</section>";
    }
    function exportReports(){
      const rows=[["Work order","Building","Service","Scheduled","Completed","Technician","Outcome","Notes"],
        ...reportRows().map(o=>[o.key,o.buildingName,o.type,o.scheduledAt,o.completedAt,o.technicianName,o.status,o.completionNotes])];
      const csv=rows.map(row=>row.map(value=>{
        const safe=String(value??"").replace(/^(\s*[=+\-@\t\r])/, "'$1").replaceAll('"','""');
        return '"'+safe+'"';
      }).join(",")).join("\r\n");
      const a=document.createElement("a");
      a.href=URL.createObjectURL(new Blob(["\uFEFF"+csv],{type:"text/csv;charset=utf-8"}));
      a.download="visit-reports-"+dateKey()+".csv";a.click();setTimeout(()=>URL.revokeObjectURL(a.href),5000);
    }
    function invoices(){
      const list=data.invoices.filter(i=>matches(i.id,i.customerName,i.buildingName,i.status,i.workOrderId));
      return titleBar("Invoices","Open an invoice to edit a draft, prepare an email or record payment.",button("orders-filter","Completed orders","orders","completed"))+
        `<section class="panel"><div class="toolbar">${search("Search invoices")}</div>${invoiceTable(list)}</section>`;
    }
    function settings(){
      return titleBar("Settings","Portal preferences for this browser.")+
        card("Appearance",`<div class="inset"><label>Colour theme<select id="theme">${choices([["system","Use system setting"],["light","Light"],["dark","Dark"]],root.dataset.theme)}</select></label></div>`)+
        card("Signed in",info([["Administrator",name]])+`<div class="inset">${button("team","Manage users and roles","customers")}</div>`);
    }
    function draw(reset=false){
      if(disposed)return;
      const main=$("main"), oldSearch=$(".search input"), focused=oldSearch && document.activeElement===oldSearch;
      const cursor=oldSearch?.selectionStart;
      const page={dashboard,orders:ordersPage,customers:customersPage,techs:teams,invoices,reports,settings}[state.page];
      root.querySelectorAll(".navlink").forEach(link=>link.classList.toggle("active",link.dataset.id===state.page));
      $(".crumb").innerHTML=`<span>Admin portal</span>${icon("right")}${button("nav",pages[state.page],"",state.page,"text")}${customer()&&state.page==="customers"?icon("right")+"<strong>"+clean(customer().name)+"</strong>":""}`;
      const needed={dashboard:["work_orders"],orders:["work_orders"],customers:["customers","buildings","work_orders","invoices"],techs:["users","time_entries","work_orders"],reports:["work_orders"],invoices:["invoices","work_orders"],settings:[]}[state.page];
      const errors=needed.filter(t=>failed.has(t));
      const warning=errors.length?`<div role="alert" class="warning">Could not load ${errors.map(label).join(", ")}. Check your access or connection. ${button("retry","Retry")}</div>`:"";
      $(".page").innerHTML=warning+(needed.some(t=>loading.has(t))?'<div class="empty">Loading records…</div>':page());
      const slot=$("#shift-locations");
      if(slot && !document.hidden && !failed.has("users")){
        locationPanel??=window.createShiftMap(store,id=>{
          const tech=get("users",id);
          return tech && tech.isActive!==false ? fullName(tech) : "";
        });
        slot.append(locationPanel.element);
        locationPanel.resize();
      }else{
        locationPanel?.destroy();
        locationPanel=null;
      }
      if(reset){main.scrollTop=0;main.focus({preventScroll:true});}
      else if(focused && $(".search input")){
        const field=$(".search input");field.focus({preventScroll:true});field.setSelectionRange(cursor,cursor);
      }
    }
    let orderMap=null;
    function clearOrderMap(){if(orderMap){orderMap.remove();orderMap=null;}}
    function showOrderMap(o){
      if(!o){notice("This work order is no longer available.");return;}
      const valid=validCoordinates(o);
      modal("Site location",`<h3>${clean(o.buildingName||"Work order")}</h3><p class="map-address-label">${clean(o.address||"Address not provided")}</p>`+
        (valid?'<div id="order-site-map" class="order-site-map" role="application" aria-label="Work order site map"></div><small id="order-map-status" role="status">Loading map…</small>':'<p class="warning">No confirmed map location is saved for this work order. Confirm the exact address for a new order before assigning.</p>'));
      if(!valid)return;
      const canvas=$("#order-site-map"),status=$("#order-map-status");
      if(!window.L){status.textContent="Map unavailable. Refresh and try again.";return;}
      try{
        const coords=[o.latitude,o.longitude];
        orderMap=window.L.map(canvas,{scrollWheelZoom:false,zoomControl:true}).setView(coords,16);
        window.L.tileLayer("https://tile.openstreetmap.org/{z}/{x}/{y}.png",{maxZoom:19,attribution:'&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap contributors</a>'}).addTo(orderMap);
        const icon=window.L.icon({iconUrl:"/leaflet/images/marker-icon.png",iconRetinaUrl:"/leaflet/images/marker-icon-2x.png",shadowUrl:"/leaflet/images/marker-shadow.png",iconSize:[25,41],iconAnchor:[12,41],popupAnchor:[1,-34],shadowSize:[41,41]});
        const popup=document.createElement("div");const title=document.createElement("strong");title.textContent=o.buildingName||"Work order";const address=document.createElement("div");address.textContent=o.address||"";popup.append(title,address);
        window.L.marker(coords,{icon}).addTo(orderMap).bindPopup(popup).openPopup();
        status.textContent="Confirmed saved site location";
        setTimeout(()=>{if(canvas.isConnected&&dialog.open)orderMap?.invalidateSize();},50);
      }catch(err){clearOrderMap();status.textContent="Map could not load. Check your connection and try again.";}
    }
    function modal(title,content,submitText,save){
      clearOrderMap();
      dialog.innerHTML=`<form><div class="section-title"><h2>${clean(title)}</h2>${small("dismiss","Close","close")}</div>
        <div class="form-body">${content}<p class="form-error" role="alert" hidden></p></div>
        <footer>${button("dismiss",save?"Cancel":"Close")}${save?`<button type="submit" class="primary">${clean(submitText)}</button>`:""}</footer></form>`;
      if(!dialog.open)dialog.showModal();
      dialog.querySelector("form").onsubmit=async event=>{
        event.preventDefault();
        if(!save || saving)return;
        const form=event.currentTarget;
        const values=Object.fromEntries([...new FormData(form)].map(([key,v])=>[key,v.trim()]));
        const invalid=[...form.elements].find(f=>f.required && !values[f.name]);
        if(invalid){invalid.focus();return;}
        const submit=form.querySelector('[type="submit"]');
        const msg=form.querySelector(".form-error");
        saving=true;msg.hidden=true;
        [...form.elements].forEach(f=>f.disabled=true);submit.textContent="Saving…";
        try{
          const after=await save(values,form);
          if(disposed)return;
          dialog.close();
          if(after)after();
          draw();
        }catch(err){
          if(disposed)return;
          msg.hidden=false;
          msg.textContent=err.code==="permission-denied"?"Your account cannot save this record. Check administrator access.":err.code?"Unable to save changes. Check your connection and try again.":err.message;
          msg.scrollIntoView({block:"nearest"});
        }finally{
          saving=false;
          [...form.elements].forEach(f=>f.disabled=false);submit.textContent=submitText;
        }
      };
    }
    function field(key,title,value="",kind="text",required=false,wide=false){
      const common=`name="${key}" ${required?"required":""}`;
      const control=Array.isArray(kind)?`<select ${common}>${choices(kind,value)}</select>`:
        kind==="textarea"?`<textarea ${common} rows="3" maxlength="4000">${clean(value)}</textarea>`:
        `<input ${common} type="${kind}" maxlength="500" value="${clean(value)}" ${kind==="url"?'pattern="https://.+" title="Use an HTTPS link"':""}>`;
      return `<label class="${wide?"wide":""}">${title}${required?" *":""}${control}</label>`;
    }
    const fields=(...controls)=>`<div class="fields">${controls.join("")}</div>`;
    function customerForm(c){
      modal(c?"Edit customer":"Add customer",fields(
        field("name","Customer or company name",c?.name,"text",true,true),
        field("contact","Contact person",c?.contact,"text",true),field("phone","Phone",c?.phone,"tel"),
        field("email","Contact email",c?.email,"email"),field("billingEmail","Billing email",c?.billingEmail,"email"),
        field("billingAddress","Billing address",c?.billingAddress,"textarea",false,true)
      ),"Save customer",async values=>{
        const key=await store.save("customers",c,values);
        return ()=>{Object.assign(state,{customer:key,query:""});notice("Customer saved");};
      });
    }
    function buildingForm(b){
      const c=customer();
      let selectedLocation;
      modal(b?"Edit building":"Add building",`<p>${clean(c.name)}</p>`+fields(
        field("name","Building name",b?.name,"text",true,true),
        field("street","Street address",b?.street,"text",true,true),
        field("city","City",b?.city,"text",true),field("province","Province or state",b?.province??"ON","text",true),
        field("postalCode","Postal code",b?.postalCode,"text",true),
        field("instructions","Site instructions",b?.instructions,"textarea",false,true),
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
        const id=await store.save("buildings",b,{...buildingValues,...location,customerId:c.key});
        return ()=>{state.site=id;state.tab="overview";notice("Building saved");};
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
    function editEntry(id){
      const [kind,index]=id.split(":");
      const contract=kind==="contracts", record=contract?customer():site();
      const list=[...(record[kind]||[])];
      const old=list[index];
      const input=(key,title,type="text",required=false,wide=false)=>field(key,title,old?.[key],type,required,wide);
      const common=input("name",kind==="contacts"?"Contact name":"Name","text",true,true);
      const dateField=title=>input("due",title,"date");
      const edits={
        contacts:[input("phone","Phone","tel",true),input("position","Role or location")],
        equipment:[input("type","Equipment type","text",true),input("serial","Serial number"),input("location","Location"),dateField("Next service")],
        contracts:[dateField("End date"),input("terms","Services and terms","textarea",false,true)],
        documents:[input("url","Secure document link","url",true,true),input("description","Description","textarea",false,true)],
        deficiencies:[input("location","Location"),dateField("Target date"),input("status","Status",[["OPEN","Open"],["IN_PROGRESS","In progress"],["RESOLVED","Resolved"]]),input("description","Finding and action","textarea",true,true)]
      };
      modal((old?"Edit ":"Add ")+itemTitles[kind].toLowerCase(),fields(common,...edits[kind]),"Save",async values=>{
        if(old)list[index]=values;
        // Rebuild from the original array on retry so a failed add cannot be duplicated.
        const updated=old?list:[...(record[kind]||[]),values];
        await store.save(contract?"customers":"buildings",record,{[kind]:updated});
        return ()=>notice("Changes saved");
      });
    }
    function linkOrder(){
      const b=site();
      const available=sortedOrders().filter(o=>!o.buildingId&&!o.customerId);
      modal("Link existing order",`<p>Link a past or upcoming visit to <b>${clean(b.name)}</b>. The original order address stays unchanged.</p>`+
        (available.length?field("id","Work order","",[["","Select an order"],...available.map(o=>[o.key,[o.buildingName,o.address,o.key].join(" · ")])],true):"<p>No unlinked orders available.</p>"),
        "Link order",available.length?async values=>{
          await store.link(get("work_orders",values.id),b);
          return ()=>notice("Work order linked");
        }:null);
    }
    const assignButton=o=>["NEW","ASSIGNED"].includes(o.status)?button("assign",o.status==="NEW"?"Assign":"Reschedule","calendar",o.key,"text"):"";
    function addressPicker(value=""){return `<div class="wide"><label>Confirm exact map location *<input id="order-address" name="mapAddress" type="text" required maxlength="500" autocomplete="off" value="${clean(value)}" placeholder="Search a Canadian address" role="combobox" aria-autocomplete="list" aria-expanded="false" aria-controls="addresses"></label><div id="addresses" role="listbox" aria-label="Suggested addresses"></div><small id="address-status" role="status">Select the exact address from the suggestions so the technician gets a map pin.</small></div>`;}
    function assignmentForm(o){
      if(!o||!assignButton(o)){notice("Reopen the order to check its current status.");return;}
      const users=techs().filter(t=>t.isActive!==false).sort((a,b)=>fullName(a).localeCompare(fullName(b)));
      if(!users.length){
        modal("Assign work order",info([["Site",o.buildingName]])+"<p>No active technicians available. Check the team list and try again.</p>");
        return;
      }
      const zone=Intl.DateTimeFormat().resolvedOptions().timeZone;
      const ids=crewIds(o);
      const needsMapPin=!validCoordinates(o);
      let selectedLocation;
      const local=ms=>{
        const d=new Date(ms);
        return new Date(ms-d.getTimezoneOffset()*60000).toISOString().slice(0,16);
      };
      const start=visitStart(o)||Math.ceil((Date.now()+60000)/1800000)*1800000;
      const end=Number(o.scheduledEndEpochMs)||Date.parse(o.scheduledEnd)||start+3600000;
      modal("Assign work order",info([["Site",o.buildingName],["Time zone",zone],["Required certifications",(o.requiredCertifications||[]).join(", ")]])+fields(
        field("lead","Primary technician",ids[0],[["","Choose technician"],...users.map(t=>[t.key,fullName(t)])],true,true),
        field("start","Start",local(start),"datetime-local",true),
        field("end","End",local(end),"datetime-local",true),
        needsMapPin?addressPicker(o.address||""):info([["Map location","Confirmed coordinates available"]]),
        users.length>1?'<details class="wide"><summary>Additional technicians</summary>'+users.map(t=>
          '<label class="crew"><input type="checkbox" name="extra" value="'+clean(t.key)+'" '+(ids.slice(1).includes(t.key)?"checked":"")+'>'+clean(fullName(t))+'</label>').join("")+'</details>':""
      ),"Save assignment",async (v,form)=>{
        const current=get("work_orders",o.key);
        if(!current||current.status!==o.status||current.assignedAt!==o.assignedAt)throw Error("This order changed. Reopen it before assigning.");
        const from=Date.parse(v.start),to=Date.parse(v.end);
        if(!(to>from)||local(from)!==v.start||local(to)!==v.end)throw Error("Choose valid times with the end after the start.");
        const selected=[...new Set([v.lead,...Array.from(form.querySelectorAll('[name="extra"]:checked'),el=>el.value)])];
        if(needsMapPin){
          const location=await selectedLocation();
          if(!validCoordinates(location))throw Error("Select the exact map address from the suggestions before assigning.");
          await store.saveOrderLocation(current,location);
        }
        await store.assignOrder({workOrderId:o.key,technicianId:v.lead,assignedTechnicians:selected.map(id=>({id})),
          scheduledAt:v.start,scheduledEnd:v.end,scheduledStartEpochMs:from,scheduledEndEpochMs:to,
          scheduledTimeZone:zone,emergencyContacts:(current.emergencyContacts||[]).filter(Boolean)});
        return ()=>{navigate("orders");notice("Assignment saved");};
      });
      const form=dialog.querySelector("form").elements;
      if(needsMapPin){selectedLocation=addressAutocomplete();}
      form.start.onchange=()=>{if(form.start.value && !(form.end.value>form.start.value))form.end.value=local(Date.parse(form.start.value)+3600000);};
    }
    function addressAutocomplete(){
      const input=$("#order-address"), list=$("#addresses"), status=$("#address-status");
      let timer, request, token, options=[], active=-1, selection;
      const current=()=>dialog.open && input.isConnected;
      function hide(message=""){
        clearTimeout(timer);
        options=[]; active=-1;
        list.replaceChildren();
        input.setAttribute("aria-expanded","false");
        input.removeAttribute("aria-activedescendant");
        status.textContent=message;
      }
      function lookup(params){
        request?.abort();
        request=new AbortController();
        token??=crypto.randomUUID();
        const signal=AbortSignal.any([request.signal,AbortSignal.timeout(12000)]);
        return store.places({...params,sessionToken:token},signal);
      }
      function choose(index){
        const place=options[index];
        input.value=[place.primaryText,place.secondaryText].filter(Boolean).join(", ");
        hide("Loading address…");
        const details=lookup({action:"details",placeId:place.placeId});
        const chosen=request;
        token=null;
        selection=details.then(result=>{
          if(!current() || chosen.signal.aborted)return;
          input.value=result.formattedAddress || input.value;
          const {latitude,longitude}=result;
          if(!validCoordinates({latitude,longitude})){status.textContent="No valid map location returned. Select another exact address.";return {};}
          status.textContent="Map location confirmed ✓";
          return {latitude,longitude};
        }).catch(()=>{
          if(current() && !chosen.signal.aborted)status.textContent="Check the address before saving. Map details are unavailable.";
          return {};
        });
      }
      input.oninput=()=>{
        request?.abort();
        selection=null;
        hide();
        const query=input.value.trim();
        if(query.length<3 || query.length>200)return;
        timer=setTimeout(async()=>{
          if(!current())return;
          status.textContent="Searching Canadian addresses…";
          const pending=lookup({action:"autocomplete",input:query});
          const search=request;
          try{
            const result=await pending;
            if(!current() || search.signal.aborted || input.value.trim()!==query)return;
            options=result.suggestions;
            if(!options.length)return hide("No matches. You can enter the full address manually.");
            list.innerHTML=options.map((item,i)=>
              `<div role="option" aria-selected="false" id="address-${i}" data-index="${i}">${clean(item.primaryText)}<small>${clean(item.secondaryText)}</small></div>`).join("");
            input.setAttribute("aria-expanded","true");
            status.textContent="Google Maps";
          }catch{
            if(current()&&!search.signal.aborted)hide("Suggestions unavailable. Enter the full address manually.");
          }
        },300);
      };
      input.onfocus=()=>{if(!selection&&!options.length&&input.value.trim().length>=3)input.oninput();};
      // Blur also happens when dragging the list/form scrollbar or dismissing the
      // mobile keyboard. Keep current results until selection, edit, Escape or close.
      // A touch scroll is not an address selection: only a completed click/tap chooses.
      list.onmousedown=e=>{if(e.target.closest("[data-index]"))e.preventDefault();};
      list.onclick=e=>{
        const row=e.target.closest("[data-index]");
        const index=row?Number(row.dataset.index):-1;
        if(index>=0&&index<options.length)choose(index);
      };
      input.onkeydown=e=>{
        if(!options.length)return;
        if(e.key==="Escape"){e.preventDefault();hide();return;}
        if(e.key==="Enter"){
          e.preventDefault();
          choose(Math.max(active,0));
          return;
        }
        if(!["ArrowUp","ArrowDown"].includes(e.key))return;
        e.preventDefault();
        if(active>=0)list.children[active].setAttribute("aria-selected","false");
        active=e.key==="ArrowDown"?(active+1)%options.length:active<=0?options.length-1:active-1;
        const row=list.children[active];
        row.setAttribute("aria-selected","true");
        input.setAttribute("aria-activedescendant",row.id);
        row.scrollIntoView({block:"nearest"});
      };
      return async()=>{
        const coordinates=await selection;
        return {address:input.value.trim(),...coordinates};
      };
    }
    function newOrderForm(key,manual=false){
      let selectedAddress;
      const linked=data.buildings.some(b=>get("customers",b.customerId));
      manual=manual||!linked;
      const first=get("buildings",key);
      const customers=data.customers.map(c=>[c.key,c.name]);
      modal("New work order",(linked?(manual?button("new-order","Use saved building","","","text"):button("manual","Enter one-time address","","","text")):"")+fields(
        ...(manual?[field("buildingName","Building name","","text",true,true),
          `<div class="wide"><label>Address *
            <input id="order-address" name="address" type="text" required maxlength="500" autocomplete="off"
              placeholder="Start typing a Canadian address" role="combobox" aria-autocomplete="list" aria-expanded="false" aria-controls="addresses">
          </label><div id="addresses" role="listbox" aria-label="Suggested addresses"></div>
          <small id="address-status" role="status"></small></div>`]:[
        field("customerId","Customer",first?.customerId,[["","Select customer"],...customers],true),
        field("buildingId","Building",key,[],true),
        '<div class="wide" id="site-preview"></div>',
          '<div class="wide" id="site-map-confirm">'+addressPicker("")+'</div>']),
        field("type","Service type","",serviceTypes.map(t=>[t,label(t)]),true),
        field("priority","Priority","MEDIUM",["LOW","MEDIUM","HIGH","CRITICAL"].map(t=>[t,label(t)]),true),
        field("instructions","Site instructions","","textarea",false,true),
        field("notes","Dispatch notes","","textarea",false,true),
        field("certifications","Required certifications, comma separated","","text",false,true),
        field("assignment","Assignment","later",[["later","Leave unassigned"],["now","Choose a technician after saving"]],true,true)
      ),"Create order",async v=>{
        const b=get("buildings",v.buildingId);
        if(!manual && (!b || b.customerId!==v.customerId || b.revision!==selectedRevision))throw Error("Building details changed. Select the building again.");
        const id="WO-"+crypto.randomUUID();
        const location=manual||!validCoordinates(b)?await selectedAddress():{address:address(b),latitude:b.latitude,longitude:b.longitude};
        if(!validCoordinates(location))throw Error("Choose the exact address from the suggestions before creating this work order.");
        const order={id,...(manual?{buildingName:v.buildingName,...location}:{customerId:b.customerId,buildingId:b.key,buildingName:b.name,...location}),
          status:"NEW",type:v.type,priority:v.priority,dispatcherNotes:v.notes,siteInstructions:v.instructions,
          requiredCertifications:[...new Set(v.certifications.split(",").map(s=>s.trim()).filter(Boolean))],
          emergencyContacts:(b?.contacts||[]).filter(Boolean).map(x=>({name:x.name||"",phoneNumber:x.phone||""})),
          assignedTechnicians:[],assignedTechnicianIds:[] };
        await store.createOrder(order);
        return ()=>{
          navigate("orders","new");notice("Work order created");
          if(v.assignment==="now")assignmentForm({...order,key:id});
        };
      });
      selectedAddress=addressAutocomplete();
      if(manual)return;
      const form=dialog.querySelector("form").elements;
      let selectedRevision;
      function preview(){
        const b=get("buildings",form.buildingId.value);
        selectedRevision=b?.revision;
        const needsLocation=!!b&&!validCoordinates(b);
        $("#site-map-confirm").hidden=!needsLocation;
        form.mapAddress.required=needsLocation;
        form.mapAddress.value=needsLocation?address(b):"";
        form.mapAddress.oninput();
        form.instructions.value=b?.instructions||"";
        $("#site-preview").textContent=b?[address(b),...(b.contacts||[]).filter(Boolean).map(x=>x.name+" · "+x.phone)].join("\n"):"";
      }
      function sites(selected){
        const sites=data.buildings.filter(b=>b.customerId===form.customerId.value);
        form.buildingId.innerHTML=choices([["",sites.length?"Select building":"No buildings selected"],...sites.map(b=>[b.key,b.name])],selected);
        preview();
      }
      form.customerId.onchange=()=>sites("");
      form.buildingId.onchange=preview;
      sites(key);
    }
    function showOrder(o){
      if(!o){notice("This work order is no longer available.");return;}
      const b=get("buildings",o.buildingId);
      const linked=b && b.customerId===o.customerId && get("customers",b.customerId);
      const names=crew(o).map(x=>x.name).filter(Boolean).join(", ");
      const contacts=o.emergencyContacts?.filter(Boolean).map(c=>[c.name,c.phoneNumber].filter(Boolean).join(" · ")).join("\n");
      const schedule=o.scheduledAt?date(o.scheduledAt)+" · "+o.scheduledAt.slice(11,16)+(o.scheduledEnd?" – "+o.scheduledEnd.slice(11,16):""):"Unscheduled";
      const details=[["Service",label(o.type)],["Priority",label(o.priority)],["Visit",schedule],
        ["Technician",names||o.technicianName||"Unassigned"],["Address",o.address]];
      if(contacts)details.push(["Emergency contacts",contacts]);
      if(o.siteInstructions)details.push(["Site instructions",o.siteInstructions]);
      if(o.dispatcherNotes)details.push(["Dispatch notes",o.dispatcherNotes]);
      if(o.completionNotes)details.push(["Completion notes",o.completionNotes]);
      const invoice=data.invoices.find(i=>i.workOrderId===o.key);
      modal(o.buildingName||"Work order",`<div class="order-summary"><div class="actions">${badge(o.status)}
        ${overdue(o)?badge("OVERDUE"):""}<small>${clean(o.key)}</small></div>
        ${linked?button("linked-site",linked.name,"buildings",b.key,"text"):""}
        ${info(details)}<div class="actions">
        ${assignButton(o)}${o.status==="NEW"?"":button("visit","Full visit details","calendar",o.key,"primary")}
        ${invoice||o.status==="COMPLETED"?button("invoice",invoice?"Open invoice":"Create invoice","invoices",o.key):""}
        ${Object.keys(o.completionQuestions||{}).length?button("report","Visit report","reports",o.key):""}
        </div></div>`);
    }
    function showReport(o){
      const responses=Object.entries(o.completionQuestions||{}).map(([k,v])=>[clean(label(k)),String(v)]);
      modal("Visit report",info([["Building",o.buildingName],["Address",o.address],["Technician",o.technicianName],["Completion notes",o.completionNotes],...responses])+
        button("order","Open work order","orders",o.key));
    }
    function watch(source){
      listeners.get(source)?.();
      const finish=()=>{loading.delete(source);draw();};
      listeners.set(source,store.watch(source,rows=>{
        failed.delete(source);
        data[source]=rows.sort((a,b)=>String(a.name||"").localeCompare(b.name||""));
        finish();
      },()=>{
        data[source]=[];
        failed.add(source);finish();
      }));
    }
    listen(dialog,"cancel",e=>{if(saving)e.preventDefault();});
    listen(dialog,"close",()=>{if(!dialog.open)clearOrderMap();});
    listen(root,"click",event=>{
      const target=event.target.closest("button[data-action]");
      if(!target||saving)return;
      const {action:cmd,id=""}=target.dataset;
      switch(cmd){
        case "menu": $(".shell").classList.toggle("expanded");break;
        case "fullscreen": toggleScreen();break;
        case "logout": if(inFullScreen())toggleScreen();open(cmd);break;
        case "nav": navigate(id);break;
        case "messages": case "team": open(cmd);break;
        case "manual": newOrderForm("",true);break;
        case "assign": assignmentForm(get("work_orders",id));break;
        case "order": showOrder(get("work_orders",id));break;
        case "order-map": showOrderMap(get("work_orders",id));break;
        case "linked-site":{
          const b=get("buildings",id);
          if(!b){notice("Building unavailable.");break;}
          dialog.close();
          Object.assign(state,{page:"customers",customer:b.customerId,site:b.key,tab:"overview",query:""});
          draw(true);break;
        }
        case "visit": if(dialog.open)dialog.close();open(get("work_orders",id)?.status==="NEW"?"schedule":"order",id);break;
        case "invoice": if(get("work_orders",id)){if(dialog.open)dialog.close();open("invoice",id);}else notice("The linked work order is unavailable.");break;
        case "orders-filter":navigate("orders",id);break;
        case "day":state.day=Number(id);draw();break;
        case "customer":Object.assign(state,{customer:id,site:"",tab:"overview"});draw(true);break;
        case "customer-form":customerForm(get("customers",id));break;
        case "building-form":buildingForm(get("buildings",id));break;
        case "site":state.site=id;state.tab="overview";draw();break;
        case "tab":state.tab=id;draw();break;
        case "entry":editEntry(id);break;
        case "new-order":newOrderForm(id);break;
        case "link":linkOrder();break;
        case "dismiss":clearOrderMap();dialog.close();break;
        case "report":showReport(get("work_orders",id));break;
        case "retry":for(const name of [...failed]){loading.add(name);watch(name);}draw();break;
        case "export":exportReports();break;
      }
    });
    listen(root,"input",e=>{
      if(e.target.type==="search"){state.query=e.target.value;draw();$("main").scrollTop=0;}
    });
    listen(root,"change",e=>{
      const key=({filter:"filter","tech-filter":"tech","date-filter":"date"})[e.target.id];
      if(key){state[key]=e.target.value;draw();$("main").scrollTop=0;$("#"+e.target.id)?.focus({preventScroll:true});}
      if(e.target.id==="theme"){localStorage.setItem(themeKey,e.target.value);theme();}
    });
    destroy=()=>{
      locationPanel?.destroy();clearOrderMap();
      disposed=true;previous=state;controller.abort();clearTimeout(timeout);clearInterval(timer);
      listeners.forEach(stop=>stop());if(dialog.open)dialog.close();
      root.replaceChildren();destroy=null;updateUnread=null;
    };
    // Keep the agenda current when a dispatch screen stays open for hours.
    const refreshVisits=()=>{
      if(!document.hidden && !dialog.open && (["dashboard","orders"].includes(state.page) ||
        (state.page==="customers" && state.tab==="upcoming")))draw();
    };
    listen(document,"visibilitychange",refreshVisits);
    listen(document,"visibilitychange",()=>{if(state.page==="techs")draw();});
    const timer=setInterval(refreshVisits,60000);
    draw();sources.forEach(watch);
  }
  window.TorbramPortal={mount,unmount:()=>destroy?.(),setUnread:n=>updateUnread?.(n)};
})();
