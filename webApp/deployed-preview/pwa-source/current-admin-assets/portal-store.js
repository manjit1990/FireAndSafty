// The web and native clients share the same signed-in Firebase session and order schema.
window.createPortalStore = function (api, auth, uid) {
  const db = api.getFirestore();
  const checkSession = () => {
    if (!uid || auth.getAuth().currentUser?.uid !== uid) throw Error("Sign in again to continue.");
  };
  const reference = (table, id) => api.doc(db, table, id);
  return {
    watch(table, next, fail) {
      const source = api.collection(db, table);
      const query = table === "time_entries" ? api.query(source, api.where("clockOutTime", "==", null)) : source;
      return api.onSnapshot(query, snapshot => {
        next(snapshot.docs.map(doc => ({ ...doc.data(), key: doc.id })));
      }, fail);
    },
    async save(table, previous, patch) {
      checkSession();
      if (!["customers", "buildings"].includes(table)) throw Error("Invalid record type.");
      const ref = previous ? reference(table, previous.key) : api.doc(api.collection(db, table));
      await api.runTransaction(db, async tx => {
        if (previous) {
          const current = await tx.get(ref);
          if (!current.exists() || current.data().revision !== previous.revision) {
            throw Error("This record changed while you were editing. Reopen it to see the latest version.");
          }
        }
        tx.set(ref, { ...patch, revision: (previous?.revision || 0) + 1, updatedBy: uid,
          updatedAt: api.serverTimestamp() }, { merge: true });
      });
      return ref.id;
    },
    async link(order, building) {
      checkSession();
      const ref = reference("work_orders", order.key);
      await api.runTransaction(db, async tx => {
        const snapshot = await tx.get(ref);
        if (!snapshot.exists() || snapshot.data().buildingId) throw Error("This order is no longer available to link.");
        tx.update(ref, { customerId: building.customerId, buildingId: building.key });
      });
    },
    async locations(signal) {
      checkSession();
      const token = await auth.getAuth().currentUser.getIdToken();
      checkSession();
      const response = await fetch(`https://us-central1-${db.app.options.projectId}.cloudfunctions.net/technicianLocations`, {
        method:"POST", cache:"no-store", headers:{"Content-Type":"application/json",Authorization:"Bearer "+token},
        body:JSON.stringify({action:"list"}),signal
      });
      if(!response.ok)throw Error("Locations unavailable");
      return response.json();
    },
    async places(payload,signal) {
      checkSession();
      const token = await auth.getAuth().currentUser.getIdToken();
      checkSession();
      const response = await fetch(`https://us-central1-${db.app.options.projectId}.cloudfunctions.net/places`, {
        method:"POST", headers:{"Content-Type":"application/json",Authorization:"Bearer "+token},
        body:JSON.stringify(payload), signal
      });
      if(!response.ok) throw Error("Address lookup failed");
      return response.json();
    },
    async saveOrderLocation(order, location) {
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
    async assignOrder(payload) {
      checkSession();
      const project = db.app.options.projectId;
      const token = await auth.getAuth().currentUser.getIdToken();
      checkSession();
      const response = await fetch(`https://us-central1-${project}.cloudfunctions.net/assignWorkOrder`, {
        method:"POST", headers:{"Content-Type":"application/json",Authorization:"Bearer "+token},
        body:JSON.stringify(payload), signal:AbortSignal.timeout(60000)
      });
      const result = await response.json().catch(()=>null);
      if(!response.ok || !result?.ok) throw Error(result?.error?.message || "Assignment unconfirmed. Check the order before retrying.");
    },
    async createOrder(order) {
      checkSession();
      const ref = reference("work_orders", order.id);
      await api.runTransaction(db, async tx => {
        if ((await tx.get(ref)).exists()) throw Error("Order already exists. Refresh the work order list.");
        tx.set(ref, order);
      });
    }
  };
};
