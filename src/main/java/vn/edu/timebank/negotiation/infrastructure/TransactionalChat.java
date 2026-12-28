package vn.edu.timebank.negotiation.infrastructure;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.timebank.negotiation.application.port.in.ChatUseCase;
import vn.edu.timebank.negotiation.application.port.out.ChatStore;
import vn.edu.timebank.negotiation.application.service.ChatService;

/** Mỗi hàm là một giao dịch: lỗi giữa chừng thì hoàn tác hết. Phải viết đủ các hàm thì @Transactional mới có tác dụng. */
@Service
@Transactional("businessTx")
public class TransactionalChat implements ChatUseCase {
    private final ChatUseCase core;

    public TransactionalChat(ChatStore store, Clock clock) { core = new ChatService(store, clock); }

    @Override public List<Map<String, Object>> rooms(UUID me, UUID before) { return core.rooms(me, before); }
    @Override public List<Map<String, Object>> history(UUID me, UUID room) { return core.history(me, room); }
    @Override public void send(UUID me, UUID room, String text) { core.send(me, room, text); }
    @Override public void sendProfile(UUID me, UUID room) { core.sendProfile(me, room); }
    @Override public byte[] cv(UUID me, UUID room, UUID sender) { return core.cv(me, room, sender); }
    @Override public void offer(UUID me, UUID room, int hours, long price, Instant startsAt) { core.offer(me, room, hours, price, startsAt); }
    @Override public void accept(UUID me, UUID room, long offerId) { core.accept(me, room, offerId); }
}
