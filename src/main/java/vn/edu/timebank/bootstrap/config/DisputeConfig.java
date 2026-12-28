package vn.edu.timebank.bootstrap.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import vn.edu.timebank.dispute.application.port.in.Disputes;
import vn.edu.timebank.dispute.application.port.out.EvidencePort;
import vn.edu.timebank.dispute.application.port.out.ReportStore;
import vn.edu.timebank.dispute.application.service.ReportService;

@Configuration
public class DisputeConfig {
    @Bean Disputes disputes(ReportStore store,EvidencePort proofs) { return new ReportService(store,proofs); }
}
