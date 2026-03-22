import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.security.Key;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.NoSuchProviderException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;

/**
 * Uppgift 4.1.2.
 * Skapar ett DSA-nyckelpar och sparar den privata och publika nyckeln i separata filer.
 * 
 * @author Chris Pilegård
 */
public class KeyHandler {
    private static final String provider = "SUN";
    private static final String keyPairAlgorithm = "DSA";
    private static final String secureRandomAlgorithm = "SHA1PRNG";
    private static final int keySize = 1024;

    /**
     * Programmets startpunkt.
     * Tar emot filsökvägar för var den privata nyckeln och den publika nyckeln ska sparas.
     * Skapar dessa nycklar och sparar dem i de specifierade filerna.
     * @param args Kommandoradsargument, arg 0: filsökväg till vart den privata nyckeln ska sparas, arg 1: filsökväg till vart den publika nyckeln ska sparas.
     */
    public static void main(String[] args){
        if (args.length != 2){
            System.out.println("Has to have to 2 arguments, output filepath for: private key and public key");
            return;
        }
        KeyPair keyPair = makeKeyPair();
        PrivateKey privateKey = keyPair.getPrivate();
        PublicKey publicKey = keyPair.getPublic();
        saveKey(privateKey, args[0]);
        saveKey(publicKey, args[1]);
    }

    /**
     * Skapar ett nyckelpar som innehåller en privat och en publik nyckel kopplade till varandra.
     * @return ett nytt nyckelpar bestående av privat och publik nyckel.
     */
    private static KeyPair makeKeyPair(){
        KeyPairGenerator keyPairGenerator = null;

        try {
            keyPairGenerator = KeyPairGenerator.getInstance(keyPairAlgorithm, provider);
            System.out.println("DONE MAKING KEY GENERATOR");
        } catch (NoSuchProviderException nspe) {
            System.out.println("NoSuchProviderException generated");
            nspe.printStackTrace();
        } catch (NoSuchAlgorithmException nsae) {
            System.out.println("NoSuchAlgorithmException generated");
            nsae.printStackTrace();
        }

        SecureRandom secureRandom = null;

        try {
            secureRandom = SecureRandom.getInstance(secureRandomAlgorithm, provider);
        } catch (NoSuchProviderException var3) {
            System.out.println("NoSuchProviderException generated");
        } catch (NoSuchAlgorithmException var4) {
            System.out.println("NoSuchAlgorithmException generated");
        }

        keyPairGenerator.initialize(keySize, secureRandom);
        System.out.println("DONE MAKING KEY GENERATOR INITIALISATION");
        KeyPair keyPairTmp = keyPairGenerator.generateKeyPair();
        System.out.println("DONE MAKING KEY PAIR");
        return keyPairTmp;
    }

    /**
     * Sparar en nyckel i en fil på angiven filsökväg.
     * @param key Den nyckel som ska sparas.
     * @param keyFilePath Sökvägen till filen som nyckeln ska sparas på.
     */
    public static void saveKey(Key key, String keyFilePath){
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