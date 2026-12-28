package vn.edu.timebank.notification.adapter.in.scheduling;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import vn.edu.timebank.notification.application.port.in.Inbox;
import vn.edu.timebank.notification.application.port.in.RiskQuery;

@Component
@ConditionalOnProperty(name="timebank.notifications.reminders",havingValue="true",matchIfMissing=true)
public class ReminderJob {
    private final Inbox inbox;
    private final RiskQuery risk;
    public ReminderJob(Inbox inbox,RiskQuery risk) { this.inbox=inbox; this.risk=risk; }

    @Scheduled(initialDelay=10000,fixedDelay=30000)
    public void run() { inbox.remind(); }

    @Scheduled(initialDelay=15000,fixedDelay=300000)
    public void scan() { risk.scan(); }
}
