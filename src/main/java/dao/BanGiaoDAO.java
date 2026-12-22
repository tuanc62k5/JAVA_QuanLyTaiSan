package dao;

import context.DBContext;
import model.BanGiao;
import model.BanGiao.Dong;
import java.sql.*;
import java.time.*;
import java.util.*;

/** Mọi bước ghi của một nghiệp vụ dùng chung Connection và transaction. */
public class BanGiaoDAO {
    // Projection chỉ dành cho màn hình; không SELECT mật khẩu tài khoản.
    private static final String JOINS = " FROM tblchitietcapphat d JOIN tblcapphattaisan p ON p.CP_ID=d.CP_ID"
            + " JOIN tbltaisan t ON t.TS_ID=d.TS_ID JOIN tblphongban b ON b.PB_ID=p.PB_ID"
            + " LEFT JOIN tbltaikhoan n ON n.TK_ID=p.CP_NguoiNhanID ";
    private static final String VALID = "(d.CTCP_TrangThai='DangHieuLuc' AND d.CTCP_BatDauUTC IS NOT NULL"
            + " AND p.CP_NguoiNhanID IS NOT NULL AND (p.CP_XacNhanUTC IS NOT NULL OR d.CTCP_DoiSoatUTC IS NOT NULL))";
    private static final String REVIEW = "(d.CTCP_TrangThai IS NULL OR d.CTCP_TrangThai IN ('CanDoiSoat','MauThuan')"
            + " OR (d.CTCP_TrangThai='DangHieuLuc' AND (NOT " + VALID
            + " OR t.TS_TrangThai<>'DaCapPhat')) OR COALESCE((SELECT s.SK_Sau FROM tblsukiencapphat s"
            + " WHERE s.CTCP_ID=d.CTCP_ID AND s.SK_Loai='DoiSoat' ORDER BY s.SK_ID DESC LIMIT 1),'')"
            + " REGEXP '^Kết luận=(ChuaDuCanCu|MauThuan);')";
    private static final String RECEIPTS = "SELECT p.*,COALESCE(p.CP_TenPhongBanSnapshot,b.PB_TenPhongBan) phongBan,"
            + "COALESCE(p.CP_NguoiGiaoSnapshot,g.TK_HoTen) nguoiGiao,"
            + "(SELECT COUNT(*) FROM tblchitietcapphat d WHERE d.CP_ID=p.CP_ID) soTaiSan,"
            + "(SELECT COUNT(*) FROM tblchitietcapphat d WHERE d.CP_ID=p.CP_ID AND d.CTCP_TrangThai='DaThuHoi') daThuHoi,"
            + "(SELECT COUNT(*) FROM tblchitietcapphat d WHERE d.CP_ID=p.CP_ID AND d.CTCP_TrangThai='DaChuyenGiao') daChuyenGiao"
            + " FROM tblcapphattaisan p JOIN tblphongban b ON b.PB_ID=p.PB_ID"
            + " LEFT JOIN tbltaikhoan n ON n.TK_ID=p.CP_NguoiNhanID"
            + " JOIN tbltaikhoan g ON g.TK_ID=p.CP_NguoiGiaoID ";

    public static class Page {
        public List<Map<String,Object>> rows;
        public long total;
        public int page, size;
        public List<Map<String,Object>> getRows() { return rows; }
        public long getTotal() { return total; }
        public int getPage() { return page; }
        public long getPages() { return Math.max(1,(total+size-1)/size); }
    }

    public Page search(String tab, Map<String,String> f, int page, int size) throws Exception {
        List<Object> args = new ArrayList<>();
        String keyword = "%" + f.getOrDefault("q", "") + "%";
        String base, where;
        if ("receipts".equals(tab)) {
            base = RECEIPTS;
            where = " WHERE (p.CP_MaPhieu LIKE ? OR p.CP_NguoiNhan LIKE ? OR EXISTS"
                    + " (SELECT 1 FROM tblchitietcapphat x JOIN tbltaisan a ON a.TS_ID=x.TS_ID"
                    + " WHERE x.CP_ID=p.CP_ID AND (a.TS_MaTaiSan LIKE ? OR a.TS_TenTaiSan LIKE ?)))";
            Collections.addAll(args,keyword,keyword,keyword,keyword);
            where += filter(f,args,"type","p.CP_LoaiPhieu");
            where += filter(f,args,"status","p.CP_TrangThai");
            if ("1".equals(f.get("review"))) where += " AND p.CP_ID IN (SELECT p.CP_ID" + JOINS + " WHERE " + REVIEW + ")";
            if (f.containsKey("from") && !f.get("from").isEmpty()) { where += " AND COALESCE(p.CP_NgayCapPhat,p.CP_NgayDuKien)>=?"; args.add(f.get("from")); }
            if (f.containsKey("to") && !f.get("to").isEmpty()) { where += " AND COALESCE(p.CP_NgayCapPhat,p.CP_NgayDuKien)<=?"; args.add(f.get("to")); }
            String result = f.getOrDefault("returned", "");
            if (!result.isEmpty()) {
                String cnt="(SELECT COUNT(*) FROM tblchitietcapphat r WHERE r.CP_ID=p.CP_ID AND r.CTCP_TrangThai='DaThuHoi')";
                if ("none".equals(result)) where += " AND "+cnt+"=0";
                if ("partial".equals(result)) where += " AND "+cnt+">0 AND "+cnt+"<(SELECT COUNT(*) FROM tblchitietcapphat r WHERE r.CP_ID=p.CP_ID)";
                if ("all".equals(result)) where += " AND "+cnt+">0 AND "+cnt+"=(SELECT COUNT(*) FROM tblchitietcapphat r WHERE r.CP_ID=p.CP_ID)";
            }
        } else {
            base = "SELECT d.*,p.CP_MaPhieu,p.CP_NguoiNhan,p.CP_NguoiNhanID,p.CP_LoaiDoiTuong,p.PB_ID,"
                    + "p.CP_NgayTraDuKien,p.CP_TrangThai,p.CP_LoaiPhieu,b.PB_TenPhongBan phongBan,n.TK_HoTen nguoiHienTai,"
                    + "t.TS_MaTaiSan,t.TS_TenTaiSan,t.TS_TrangThai,t.TS_TinhTrang,"
                    + "DATEDIFF(CURRENT_DATE(),DATE(DATE_ADD(d.CTCP_BatDauUTC,INTERVAL 7 HOUR))) soNgay,"
                    + "(p.CP_NgayTraDuKien<CURRENT_DATE()) quaHan" + JOINS;
            where = " WHERE " + ("holdings".equals(tab) ? VALID : REVIEW)
                    + " AND (t.TS_MaTaiSan LIKE ? OR t.TS_TenTaiSan LIKE ? OR n.TK_HoTen LIKE ? OR p.CP_NguoiNhan LIKE ?)";
            Collections.addAll(args,keyword,keyword,keyword,keyword);
            where += filter(f,args,"holder","p.CP_NguoiNhanID");
            if ("1".equals(f.get("overdue"))) where += " AND p.CP_NgayTraDuKien<CURRENT_DATE()";
        }
        where += filter(f,args,"dept","p.PB_ID");
        if ("1".equals(f.get("inactive"))) where += " AND b.PB_TrangThai=0";
        if ("1".equals(f.get("locked"))) where += " AND n.TK_TrangThai=0";
        String sort="oldest".equals(f.get("sort"))?" ASC":" DESC";
        try (Connection c=connection()) {
            Page result=new Page(); result.size=size;
            result.total=((Number)one(c,"SELECT COUNT(*) total FROM ("+base+where+") filtered",args.toArray()).get("total")).longValue();
            result.page=(int)Math.min(page,Math.max(1,(result.total+size-1)/size));
            args.add(size); args.add((result.page-1)*size);
            result.rows=query(c,base+where+" ORDER BY p.CP_ID"+sort+("receipts".equals(tab)?"":",d.CTCP_ID"+sort)+" LIMIT ? OFFSET ?",args.toArray());
            return result;
        }
    }

    private String filter(Map<String,String> f,List<Object> args,String name,String column) {
        String value=f.getOrDefault(name,"");
        if(value.isEmpty()) return "";
        args.add(value); return " AND "+column+"=?";
    }
    public Map<String,Object> statistics() throws Exception {
        try(Connection c=connection()) {
            return one(c,"SELECT (SELECT COUNT(*) FROM tblcapphattaisan) receipts,"
                    + "(SELECT COUNT(*)"+JOINS+" WHERE "+VALID+") holdings,"
                    + "(SELECT COUNT(*)"+JOINS+" WHERE "+VALID+" AND p.CP_NgayTraDuKien<CURRENT_DATE()) overdue,"
                    + "(SELECT COUNT(*)"+JOINS+" WHERE "+REVIEW+") review");
        }
    }
    public List<Map<String,Object>> people() throws Exception {
        try(Connection c=connection()) { return query(c,"SELECT TK_ID,TK_HoTen,PB_ID,TK_TrangThai FROM tbltaikhoan ORDER BY TK_HoTen,TK_ID"); }
    }
    public List<Map<String,Object>> departments() throws Exception {
        try(Connection c=connection()) { return query(c,"SELECT PB_ID,PB_TenPhongBan,PB_TrangThai FROM tblphongban ORDER BY PB_TenPhongBan"); }
    }
    public void checkRecipient(BanGiao form) throws Exception {
        try(Connection c=connection()) {receiver(c,form);}
    }
    public List<Map<String,Object>> assets() throws Exception {
        try(Connection c=connection()) {
            List<Map<String,Object>> rows=query(c,"SELECT t.*,m.DMTS_TenDanhMuc danhMuc,"+blockingColumns()
                    + " FROM tbltaisan t JOIN tbldanhmuctaisan m ON m.DMTS_ID=t.DMTS_ID ORDER BY t.TS_ID");
            for(Map<String,Object> row:rows) row.put("lyDo",unavailable(row));
            return rows;
        }
    }
    private String blockingColumns() {
        return "(SELECT COUNT(*) FROM tblchitietcapphat x WHERE x.TS_ID=t.TS_ID AND (x.CTCP_TrangThai='DangHieuLuc'"
                + " OR x.CTCP_TrangThai IS NULL OR x.CTCP_TrangThai IN ('CanDoiSoat','MauThuan'))) blocked,"
                + "(SELECT COUNT(*) FROM tblbaotritaisan x WHERE x.TS_ID=t.TS_ID AND x.BT_TrangThai NOT IN ('DaHoanThanh','DaHuy')) maintenance,"
                + "(SELECT COUNT(*) FROM tblchitietthanhly x JOIN tblthanhlytaisan l ON l.TL_ID=x.TL_ID"
                + " WHERE x.TS_ID=t.TS_ID AND l.TL_TrangThai<>'DaHuy') liquidation";
    }
    private String unavailable(Map<String,Object> a) {
        if(number(a,"blocked")>0) return "Đang có người giữ hoặc cần đối soát";
        if(!"ChuaCapPhat".equals(a.get("TS_TrangThai"))) return "Trạng thái sử dụng chưa cho phép cấp phát";
        return physicalBlock(a);
    }
    private String physicalBlock(Map<String,Object> a) {
        if(!Boolean.TRUE.equals(a.get("TS_DangQuanLy")) && number(a,"TS_DangQuanLy")==0) return "Đã ngừng quản lý";
        if(number(a,"liquidation")>0 || "DaThanhLy".equals(a.get("TS_TrangThai"))) return "Có hồ sơ thanh lý";
        if(number(a,"maintenance")>0) return "Đang chờ hoặc đang bảo trì";
        if(!Set.of("Tot","Moi").contains(str(a,"TS_TinhTrang"))) return "Tình trạng chưa đủ điều kiện sử dụng";
        return "";
    }
    public Map<String,Object> receipt(int id) throws Exception {
        try(Connection c=connection()) { return one(c,RECEIPTS+" WHERE p.CP_ID=?",id); }
    }
    public List<Map<String,Object>> lines(int id) throws Exception {
        try(Connection c=connection()) { return query(c,"SELECT d.*,t.TS_MaTaiSan,t.TS_TenTaiSan,t.TS_TinhTrang,t.TS_TrangThai"
                + " FROM tblchitietcapphat d JOIN tbltaisan t ON t.TS_ID=d.TS_ID WHERE d.CP_ID=? ORDER BY d.CTCP_ID",id); }
    }
    public List<Map<String,Object>> detailLines(int id) throws Exception {
        String sql = "SELECT d.*,t.TS_MaTaiSan,t.TS_TenTaiSan,t.TS_TinhTrang,t.TS_TrangThai,t.TS_DangQuanLy,"
                + VALID + " activeHolding," + REVIEW + " needsReview," + blockingColumns()
                + JOINS + " WHERE d.CP_ID=? ORDER BY d.CTCP_ID";
        try (Connection conn = connection()) {
            var lines = query(conn, sql, id);
            for (var line : lines) {
                line.put("canTransfer", number(line, "activeHolding") == 1 && physicalBlock(line).isEmpty());
            }
            return lines;
        }
    }
    public Map<String,Object> line(int id) throws Exception {
        try(Connection c=connection()) { return one(c,"SELECT d.*,p.CP_MaPhieu,p.CP_NguoiNhan,p.CP_NguoiNhanID,p.PB_ID,"
                + "n.TK_HoTen nguoiHienTai,b.PB_TenPhongBan phongBan,t.TS_MaTaiSan,t.TS_TenTaiSan,t.TS_TrangThai,t.TS_TinhTrang"
                + JOINS+" WHERE d.CTCP_ID=?",id); }
    }
    public Map<String,Object> currentHolder(int assetId) throws Exception {
        try(Connection c=connection()) {return one(c,"SELECT d.CTCP_ID,d.CTCP_BatDauUTC,p.CP_ID,p.CP_MaPhieu,p.CP_LoaiDoiTuong,n.TK_HoTen,b.PB_TenPhongBan"+JOINS+" WHERE t.TS_ID=? AND "+VALID,assetId);}
    }
    public List<Map<String,Object>> events(int receiptId, int assetId) throws Exception {
        try(Connection c=connection()) {
            return query(c,"SELECT s.*,p.CP_MaPhieu FROM tblsukiencapphat s JOIN tblcapphattaisan p ON p.CP_ID=s.CP_ID"
                    + (assetId>0?" WHERE (s.CTCP_ID IN (SELECT CTCP_ID FROM tblchitietcapphat WHERE TS_ID=?)"
                    + " OR (s.CTCP_ID IS NULL AND s.CP_ID IN (SELECT CP_ID FROM tblchitietcapphat WHERE TS_ID=?)))":" WHERE s.CP_ID=?")
                    + " ORDER BY s.SK_ThoiDiemUTC DESC,s.SK_ID DESC",assetId>0?new Object[]{assetId,assetId}:new Object[]{receiptId});
        }
    }
    public List<Map<String,Object>> otherHistory(int assetId) throws Exception {
        try(Connection c=connection()) {
            return query(c,"SELECT 'Bảo trì' COLLATE utf8mb4_unicode_ci loai,BT_NgayBaoTri ngay,BT_MaPhieu COLLATE utf8mb4_unicode_ci ma,BT_LyDo COLLATE utf8mb4_unicode_ci noiDung,BT_TrangThai COLLATE utf8mb4_unicode_ci trangThai"
                    + " FROM tblbaotritaisan WHERE TS_ID=? UNION ALL"
                    + " SELECT 'Kiểm kê' COLLATE utf8mb4_unicode_ci,k.KK_NgayKiemKe,k.KK_MaPhieu COLLATE utf8mb4_unicode_ci,d.CTKK_GhiChu COLLATE utf8mb4_unicode_ci,d.CTKK_KetQua COLLATE utf8mb4_unicode_ci"
                    + " FROM tblchitietkiemke d JOIN tblkiemketaisan k ON k.KK_ID=d.KK_ID WHERE d.TS_ID=? UNION ALL"
                    + " SELECT 'Thanh lý' COLLATE utf8mb4_unicode_ci,l.TL_NgayThanhLy,l.TL_MaPhieu COLLATE utf8mb4_unicode_ci,l.TL_LyDo COLLATE utf8mb4_unicode_ci,l.TL_TrangThai COLLATE utf8mb4_unicode_ci"
                    + " FROM tblchitietthanhly d JOIN tblthanhlytaisan l ON l.TL_ID=d.TL_ID WHERE d.TS_ID=? ORDER BY ngay DESC",assetId,assetId,assetId);
        }
    }

    public BanGiao draft(int id) throws Exception {
        Map<String,Object> p=receipt(id); require(p!=null,"Phiếu không tồn tại.");
        require("Nhap".equals(p.get("CP_TrangThai")) && "Giao".equals(p.get("CP_LoaiPhieu")),"Chỉ sửa phiếu giao nháp.");
        BanGiao f=new BanGiao(); f.id=id; f.version=((Number)p.get("CP_PhienBan")).longValue(); f.nguoiNhanId=number(p,"CP_NguoiNhanID");
        f.phongBanId=number(p,"PB_ID"); f.doiTuong=str(p,"CP_LoaiDoiTuong"); f.ngayDuKien=date(p,"CP_NgayDuKien");
        f.hanTra=date(p,"CP_NgayTraDuKien"); f.mucDich=str(p,"CP_LyDo"); f.ghiChu=str(p,"CP_GhiChu");
        for(Map<String,Object> row:lines(id)) { Dong d=new Dong(); d.taiSanId=number(row,"TS_ID");
            d.tinhTrang=str(row,"CTCP_TinhTrangKhiGiao"); d.phuKien=str(row,"CTCP_PhuKienSnapshot"); d.ghiChu=str(row,"CTCP_GhiChu"); f.dongs.add(d); }
        f.requestKey=UUID.randomUUID().toString(); return f;
    }

    public int save(BanGiao f,int actor,boolean confirm) throws Exception {
        validate(f,confirm);
        return transaction(f.requestKey,actor,confirm?"BanGiao":"LuuNhap",c -> {
            Map<String,Object> user=actor(c,actor);
            Map<String,Object> receiver=receiver(c,f);
            lockAssets(c,f.dongs);
            Map<String,Object> old=null;
            if(f.id>0) { old=one(c,"SELECT * FROM tblcapphattaisan WHERE CP_ID=? FOR UPDATE",f.id);
                require(old!=null && "Nhap".equals(old.get("CP_TrangThai")) && "Giao".equals(old.get("CP_LoaiPhieu")),"Phiếu không còn ở trạng thái nháp.");
                require(((Number)old.get("CP_PhienBan")).longValue()==f.version,"Phiếu đã đổi ở phiên khác; hãy mở lại."); }
            if(confirm) for(Dong d:f.dongs) { Map<String,Object> a=asset(c,d.taiSanId);
                require(Set.of("Tot","Moi").contains(d.tinhTrang),"Chỉ bàn giao tài sản có tình trạng tốt hoặc mới.");
                require(unavailable(a).isEmpty() && "ChuaCapPhat".equals(a.get("TS_TrangThai")),"Tài sản "+a.get("TS_MaTaiSan")+" không đủ điều kiện: "+unavailable(a)); }
            int id;
            if(old==null) id=insertReceipt(c,f,actor,user,receiver,"Giao",confirm?"DaBanGiao":"Nhap");
            else { id=f.id;
                update(c,"UPDATE tblcapphattaisan SET PB_ID=?,CP_NguoiNhan=?,CP_NguoiNhanID=?,CP_LoaiDoiTuong=?,"
                        + "CP_NgayDuKien=?,CP_NgayTraDuKien=?,CP_LyDo=?,CP_GhiChu=?,CP_TenPhongBanSnapshot=?,CP_PhienBan=CP_PhienBan+1,"
                        + "CP_TrangThai=?,CP_NgayCapPhat=?,CP_ThucHienUTC=?,CP_XacNhanUTC=?,CP_NguoiXacNhanID=? WHERE CP_ID=?",
                        f.phongBanId,receiver.get("TK_HoTen"),f.nguoiNhanId,f.doiTuong,f.ngayDuKien,f.hanTra,f.mucDich,f.ghiChu,
                        receiver.get("phongBan"),confirm?"DaBanGiao":"Nhap",confirm?f.ngayThucTe:null,confirm?effective(f.ngayThucTe):null,
                        confirm?utcNow():null,confirm?actor:null,id);
                try(PreparedStatement ps=c.prepareStatement("DELETE FROM tblchitietcapphat WHERE CP_ID=? AND CTCP_TrangThai='ChoGiao'")) { ps.setInt(1,id); ps.executeUpdate(); }
            }
            for(Dong d:f.dongs) { insertLine(c,id,d,asset(c,d.taiSanId),confirm?"DangHieuLuc":"ChoGiao",confirm?effective(f.ngayThucTe):null);
                if(confirm) update(c,"UPDATE tbltaisan SET TS_TrangThai='DaCapPhat',TS_TinhTrang=? WHERE TS_ID=?",d.tinhTrang,d.taiSanId); }
            event(c,id,null,confirm?"BanGiao":"LuuNhap",actor,str(user,"TK_HoTen"),f.mucDich,snapshot(old),snapshot(one(c,"SELECT * FROM tblcapphattaisan WHERE CP_ID=?",id)),f.requestKey);
            return id;
        });
    }

    public int cancel(int id,long version,int actor,String key) throws Exception {
        return transaction(key,actor,"HuyNhap",c -> {
            Map<String,Object> user=actor(c,actor),old=one(c,"SELECT * FROM tblcapphattaisan WHERE CP_ID=? FOR UPDATE",id);
            require(old!=null && "Nhap".equals(old.get("CP_TrangThai")),"Chỉ hủy phiếu nháp.");
            require(((Number)old.get("CP_PhienBan")).longValue()==version,"Phiếu đã được thay đổi.");
            update(c,"UPDATE tblcapphattaisan SET CP_TrangThai='DaHuy',CP_PhienBan=CP_PhienBan+1 WHERE CP_ID=?",id);
            event(c,id,null,"HuyNhap",actor,str(user,"TK_HoTen"),"Hủy nháp",snapshot(old),"DaHuy",key); return id;
        });
    }

    /** Danh sách dòng nguồn cho phép thu hồi một phần hoặc toàn bộ, tối đa 100. */
    public int change(BanGiao f,int actor,String kind,String reason) throws Exception {
        require(Set.of("ThuHoi","ChuyenGiao").contains(kind),"Loại nghiệp vụ không hợp lệ.");
        validate(f,true); text(reason,2000,true,"Lý do");
        for(Dong d:f.dongs) text(d.phuKien,2000,true,"Phụ kiện (ghi Không có nếu không kèm phụ kiện)");
        return transaction(f.requestKey,actor,kind,c -> {
            Map<String,Object> user=actor(c,actor);
            Map<String,Object> recipient="ChuyenGiao".equals(kind)?receiver(c,f):null;
            lockAssets(c,f.dongs);
            List<Map<String,Object>> sources=new ArrayList<>();
            for(Dong d:f.dongs) {
                Map<String,Object> source=activeSource(c,d.nguonId,d.taiSanId,f.ngayThucTe);
                if("ChuyenGiao".equals(kind)) {
                    require(Set.of("Tot","Moi").contains(d.tinhTrang),"Tài sản chưa đủ điều kiện chuyển giao.");
                    Map<String,Object> a=asset(c,d.taiSanId);
                    require(physicalBlock(a).isEmpty(),"Tài sản chưa đủ điều kiện chuyển giao.");
                    boolean sameType=f.doiTuong.equals(source.get("CP_LoaiDoiTuong")) || ("CaNhan".equals(f.doiTuong)&&source.get("CP_LoaiDoiTuong")==null);
                    require(!(sameType && f.phongBanId==number(source,"PB_ID") && ("PhongBan".equals(f.doiTuong)||f.nguoiNhanId==number(source,"CP_NguoiNhanID"))),"Đối tượng nhận không thay đổi.");
                }
                sources.add(source);
            }
            if(recipient==null) { f.nguoiNhanId=actor; f.phongBanId=number(sources.get(0),"PB_ID");
                recipient=new LinkedHashMap<>(user); recipient.put("phongBan",one(c,"SELECT PB_TenPhongBan FROM tblphongban WHERE PB_ID=?",f.phongBanId).get("PB_TenPhongBan")); }
            f.mucDich=reason;
            int id=insertReceipt(c,f,actor,user,recipient,kind,"ThuHoi".equals(kind)?"DaThuHoi":"DaBanGiao");
            for(int i=0;i<f.dongs.size();i++) {
                Dong d=f.dongs.get(i); Map<String,Object> source=sources.get(i);
                boolean returning="ThuHoi".equals(kind);
                update(c,"UPDATE tblchitietcapphat SET CTCP_TrangThai=?,CTCP_KetThucUTC=?,CTCP_NgayThuHoi=?,CTCP_TinhTrangKhiThuHoi=? WHERE CTCP_ID=?",
                        returning?"DaThuHoi":"DaChuyenGiao",effective(f.ngayThucTe),returning?f.ngayThucTe:null,returning?d.tinhTrang:null,d.nguonId);
                int newLine=insertLine(c,id,d,asset(c,d.taiSanId),returning?"DaNhan":"DangHieuLuc",returning?null:effective(f.ngayThucTe));
                if(returning) update(c,"UPDATE tblchitietcapphat SET CTCP_NgayThuHoi=? WHERE CTCP_ID=?",f.ngayThucTe,newLine);
                update(c,"UPDATE tbltaisan SET TS_TrangThai=?,TS_TinhTrang=? WHERE TS_ID=?",returning?"ChuaCapPhat":"DaCapPhat",d.tinhTrang,d.taiSanId);
                event(c,number(source,"CP_ID"),d.nguonId,kind,actor,str(user,"TK_HoTen"),reason,snapshot(source),"Phiếu "+id+"; tình trạng="+d.tinhTrang+"; phụ kiện="+d.phuKien+"; ghi chú="+d.ghiChu,UUID.randomUUID().toString());
            }
            event(c,id,null,kind,actor,str(user,"TK_HoTen"),reason,null,"Nguồn: "+sources.stream().map(x->str(x,"CP_MaPhieu")).toList(),f.requestKey);
            return id;
        });
    }

    public int incident(int lineId,int assetId,int actor,String key,LocalDate day,String kind,String status,String content) throws Exception {
        require(Set.of("Hong","Mat","ThieuPhuKien","Khac").contains(kind),"Loại sự việc không hợp lệ.");
        require(Set.of("ChoXuLy","DangXuLy","DaXuLy").contains(status),"Trạng thái xử lý không hợp lệ.");
        text(content,4000,true,"Nội dung sự việc"); realDate(day);
        return transaction(key,actor,"SuViec",c -> {
            Map<String,Object> user=actor(c,actor); lockAssets(c,List.of(dong(assetId)));
            Map<String,Object> source=activeSource(c,lineId,assetId,day),before=asset(c,assetId);
            // Đã xử lý không tự phục hồi tình trạng; cần kiểm tra thực tế trong nghiệp vụ tiếp theo.
            if(!"Khac".equals(kind)) update(c,"UPDATE tbltaisan SET TS_TinhTrang=? WHERE TS_ID=?",kind,assetId);
            event(c,number(source,"CP_ID"),lineId,"SuViec",actor,str(user,"TK_HoTen"),content,snapshot(before),
                    "Ngày="+day+"; loại="+kind+"; xử lý="+status+"; "+snapshot(asset(c,assetId)),key);
            return number(source,"CP_ID");
        });
    }

    /** Không thay tên/ID người nhận, phòng ban hay nội dung chứng từ lịch sử. */
    public int reconcile(int lineId,BanGiao f,int actor,String conclusion,String proof,String reason) throws Exception {
        require(f!=null && f.dongs!=null && f.dongs.size()==1,"Đối soát từng dòng tài sản.");
        require(Set.of("ChuaDuCanCu","MauThuan","DangGiu","DaTra").contains(conclusion),"Kết luận không hợp lệ.");
        text(proof,1000,true,"Căn cứ chứng từ"); text(reason,2000,true,"Lý do đối soát");
        return transaction(f.requestKey,actor,"DoiSoat",c -> {
            Map<String,Object> user=actor(c,actor); lockAssets(c,f.dongs);
            Map<String,Object> src=one(c,"SELECT d.*,p.CP_TrangThai,p.CP_MaPhieu FROM tblchitietcapphat d JOIN tblcapphattaisan p ON p.CP_ID=d.CP_ID WHERE d.CTCP_ID=? FOR UPDATE",lineId);
            require(src!=null && number(src,"TS_ID")==f.dongs.get(0).taiSanId,"Dòng gốc không hợp lệ.");
            require(src.get("CTCP_TrangThai")==null || Set.of("CanDoiSoat","MauThuan","DangHieuLuc").contains(str(src,"CTCP_TrangThai")),"Dòng này đã kết thúc hoặc đã đối soát.");
            int original=number(src,"CP_ID");
            String before=snapshot(src)+"; "+snapshot(asset(c,number(src,"TS_ID")));
            if(Set.of("ChuaDuCanCu","MauThuan").contains(conclusion)) {
                if(!"DangHieuLuc".equals(src.get("CTCP_TrangThai"))) update(c,"UPDATE tblchitietcapphat SET CTCP_TrangThai=? WHERE CTCP_ID=?",conclusion.equals("MauThuan")?"MauThuan":"CanDoiSoat",lineId);
            } else {
                validate(f,true);
                require(!f.ngayThucTe.isBefore(Optional.ofNullable(date(src,"CTCP_BatDauUTC")).orElse(f.ngayThucTe)),"Ngày hiệu lực trước trách nhiệm hiện tại.");
                Map<String,Object> a=asset(c,number(src,"TS_ID"));
                List<Map<String,Object>> others=query(c,"SELECT CTCP_ID FROM tblchitietcapphat WHERE TS_ID=? AND CTCP_ID<>? AND (CTCP_TrangThai='DangHieuLuc' OR CTCP_TrangThai IS NULL OR CTCP_TrangThai IN ('CanDoiSoat','MauThuan')) FOR UPDATE",number(src,"TS_ID"),lineId);
                require(others.isEmpty(),"Còn dòng trách nhiệm khác cần xử lý; không thể tự kết luận.");
                update(c,"UPDATE tblchitietcapphat SET CTCP_TrangThai=?,CTCP_KetThucUTC=?,CTCP_NguoiDoiSoatID=?,CTCP_DoiSoatUTC=? WHERE CTCP_ID=?",
                        "DangGiu".equals(conclusion)?"DaChuyenGiao":"DaThuHoi",effective(f.ngayThucTe),actor,utcNow(),lineId);
                if("DangGiu".equals(conclusion)) {
                    Map<String,Object> recipient=receiver(c,f);
                    int newId=insertReceipt(c,f,actor,user,recipient,"Giao","DaBanGiao");
                    Dong d=f.dongs.get(0); d.nguonId=lineId; insertLine(c,newId,d,a,"DangHieuLuc",effective(f.ngayThucTe));
                    update(c,"UPDATE tbltaisan SET TS_TrangThai='DaCapPhat',TS_TinhTrang=? WHERE TS_ID=?",d.tinhTrang,d.taiSanId);
                    event(c,newId,null,"DoiSoat",actor,str(user,"TK_HoTen"),"Căn cứ: "+proof+"; "+reason,before,"Xác lập từ dòng nguồn #"+lineId+"; người nhận="+recipient.get("TK_HoTen")+"; phòng ban="+recipient.get("phongBan"),UUID.randomUUID().toString());
                } else {
                    update(c,"UPDATE tblchitietcapphat SET CTCP_NgayThuHoi=?,CTCP_TinhTrangKhiThuHoi=? WHERE CTCP_ID=?",f.ngayThucTe,f.dongs.get(0).tinhTrang,lineId);
                    update(c,"UPDATE tbltaisan SET TS_TrangThai='ChuaCapPhat',TS_TinhTrang=? WHERE TS_ID=?",f.dongs.get(0).tinhTrang,number(src,"TS_ID"));
                }
            }
            event(c,original,lineId,"DoiSoat",actor,str(user,"TK_HoTen"),"Căn cứ: "+proof+"; "+reason,before,
                    "Kết luận="+conclusion+"; "+snapshot(one(c,"SELECT * FROM tblchitietcapphat WHERE CTCP_ID=?",lineId))+"; "+snapshot(asset(c,number(src,"TS_ID"))),f.requestKey);
            return original;
        });
    }

    private Map<String,Object> activeSource(Connection c,int id,int asset,LocalDate day) throws Exception {
        Map<String,Object> s=one(c,"SELECT d.*,p.CP_MaPhieu,p.CP_NguoiNhanID,p.CP_LoaiDoiTuong,p.PB_ID,p.CP_XacNhanUTC FROM tblchitietcapphat d JOIN tblcapphattaisan p ON p.CP_ID=d.CP_ID WHERE d.CTCP_ID=? FOR UPDATE",id);
        require(s!=null && number(s,"TS_ID")==asset && "DangHieuLuc".equals(s.get("CTCP_TrangThai"))
                && s.get("CTCP_BatDauUTC")!=null && s.get("CP_NguoiNhanID")!=null
                && (s.get("CP_XacNhanUTC")!=null || s.get("CTCP_DoiSoatUTC")!=null),"Trách nhiệm đã thay đổi hoặc chưa được xác minh.");
        require(!day.isBefore(date(s,"CTCP_BatDauUTC")),"Ngày thực tế trước ngày bắt đầu trách nhiệm.");
        return s;
    }
    private void lockAssets(Connection c,List<Dong> lines) throws Exception {
        for(int id:lines.stream().map(d->d.taiSanId).distinct().sorted().toList())
            require(one(c,"SELECT TS_ID FROM tbltaisan WHERE TS_ID=? FOR UPDATE",id)!=null,"Tài sản không tồn tại.");
    }
    private Map<String,Object> asset(Connection c,int id) throws Exception {
        Map<String,Object> row=one(c,"SELECT t.*,m.DMTS_TenDanhMuc danhMuc,"+blockingColumns()+" FROM tbltaisan t JOIN tbldanhmuctaisan m ON m.DMTS_ID=t.DMTS_ID WHERE t.TS_ID=?",id);
        require(row!=null,"Tài sản không tồn tại."); return row;
    }
    private Map<String,Object> actor(Connection c,int id) throws Exception {
        Map<String,Object> user=one(c,"SELECT TK_ID,TK_HoTen,TK_VaiTro,TK_TrangThai FROM tbltaikhoan WHERE TK_ID=? FOR UPDATE",id);
        require(user!=null && "Admin".equals(user.get("TK_VaiTro")) && number(user,"TK_TrangThai")==1,"Không có quyền thao tác."); return user;
    }
    private Map<String,Object> receiver(Connection c,BanGiao f) throws Exception {
        Map<String,Object> b=one(c,"SELECT PB_TenPhongBan,PB_TrangThai FROM tblphongban WHERE PB_ID=? FOR UPDATE",f.phongBanId);
        require(b!=null && number(b,"PB_TrangThai")==1,"Phòng ban không hoạt động.");
        Map<String,Object> n=one(c,"SELECT TK_ID,TK_HoTen,TK_TrangThai,PB_ID FROM tbltaikhoan WHERE TK_ID=? FOR UPDATE",f.nguoiNhanId);
        require(n!=null && number(n,"TK_TrangThai")==1,"Người nhận không tồn tại hoặc đã bị khóa.");
        require(number(n,"PB_ID")==f.phongBanId,"Người nhận/đại diện phải thuộc phòng ban nhận.");
        n.put("phongBan",b.get("PB_TenPhongBan")); return n;
    }
    private int insertReceipt(Connection c,BanGiao f,int actor,Map<String,Object> user,Map<String,Object> n,String type,String status) throws Exception {
        // Giữ quy tắc mã UUID của dữ liệu hiện hữu, không đổi quy tắc mã khi chưa được duyệt.
        String code=(type.equals("ThuHoi")?"TH":type.equals("ChuyenGiao")?"CG":"G")+UUID.randomUUID().toString().replace("-","").substring(0,25);
        return insert(c,"INSERT INTO tblcapphattaisan (CP_MaPhieu,PB_ID,CP_NguoiNhan,CP_NguoiGiaoID,CP_NgayCapPhat,CP_LyDo,CP_TrangThai,CP_GhiChu,CP_LoaiPhieu,CP_LoaiDoiTuong,CP_NguoiNhanID,CP_NguoiLapID,CP_NguoiXacNhanID,CP_NgayLapUTC,CP_NgayDuKien,CP_NgayTraDuKien,CP_ThucHienUTC,CP_XacNhanUTC,CP_TenPhongBanSnapshot,CP_NguoiGiaoSnapshot,CP_RequestKey,CP_PhienBan) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,1)",
                code,f.phongBanId,n.get("TK_HoTen"),actor,"Nhap".equals(status)?null:f.ngayThucTe,f.mucDich,status,f.ghiChu,type,f.doiTuong,
                f.nguoiNhanId,actor,"Nhap".equals(status)?null:actor,utcNow(),f.ngayDuKien,f.hanTra,"Nhap".equals(status)?null:effective(f.ngayThucTe),
                "Nhap".equals(status)?null:utcNow(),n.get("phongBan"),user.get("TK_HoTen"),f.requestKey);
    }
    private int insertLine(Connection c,int id,Dong d,Map<String,Object> a,String state,LocalDateTime start) throws Exception {
        return insert(c,"INSERT INTO tblchitietcapphat (CP_ID,TS_ID,CTCP_TinhTrangKhiGiao,CTCP_GhiChu,CTCP_TrangThai,CTCP_DongNguonID,CTCP_BatDauUTC,CTCP_MaTaiSanSnapshot,CTCP_TenTaiSanSnapshot,CTCP_DanhMucSnapshot,CTCP_ViTriSnapshot,CTCP_PhuKienSnapshot,CTCP_NguoiKiemTraID,CTCP_KiemTraUTC,CTCP_NgayThuHoi,CTCP_TinhTrangKhiThuHoi) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                id,d.taiSanId,d.tinhTrang,d.ghiChu,state,d.nguonId==0?null:d.nguonId,start,a.get("TS_MaTaiSan"),a.get("TS_TenTaiSan"),a.get("danhMuc"),a.get("TS_ViTri"),d.phuKien,null,null,"DaNhan".equals(state)?LocalDate.now():null,"DaNhan".equals(state)?d.tinhTrang:null);
    }
    private void event(Connection c,int id,Integer line,String kind,int actor,String name,String reason,String before,String after,String key) throws Exception {
        insert(c,"INSERT INTO tblsukiencapphat (CP_ID,CTCP_ID,SK_Loai,SK_NguoiThucHienID,SK_NguoiThucHienSnapshot,SK_ThoiDiemUTC,SK_LyDo,SK_Truoc,SK_Sau,SK_RequestKey) VALUES (?,?,?,?,?,?,?,?,?,?)",
                id,line,kind,actor,name,utcNow(),reason,before,after,key);
    }
    @FunctionalInterface private interface Work { int run(Connection c) throws Exception; }
    private int transaction(String key,int actor,String kind,Work work) throws Exception {
        require(key!=null && UUID.fromString(key).toString().equals(key),"Mã yêu cầu không hợp lệ.");
        try(Connection c=connection()) {
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            c.setAutoCommit(false);
            try {
                // Serialize double submit before business checks; database UNIQUE remains final guard.
                Map<String,Object> lock=one(c,"SELECT GET_LOCK(?,10) acquired","qlts.bg."+key);
                require(number(lock,"acquired")==1,"Yêu cầu đang được xử lý, vui lòng thử lại.");
                Map<String,Object> replay=one(c,"SELECT CP_ID,SK_NguoiThucHienID,SK_Loai FROM tblsukiencapphat WHERE SK_RequestKey=?",key);
                int result;
                if(replay!=null) {
                    require(number(replay,"SK_NguoiThucHienID")==actor && kind.equals(replay.get("SK_Loai")),"Mã yêu cầu đã được sử dụng."); result=number(replay,"CP_ID");
                } else result=work.run(c);
                c.commit(); return result;
            } catch(Exception e) { c.rollback(); throw e; }
            finally { try { one(c,"SELECT RELEASE_LOCK(?) released","qlts.bg."+key); } finally { c.setAutoCommit(true); } }
        }
    }
    public static void validate(BanGiao f,boolean confirm) {
        require(f!=null && f.dongs!=null && f.dongs.size()<=100,"Tối đa 100 tài sản mỗi phiếu.");
        require(!confirm || !f.dongs.isEmpty(),"Phải chọn ít nhất một tài sản.");
        require(Set.of("CaNhan","PhongBan").contains(f.doiTuong),"Đối tượng trách nhiệm không hợp lệ.");
        require(f.ngayDuKien!=null,"Vui lòng nhập ngày dự kiến.");
        require(f.hanTra==null || !f.hanTra.isBefore(f.ngayDuKien),"Hạn trả trước ngày dự kiến.");
        if(confirm) { realDate(f.ngayThucTe); require(f.hanTra==null || !f.hanTra.isBefore(f.ngayThucTe),"Hạn trả trước ngày thực tế."); }
        text(f.mucDich,2000,false,"Mục đích"); text(f.ghiChu,4000,false,"Ghi chú");
        Set<Integer> ids=new HashSet<>();
        for(Dong d:f.dongs) {
            require(d.taiSanId>0 && ids.add(d.taiSanId),"ID tài sản không hợp lệ hoặc bị trùng.");
            require(Set.of("Tot","Moi","Hong","Mat","ThieuPhuKien","CanBaoTri").contains(d.tinhTrang),"Tình trạng không hợp lệ.");
            text(d.phuKien,2000,false,"Phụ kiện"); text(d.ghiChu,4000,false,"Ghi chú tài sản");
        }
    }
    private static void realDate(LocalDate day) { require(day!=null && !day.isAfter(LocalDate.now()) && day.getYear()>=1900,"Ngày thực tế không hợp lệ hoặc ở tương lai."); }
    private static void text(String s,int max,boolean required,String label) { require(s!=null && s.length()<=max && (!required || !s.isBlank()),label+" không hợp lệ (tối đa "+max+" ký tự)."); }
    private static void require(boolean yes,String message) { if(!yes) throw new IllegalArgumentException(message); }
    private static LocalDateTime utcNow() { return LocalDateTime.now(ZoneOffset.UTC); }
    private static LocalDateTime effective(LocalDate day) { return day.atStartOfDay(ZoneId.of("Asia/Ho_Chi_Minh")).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime(); }
    private static Dong dong(int id) { Dong d=new Dong(); d.taiSanId=id; return d; }
    public static int number(Map<String,Object> row,String key) { Object v=row.get(key); return v instanceof Boolean ? (Boolean.TRUE.equals(v)?1:0) : v instanceof Number ? ((Number)v).intValue():0; }
    public static String str(Map<String,Object> row,String key) { Object v=row.get(key); return v==null?"":v.toString(); }
    private static String snapshot(Map<String,Object> row) { return row==null?null:row.toString(); }
    private static LocalDate date(Map<String,Object> row,String key) { Object v=row.get(key); if(v==null)return null; if(v instanceof LocalDateTime dt)return dt.atOffset(ZoneOffset.UTC).atZoneSameInstant(ZoneId.of("Asia/Ho_Chi_Minh")).toLocalDate(); return LocalDate.parse(v.toString().substring(0,10)); }
    private Connection connection() throws Exception { return new DBContext().getConnection(); }
    private List<Map<String,Object>> query(Connection c,String sql,Object...args) throws SQLException {
        try(PreparedStatement ps=c.prepareStatement(sql)) {
            bind(ps,args); try(ResultSet rs=ps.executeQuery()) {
                List<Map<String,Object>> list=new ArrayList<>(); ResultSetMetaData meta=rs.getMetaData();
                while(rs.next()) { Map<String,Object> row=new LinkedHashMap<>(); for(int i=1;i<=meta.getColumnCount();i++) {
                    Object value=rs.getObject(i);
                    if(value instanceof Boolean b) value=b?1:0;
                    if(value instanceof Timestamp) value=rs.getObject(i,LocalDateTime.class);
                    row.put(meta.getColumnLabel(i),value);
                } list.add(row); } return list;
            }
        }
    }
    private Map<String,Object> one(Connection c,String sql,Object...args) throws SQLException { List<Map<String,Object>> rows=query(c,sql,args); return rows.isEmpty()?null:rows.get(0); }
    private void bind(PreparedStatement ps,Object[] args) throws SQLException { for(int i=0;i<args.length;i++) ps.setObject(i+1,args[i]); }
    private void update(Connection c,String sql,Object...args) throws SQLException { try(PreparedStatement ps=c.prepareStatement(sql)) { bind(ps,args); if(ps.executeUpdate()!=1) throw new SQLException("Bản ghi đã thay đổi, không thể lưu."); } }
    private int insert(Connection c,String sql,Object...args) throws SQLException { try(PreparedStatement ps=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)) { bind(ps,args); if(ps.executeUpdate()!=1)throw new SQLException("Không tạo được bản ghi."); try(ResultSet rs=ps.getGeneratedKeys()) { if(!rs.next())throw new SQLException("Không nhận được ID."); return rs.getInt(1); } } }
}
