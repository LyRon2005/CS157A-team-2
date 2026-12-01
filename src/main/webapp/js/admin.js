(() => {
  const message = document.getElementById("admin-message");
  const token = document.getElementById("admin-csrf").value;
  const notice = "sjsu-admin-notice";
  message.textContent = sessionStorage.getItem(notice) || "";
  sessionStorage.removeItem(notice);
  let saving = false;

  for (const form of document.querySelectorAll("[data-admin-form]")) {
    form.addEventListener("submit", async event => {
      event.preventDefault();
      if (saving) return;
      const button = event.submitter;
      const prompt = button ? button.dataset.confirm : "";
      if (prompt && !window.confirm(prompt)) return;
      const body = new URLSearchParams(new FormData(form, button));
      if (prompt) body.set("confirmed", "yes");

      saving = true;
      message.classList.remove("form-error");
      message.textContent = "Saving…";
      try {
        const response = await fetch(location.pathname, {
          method: "POST",
          headers: {
            "X-CSRF-Token": token,
            "X-Requested-With": "SJSUClassrooms"
          },
          body
        });
        const data = await response.json();
        if (!response.ok) throw new Error(data.error || "Could not save changes.");
        sessionStorage.setItem(notice, data.message);
        location.reload();
      } catch (error) {
        message.classList.add("form-error");
        message.textContent = error.message || "Could not save changes.";
        message.focus();
        saving = false;
      }
    });
  }

  for (const button of document.querySelectorAll("[data-edit]")) {
    button.addEventListener("click", () => {
      const target = button.dataset.edit;
      const editor = document.getElementById(target + "-editor");
      const form = editor.querySelector("form");
      editor.open = true;
      form.elements.action.value = "update";
      form.elements.id.readOnly = true;
      form.elements.id.value = button.dataset.id;
      form.querySelector("button[type=submit]").textContent = "Save " + target;

      if (target === "building") {
        form.elements.name.value = button.dataset.name;
        form.elements.name.focus();
      } else {
        form.elements.number.value = button.dataset.number;
        form.elements.buildingId.value = button.dataset.buildingId;
        form.elements.capacity.value = button.dataset.capacity;
        form.elements.type.value = button.dataset.type;
        form.elements.number.focus();
      }
    });
  }

  for (const editor of document.querySelectorAll(".admin-editor")) {
    editor.addEventListener("reset", () => {
      editor.elements.id.readOnly = false;
      editor.querySelector("button[type=submit]").textContent = "Add " + editor.elements.target.value;
    });
  }
})();
