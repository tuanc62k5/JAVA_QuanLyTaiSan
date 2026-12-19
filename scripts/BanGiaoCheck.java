// Compile with existing application JDBC libraries. Only runs on an isolated qlts_bangiao_* database.
import context.DBContext;
import dao.BanGiaoDAO;
import model.BanGiao;
import model.BanGiao.Dong;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import java.net.http.*;
import java.net.*;

public class BanGiaoCheck {
    static final BanGiaoDAO dao=new BanGiaoDAO();
    static int checks,dept,recipient,admin2;
    static void check(boolean ok,String label) {if(!ok)throw new AssertionError(label);checks++;System.out.println("PASS "+label);}
    interface Action {void run() throws Exception;}
    static void rejects(Action action,String label) throws Exception {try{action.run();}catch(IllegalArgumentException|SQLException e){check(true,label);return;}throw new AssertionError("Accepted: "+label);}
    static Connection c() throws Exception {return new DBContext().getConnection();}
    static int sql(String sql,Object...args) throws Exception {try(Connection c=c();PreparedStatement p=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);int count=p.executeUpdate();try(ResultSet r=p.getGeneratedKeys()){return r.next()?r.getInt(1):count;}}}
    static long count(String sql,Object...args) throws Exception {try(Connection c=c();PreparedStatement p=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);try(ResultSet r=p.executeQuery()){r.next();return r.getLong(1);}}}
    static BanGiao f(int...assets) {BanGiao f=new BanGiao();f.requestKey=UUID.randomUUID().toString();f.phongBanId=dept;f.nguoiNhanId=recipient;f.ngayDuKien=LocalDate.now();f.ngayThucTe=LocalDate.now();f.mucDich="Test bàn giao <script>alert(1)</script>";for(int a:assets){Dong d=new Dong();d.taiSanId=a;d.phuKien="Dây nguồn, bàn phím";f.dongs.add(d);}return f;}
    static int asset(String suffix) throws Exception {return sql("INSERT INTO tbltaisan(TS_MaTaiSan,TS_TenTaiSan,DMTS_ID,TS_Serial) VALUES(?,?,1,?)","BGTEST"+suffix,"Tài sản kiểm thử "+suffix,"SERIAL-"+suffix);}
    static int source(int receipt,int asset) throws Exception {return (int)count("SELECT CTCP_ID FROM tblchitietcapphat WHERE CP_ID=? AND TS_ID=?",receipt,asset);}
    static BanGiao change(int receipt,int...assets) throws Exception {BanGiao f=f(assets);for(Dong d:f.dongs)d.nguonId=source(receipt,d.taiSanId);return f;}
    static void invariant() throws Exception {check(count("SELECT COUNT(*) FROM (SELECT TS_ID FROM tblchitietcapphat WHERE CTCP_TrangThai='DangHieuLuc' GROUP BY TS_ID HAVING COUNT(*)>1) x")==0,"one current responsibility per asset");}
    public static void main(String[] args) throws Exception {
        try(Connection c=c()){check(c.getCatalog().startsWith("qlts_bangiao_"),"isolated database guard");}
        dept=sql("INSERT INTO tblphongban(PB_MaPhongBan,PB_TenPhongBan,PB_TrangThai) VALUES('BGTEST','Phòng kiểm thử',1)");
        recipient=sql("INSERT INTO tbltaikhoan(TK_TenDangNhap,TK_MatKhau,TK_HoTen,TK_VaiTro,PB_ID) VALUES('bg_receiver','test','Người nhận kiểm thử','NhanVien',?)",dept);
        admin2=sql("INSERT INTO tbltaikhoan(TK_TenDangNhap,TK_MatKhau,TK_HoTen,TK_VaiTro) VALUES('bg_admin','test','Quản trị kiểm thử','Admin')");
        int a=asset("A"),b=asset("B"),bad=asset("BAD");
        BanGiao multi=f(a,b);int draft=dao.save(multi,1,false);
        check(count("SELECT COUNT(*) FROM tblchitietcapphat WHERE CP_ID=? AND CTCP_TrangThai='ChoGiao'",draft)==2,"multi-asset draft");
        check(count("SELECT COUNT(*) FROM tblchitietcapphat WHERE TS_ID IN (?,?) AND CTCP_TrangThai='DangHieuLuc'",a,b)==0,"draft does not reserve assets");
        check(dao.save(multi,1,false)==draft,"draft double submit idempotent");
        BanGiao edit=dao.draft(draft);edit.ngayThucTe=LocalDate.now();int issued=dao.save(edit,1,true);
        check(issued==draft,"confirm existing draft");check(dao.save(edit,1,true)==issued,"confirmation double submit idempotent");
        rejects(()->dao.save(f(a),1,true),"cannot allocate occupied asset");
        rejects(()->dao.save(f(a),recipient,true),"DAO denies employee actor");
        BanGiao empty=f();rejects(()->dao.save(empty,1,true),"empty confirmation rejected");
        BanGiao duplicate=f(bad,bad);rejects(()->dao.save(duplicate,1,true),"duplicate selection rejected");
        BanGiao over=f();for(int i=0;i<101;i++){Dong d=new Dong();d.taiSanId=i+1000;over.dongs.add(d);}rejects(()->dao.save(over,1,true),"101 rows rejected");
        rejects(()->dao.save(f(999999),1,true),"unknown asset rejected");
        BanGiao date=f(bad);date.hanTra=LocalDate.now().minusDays(1);rejects(()->dao.save(date,1,true),"invalid due date");
        date.hanTra=null;date.ngayThucTe=LocalDate.now().plusDays(1);rejects(()->dao.save(date,1,true),"future actual delivery");
        BanGiao future=f(bad);future.ngayDuKien=LocalDate.now().plusDays(5);dao.save(future,1,false);check(count("SELECT COUNT(*) FROM tblchitietcapphat WHERE TS_ID=? AND CTCP_TrangThai='DangHieuLuc'",bad)==0,"future draft not current");
        sql("UPDATE tbltaikhoan SET TK_TrangThai=0 WHERE TK_ID=?",recipient);rejects(()->dao.save(f(bad),1,true),"locked recipient");sql("UPDATE tbltaikhoan SET TK_TrangThai=1 WHERE TK_ID=?",recipient);
        sql("UPDATE tblphongban SET PB_TrangThai=0 WHERE PB_ID=?",dept);rejects(()->dao.save(f(bad),1,true),"inactive department");sql("UPDATE tblphongban SET PB_TrangThai=1 WHERE PB_ID=?",dept);
        BanGiao mismatch=f(bad);mismatch.phongBanId=1;rejects(()->dao.save(mismatch,1,true),"recipient department mismatch");
        sql("UPDATE tbltaisan SET TS_TinhTrang='Mat' WHERE TS_ID=?",bad);rejects(()->dao.save(f(bad),1,true),"lost asset rejected");sql("UPDATE tbltaisan SET TS_TinhTrang='Tot' WHERE TS_ID=?",bad);
        int bt=sql("INSERT INTO tblbaotritaisan(BT_MaPhieu,TS_ID,BT_NguoiLapID,BT_NgayBaoTri,BT_LyDo) VALUES('BGTEST',?,1,CURRENT_DATE(),'test')",bad);
        rejects(()->dao.save(f(bad),1,true),"maintenance blocks allocation");sql("UPDATE tblbaotritaisan SET BT_TrangThai='DaHoanThanh' WHERE BT_ID=?",bt);
        int tl=sql("INSERT INTO tblthanhlytaisan(TL_MaPhieu,TL_NgayThanhLy,TL_NguoiLapID,TL_LyDo) VALUES('BGTEST',CURRENT_DATE(),1,'test')");
        sql("INSERT INTO tblchitietthanhly(TL_ID,TS_ID) VALUES(?,?)",tl,bad);rejects(()->dao.save(f(bad),1,true),"liquidation dossier blocks allocation");sql("UPDATE tblthanhlytaisan SET TL_TrangThai='DaHuy' WHERE TL_ID=?",tl);
        long receipts=count("SELECT COUNT(*) FROM tblcapphattaisan");rejects(()->dao.save(f(bad,a),1,true),"atomic multi-asset failure");
        check(count("SELECT COUNT(*) FROM tblcapphattaisan")==receipts && count("SELECT COUNT(*) FROM tblchitietcapphat WHERE TS_ID=? AND CTCP_TrangThai='DangHieuLuc'",bad)==0,"no partial rows after failure");
        int rollback=asset("ROLLBACK"); sql("CREATE TRIGGER bg_fail_line BEFORE INSERT ON tblchitietcapphat FOR EACH ROW BEGIN IF NEW.TS_ID="+rollback+" THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='injected failure'; END IF; END");
        rejects(()->dao.save(f(bad,rollback),1,true),"failure during second insert rolls back");sql("DROP TRIGGER bg_fail_line");
        check(count("SELECT COUNT(*) FROM tblcapphattaisan")==receipts,"receipt rolled back on SQL failure");
        BanGiao ret=change(issued,a);ret.dongs.get(0).tinhTrang="Hong";int returned=dao.change(ret,1,"ThuHoi","Thay đổi công việc");
        check(count("SELECT COUNT(*) FROM tblchitietcapphat WHERE CP_ID=? AND CTCP_TrangThai='DaThuHoi'",issued)==1,"partial return per original line");
        check(dao.change(ret,1,"ThuHoi","Thay đổi công việc")==returned,"return duplicate submit");
        rejects(()->dao.change(change(issued,a),1,"ThuHoi","test"),"already returned cannot return again");
        rejects(()->dao.save(f(a),1,true),"damaged returned asset still unavailable");
        BanGiao early=change(issued,b);early.ngayThucTe=LocalDate.now().minusDays(1);early.ngayDuKien=early.ngayThucTe;rejects(()->dao.change(early,1,"ThuHoi","test"),"return before start rejected");
        BanGiao transfer=change(issued,b);rejects(()->dao.change(transfer,1,"ChuyenGiao","test"),"same custodian transfer rejected");
        transfer.doiTuong="PhongBan";
        sql("CREATE TRIGGER bg_fail_line BEFORE INSERT ON tblchitietcapphat FOR EACH ROW SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='transfer failure'");
        rejects(()->dao.change(transfer,1,"ChuyenGiao","test"),"transfer insert failure");sql("DROP TRIGGER bg_fail_line");
        check(count("SELECT COUNT(*) FROM tblchitietcapphat WHERE CTCP_ID=? AND CTCP_TrangThai='DangHieuLuc'",transfer.dongs.get(0).nguonId)==1,"transfer rollback restores source");
        int moved=dao.change(transfer,1,"ChuyenGiao","Đổi trách nhiệm sang phòng ban");
        check(count("SELECT COUNT(*) FROM tblchitietcapphat WHERE CP_ID=? AND CTCP_TrangThai='DaChuyenGiao'",issued)==1,"transfer distinct from return");
        check(Objects.equals(dao.receipt(issued).get("CP_NguoiNhanID"),recipient),"original recipient unchanged");
        rejects(()->dao.change(change(issued,b),1,"ThuHoi","test"),"cannot return transferred source");
        int live=source(moved,b);dao.incident(live,b,1,UUID.randomUUID().toString(),LocalDate.now(),"ThieuPhuKien","ChoXuLy","Thiếu dây nguồn");
        check(count("SELECT COUNT(*) FROM tblchitietcapphat WHERE CTCP_ID=? AND CTCP_TrangThai='DangHieuLuc'",live)==1,"incident preserves responsibility");
        check(count("SELECT COUNT(*) FROM tblbaotritaisan WHERE TS_ID=?",b)==0,"incident does not duplicate maintenance");
        dao.change(change(moved,b),1,"ThuHoi","Trả tài sản thiếu phụ kiện");
        // The form records actual condition: return with shortage must remain blocked.
        int shortage=asset("SHORT");int shortageReceipt=dao.save(f(shortage),1,true);BanGiao shortageReturn=change(shortageReceipt,shortage);shortageReturn.dongs.get(0).tinhTrang="ThieuPhuKien";dao.change(shortageReturn,1,"ThuHoi","Thiếu phụ kiện");rejects(()->dao.save(f(shortage),1,true),"shortage return blocked");
        int legacy=asset("LEGACY");int old=sql("INSERT INTO tblcapphattaisan(CP_MaPhieu,PB_ID,CP_NguoiNhan,CP_NguoiGiaoID) VALUES('BGLEGACY',?,'Người nhận kiểm thử',1)",dept);
        int oldLine=sql("INSERT INTO tblchitietcapphat(CP_ID,TS_ID) VALUES(?,?)",old,legacy);
        rejects(()->dao.save(f(legacy),1,true),"legacy null return date does not imply readiness");
        check(dao.search("holdings",Map.of("q","BGTESTLEGACY"),1,10).total==0,"legacy matching name is not current holder");
        BanGiao reconciliation=f(legacy);rejects(()->dao.reconcile(oldLine,reconciliation,1,"DangGiu","","test"),"reconciliation needs evidence");
        dao.reconcile(oldLine,reconciliation,1,"ChuaDuCanCu","BB-01","Chưa đủ căn cứ");
        check(dao.search("review",Map.of("q","BGTESTLEGACY"),1,10).total==1,"insufficient evidence stays in review");
        reconciliation.requestKey=UUID.randomUUID().toString();dao.reconcile(oldLine,reconciliation,1,"DangGiu","BB-02","Đã kiểm tra thực tế");
        check(dao.search("review",Map.of("q","BGTESTLEGACY"),1,10).total==0,"successful reconciliation leaves pending queue");
        check(dao.receipt(old).get("CP_NguoiNhanID")==null && "Người nhận kiểm thử".equals(dao.receipt(old).get("CP_NguoiNhan")),"legacy document not overwritten or name-linked");
        check(count("SELECT COUNT(*) FROM tblsukiencapphat WHERE CTCP_ID=? AND SK_Truoc IS NOT NULL AND SK_Sau IS NOT NULL",oldLine)==2,"reconciliation before-after audit");
        // TS005 exists in the supplied dump, already verified but inconsistent with asset status.
        check(dao.search("review",Map.of("q","TS005"),1,10).total==1,"TS005 contradiction detected");
        BanGiao ts5=f(5);ts5.dongs.get(0).tinhTrang="ThieuPhuKien";dao.reconcile(5,ts5,1,"DangGiu","BB-TS005","Xác minh người giữ thực tế");
        check(dao.search("review",Map.of("q","TS005"),1,10).total==0,"TS005 resolved without recurring review");
        check("Hoang Van Em".equals(dao.receipt(5).get("CP_NguoiNhan")),"TS005 original text preserved");
        int race=asset("RACE");var pool=Executors.newFixedThreadPool(2);var gate=new CountDownLatch(1);
        Callable<Boolean> first=()->{gate.await();try{dao.save(f(race),1,true);return true;}catch(Exception e){return false;}};
        Callable<Boolean> second=()->{gate.await();try{dao.save(f(race),admin2,true);return true;}catch(Exception e){return false;}};
        var x=pool.submit(first);var y=pool.submit(second);gate.countDown();check((x.get(30,TimeUnit.SECONDS)?1:0)+(y.get(30,TimeUnit.SECONDS)?1:0)==1,"concurrent allocation exactly one succeeds");pool.shutdown();invariant();
        int d=dao.save(f(),1,false);BanGiao stale=dao.draft(d),fresh=dao.draft(d);dao.save(fresh,1,false);rejects(()->dao.save(stale,1,false),"stale draft edit rejected");
        BanGiao latest=dao.draft(d);dao.cancel(d,latest.version,1,UUID.randomUUID().toString());rejects(()->dao.draft(d),"cancel draft without deletion");
        for(String tab:List.of("receipts","holdings","review")){check(dao.search(tab,Map.of("q","%' OR 1=1 --"),1,10).total==0,tab+" parameterized search");}
        check(dao.search("receipts",Map.of("review","1"),1,10).total>=0,"receipt review filter SQL");
        check(!dao.events(0,1).isEmpty() && !dao.otherHistory(1).isEmpty(),"real event and external module history");
        extra();
        if(args.length>0)http(args[0]);
        System.out.println("BANGIAO CHECKS PASSED: "+checks);
    }
    static void extra() throws Exception {
        int a=asset("FULL1"),b=asset("FULL2");int original=dao.save(f(a,b),1,true);
        sql("CREATE TRIGGER bg_return_failure BEFORE UPDATE ON tbltaisan FOR EACH ROW BEGIN IF NEW.TS_ID="+b+" AND NEW.TS_TrangThai='ChuaCapPhat' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='return failure'; END IF; END");
        rejects(()->dao.change(change(original,a,b),1,"ThuHoi","Thu hồi toàn bộ"),"return SQL failure rollback");sql("DROP TRIGGER bg_return_failure");
        check(count("SELECT COUNT(*) FROM tblchitietcapphat WHERE CP_ID=? AND CTCP_TrangThai='DangHieuLuc'",original)==2,"failed return retains both responsibilities");
        dao.change(change(original,a,b),1,"ThuHoi","Thu hồi toàn bộ");check(count("SELECT COUNT(*) FROM tblchitietcapphat WHERE CP_ID=? AND CTCP_TrangThai='DaThuHoi'",original)==2,"full return counts each source line");
        int pb=sql("INSERT INTO tblphongban(PB_MaPhongBan,PB_TenPhongBan) VALUES('BGOTHER','Phòng nhận mới')");
        int receiver2=sql("INSERT INTO tbltaikhoan(TK_TenDangNhap,TK_MatKhau,TK_HoTen,PB_ID) VALUES('bg_other','test','Người nhận mới',?)",pb);
        int current=dao.save(f(a),1,true);BanGiao t=change(current,a);t.phongBanId=pb;t.nguoiNhanId=receiver2;
        sql("UPDATE tbltaikhoan SET TK_TrangThai=0 WHERE TK_ID=?",receiver2);rejects(()->dao.change(t,1,"ChuyenGiao","Đổi phòng ban"),"transfer locked new holder");sql("UPDATE tbltaikhoan SET TK_TrangThai=1 WHERE TK_ID=?",receiver2);
        sql("UPDATE tblphongban SET PB_TrangThai=0 WHERE PB_ID=?",pb);rejects(()->dao.change(t,1,"ChuyenGiao","Đổi phòng ban"),"transfer inactive target department");sql("UPDATE tblphongban SET PB_TrangThai=1 WHERE PB_ID=?",pb);
        int second=dao.change(t,1,"ChuyenGiao","Cá nhân sang cá nhân");check(count("SELECT COUNT(*) FROM tblcapphattaisan WHERE CP_ID=? AND CP_NguoiNhanID=?",second,receiver2)==1,"individual to individual transfer");
        BanGiao toDepartment=change(second,a);toDepartment.doiTuong="PhongBan";int third=dao.change(toDepartment,1,"ChuyenGiao","Cá nhân sang phòng ban");
        BanGiao toOtherDepartment=change(third,a);toOtherDepartment.doiTuong="PhongBan";toOtherDepartment.phongBanId=pb;toOtherDepartment.nguoiNhanId=receiver2;int fourth=dao.change(toOtherDepartment,1,"ChuyenGiao","Phòng ban sang phòng ban");
        BanGiao toPerson=change(fourth,a);int fifth=dao.change(toPerson,1,"ChuyenGiao","Phòng ban sang cá nhân");
        check(count("SELECT COUNT(*) FROM tblchitietcapphat WHERE TS_ID=? AND CTCP_TrangThai='DangHieuLuc'",a)==1 && source(fifth,a)>0,"all four transfer responsibility types");
        BanGiao unresolved=f(a);unresolved.requestKey=UUID.randomUUID().toString();int active=source(fifth,a);
        dao.reconcile(active,unresolved,1,"MauThuan","BB-CHECK","Cần kiểm tra lại người giữ");check(dao.search("review",Map.of("q","BGTESTFULL1"),1,10).total==1,"new conflict reopens already verified current row");
        unresolved.requestKey=UUID.randomUUID().toString();dao.reconcile(active,unresolved,1,"DangGiu","BB-RESOLVE","Đã xác minh lại");check(dao.search("review",Map.of("q","BGTESTFULL1"),1,10).total==0,"resolved current conflict leaves review");
        int legacyAsset=asset("RETURNEDLEGACY");int old=sql("INSERT INTO tblcapphattaisan(CP_MaPhieu,PB_ID,CP_NguoiNhan,CP_NguoiGiaoID) VALUES('BGOLDRETURN',?,'Tên cũ',1)",dept);int line=sql("INSERT INTO tblchitietcapphat(CP_ID,TS_ID) VALUES(?,?)",old,legacyAsset);
        dao.reconcile(line,f(legacyAsset),1,"DaTra","BB-RETURN","Đã trả theo biên bản");check(dao.search("review",Map.of("q","BGTESTRETURNEDLEGACY"),1,10).total==0&&dao.currentHolder(legacyAsset)==null,"verified legacy return without invented holder");
        int race=asset("ACTIONRACE");int receipt=dao.save(f(race),1,true);BanGiao returning=change(receipt,race),moving=change(receipt,race);moving.doiTuong="PhongBan";
        var pool=Executors.newFixedThreadPool(2);var gate=new CountDownLatch(1);
        var one=pool.submit(()->{gate.await();try{dao.change(returning,1,"ThuHoi","Race return");return true;}catch(Exception e){return false;}});
        var two=pool.submit(()->{gate.await();try{dao.change(moving,admin2,"ChuyenGiao","Race transfer");return true;}catch(Exception e){return false;}});
        gate.countDown();check((one.get(30,TimeUnit.SECONDS)?1:0)+(two.get(30,TimeUnit.SECONDS)?1:0)==1,"return versus transfer concurrency exactly one succeeds");pool.shutdown();invariant();
        int doubleAsset=asset("DOUBLERACE");BanGiao same=f(doubleAsset);var threads=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);
        Callable<Integer> send=()->{start.await();return dao.save(same,1,true);};var x=threads.submit(send);var y=threads.submit(send);start.countDown();check(x.get(30,TimeUnit.SECONDS).equals(y.get(30,TimeUnit.SECONDS)),"concurrent duplicate request returns same receipt");threads.shutdown();invariant();
        int draft=dao.save(f(b),1,false);BanGiao oldDraft=dao.draft(draft);dao.save(f(b),1,true);oldDraft.ngayThucTe=LocalDate.now();rejects(()->dao.save(oldDraft,1,true),"draft revalidates asset occupied after save");
    }
    static void http(String base) throws Exception {
        PhongBanCrudCheck.base=base;
        HttpClient anon=PhongBanCrudCheck.client();check(PhongBanCrudCheck.get(anon,"/admin/bangiao").statusCode()==302,"anonymous redirected");
        HttpClient admin=PhongBanCrudCheck.login("Admin"),user=PhongBanCrudCheck.login("NhanVien");
        check(PhongBanCrudCheck.get(user,"/admin/bangiao").statusCode()==302,"employee denied admin module");
        for(String path:List.of("","?tab=holdings","?tab=review","?action=new","?action=detail&id=1","?action=return&line=1","?action=transfer&line=1","?action=incident&line=1","?action=reconcile&line=5","?action=history&asset=1","?review=1","?page=2&size=10")) {
            var response=PhongBanCrudCheck.get(admin,"/admin/bangiao"+path);check(response.statusCode()==200,"HTTP JSP "+path); }
        check(PhongBanCrudCheck.get(admin,"/admin/bangiao?id=abc&action=detail").statusCode()==400,"malformed ID 400");
        check(PhongBanCrudCheck.get(admin,"/admin/bangiao?action=detail&id=999999").statusCode()==404,"missing receipt 404");
        check(PhongBanCrudCheck.get(admin,"/admin/bangiao?action=cancel&id=1").statusCode()==400,"GET cannot cancel");
        check(PhongBanCrudCheck.postTo(admin,"/admin/bangiao",Map.of("action","cancel","id","1")).statusCode()==403,"CSRF missing denied");
        var export=PhongBanCrudCheck.get(admin,"/admin/bangiao?export=1");check(export.statusCode()==200&&export.headers().firstValue("content-type").orElse("").contains("text/csv"),"CSV export");
        String html=PhongBanCrudCheck.get(admin,"/admin/bangiao?action=new").body();String token=PhongBanCrudCheck.token(html);
        var match=java.util.regex.Pattern.compile("name=\"formKey\" value=\"([^\"]+)\"").matcher(html);check(match.find(),"wizard form token");String key=match.group(1);
        var invalid=PhongBanCrudCheck.postTo(admin,"/admin/bangiao",Map.of("action","next","csrfToken",token,"formKey",key,"recipient",Integer.toString(recipient),"dept",Integer.toString(dept),"responsibility","CaNhan","planned",LocalDate.now().toString(),"due",LocalDate.now().minusDays(1).toString()));
        check(invalid.statusCode()==400 && invalid.body().contains("invalid-feedback d-block"),"server field error retains wizard");
        var badDate=PhongBanCrudCheck.postTo(admin,"/admin/bangiao",Map.of("action","return","csrfToken",token,"line","1","requestKey",UUID.randomUUID().toString(),"actual","not-a-date","confirmed","on"));
        check(badDate.statusCode()==400,"invalid date handled without HTTP 500");
        var noSelection=PhongBanCrudCheck.postTo(admin,"/admin/bangiao",Map.of("action","return","csrfToken",token,"line","1","requestKey",UUID.randomUUID().toString(),"actual",LocalDate.now().toString(),"confirmed","on"));
        check(noSelection.statusCode()==400,"return without selected source rejected");
        var noProof=PhongBanCrudCheck.postTo(admin,"/admin/bangiao",Map.of("action","reconcile","csrfToken",token,"line","5","requestKey",UUID.randomUUID().toString(),"conclusion","DangGiu","confirmed","on","reason","test"));
        check(noProof.statusCode()==400 && noProof.body().contains("invalid-feedback d-block"),"reconcile missing proof inline error");
        var first=PhongBanCrudCheck.postTo(admin,"/admin/bangiao",Map.of("action","next","csrfToken",token,"formKey",key,"recipient",Integer.toString(recipient),"dept",Integer.toString(dept),"responsibility","CaNhan","planned",LocalDate.now().toString(),"purpose","<script>alert(1)</script>"));
        check(first.statusCode()==200&&first.body().contains("assetPicker"),"wizard step one to asset picker");
        int available=asset("HTTP");
        var next=PhongBanCrudCheck.postTo(admin,"/admin/bangiao",Map.of("action","next","csrfToken",token,"formKey",key,"asset",Integer.toString(available),"condition_"+available,"Tot"));
        check(next.statusCode()==200&&next.body().contains("&lt;script&gt;alert(1)&lt;/script&gt;")&&!next.body().contains("<script>alert(1)</script>"),"wizard review escapes XSS");
        var confirm=PhongBanCrudCheck.postTo(admin,"/admin/bangiao",Map.of("action","confirm","csrfToken",token,"formKey",key,"actual",LocalDate.now().toString(),"confirmed","on","actor","999"));
        check(confirm.statusCode()==302,"wizard confirms with PRG");
        check(count("SELECT COUNT(*) FROM tblcapphattaisan WHERE CP_RequestKey=? AND CP_NguoiGiaoID=1",key)==1,"actor from session ignores forged actor");
        var twice=PhongBanCrudCheck.postTo(admin,"/admin/bangiao",Map.of("action","confirm","csrfToken",token,"formKey",key,"actual",LocalDate.now().toString(),"confirmed","on"));check(twice.statusCode()==302,"HTTP duplicate confirmation idempotent");
    }
}
