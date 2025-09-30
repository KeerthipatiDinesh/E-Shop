package com.authservice.service;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;

@Service
public class SmtpService {

    @Autowired
    private JavaMailSender mailSender;
    
    private static final Logger log = LoggerFactory.getLogger(LoginService.class);


    public void sendOtp(String toEmail, String otp) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true);

            helper.setFrom("yourgmail@gmail.com"); // must match spring.mail.username
            helper.setTo(toEmail);
            helper.setSubject("🔐 OTP Verification - E-Shop");

            // Build HTML email
            String htmlContent = """
                <html>
                  <body style="font-family: Arial, sans-serif; line-height: 1.5;">
                    <h2 style="color: #2E86C1;">Your OTP Code</h2>
                    <p>Hello,</p>
                    <p>Your one-time password is: 
                      <b style="color: #E74C3C; font-size: 18px;">%s</b>
                    </p>
                    <p>This code is valid for <b>5 minutes</b>.</p>
                    <hr style="margin-top:20px; margin-bottom:20px;">
                    <p style="font-size: 12px; color: #555;">
                      If you didn’t request this, you can safely ignore this email.
                    </p>
                  </body>
                </html>
                """.formatted(otp);

            helper.setText(htmlContent, true); // true → send as HTML

            // Log preview before sending
            System.out.println("📧 Sending OTP Email:");
            System.out.println("To: " + toEmail);
//            System.out.println("Subject: " + helper.getMimeMessage().getSubject());
//            System.out.println("Body (HTML):\n" + htmlContent);

            mailSender.send(mimeMessage);
            System.out.println("✅ OTP email sent successfully!");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    public void sendResetOtp(String toEmail, String otp) throws Exception {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true);

            helper.setFrom("yourgmail@gmail.com"); // must match spring.mail.username
            helper.setTo(toEmail);
            helper.setSubject("🔑 Password Reset OTP - E-Shop");

            String htmlContent = """
                <html>
                  <body style="font-family: Arial, sans-serif; line-height: 1.5;">
                    <h2 style="color: #C0392B;">Password Reset Request</h2>
                    <p>Hello,</p>
                    <p>You requested to reset your password. Use the OTP below to proceed:</p>
                    <p><b style="color: #E74C3C; font-size: 18px;">%s</b></p>
                    <p>This code is valid for <b>10 minutes</b>.</p>
                    <hr style="margin-top:20px; margin-bottom:20px;">
                    <p style="font-size: 12px; color: #555;">
                      If you didn’t request a password reset, you can safely ignore this email.
                    </p>
                  </body>
                </html>
                """.formatted(otp);

            helper.setText(htmlContent, true); // send as HTML

            // Log preview before sending
            log.debug("📧 Sending Password Reset OTP Email to {}", toEmail);

            mailSender.send(mimeMessage);
            log.info("✅ Password Reset OTP email sent successfully to {}", toEmail);

        } catch (Exception e) {
            log.error("Failed to send Password Reset OTP email to {}: {}", toEmail, e.getMessage(), e);
            throw e;
        }
    }

}
