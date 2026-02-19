package com.sumit.bulkemail;

import jakarta.activation.DataHandler;
import jakarta.activation.DataSource;
import jakarta.activation.FileDataSource;
import jakarta.mail.Authenticator;
import jakarta.mail.BodyPart;
import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

public class BulkEmailSender {
    private static final String SUCCESS_CSV_FILE = "successful_emails.csv";
    private final String smtpHost;
    private final int smtpPort;
    private final String smtpUser;
    private final String smtpPass;
    private final String fromEmail;
    private final String fromName;
    private final long delayMs;
    private final File resumeAttachment;
    private final Map<String, String> dotenv;

    public BulkEmailSender() {
        this.dotenv = loadDotEnv(".env");
        this.smtpHost = getRequiredConfigValue("SMTP_HOST");
        this.smtpPort = Integer.parseInt(getConfigValueOrDefault("SMTP_PORT", "587"));
        this.smtpUser = getRequiredConfigValue("SMTP_USER");
        this.smtpPass = getRequiredConfigValue("SMTP_PASS");
        this.fromEmail = getConfigValueOrDefault("FROM_EMAIL", smtpUser);
        this.fromName = getConfigValueOrDefault("FROM_NAME", "Sumit Sapkota");
        this.delayMs = Long.parseLong(getConfigValueOrDefault("DELAY_MS", "45000"));
        this.resumeAttachment = new File("resume.pdf");

        if (!resumeAttachment.exists() || !resumeAttachment.isFile()) {
            throw new IllegalStateException("Attachment file not found: " + resumeAttachment.getPath());
        }
    }

    public List<String> readEmailsFromCsv(String filePath) throws IOException {
        List<String> emails = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] columns = line.split(",");
                for (String raw : columns) {
                    String email = raw.trim();
                    if (email.isEmpty() || email.equalsIgnoreCase("email")) {
                        continue;
                    }

                    if (isValidEmail(email)) {
                        emails.add(email);
                    } else {
                        System.out.println("Skipping invalid email: " + email);
                    }
                }
            }
        }

        return emails;
    }

    public void sendBulkEmail(List<String> emails, String subject, String bodyTemplate) throws Exception {
        Session session = createSession();
        int sent = 0;
        List<String> successfulEmails = new ArrayList<>();

        for (int i = 0; i < emails.size(); i++) {
            String to = emails.get(i);
            try {
                String body = bodyTemplate.replace("{{email}}", to);
                sendSingleEmail(session, to, subject, body);
                sent++;
                successfulEmails.add(to);
                System.out.println("Sent to: " + to);
            } catch (Exception ex) {
                System.out.println("Failed for " + to + ": " + ex.getMessage());
            }

            if (i < emails.size() - 1) {
                Thread.sleep(delayMs);
            }
        }

        writeSuccessfulEmailsCsv(successfulEmails, SUCCESS_CSV_FILE);
        System.out.println("Success list saved to: " + SUCCESS_CSV_FILE);
        System.out.println("Bulk send complete. Sent " + sent + " of " + emails.size() + " emails.");
    }

    public static Map<String, String> getLoadedDotEnv() {
        return new TreeMap<>(loadDotEnv(".env"));
    }

    private Session createSession() {
        Properties props = new Properties();
        props.put("mail.smtp.host", smtpHost);
        props.put("mail.smtp.port", String.valueOf(smtpPort));
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");

        return Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(smtpUser, smtpPass);
            }
        });
    }

    private void sendSingleEmail(Session session, String to, String subject, String body) throws Exception {
        Message message = new MimeMessage(session);
        message.setFrom(new InternetAddress(fromEmail, fromName));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
        message.setSubject(subject);

        MimeBodyPart textPart = new MimeBodyPart();
        textPart.setContent(body, "text/html; charset=UTF-8");

        BodyPart attachmentPart = new MimeBodyPart();
        DataSource source = new FileDataSource(resumeAttachment);
        attachmentPart.setDataHandler(new DataHandler(source));
        attachmentPart.setFileName(resumeAttachment.getName());

        Multipart multipart = new MimeMultipart();
        multipart.addBodyPart(textPart);
        multipart.addBodyPart(attachmentPart);

        message.setContent(multipart);
        Transport.send(message);
    }

    private static boolean isValidEmail(String email) {
        try {
            InternetAddress addr = new InternetAddress(email);
            addr.validate();
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private String getRequiredConfigValue(String key) {
        String v = getConfigValue(key);
        if (v == null || v.isEmpty()) {
            throw new IllegalStateException("Missing env var: " + key);
        }
        return v;
    }

    private String getConfigValueOrDefault(String key, String defaultValue) {
        String v = getConfigValue(key);
        return (v == null || v.isEmpty()) ? defaultValue : v;
    }

    private String getConfigValue(String key) {
        String[] aliases = new String[] {
                key,
                key.toLowerCase(),
                key.replace('_', '.'),
                key.toLowerCase().replace('_', '.')
        };

        for (String alias : aliases) {
            String fromDotEnv = dotenv.get(alias);
            if (fromDotEnv != null && !fromDotEnv.isEmpty()) {
                return fromDotEnv;
            }
        }

        for (String alias : aliases) {
            String fromEnv = System.getenv(alias);
            if (fromEnv != null && !fromEnv.isEmpty()) {
                return fromEnv;
            }
        }

        return null;
    }

    private static Map<String, String> loadDotEnv(String path) {
        Map<String, String> values = new HashMap<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(path))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }

                int splitAt = trimmed.indexOf('=');
                if (splitAt <= 0) {
                    continue;
                }

                String k = trimmed.substring(0, splitAt).trim();
                String v = trimmed.substring(splitAt + 1).trim();
                values.put(k, stripQuotes(v));
            }
        } catch (IOException ignored) {
            // Optional .env file.
        }
        return values;
    }

    private static String stripQuotes(String value) {
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1);
        }
        if (value.length() >= 2 && value.startsWith("'") && value.endsWith("'")) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    private void writeSuccessfulEmailsCsv(List<String> successfulEmails, String filePath) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath))) {
            writer.write("email");
            writer.newLine();
            for (String email : successfulEmails) {
                writer.write(email);
                writer.newLine();
            }
        }
    }
}
