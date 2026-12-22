package vn.edu.timebank.verification.application.port.out;

public interface DocumentInspector {
    int validate(String mediaType, byte[] data);
    byte[] render(String mediaType, byte[] data, int page);
}
