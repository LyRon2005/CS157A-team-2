<%@ page contentType="text/html; charset=UTF-8" %>
<%@ page import="java.util.List,java.util.Objects,sjsuclassrooms.dao.AdminLocationDAO.*,sjsuclassrooms.servlet.UserSession" %>
<%@ page import="static sjsuclassrooms.servlet.AdminForms.html" %>
<%
    List<Building> allBuildings = (List<Building>) request.getAttribute("allBuildings");
    List<Building> buildings = (List<Building>) request.getAttribute("buildings");
    List<Classroom> rooms = (List<Classroom>) request.getAttribute("classrooms");
    Integer selectedBuilding = (Integer) request.getAttribute("buildingFilter");
    List<Feature> features = (List<Feature>) request.getAttribute("features");
    String featureTarget = (String) request.getAttribute("featureTarget");
    Integer featureLocation = (Integer) request.getAttribute("featureLocation");
%>
<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>Buildings &amp; classrooms · SJSU Classrooms</title>
  <link rel="stylesheet" href="../css/admin-base.css">
  <link rel="stylesheet" href="../css/admin.css">
</head>
<body>
<%@ include file="admin-nav.jspf" %>
<main class="page-width page-content">
  <h1>Buildings &amp; classrooms</h1>
  <p id="admin-message" role="status" tabindex="-1"></p>
  <form class="admin-search" method="get">
    <label>Search locations <input type="search" name="q" maxlength="100" value="<%= html(request.getAttribute("search")) %>" placeholder="Building, room number, or ID"></label>
    <label>Classrooms in
      <select name="building">
        <option value="">All buildings</option>
        <% for (Building building : allBuildings) { %>
          <option value="<%= building.id() %>" <%= Objects.equals(selectedBuilding, building.id()) ? "selected" : "" %>><%= html(building.name()) %></option>
        <% } %>
      </select>
    </label>
    <button type="submit">Search</button>
    <a href="locations">Clear</a>
  </form>
  <nav class="inline-actions" aria-label="Location sections">
    <a href="#building-title">Buildings</a>
    <a href="#classroom-title">Classrooms</a>
  </nav>

  <% if (features != null) { %>
    <section id="features" class="admin-section">
      <h2>Amenities</h2>
      <p><%= "classroom".equals(featureTarget) ? "Classroom" : "Building" %> #<%= featureLocation %> · <a href="locations">Close amenities</a></p>
      <% if (features.isEmpty()) { %><p>No eligible amenities in the feature catalog.</p><% } %>
      <div class="directory-table">
        <table>
          <thead><tr><th scope="col">Amenity</th><th scope="col">Quantity</th><th scope="col">Actions</th></tr></thead>
          <tbody>
          <% for (Feature feature : features) { %>
            <tr>
              <th scope="row"><%= html(feature.name()) %></th>
              <td colspan="2">
                <form data-admin-form class="inline-actions" method="post">
                  <input type="hidden" name="target" value="<%= html(featureTarget) %>">
                  <input type="hidden" name="id" value="<%= featureLocation %>">
                  <input type="hidden" name="featureId" value="<%= feature.id() %>">
                  <input type="number" min="1" name="quantity" aria-label="Quantity for <%= html(feature.name()) %>" value="<%= html(feature.quantity()) %>" required>
                  <button name="action" value="save-feature">Save</button>
                  <% if (feature.quantity() != null) { %>
                    <button name="action" value="remove-feature" formnovalidate data-confirm="Remove this amenity assignment?">Remove</button>
                  <% } %>
                </form>
              </td>
            </tr>
          <% } %>
          </tbody>
        </table>
      </div>
    </section>
  <% } %>

  <section class="admin-section" aria-labelledby="building-title">
    <h2 id="building-title">Buildings</h2>
    <details id="building-editor">
      <summary>Add or edit a building</summary>
      <form data-admin-form class="admin-editor" method="post">
        <input type="hidden" name="target" value="building">
        <input type="hidden" name="action" value="add">
        <label>Building ID <input type="number" min="1" name="id" required></label>
        <label>Building name <input name="name" maxlength="100" required></label>
        <button class="primary" type="submit">Add building</button>
        <button type="reset">Clear form</button>
      </form>
    </details>
    <% if (buildings.isEmpty()) { %><p>No matching buildings.</p><% } %>
    <div class="directory-table">
      <table>
        <thead><tr><th scope="col">ID</th><th scope="col">Building</th><th scope="col">Status</th><th scope="col">Actions</th></tr></thead>
        <tbody>
        <% for (Building building : buildings) { %>
          <tr>
            <td><%= building.id() %></td>
            <th scope="row"><%= html(building.name()) %></th>
            <td><%= building.active() ? "Active" : "Inactive" %></td>
            <td>
              <form data-admin-form class="inline-actions" method="post">
                <input type="hidden" name="target" value="building"><input type="hidden" name="id" value="<%= building.id() %>">
                <a href="?building=<%= building.id() %>#classroom-title">Classrooms</a>
                <a href="?features=building&amp;location=<%= building.id() %>#features">Amenities</a>
                <button type="button" data-edit="building" data-id="<%= building.id() %>" data-name="<%= html(building.name()) %>">Edit</button>
                <button name="action" value="<%= building.active() ? "deactivate" : "reactivate" %>"><%= building.active() ? "Deactivate" : "Reactivate" %></button>
                <button class="danger" name="action" value="delete" data-confirm="Permanently delete this building? Buildings with dependent records are kept.">Delete</button>
              </form>
            </td>
          </tr>
        <% } %>
        </tbody>
      </table>
    </div>
  </section>

  <section class="admin-section" aria-labelledby="classroom-title">
    <h2 id="classroom-title">Classrooms</h2>
    <details id="classroom-editor">
      <summary>Add or edit a classroom</summary>
      <form data-admin-form class="admin-editor" method="post">
        <input type="hidden" name="target" value="classroom">
        <input type="hidden" name="action" value="add">
        <label>Classroom ID <input type="number" min="1" name="id" required></label>
        <label>Building
          <select name="buildingId" required>
            <option value="">Choose a building</option>
            <% for (Building building : allBuildings) { %>
              <option value="<%= building.id() %>" <%= Objects.equals(selectedBuilding, building.id()) ? "selected" : "" %>><%= html(building.name()) %></option>
            <% } %>
          </select>
        </label>
        <label>Room number <input name="number" maxlength="20" required></label>
        <label>Capacity <input type="number" min="1" name="capacity"></label>
        <label>Classroom type <input name="type" maxlength="100"></label>
        <button class="primary" type="submit">Add classroom</button>
        <button type="reset">Clear form</button>
      </form>
    </details>
    <% if (rooms.isEmpty()) { %><p>No matching classrooms.</p><% } %>
    <div class="directory-table">
      <table>
        <thead><tr><th scope="col">ID</th><th scope="col">Building</th><th scope="col">Room</th><th scope="col">Capacity</th><th scope="col">Type</th><th scope="col">Status</th><th scope="col">Actions</th></tr></thead>
        <tbody>
        <% for (Classroom room : rooms) { %>
          <tr>
            <td><%= room.id() %></td>
            <td><%= html(room.building()) %></td>
            <th scope="row"><%= html(room.number()) %></th>
            <td><%= html(room.capacity()) %></td>
            <td><%= html(room.type()) %></td>
            <td><%= room.active() ? "Active" : "Inactive" %></td>
            <td>
              <form data-admin-form class="inline-actions" method="post">
                <input type="hidden" name="target" value="classroom"><input type="hidden" name="id" value="<%= room.id() %>">
                <a href="?features=classroom&amp;location=<%= room.id() %>#features">Amenities</a>
                <button type="button" data-edit="classroom" data-id="<%= room.id() %>" data-number="<%= html(room.number()) %>"
                  data-building-id="<%= room.buildingId() %>" data-capacity="<%= html(room.capacity()) %>" data-type="<%= html(room.type()) %>">Edit</button>
                <button name="action" value="<%= room.active() ? "deactivate" : "reactivate" %>"><%= room.active() ? "Deactivate" : "Reactivate" %></button>
                <button class="danger" name="action" value="delete" data-confirm="Permanently delete this classroom? Classrooms with dependent records are kept.">Delete</button>
              </form>
            </td>
          </tr>
        <% } %>
        </tbody>
      </table>
    </div>
  </section>
</main>
<input type="hidden" id="admin-csrf" value="<%= html(UserSession.token(request)) %>">
<script src="../js/admin.js?v=building-status"></script>
</body>
</html>
