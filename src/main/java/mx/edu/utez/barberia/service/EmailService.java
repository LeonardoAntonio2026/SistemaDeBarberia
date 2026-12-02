package mx.edu.utez.barberia.service;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import mx.edu.utez.barberia.config.AppConfig;

import java.util.Properties;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Envia correos por SMTP en segundo plano. Si smtp.user esta vacio no envia nada:
 * escribe el correo en el log de Tomcat (modo desarrollo).
 */
public final class EmailService {

    private static final Logger LOG = Logger.getLogger(EmailService.class.getName());
    private static final ExecutorService HILOS = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "barberia-correo");
        t.setDaemon(true);
        return t;
    });

    private EmailService() {
    }

    public static void enviar(String para, String asunto, String titulo, String parrafo, String enlace, String boton) {
        String html = plantilla(titulo, parrafo, enlace, boton);
        String usuario = AppConfig.get("smtp.user", null);
        if (usuario == null) {
            LOG.info("[CORREO SIMULADO] Para: " + para + " | Asunto: " + asunto + " | Enlace: " + enlace);
            return;
        }
        HILOS.submit(() -> {
            try {
                Properties props = new Properties();
                props.put("mail.smtp.auth", "true");
                props.put("mail.smtp.starttls.enable", "true");
                props.put("mail.smtp.host", AppConfig.get("smtp.host", "smtp.gmail.com"));
                props.put("mail.smtp.port", AppConfig.get("smtp.port", "587"));
                String pass = AppConfig.get("smtp.pass", "");
                Session session = Session.getInstance(props, new Authenticator() {
                    @Override
                    protected PasswordAuthentication getPasswordAuthentication() {
                        return new PasswordAuthentication(usuario, pass);
                    }
                });
                MimeMessage msg = new MimeMessage(session);
                msg.setFrom(new InternetAddress(AppConfig.get("smtp.from", usuario), AppConfig.nombreApp(), "UTF-8"));
                msg.setRecipients(Message.RecipientType.TO, InternetAddress.parse(para));
                msg.setSubject(asunto, "UTF-8");
                msg.setContent(html, "text/html; charset=UTF-8");
                Transport.send(msg);
            } catch (Exception e) {
                LOG.log(Level.WARNING, "No se pudo enviar el correo a " + para, e);
            }
        });
    }

    private static String plantilla(String titulo, String parrafo, String enlace, String boton) {
        return "<div style=\"font-family:Arial,sans-serif;max-width:520px;margin:auto;padding:24px;"
                + "border:1px solid #e7e0d6;border-radius:12px\">"
                + "<h2 style=\"color:#1f1b16;margin-top:0\">" + escapar(AppConfig.nombreApp()) + "</h2>"
                + "<h3 style=\"color:#1f1b16\">" + escapar(titulo) + "</h3>"
                + "<p style=\"color:#4a4239;line-height:1.5\">" + escapar(parrafo) + "</p>"
                + "<p><a href=\"" + escapar(enlace) + "\" style=\"display:inline-block;background:#a8642a;color:#fff;"
                + "padding:12px 20px;border-radius:8px;text-decoration:none\">" + escapar(boton) + "</a></p>"
                + "<p style=\"color:#8a8076;font-size:12px\">Si no solicitaste esto, ignora este correo.</p></div>";
    }

    private static String escapar(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    public static void cerrar() {
        HILOS.shutdownNow();
    }
}
