package cbsp.lab10;

import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class PayloadProtection {
    static final int NONCE_BYTES = 12;
    static final int TAG_BITS = 128;
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";

    private PayloadProtection() { }

    static byte[] protect(String text, SecretKey key) throws GeneralSecurityException {
        // TODO (Task 8): encrypt UTF-8 and return the generated nonce followed by the ciphertext and tag.
        throw new UnsupportedOperationException("TODO (Task 8): encrypt UTF-8 and return the generated nonce followed by the ciphertext and tag.");
    }

    static String recover(byte[] payload, SecretKey key)
            throws GeneralSecurityException, CharacterCodingException {
        // TODO (Task 8): read the nonce, authenticate and decrypt the remaining bytes, then decode UTF-8.
        throw new UnsupportedOperationException("TODO (Task 8): read the nonce, authenticate and decrypt the remaining bytes, then decode UTF-8.");
    }
}
