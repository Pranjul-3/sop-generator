package com.sopgenerator.users;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.Optional;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/**
 * Encrypts a temporary password so an admin can see it again until the user picks their own.
 * AES-256-GCM; the key is derived from the backend's Keycloak client secret, so only this
 * backend can read the stored value.
 */
@Component
public class TemporaryPasswordVault {

    private static final String PREFIX = "tmp1:";
    private static final String KEY_CONTEXT = "sop-generator/temporary-password/v1:";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;

    private final UsersProperties properties;
    private final SecureRandom random = new SecureRandom();

    public TemporaryPasswordVault(UsersProperties properties) {
        this.properties = properties;
    }

    public String seal(String password) {
        try {
            byte[] iv = new byte[IV_BYTES];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key(), new GCMParameterSpec(TAG_BITS, iv));
            byte[] encrypted = cipher.doFinal(password.getBytes(StandardCharsets.UTF_8));
            byte[] out = Arrays.copyOf(iv, IV_BYTES + encrypted.length);
            System.arraycopy(encrypted, 0, out, IV_BYTES, encrypted.length);
            return PREFIX + Base64.getEncoder().encodeToString(out);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Could not encrypt the temporary password", ex);
        }
    }

    /** The password, or empty when the value is missing, from another key, or not ours. */
    public Optional<String> open(String sealed) {
        if (sealed == null || !sealed.startsWith(PREFIX)) {
            return Optional.empty();
        }
        try {
            byte[] in = Base64.getDecoder().decode(sealed.substring(PREFIX.length()));
            if (in.length <= IV_BYTES) {
                return Optional.empty();
            }
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(TAG_BITS, in, 0, IV_BYTES));
            byte[] plain = cipher.doFinal(in, IV_BYTES, in.length - IV_BYTES);
            return Optional.of(new String(plain, StandardCharsets.UTF_8));
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    private SecretKeySpec key() throws GeneralSecurityException {
        String secret = properties.clientSecret() == null ? "" : properties.clientSecret();
        byte[] hash = MessageDigest.getInstance("SHA-256").digest((KEY_CONTEXT + secret).getBytes(StandardCharsets.UTF_8));
        return new SecretKeySpec(hash, "AES");
    }
}
