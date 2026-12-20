package model;

import java.sql.Date;
import java.math.BigDecimal;

public class BaoTri {

    private int btId;
    private int tsId;
    private String maPhieu;
    private Date ngayBaoTri;
    private Date ngayHoanThanh;
    private String donViBaoTri;
    private BigDecimal chiPhi = BigDecimal.ZERO;
    private String noiDung;
    private String lyDo;
    private String ghiChu;
    private String trangThai = "ChoXuLy";
    private int nguoiLapId;

    private String maTaiSan;
    private String tenTaiSan;
    private String tenNguoiLap;

    public BaoTri() {}

    public int getBtId() { return btId; }
    public void setBtId(int btId) { this.btId = btId; }

    public int getTsId() { return tsId; }
    public void setTsId(int tsId) { this.tsId = tsId; }

    public String getMaPhieu() { return maPhieu; }
    public void setMaPhieu(String maPhieu) { this.maPhieu = maPhieu; }

    public Date getNgayBaoTri() { return ngayBaoTri; }
    public void setNgayBaoTri(Date ngayBaoTri) { this.ngayBaoTri = ngayBaoTri; }

    public Date getNgayHoanThanh() { return ngayHoanThanh; }
    public void setNgayHoanThanh(Date ngayHoanThanh) { this.ngayHoanThanh = ngayHoanThanh; }

    public String getDonViBaoTri() { return donViBaoTri; }
    public void setDonViBaoTri(String donViBaoTri) { this.donViBaoTri = donViBaoTri; }

    public BigDecimal getChiPhi() { return chiPhi; }
    public void setChiPhi(BigDecimal chiPhi) { this.chiPhi = chiPhi; }

    public String getNoiDung() { return noiDung; }
    public void setNoiDung(String noiDung) { this.noiDung = noiDung; }

    public String getLyDo() { return lyDo; }
    public void setLyDo(String lyDo) { this.lyDo = lyDo; }

    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = ghiChu; }

    public String getTrangThai() { return trangThai; }
    public void setTrangThai(String trangThai) { this.trangThai = trangThai; }

    public int getNguoiLapId() { return nguoiLapId; }
    public void setNguoiLapId(int nguoiLapId) { this.nguoiLapId = nguoiLapId; }

    public String getMaTaiSan() { return maTaiSan; }
    public void setMaTaiSan(String maTaiSan) { this.maTaiSan = maTaiSan; }

    public String getTenTaiSan() { return tenTaiSan; }
    public void setTenTaiSan(String tenTaiSan) { this.tenTaiSan = tenTaiSan; }

    public String getTenNguoiLap() { return tenNguoiLap; }
    public void setTenNguoiLap(String tenNguoiLap) { this.tenNguoiLap = tenNguoiLap; }

    public String getTrangThaiLabel() {
        switch (trangThai) {
            case "ChoXuLy": return "Chờ xử lý";
            case "DangBaoTri": return "Đang bảo trì";
            case "HoanThanh":
            case "DaHoanThanh": return "Hoàn thành";
            case "Huy": return "Đã hủy";
            default: return "Không rõ";
        }
    }

    public String getBadgeClass() {
        switch (trangThai) {
            case "ChoXuLy": return "bg-warning text-dark";
            case "DangBaoTri": return "bg-info text-dark";
            case "HoanThanh":
            case "DaHoanThanh": return "bg-success";
            default: return "bg-secondary";
        }
    }
}