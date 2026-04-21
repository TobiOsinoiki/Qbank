package com.tobi.qbank.test;

import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.util.Properties;

public class EmailTest {
    
    private static final String HOST = "smtp.gmail.com";
    private static final String PORT = "587";
    private static final String USER = "rook6859@gmail.com";
    private static final String PASS = "ghmfhjotusrgbchw";
    
    public static void main(String[] args) {
        try {
            System.out.println("🧪 Java 21 + Gmail SSL Fix...");
            
            // ✅ JAVA 21 ULTIMATE SSL FIX
            System.setProperty("com.sun.net.ssl.checkRevocation", "false");
            System.setProperty("com.sun.security.enableAIAcaIssuer", "false");
            System.setProperty("trustSystemCacerts", "true");
            
            String otp = String.format("%06d", (int)(Math.random() * 1000000));
            sendEmail("rook6859@gmail.com", otp);
            
        } catch (Exception e) {
            System.err.println("❌ ERROR: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    public static void sendEmail(String to, String otp) throws MessagingException {
        Properties props = new Properties();
        props.put("mail.smtp.host", HOST);
        props.put("mail.smtp.port", PORT);
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.ssl.trust", "*");
        props.put("mail.smtp.ssl.protocols", "TLSv1.2,TLSv1.3");
        
        Session session = Session.getInstance(props,
            new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(USER, PASS);
                }
            });
        
        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(USER));
            message.setRecipients(Message.RecipientType.TO, 
                                InternetAddress.parse(to));
            message.setSubject("🧪 Your OTP Code");
            message.setText("Your One-Time Password is: \n\n🔐 " + otp + "\n\nThis code expires in 5 minutes.");
            
            Transport.send(message);
            System.out.println("✅ OTP '" + otp + "' sent successfully to " + to);
            
        } catch (MessagingException e) {
            System.err.println("❌ Send failed: " + e.getMessage());
            throw e;
        }
    }
}