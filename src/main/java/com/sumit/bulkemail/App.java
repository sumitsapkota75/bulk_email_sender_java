package com.sumit.bulkemail;

import java.util.List;
import java.util.Map;

public class App {
    private static final String SUBJECT = "Full-Stack Java Developer (Java + React) | Open to Relocation";
    private static final String BODY =
            "Hi,<br/>"
                    + "I hope you're doing well.<br/><br/>"
                    + "My name is Sumit Sapkota, and I'm a Full-Stack Java Developer with 7+ years of experience building scalable, enterprise-grade applications across microservices and cloud-native environments.<br/><br/>"
                    + "My core expertise includes:<br/>"
                    + "- <strong>Backend</strong>: Java, Spring Boot, REST APIs, Microservices, distributed systems<br/>"
                    + "- <strong>Frontend</strong>: React.js, Next.js, modern responsive UI development<br/>"
                    + "- <strong>Cloud & DevOps</strong>: CI/CD automation, containerization, and cloud deployment<br/>"
                    + "- <strong>System modernization</strong>: Transforming legacy monoliths into scalable, high-performance platforms<br/><br/>"
                    + "I'm currently exploring <strong>Full-Stack Java</strong> or <strong>Java/J2EE opportunities</strong> and am open to relocation for the right role. "
                    + "I've attached my resume for your review and would greatly appreciate the opportunity to connect regarding any current or upcoming positions that align with my background.<br/><br/>"
                    + "Thank you for your time and consideration. I look forward to hearing from you.<br/><br/>"
                    + "Warm regards,<br/>"
                    + "Sumit Sapkota<br/>"
                    + "Phone: 972-338-4953<br/>"
                    + "Email: ersumit.sap@gmail.com";

    public static void main(String[] args) throws Exception {
        printEnvironmentDebug();

        String csvFile = args.length > 0 ? args[0] : "emails.csv";

        BulkEmailSender sender = new BulkEmailSender();
        List<String> emails = sender.readEmailsFromCsv(csvFile);

        if (emails.isEmpty()) {
            System.out.println("No valid emails found in: " + csvFile);
            return;
        }

        System.out.println("Found " + emails.size() + " emails. Starting bulk send...");
        sender.sendBulkEmail(emails, SUBJECT, BODY);
    }

    private static void printEnvironmentDebug() {
        System.out.println("=== Loaded .env Variables ===");
        Map<String, String> loaded = BulkEmailSender.getLoadedDotEnv();
        if (loaded.isEmpty()) {
            System.out.println("No .env values were loaded.");
        } else {
            for (Map.Entry<String, String> entry : loaded.entrySet()) {
                System.out.printf("%-35s = %s%n", entry.getKey(), entry.getValue());
            }
        }
        System.out.println("=============================");
    }
}
