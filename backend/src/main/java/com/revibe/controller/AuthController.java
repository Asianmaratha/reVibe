package com.revibe.controller;

import com.revibe.dto.AuthDtos.AuthResponse;
import com.revibe.dto.AuthDtos.LoginRequest;
import com.revibe.dto.AuthDtos.RegisterRequest;
import com.revibe.dto.AuthDtos.RegistrationResponse;
import com.revibe.dto.AuthDtos.ResendOtpRequest;
import com.revibe.dto.AuthDtos.UserResponse;
import com.revibe.dto.AuthDtos.VerificationResponse;
import com.revibe.dto.AuthDtos.VerifyOtpRequest;
import com.revibe.entity.User;
import com.revibe.enums.OtpChannel;
import com.revibe.mapper.UserMapper;
import com.revibe.otp.Masking;
import com.revibe.otp.RateLimiter;
import com.revibe.security.AuthCookieService;
import com.revibe.security.JwtService;
import com.revibe.security.UserPrincipal;
import com.revibe.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtService jwtService;
    private final AuthCookieService cookieService;
    private final RateLimiter rateLimiter;
    private final boolean returnTokenInBody;
    private final int maxRequestsPerIpPerHour;

    public AuthController(AuthService authService, JwtService jwtService, AuthCookieService cookieService,
                          RateLimiter rateLimiter,
                          @Value("${app.auth.return-token-in-body:false}") boolean returnTokenInBody,
                          @Value("${app.otp.max-requests-per-ip-per-hour:20}") int maxRequestsPerIpPerHour) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.cookieService = cookieService;
        this.rateLimiter = rateLimiter;
        this.returnTokenInBody = returnTokenInBody;
        this.maxRequestsPerIpPerHour = maxRequestsPerIpPerHour;
    }

    /** Creates an unverified account and sends the email code and the SMS code. The user is NOT logged in yet. */
    @PostMapping("/register")
    public ResponseEntity<RegistrationResponse> register(@Valid @RequestBody RegisterRequest req,
                                                         HttpServletRequest http) {
        rateLimiter.check("register:" + http.getRemoteAddr(), maxRequestsPerIpPerHour, Duration.ofHours(1));
        User user = authService.register(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(new RegistrationResponse(true, user.getEmail(),
                Masking.email(user.getEmail()), user.isPhoneVerified() ? null : Masking.phone(user.getPhone())));
    }

    @PostMapping("/verify-email")
    public ResponseEntity<VerificationResponse> verifyEmail(@Valid @RequestBody VerifyOtpRequest req) {
        return verify(req, OtpChannel.EMAIL);
    }

    @PostMapping("/verify-phone")
    public ResponseEntity<VerificationResponse> verifyPhone(@Valid @RequestBody VerifyOtpRequest req) {
        return verify(req, OtpChannel.PHONE);
    }

    /** Always answers 204, so nobody can use it to find out which emails have accounts. */
    @PostMapping("/resend-otp")
    public ResponseEntity<Void> resendOtp(@Valid @RequestBody ResendOtpRequest req, HttpServletRequest http) {
        rateLimiter.check("resend:" + http.getRemoteAddr(), maxRequestsPerIpPerHour, Duration.ofHours(1));
        authService.resendOtp(req.email(), req.channel());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest req) {
        UserPrincipal principal = authService.login(req);
        User user = authService.getById(principal.getId());
        return respond(HttpStatus.OK, principal, user);
    }

    /** Clears the cookie. CSRF-protected like every other POST. */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookieService.clear().toString())
                .build();
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal UserPrincipal me) {
        return UserMapper.toResponse(authService.getById(me.getId()));
    }

    /** Lets the React app get the XSRF-TOKEN cookie before the first POST. */
    @GetMapping("/csrf")
    public ResponseEntity<Void> csrf() {
        return ResponseEntity.noContent().build();
    }

    /** The request that verifies the last missing part also logs the user in (cookie). */
    private ResponseEntity<VerificationResponse> verify(VerifyOtpRequest req, OtpChannel channel) {
        AuthService.VerificationOutcome outcome = authService.verify(req.email(), channel, req.otp());
        User user = outcome.user();
        if (!outcome.completed()) {
            return ResponseEntity.ok(new VerificationResponse(user.isEmailVerified(), user.isPhoneVerified(),
                    false, null, null));
        }
        String token = jwtService.generateToken(new UserPrincipal(user));
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookieService.create(token, jwtService.getExpiration()).toString())
                .body(new VerificationResponse(true, true, true, UserMapper.toResponse(user),
                        returnTokenInBody ? token : null));
    }

    private ResponseEntity<AuthResponse> respond(HttpStatus status, UserPrincipal principal, User user) {
        String token = jwtService.generateToken(principal);
        return ResponseEntity.status(status)
                .header(HttpHeaders.SET_COOKIE, cookieService.create(token, jwtService.getExpiration()).toString())
                .body(new AuthResponse(UserMapper.toResponse(user), returnTokenInBody ? token : null));
    }
}
