(() => {
  const adminLink = document.getElementById("admin-link");
  const memberActions = document.getElementById("member-actions");
  let latestCheck = 0;

  async function updateAdminLink() {
    latestCheck++;
    const thisCheck = latestCheck;
    adminLink.hidden = true;
    if (memberActions.hidden) return;

    try {
      const response = await fetch("api/admin-status", {cache: "no-store"});
      if (!response.ok) return;

      const status = await response.json();
      // Ignore an old answer if the user signed out or changed accounts.
      if (thisCheck === latestCheck && status.isAdmin === true) {
        adminLink.hidden = false;
      }
    } catch {
      // Keep the link hidden if the server cannot confirm the administrator role.
    }
  }

  window.addEventListener("auth-changed", updateAdminLink);
  updateAdminLink();
})();
