
package com.tobi.qbank.controller;

import com.tobi.qbank.entity.User;
import com.tobi.qbank.service.OtpService;
import com.tobi.qbank.service.UserService;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class AuthController {

    @Autowired
    private UserService userService;

    @Autowired
    private OtpService otpService;

    @Autowired
    private JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> body) {
        String fullName = body.get("fullName");
        String email = body.get("email");
        String password = body.get("password");

        if (fullName == null || fullName.isBlank() ||
            email == null || email.isBlank() ||
            password == null || password.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "All fields are required."));
        }

        if (userService.emailExists(email)) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Email already registered."));
        }

        // Save user but don't activate yet
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPassword(password);
        userService.saveUser(user);

        // Send OTP
        try {
            sendOtpEmail(email);
            return ResponseEntity.ok(Map.of("message", "Registration successful. Please check your email for OTP."));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "Registration failed. Could not send OTP."));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        String password = body.get("password");

        Optional<User> optionalUser = userService.findByEmail(email);
        if (optionalUser.isEmpty() ||
            !userService.checkPassword(password, optionalUser.get().getPassword())) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "Invalid email or password."));
        }

        User user = optionalUser.get();
        
        if (!user.isEmailVerified()) {
            try {
                sendOtpEmail(email);  // Send OTP
                return ResponseEntity.ok(Map.of(
                    "requiresOtp", true,
                    "message", "Please verify your email with OTP first.",
                    "user", Map.of("id", user.getId(), "fullName", user.getFullName(), "email", user.getEmail())
                ));
            } catch (Exception e) {
                return ResponseEntity.status(500).body(Map.of("message", "Failed to send verification OTP."));
            }
        }
        
        
        String token = UUID.randomUUID().toString();

        return ResponseEntity.ok(Map.of(
                "token", token,
                "user", Map.of(
                        "id", user.getId(),
                        "fullName", user.getFullName(),
                        "email", user.getEmail()
                )
        ));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        
        if (email == null || email.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Email is required."));
        }

        Optional<User> optionalUser = userService.findByEmail(email);
        if (optionalUser.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Email not found."));
        }

        try {
            sendOtpEmail(email);
            return ResponseEntity.ok(Map.of("message", "OTP sent successfully to your email."));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "Failed to send OTP."));
        }
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtp(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        String otp = body.get("otp");

        if (email == null || email.isBlank() || otp == null || otp.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Email and OTP are required."));
        }

        if (otpService.verifyOtp(email, otp)) {
            Optional<User> optionalUser = userService.findByEmail(email);
            if (optionalUser.isPresent()) {
                User user = optionalUser.get();
                user.setEmailVerified(true);
                userService.saveUser(user);  
            }
        	
        	
        	
            return ResponseEntity.ok(Map.of("message", "OTP verified successfully."));
        } else {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Invalid or expired OTP."));
        }
    }

    private void sendOtpEmail(String email) {
        String otp = otpService.generateOtp();
        otpService.saveOtp(email, otp);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("rook6859@gmail.com");  // ✅ Hardcode (your working email)
        message.setTo(email);
        message.setSubject("🔐 QBank OTP");
        message.setText("Your OTP: " + otp + "\nValid for 10 minutes.");
        
        try {
            mailSender.send(message);
            System.out.println("✅ EMAIL SENT: " + otp + " to " + email);  // Debug
        } catch (Exception e) {
            System.err.println("❌ EMAIL FAILED: " + e.getMessage());  // Debug
            throw new RuntimeException("Email failed: " + e.getMessage(), e);
        }
    }
    @PostMapping("/resend-otp")
    public ResponseEntity<?> resendOtp(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        
        if (email == null || email.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Email is required."));
        }

        Optional<User> optionalUser = userService.findByEmail(email);
        if (optionalUser.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "Email not found."));
        }

        try {
            sendOtpEmail(email);
            return ResponseEntity.ok(Map.of("message", "New OTP sent successfully."));
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "Failed to send OTP."));
        }
    }
    
    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody Map<String, String> body) {
        String email       = body.get("email");
        String newPassword = body.get("newPassword");

        if (email == null || newPassword == null || newPassword.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Email and new password are required."));
        }

        Optional<User> opt = userService.findByEmail(email);
        if (opt.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Email not found."));
        }

        User user = opt.get();
        user.setPassword(newPassword);
        userService.updateUser(user, true);
        return ResponseEntity.ok(Map.of("message", "Password reset successfully."));
    }   
    
}