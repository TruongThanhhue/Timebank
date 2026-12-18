package vn.edu.timebank.identity.domain;

import java.nio.charset.StandardCharsets;
import vn.edu.timebank.shared.domain.DomainException;

/** Quy tắc mật khẩu: ít nhất 8 ký tự và tối đa 72 byte, có cả chữ và số. 72 byte là giới hạn của BCrypt. */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_BYTES = 72;

    private PasswordPolicy() {}

    public static void validate(String password) {
        if (password == null || password.codePointCount(0, password.length()) < MIN_LENGTH) {
            throw DomainException.invalid("WEAK_PASSWORD", "Mật khẩu phải có ít nhất 8 ký tự");
        }
        if (!fitsBcrypt(password)) {
            throw DomainException.invalid("WEAK_PASSWORD", "Mật khẩu quá dài (tối đa 72 byte)");
        }
        boolean letter = password.codePoints().anyMatch(Character::isLetter);
        boolean digit = password.codePoints().anyMatch(Character::isDigit);
        if (!letter || !digit) {
            throw DomainException.invalid("WEAK_PASSWORD", "Mật khẩu phải gồm cả chữ và số");
        }
    }

    public static boolean fitsBcrypt(String password) {
        return password != null && password.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES;
    }
}
