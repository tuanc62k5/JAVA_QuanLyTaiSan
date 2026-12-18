package dao;

import context.DBContext;
import model.KiemKe;
import model.KiemKe.GhiNhan;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.*;
import java.time.*;
import java.util.*;

/** Kiểm kê lưu kết quả và chứng cứ; không sửa chứng từ bàn giao hoặc tự thanh lý tài sản. */
public class KiemKeDAO {
    private static final Set<String> EDITABLE = Set.of("DangKiemKe", "TraLai");
    public static final Set<String> STATES = Set.of("Nhap", "DangKiemKe", "TraLai", "ChoDuyet", "HoanThanh", "DaHuy");
    public static final Set<String> CONDITIONS = Set.of("Tot", "Moi", "XuongCap", "Hong", "CanBaoTri", "ThieuPhuKien");
    public static final Set<String> DIRECTIONS = Set.of("KhongCanXuLy", "XacMinh", "DoiSoatBanGiao", "BaoTri", "DeXuatThanhLy", "BoSungHoSo", "Khac");
    private static final String HEADER = "SELECT k.*,b.PB_TenPhongBan phongBan,n.TK_HoTen nguoiKiemKe,a.TK_HoTen nguoiDuyet,"
            + "(SELECT COUNT(*) FROM tblchitietkiemke d WHERE d.KK_ID=k.KK_ID) tong,"
            + "(SELECT COUNT(*) FROM tblchitietkiemke d WHERE d.KK_ID=k.KK_ID AND d.CTKK_KetQua<>'ChuaKiem') daKiem,"
            + "(SELECT COUNT(*) FROM tblchitietkiemke d WHERE d.KK_ID=k.KK_ID AND (d.CTKK_KetQua NOT IN ('ChuaKiem','BinhThuong') OR d.CTKK_CanXacMinh=1)) chenhLech"
            + " FROM tblkiemketaisan k LEFT JOIN tblphongban b ON b.PB_ID=k.PB_ID"
            + " JOIN tbltaikhoan n ON n.TK_ID=k.KK_NguoiKiemKeID LEFT JOIN tbltaikhoan a ON a.TK_ID=k.KK_NguoiDuyetID";
    private static final String LINE = "SELECT d.*,COALESCE(d.CTKK_MaTaiSanSnapshot,t.TS_MaTaiSan,d.CTKK_MaPhatHien) maTaiSan,"
            + "COALESCE(d.CTKK_TenTaiSanSnapshot,t.TS_TenTaiSan,d.CTKK_TenThucTe) tenTaiSan,"
            + "b.PB_TenPhongBan phongBanThucTe FROM tblchitietkiemke d LEFT JOIN tbltaisan t ON t.TS_ID=d.TS_ID"
            + " LEFT JOIN tblphongban b ON b.PB_ID=d.CTKK_PBThucTeID";

    public Map<String,Object> search(String keyword, String state, int dept, LocalDate from, LocalDate to, int page) throws Exception {
        check(keyword.length() <= 100, "Từ khóa tối đa 100 ký tự.");
        check(state.isEmpty() || STATES.contains(state), "Trạng thái không hợp lệ.");
        check(from == null || to == null || !from.isAfter(to), "Khoảng ngày không hợp lệ.");
        List<Object> args = new ArrayList<>();
        String where = " WHERE (k.KK_MaPhieu LIKE ? OR k.KK_TenDot LIKE ?)";
        args.add("%" + keyword + "%"); args.add("%" + keyword + "%");
        if (!state.isEmpty()) { where += " AND k.KK_TrangThai=?"; args.add(state); }
        if (dept > 0) { where += " AND k.PB_ID=?"; args.add(dept); }
        if (from != null) { where += " AND k.KK_NgayKiemKe>=?"; args.add(from); }
        if (to != null) { where += " AND k.KK_NgayKiemKe<=?"; args.add(to); }
        try (Connection c = connection()) {
            long total = ((Number) one(c, "SELECT COUNT(*) n FROM tblkiemketaisan k" + where, args.toArray()).get("n")).longValue();
            long pages = Math.max(1, (total + 19) / 20);
            int current = (int) Math.min(Math.max(1, page), pages);
            args.add(20); args.add((current - 1) * 20);
            Map<String,Object> result = new LinkedHashMap<>();
            result.put("rows", query(c, HEADER + where + " ORDER BY k.KK_NgayKiemKe DESC,k.KK_ID DESC LIMIT ? OFFSET ?", args.toArray()));
            result.put("total", total); result.put("page", current); result.put("pages", pages);
            return result;
        }
    }
    public Map<String,Object> statistics() throws Exception {
        try (Connection c = connection()) {
            return one(c, "SELECT COUNT(*) tong,COALESCE(SUM(KK_TrangThai IN ('DangKiemKe','TraLai')),0) dangKiem,"
                    + "COALESCE(SUM(KK_TrangThai='ChoDuyet'),0) choDuyet,COALESCE(SUM(KK_TrangThai='HoanThanh'),0) hoanThanh FROM tblkiemketaisan");
        }
    }
    public Map<String,Object> detail(int id) throws Exception {
        try (Connection c = connection()) { return one(c, HEADER + " WHERE k.KK_ID=?", id); }
    }
    public List<Map<String,Object>> lines(int id) throws Exception {
        try (Connection c = connection()) { return query(c, LINE + " WHERE d.KK_ID=? ORDER BY d.CTKK_ID", id); }
    }
    public Map<String,Object> line(int id, int lineId) throws Exception {
        try (Connection c = connection()) { return one(c, LINE + " WHERE d.KK_ID=? AND d.CTKK_ID=?", id, lineId); }
    }
    public List<Map<String,Object>> events(int id) throws Exception {
        try (Connection c = connection()) {
            return query(c, "SELECT * FROM tblsukienkiemke WHERE KK_ID=? ORDER BY SKK_ThoiDiemUTC DESC,SKK_ID DESC", id);
        }
    }
    public List<Map<String,Object>> people() throws Exception {
        try (Connection c = connection()) { return query(c, "SELECT TK_ID,TK_HoTen,PB_ID,TK_TrangThai FROM tbltaikhoan ORDER BY TK_HoTen,TK_ID"); }
    }
    public List<Map<String,Object>> departments() throws Exception {
        try (Connection c = connection()) { return query(c, "SELECT PB_ID,PB_TenPhongBan,PB_TrangThai FROM tblphongban ORDER BY PB_TenPhongBan"); }
    }
    public KiemKe draft(int id) throws Exception {
        Map<String,Object> h = detail(id); check(h != null, "Đợt kiểm kê không tồn tại.");
        check(!legacy(h) && "Nhap".equals(h.get("KK_TrangThai")), "Chỉ sửa thông tin đợt nháp.");
        KiemKe f = new KiemKe(); f.id = id; f.version = version(h, "KK_PhienBan");
        f.tenDot = str(h, "KK_TenDot"); f.phamVi = str(h, "KK_LoaiPhamVi");
        f.phongBanId = number(h, "PB_ID"); f.nguoiKiemKeId = number(h, "KK_NguoiKiemKeID");
        f.ngayKiemKe = date(h.get("KK_NgayKiemKe")); f.ngayKetThuc = date(h.get("KK_NgayKetThucDuKien"));
        f.ghiChu = str(h, "KK_GhiChu"); return f;
    }
    public int save(KiemKe f, int actor) throws Exception {
        text(f.tenDot, 200, true, "Tên đợt"); text(f.ghiChu, 4000, false, "Ghi chú");
        check(Set.of("PhongBan", "ToanBo", "Kho").contains(f.phamVi), "Phạm vi không hợp lệ.");
        check(f.ngayKiemKe != null && f.ngayKiemKe.getYear() >= 1900, "Ngày kiểm kê không hợp lệ.");
        check(f.ngayKetThuc == null || !f.ngayKetThuc.isBefore(f.ngayKiemKe), "Ngày kết thúc trước ngày kiểm kê.");
        String fingerprint = hash(List.of(f.id, f.version, f.tenDot, f.phamVi, f.phongBanId, f.nguoiKiemKeId,
                f.ngayKiemKe, String.valueOf(f.ngayKetThuc), f.ghiChu).toString());
        return transaction(f.requestKey, actor, f.id, "LuuNhap", fingerprint, (c, user) -> {
            if ("PhongBan".equals(f.phamVi)) activeDepartment(c, f.phongBanId);
            Map<String,Object> inspector = one(c, "SELECT TK_ID FROM tbltaikhoan WHERE TK_ID=? AND TK_TrangThai=1", f.nguoiKiemKeId);
            check(inspector != null, "Người kiểm kê không tồn tại hoặc đã bị khóa.");
            Map<String,Object> before = null; int id = f.id;
            if (id == 0) {
                String code = "KK-" + LocalDate.now().toString().replace("-", "") + "-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
                id = insert(c, "INSERT INTO tblkiemketaisan (KK_MaPhieu,KK_TenDot,PB_ID,KK_LoaiPhamVi,KK_NgayKiemKe,KK_NgayKetThucDuKien,KK_NguoiKiemKeID,KK_NguoiTaoID,KK_GhiChu,KK_NgayTaoUTC,KK_RequestKey,KK_PhienBan) VALUES (?,?,?,?,?,?,?,?,?,?,?,1)",
                        code, f.tenDot, "PhongBan".equals(f.phamVi) ? f.phongBanId : null, f.phamVi, f.ngayKiemKe, f.ngayKetThuc, f.nguoiKiemKeId, actor, f.ghiChu, now(), f.requestKey);
            } else {
                before = lockedHeader(c, id); headerVersion(before, f.version);
                check("Nhap".equals(before.get("KK_TrangThai")), "Chỉ sửa đợt nháp.");
                update(c, "UPDATE tblkiemketaisan SET KK_TenDot=?,PB_ID=?,KK_LoaiPhamVi=?,KK_NgayKiemKe=?,KK_NgayKetThucDuKien=?,KK_NguoiKiemKeID=?,KK_GhiChu=?,KK_PhienBan=KK_PhienBan+1 WHERE KK_ID=?",
                        f.tenDot, "PhongBan".equals(f.phamVi) ? f.phongBanId : null, f.phamVi, f.ngayKiemKe, f.ngayKetThuc, f.nguoiKiemKeId, f.ghiChu, id);
            }
            event(c, id, null, "LuuNhap", actor, user, f.ghiChu, before, header(c, id), f.requestKey, fingerprint);
            return id;
        });
    }

    /** Chốt ảnh dữ liệu tại thời điểm bắt đầu, gồm cả các dòng cũ chưa xác minh. */
    public int start(int id, long version, int actor, String key) throws Exception {
        String fingerprint = hash(id + ":" + version);
        return transaction(key, actor, id, "BatDau", fingerprint, (c, user) -> {
            Map<String,Object> h = lockedHeader(c, id); headerVersion(h, version);
            check("Nhap".equals(h.get("KK_TrangThai")), "Chỉ bắt đầu đợt nháp.");
            check(!date(h.get("KK_NgayKiemKe")).isAfter(LocalDate.now()), "Chưa đến ngày kiểm kê.");
            if ("PhongBan".equals(h.get("KK_LoaiPhamVi"))) activeDepartment(c, number(h, "PB_ID"));
            check(one(c, "SELECT TK_ID FROM tbltaikhoan WHERE TK_ID=? AND TK_TrangThai=1", h.get("KK_NguoiKiemKeID")) != null, "Người kiểm kê đã bị khóa.");
            List<Map<String,Object>> assets = query(c, "SELECT TS_ID FROM tbltaisan WHERE TS_DangQuanLy=1 AND TS_TrangThai<>'DaThanhLy' ORDER BY TS_ID FOR UPDATE");
            int count = 0;
            for (Map<String,Object> a : assets) {
                Map<String,Object> source = source(c, number(a, "TS_ID"));
                @SuppressWarnings("unchecked") List<Map<String,Object>> holdings = (List<Map<String,Object>>) source.get("holdings");
                boolean inScope = switch (str(h, "KK_LoaiPhamVi")) {
                    case "ToanBo" -> true;
                    case "Kho" -> "ChuaCapPhat".equals(source.get("TS_TrangThai"));
                    case "PhongBan" -> holdings.stream().anyMatch(x -> number(x, "PB_ID") == number(h, "PB_ID"));
                    default -> false;
                };
                if (!inScope) continue;
                Map<String,Object> holder = holdings.size() == 1 ? holdings.get(0) : Map.of();
                String warning = sourceWarning(source, holdings);
                insert(c, "INSERT INTO tblchitietkiemke (KK_ID,TS_ID,CTKK_MaTaiSanSnapshot,CTKK_TenTaiSanSnapshot,CTKK_DanhMucSnapshot,CTKK_NguyenGiaDuKien,CTKK_SerialDuKien,CTKK_PBDuKienID,CTKK_PhongBanDuKienSnapshot,CTKK_NguoiNhanDuKienID,CTKK_NguoiNhanDuKienSnapshot,CTKK_ViTriDuKien,CTKK_TinhTrangDuKien,CTKK_TrangThaiDuKien,CTKK_CanhBaoNguon,CTKK_DauVetNguon,CTKK_CanXacMinh) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                        id, source.get("TS_ID"), source.get("TS_MaTaiSan"), source.get("TS_TenTaiSan"), source.get("danhMuc"), source.get("TS_NguyenGia"), source.get("TS_Serial"), holder.get("PB_ID"), holder.get("phongBan"), holder.get("CP_NguoiNhanID"), holder.get("nguoiNhan"), source.get("TS_ViTri"), source.get("TS_TinhTrang"), source.get("TS_TrangThai"), blank(warning), hash(json(source)), !warning.isEmpty());
                count++;
            }
            check(count > 0, "Không có tài sản trong phạm vi đã chọn. Chọn toàn bộ để kiểm tra tài sản chưa rõ phòng ban.");
            update(c, "UPDATE tblkiemketaisan SET KK_TrangThai='DangKiemKe',KK_ThoiDiemChotUTC=?,KK_PhienBan=KK_PhienBan+1 WHERE KK_ID=?", now(), id);
            event(c, id, null, "BatDau", actor, user, "Chốt " + count + " tài sản", h, header(c, id), key, fingerprint);
            return id;
        });
    }

    public int record(GhiNhan f, int actor, boolean discovery) throws Exception {
        check(f.xacNhan, "Hãy xác nhận đã kiểm tra thực tế.");
        text(f.ghiChu, 4000, false, "Ghi chú"); text(f.bangChung, 4000, false, "Bằng chứng");
        text(f.viTri, 255, false, "Vị trí"); text(f.nguoiSuDung, 255, false, "Người sử dụng");
        text(f.maNhanDien, 100, false, "Mã nhận diện"); text(f.ten, 150, discovery, "Tên thực tế"); text(f.serial, 100, false, "Serial");
        check(!discovery || f.timThay, "Tài sản ngoài sổ phải được tìm thấy thực tế.");
        if (f.timThay) check(CONDITIONS.contains(f.tinhTrang), "Chọn tình trạng thực tế.");
        String fingerprint = hash(Arrays.asList(f.dotId, f.dongId, f.version, discovery, f.timThay, f.phongBanId, f.nguoiSuDungId, f.tinhTrang, f.viTri,
                f.nguoiSuDung, f.maNhanDien, f.ten, f.serial, f.huHong, f.thieuPhuKien, f.ghiChu, f.bangChung).toString());
        String action = discovery ? "PhatHien" : "GhiNhan";
        return transaction(f.requestKey, actor, f.dotId, action, fingerprint, (c, user) -> {
            Map<String,Object> h = lockedHeader(c, f.dotId); editable(h);
            Map<String,Object> before = null, d;
            if (discovery) {
                headerVersion(h, f.version);
                int lineId = insert(c, "INSERT INTO tblchitietkiemke (KK_ID,CTKK_LoaiDong,CTKK_MaPhatHien,CTKK_TenThucTe) VALUES (?,'NgoaiSo',?,?)",
                        f.dotId, "PH-" + UUID.randomUUID().toString(), f.ten);
                d = lockedLine(c, f.dotId, lineId);
            } else {
                d = lockedLine(c, f.dotId, f.dongId); lineVersion(d, f.version); before = new LinkedHashMap<>(d);
            }
            boolean extra = "NgoaiSo".equals(d.get("CTKK_LoaiDong"));
            check(!extra || f.timThay, "Tài sản ngoài sổ phải được tìm thấy thực tế.");
            if (extra) text(f.ten, 150, true, "Tên thực tế");
            if (f.timThay && f.phongBanId > 0) check(one(c, "SELECT PB_ID FROM tblphongban WHERE PB_ID=?", f.phongBanId) != null, "Phòng ban thực tế không tồn tại.");
            String actualUser = f.nguoiSuDung;
            if (f.timThay && f.nguoiSuDungId > 0) {
                Map<String,Object> n = one(c, "SELECT TK_HoTen,PB_ID FROM tbltaikhoan WHERE TK_ID=?", f.nguoiSuDungId);
                check(n != null, "Người sử dụng không tồn tại.");
                actualUser = str(n, "TK_HoTen");
            }
            String warning = str(d, "CTKK_CanhBaoNguon");
            if (number(d, "TS_ID") > 0 && !str(d, "CTKK_DauVetNguon").isEmpty()
                    && !str(d, "CTKK_DauVetNguon").equalsIgnoreCase(hash(json(source(c, number(d, "TS_ID")))))) {
                warning = appendWarning(warning, "Hồ sơ tài sản hoặc bàn giao đã thay đổi sau khi chốt.");
            }
            if (f.timThay && !extra) {
                check(!f.maNhanDien.isBlank() || !f.serial.isBlank(), "Ghi mã nhận diện hoặc serial đã kiểm tra thực tế.");
                if (!f.maNhanDien.isBlank() && !same(str(d, "CTKK_MaTaiSanSnapshot"), f.maNhanDien)
                        || !str(d, "CTKK_SerialDuKien").isBlank() && !same(str(d, "CTKK_SerialDuKien"), f.serial))
                    warning = appendWarning(warning, "Mã nhận diện hoặc serial thực tế khác hồ sơ; cần xác minh đúng tài sản.");
            }
            boolean wrongDept = f.timThay && !extra && number(d, "CTKK_PBDuKienID") != f.phongBanId;
            boolean wrongPlace = f.timThay && !extra && !same(str(d, "CTKK_ViTriDuKien"), f.viTri);
            boolean wrongUser = f.timThay && !extra && (number(d, "CTKK_NguoiNhanDuKienID") > 0
                    ? number(d, "CTKK_NguoiNhanDuKienID") != f.nguoiSuDungId : !same(str(d, "CTKK_NguoiNhanDuKienSnapshot"), actualUser));
            boolean damaged = f.timThay && (f.huHong || "Hong".equals(f.tinhTrang));
            boolean accessories = f.timThay && (f.thieuPhuKien || "ThieuPhuKien".equals(f.tinhTrang));
            String result = extra ? "NgoaiSo" : !f.timThay ? "KhongTimThay" : wrongDept ? "SaiPhongBan" : wrongUser ? "SaiNguoiSuDung"
                    : wrongPlace ? "SaiViTri" : damaged ? "HuHong" : accessories ? "ThieuPhuKien"
                    : !same(str(d, "CTKK_TinhTrangDuKien"), f.tinhTrang) ? "CanXuLy" : !warning.isEmpty() ? "CanXacMinh" : "BinhThuong";
            boolean normal = "BinhThuong".equals(result) && warning.isEmpty();
            update(c, "UPDATE tblchitietkiemke SET CTKK_DaTimThay=?,CTKK_TinhTrangThucTe=?,CTKK_ViTriThucTe=?,CTKK_PBThucTeID=?,CTKK_NguoiSuDungThucTeID=?,CTKK_NguoiSuDungThucTe=?,CTKK_MaNhanDienThucTe=?,CTKK_TenThucTe=?,CTKK_SerialThucTe=?,CTKK_CoSaiPhongBan=?,CTKK_CoSaiViTri=?,CTKK_CoSaiNguoiSuDung=?,CTKK_CoHuHong=?,CTKK_ThieuPhuKien=?,CTKK_KetQua=?,CTKK_GhiChu=?,CTKK_BangChung=?,CTKK_CanhBaoNguon=?,CTKK_CanXacMinh=?,CTKK_XacNhanCanCu=1,CTKK_NguoiGhiNhanID=?,CTKK_ThoiDiemGhiNhanUTC=?,CTKK_TrangThaiDoiSoat=?,CTKK_NguoiDoiSoatID=?,CTKK_ThoiDiemDoiSoatUTC=?,CTKK_LyDoChenhLech=NULL,CTKK_HuongXuLy=?,CTKK_DeXuatXuLy=NULL,CTKK_TrangThaiXuLy=?,CTKK_KetQuaXuLy=NULL,CTKK_ThamChieuXuLy=NULL,CTKK_NguoiXuLyID=NULL,CTKK_ThoiDiemXuLyUTC=NULL,CTKK_PhienBan=CTKK_PhienBan+1 WHERE CTKK_ID=?",
                    f.timThay, f.timThay ? f.tinhTrang : null, f.timThay ? blank(f.viTri) : null, f.timThay && f.phongBanId > 0 ? f.phongBanId : null,
                    f.timThay && f.nguoiSuDungId > 0 ? f.nguoiSuDungId : null, f.timThay ? blank(actualUser) : null,
                    f.timThay ? blank(f.maNhanDien) : null, f.timThay ? blank(f.ten) : null, f.timThay ? blank(f.serial) : null,
                    wrongDept, wrongPlace, wrongUser, damaged, accessories, result, f.ghiChu, blank(f.bangChung), blank(warning), !warning.isEmpty(), actor, now(),
                    normal ? "DaDoiSoat" : "ChuaDoiSoat", normal ? actor : null, normal ? now() : null, normal ? "KhongCanXuLy" : null,
                    normal ? "KhongCanXuLy" : "ChuaXuLy", d.get("CTKK_ID"));
            bump(c, f.dotId);
            event(c, f.dotId, number(d, "CTKK_ID"), action, actor, user, f.ghiChu, before, auditedLine(c, f.dotId, number(d, "CTKK_ID")), f.requestKey, fingerprint);
            return f.dotId;
        });
    }

    public int reconcile(int id, int lineId, long version, int actor, String key, String reason, String direction, String proposal, String evidence, boolean confirmed) throws Exception {
        text(reason, 4000, true, "Lý do chênh lệch"); text(proposal, 4000, true, "Đề xuất xử lý"); text(evidence, 4000, true, "Căn cứ đối soát");
        check(confirmed && DIRECTIONS.contains(direction), "Xác nhận căn cứ và chọn hướng xử lý hợp lệ.");
        String fingerprint = hash(Arrays.asList(id, lineId, version, reason, direction, proposal, evidence).toString());
        return transaction(key, actor, id, "DoiSoat", fingerprint, (c, user) -> {
            editable(lockedHeader(c, id)); Map<String,Object> d = lockedLine(c, id, lineId); lineVersion(d, version);
            check(!"ChuaKiem".equals(d.get("CTKK_KetQua")), "Phải ghi nhận thực tế trước khi đối soát.");
            update(c, "UPDATE tblchitietkiemke SET CTKK_LyDoChenhLech=?,CTKK_HuongXuLy=?,CTKK_DeXuatXuLy=?,CTKK_BangChung=?,CTKK_TrangThaiDoiSoat='DaDoiSoat',CTKK_NguoiDoiSoatID=?,CTKK_ThoiDiemDoiSoatUTC=?,CTKK_CanXacMinh=0,CTKK_XacNhanCanCu=1,CTKK_TrangThaiXuLy=?,CTKK_PhienBan=CTKK_PhienBan+1 WHERE CTKK_ID=?",
                    reason, direction, proposal, evidence, actor, now(), "KhongCanXuLy".equals(direction) ? "KhongCanXuLy" : "ChuaXuLy", lineId);
            bump(c, id); event(c, id, lineId, "DoiSoat", actor, user, reason, d, auditedLine(c, id, lineId), key, fingerprint); return id;
        });
    }

    public int transition(int id, long version, int actor, String key, String action, String reason) throws Exception {
        check(Set.of("GuiDuyet", "Duyet", "TraLai", "Huy").contains(action), "Thao tác không hợp lệ.");
        text(reason, 4000, !"GuiDuyet".equals(action), "Kết luận hoặc lý do");
        String fingerprint = hash(Arrays.asList(id, version, action, reason).toString());
        return transaction(key, actor, id, action, fingerprint, (c, user) -> {
            Map<String,Object> h = lockedHeader(c, id); headerVersion(h, version); String state = str(h, "KK_TrangThai");
            switch (action) {
                case "GuiDuyet":
                    editable(h); ready(c, id);
                    update(c, "UPDATE tblkiemketaisan SET KK_TrangThai='ChoDuyet',KK_NgayGuiDuyetUTC=?,KK_PhienBan=KK_PhienBan+1 WHERE KK_ID=?", now(), id); break;
                case "Duyet":
                    check("ChoDuyet".equals(state), "Chỉ duyệt đợt đang chờ duyệt."); ready(c, id);
                    update(c, "UPDATE tblkiemketaisan SET KK_TrangThai='HoanThanh',KK_NguoiDuyetID=?,KK_NgayDuyetUTC=?,KK_KetLuan=?,KK_PhienBan=KK_PhienBan+1 WHERE KK_ID=?", actor, now(), reason, id); break;
                case "TraLai":
                    check("ChoDuyet".equals(state), "Chỉ trả lại đợt đang chờ duyệt.");
                    update(c, "UPDATE tblkiemketaisan SET KK_TrangThai='TraLai',KK_LyDoTraLai=?,KK_PhienBan=KK_PhienBan+1 WHERE KK_ID=?", reason, id); break;
                case "Huy":
                    check(!Set.of("HoanThanh", "DaHuy").contains(state), "Không thể hủy đợt đã hoàn thành hoặc đã hủy.");
                    update(c, "UPDATE tblkiemketaisan SET KK_TrangThai='DaHuy',KK_LyDoHuy=?,KK_NgayHuyUTC=?,KK_PhienBan=KK_PhienBan+1 WHERE KK_ID=?", reason, now(), id); break;
                default: throw new IllegalArgumentException("Thao tác không hợp lệ.");
            }
            event(c, id, null, action, actor, user, reason, h, header(c, id), key, fingerprint); return id;
        });
    }

    public int handle(int id, int lineId, long version, int actor, String key, String state, String result, String reference) throws Exception {
        check(Set.of("DangXuLy", "DaXuLy").contains(state), "Trạng thái xử lý không hợp lệ.");
        text(result, 4000, true, "Kết quả xử lý"); text(reference, 100, "DaXuLy".equals(state), "Chứng từ hoặc căn cứ xử lý");
        String fingerprint = hash(Arrays.asList(id, lineId, version, state, result, reference).toString());
        return transaction(key, actor, id, "XuLy", fingerprint, (c, user) -> {
            Map<String,Object> h = lockedHeader(c, id); check("HoanThanh".equals(h.get("KK_TrangThai")), "Chỉ theo dõi xử lý sau khi duyệt.");
            Map<String,Object> d = lockedLine(c, id, lineId); lineVersion(d, version);
            check("DaDoiSoat".equals(d.get("CTKK_TrangThaiDoiSoat")) && !"KhongCanXuLy".equals(d.get("CTKK_HuongXuLy")), "Dòng này không có đề xuất cần xử lý.");
            check(!"DaXuLy".equals(d.get("CTKK_TrangThaiXuLy")), "Dòng đã hoàn tất xử lý.");
            update(c, "UPDATE tblchitietkiemke SET CTKK_TrangThaiXuLy=?,CTKK_KetQuaXuLy=?,CTKK_ThamChieuXuLy=?,CTKK_NguoiXuLyID=?,CTKK_ThoiDiemXuLyUTC=?,CTKK_PhienBan=CTKK_PhienBan+1 WHERE CTKK_ID=?", state, result, reference, actor, now(), lineId);
            bump(c, id); event(c, id, lineId, "XuLy", actor, user, result, d, lockedLine(c, id, lineId), key, fingerprint); return id;
        });
    }

    private void ready(Connection c, int id) throws Exception {
        query(c, "SELECT t.TS_ID FROM tbltaisan t JOIN tblchitietkiemke d ON d.TS_ID=t.TS_ID WHERE d.KK_ID=? ORDER BY t.TS_ID FOR UPDATE", id);
        List<Map<String,Object>> rows = query(c, "SELECT * FROM tblchitietkiemke WHERE KK_ID=? ORDER BY CTKK_ID", id);
        check(!rows.isEmpty(), "Đợt kiểm kê chưa có tài sản.");
        for (Map<String,Object> d : rows) {
            check(!"ChuaKiem".equals(d.get("CTKK_KetQua")) && number(d, "CTKK_XacNhanCanCu") == 1, "Còn tài sản chưa được kiểm tra và xác nhận thực tế.");
            check("DaDoiSoat".equals(d.get("CTKK_TrangThaiDoiSoat")) && number(d, "CTKK_CanXacMinh") == 0, "Còn chênh lệch chưa đối soát hoặc chưa đủ căn cứ.");
            if (!"BinhThuong".equals(d.get("CTKK_KetQua"))) {
                check(!str(d, "CTKK_HuongXuLy").isBlank() && !str(d, "CTKK_LyDoChenhLech").isBlank() && !str(d, "CTKK_DeXuatXuLy").isBlank(), "Còn chênh lệch thiếu lý do hoặc hướng xử lý.");
            }
            if (number(d, "TS_ID") > 0) {
                Map<String,Object> last = one(c, "SELECT JSON_UNQUOTE(JSON_EXTRACT(SKK_Sau,'$.data._sourceHash')) sourceHash FROM tblsukienkiemke WHERE CTKK_ID=? AND SKK_HanhDong IN ('GhiNhan','DoiSoat') ORDER BY SKK_ID DESC LIMIT 1", d.get("CTKK_ID"));
                if (last != null && !str(last, "sourceHash").isBlank())
                    check(str(last, "sourceHash").equals(hash(json(source(c, number(d, "TS_ID"))))), "Hồ sơ nguồn đã thay đổi sau khi ghi nhận. Trả lại đợt và kiểm tra hoặc đối soát lại tài sản.");
            }
        }
    }
    private Map<String,Object> auditedLine(Connection c, int id, int lineId) throws Exception {
        Map<String,Object> d = lockedLine(c, id, lineId);
        if (number(d, "TS_ID") > 0) d.put("_sourceHash", hash(json(source(c, number(d, "TS_ID")))));
        return d;
    }
    private Map<String,Object> source(Connection c, int assetId) throws Exception {
        Map<String,Object> a = one(c, "SELECT t.TS_ID,t.TS_MaTaiSan,t.TS_TenTaiSan,t.TS_NguyenGia,t.TS_Serial,t.TS_ViTri,t.TS_TinhTrang,t.TS_TrangThai,t.TS_DangQuanLy,m.DMTS_TenDanhMuc danhMuc FROM tbltaisan t JOIN tbldanhmuctaisan m ON m.DMTS_ID=t.DMTS_ID WHERE t.TS_ID=?", assetId);
        check(a != null, "Tài sản gốc không còn tồn tại.");
        List<Map<String,Object>> holdings = query(c, "SELECT d.CTCP_ID,d.CTCP_TrangThai,d.CTCP_BatDauUTC,d.CTCP_DoiSoatUTC,p.CP_ID,p.PB_ID,p.CP_NguoiNhanID,p.CP_XacNhanUTC,b.PB_TenPhongBan phongBan,COALESCE(n.TK_HoTen,p.CP_NguoiNhan) nguoiNhan"
                + " FROM tblchitietcapphat d JOIN tblcapphattaisan p ON p.CP_ID=d.CP_ID JOIN tblphongban b ON b.PB_ID=p.PB_ID LEFT JOIN tbltaikhoan n ON n.TK_ID=p.CP_NguoiNhanID"
                + " WHERE d.TS_ID=? AND (d.CTCP_TrangThai='DangHieuLuc' OR (d.CTCP_TrangThai IS NULL AND p.CP_TrangThai NOT IN ('Nhap','DaHuy')) OR d.CTCP_TrangThai IN ('CanDoiSoat','MauThuan')) ORDER BY d.CTCP_ID", assetId);
        a.put("holdings", holdings); return a;
    }
    private String sourceWarning(Map<String,Object> a, List<Map<String,Object>> holdings) {
        if (holdings.size() > 1) return "Có nhiều hồ sơ trách nhiệm, cần xác minh người giữ và phòng ban.";
        if (holdings.isEmpty()) return "DaCapPhat".equals(a.get("TS_TrangThai")) ? "Tài sản đã cấp phát nhưng chưa có hồ sơ trách nhiệm xác minh." : "";
        Map<String,Object> h = holdings.get(0);
        if (!"DaCapPhat".equals(a.get("TS_TrangThai")) || !"DangHieuLuc".equals(h.get("CTCP_TrangThai"))
                || h.get("CTCP_BatDauUTC") == null || h.get("CP_NguoiNhanID") == null
                || (h.get("CP_XacNhanUTC") == null && h.get("CTCP_DoiSoatUTC") == null))
            return "Hồ sơ cấp phát cũ hoặc chưa nhất quán; thông tin dự kiến cần đối soát bằng chứng từ.";
        return "";
    }
    private void activeDepartment(Connection c, int id) throws Exception {
        check(one(c, "SELECT PB_ID FROM tblphongban WHERE PB_ID=? AND PB_TrangThai=1", id) != null, "Phòng ban không tồn tại hoặc đã ngừng hoạt động.");
    }
    private Map<String,Object> header(Connection c, int id) throws SQLException { return one(c, "SELECT * FROM tblkiemketaisan WHERE KK_ID=?", id); }
    private Map<String,Object> lockedHeader(Connection c, int id) throws SQLException {
        Map<String,Object> h = one(c, "SELECT * FROM tblkiemketaisan WHERE KK_ID=? FOR UPDATE", id);
        check(h != null, "Đợt kiểm kê không tồn tại."); check(!legacy(h), "Hồ sơ lịch sử chỉ được xem. Hãy lập đợt mới để kiểm kê lại."); return h;
    }
    private Map<String,Object> lockedLine(Connection c, int id, int line) throws SQLException {
        Map<String,Object> d = one(c, "SELECT * FROM tblchitietkiemke WHERE KK_ID=? AND CTKK_ID=? FOR UPDATE", id, line);
        check(d != null, "Dòng tài sản không thuộc đợt kiểm kê."); return d;
    }
    private void editable(Map<String,Object> h) { check(EDITABLE.contains(str(h, "KK_TrangThai")), "Chỉ ghi nhận hoặc đối soát khi đang kiểm kê hoặc được trả lại."); }
    private void headerVersion(Map<String,Object> h, long v) { check(version(h, "KK_PhienBan") == v, "Đợt kiểm kê đã thay đổi. Tải lại trang trước khi lưu."); }
    private void lineVersion(Map<String,Object> d, long v) { check(version(d, "CTKK_PhienBan") == v, "Kết quả đã được cập nhật ở phiên khác. Tải lại trang trước khi lưu."); }
    private void bump(Connection c, int id) throws SQLException { update(c, "UPDATE tblkiemketaisan SET KK_PhienBan=KK_PhienBan+1 WHERE KK_ID=?", id); }
    private void event(Connection c, int id, Integer line, String action, int actor, Map<String,Object> user, String reason, Object before, Object after, String key, String fingerprint) throws SQLException {
        insert(c, "INSERT INTO tblsukienkiemke (KK_ID,CTKK_ID,SKK_HanhDong,SKK_NguoiThucHienID,SKK_NguoiThucHienSnapshot,SKK_ThoiDiemUTC,SKK_LyDo,SKK_Truoc,SKK_Sau,SKK_RequestKey) VALUES (?,?,?,?,?,?,?,?,?,?)",
                id, line, action, actor, user.get("TK_HoTen"), now(), reason, json(before), json(Map.of("requestHash", fingerprint, "data", after)), key);
    }
    @FunctionalInterface private interface Work { int run(Connection c, Map<String,Object> actor) throws Exception; }
    private int transaction(String key, int actor, int target, String action, String fingerprint, Work work) throws Exception {
        try { check(UUID.fromString(key).toString().equals(key), "Mã yêu cầu không hợp lệ."); }
        catch (NullPointerException | IllegalArgumentException e) { throw new IllegalArgumentException("Mã yêu cầu không hợp lệ."); }
        try (Connection c = connection()) {
            c.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED); c.setAutoCommit(false);
            try {
                check(number(one(c, "SELECT GET_LOCK(?,10) acquired", "qlts.kk." + key), "acquired") == 1, "Yêu cầu đang được xử lý. Vui lòng thử lại.");
                Map<String,Object> user = one(c, "SELECT TK_ID,TK_HoTen FROM tbltaikhoan WHERE TK_ID=? AND TK_VaiTro='Admin' AND TK_TrangThai=1 FOR UPDATE", actor);
                check(user != null, "Không có quyền quản lý kiểm kê.");
                Map<String,Object> replay = one(c, "SELECT KK_ID,SKK_HanhDong,SKK_NguoiThucHienID,JSON_UNQUOTE(JSON_EXTRACT(SKK_Sau,'$.requestHash')) fingerprint FROM tblsukienkiemke WHERE SKK_RequestKey=?", key);
                int result;
                if (replay != null) {
                    check(number(replay, "SKK_NguoiThucHienID") == actor && action.equals(replay.get("SKK_HanhDong"))
                            && (target == 0 || number(replay, "KK_ID") == target) && fingerprint.equals(replay.get("fingerprint")), "Mã yêu cầu đã được sử dụng cho nội dung khác.");
                    result = number(replay, "KK_ID");
                } else result = work.run(c, user);
                c.commit(); return result;
            } catch (Exception e) { c.rollback(); throw e; }
            finally { try { one(c, "SELECT RELEASE_LOCK(?) released", "qlts.kk." + key); } finally { c.setAutoCommit(true); } }
        }
    }
    public static boolean legacy(Map<String,Object> h) { return number(h, "KK_LaDuLieuCu") == 1; }
    public static int number(Map<String,Object> r, String k) { Object v = r.get(k); return v instanceof Boolean b ? (b ? 1 : 0) : v instanceof Number n ? n.intValue() : 0; }
    public static long version(Map<String,Object> r, String k) { Object v = r.get(k); return v instanceof Number n ? n.longValue() : 0; }
    public static String str(Map<String,Object> r, String k) { Object v = r.get(k); return v == null ? "" : v.toString(); }
    private static LocalDate date(Object v) { return v == null ? null : LocalDate.parse(v.toString().substring(0, 10)); }
    private static LocalDateTime now() { return LocalDateTime.now(ZoneOffset.UTC); }
    private static boolean same(String a, String b) { return a.strip().equalsIgnoreCase(b.strip()); }
    private static String blank(String s) { return s == null || s.isBlank() ? null : s; }
    private static String appendWarning(String a, String b) { return a.contains(b) ? a : a.isEmpty() ? b : a + " " + b; }
    private static void text(String s, int max, boolean required, String label) { check(s != null && s.length() <= max && (!required || !s.isBlank()), label + " không hợp lệ (tối đa " + max + " ký tự)."); }
    private static void check(boolean ok, String message) { if (!ok) throw new IllegalArgumentException(message); }
    private static String hash(String s) throws Exception { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8))); }
    private static String json(Object v) {
        if (v == null) return "null";
        if (v instanceof Number || v instanceof Boolean) return v.toString();
        if (v instanceof Map<?,?> map) { List<String> parts = new ArrayList<>(); map.forEach((k,value) -> parts.add(json(k.toString()) + ":" + json(value))); return "{" + String.join(",", parts) + "}"; }
        if (v instanceof Collection<?> list) return "[" + String.join(",", list.stream().map(KiemKeDAO::json).toList()) + "]";
        StringBuilder s = new StringBuilder("\"");
        for (char ch : v.toString().toCharArray()) { switch (ch) { case '"': s.append("\\\""); break; case '\\': s.append("\\\\"); break; case '\n': s.append("\\n"); break; case '\r': s.append("\\r"); break; case '\t': s.append("\\t"); break; default: if (ch < 32) s.append(String.format("\\u%04x", (int) ch)); else s.append(ch); } }
        return s.append('"').toString();
    }
    private Connection connection() throws Exception { return new DBContext().getConnection(); }
    private List<Map<String,Object>> query(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(sql)) {
            bind(p, args); try (ResultSet r = p.executeQuery()) {
                List<Map<String,Object>> rows = new ArrayList<>();
                while (r.next()) { Map<String,Object> row = new LinkedHashMap<>(); for (int i = 1; i <= r.getMetaData().getColumnCount(); i++) { Object v = r.getObject(i); if (v instanceof Boolean b) v = b ? 1 : 0; if (v instanceof Timestamp) v = r.getObject(i, LocalDateTime.class); row.put(r.getMetaData().getColumnLabel(i), v); } rows.add(row); }
                return rows;
            }
        }
    }
    private Map<String,Object> one(Connection c, String sql, Object... args) throws SQLException { List<Map<String,Object>> rows = query(c, sql, args); return rows.isEmpty() ? null : rows.get(0); }
    private void bind(PreparedStatement p, Object[] args) throws SQLException { for (int i = 0; i < args.length; i++) p.setObject(i + 1, args[i]); }
    private void update(Connection c, String sql, Object... args) throws SQLException { try (PreparedStatement p = c.prepareStatement(sql)) { bind(p, args); if (p.executeUpdate() != 1) throw new SQLException("Không thể cập nhật bản ghi."); } }
    private int insert(Connection c, String sql, Object... args) throws SQLException {
        try (PreparedStatement p = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) { bind(p, args); p.executeUpdate(); try (ResultSet r = p.getGeneratedKeys()) { if (!r.next()) throw new SQLException("Không tạo được bản ghi."); return r.getInt(1); } }
    }
}
