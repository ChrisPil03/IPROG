import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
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

        this.setupUI();
        this.connect();

        this.thread = new Thread(this);
        this.thread.start();

    }

    private void setupUI(){
        this.inputField.addActionListener(new L2());
        this.chatArea.setEditable(false);
        this.chatArea.setLineWrap(true);
        this.getContentPane().add(new JScrollPane(chatArea), BorderLayout.CENTER);
        this.getContentPane().add(inputField, BorderLayout.SOUTH);
        this.setLocationRelativeTo(null);
        this.setSize(400, 200);
        this.addWindowListener(new L1());
        this.setVisible(true);
    }

    private void connect(){
        try {
            this.socket = new Socket(host, port);
            this.setTitle("Connected to: " + host + " - on port: " + port);
            this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            this.out = new PrintWriter(socket.getOutputStream(), true);
        } catch (IOException e) {
            System.out.println("Failed to connect: " + e.toString());
            shutdown();
        }
    }

    @Override
    public void run() {
        String message = "";

        while (running){
            try {
                message = in.readLine();
                this.chatArea.append(message + "\n");
                this.chatArea.setCaretPosition(chatArea.getText().length());
            } catch (Exception e) {
                System.out.println("Exeption generated: " + e);
            }
        }

    }

    public void sendMessage(String message) {
        this.out.println(message);
        if (message.equals("exit")){
            shutdown();
        }
    }

    public void shutdown(){
        this.running = false;
        dispose();

        try{
            if (this.out != null) out.close();
            if (this.in != null) in.close();
            if (this.socket != null) socket.close();
        } catch (IOException e){
            System.out.println("Exception generated: " + e.toString());
        }

        System.exit(1);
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

