package com.example;

import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.Store;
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
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Properties;

/**
 * Uppgift 3.2.2-frivillig.
 * Ett program för att ta emot epost.
 * 
 * @author Chris Pilegård
 */
public class MailReceiver extends JFrame{
    JTextField hostField = new JTextField("imap.gmail.com");
    JTextField portField = new JTextField("993");
    JTextField usernameField = new JTextField();
    JTextField passwordField = new JTextField();
    JTextField messageCountField = new JTextField("10");
    JTextArea messageArea = new JTextArea();

    /**
     * Programmets startpunkt.
     * @param args Kommandoargument.
     */
    public static void main(String[] args){
        new MailReceiver();
    }

    /**
     * Skapar en ny MailReceiver-instans och initierar användargränssnittet.
     */
    public MailReceiver(){
        setupUI();
    }

    /**
     * Konfigurerar användargränssnittet med inmatningsfält,
     * textyta för att läsa meddelanden och en knapp för att ta emot epost.
     */
    private void setupUI(){
        setTitle("Mail Receiver (Gmail)");
        setLocationRelativeTo(null);
        setSize(640, 400);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e){
                shutdown(0);
            }
        });

        JPanel inputPanel = new JPanel(new GridLayout(5, 2));
        inputPanel.add(new JLabel("Host:"));
        inputPanel.add(hostField);
        inputPanel.add(new JLabel("Port:"));
        inputPanel.add(portField);
        inputPanel.add(new JLabel("Username:"));
        inputPanel.add(usernameField);
        inputPanel.add(new JLabel("Password:"));
        inputPanel.add(passwordField);
        inputPanel.add(new JLabel("Message count:"));
        inputPanel.add(messageCountField);

        getContentPane().add(inputPanel, BorderLayout.NORTH);

        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        messageArea.setEditable(false);
        getContentPane().add(new JScrollPane(messageArea), BorderLayout.CENTER);

        ActionListener receiveAction = e -> {
            receiveMail();
        };
        JButton recieveBtn = new JButton("Receive");
        recieveBtn.addActionListener(receiveAction);
        getContentPane().add(recieveBtn, BorderLayout.SOUTH);

        setVisible(true);
    }

    /**
     * Validerar inmatningen, sätter upp en IMAP-anslutning och hämtar
     * det angivna antalet meddelanden från inkorgen som sedan visas i textytan.
     */
    private void receiveMail(){
        String host = hostField.getText().trim();
        String username = usernameField.getText().trim();
        String password = passwordField.getText().trim();
        int port;
        int mailCount;

        try {
            port = Integer.parseInt(portField.getText().trim());
            mailCount = Integer.parseInt(messageCountField.getText().trim());
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Port and message count has to be valid numbers!", "Wrong", JOptionPane.ERROR_MESSAGE);
            return;
        }
        
        if (host.isEmpty() || username.isEmpty() || password.isEmpty()){
            JOptionPane.showMessageDialog(this, "Fill all fields before requesting mail!", "Wrong", JOptionPane.ERROR_MESSAGE);
            return;
        }

        Properties props = new Properties();
        props.put("mail.host", host);
        props.put("mail.port", port);
        props.put("mail.auth", "true");
        props.put("mail.ssl.enable", "true");
        props.put("mail.socketFactory.port", port);
        props.put("mail.socketFactory.class", "javax.net.ssl.SSLSocketFactory");
        props.put("mail.timeout", "5000");
        props.put("mail.connectiontimeout", "5000");

        Session session = Session.getInstance(props, new javax.mail.Authenticator() {
            protected javax.mail.PasswordAuthentication getPasswordAuthentication() {
                return new javax.mail.PasswordAuthentication(username, password);
            }
        });

        try (Store store = session.getStore("imaps");){
            store.connect(host, port, username, password);
            Folder folder = store.getFolder("INBOX");
            folder.open(Folder.READ_ONLY);
            showMessages(folder.getMessages(1, mailCount));
            folder.close(false);
        } catch (MessagingException e) {
            JOptionPane.showMessageDialog(this, "Failed to receive messages!", "Error", JOptionPane.ERROR_MESSAGE);
            System.out.println("Failed to get messages: " + e.toString());
            e.printStackTrace();
        }
    }

    /**
     * Tar in en array av meddelanden som skrivs ut i textytan.
     * @param messages De meddelanden som ska skrivas ut.
     */
    private void showMessages(Message[] messages){
        try {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < messages.length; i++){
                sb.append("Message: " + (i+1) + "\n");
                sb.append("From: " + messages[i].getFrom()[0].toString() + "\n");
                sb.append("Subject: " + messages[i].getSubject() + "\n\n");
            }
            messageArea.setText(sb.toString());
        } catch (MessagingException e) {
            JOptionPane.showMessageDialog(this, "Failed to retrieve message information for display!", "Error", JOptionPane.ERROR_MESSAGE);
            System.out.println("Failed get message information for display: " + e.toString());
            e.printStackTrace();
        }
    }

    /**
     * Frigör resurser och stänger ner programmet.
     * @param status Avslutningsstatus.
     */
    private void shutdown(int status){
        dispose();
        System.exit(status);
    }
}