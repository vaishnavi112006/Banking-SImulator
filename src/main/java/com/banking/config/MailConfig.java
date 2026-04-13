package com.banking.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import java.util.Properties;

@Configuration
public class MailConfig {

    @Value("${spring.mail.host:smtp.gmail.com}")       private String host;
    @Value("${spring.mail.port:587}")                  private int port;
    @Value("${spring.mail.username:placeholder@gmail.com}") private String username;
    @Value("${spring.mail.password:placeholder}")      private String password;
    @Value("${banking.alert.email-enabled:false}")     private boolean emailEnabled;

    @Bean
    public JavaMailSender javaMailSender() {
        JavaMailSenderImpl ms = new JavaMailSenderImpl();
        if (emailEnabled) {
            ms.setHost(host); ms.setPort(port);
            ms.setUsername(username); ms.setPassword(password);
            Properties p = ms.getJavaMailProperties();
            p.put("mail.transport.protocol","smtp");
            p.put("mail.smtp.auth","true");
            p.put("mail.smtp.starttls.enable","true");
        }
        return ms;
    }
}
