package model;

import java.math.BigDecimal;
import java.sql.Date;
import java.util.LinkedHashMap;
import java.util.Map;

public class ThanhLy {
    private int id;
    private String maPhieu;
    private Date ngayThanhLy;
    private String nguoiLap;
    private String lyDo;
    private String phuongThuc;
    private String ghiChu;
    private String trangThai;
    private BigDecimal tongGiaTri;
    private int soTaiSan;
    private final Map<Integer, ChiTiet> chiTiet = new LinkedHashMap<>();

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getMaPhieu() { return maPhieu; }
    public void setMaPhieu(String maPhieu) { this.maPhieu = maPhieu; }
    public Date getNgayThanhLy() { return ngayThanhLy; }
    public void setNgayThanhLy(Date ngayThanhLy) { this.ngayThanhLy = ngayThanhLy; }
    public String getNguoiLap() { return nguoiLap; }
    public void setNguoiLap(String nguoiLap) { this.nguoiLap = nguoiLap; }
    public String getLyDo() { return lyDo; }
    public void setLyDo(String lyDo) { this.lyDo = lyDo; }
    public String getPhuongThuc() { return phuongThuc; }
    public void setPhuongThuc(String phuongThuc) { this.phuongThuc = phuongThuc; }
    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = ghiChu; }
    public String getTrangThai() { return trangThai; }
    public void setTrangThai(String trangThai) { this.trangThai = trangThai; }
    public BigDecimal getTongGiaTri() { return tongGiaTri; }
    public void setTongGiaTri(BigDecimal tongGiaTri) { this.tongGiaTri = tongGiaTri; }
    public int getSoTaiSan() { return soTaiSan; }
    public void setSoTaiSan(int soTaiSan) { this.soTaiSan = soTaiSan; }
    public Map<Integer, ChiTiet> getChiTiet() { return chiTiet; }
    public boolean isChoDuyet() { return "ChoDuyet".equals(trangThai); }

    // Mỗi lần lưu thay toàn bộ dòng chi tiết, nên ID dòng mới nhất nhận diện lần lưu.
    public int getVersion() {
        return chiTiet.values().stream().mapToInt(ChiTiet::getId).max().orElse(0);
    }

    public static class ChiTiet {
        private final int id;
        private final String maTaiSan;
        private final String tenTaiSan;
        private final BigDecimal giaTri;
        private final String tinhTrang;
        private final String ghiChu;

        public ChiTiet(int id, String maTaiSan, String tenTaiSan, BigDecimal giaTri, String tinhTrang, String ghiChu) {
            this.id = id;
            this.maTaiSan = maTaiSan;
            this.tenTaiSan = tenTaiSan;
            this.giaTri = giaTri;
            this.tinhTrang = tinhTrang;
            this.ghiChu = ghiChu;
        }
        public int getId() { return id; }
        public String getMaTaiSan() { return maTaiSan; }
        public String getTenTaiSan() { return tenTaiSan; }
        public BigDecimal getGiaTri() { return giaTri; }
        public String getTinhTrang() { return tinhTrang; }
        public String getGhiChu() { return ghiChu; }
    }
}
