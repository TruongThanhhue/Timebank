package vn.edu.timebank.example.infrastructure;

import java.util.Optional;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.timebank.example.application.port.in.GetSkillQuery;

public class TransactionalSkillQuery implements GetSkillQuery {
    private final GetSkillQuery delegate;

    public TransactionalSkillQuery(GetSkillQuery delegate) {
        this.delegate = delegate;
    }

    @Override
    @Transactional(transactionManager = "exampleTx", readOnly = true)
    public Optional<SkillView> find(String rawCode) {
        return delegate.find(rawCode);
    }
}
