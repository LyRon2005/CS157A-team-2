package sjsuclassrooms.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import sjsuclassrooms.config.Database;
import sjsuclassrooms.dao.AdminDAO;
import sjsuclassrooms.dao.UserDAO;
import sjsuclassrooms.model.User;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

@WebServlet("/api/admin/*")
public final class AdminServlet extends HttpServlet {
    private AdminDAO admin; private UserDAO users;
    @Override public void init() throws jakarta.servlet.ServletException { try { Database d=Database.forServer(); admin=new AdminDAO(d); users=new UserDAO(d); } catch(Exception e){throw new jakarta.servlet.ServletException(e);} }
    private User guard(HttpServletRequest q,HttpServletResponse r) throws IOException { User u=UserSession.current(q); if(u==null){Http.error(r,401,"Sign in required.");return null;} if(!u.admin()){Http.error(r,403,"Administrator access required.");return null;} return u; }
    @Override protected void doGet(HttpServletRequest q,HttpServletResponse r)throws IOException { if(guard(q,r)==null)return; try { String p=q.getPathInfo(); if("/users".equals(p)){StringBuilder b=new StringBuilder("["); boolean first=true; for(UserDAO.UserSummary u:users.list()){if(!first)b.append(',');first=false;b.append("{\"studentId\":").append(Http.quote(u.studentId())).append(",\"firstName\":").append(Http.quote(u.firstName())).append(",\"lastName\":").append(Http.quote(u.lastName())).append(",\"email\":").append(Http.quote(u.email())).append(",\"admin\":").append(u.admin()).append(",\"suspended\":").append(u.suspended()).append('}');} Http.json(r,200,b.append(']').toString());}
        else if("/reviews".equals(p)){StringBuilder b=new StringBuilder("[");boolean first=true;for(AdminDAO.ReviewRow x:admin.reviews()){if(!first)b.append(',');first=false;b.append("{\"id\":").append(x.id()).append(",\"building\":").append(Http.quote(x.building())).append(",\"userId\":").append(Http.quote(x.userId())).append(",\"text\":").append(Http.quote(x.text())).append('}');}Http.json(r,200,b.append(']').toString());}
        else if("/reports".equals(p)){StringBuilder b=new StringBuilder("[");boolean first=true;for(AdminDAO.ReportRow x:admin.reports()){if(!first)b.append(',');first=false;b.append("{\"id\":").append(x.id()).append(",\"reviewId\":").append(x.reviewId()).append(",\"reporter\":").append(Http.quote(x.reporter())).append(",\"reason\":").append(Http.quote(x.reason())).append(",\"status\":").append(Http.quote(x.status())).append(",\"text\":").append(Http.quote(x.reviewText()==null?"[deleted]":x.reviewText())).append('}');}Http.json(r,200,b.append(']').toString());}
        else if("/buildings".equals(p)){StringBuilder b=new StringBuilder("[");boolean first=true;for(AdminDAO.BuildingRow x:admin.buildings()){if(!first)b.append(',');first=false;b.append("{\"id\":").append(x.id()).append(",\"name\":").append(Http.quote(x.name())).append('}');}Http.json(r,200,b.append(']').toString());}
        else Http.error(r,404,"Admin route not found."); } catch(SQLException e){getServletContext().log("Admin database error",e);Http.error(r,503,"Admin data is temporarily unavailable.");} }
    @Override protected void doPost(HttpServletRequest q,HttpServletResponse r)throws IOException { User u=guard(q,r);if(u==null)return;if(!UserSession.validToken(q)){Http.error(r,403,"Invalid security token.");return;}try{Map<String,String> f=Http.form(q);String p=q.getPathInfo();if("/suspend".equals(p))users.setSuspended(f.get("studentId"),Boolean.parseBoolean(f.get("suspended")));else if("/delete-review".equals(p))admin.deleteReview(Integer.parseInt(f.get("reviewId")));else if("/resolve-report".equals(p))admin.resolveReport(Long.parseLong(f.get("reportId")),u.studentId());else if("/save-building".equals(p)){String n=f.get("name");if(n==null||n.isBlank()||n.length()>100)throw new IllegalArgumentException("Building name is required.");String raw=f.get("buildingId");admin.saveBuilding(raw==null||raw.isBlank()?null:Integer.valueOf(raw),n.trim());}else if("/delete-building".equals(p))admin.deleteBuilding(Integer.parseInt(f.get("buildingId")));else Http.error(r,404,"Admin route not found.");if(r.getStatus()==200)Http.json(r,200,"{\"ok\":true}");}catch(IllegalArgumentException e){Http.error(r,400,e.getMessage());}catch(SQLException e){getServletContext().log("Admin database error",e);Http.error(r,409,"The change could not be applied. Check related records.");}}
}
