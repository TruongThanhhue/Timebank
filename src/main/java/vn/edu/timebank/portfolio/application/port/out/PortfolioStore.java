package vn.edu.timebank.portfolio.application.port.out;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Tài khoản đã ngừng hoạt động thì không đọc được gì. */
public interface PortfolioStore {
    void save(UUID member, String kind, byte[] bytes);
    void delete(UUID member, String kind);
    byte[] find(UUID member, String kind);
    List<Map<String, Object>> work(UUID member, boolean done, int offset);
}
