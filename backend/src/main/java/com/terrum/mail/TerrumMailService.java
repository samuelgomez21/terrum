package com.terrum.mail;
import org.springframework.stereotype.Service;
@Service
public class TerrumMailService {
 private final EmailSender sender; private final TerrumMailProperties props;
 public TerrumMailService(EmailSender sender,TerrumMailProperties props){this.sender=sender;this.props=props;}
 public void sendTwoFactorCode(String to,String code,int minutes){ sender.send(to,"Código de acceso Terrum",layout("Código de acceso", "Tu código Terrum es <strong>"+code+"</strong>. Expira en "+minutes+" minutos. Si no fuiste tú, ignora este correo."));}
 public void sendPasswordReset(String to,String token){ String url=props.safeFrontendBaseUrl()+"/admin/reset-password?token="+token; sender.send(to,"Recuperar contraseña Terrum",layout("Recuperar contraseña", "Usa este enlace para definir una nueva contraseña: <a href='"+url+"'>Restablecer contraseña</a>. El enlace expira pronto y solo sirve una vez."));}
 public void sendInvitation(String to,String token){ String url=props.safeFrontendBaseUrl()+"/admin/invitacion?token="+token; sender.send(to,"Invitación al panel Terrum",layout("Invitación Terrum", "Te invitaron al panel administrativo de Terrum. Activa tu cuenta aquí: <a href='"+url+"'>Aceptar invitación</a>. El enlace expira y solo sirve una vez."));}
 public void sendPasswordChanged(String to){ sender.send(to,"Contraseña actualizada en Terrum",layout("Contraseña actualizada", "Confirmamos que la contraseña de tu cuenta Terrum fue cambiada. Si no fuiste tú, contacta al administrador de inmediato."));}
 private String layout(String title,String body){ return "<div style='font-family:Inter,Arial,sans-serif;background:#f5f1ea;padding:28px'><div style='max-width:560px;margin:auto;background:#fff;border-radius:18px;padding:28px;color:#21352b'><h1 style='margin:0 0 12px;color:#1f3b2d'>Terrum</h1><h2>"+title+"</h2><p style='line-height:1.6'>"+body+"</p><p style='font-size:12px;color:#69756d'>Terrum · Gestión inmobiliaria segura</p></div></div>";}
}
