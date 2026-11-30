(() => {
  let selectedBuilding = null;

  const form = document.getElementById("review-form");
  const text = document.getElementById("review-text");
  const message = document.getElementById("review-message");
  const viewButton = document.getElementById("view-reviews");
  const reviewsContainer = document.getElementById("building-reviews");
  // The page uses a relative script URL (js/review.js), so do not require a
  // leading slash when deriving the application context path.
  const reviewScript = document.querySelector('script[src$="js/review.js"]');
  const appContext = reviewScript
    ? new URL(reviewScript.src).pathname.replace(/\/js\/review\.js$/, "")
    : "";

  if (!form) return;

  // Remember which building the user selected.
  window.addEventListener("building-selected", (event) => {
    selectedBuilding = event.detail;
    message.textContent = `Writing a review for ${event.detail.name}`;
    text.value = "";
    reviewsContainer.replaceChildren();
    viewButton.textContent = "View reviews";
    viewButton.dataset.loaded = "false";
  });

  function showReviews(reviews) {
    reviewsContainer.replaceChildren();
    if (!reviews.length) {
      const empty = document.createElement("p");
      empty.className = "review-empty";
      empty.textContent = "No reviews yet for this building.";
      reviewsContainer.append(empty);
      return;
    }
    for (const review of reviews) {
      const article = document.createElement("article");
      article.className = "review-card";
      const meta = document.createElement("p");
      meta.className = "review-meta";
      const name = document.createElement("strong");
      name.textContent = `${review.firstName} ${review.lastName}`;
      const date = document.createElement("time");
      date.dateTime = review.dateCreated;
      date.textContent = new Date(review.dateCreated).toLocaleDateString();
      meta.append(name, date);
      const content = document.createElement("p");
      content.className = "review-content";
      content.textContent = review.writtenReview;
      article.append(meta, content);
        const report = document.createElement("button");
        report.type = "button"; report.className = "review-report"; report.textContent = "Report review";
        report.onclick = async () => {
          const reason = window.prompt("Why are you reporting this review?");
          if (!reason) return;
          const token = window.SJSUAuth?.getCsrfToken();
          if (!token) { message.textContent = "Sign in to report a review."; return; }
          const response = await fetch("api/reports", { method:"POST", credentials:"same-origin", headers:{"Content-Type":"application/x-www-form-urlencoded","X-Requested-With":"SJSUClassrooms","X-CSRF-Token":token}, body:new URLSearchParams({reviewId:review.reviewId,reason}) });
          const data = await response.json(); message.textContent = response.ok ? "Report sent to administrators." : (data.error || "Could not report review.");
        };
        article.append(report);
      reviewsContainer.append(article);
    }
  }

  viewButton.addEventListener("click", async () => {
    const building = selectedBuilding || window.selectedBuilding;
    if (!building) return;
    if (viewButton.dataset.loaded === "true") {
      reviewsContainer.replaceChildren();
      viewButton.dataset.loaded = "false";
      viewButton.textContent = "View reviews";
      return;
    }
    viewButton.disabled = true;
    viewButton.textContent = "Loading reviews…";
    try {
      const response = await fetch(`${appContext}/api/reviews?buildingName=${encodeURIComponent(building.name)}`, {
        credentials: "same-origin"
      });
      const data = await response.json();
      if (!response.ok) throw new Error(data.error || "Could not load reviews.");
      showReviews(data);
      viewButton.dataset.loaded = "true";
      viewButton.textContent = "Hide reviews";
    } catch (error) {
      message.textContent = error.message;
      viewButton.textContent = "View reviews";
    } finally {
      viewButton.disabled = false;
    }
  });

    form.addEventListener("submit", async (event) => {
    event.preventDefault();

    const building = selectedBuilding || window.selectedBuilding;

    if (!building) {
        message.textContent = "Please select a building first.";
        return;
    }

    const writtenReview = text.value.trim();

    if (!writtenReview) {
        message.textContent = "Please write a review.";
        return;
    }

    const body = new URLSearchParams();
    body.set("buildingName", building.name);
    body.set("writtenReview", writtenReview);

    try {
      const response = await fetch("api/reviews", {
        method: "POST",
        credentials: "same-origin",
        headers: {
          "Content-Type": "application/x-www-form-urlencoded",
          "X-Requested-With": "SJSUClassrooms",
          "X-CSRF-Token": window.SJSUAuth.getCsrfToken()
        },
        body: body
      });

      const data = await response.json();

      if (!response.ok) {
        throw new Error(data.error || "Could not submit review.");
      }

      message.textContent = "Review submitted successfully.";
      text.value = "";

    } catch (error) {
      message.textContent = error.message;
    }
  });
})();
