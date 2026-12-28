package vn.edu.timebank.dispute;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.edu.timebank.dispute.domain.ReportPolicy;
import vn.edu.timebank.shared.domain.DomainException;
import static org.junit.jupiter.api.Assertions.*;

class ReportPolicyTest {
    @Test void exactlyOneSubject() {
        UUID actor=UUID.randomUUID(), target=UUID.randomUUID();
        ReportPolicy.subject(actor,target,null,null,null);
        assertThrows(DomainException.class,()->ReportPolicy.subject(actor,actor,null,null,null));
        assertThrows(DomainException.class,()->ReportPolicy.subject(actor,null,null,null,null));
        assertThrows(DomainException.class,()->ReportPolicy.subject(actor,target,target,null,null));
    }
    @Test void trimmedUnicodeLength() {
        assertEquals("1234567890",ReportPolicy.note(" 1234567890 "));
        assertEquals(1000,ReportPolicy.note("á".repeat(1000)).length());
        assertThrows(DomainException.class,()->ReportPolicy.note(" 123456789 "));
        assertThrows(DomainException.class,()->ReportPolicy.note("á".repeat(1001)));
        assertThrows(DomainException.class,()->ReportPolicy.note(null));
    }
    @Test void reasonMustBeReadable() {
        for(String blank:new String[]{"\u200B","\u3164","\u2800"}) // đủ dài nhưng màn hình không vẽ gì
            assertThrows(DomainException.class,()->ReportPolicy.note(blank.repeat(20)));
        assertEquals("Gọi 0901234567",ReportPolicy.note("Gọi \u202A0901234567\u202C")); // số chép từ danh bạ
    }
}
