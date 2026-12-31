package com.hotel.booking.service;

import com.hotel.booking.dto.ApiDtos.ForgotPasswordRequest;
import com.hotel.booking.dto.ApiDtos.ResetPasswordRequest;
import com.hotel.booking.model.PasswordResetToken;
import com.hotel.booking.model.UserAccount;
import com.hotel.booking.repository.PasswordResetTokenRepository;
import com.hotel.booking.repository.UserAccountRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class PasswordResetService {
    private static final String GENERIC_MESSAGE = "If an account exists for that email, password reset instructions will be sent.";

    private final PasswordResetTokenRepository tokens;
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final ObjectProvider<JavaMailSender> mailSenders;
    private final String senderAddress;
    private final String frontendUrl;
    private final String mailHost;
    private final SecureRandom secureRandom = new SecureRandom();

    public PasswordResetService(PasswordResetTokenRepository tokens, UserAccountRepository users,
                                PasswordEncoder passwordEncoder, ObjectProvider<JavaMailSender> mailSenders,
                                @Value("${app.mail.from:noreply@aurelia.example}") String senderAddress,
                                @Value("${app.frontend-url:http://localhost:5173}") String frontendUrl,
                                @Value("${spring.mail.host:}") String mailHost) {
        this.tokens = tokens;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.mailSenders = mailSenders;
        this.senderAddress = senderAddress;
        this.frontendUrl = frontendUrl;
        this.mailHost = mailHost;
    }

    @Transactional
    public String request(ForgotPasswordRequest request) {
        JavaMailSender mailSender = mailSenders.getIfAvailable();
        if (mailSender == null || mailHost.isBlank()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Password reset email is not configured");
        }
        UserAccount user = users.findByEmailIgnoreCase(request.email().trim().toLowerCase(Locale.ROOT)).orElse(null);
        if (user == null) {
            return GENERIC_MESSAGE;
        }
        byte[] random = new byte[32];
        secureRandom.nextBytes(random);
        String rawToken = HexFormat.of().formatHex(random);
        tokens.deleteByUserId(user.getId());
        tokens.save(new PasswordResetToken(user, hash(rawToken), LocalDateTime.now().plusMinutes(30)));
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(senderAddress);
        message.setTo(user.getEmail());
        message.setSubject("Reset your Aurelia account password");
        message.setText("Use this one-time link within 30 minutes to reset your password:\n\n"
                + frontendUrl + "/?token=" + rawToken + "\n\nIf you did not request this, you can ignore this message.");
        try {
            mailSender.send(message);
        } catch (MailException exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Password reset email could not be sent");
        }
        return GENERIC_MESSAGE;
    }

    @Transactional
    public void reset(ResetPasswordRequest request) {
        PasswordResetToken resetToken = tokens.findByTokenHashAndUsedAtIsNullAndExpiresAtAfter(
                        hash(request.token().trim()), LocalDateTime.now())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Reset token is invalid or expired"));
        UserAccount user = resetToken.getUser();
        user.changePassword(passwordEncoder.encode(request.password()));
        resetToken.markUsed();
    }

    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required by the runtime", exception);
        }
    }
}
