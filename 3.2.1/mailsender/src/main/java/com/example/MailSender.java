package com.example;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Properties;
import javax.mail.*;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

/**
 * Uppgift 3.2.1.
 * Ett program för att skicka mail.
 * 
 * @author Chris Pilegård
 */
public class MailSender extends JFrame{
    private JTextField toField = new JTextField();
    private JTextField subjectField = new JTextField();
    private JTextField hostField = new JTextField("smtp.gmail.com");
    private JTextField portField = new JTextField("465");
    private JTextField usernameField = new JTextField();
    private JTextField passwordField = new JTextField();
    private JTextArea messageArea = new JTextArea();

    /**
     * Programmets startpunkt.
     * @param args KOmmandoradsargument.
     */
    public static void main(String[] args){
        new MailSender();
    }

    /**
     * Skapar en ny MailSender-instans och initierar användargränssnittet.
     */
    public MailSender(){
        setupUI();
    }

    /**
     * Bygger och konfigurerar det grafiska användargränssnittet.
     */
    private void setupUI(){
        setLayout(new BorderLayout());
        setTitle(getApplicationTitle());

        JPanel inputPanel = new JPanel(new GridLayout(7, 2));

        inputPanel.add(new JLabel("To:"));
        inputPanel.add(toField);
        inputPanel.add(new JLabel("Subject:"));
        inputPanel.add(subjectField);
        inputPanel.add(new JLabel("Host:"));
        inputPanel.add(hostField);
        inputPanel.add(new JLabel("Port:"));
        inputPanel.add(portField);
        inputPanel.add(new JLabel("Username:"));
        inputPanel.add(usernameField);
        inputPanel.add(new JLabel("Password:"));
        inputPanel.add(passwordField);

        getContentPane().add(inputPanel, BorderLayout.NORTH);

        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        getContentPane().add(new JScrollPane(messageArea), BorderLayout.CENTER);

        JButton sendButton = new JButton("Send");
        sendButton.addActionListener(e -> sendMail());
        getContentPane().add(sendButton, BorderLayout.SOUTH);

        setSize(640, 400);
        setLocationRelativeTo(null);
        addWindowListener(new L1());
        setVisible(true);
    }

    /**
     * Validerar inmatningen, sätter upp en smtp-anslutning och skickar det angivna
     * meddelandet till avsedd epostadress.
     */
    private void sendMail(){
        String to = toField.getText().trim();
        String subject = subjectField.getText().trim();
        String host = hostField.getText().trim();
        String port = portField.getText().trim();
        String username = usernameField.getText().trim();
        String password = passwordField.getText().trim();
        String messageText = messageArea.getText().trim();

        if (to.isEmpty() || subject.isEmpty() || host.isEmpty() || port.isEmpty() || username.isEmpty() || password.isEmpty() || messageText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Fyll i alla fält innan du skickar!", "Fel", JOptionPane.ERROR_MESSAGE);
            return;
        }

        Properties props = new Properties();
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", port);
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.ssl.enable", "true");
        props.put("mail.smtp.socketFactory.port", port);
        props.put("mail.smtp.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
        props.put("mail.smtp.timeout", "5000");
        props.put("mail.smtp.connectiontimeout", "5000");

        Session session = Session.getInstance(props, new javax.mail.Authenticator() {
            protected javax.mail.PasswordAuthentication getPasswordAuthentication() {
                return new javax.mail.PasswordAuthentication(username, password);
            }
        });

        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(username));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
            message.setSubject(subject);
            message.setText(messageText);

            Transport.send(message);
            JOptionPane.showMessageDialog(this, "E-post skickad!");
            clearFields();
        } catch (MessagingException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Fel vid skickandet: " + e.getMessage(), "Fel", JOptionPane.ERROR_MESSAGE);
        }

    }

    /**
     * Tömmer fälten "To", "Subject" samt meddelandeytan.
     */
    private void clearFields(){
        toField.setText("");
        subjectField.setText("");
        messageArea.setText("");
    }

    /**
     * Skapar titeltext för applikationsfönstret.
     * 
     * @return titelsträng.
     */
    private String getApplicationTitle(){
        return "Mail Sender (Gmail)";
    }

    /**
     * Avslutar programmet på ett säkert sätt genom att stänga nätverksresurser.
     * 
     * @param status Exit-statuskod
     */
    private void shutdown(int status){
        dispose();
        System.exit(status);
    }

    /**
     * Intern klass för att hantera fönsterhändelser.
     * Ser till att programmet stängs ner korrekt när användaren stänger fönstret.
     */
    class L1 extends WindowAdapter{
        public void windowClosing(WindowEvent e){
            MailSender.this.shutdown(0);
        }

        public void windowClosed(WindowEvent e){
            System.exit(1);
        }
    }
}
