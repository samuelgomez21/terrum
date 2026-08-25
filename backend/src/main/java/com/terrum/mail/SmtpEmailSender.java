package com.terrum.mail;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
@Service
@Profile("!test")
public class SmtpEmailSender implements EmailSender {
 private final JavaMailSender mailSender; private final TerrumMailProperties props;
 public SmtpEmailSender(JavaMailSender mailSender, TerrumMailProperties props){this.mailSender=mailSender;this.props=props;}
 public void send(String to,String subject,String htmlText){ try{ var msg=mailSender.createMimeMessage(); var helper=new MimeMessageHelper(msg, "UTF-8"); helper.setTo(to); helper.setFrom(props.safeFrom()); helper.setSubject(subject); helper.setText(htmlText, true); mailSender.send(msg);} catch(Exception e){ throw new IllegalStateException("No fue posible enviar el correo transaccional", e);} }
}
