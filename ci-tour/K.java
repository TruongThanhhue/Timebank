import vn.edu.timebank.desktop.*;
/** Form mới, máy chủ chưa cập nhật phần trợ lý: việc gì đã đúng ngay, việc gì phải chờ cập nhật máy chủ. */
public class K extends H { public static void main(String[] a) throws Exception { start(); login("nam@demo.test"); menu("btnAssistant");
    for (String q : new String[]{"Ví của tôi", "Hợp đồng của tôi", "Quà nào đổi được?", "Tìm việc theo lịch rảnh từ 2 coin trở lên", "Tìm người dạy Java", "tôi còn bao nhiêu xu", "việc nào trả nhiều xu nhất", "việc dưới 50 xu", "xu là gì"}) ask(q);
    System.out.println("LOI: " + errors); System.exit(0); } }
