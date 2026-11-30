package sjsuclassrooms.servlet;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import sjsuclassrooms.config.Database;
import sjsuclassrooms.dao.AdminDAO;
import sjsuclassrooms.model.User;
import java.io.IOException;import java.sql.SQLException;import java.util.Map;
@WebServlet("/api/reports") public final class ReportServlet extends HttpServlet {
 private AdminDAO dao; @Override public void init() throws jakarta.servlet.ServletException {try{dao=new AdminDAO(Database.forServer());}catch(Exception e){throw new jakarta.servlet.ServletException(e);}}
 @Override protected void doPost(HttpServletRequest q,HttpServletResponse r)throws IOException{User u=UserSession.current(q);if(u==null){Http.error(r,401,"Sign in required.");return;}if(!UserSession.validToken(q)){Http.error(r,403,"Invalid security token.");return;}try{Map<String,String> f=Http.form(q);String reason=f.getOrDefault("reason","").trim();if(reason.isBlank()||reason.length()>500)throw new IllegalArgumentException("Give a short reason for the report.");dao.createReport(Integer.parseInt(f.get("reviewId")),u.studentId(),reason);Http.json(r,201,"{\"ok\":true}");}catch(IllegalArgumentException e){Http.error(r,400,e.getMessage());}catch(SQLException e){Http.error(r,409,"That review could not be reported.");}}
}
