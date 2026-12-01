<%@ page import="sjsuclassrooms.servlet.UserSession,sjsuclassrooms.dao.ReportDAO.Target" %>
<%@ page contentType="text/html; charset=UTF-8" %>
<%
    String typeValue = request.getParameter("reportType");
    Target type = Target.Classroom;
    if ("Building".equals(typeValue)) type = Target.Building;
    if ("Review".equals(typeValue)) type = Target.Review;
    boolean review = type == Target.Review;
    String location = request.getParameter("locationId");
    if (location == null || !location.matches("[1-9][0-9]{0,9}")) location = "";
%>
<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title><%= review ? "Report a review" : "Report an issue" %> · SJSU Classrooms</title>
</head>
<body>
<main>
  <a href="./">Back to home</a>
  <h1><%= review ? "Report a review" : "Report an issue" %></h1>
  <% if (review && location.isEmpty()) { %>
    <p>Open a classroom review and choose Report review.</p>
  <% } else if (UserSession.current(request) == null) { %>
    <p><a href="./?signin&amp;reportType=<%= type %>&amp;locationId=<%= location %>">Sign in</a> to submit a report.</p>
  <% } else { %>
    <form id="report-form" method="post" action="api/reports" data-token="<%= UserSession.token(request) %>">
      <% if (review) { %>
        <p>Classroom review #<%= location %></p>
        <input type="hidden" name="reportType" value="Review">
        <input type="hidden" name="locationId" value="<%= location %>">
      <% } else { %>
        <label for="report-type">Location type</label>
        <select id="report-type" name="reportType" required>
          <option value="Classroom">Classroom</option>
          <option value="Building" <%= type == Target.Building ? "selected" : "" %>>Building</option>
        </select>
        <br><label for="location-id">Location ID</label>
        <input id="location-id" type="number" name="locationId" min="1" max="2147483647" value="<%= location %>" required>
      <% } %>
      <br><label for="report-text"><%= review ? "Why are you reporting this review?" : "Describe the issue" %></label>
      <br><textarea id="report-text" name="reportText" rows="5" maxlength="250" required></textarea>
      <br><button type="submit">Submit report</button>
    </form>
    <p id="message" role="status"></p>
    <script src="js/report-form.js?v=readable-admin"></script>
  <% } %>
</main>
</body>
</html>
