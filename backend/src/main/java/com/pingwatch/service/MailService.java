package com.pingwatch.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.*;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import org.slf4j.*;
import jakarta.mail.internet.MimeMessage;

@Service
public class MailService {
    private static final Logger log = LoggerFactory.getLogger(MailService.class);
    private final JavaMailSender sender;
    private final String from;

    public MailService(JavaMailSender sender, @Value("${pingwatch.mail-from}") String from) {
        this.sender = sender; this.from = from;
    }

    public void send(String to, String subject, String message) {
        try {
            MimeMessage mail = sender.createMimeMessage();
            var h = new MimeMessageHelper(mail, "UTF-8");
            h.setFrom(from);
            h.setTo(to);
            h.setSubject(subject);
            String text = HtmlUtils.htmlEscape(message);
            if (message.startsWith("Accept your invitation: ")) {
                String link = HtmlUtils.htmlEscape(message.substring("Accept your invitation: ".length()));
                text = "Accept your invitation: <a href=\"" + link + "\">" + link + "</a>";
            }
            h.setText("<html><body><p>" + text + "</p></body></html>", true);
            sender.send(mail);
        } catch (Exception e) {
            log.warn("Could not send PingWatch email");
        }
    }
}
