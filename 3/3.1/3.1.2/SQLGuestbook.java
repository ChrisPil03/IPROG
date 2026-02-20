import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * Huvudklass för SQL-baserad gästbok för uppgift 3.1.2.
 * 
 * @author Chris Pilegård
 */
public class SQLGuestbook extends JFrame{
    private String dbHost = "localhost";
    private String dbName = "guestbook";
    private String dbUser = "Chris";
    private String dbPass = "Chris_Database98";

    private JTextField nameField = new JTextField();
    private JTextField emailField = new JTextField();
    private JTextField homepageField = new JTextField();
    private JTextField commentField = new JTextField();
    private JTextArea displayArea = new JTextArea();

    private GuestbookDAO dao;

    /**
     * Programmets startpunkt.
     * Startar GUI:t på Swing-tråden
     * 
     * @param args Kommandoradsargument: host, dbName, user, password (valfritt)
     */
    public static void main(String[] args){
        SwingUtilities.invokeLater(() -> new SQLGuestbook(args));
    }

    /**
     * Skapar gästbokapplikation.
     * Läser argument, kopplar upp mot databasen, bygger GUI och laddar inlägg.
     * 
     * @param args Kommandoradsargument
     */
    public SQLGuestbook(String[] args){
        parseArguments(args);
        setupDatabase();
        setupUI();
        loadEntries();
    }

    /**
     * Tolkar kommandoradsargument för databasinställningar.
     * Om fyra argument anges används dessa, annars används standardvärden.
     * 
     * @param args Kommandoradsargument.
     */
    private void parseArguments(String[] args) {
        try {
            if (args.length == 4) {
                dbHost = args[0];
                dbName = args[1];
                dbUser = args[2];
                dbPass = args[3];
            } else {
                System.out.println("Using default database settings.");
            }
        } catch (Exception e) {
            System.out.println("Invalid arguments, using defaults.");
        }
    }

    /**
     * Upprättar JDBC-anslutning till MySQL-databasen och initierar DAO-objektet.
     * Avslutar programmet vid fel.
     */
    private void setupDatabase(){
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            String url = "jdbc:mysql://" + dbHost + "/" + dbName + "?serverTimezone=UTC&useSSL=false";
            Connection connection = DriverManager.getConnection(url, dbUser, dbPass);
            dao = new GuestbookDAO(connection);
            System.out.println("Connected to database!");
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this,
                "Database connection failed:\n" + e,
                "Error",
                JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }

    /**
     * Bygger och konfigurerar det grafiska användargränsnittet.
     * Innehåller formulär för inmatning samt visningsyta av alla inlägg.
     */
    private void setupUI(){
        setLayout(new BorderLayout());

        JPanel inputPanel = new JPanel(new GridLayout(5, 2));

        inputPanel.add(new JLabel("Name:"));
        inputPanel.add(nameField);
        inputPanel.add(new JLabel("E-mail:"));
        inputPanel.add(emailField);
        inputPanel.add(new JLabel("Homepage:"));
        inputPanel.add(homepageField);
        inputPanel.add(new JLabel("Comment:"));
        inputPanel.add(commentField);

        inputPanel.add(new JLabel("Add:"));
        JButton submitButton = new JButton("Press me!");
        submitButton.addActionListener(e -> submitEntry());
        inputPanel.add(submitButton);

        getContentPane().add(inputPanel, BorderLayout.NORTH);

        displayArea.setEditable(false);
        getContentPane().add(new JScrollPane(displayArea), BorderLayout.CENTER);

        setSize(640, 480);
        setLocationRelativeTo(null);
        addWindowListener(new L1());
        setTitle(getApplicationTitle());
        setVisible(true);
    }

    /**
     * Hämtar alla inlägg från databasen och visar dem i visningsytan.
     */
    private void loadEntries(){
        try {
            ArrayList<GuestbookEntry> entries = dao.findAll();

            displayArea.setText("");

            for (GuestbookEntry e : entries) {
                displayArea.append(
                    "NO: " + e.getId() + " TIME: " + e.getCreated() + "\n" +
                    " NAME: " + e.getName() +
                    " EMAIL: " + e.getEmail() +
                    " HOMEPAGE: " + e.getHomepage() + "\n" +
                    "COMMENT: " + e.getComment() + "\n\n"
                );
            }

        } catch (Exception e) {
            displayArea.setText("Failed to load entries:\n" + e);
        }
    }

    /**
     * Skapar ett nytt gästbokinlägg från användarens inmatning,
     * sanerar texten från möjlig HTML och sparar inlägget i databasen.
     */
    private void submitEntry(){
        try {
            GuestbookEntry entry = new GuestbookEntry(
                "0",
                HtmlUtility.sanitize(nameField.getText()),
                HtmlUtility.sanitize(emailField.getText()),
                HtmlUtility.sanitize(homepageField.getText()),
                HtmlUtility.sanitize(commentField.getText()),
                null
            );

            dao.insert(entry);
            clearFields();
            loadEntries();

        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Insert failed:\n" + e);
        }  
    }

    /**
     * Rensar alla inmatningsfält i fomuläret.
     */
    private void clearFields(){
        nameField.setText("");
        emailField.setText("");
        homepageField.setText("");
        commentField.setText("");
    }

    /**
     * Skapar titeltext för applikationsfönstret.
     * 
     * @return titelsträng.
     */
    private String getApplicationTitle(){
        return "SQL Guestbook - CONNECTED TO MySQL ON: " + dbHost;
    }

    /**
     * Avslutar programmet på ett säkert sätt genom att stänga nätverksresurser.
     * 
     * @param status Exit-statuskod
     */
    private void shutdown(int status){
        try {
            if (dao != null){
                dao.close();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        dispose();
        System.exit(status);
    }

    /**
     * Intern klass för att hantera fönsterhändelser.
     * Ser till att programmet stängs ner korrekt när användaren stänger fönstret.
     */
    class L1 extends WindowAdapter{
        public void windowClosing(WindowEvent e){
            SQLGuestbook.this.shutdown(0);
        }

        public void windowClosed(WindowEvent e){
            System.exit(1);
        }
    }
}