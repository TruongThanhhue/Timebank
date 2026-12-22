package vn.edu.timebank.verification.adapter.out.signing;

import java.security.*;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.edu.timebank.verification.application.port.out.ProofSignatures;
import vn.edu.timebank.verification.domain.Proof;
import vn.edu.timebank.verification.domain.Proof.*;

@Component
public final class Ed25519Signatures implements ProofSignatures {
    private final String current;
    private final PrivateKey privateKey;
    private final Map<String,PublicKey> trusted = new HashMap<>();
    private static final HexFormat HEX = HexFormat.of();

    public Ed25519Signatures(@Value("${PROOF_KEY_ID:}") String current,
                             @Value("${PROOF_PRIVATE_KEY:}") String secret,
                             @Value("${PROOF_PUBLIC_KEYS:}") String keys) {
        this.current = current;
        try {
            var factory = KeyFactory.getInstance("Ed25519");
            if (!keys.isBlank()) for (var pair : keys.split(",",-1)) {
                var fields = pair.split(":",2);
                if (fields.length!=2 || !fields[0].matches("[A-Za-z0-9_-]{1,48}") ||
                        trusted.put(fields[0],factory.generatePublic(new X509EncodedKeySpec(
                                Base64.getDecoder().decode(fields[1]))))!=null) throw Proof.invalidLedger();
            }
            privateKey = secret.isBlank() ? null : factory.generatePrivate(
                    new PKCS8EncodedKeySpec(Base64.getDecoder().decode(secret)));
            if (privateKey!=null && !trusted.containsKey(current)) throw Proof.invalidLedger();
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            throw Proof.invalidLedger();
        }
    }

    @Override public String currentKey() { return current; }

    private static String hash(byte[] payload, byte[] signature) throws GeneralSecurityException {
        var digest = MessageDigest.getInstance("SHA-256");
        digest.update(payload);
        return HEX.formatHex(digest.digest(signature));
    }

    @Override public Signed sign(Entry entry) {
        if (privateKey==null || !entry.keyId().equals(current)) throw Proof.invalidLedger();
        try {
            var signer = Signature.getInstance("Ed25519");
            signer.initSign(privateKey);
            byte[] payload = entry.payload();
            signer.update(payload);
            byte[] sig = signer.sign();
            return new Signed(entry,HEX.formatHex(sig),hash(payload,sig));
        } catch (GeneralSecurityException ex) {
            throw Proof.invalidLedger();
        }
    }

    @Override public boolean verify(Signed event) {
        var key = trusted.get(event.entry().keyId());
        if (key==null) return false;
        try {
            var verifier = Signature.getInstance("Ed25519");
            verifier.initVerify(key);
            byte[] payload = event.entry().payload();
            verifier.update(payload);
            var sig = HEX.parseHex(event.signature());
            return verifier.verify(sig) && hash(payload,sig).equals(event.hash());
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            return false;
        }
    }
}
