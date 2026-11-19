package com.sopgenerator.api.error;

import java.util.Arrays;
import java.util.List;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.validation.FieldError;

/**
 * Turns Bean Validation failures into sentences a user can act on, for example
 * "SOP name must be at most 200 characters." instead of "size must be between 0 and 200".
 */
final class ValidationMessages {

    private ValidationMessages() {}

    /** One message for a failed constraint on `field`. */
    static String of(String field, MessageSourceResolvable error) {
        String label = FieldLabels.of(field);
        String constraint = constraintName(error);
        Object[] args = error.getArguments() == null ? new Object[0] : error.getArguments();
        return switch (constraint) {
            case "NotBlank", "NotNull", "NotEmpty" -> label + " is required.";
            case "Size" -> sizeMessage(label, number(args, 2), number(args, 1));
            case "Max" -> label + " must be at most " + number(args, 1) + ".";
            case "Min" -> label + " must be at least " + number(args, 1) + ".";
            case "Pattern" -> label + " contains characters that are not allowed.";
            case "Email" -> "Enter a valid email address.";
            case "typeMismatch" -> label + " has an invalid value.";
            default -> sentence(error.getDefaultMessage(), label);
        };
    }

    static String of(FieldError error) {
        return of(error.getField(), error);
    }

    /** Several messages as one detail line (the first few). */
    static String join(List<String> messages) {
        return messages.isEmpty() ? null : String.join(" ", messages.stream().distinct().limit(3).toList());
    }

    /** Size arguments are (field, max, min). */
    private static String sizeMessage(String label, long min, long max) {
        if (min > 0 && max < Integer.MAX_VALUE) {
            return label + " must be between " + min + " and " + max + " characters.";
        }
        return min > 0 ? label + " must be at least " + min + " characters." : label + " must be at most " + max + " characters.";
    }

    /** The constraint's simple name, e.g. "Size" (the last code is the bare annotation name). */
    private static String constraintName(MessageSourceResolvable error) {
        String[] codes = error.getCodes();
        if (codes == null || codes.length == 0) {
            return "";
        }
        return Arrays.stream(codes).reduce((first, second) -> second).orElse("");
    }

    private static long number(Object[] args, int index) {
        return index < args.length && args[index] instanceof Number n ? n.longValue() : 0;
    }

    /** A custom message (e.g. from @AssertTrue) as a sentence; falls back to "<label> is invalid." */
    private static String sentence(String message, String label) {
        if (message == null || message.isBlank()) {
            return label + " is invalid.";
        }
        String text = Character.toUpperCase(message.charAt(0)) + message.substring(1);
        return text.endsWith(".") ? text : text + ".";
    }
}
