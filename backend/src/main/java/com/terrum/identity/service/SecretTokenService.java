package com.terrum.identity.service;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.Base64;
import org.springframework.stereotype.Service;
@Service public class SecretTokenService {
 private final SecureRandom random=new SecureRandom();
 public String numericCode(int digits){ int bound=(int)Math.pow(10,digits); return String.format("%0"+digits+"d", random.nextInt(bound));}
 public String urlToken(){ byte[] b=new byte[32]; random.nextBytes(b); return Base64.getUrlEncoder().withoutPadding().encodeToString(b);}
 public String sha256(String raw){ try{ MessageDigest md=MessageDigest.getInstance("SHA-256"); return Base64.getUrlEncoder().withoutPadding().encodeToString(md.digest(raw.getBytes(StandardCharsets.UTF_8))); }catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);} }
}
