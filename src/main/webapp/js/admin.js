(() => {
  const dialog = document.getElementById("admin-dialog");
  if (!dialog) return;
  const message = (text) => { document.getElementById("admin-message").textContent = text; };
  const csrf = () => window.SJSUAuth?.getCsrfToken() || "";
  const esc = (value) => String(value ?? "").replace(/[&<>\"]/g, c => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]));
  async function get(path) { const r=await fetch(`api/admin/${path}`,{credentials:"same-origin",cache:"no-store"}); const d=await r.json(); if(!r.ok)throw Error(d.error||"Admin request failed."); return d; }
  async function post(path, values) { const h={"Content-Type":"application/x-www-form-urlencoded","X-Requested-With":"SJSUClassrooms","X-CSRF-Token":csrf()}; const r=await fetch(`api/admin/${path}`,{method:"POST",credentials:"same-origin",headers:h,body:new URLSearchParams(values)}); const d=await r.json(); if(!r.ok)throw Error(d.error||"Admin change failed."); return d; }
  async function load() {
    try {
      const [users,reviews,reports,buildings]=await Promise.all([get("users"),get("reviews"),get("reports"),get("buildings")]);
      document.getElementById("admin-users").innerHTML=users.map(u=>`<div class="admin-row"><span><b>${esc(u.firstName)} ${esc(u.lastName)}</b> · ${esc(u.email)}${u.admin?" · admin":""}</span>${u.admin?"":`<button data-suspend="${esc(u.studentId)}" data-value="${!u.suspended}">${u.suspended?"Unsuspend":"Suspend"}</button>`}</div>`).join("")||"<p>No users.</p>";
      document.getElementById("admin-reviews").innerHTML=reviews.map(v=>`<div class="admin-row"><span><b>${esc(v.building)}</b> · ${esc(v.text)}</span><button data-delete-review="${v.id}">Delete</button></div>`).join("")||"<p>No reviews.</p>";
      document.getElementById("admin-reports").innerHTML=reports.map(v=>`<div class="admin-row"><span><b>${esc(v.status)}</b> · review #${v.reviewId}: ${esc(v.reason)}<small>${esc(v.text)}</small></span>${v.status==="OPEN"?`<button data-resolve="${v.id}">Resolve</button>`:""}</div>`).join("")||"<p>No reports.</p>";
      document.getElementById("admin-buildings").innerHTML=buildings.map(v=>`<div class="admin-row"><span>${v.id} · ${esc(v.name)}</span><span><button data-edit-building="${v.id}" data-name="${esc(v.name)}">Edit</button><button data-delete-building="${v.id}">Delete</button></span></div>`).join("");
    } catch(e) { message(e.message); }
  }
  document.getElementById("admin-open").onclick=()=>{dialog.showModal();load();};
  document.getElementById("admin-close").onclick=()=>dialog.close();
  dialog.addEventListener("click", async e=>{
    const b=e.target;
    try {
      if(b.dataset.suspend){await post("suspend",{studentId:b.dataset.suspend,suspended:b.dataset.value});await load();}
      if(b.dataset.deleteReview){if(confirm("Delete this review?")){await post("delete-review",{reviewId:b.dataset.deleteReview});await load();}}
      if(b.dataset.resolve){await post("resolve-report",{reportId:b.dataset.resolve});await load();}
      if(b.dataset.editBuilding){document.querySelector('#building-form [name="buildingId"]').value=b.dataset.editBuilding;document.querySelector('#building-form [name="name"]').value=b.dataset.name;}
      if(b.dataset.deleteBuilding){if(confirm("Delete this building? It must have no related records.")){await post("delete-building",{buildingId:b.dataset.deleteBuilding});await load();}}
    } catch(e){message(e.message);}
  });
  document.getElementById("building-form").addEventListener("submit",async e=>{e.preventDefault();try{await post("save-building",Object.fromEntries(new FormData(e.target)));e.target.reset();await load();}catch(err){message(err.message);}});
  window.addEventListener("sjsu-account-changed",e=>{if(!e.detail?.admin&&dialog.open)dialog.close();});
})();
