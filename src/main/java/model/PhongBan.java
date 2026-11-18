package model;

public class PhongBan {
    private int pbId;
    private String tenPhongBan;
    private boolean trangThai;

    public PhongBan() {}

    public PhongBan(int pbId, String tenPhongBan, boolean trangThai) {
        this.pbId = pbId;
        this.tenPhongBan = tenPhongBan;
        this.trangThai = trangThai;
    }

    public int getPbId() { return pbId; }
    public void setPbId(int pbId) { this.pbId = pbId; }

    public String getTenPhongBan() { return tenPhongBan; }
    public void setTenPhongBan(String tenPhongBan) { this.tenPhongBan = tenPhongBan; }

    public boolean isTrangThai() { return trangThai; }
    public void setTrangThai(boolean trangThai) { this.trangThai = trangThai; }
}