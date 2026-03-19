import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToolBar;
import java.awt.BorderLayout;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.InputStream;
import java.net.URL;
import java.util.Scanner;

/**
 * Uppgift 3.1.1-frivillig.
 * En webbläsare som öppnar en url och visar innehållet som text.
 * 
 * @author Chris Pilegård
 */
public class Browser extends JFrame{
    
    private static final String DEFAULT_URL = "https://people.dsv.su.se/~pierre/i/i.cgi?href=aa_public/home/main.txt";

    private JTextField searchBar = new JTextField(DEFAULT_URL);
    private JTextArea textArea = new JTextArea();

    /**
     * Programmets startpunkt.
     * @param args Kommandoradsargument.
     */
    public static void main(String[] args){
        new Browser();
    }

    /**
     * Skapar en ny webbläsarinstans och initierar gränssnittet.
     * Öppnar en default url.
     */
    public Browser(){
        setupUI();
        openURL(DEFAULT_URL);
    }

    /**
     * Konfigurerar användargränssnittet med en sökruta och en textyta.
     */
    private void setupUI(){
        setTitle("Browser");
        setSize(1000, 600);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { shutdown(0); }
        });

        ActionListener seachAction = e -> {
            String url = searchBar.getText();
            if (!url.isEmpty()){
                openURL(url);
            }
        };

        searchBar.addActionListener(seachAction);
        
        JToolBar toolbar = new JToolBar();
        toolbar.setFloatable(false);
        toolbar.add(searchBar);
        toolbar.setBorder(BorderFactory.createEmptyBorder(10, 150, 15, 150));
        getContentPane().add(toolbar, BorderLayout.NORTH);

        textArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(textArea);
        getContentPane().add(scrollPane, BorderLayout.CENTER);

        setVisible(true);
    }

    /**
     * Öppnar upp en URL och visar innehållet i gränssnittet.
     * Visas enbart som text.
     * @param url Den URL som ska öppnas.
     */
    private void openURL(String url){
        try (InputStream is = new URL(url).openStream(); Scanner sc = new Scanner(is);){
            String text = sc.useDelimiter("\\A").next();
            textArea.setText(text);
        } catch (Exception e) {
            System.out.println("Failed to open url: " + url);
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
