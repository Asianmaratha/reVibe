package com.revibe.otp;

import com.revibe.entity.OtpCode;
import com.revibe.entity.User;
import com.revibe.enums.OtpChannel;
import com.revibe.exception.BadRequestException;
import com.revibe.exception.TooManyRequestsException;
import com.revibe.repository.OtpCodeRepository;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates, sends and checks 6-digit one-time codes.
 *  - The code comes from SecureRandom and is stored only as an HMAC hash (a leaked database does not leak codes).
 *  - A code expires after a few minutes, allows only a few wrong guesses, and can be used once.
 *  - Asking for a new code has a cooldown and an hourly limit, per user and also per phone number.
 */
@Service
@Transactional(readOnly = true)
public class OtpService {

    private final OtpCodeRepository otpRepository;
    private final EmailSender emailSender;
    private final SmsSender smsSender;
    private final byte[] secret;
    private final int expiryMinutes;
    private final int maxAttempts;
    private final int cooldownSeconds;
    private final int maxSendsPerHour;
    private final SecureRandom random = new SecureRandom();

    public OtpService(OtpCodeRepository otpRepository, EmailSender emailSender, SmsSender smsSender,
                      @Value("${app.jwt.secret}") String secret,
                      @Value("${app.otp.expiry-minutes:10}") int expiryMinutes,
                      @Value("${app.otp.max-attempts:5}") int maxAttempts,
                      @Value("${app.otp.resend-cooldown-seconds:60}") int cooldownSeconds,
                      @Value("${app.otp.max-sends-per-hour:5}") int maxSendsPerHour) {
        this.otpRepository = otpRepository;
        this.emailSender = emailSender;
        this.smsSender = smsSender;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.expiryMinutes = expiryMinutes;
        this.maxAttempts = maxAttempts;
        this.cooldownSeconds = cooldownSeconds;
        this.maxSendsPerHour = maxSendsPerHour;
    }

    /**
     * Makes a new code and delivers it. If delivery fails the exception rolls the whole transaction back, so a code the
     * user never received is not counted against the limits.
     */
    @Transactional
    public void send(User user, OtpChannel channel) {
        LocalDateTime now = LocalDateTime.now();

        otpRepository.findFirstByUserIdAndChannelOrderByCreatedAtDescIdDesc(user.getId(), channel).ifPresent(last -> {
            long waited = Duration.between(last.getCreatedAt(), now).getSeconds();
            if (waited < cooldownSeconds) {
                throw new TooManyRequestsException("Please wait " + (cooldownSeconds - waited)
                        + " seconds before asking for a new code.");
            }
        });
        LocalDateTime hourAgo = now.minusHours(1);
        if (otpRepository.countByUserIdAndChannelAndCreatedAtAfter(user.getId(), channel, hourAgo) >= maxSendsPerHour) {
            throw new TooManyRequestsException("Too many codes were requested. Please try again in an hour.");
        }
        if (channel == OtpChannel.PHONE && otpRepository.countByUser_PhoneAndChannelAndCreatedAtAfter(
                user.getPhone(), channel, hourAgo) >= maxSendsPerHour) {
            throw new TooManyRequestsException("Too many codes were sent to this phone number. Please try again in an hour.");
        }

        otpRepository.invalidateActive(user.getId(), channel);
        String code = String.format("%06d", random.nextInt(1_000_000));
        OtpCode otp = new OtpCode();
        otp.setUser(user);
        otp.setChannel(channel);
        otp.setCodeHash(hash(user.getId(), channel, code));
        otp.setExpiresAt(now.plusMinutes(expiryMinutes));
        otpRepository.save(otp);

        deliver(user, channel, code);
        otpRepository.deleteOlderThan(user.getId(), now.minusDays(1));
    }

    /**
     * Checks a code. A wrong guess is counted and kept (noRollbackFor), then the caller gets a 400.
     * The caller must also keep the wrong-guess counter, see AuthService.verify.
     */
    @Transactional(noRollbackFor = BadRequestException.class)
    public void verify(User user, OtpChannel channel, String code) {
        OtpCode otp = otpRepository.findFirstByUserIdAndChannelOrderByCreatedAtDescIdDesc(user.getId(), channel)
                .filter(o -> !o.isUsed())
                .orElseThrow(() -> new BadRequestException("This code is no longer valid. Please request a new one."));
        if (otp.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("This code has expired. Please request a new one.");
        }
        if (otp.getAttempts() >= maxAttempts) {
            throw new BadRequestException("Too many wrong attempts. Please request a new code.");
        }
        boolean matches = MessageDigest.isEqual(
                hash(user.getId(), channel, code).getBytes(StandardCharsets.UTF_8),
                otp.getCodeHash().getBytes(StandardCharsets.UTF_8));
        if (!matches) {
            otp.setAttempts(otp.getAttempts() + 1);
            int left = maxAttempts - otp.getAttempts();
            throw new BadRequestException(left > 0
                    ? "Incorrect code. " + left + (left == 1 ? " try" : " tries") + " left."
                    : "Too many wrong attempts. Please request a new code.");
        }
        otp.setUsed(true);
    }

    private void deliver(User user, OtpChannel channel, String code) {
        if (channel == OtpChannel.EMAIL) {
            String firstName = user.getFullName().trim().split("\\s+")[0];
            emailSender.send(user.getEmail(), "Your ReVibe verification code",
                    "Hi " + firstName + ",\n\nYour ReVibe verification code is " + code + ".\n"
                            + "It expires in " + expiryMinutes + " minutes. Never share this code with anyone.\n\n"
                            + "If you did not try to create a ReVibe account, you can ignore this email.");
        } else {
            smsSender.send(user.getPhone(), "ReVibe: " + code + " is your verification code. It expires in "
                    + expiryMinutes + " minutes. Never share it with anyone.");
        }
    }

    private String hash(Long userId, OtpChannel channel, String code) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            byte[] out = mac.doFinal((userId + ":" + channel + ":" + code).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(out);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("HMAC-SHA256 is not available", e);
        }
    }
}
