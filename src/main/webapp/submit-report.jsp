<%@ page import="sjsuclassrooms.servlet.UserSession" %>
<%@ page import="sjsuclassrooms.model.User" %>
<%@ page contentType="text/html; charset=UTF-8" %>

<%
    User user = UserSession.current(request);
    String csrfToken = UserSession.token(request);
%>

<!DOCTYPE html>
<html>
<head>
    <title>SJSUClassrooms - Submit Report</title>
</head>

<body>

<h1>SJSUClassrooms</h1>
<h2>Submit / Write Reports</h2>

<p>Report any problems with a classroom or building.</p>

<% if (user == null) { %>

    <p>Please log in before submitting a report.</p>

<% } else { %>

    <form id="reportForm">

        <label>Report Type:</label>

        <select name="reportType" required>
            <option value="Classroom">Classroom</option>
            <option value="Building">Building</option>
        </select>

        <br><br>

        <label>Classroom or Building ID:</label>

        <input type="number" name="locationId"
               min="1" required>

        <br><br>

        <label>Describe the Problem:</label>

        <br>

        <textarea name="reportText"
                  rows="5" cols="40"
                  maxlength="250" required></textarea>

        <br><br>

        <button type="submit">Submit Report</button>

    </form>

    <p id="message"></p>

    <script>
        document.getElementById("reportForm").onsubmit = async function(event) {
            event.preventDefault();

            let formData = new URLSearchParams(new FormData(this));
            let message = document.getElementById("message");

            try {
                let response = await fetch(
                    "<%= request.getContextPath() %>/api/reports", {
                        method: "POST",
                        headers: {
                            "Content-Type": "application/x-www-form-urlencoded",
                            "X-CSRF-Token": "<%= csrfToken %>",
                            "X-Requested-With": "SJSUClassrooms"
                        },
                        body: formData.toString()
                    }
                );

                if (response.ok) {
                    message.textContent = "Report submitted successfully!";
                    this.reset();
                } else {
                    message.textContent = "Unable to submit report.";
                }

            } catch (error) {
                message.textContent = "Could not connect to server.";
            }
        };
    </script>

<% } %>

</body>
</html>
