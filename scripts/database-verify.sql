-- Open this file in a connected MySQL Workbench SQL Editor and execute it.
USE quanlytaisan1;

SELECT
    (SELECT COUNT(*) FROM information_schema.tables
     WHERE table_schema = 'quanlytaisan1' AND table_type = 'BASE TABLE') AS tables_count,
    (SELECT COUNT(*) FROM information_schema.triggers
     WHERE trigger_schema = 'quanlytaisan1') AS triggers_count,
    (SELECT COUNT(*) FROM tbltaikhoan) AS accounts_count,
    (SELECT COUNT(*) FROM tbltaisan) AS assets_count,
    (SELECT COUNT(*) FROM tblphongban) AS departments_count;

SELECT TS_MaTaiSan, TS_TenTaiSan FROM tbltaisan;
SELECT TK_TenDangNhap, TK_VaiTro, TK_TrangThai FROM tbltaikhoan;
