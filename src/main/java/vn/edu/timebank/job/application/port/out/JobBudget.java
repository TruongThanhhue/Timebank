package vn.edu.timebank.job.application.port.out;

import java.util.UUID;

/** Số TimeCoin một người có thể trả cho một việc: số dư cộng hạn mức được nợ. Ví đang âm thì bằng 0. */
public interface JobBudget {
    long canPay(UUID employer);
}
