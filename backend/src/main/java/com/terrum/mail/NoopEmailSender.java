package com.terrum.mail;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
@Service @Profile("test")
public class NoopEmailSender implements EmailSender { public void send(String to, String subject, String htmlText) { } }
