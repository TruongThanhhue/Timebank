package vn.edu.timebank.notification.infrastructure;

import jakarta.annotation.PreDestroy;
import java.sql.*;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.postgresql.PGConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import vn.edu.timebank.notification.application.port.in.InboxEvents;
import static vn.edu.timebank.shared.domain.DomainException.tooManyAttempts;

/** Một kết nối LISTEN dùng chung khi có người xem, không chiếm một kết nối cho mỗi tab. */
@Component
public class PostgresInboxEvents implements InboxEvents {
    private static final Logger LOG=LoggerFactory.getLogger(PostgresInboxEvents.class);
    private record Client(UUID member,Runnable changed,Runnable ping,Runnable close) {}
    private final CopyOnWriteArrayList<Client> clients=new CopyOnWriteArrayList<>();
    private final DataSource pool;
    private volatile boolean stopped;
    private Thread listener;

    public PostgresInboxEvents(@Qualifier("businessPool") DataSource pool) { this.pool=pool; }

    @Override public synchronized Runnable watch(UUID member,Runnable changed,Runnable heartbeat,Runnable close) {
        if (stopped) { close.run(); return ()->{}; }
        if (clients.stream().filter(c->c.member().equals(member)).count()>=12)
            throw tooManyAttempts("INBOX_STREAMS","Bạn đang mở nhiều cửa sổ. Hãy đóng bớt rồi thử lại.");
        var client=new Client(member,changed,heartbeat,close);
        clients.add(client);
        if (listener==null) listener=Thread.ofVirtual().name("timebank-inbox").start(this::loop);
        return ()->clients.remove(client);
    }

    /** Đóng mọi luồng ngay khi bắt đầu tắt. Đợi tới @PreDestroy thì máy chủ đã chờ các luồng này đủ 30 giây. */
    @EventListener(ContextClosedEvent.class) synchronized void close() {
        stopped=true;
        clients.forEach(c->c.close().run());
    }

    @PreDestroy void stop() {
        Thread thread;
        synchronized (this) {
            stopped=true;
            clients.clear();
            thread=listener;
        }
        // getNotifications chờ tối đa 1 giây. Cho phép UNLISTEN trước khi pool đóng kết nối.
        if (thread!=null) {
            try { thread.join(2500); }
            catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
        }
    }

    private void loop() {
        while (!stopped) {
            synchronized (this) {
                if (clients.isEmpty()) { listener=null; return; }
            }
            try (Connection db=pool.getConnection(); Statement stmt=db.createStatement()) {
                stmt.execute("LISTEN tb_inbox");
                try {
                    // Đồng bộ lại cả những sự kiện đến giữa lúc mở SSE và lúc LISTEN thành công.
                    for (var client:clients) dispatch(client,client.changed());
                    listen(db.unwrap(PGConnection.class));
                } finally {
                    if (!db.isClosed()) stmt.execute("UNLISTEN tb_inbox");
                }
            } catch (SQLException | RuntimeException ex) {
                if (stopped) return;
                LOG.warn("F15 sẽ kết nối lại kênh thông báo ({})",ex.getClass().getSimpleName());
                try { Thread.sleep(2000); }
                catch (InterruptedException interrupted) { Thread.currentThread().interrupt(); return; }
            }
        }
    }

    private void listen(PGConnection db) throws SQLException {
        long tick=System.nanoTime();
        while (!stopped && !clients.isEmpty()) {
            var batch=db.getNotifications(1000);
            Set<String> targets=new HashSet<>();
            if (batch!=null) for (var note:batch)
                if ("tb_inbox".equals(note.getName())) targets.add(note.getParameter());
            boolean ping=System.nanoTime()-tick>=TimeUnit.SECONDS.toNanos(12);
            if (ping) tick=System.nanoTime();
            for (var client:clients) {
                if (targets.contains(client.member().toString())) dispatch(client,client.changed());
                else if (ping) dispatch(client,client.ping());
            }
        }
    }

    private void dispatch(Client client,Runnable message) {
        // Một thiết bị mạng chậm không giữ vòng nhận sự kiện của những người khác.
        Thread.startVirtualThread(()->{
            try { message.run(); }
            catch (RuntimeException ex) { clients.remove(client); }
        });
    }
}
