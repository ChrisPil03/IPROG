import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.security.Key;
import java.security.NoSuchAlgorithmException;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

/**
 * Uppgift 4.1.1.
 * En klass för att skapa, spara och ladda en hemlig nyckel.
 * Använder sig av kryptering-/dekrypterings-algorithmen AES-256.
 * 
 * Startas med: java KeyHandler <secretKey>
 * 
 * @author Chris Pilegård
 */
public class KeyHandler {
    static final String algorithm = "AES";
    static final int keyLength = 256;

    /**
     * Programmets startpunkt.
     * Skapar en hemlig nyckel och sparar den till angiven fil.
     * @param args Kommandoradsarhument, argument 1: filsökväg för att spara hemliga nyckeln på.
     */
    public static void main(String[] args){
        if (args.length != 1){
            System.out.println("One argument with a file name must be given.");
            return;
        }
        SecretKey secretKey = makeSecretKey();
        saveKey(secretKey, args[0]);
    }

    /**
     * Skapar en hemlig nyckel med kryptering-/dekrypterings-algorithmen AES-256.
     * @return En hemlig AES-256 nyckel.
     */
    private static SecretKey makeSecretKey(){
        SecretKey secretKeyTmp = null;

        try {
            KeyGenerator keyGenerator = KeyGenerator.getInstance(algorithm);
            System.out.println("DONE MAKING KEY GENERATOR");
            keyGenerator.init(keyLength);
            System.out.println("DONE MAKING KEY GENERATOR INITIALISATION");
            secretKeyTmp = keyGenerator.generateKey();
            System.out.println("DONE MAKING KEY");
        } catch (NoSuchAlgorithmException e) {
            System.out.println("ERROR: Failed to make secret key. " + e.getMessage());
            e.printStackTrace();
        }
        return secretKeyTmp;
    }

    /**
     * Sparar en nyckel på i en fil på angiven filsökväg.
     * @param key Den nyckel som ska sparas.
     * @param keyFilePath Sökvägen till filen som nyckeln ska sparas på.
     */
    private static void saveKey(Key key, String keyFilePath){
        try {
            ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(keyFilePath));
            oos.writeObject(key);
            oos.close();
            System.out.println("DONE SAVING KEY");
        } catch (IOException e) {
            System.out.println("IOException generated: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Laddar en nyckel från en angiven filsökväg.
     * @param keyFilePath Filsökvägen som nyckeln befinner sig på.
     * @return Den laddade nyckeln, eller null vid fel.
     */
    public static Key loadKey(String keyFilePath){
        Key keyTmp = null;

        try {
            ObjectInputStream ois = new ObjectInputStream(new FileInputStream(keyFilePath));
            keyTmp = (Key)ois.readObject();
            ois.close();
            System.out.println("DONE LOADING KEY");
        } catch (Exception e) {
            System.out.println("Failed to load key: " + e.getMessage());
            e.printStackTrace();
        }
        return keyTmp;
    }
}