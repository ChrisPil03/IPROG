import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;

/**
 * Uppgift 4.1.1.
 * En klass för att kryptera godtyckliga filer med AES-256 med hjälp av en hemlig nyckel på fil.
 * 
 * Startas med: java EncryptHandler <data> <secretKey> <encryptedData>
 * 
 * @author Chris Pilegård
 */
public class EncryptHandler {
    static final String algorithm = "AES/ECB/PKCS5Padding";

    /**
     * Programmets startpunkt.
     * Tar emot fil att kryptera, hemlig nyckel och outputfil. Laddar den hemliga nyckeln,
     * skapar en cipher och krypterar den angivna filen.
     * @param args Kommandoradsargument, arg 0: fil att kryptera, arg 1: hemlig nyckel, arg 2: outputfil.
     */
    public static void main(String[] args){
        if (args.length != 3){
            System.out.println("Three arguments need to be given thet are file paths for: data, secret key and destination.");
            return;
        }
        SecretKey secretKey = (SecretKey)KeyHandler.loadKey(args[1]);
        System.out.println("DONE LOADING SECRET KEY");

        Cipher cipher = createCipher(secretKey);
        processFile(args[0], args[2], cipher);
    }

    /**
     * Skapar en cipher med den angivna hemliga nyckeln.
     * @param secretKey dem hemliga nyckeln att använda.
     * @return en cipher för att processa en fil.
     */
    private static Cipher createCipher(SecretKey secretKey){
        Cipher cipherTmp = null;

        try {
            cipherTmp = Cipher.getInstance(algorithm);
            System.out.println("DONE MAKING CIPHER ENGINE");
        } catch (NoSuchPaddingException e) {
            System.out.println("NoSuchPaddingException generated");
            e.printStackTrace();
        } catch (NoSuchAlgorithmException ex){
            System.out.println("NoSuchAlgorithmException generated");
            ex.printStackTrace(); 
        }

        try {
            cipherTmp.init(Cipher.ENCRYPT_MODE, secretKey);
            System.out.println("DONE INITIALISING CIPHER ENGINE");
        } catch (InvalidKeyException e) {
            System.out.println("InvalidKeyException generated");
            e.printStackTrace();
        }

        return cipherTmp;
    }

    /**
     * Krypterar en angiven fil med en cipher och sparar krypteringen i den outputfil som angivits.
     * @param inputFilePath Den fil som ska krypteras.
     * @param outputFilePath Den fil krypteringen ska sparas på.
     * @param cipher den cipher som ska användas.
     */
    private static void processFile(String inputFilePath, String outputFilePath, Cipher cipher){
        try {
            BufferedInputStream is = new BufferedInputStream(new FileInputStream(inputFilePath));
            BufferedOutputStream os = new BufferedOutputStream(new FileOutputStream(outputFilePath));
            byte[] buffer = new byte[1024];

            while (is.available() != 0) {
                int bytesRead = is.read(buffer);
                byte[] encryptedChunk = cipher.update(buffer, 0, bytesRead);
                os.write(encryptedChunk);
            }

            byte[] finalBytes = cipher.doFinal();
            os.write(finalBytes);
            is.close();
            os.close();
            System.out.println("DONE DELIVERING DATA TO CIPHER ENGINE & SAVING CIPHER DATA");
        } catch (BadPaddingException bpe) {
            System.out.println("BadPaddingException generated");
            bpe.printStackTrace();
        } catch (IllegalBlockSizeException ibse) {
            System.out.println("IllegalBlockSizeException generated");
            ibse.printStackTrace();
        } catch (IOException ioe) {
            System.out.println("IOException generated");
            ioe.printStackTrace();
        }
    }
}