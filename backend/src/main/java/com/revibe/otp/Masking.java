package com.revibe.otp;

/** Hides most of an email or phone number, so API responses and logs do not leak them. */
public final class Masking {

    private Masking() {
    }

    public static String email(String email) {
        if (email == null) {
            return "***";
        }
        int at = email.indexOf('@');
        if (at < 1) {
            return "***";
        }
        return email.charAt(0) + "***" + email.substring(at);
    }

    public static String phone(String phone) {
        if (phone == null) {
            return "******";
        }
        String digits = phone.replaceAll("\\D", "");
        String last4 = digits.length() >= 4 ? digits.substring(digits.length() - 4) : "";
        String prefix = phone.startsWith("+91") ? "+91 " : "";
        return prefix + "******" + last4;
    }
}
