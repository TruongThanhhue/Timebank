package vn.edu.timebank.scheduling;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.edu.timebank.support.TestApi;
import vn.edu.timebank.support.TestApi.User;

import static org.junit.jupiter.api.Assertions.*;

/** F04: IDOR, khung giờ sai và lịch chồng một phần trên PostgreSQL thật. */
@EnabledIfSystemProperty(named = "timebank.test.identity", matches = "true")
class BookingSecurityHttpTest {
    private static final String BOOKINGS = "scheduling/bookings";
    private static TestApi api;
    private static Instant day; // đầu một khung rảnh dài 8 giờ của mọi thành viên trong test

    @BeforeAll static void start() {
        api = new TestApi();
        day = Instant.ofEpochSecond((Instant.now().getEpochSecond() / 900 + 192) * 900);
    }
    @AfterAll static void stop() { if (api != null) api.close(); }

    private static Instant at(int minutes) { return day.plusSeconds(minutes * 60L); }

    private static Map<String,Object> free(Instant from, Instant to) {
        return Map.of("startsAt", from.toString(), "endsAt", to.toString(), "busy", false);
    }

    private static User member(String name) throws Exception {
        var user = api.register(name);
        api.expect(200, "POST", "profile/me/skills", user, Map.of("skillCode", "java", "level", 3));
        api.expect(201, "POST", "scheduling/availability", user, free(at(0), at(480)));
        return user;
    }

    private static Map<String,Object> invite(User peer, Instant from, Instant to) {
        return new HashMap<>(Map.of("peerId", peer.id(), "title", "Học Java", "skillCode", "java", "mode", "ONLINE", "note", "",
                "startsAt", from.toString(), "endsAt", to.toString()));
    }
    private static String propose(User from, User to, int start, int end) throws Exception {
        return BOOKINGS + "/" + api.expect(201, "POST", BOOKINGS, from, invite(to, at(start), at(end))).get("id").asText();
    }
    private static Map<String,Object> decision(String name, int version) { return Map.of("decision", name, "version", version); }

    @Test void propose_withPastZeroOrInvertedSlot_returns400() throws Exception {
        var a = member("time-a");
        var b = member("time-b");
        Instant past = at(0).minusSeconds(7 * 86400);
        api.refuse(400, "INVALID_TIME_RANGE", "POST", BOOKINGS, a, invite(b, at(60), at(60)));
        api.refuse(400, "INVALID_TIME_RANGE", "POST", BOOKINGS, a, invite(b, at(120), at(60)));
        api.refuse(400, "INVALID_FUTURE_TIME", "POST", BOOKINGS, a, invite(b, past, past.plusSeconds(3600)));
        api.refuse(400, "INVALID_FUTURE_TIME", "POST", "scheduling/availability", a, free(past, past.plusSeconds(3600)));
        api.refuse(400, "INVALID_TIME_RANGE", "POST", "scheduling/availability", a, free(at(60), at(60)));
        var missing = invite(b, at(60), at(120));
        missing.remove("startsAt");
        api.expect(400, "POST", BOOKINGS, a, missing);
        missing.put("startsAt", "32/13/2027");
        api.expect(400, "POST", BOOKINGS, a, missing);
    }

    @Test void propose_toSelfUnskilledClosedOrUnknownMember_isRejected() throws Exception {
        var a = member("peer-a");
        var plain = api.register("peer-plain");
        api.expect(201, "POST", "scheduling/availability", plain, free(at(0), at(480)));
        api.refuse(400, "INVALID_PEER", "POST", BOOKINGS, a, invite(a, at(60), at(120)));
        api.refuse(400, "SKILL_NOT_OFFERED", "POST", BOOKINGS, a, invite(plain, at(60), at(120)));
        var gone = member("peer-gone");
        api.expect(204, "POST", "account/close", gone, null);
        api.refuse(404, "PEER_NOT_FOUND", "POST", BOOKINGS, a, invite(gone, at(60), at(120)));
        api.refuse(404, "PEER_NOT_FOUND", "POST", BOOKINGS, a,
                invite(new User(java.util.UUID.randomUUID().toString(), "", ""), at(60), at(120)));
    }

    @Test void accept_afterTheRecipientRemovedTheSkill_returns400() throws Exception {
        var a = member("skill-a");
        var b = member("skill-b");
        String booking = propose(a, b, 60, 120);
        api.expect(200, "DELETE", "profile/me/skills/java", b, null);
        api.refuse(400, "SKILL_NOT_OFFERED", "PATCH", booking, b, decision("ACCEPT", 0));
        assertEquals("PENDING", api.get(booking, a).get("status").asText());
    }

    @Test void accept_whenPartlyOverlapping_returns409ButTouchingSlotsAreFine() throws Exception {
        var host = member("lap-host");
        var a = member("lap-a");
        var b = member("lap-b");
        String main = propose(a, host, 120, 180);
        var clashes = List.of(propose(b, host, 165, 225), propose(b, host, 75, 135), propose(b, host, 135, 165), propose(b, host, 105, 195));
        var touching = List.of(propose(b, host, 60, 120), propose(b, host, 180, 240));
        api.expect(200, "PATCH", main, host, decision("ACCEPT", 0));
        for (String clash : clashes) api.refuse(409, "SLOT_UNAVAILABLE", "PATCH", clash, host, decision("ACCEPT", 0));
        for (String next : touching) api.expect(200, "PATCH", next, host, decision("ACCEPT", 0));
        api.refuse(409, "SLOT_UNAVAILABLE", "POST", BOOKINGS, a, invite(host, at(150), at(210)));
        api.refuse(409, "CONFIRMED_OVERLAP", "POST", "scheduling/availability", host,
                Map.of("startsAt", at(150).toString(), "endsAt", at(210).toString(), "busy", true));
    }

    @Test void everyBookingAction_byAnotherUser_returns404AndKeepsTheBooking() throws Exception {
        var a = member("idor-a");
        var b = member("idor-b");
        var stranger = member("idor-c");
        String booking = propose(a, b, 300, 360);
        for (String action : List.of("ACCEPT", "REJECT", "CANCEL", "COMPLETE", "ACCEPT_CHANGE", "REJECT_CHANGE"))
            api.expect(404, "PATCH", booking, stranger, decision(action, 0));
        api.expect(404, "GET", booking, stranger, null);
        api.expect(404, "POST", booking + "/reschedule", stranger,
                Map.of("startsAt", at(360).toString(), "endsAt", at(420).toString(), "version", 0));
        api.expect(401, "GET", booking, null, null);
        String window = BOOKINGS + "?from=" + at(0) + "&to=" + at(480);
        assertEquals(0, api.get(window, stranger).size());
        assertEquals("PENDING", api.get(booking, a).get("status").asText());
        assertEquals(0, api.get(booking, a).get("version").asInt());
    }
}
