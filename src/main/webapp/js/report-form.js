(() => {
  const form = document.getElementById("report-form");
  const message = document.getElementById("message");
  const button = form.querySelector("button");

  form.addEventListener("submit", async event => {
    event.preventDefault();
    button.disabled = true;
    message.textContent = "Submitting…";
    const report = new URLSearchParams(new FormData(form));
    try {
      const response = await fetch(form.action, {
        method: "POST",
        headers: {
          "X-CSRF-Token": form.dataset.token,
          "X-Requested-With": "SJSUClassrooms"
        },
        body: report
      });
      const data = await response.json();
      if (!response.ok) throw new Error(data.error || "Could not submit the report.");
      message.textContent = data.message;
      form.hidden = true;
    } catch (error) {
      message.textContent = error.message || "Could not submit the report.";
    } finally {
      button.disabled = false;
    }
  });
})();
