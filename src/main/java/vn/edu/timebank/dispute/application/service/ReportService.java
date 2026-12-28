package vn.edu.timebank.dispute.application.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import vn.edu.timebank.dispute.application.port.in.Disputes;
import vn.edu.timebank.dispute.application.port.out.EvidencePort;
import vn.edu.timebank.dispute.application.port.out.ReportStore;
import vn.edu.timebank.dispute.domain.ReportPolicy;
import static vn.edu.timebank.shared.domain.DomainException.invalid;

public final class ReportService implements Disputes {
    private final ReportStore store;
    private final EvidencePort proofs;
    public ReportService(ReportStore store,EvidencePort proofs) { this.store=store; this.proofs=proofs; }

    @Override public Receipt submit(UUID actor,Submission entry,byte[] image) {
        ReportPolicy.subject(actor,entry.targetId(),entry.bookingId(),entry.contractId(),entry.jobId());
        if(entry.category()==null) throw invalid("CATEGORY","Chọn loại vi phạm.");
        var row=new ReportStore.Entry(entry.targetId(),entry.bookingId(),entry.contractId(),entry.jobId(),
                entry.category().name(),ReportPolicy.note(entry.reason()));
        return new Receipt(store.insert(actor,row,image));
    }
    @Override public List<Map<String,Object>> subjects(UUID actor,String type,String query,int page) {
        if(query.length()>160 || query.indexOf(0)>=0) throw invalid("QUERY","Từ khóa không hợp lệ.");
        return store.subjects(actor,type,query.strip(),ReportPolicy.offset(page));
    }
    @Override public List<Map<String,Object>> list(UUID actor,boolean admin,String status,String kind,int page) {
        if(!List.of("","REPORT","DISPUTE").contains(kind) ||
                !List.of("","SUBMITTED","UNDER_REVIEW","NEED_MORE_INFO","RESOLVED","REJECTED","WITHDRAWN").contains(status))
            throw invalid("FILTER","Bộ lọc không hợp lệ.");
        return store.list(actor,admin,status,kind,ReportPolicy.offset(page));
    }
    @Override public Detail detail(UUID actor,UUID id) {
        var history=store.detail(actor,id);
        return new Detail(history.report(),history.events());
    }
    @Override public void change(UUID actor,UUID id,String action,Step step,byte[] image) {
        if(step.revision()==null || step.revision()<0) throw invalid("REVISION","Thiếu phiên bản đơn.");
        String text=switch(action) {
            case "CLAIM","WITHDRAW" -> null;
            case "REQUEST_INFO","SUPPLEMENT","RESOLVE","REJECT" -> ReportPolicy.note(step.note());
            default -> throw invalid("ACTION","Thao tác không hợp lệ.");
        };
        var fine=step.fine()==null ? new ReportStore.Fine(0,BigDecimal.ZERO,false)
                : new ReportStore.Fine(step.fine().coins(),step.fine().stars(),step.fine().lock());
        store.change(actor,id,action,step.revision(),text,step.award(),fine,image);
    }
    @Override public byte[] image(UUID actor,UUID id,int revision) { return store.image(actor,id,revision); }

    // Chat dài hơn danh sách đơn nên mỗi trang 100 tin thay vì 20.
    @Override public Evidence evidence(UUID admin,UUID id,int page) {
        return new Evidence(proofs.contract(admin,id),proofs.messages(admin,id,5*ReportPolicy.offset(page)));
    }
    @Override public byte[] file(UUID admin,UUID id) { return proofs.file(admin,id); }
}
