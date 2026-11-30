(() => {
  const button = document.getElementById("admin-open"), dialog = document.getElementById("admin-dialog");
  if (!button || !dialog) return;
  const token = () => window.SJSUAuth?.getCsrfToken() || "";
  const esc = v => String(v ?? "").replace(/[&<>\"]/g, c => ({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;"}[c]));
  async function load() {
    const r = await fetch("api/admin/reports", { credentials:"same-origin", cache:"no-store" });
    const data = await r.json(); if (!r.ok) throw Error(data.error || "Could not load reports.");
    document.getElementById("admin-reports").innerHTML = data.map(x => `<article class="admin-report"><b>#${x.id} · ${esc(x.location)}</b><span>${esc(x.text)}</span><small>Submitted by ${esc(x.reporter)} · ${esc(x.status)}</small>${x.status !== "Resolved" ? `<button data-resolve="${x.id}">Resolve</button>` : ""}</article>`).join("") || "<p>No reports.</p>";
  }
  button.onclick = async () => { dialog.showModal(); try { await load(); } catch (e) { document.getElementById("admin-message").textContent = e.message; } };
  document.getElementById("admin-close").onclick = () => dialog.close();
  dialog.addEventListener("click", async e => { if (!e.target.dataset.resolve) return; try { const r = await fetch("api/admin/resolve", { method:"POST", credentials:"same-origin", headers:{"Content-Type":"application/x-www-form-urlencoded","X-Requested-With":"SJSUClassrooms","X-CSRF-Token":token()}, body:new URLSearchParams({reportId:e.target.dataset.resolve}) }); const d=await r.json(); if(!r.ok) throw Error(d.error||"Could not resolve report."); await load(); } catch(err) { document.getElementById("admin-message").textContent=err.message; } });
  window.addEventListener("sjsu-account-changed", e => { button.hidden = !e.detail?.administrator; if (dialog.open && !e.detail?.administrator) dialog.close(); });
})();
