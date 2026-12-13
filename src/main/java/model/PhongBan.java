package model;

import java.sql.Timestamp;

public class PhongBan {
    private int pbId;
    private String maPhongBan;
    private String tenPhongBan;
    private String diaChi;
    private String soDienThoai;
    private String nguoiPhuTrach;
    private Timestamp ngayTao;
    private boolean trangThai;

    public PhongBan() {}

    public PhongBan(int pbId, String tenPhongBan, boolean trangThai) {
        this.pbId = pbId;
        this.tenPhongBan = tenPhongBan;
        this.trangThai = trangThai;
    }

    public int getPbId() { return pbId; }
    public void setPbId(int pbId) { this.pbId = pbId; }

    public String getMaPhongBan() { return maPhongBan; }
    public void setMaPhongBan(String maPhongBan) { this.maPhongBan = maPhongBan; }

    public String getTenPhongBan() { return tenPhongBan; }
    public void setTenPhongBan(String tenPhongBan) { this.tenPhongBan = tenPhongBan; }

    public String getDiaChi() { return diaChi; }
    public void setDiaChi(String diaChi) { this.diaChi = diaChi; }

    public String getSoDienThoai() { return soDienThoai; }
    public void setSoDienThoai(String soDienThoai) { this.soDienThoai = soDienThoai; }

    public String getNguoiPhuTrach() { return nguoiPhuTrach; }
    public void setNguoiPhuTrach(String nguoiPhuTrach) { this.nguoiPhuTrach = nguoiPhuTrach; }

    public Timestamp getNgayTao() { return ngayTao; }
    public void setNgayTao(Timestamp ngayTao) { this.ngayTao = ngayTao; }

    public boolean isTrangThai() { return trangThai; }
    public void setTrangThai(boolean trangThai) { this.trangThai = trangThai; }
}
