package model;

import java.sql.Timestamp;

public class DanhMuc {
    private int dmtsId;
    private String maDanhMuc;
    private String tenDanhMuc;
    private String moTa;
    private Timestamp ngayTao;
    private boolean trangThai;
    private long version;

    public int getDmtsId() { return dmtsId; }
    public void setDmtsId(int dmtsId) { this.dmtsId = dmtsId; }
    public String getMaDanhMuc() { return maDanhMuc; }
    public void setMaDanhMuc(String maDanhMuc) { this.maDanhMuc = maDanhMuc; }
    public String getTenDanhMuc() { return tenDanhMuc; }
    public void setTenDanhMuc(String tenDanhMuc) { this.tenDanhMuc = tenDanhMuc; }
    public String getMoTa() { return moTa; }
    public void setMoTa(String moTa) { this.moTa = moTa; }
    public Timestamp getNgayTao() { return ngayTao; }
    public void setNgayTao(Timestamp ngayTao) { this.ngayTao = ngayTao; }
    public boolean isTrangThai() { return trangThai; }
    public void setTrangThai(boolean trangThai) { this.trangThai = trangThai; }
    public long getVersion() { return version; }
    public void setVersion(long version) { this.version = version; }
}
