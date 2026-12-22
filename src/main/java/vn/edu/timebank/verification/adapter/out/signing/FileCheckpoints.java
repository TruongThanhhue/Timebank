package vn.edu.timebank.verification.adapter.out.signing;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.edu.timebank.verification.application.port.out.ProofCheckpoints;
import vn.edu.timebank.verification.domain.Proof;
import vn.edu.timebank.verification.domain.Proof.Signed;

@Component
public final class FileCheckpoints implements ProofCheckpoints {
    private final Path directory;

    public FileCheckpoints(@Value("${PROOF_CHECKPOINT_DIR:}") String path) {
        directory = Path.of(path);
    }

    private Path file(Signed event) {
        return directory.resolve(event.entry().seq()+".head");
    }

    @Override public void compare(List<Signed> history) {
        if (!directory.isAbsolute() || !Files.isDirectory(directory)) throw Proof.invalidLedger();
        try (var files = Files.newDirectoryStream(directory,"*.head")) {
            int count = 0;
            for (var ignored : files) count++;
            if (count!=history.size()) throw Proof.invalidLedger();
            for (var event : history) {
                if (!Files.readString(file(event)).equals(event.hash())) throw Proof.invalidLedger();
            }
        } catch (IOException ex) {
            throw Proof.invalidLedger();
        }
    }

    @Override public void record(Signed event) {
        try {
            Files.writeString(file(event),event.hash(),StandardOpenOption.CREATE_NEW,StandardOpenOption.SYNC);
        } catch (IOException ex) {
            throw Proof.invalidLedger();
        }
    }
}
