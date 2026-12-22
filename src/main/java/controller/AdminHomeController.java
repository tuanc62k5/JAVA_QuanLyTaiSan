package controller;

import dao.DashboardDAO;
import model.Dashboard;
import model.DashboardFilter;
import model.TaiKhoan;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet(name = "AdminHomeController", urlPatterns = "/admin/home")
public class AdminHomeController extends HttpServlet {
    private static final long serialVersionUID = 1;
    private static final String VIEW = "/WEB-INF/views/admin/home/index.jsp";
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final Map<String,String> PERIODS = Map.of(
            "all","Tất cả","7","7 ngày","30","30 ngày","quarter","Quý này","year","Năm nay");
    private static final Set<String> ASSETS = Set.of(
            "total","used","stock","maintenance","disposed","inactive","other","waiting","accessories","broken");

    @Override
    protected void doGet(HttpServletRequest req,HttpServletResponse res) throws ServletException, IOException {
        var session=req.getSession(false);
        Object account=session==null?null:session.getAttribute("account");
        if (!(account instanceof TaiKhoan actor)) {
            res.sendRedirect(req.getContextPath()+"/login");
            return;
        }
        if (!"Admin".equalsIgnoreCase(actor.getVaiTro())) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        res.setHeader("Cache-Control","no-store");
        req.setAttribute("periods",List.of("all","7","30","quarter","year"));
        req.setAttribute("periodLabels",PERIODS);
        LocalDate today=LocalDate.now(ZONE);
        DashboardDAO dao=new DashboardDAO();
        try {
            var departments=dao.departments();
            req.setAttribute("departments",departments);
            DashboardFilter filter=parse(req,today);
            req.setAttribute("dashboardFilter",filter);
            req.setAttribute("selectedPeriod",filter.period());
            req.setAttribute("inputFrom",filter.from());
            req.setAttribute("inputTo",filter.to());
            req.setAttribute("selectedDepartment",filter.departmentId());
            String department="Tất cả phòng ban";
            if(filter.departmentId()!=null) {
                department=departments.stream().filter(d->d.id()==filter.departmentId()).findFirst()
                        .orElseThrow(()->new IllegalArgumentException("Phòng ban đã chọn không tồn tại.")).name();
            }
            req.setAttribute("departmentName",department);
            String action=param(req,"action");
            switch(action) {
                case "" -> req.setAttribute("dashboard",dao.load(filter,today));
                case "activities","assets","inventory" -> showList(req,dao,filter,action);
                case "export" -> {
                    Dashboard data=dao.load(filter,today);
                    export(res,dao,filter,department,data);
                    return;
                }
                default -> throw new IllegalArgumentException("Thao tác không hợp lệ.");
            }
        } catch(IllegalArgumentException | DateTimeParseException e) {
            res.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            String error = e instanceof DateTimeParseException ? "Ngày không hợp lệ. Hãy chọn lại khoảng ngày."
                    : e instanceof NumberFormatException ? "Mã phòng ban hoặc số trang không hợp lệ." : e.getMessage();
            req.setAttribute("error",error);
        } catch(Exception e) {
            log("Không thể tải thống kê tài sản",e);
            if(res.isCommitted()) return;
            res.resetBuffer();
            res.setHeader("Content-Disposition",null);
            res.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            req.setAttribute("error","Không thể tải thống kê tài sản. Vui lòng thử lại sau.");
        }
        req.getRequestDispatcher(VIEW).forward(req,res);
    }

    private void showList(HttpServletRequest req,DashboardDAO dao,DashboardFilter f,String action) throws Exception {
        int page=param(req,"page").isEmpty()?1:Integer.parseInt(param(req,"page"));
        if(page<1 || page>1_000_000) throw new IllegalArgumentException("Số trang không hợp lệ.");
        int offset=(page-1)*25;
        String key=param(req,"key");
        boolean unassigned="1".equals(param(req,"unassigned"));
        List<?> rows;
        switch(action) {
            case "activities" -> rows=dao.activities(f,offset,26);
            case "inventory" -> rows=dao.pendingInventory(f,offset,26);
            case "assets" -> {
                if(!ASSETS.contains(key)) throw new IllegalArgumentException("Chỉ số không hợp lệ.");
                rows=dao.assets(f,key,unassigned,offset,26);
            }
            default -> throw new IllegalArgumentException("Thao tác không hợp lệ.");
        }
        req.setAttribute("mode",action);
        req.setAttribute("selectedKey",key);
        req.setAttribute("unassigned",unassigned);
        req.setAttribute("rows",rows.subList(0,Math.min(25,rows.size())));
        req.setAttribute("hasNext",rows.size()>25);
        req.setAttribute("pageNumber",page);
    }

    private static DashboardFilter parse(HttpServletRequest req,LocalDate today) {
        String period=param(req,"period");
        if(period.isEmpty()) period=param(req,"fromDate").isEmpty() && param(req,"toDate").isEmpty()?"all":"custom";
        LocalDate from=date(req,"fromDate"),to=date(req,"toDate");
        switch(period) {
            case "all","custom" -> { if(from!=null || to!=null) period="custom"; }
            case "7" -> {from=today.minusDays(6);to=today;}
            case "30" -> {from=today.minusDays(29);to=today;}
            case "quarter" -> {from=today.withMonth(1+((today.getMonthValue()-1)/3)*3).withDayOfMonth(1);to=today;}
            case "year" -> {from=today.withDayOfYear(1);to=today;}
            default -> throw new IllegalArgumentException("Khoảng thời gian không hợp lệ.");
        }
        if(from!=null && to!=null && from.isAfter(to)) throw new IllegalArgumentException("Từ ngày phải trước hoặc bằng Đến ngày.");
        String dept=param(req,"departmentId");
        Integer id=dept.isEmpty()?null:Integer.valueOf(dept);
        if(id!=null && id<1) throw new IllegalArgumentException("Phòng ban không hợp lệ.");
        return new DashboardFilter(period,from,to,id);
    }
    private static LocalDate date(HttpServletRequest req,String name) {
        String value=param(req,name);
        if(value.isEmpty()) return null;
        LocalDate date=LocalDate.parse(value);
        if(date.getYear()<1000 || date.getYear()>9999) throw new IllegalArgumentException("Năm phải từ 1000 đến 9999.");
        return date;
    }
    private static String param(HttpServletRequest req,String name) {
        String value=req.getParameter(name);
        return value==null?"":value.strip();
    }

    private void export(HttpServletResponse res,DashboardDAO dao,DashboardFilter f,String dept,Dashboard d) throws Exception {
        res.setContentType("text/csv;charset=UTF-8");
        res.setHeader("Content-Disposition","attachment; filename=tong-quan-tai-san.csv");
        PrintWriter out=res.getWriter();
        out.write('\uFEFF');
        row(out,"Tổng quan tài sản",OffsetDateTime.now(ZONE));
        row(out,"Phòng ban",dept);
        row(out,"Từ ngày",f.from(),"Đến ngày",f.to());
        row(out,"Phạm vi","KPI theo hiện trạng; ngày lọc biến động và hoạt động. Lọc phòng ban chỉ lấy hoạt động có phòng ban trên chứng từ.");
        row(out,"Tổng nguyên giá",d.value());
        row(out,"Trạng thái","Số tài sản");
        for(var m:d.metrics()) row(out,m.label(),m.count());
        row(out,"Tình trạng kỹ thuật","Số tài sản","Tỷ lệ (%)");
        for(var g:d.technical()) row(out,g.label(),g.count(),g.percent());
        row(out,"Danh mục","Số tài sản","Nguyên giá");
        for(var g:d.categories()) row(out,g.label(),g.count(),g.value());
        row(out,"Phòng ban","Số tài sản","Nguyên giá","Tỷ lệ (%)");
        for(var g:d.departments()) row(out,g.label(),g.count(),g.value(),g.percent());
        row(out,"Kỳ","Nhập mới","Lượt cấp phát");
        for(var p:d.trend()) row(out,p.label(),p.imports(),p.allocations());
        row(out,"Mã tài sản","Tên tài sản","Nghiệp vụ","Phòng ban","Ngày");
        dao.exportActivities(f,a -> row(out,a.code(),a.asset(),a.kind(),a.department(),a.date()));
    }
    private static void row(PrintWriter out,Object... values) {
        for(int i=0;i<values.length;i++) {
            if(i>0) out.print(',');
            Object value=values[i];
            String cell=value==null?"":value.toString();
            if(value instanceof String) {
                String start=cell.stripLeading();
                if(cell.startsWith("\t") || cell.startsWith("\r") || cell.startsWith("\n")
                        || (!start.isEmpty() && "=+-@＝＋－＠".indexOf(start.charAt(0))>=0)) cell="'"+cell;
            }
            out.print('"');
            out.print(cell.replace("\"","\"\""));
            out.print('"');
        }
        out.print("\r\n");
    }
}
