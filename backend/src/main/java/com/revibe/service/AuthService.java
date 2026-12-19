package com.revibe.service;

import com.revibe.dto.AuthDtos.LoginRequest;
import com.revibe.dto.AuthDtos.RegisterRequest;
import com.revibe.entity.User;
import com.revibe.enums.NotificationType;
import com.revibe.enums.OtpChannel;
import com.revibe.enums.Role;
import com.revibe.exception.BadRequestException;
import com.revibe.exception.ConflictException;
import com.revibe.exception.ForbiddenException;
import com.revibe.exception.ResourceNotFoundException;
import com.revibe.exception.VerificationRequiredException;
import com.revibe.otp.OtpService;
import com.revibe.repository.UserRepository;
import com.revibe.security.UserPrincipal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final NotificationService notifications;
    private final OtpService otpService;
    private final boolean phoneVerificationEnabled;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, NotificationService notifications,
                       OtpService otpService,
                       @Value("${app.otp.phone-verification-enabled:false}") boolean phoneVerificationEnabled) {
        this.phoneVerificationEnabled = phoneVerificationEnabled;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.notifications = notifications;
        this.otpService = otpService;
    }

    /**
     * Creates an account that is NOT verified yet and sends one code to the email and one to the phone.
     * Everyone who registers is a normal USER (the role is never read from the request).
     * If a sign-up with this email was started but never finished, the person may start again; nothing from the old
     * attempt is trusted (both "verified" flags are reset).
     */
    @Transactional
    public User register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        boolean phoneBlank = req.phone() == null || req.phone().isBlank();
        if (phoneVerificationEnabled && phoneBlank) {
            throw new BadRequestException("Mobile number is required.");
        }
        String phone = phoneBlank ? null : normalizePhone(req.phone());

        User user = userRepository.findByEmailIgnoreCase(email).orElse(null);
        if (user != null) {
            boolean finished = user.isEmailVerified() && (user.isPhoneVerified() || !phoneVerificationEnabled);
            if (finished || user.getRole() != Role.USER || !user.isEnabled()) {
                throw new ConflictException("An account with this email already exists.");
            }
        } else {
            user = new User();
            user.setEmail(email);
            user.setRole(Role.USER);
        }
        if (phoneVerificationEnabled && userRepository.existsByPhoneAndPhoneVerifiedTrueAndIdNot(phone, user.getId() == null ? -1L : user.getId())) {
            throw new ConflictException("This mobile number is already registered with another account.");
        }
        user.setFullName(req.fullName().trim());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setPhone(phone);
        user.setCity(blankToNull(req.city()));
        user.setEmailVerified(false);
        // With SMS verification switched off the phone counts as "nothing to verify", so only the email code is needed.
        user.setPhoneVerified(!phoneVerificationEnabled);
        user = userRepository.save(user);

        otpService.send(user, OtpChannel.EMAIL);
        if (phoneVerificationEnabled) {
            otpService.send(user, OtpChannel.PHONE);
        }
        return user;
    }

    /** What a verification attempt achieved. "completed" is true only on the request that verified the LAST missing part. */
    public record VerificationOutcome(User user, boolean completed) {
    }

    /**
     * Checks a code for one channel. noRollbackFor keeps the "wrong guess" counter even though a 400 is thrown.
     * The user is only logged in by the request that really entered a correct code, never because everything was
     * already verified earlier.
     */
    @Transactional(noRollbackFor = BadRequestException.class)
    public VerificationOutcome verify(String email, OtpChannel channel, String code) {
        User user = userRepository.findByEmailIgnoreCase(email.trim().toLowerCase())
                .orElseThrow(() -> new BadRequestException("This code is not valid. Please request a new one."));
        if (!user.isEnabled()) {
            throw new ForbiddenException("This account has been disabled. Please contact support.");
        }
        boolean alreadyDone = channel == OtpChannel.EMAIL ? user.isEmailVerified() : user.isPhoneVerified();
        if (alreadyDone) {
            return new VerificationOutcome(user, false);
        }
        otpService.verify(user, channel, code.trim());
        if (channel == OtpChannel.EMAIL) {
            user.setEmailVerified(true);
        } else {
            user.setPhoneVerified(true);
        }
        boolean completed = user.isEmailVerified() && (user.isPhoneVerified() || !phoneVerificationEnabled);
        if (completed) {
            notifications.send(user.getId(), NotificationType.WELCOME, "Welcome to ReVibe",
                    "Your account is verified and ready. Browse items, save favourites or list something you want to sell.",
                    "/explore");
        }
        return new VerificationOutcome(user, completed);
    }

    /** Sends a fresh code. Unknown emails and already verified channels are ignored silently (no account guessing). */
    @Transactional
    public void resendOtp(String email, OtpChannel channel) {
        userRepository.findByEmailIgnoreCase(email.trim().toLowerCase()).ifPresent(user -> {
            boolean alreadyDone = channel == OtpChannel.EMAIL ? user.isEmailVerified() : user.isPhoneVerified();
            if (!alreadyDone && user.isEnabled()) {
                otpService.send(user, channel);
            }
        });
    }

    /** Throws BadCredentialsException (-> 401) for a wrong email or password. */
    public UserPrincipal login(LoginRequest req) {
        var auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.email().trim().toLowerCase(), req.password()));
        UserPrincipal principal = (UserPrincipal) auth.getPrincipal();
        User user = getById(principal.getId());
        if (!user.isEmailVerified() || (phoneVerificationEnabled && !user.isPhoneVerified())) {
            throw new VerificationRequiredException(phoneVerificationEnabled ? "Please verify your email and phone number to continue." : "Please verify your email to continue.");
        }
        return principal;
    }

    @Transactional(readOnly = true)
    public User getById(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }

    static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    /** "98765 43210", "+91 98765-43210" or "09876543210" all become +919876543210. */
    public static String normalizePhone(String raw) {
        String digits = raw == null ? "" : raw.replaceAll("\\D", "");
        if (digits.length() == 12 && digits.startsWith("91")) {
            digits = digits.substring(2);
        } else if (digits.length() == 11 && digits.startsWith("0")) {
            digits = digits.substring(1);
        }
        if (!digits.matches("[6-9]\\d{9}")) {
            throw new BadRequestException("Enter a valid 10-digit Indian mobile number.");
        }
        return "+91" + digits;
    }

    /** Used to compare two phone numbers that were typed in different formats. */
    static String last10Digits(String raw) {
        String digits = raw == null ? "" : raw.replaceAll("\\D", "");
        return digits.length() <= 10 ? digits : digits.substring(digits.length() - 10);
    }
}
