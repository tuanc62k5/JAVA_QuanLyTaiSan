package controller;

import dao.BanGiaoDAO;
import model.BanGiao;
import model.BanGiao.Dong;
import model.TaiKhoan;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

@WebServlet(name="BanGiaoController",urlPatterns="/admin/bangiao")
public class BanGiaoController extends HttpServlet {
    private static final long serialVersionUID=1L;
    private static final String VIEW="/WEB-INF/views/admin/bangiao/";
    private static final Set<String> FILTERS=Set.of("q","type","status","dept","holder","returned","from","to","inactive","locked","review","sort","overdue");
    private static final ZoneId DISPLAY_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DISPLAY_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private final BanGiaoDAO dao=new BanGiaoDAO();

    @Override protected void doGet(HttpServletRequest req,HttpServletResponse res) throws ServletException,IOException {
        if(admin(req,res)==null)return;
        if(req.getSession().getAttribute("banGiaoCsrf")==null) req.getSession().setAttribute("banGiaoCsrf",UUID.randomUUID().toString());
        String action=p(req,"action");
        try {
            switch(action) {
                case "": case "list": list(req,res); break;
                case "new": case "edit": {
                    BanGiao f="edit".equals(action)?dao.draft(id(req,"id")):new BanGiao();
                    if(f.ngayDuKien==null)f.ngayDuKien=LocalDate.now();
                    f.requestKey=UUID.randomUUID().toString();
                    Map<String,BanGiao> forms=forms(req.getSession());
                    synchronized(forms) { if(forms.size()>=10){String expired=forms.keySet().iterator().next();forms.remove(expired);req.getSession().removeAttribute("bgStep:"+expired);} forms.put(f.requestKey,f); }
                    req.getSession().setAttribute("bgStep:"+f.requestKey,1);
                    wizard(req,res,f,1); break;
                }
                case "detail": {
                    int id=id(req,"id"); Map<String,Object> receipt=dao.receipt(id);
                    if(receipt==null){res.sendError(404,"Phiếu không tồn tại.");return;}
                    prepareDetail(req, receipt, dao.detailLines(id), dao.events(id,0));
                    req.setAttribute("requestKey",UUID.randomUUID().toString()); view(req,res,"detail"); break;
                }
                case "return": case "transfer": case "incident": case "reconcile": {
                    Map<String,Object> line=dao.line(id(req,"line"));
                    if(line==null){res.sendError(404,"Dòng tài sản không tồn tại.");return;}
                    req.setAttribute("line",line); req.setAttribute("operation",action);
                    req.setAttribute("siblings",dao.lines(BanGiaoDAO.number(line,"CP_ID")));
                    req.setAttribute("requestKey",UUID.randomUUID().toString()); choices(req); view(req,res,"operation"); break;
                }
                case "history": {
                    int asset=id(req,"asset");
                    Map<String,Object> a=dao.assets().stream().filter(x->BanGiaoDAO.number(x,"TS_ID")==asset).findFirst().orElse(null);
                    if(a==null){res.sendError(404,"Tài sản không tồn tại.");return;}
                    req.setAttribute("asset",a); req.setAttribute("events",dao.events(0,asset));
                    req.setAttribute("current",dao.currentHolder(asset));
                    req.setAttribute("otherHistory",dao.otherHistory(asset)); view(req,res,"history"); break;
                }
                default:res.sendError(400,"Thao tác không hợp lệ.");
            }
        } catch(IllegalArgumentException e) { error(req,res,400,e.getMessage()); }
        catch(Exception e) { log("Không thể tải bàn giao",e);error(req,res,503,"Không thể tải dữ liệu. Vui lòng kiểm tra kết nối database và thử lại."); }
    }

    private void prepareDetail(HttpServletRequest req, Map<String,Object> receipt,
            List<Map<String,Object>> lines, List<Map<String,Object>> events) {
        receipt.put("createdText", displayUtc(receipt.get("CP_NgayLapUTC"), DISPLAY_TIME));
        receipt.put("plannedText", displayDate(receipt.get("CP_NgayDuKien")));
        receipt.put("actualText", displayDate(receipt.get("CP_NgayCapPhat")));
        receipt.put("dueText", displayDate(receipt.get("CP_NgayTraDuKien")));
        for (var line : lines) {
            line.put("returnedText", displayDate(line.get("CTCP_NgayThuHoi")));
            line.put("endedText", displayUtc(line.get("CTCP_KetThucUTC"), DISPLAY_DATE));
        }
        for (var event : events) {
            event.put("timeText", displayUtc(event.get("SK_ThoiDiemUTC"), DISPLAY_TIME));
        }
        req.setAttribute("receipt", receipt);
        req.setAttribute("lines", lines);
        req.setAttribute("events", events);
        req.setAttribute("holdingCount", lines.stream().filter(line -> BanGiaoDAO.number(line,"activeHolding")==1).count());
        req.setAttribute("reviewCount", lines.stream().filter(line -> BanGiaoDAO.number(line,"needsReview")==1).count());
        boolean returnReceipt = "ThuHoi".equals(receipt.get("CP_LoaiPhieu"));
        req.setAttribute("returnedCount", lines.stream().filter(line ->
                "DaThuHoi".equals(line.get("CTCP_TrangThai"))
                        || (returnReceipt && "DaNhan".equals(line.get("CTCP_TrangThai")))).count());
        req.setAttribute("transferredCount", lines.stream().filter(line -> "DaChuyenGiao".equals(line.get("CTCP_TrangThai"))).count());
    }

    private String displayDate(Object value) {
        if (value instanceof java.sql.Date date) return date.toLocalDate().format(DISPLAY_DATE);
        return value instanceof LocalDate date ? date.format(DISPLAY_DATE) : "";
    }

    private String displayUtc(Object value, DateTimeFormatter format) {
        LocalDateTime utc = value instanceof LocalDateTime time ? time
                : value instanceof java.sql.Timestamp stamp ? stamp.toInstant().atOffset(ZoneOffset.UTC).toLocalDateTime() : null;
        return utc == null ? "" : utc.atOffset(ZoneOffset.UTC).atZoneSameInstant(DISPLAY_ZONE).format(format);
    }

    private void list(HttpServletRequest req,HttpServletResponse res) throws Exception {
        String tab=p(req,"tab"); if(tab.isEmpty())tab="receipts";
        if(!Set.of("receipts","holdings","review").contains(tab))throw new IllegalArgumentException("Tab không hợp lệ.");
        Map<String,String> filters=new LinkedHashMap<>();
        for(String k:FILTERS) { String v=p(req,k); if(v.length()>100)throw new IllegalArgumentException("Bộ lọc quá dài."); filters.put(k,v); }
        for(String k:List.of("dept","holder"))if(!filters.get(k).isEmpty())id(req,k);
        LocalDate from=day(req,"from"),to=day(req,"to");
        if(from!=null && to!=null && from.isAfter(to))throw new IllegalArgumentException("Khoảng ngày không hợp lệ.");
        int page=p(req,"page").isEmpty()?1:id(req,"page");
        int size=p(req,"size").isEmpty()?10:id(req,"size");
        if(!Set.of(10,20,50).contains(size))throw new IllegalArgumentException("Số bản ghi/trang không hợp lệ.");
        BanGiaoDAO.Page data=dao.search(tab,filters,page,size);
        if("1".equals(p(req,"export"))) {
            res.setContentType("text/csv;charset=UTF-8");res.setHeader("Content-Disposition","attachment; filename=ban-giao.csv");
            var out=res.getWriter();out.write('\uFEFF');out.println("Mã phiếu,Tài sản,Người nhận,Phòng ban,Trạng thái");
            // Export respects all filters and streams pages, rather than truncating at the visible page.
            for(int n=1;n<=data.getPages();n++)for(Map<String,Object> row:dao.search(tab,filters,n,size).rows)
                out.println(csv(row.get("CP_MaPhieu"))+","+csv(row.get("TS_TenTaiSan"))+","+csv(row.get("CP_NguoiNhan"))+","+csv(row.get("phongBan"))+","+csv(row.get("CP_TrangThai")));
            return;
        }
        req.setAttribute("tab",tab);req.setAttribute("filters",filters);req.setAttribute("data",data);req.setAttribute("size",size);
        req.setAttribute("stats",dao.statistics()); choices(req);
        StringBuilder back=new StringBuilder(req.getContextPath()+"/admin/bangiao?tab="+tab+"&size="+size+"&page="+data.page);
        for(var entry:filters.entrySet())if(!entry.getValue().isEmpty())back.append('&').append(entry.getKey()).append('=').append(URLEncoder.encode(entry.getValue(),StandardCharsets.UTF_8));
        req.getSession().setAttribute("bgBack",back.toString());view(req,res,"index");
    }

    @Override protected void doPost(HttpServletRequest req,HttpServletResponse res) throws ServletException,IOException {
        req.setCharacterEncoding("UTF-8");TaiKhoan actor=admin(req,res);if(actor==null)return;
        Object csrf=req.getSession().getAttribute("banGiaoCsrf");
        if(csrf==null || !csrf.equals(p(req,"csrfToken"))){res.sendError(403,"Phiên xác nhận không hợp lệ.");return;}
        String action=p(req,"action");
        try {
            int result;
            if(Set.of("next","previous","save","confirm").contains(action)) { processWizard(req,res,actor.getTkId(),action);return; }
            if("cancel".equals(action)) {
                result=dao.cancel(id(req,"id"),Long.parseLong(p(req,"version")),actor.getTkId(),p(req,"requestKey"));
            } else if(Set.of("return","transfer","incident","reconcile").contains(action)) {
                if(!"on".equals(p(req,"confirmed")))throw new IllegalArgumentException("Hãy xác nhận đã kiểm tra giao nhận thực tế/căn cứ.");
                int lineId=id(req,"line");Map<String,Object> line=dao.line(lineId);
                if(line==null){res.sendError(404);return;}
                BanGiao f=new BanGiao();f.requestKey=p(req,"requestKey");f.ngayThucTe=day(req,"actual");f.ngayDuKien=f.ngayThucTe;
                f.hanTra=day(req,"due");f.phongBanId=p(req,"dept").isEmpty()?BanGiaoDAO.number(line,"PB_ID"):id(req,"dept");
                f.nguoiNhanId=p(req,"recipient").isEmpty()?0:id(req,"recipient");
                f.doiTuong=p(req,"responsibility").isEmpty()?"CaNhan":p(req,"responsibility");f.ghiChu=p(req,"notes");
                String[] selected=req.getParameterValues("source");
                if(!"return".equals(action))selected=new String[]{Integer.toString(lineId)};
                if(selected==null)throw new IllegalArgumentException("Chọn ít nhất một tài sản để thu hồi.");
                if(selected.length==0||selected.length>100)throw new IllegalArgumentException("Chọn từ 1 đến 100 dòng.");
                for(String s:selected) {
                    int source=Integer.parseInt(s);Map<String,Object> row=dao.line(source);
                    if(row==null || BanGiaoDAO.number(row,"CP_ID")!=BanGiaoDAO.number(line,"CP_ID"))throw new IllegalArgumentException("Dòng nguồn không cùng phiếu.");
                    Dong d=new Dong(); d.nguonId=source;d.taiSanId=BanGiaoDAO.number(row,"TS_ID");
                    d.tinhTrang=p(req,"condition");d.phuKien=p(req,"accessories");d.ghiChu=p(req,"notes");f.dongs.add(d);
                }
                if("incident".equals(action)) result=dao.incident(lineId,BanGiaoDAO.number(line,"TS_ID"),actor.getTkId(),f.requestKey,f.ngayThucTe,p(req,"incidentType"),p(req,"handling"),p(req,"reason")+(f.ghiChu.isEmpty()?"":"; Ghi chú: "+f.ghiChu));
                else if("reconcile".equals(action)) result=dao.reconcile(lineId,f,actor.getTkId(),p(req,"conclusion"),p(req,"proof"),p(req,"reason"));
                else result=dao.change(f,actor.getTkId(),"return".equals(action)?"ThuHoi":"ChuyenGiao",p(req,"reason"));
            } else {res.sendError(400,"Thao tác không hợp lệ.");return;}
            success(req,res,result);
        } catch(IllegalArgumentException e) {
            res.setStatus(400);inputError(req,e.getMessage());
            if(Set.of("return","transfer","incident","reconcile").contains(action)) {
                try { Map<String,Object> line=dao.line(id(req,"line"));req.setAttribute("line",line);req.setAttribute("operation",action);
                    req.setAttribute("siblings",dao.lines(BanGiaoDAO.number(line,"CP_ID")));req.setAttribute("requestKey",p(req,"requestKey"));choices(req);view(req,res,"operation");
                } catch(Exception ex){error(req,res,400,"Tham số không hợp lệ.");}
            } else error(req,res,400,e.getMessage());
        } catch(Exception e) { log("Không thể ghi bàn giao",e);error(req,res,409,"Không thể lưu. Dữ liệu có thể đã thay đổi ở phiên khác; vui lòng mở lại và kiểm tra."); }
    }

    private void processWizard(HttpServletRequest req,HttpServletResponse res,int actor,String action) throws Exception {
        String key=p(req,"formKey");BanGiao f=forms(req.getSession()).get(key);
        if(f==null)throw new IllegalArgumentException("Phiếu nhập đã hết phiên. Vui lòng lập lại từ danh sách.");
        synchronized(f) {
            int step=(Integer)req.getSession().getAttribute("bgStep:"+key);
            try {
                if(step==1) {
                    f.nguoiNhanId=id(req,"recipient");f.phongBanId=id(req,"dept");f.doiTuong=p(req,"responsibility");
                    f.ngayDuKien=day(req,"planned");f.hanTra=day(req,"due");f.mucDich=p(req,"purpose");f.ghiChu=p(req,"notes");
                } else if(step==2) {
                    String[] ids=req.getParameterValues("asset");List<Dong> lines=new ArrayList<>();
                    if(ids!=null) { if(ids.length>100)throw new IllegalArgumentException("Tối đa 100 tài sản.");
                        for(String value:ids) { Dong d=new Dong();d.taiSanId=Integer.parseInt(value);d.tinhTrang=p(req,"condition_"+value);
                            d.phuKien=p(req,"accessories_"+value);d.ghiChu=p(req,"note_"+value);lines.add(d); } }
                    f.dongs=lines;
                }
                if("previous".equals(action)) {step=Math.max(1,step-1);}
                else {
                    BanGiaoDAO.validate(f,false);
                    dao.checkRecipient(f);
                    if("confirm".equals(action)) {
                        if(step!=3||!"on".equals(p(req,"confirmed")))throw new IllegalArgumentException("Hãy kiểm tra và xác nhận giao nhận thực tế.");
                        f.ngayThucTe=day(req,"actual");int id=dao.save(f,actor,true);success(req,res,id);return;
                    }
                    if("save".equals(action)) {int id=dao.save(f,actor,false);success(req,res,id);return;}
                    if(step==2 && f.dongs.isEmpty())throw new IllegalArgumentException("Chọn ít nhất một tài sản để tiếp tục.");
                    step=Math.min(3,step+1);
                }
            } catch(IllegalArgumentException e) {res.setStatus(400);inputError(req,e.getMessage());}
            req.getSession().setAttribute("bgStep:"+key,step);wizard(req,res,f,step);
        }
    }
    private void wizard(HttpServletRequest req,HttpServletResponse res,BanGiao f,int step) throws Exception {
        choices(req);req.setAttribute("form",f);req.setAttribute("step",step);
        List<Map<String,Object>> assets=dao.assets();req.setAttribute("assets",assets);
        Map<Integer,Dong> selected=new LinkedHashMap<>();for(Dong d:f.dongs)selected.put(d.taiSanId,d);req.setAttribute("selected",selected);
        req.setAttribute("recipient",dao.people().stream().filter(x->BanGiaoDAO.number(x,"TK_ID")==f.nguoiNhanId).findFirst().orElse(null));
        req.setAttribute("department",dao.departments().stream().filter(x->BanGiaoDAO.number(x,"PB_ID")==f.phongBanId).findFirst().orElse(null));
        view(req,res,"wizard");
    }
    @SuppressWarnings("unchecked") private Map<String,BanGiao> forms(HttpSession session) {
        synchronized(session) {if(session.getAttribute("bgForms")==null)session.setAttribute("bgForms",Collections.synchronizedMap(new LinkedHashMap<String,BanGiao>()));return (Map<String,BanGiao>)session.getAttribute("bgForms");}
    }
    private void choices(HttpServletRequest req) throws Exception {req.setAttribute("people",dao.people());req.setAttribute("departments",dao.departments());req.setAttribute("today",LocalDate.now());}
    private void success(HttpServletRequest req,HttpServletResponse res,int id) throws IOException {req.getSession().setAttribute("bgSuccess","Đã lưu nghiệp vụ thành công.");res.sendRedirect(req.getContextPath()+"/admin/bangiao?action=detail&id="+id);}
    private void inputError(HttpServletRequest req,String message) {
        req.setAttribute("error",message);
        String text=message==null?"":message.toLowerCase(Locale.ROOT);
        String field=text.contains("hạn trả")?"due":text.contains("ngày dự kiến")?"planned":text.contains("ngày")?"actual":text.contains("phòng ban")?"dept":text.contains("người nhận")?"recipient":text.contains("căn cứ")?"proof":text.contains("tình trạng")?"condition":"";
        req.setAttribute("fieldErrors",Map.of(field,message==null?"Dữ liệu không hợp lệ.":message));
    }
    private static Map<String,String> pairs(String... values) {Map<String,String> map=new LinkedHashMap<>();for(int i=0;i<values.length;i+=2)map.put(values[i],values[i+1]);return map;}
    private void view(HttpServletRequest req,HttpServletResponse res,String name) throws ServletException,IOException {
        var types=pairs("Giao","Giao tài sản","ThuHoi","Thu hồi","ChuyenGiao","Chuyển giao");
        var states=pairs("Nhap","Nháp","ChoXacNhan","Chờ xác nhận","DaBanGiao","Đã bàn giao","DaCapPhat","Đã cấp phát","DaThuHoi","Đã thu hồi","DaHuy","Đã hủy");
        var conditions=pairs("Tot","Tốt","Moi","Mới","Hong","Hư hỏng","Mat","Mất","ThieuPhuKien","Thiếu phụ kiện","CanBaoTri","Cần bảo trì");
        var events=pairs("LuuNhap","Lưu nháp","LapNhap","Lập phiếu nháp","BanGiao","Xác nhận bàn giao","ThuHoi","Thu hồi","ChuyenGiao","Chuyển giao","DoiSoat","Đối soát","DoiSoatLichSu","Đối soát lịch sử","SuViec","Ghi nhận sự việc","GhiNhanTinhTrang","Ghi nhận tình trạng","HuyNhap","Hủy nháp","GuiXacNhan","Gửi yêu cầu xác nhận","XacNhanGiao","Xác nhận bàn giao","XacNhanThuHoi","Xác nhận thu hồi");
        Map<String,String> labels=new LinkedHashMap<>();labels.putAll(types);labels.putAll(states);labels.putAll(conditions);labels.putAll(events);
        labels.putAll(pairs("CaNhan","Cá nhân","PhongBan","Phòng ban","DangHieuLuc","Đang giữ","DaChuyenGiao","Đã chuyển giao","ChoGiao","Chờ giao","DaNhan","Đã tiếp nhận","CanDoiSoat","Chưa xác minh","MauThuan","Còn mâu thuẫn","ChuaCapPhat","Chưa cấp phát","DaThanhLy","Đã thanh lý","ChoXuLy","Chờ xử lý","DaHoanThanh","Đã hoàn thành"));
        req.setAttribute("labels",labels);req.setAttribute("receiptTypes",types);req.setAttribute("receiptStates",states);req.setAttribute("conditions",conditions);req.setAttribute("eventTypes",events);
        req.setAttribute("tabs",pairs("receipts","Danh sách phiếu","holdings","Tài sản đang giữ","review","Cần đối soát"));
        req.setAttribute("metrics",pairs("receipts","Tổng số phiếu","holdings","Đang chịu trách nhiệm","overdue","Quá hạn trả","review","Cần đối soát"));
        req.setAttribute("operationLabels",pairs("return","Thu hồi tài sản","transfer","Chuyển giao tài sản","incident","Ghi nhận sự việc","reconcile","Đối soát giao nhận"));
        req.getRequestDispatcher(VIEW+name+".jsp").forward(req,res);
    }
    private void error(HttpServletRequest req,HttpServletResponse res,int status,String message) throws ServletException,IOException {res.setStatus(status);req.setAttribute("error",message);view(req,res,"error");}
    private TaiKhoan admin(HttpServletRequest req,HttpServletResponse res) throws IOException {
        HttpSession session=req.getSession(false);TaiKhoan a=session==null?null:(TaiKhoan)session.getAttribute("account");
        if(a==null){res.sendRedirect(req.getContextPath()+"/login");return null;}if(!"Admin".equals(a.getVaiTro())){res.sendError(403);return null;}return a;
    }
    private static String p(HttpServletRequest r,String name) {String v=r.getParameter(name);return v==null?"":v.strip();}
    private static int id(HttpServletRequest r,String name) {try {int n=Integer.parseInt(p(r,name));if(n>0)return n;}catch(NumberFormatException ignored){}throw new IllegalArgumentException("ID hoặc số trang không hợp lệ.");}
    private static LocalDate day(HttpServletRequest r,String name) {String v=p(r,name);try{return v.isEmpty()?null:LocalDate.parse(v);}catch(DateTimeParseException e){throw new IllegalArgumentException("Ngày không hợp lệ.");}}
    private static String csv(Object value) {String s=value==null?"":value.toString();if(!s.isEmpty() && "=+-@\t\r\n".indexOf(s.charAt(0))>=0)s="'"+s;return "\""+s.replace("\"","\"\"")+"\"";}
}
