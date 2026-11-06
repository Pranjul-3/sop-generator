package com.sopgenerator.users;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

/**
 * Generates easy-to-type temporary passwords such as {@code Kp7m-x2Qa-9vRt} that always meet
 * the login password policy: 14 characters with an uppercase letter, a lowercase letter, a
 * digit and a special character ({@code -}).
 */
@Component
public class TemporaryPasswordGenerator {

    // No look-alike characters (0/O, 1/l/I).
    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String LOWER = "abcdefghijkmnopqrstuvwxyz";
    private static final String DIGITS = "23456789";
    private static final String ALPHABET = UPPER + LOWER + DIGITS;
    private static final int GROUPS = 3;
    private static final int GROUP_LENGTH = 4;

    private final SecureRandom random = new SecureRandom();

    public String generate() {
        String password;
        do {
            password = candidate();
        } while (!meetsPolicy(password));
        return password;
    }

    static boolean meetsPolicy(String password) {
        return password.chars().anyMatch(c -> UPPER.indexOf(c) >= 0)
                && password.chars().anyMatch(c -> LOWER.indexOf(c) >= 0)
                && password.chars().anyMatch(c -> DIGITS.indexOf(c) >= 0)
                && password.indexOf('-') >= 0;
    }

    private String candidate() {
        StringBuilder password = new StringBuilder();
        for (int g = 0; g < GROUPS; g++) {
            if (g > 0) {
                password.append('-');
            }
            for (int i = 0; i < GROUP_LENGTH; i++) {
                password.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
            }
        }
        return password.toString();
    }
}
