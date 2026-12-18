package model;

import java.time.LocalDate;

/** Dữ liệu biểu mẫu kiểm kê, dùng chung cho Servlet và DAO. */
public class KiemKe {
    public int id, phongBanId, nguoiKiemKeId;
    public long version;
    public String tenDot = "", phamVi = "PhongBan", ghiChu = "", requestKey;
    public LocalDate ngayKiemKe = LocalDate.now(), ngayKetThuc;

    public int getId() { return id; }
    public int getPhongBanId() { return phongBanId; }
    public int getNguoiKiemKeId() { return nguoiKiemKeId; }
    public long getVersion() { return version; }
    public String getTenDot() { return tenDot; }
    public String getPhamVi() { return phamVi; }
    public String getGhiChu() { return ghiChu; }
    public String getRequestKey() { return requestKey; }
    public LocalDate getNgayKiemKe() { return ngayKiemKe; }
    public LocalDate getNgayKetThuc() { return ngayKetThuc; }

    public static class GhiNhan {
        public int dotId, dongId, phongBanId, nguoiSuDungId;
        public long version;
        public boolean timThay, huHong, thieuPhuKien, xacNhan;
        public String tinhTrang = "", viTri = "", nguoiSuDung = "", maNhanDien = "";
        public String ten = "", serial = "", ghiChu = "", bangChung = "", requestKey;
    }
}
