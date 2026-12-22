import java.security.KeyPairGenerator;
import java.util.Base64;

// For the isolated identity.ps1 cluster only. The script captures both lines in memory.
class DemoProofKey {
    public static void main(String[] args) throws Exception {
        var key = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
        System.out.println(Base64.getEncoder().encodeToString(key.getPrivate().getEncoded()));
        System.out.println(Base64.getEncoder().encodeToString(key.getPublic().getEncoded()));
    }
}
