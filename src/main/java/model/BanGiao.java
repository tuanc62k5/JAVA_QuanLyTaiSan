package model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Dữ liệu nhập của phiếu và từng tài sản; không phụ thuộc HTTP hay JDBC. */
public class BanGiao {
    public int id;
    public long version;
    public int nguoiNhanId;
    public int phongBanId;
    public String doiTuong = "CaNhan";
    public LocalDate ngayDuKien;
    public LocalDate hanTra;
    public LocalDate ngayThucTe;
    public String mucDich = "";
    public String ghiChu = "";
    public String requestKey;
    public List<Dong> dongs = new ArrayList<>();

    public int getId() { return id; }
    public long getVersion() { return version; }
    public int getNguoiNhanId() { return nguoiNhanId; }
    public int getPhongBanId() { return phongBanId; }
    public String getDoiTuong() { return doiTuong; }
    public LocalDate getNgayDuKien() { return ngayDuKien; }
    public LocalDate getHanTra() { return hanTra; }
    public LocalDate getNgayThucTe() { return ngayThucTe; }
    public String getMucDich() { return mucDich; }
    public String getGhiChu() { return ghiChu; }
    public String getRequestKey() { return requestKey; }
    public List<Dong> getDongs() { return dongs; }

    public static class Dong {
        public int taiSanId;
        public int nguonId;
        public String tinhTrang = "Tot";
        public String phuKien = "";
        public String ghiChu = "";
        public int getTaiSanId() { return taiSanId; }
        public int getNguonId() { return nguonId; }
        public String getTinhTrang() { return tinhTrang; }
        public String getPhuKien() { return phuKien; }
        public String getGhiChu() { return ghiChu; }
    }
}
