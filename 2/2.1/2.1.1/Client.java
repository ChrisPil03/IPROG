import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class Client extends JFrame implements Runnable{

    private final String host;
    private final int port;
    private Socket socket = null;
    private BufferedReader in = null;
    private PrintWriter out = null;
    
    private Thread thread;
    private volatile boolean running = true;

    private JTextArea chatArea = new JTextArea();
    private JTextField inputField = new JTextField();

    public static void main(String[] args){
        String host = "127.0.0.1";
        int port = 2000;

        if (args.length != 0){
            host = args[0];
            if (args.length != 1){
                port = Integer.parseInt(args[1]);
            }
        }

      new Client(host, port);
    }

    public Client(String host, int port){
        this.host = host;
        this.port = port;

        setupUI();
        connect();

        thread = new Thread(this);
        thread.start();

    }

    private void setupUI(){
        inputField.addActionListener(new L2());
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        getContentPane().add(new JScrollPane(chatArea), BorderLayout.CENTER);
        getContentPane().add(inputField, BorderLayout.SOUTH);
        setLocationRelativeTo(null);
        setSize(400, 200);
        addWindowListener(new L1());
        setVisible(true);
    }

    private void connect(){
        try {
            socket = new Socket(host, port);
            setTitle("Connected to: " + host + " - on port: " + port);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "ISO-8859-1"));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "ISO-8859-1"), true);
        } catch (IOException e) {
            System.out.println("Failed to connect: " + e.toString());
            shutdown();
        }
    }

    @Override
    public void run() {
        String message = "";

        try {
            while (running && (message = in.readLine()) != null){
                chatArea.append(message + "\n");
                chatArea.setCaretPosition(chatArea.getText().length());
            }
            connectionLost();
        } catch (Exception e) {
            System.out.println("Exception generated: " + e.toString());
            connectionLost();
        }
    }

    public void sendMessage(String message) {
        out.println(message);
        if (message.equals("exit")){
            shutdown();
        }
    }

    private void connectionLost() {
        chatArea.append("CONNECTION TO SERVER LOST.\nSHUTTING DOWN.\n");
        try {
            Thread.sleep(3000);
        } catch (Exception e) {
            System.out.print("Connection lost. Thread could not sleep. " + e.toString());
        }
        shutdown();
    }

    public void shutdown(){
        running = false;
        dispose();

        try{
            if (out != null) out.close();
            if (in != null) in.close();
            if (socket != null) socket.close();
        } catch (IOException e){
            System.out.println("Exception generated: " + e.toString());
        }

        System.exit(0);
    }

    class L1 extends WindowAdapter{
        public void windowClosing(WindowEvent e){
            Client.this.shutdown();
        }

        public void windowClosed(WindowEvent e){
            System.exit(1);
        }
    }

    class L2 implements ActionListener {
        public void actionPerformed(ActionEvent e){
            Client.this.sendMessage(Client.this.inputField.getText());
            Client.this.inputField.setText("");
        }
    }
}

