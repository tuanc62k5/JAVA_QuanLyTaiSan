package model;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;

public class TaiSan {

    private int id;
    private String maTaiSan;
    private String tenTaiSan;
    private int danhMucId;
    private String moTa;
    private Date ngayMua;
    private BigDecimal nguyenGia;
    private Date hanBaoHanh;
    private String tinhTrang;
    private String trangThai;
    private String ghiChu;
    private Timestamp ngayTao;
    private String serial;
    private String viTri;
    private boolean dangQuanLy;

    private String tenDanhMuc;
    private String lyDoKhongTheThanhLy;

    public String getTenDanhMuc() { return tenDanhMuc; }
    public void setTenDanhMuc(String tenDanhMuc) { this.tenDanhMuc = tenDanhMuc; }
    public String getLyDoKhongTheThanhLy() { return lyDoKhongTheThanhLy; }
    public void setLyDoKhongTheThanhLy(String lyDo) { lyDoKhongTheThanhLy = lyDo; }
    public boolean isDaThanhLy() { return "DaThanhLy".equals(trangThai); }

    // Bảng tài sản không có cột Version. Kiểm tra dữ liệu gốc trước khi ghi từ form cũ.
    public int getVersion() {
        return java.util.Objects.hash(id, maTaiSan, tenTaiSan, danhMucId, moTa, ngayMua, nguyenGia,
                hanBaoHanh, tinhTrang, trangThai, ghiChu, serial, viTri, dangQuanLy);
    }

    public TaiSan() {
    }

    public TaiSan(int id, String maTaiSan, String tenTaiSan,
            int danhMucId, String moTa, Date ngayMua,
            BigDecimal nguyenGia, Date hanBaoHanh,
            String tinhTrang, String trangThai, String ghiChu,
            Timestamp ngayTao, String serial, String viTri,
            boolean dangQuanLy) {

        this.id = id;
        this.maTaiSan = maTaiSan;
        this.tenTaiSan = tenTaiSan;
        this.danhMucId = danhMucId;
        this.moTa = moTa;
        this.ngayMua = ngayMua;
        this.nguyenGia = nguyenGia;
        this.hanBaoHanh = hanBaoHanh;
        this.tinhTrang = tinhTrang;
        this.trangThai = trangThai;
        this.ghiChu = ghiChu;
        this.ngayTao = ngayTao;
        this.serial = serial;
        this.viTri = viTri;
        this.dangQuanLy = dangQuanLy;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getMaTaiSan() {
        return maTaiSan;
    }

    public void setMaTaiSan(String maTaiSan) {
        this.maTaiSan = maTaiSan;
    }

    public String getTenTaiSan() {
        return tenTaiSan;
    }

    public void setTenTaiSan(String tenTaiSan) {
        this.tenTaiSan = tenTaiSan;
    }

    public int getDanhMucId() {
        return danhMucId;
    }

    public void setDanhMucId(int danhMucId) {
        this.danhMucId = danhMucId;
    }

    public String getMoTa() {
        return moTa;
    }

    public void setMoTa(String moTa) {
        this.moTa = moTa;
    }

    public Date getNgayMua() {
        return ngayMua;
    }

    public void setNgayMua(Date ngayMua) {
        this.ngayMua = ngayMua;
    }

    public BigDecimal getNguyenGia() {
        return nguyenGia;
    }

    public void setNguyenGia(BigDecimal nguyenGia) {
        this.nguyenGia = nguyenGia;
    }

    public Date getHanBaoHanh() {
        return hanBaoHanh;
    }

    public void setHanBaoHanh(Date hanBaoHanh) {
        this.hanBaoHanh = hanBaoHanh;
    }

    public String getTinhTrang() {
        return tinhTrang;
    }

    public void setTinhTrang(String tinhTrang) {
        this.tinhTrang = tinhTrang;
    }

    public String getTrangThai() {
        return trangThai;
    }

    public void setTrangThai(String trangThai) {
        this.trangThai = trangThai;
    }

    public String getGhiChu() {
        return ghiChu;
    }

    public void setGhiChu(String ghiChu) {
        this.ghiChu = ghiChu;
    }

    public Timestamp getNgayTao() {
        return ngayTao;
    }

    public void setNgayTao(Timestamp ngayTao) {
        this.ngayTao = ngayTao;
    }

    public String getSerial() {
        return serial;
    }

    public void setSerial(String serial) {
        this.serial = serial;
    }

    public String getViTri() {
        return viTri;
    }

    public void setViTri(String viTri) {
        this.viTri = viTri;
    }

    public boolean isDangQuanLy() {
        return dangQuanLy;
    }

    public void setDangQuanLy(boolean dangQuanLy) {
        this.dangQuanLy = dangQuanLy;
    }
}
