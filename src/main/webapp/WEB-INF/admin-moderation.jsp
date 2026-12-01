<%@ page contentType="text/html; charset=UTF-8" %>
<%@ page import="java.util.List,java.net.URLEncoder,java.nio.charset.StandardCharsets,sjsuclassrooms.dao.AdminModerationDAO.*,sjsuclassrooms.servlet.UserSession" %>
<%@ page import="static sjsuclassrooms.servlet.AdminForms.html" %>
<%
    String view = (String) request.getAttribute("view");
    boolean reviews = "reviews".equals(view);
    List<?> rows = (List<?>) request.getAttribute("rows");
    String search = (String) request.getAttribute("search");
    String status = (String) request.getAttribute("status");
    String target = (String) request.getAttribute("target");
    int pageNumber = (Integer) request.getAttribute("pageNumber");
    String pageLink = "?view=" + view + "&amp;status=" + status + "&amp;target=" + target
            + "&amp;q=" + URLEncoder.encode(search, StandardCharsets.UTF_8) + "&amp;page=";
%>
<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Reviews &amp; reports · SJSU Classrooms</title>
  <link rel="stylesheet" href="../css/admin-base.css">
  <link rel="stylesheet" href="../css/admin.css">
</head>
<body>
<%@ include file="admin-nav.jspf" %>
<main class="page-width page-content">
  <h1>Reviews &amp; reports</h1>
  <p id="admin-message" role="status" tabindex="-1"></p>
  <nav class="inline-actions admin-section" aria-label="Moderation views">
    <a href="?view=reviews"<%= reviews ? " aria-current=\"page\"" : "" %>>Classroom reviews</a>
    <a href="?view=reports"<%= reviews ? "" : " aria-current=\"page\"" %>>Reports</a>
  </nav>
  <form class="admin-search" method="get">
    <input type="hidden" name="view" value="<%= view %>">
    <label>Search <input type="search" name="q" maxlength="100" value="<%= html(search) %>" placeholder="Location, user, or text"></label>
    <label>Status <select name="status">
      <% for (String option : reviews ? List.of("All", "Visible", "Removed") : List.of("All", "Pending", "Resolved", "Dismissed")) { %>
        <option <%= option.equalsIgnoreCase(status) ? "selected" : "" %> value="<%= option.toLowerCase(java.util.Locale.ROOT) %>"><%= option %></option>
      <% } %>
    </select></label>
    <% if (!reviews) { %>
      <label>Report type <select name="target">
        <option value="all">All</option>
        <option value="review" <%= target.equals("review") ? "selected" : "" %>>Review</option>
        <option value="location" <%= target.equals("location") ? "selected" : "" %>>Location</option>
      </select></label>
    <% } %>
    <button type="submit">Search</button>
    <a href="?view=<%= view %>">Clear</a>
  </form>
  <% if (rows.isEmpty()) { %>
    <p>No matching <%= view %>.</p>
  <% } else if (reviews) { %>
    <div class="directory-table">
      <table>
        <thead><tr><th scope="col">Review</th><th scope="col">Classroom</th><th scope="col">Author</th><th scope="col">Status</th><th scope="col">Actions</th></tr></thead>
        <tbody>
        <% for (Object item : rows) { Review review = (Review) item; %>
          <tr>
            <td><details class="record-detail"><summary>#<%= review.id() %> · <%= html(review.created()) %></summary><p><%= html(review.text()) %></p></details></td>
            <td><%= html(review.building()) %> · <%= html(review.classroom()) %></td>
            <td><strong><%= html(review.name()) %></strong><br><%= html(review.userId()) %><br><%= html(review.email()) %></td>
            <td><%= review.removed() ? "Removed" : "Visible" %></td>
            <td>
              <% if (!review.removed()) { %>
                <form data-admin-form method="post"><input type="hidden" name="id" value="<%= review.id() %>">
                  <button class="danger" name="action" value="remove" data-confirm="Remove this review from public pages and classroom ratings?">Remove review</button>
                </form>
              <% } %>
            </td>
          </tr>
        <% } %>
        </tbody>
      </table>
    </div>
  <% } else { %>
    <div class="directory-table">
      <table>
        <thead><tr><th scope="col">Report</th><th scope="col">Location</th><th scope="col">Reporter</th><th scope="col">Status</th><th scope="col">Actions</th></tr></thead>
        <tbody>
        <% for (Object item : rows) { Report report = (Report) item; %>
          <tr>
            <td>
              <details class="record-detail"><summary>#<%= report.id() %> · <%= report.reviewId() == null ? "Location issue" : "Review #" + report.reviewId() %></summary>
                <p><strong>Reason</strong> <%= html(report.reason()) %></p>
                <% if (report.reviewId() != null) { %>
                  <p><strong>Review by</strong> <%= html(report.author()) %><%= report.removed() ? " (removed)" : "" %></p>
                  <p><%= html(report.reviewText()) %></p>
                <% } %>
              </details>
            </td>
            <td><%= html(report.building()) %><%= report.classroom() == null ? "" : " · " + html(report.classroom()) %></td>
            <td><%= html(report.reporter()) %><br><%= html(report.reporterId()) %></td>
            <td><%= html(report.status()) %><% if (report.resolvedBy() != null) { %><br><small>By <%= html(report.resolvedBy()) %></small><% } %></td>
            <td>
              <div class="inline-actions">
              <% if ("Pending".equalsIgnoreCase(report.status())) { %>
                <form data-admin-form class="inline-actions" method="post"><input type="hidden" name="id" value="<%= report.id() %>">
                  <button name="action" value="resolve">Resolve</button>
                  <button name="action" value="dismiss">Dismiss</button>
                </form>
              <% } %>
              <% if (report.reviewId() != null && !report.removed()) { %>
                <form data-admin-form method="post"><input type="hidden" name="id" value="<%= report.reviewId() %>">
                  <button class="danger" name="action" value="remove" data-confirm="Remove this review from public pages and classroom ratings?">Remove review</button>
                </form>
              <% } %>
              </div>
            </td>
          </tr>
        <% } %>
        </tbody>
      </table>
    </div>
  <% } %>
  <% if (pageNumber > 1 || Boolean.TRUE.equals(request.getAttribute("hasMore"))) { %>
    <nav class="inline-actions" aria-label="Result pages">
      <% if (pageNumber > 1) { %><a href="<%= pageLink %><%= pageNumber - 1 %>">Previous</a><% } %>
      <span>Page <%= pageNumber %></span>
      <% if (Boolean.TRUE.equals(request.getAttribute("hasMore"))) { %><a href="<%= pageLink %><%= pageNumber + 1 %>">Next</a><% } %>
    </nav>
  <% } %>
</main>
<input type="hidden" id="admin-csrf" value="<%= html(UserSession.token(request)) %>">
<script src="../js/admin.js?v=readable-admin"></script>
</body>
</html>
