package sjsuclassrooms.servlet;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;
import sjsuclassrooms.config.Database;
import sjsuclassrooms.model.User;
import sjsuclassrooms.dao.AdminLocationDAO;

@WebFilter("/admin/*")
public final class AdminFilter implements Filter {
    private AdminLocationDAO admins;

    @Override
    public void init(FilterConfig config) throws ServletException {
        try {
            admins = new AdminLocationDAO(Database.forServer());
        } catch (Exception error) {
            throw new ServletException("Administrator configuration failed.", error);
        }
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest http = (HttpServletRequest) request;
        HttpServletResponse result = (HttpServletResponse) response;
        User user = UserSession.current(http);
        if (user == null) {
            HttpSupport.error(result, 401, "Sign in to access administration.");
            return;
        }
        try {
            if (!admins.isAdmin(user.userId())) {
                HttpSupport.error(result, 403, "Administrator access required.");
                return;
            }
        } catch (SQLException error) {
            http.getServletContext().log("Administrator lookup failed.", error);
            HttpSupport.error(result, 503, "Administrator access could not be verified.");
            return;
        }
        if ("POST".equals(http.getMethod()) && (!UserSession.validToken(http)
                || !"SJSUClassrooms".equals(http.getHeader("X-Requested-With")))) {
            HttpSupport.error(result, 403, "Invalid session token or request.");
            return;
        }
        result.setHeader("Cache-Control", "no-store");
        chain.doFilter(request, response);
    }
}
