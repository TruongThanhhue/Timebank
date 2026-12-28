package vn.edu.timebank.job;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.edu.timebank.job.domain.Job;
import vn.edu.timebank.job.domain.Submission;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.shared.domain.WorkMode;
import static org.junit.jupiter.api.Assertions.*;

class JobPolicyTest {
    private static final UUID OWNER=UUID.randomUUID(), WORKER=UUID.randomUUID();
    private static final Instant END=Instant.parse("2027-01-01T10:00:00Z");
    private static final Job.Terms TERMS=new Job.Terms(" Ôn Java ","Bài tập","JAVA",WorkMode.ONLINE,0,20,1,END,null);
    private Job sample(Job.State status,long total) {
        return new Job(UUID.randomUUID(),OWNER,"A",TERMS,"Java",status,0,total,0,null,null);
    }
    @Test void validatesTextAndDeadline() {
        assertEquals("java",TERMS.skillCode());
        assertEquals("Ôn Java",TERMS.title());
        assertDoesNotThrow(()->TERMS.requireFuture(END.minusSeconds(1)));
        assertThrows(DomainException.class,()->TERMS.requireFuture(END));
        assertThrows(DomainException.class,()->Job.text(" ",100,"Thư"));
        assertThrows(DomainException.class,()->Job.text("a".repeat(1001),1000,"Thư"));
    }
    @Test void onlyCurrentOpenJobs() {
        var j=sample(Job.State.OPEN,0);
        assertDoesNotThrow(()->j.requireApplicant(WORKER,0));
        assertThrows(DomainException.class,()->j.requireApplicant(OWNER,0));
        assertThrows(DomainException.class,()->j.requireApplicant(WORKER,1));
        for (var state:Job.State.values()) if (state!=Job.State.OPEN)
            assertThrows(DomainException.class,()->sample(state,1).requireApplicant(WORKER,0));
    }
    @Test void noChangesAfterFirstLetterEvenWhenWithdrawn() {
        assertThrows(DomainException.class,()->sample(Job.State.OPEN,1).requireEditable(OWNER,0));
        assertThrows(DomainException.class,()->sample(Job.State.OPEN,0).requireEditable(WORKER,0));
    }
    @Test void onlyPendingLettersCanBeDecided() {
        var j=sample(Job.State.EXPIRED,1);
        for(var state:Submission.Status.values()) {
            var s=new Submission(UUID.randomUUID(),j.id(),"Ôn Java",WORKER,"B","Xin nhận",state,END.minusSeconds(60),false);
            if (state==Submission.Status.SUBMITTED) {
                assertDoesNotThrow(()->s.authorize(j,OWNER,Submission.Status.ACCEPTED));
                assertDoesNotThrow(()->s.authorize(j,WORKER,Submission.Status.WITHDRAWN));
            } else assertThrows(DomainException.class,()->s.authorize(j,OWNER,Submission.Status.ACCEPTED));
            assertThrows(DomainException.class,()->s.authorize(j,WORKER,Submission.Status.REJECTED));
        }
    }
    @Test void theChoiceCanBeUndoneOnlyBeforeEscrow() {
        var j=sample(Job.State.FILLED,1);
        for(boolean open:new boolean[]{true,false}) {
            var s=new Submission(UUID.randomUUID(),j.id(),"Ôn Java",WORKER,"B","Xin nhận",Submission.Status.ACCEPTED,END,open);
            assertEquals(open,s.undoable());
            if (open) {
                assertDoesNotThrow(()->s.authorize(j,WORKER,Submission.Status.WITHDRAWN));
                assertDoesNotThrow(()->s.authorize(j,OWNER,Submission.Status.REJECTED));
            } else {
                assertThrows(DomainException.class,()->s.authorize(j,WORKER,Submission.Status.WITHDRAWN));
                assertThrows(DomainException.class,()->s.authorize(j,OWNER,Submission.Status.REJECTED));
            }
            assertThrows(DomainException.class,()->s.authorize(j,OWNER,Submission.Status.WITHDRAWN));
            assertThrows(DomainException.class,()->s.authorize(j,WORKER,Submission.Status.REJECTED));
            assertThrows(DomainException.class,()->s.authorize(j,OWNER,Submission.Status.ACCEPTED));
        }
    }
}
