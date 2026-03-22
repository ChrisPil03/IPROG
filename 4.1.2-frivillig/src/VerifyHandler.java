import java.io.BufferedInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.NoSuchProviderException;
import java.security.PublicKey;
import java.security.Signature;
import java.security.SignatureException;

/**
 * Uppgift 4.1.2.
 * Verifierar en fils signatur med en publik DSA-nyckel.
 * Skriver ut om signaturen verifieras eller inte.
 * 
 * @author Chris Pilegård
 */
public class VerifyHandler {
    private static final String provider = "SUN";
    private static final String signatureAlgorithm = "SHA256withDSA";

    /**
     * Programmets startpunkt.
     * Tar emot filsökväg till: data som ska verifieras, publik nyckel och den signatur som ska användas för verifiering.
     * Laddar den publika nyckeln, initierar verifiering med nyckeln och verifierar datat med den givna signaturen.
     * @param args Kommandoradsargument, arg 0: data som ska verifieras, arg 1: publik nyckel arg 2: den signatur som ska användas för verifiering.
     */
    public static void main(String[] args){
        if (args.length != 3){
            System.out.println("Has to have to 3 arguments, data to be verified, public key and the signature file path for verification");
            return;
        }
        PublicKey publicKey = (PublicKey)KeyHandler.loadKey(args[1]);
        System.out.println("DONE LOADING PUBLIC KEY");       
        
        Signature signature = initSignatureVerification(publicKey);
        processVerification(signature, args[0], args[2]);
    }

    /**
     * Initierar verifiering signaturen med den angivna nyckeln.
     * @param publicKey den nyckel som tillåter initering av verifiering av signaturen.
     * @return en signatur som initierats.
     */
    private static Signature initSignatureVerification(PublicKey publicKey){
        Signature signatureTmp = null;

        try {
            signatureTmp = Signature.getInstance(signatureAlgorithm, provider);
            System.out.println("DONE MAKING SIGNING/VERIFYING ENGINE");
        } catch (NoSuchAlgorithmException nsae) {
            System.out.println("NoSuchAlgorithmException generated");
            nsae.printStackTrace();
        } catch (NoSuchProviderException nspe) {
            System.out.println("NoSuchProviderException generated");
            nspe.printStackTrace();
        }

        try {
            signatureTmp.initVerify(publicKey);
        } catch (InvalidKeyException ike) {
            System.out.println("InvalidKeyException generated");
            ike.printStackTrace();
        }
        return signatureTmp;
    }

    /**
     * Kontrollerar om den publika nyckeln och signaturen verifierar filen med datat.
     * @param signature den signatur som ska användas för verifiering.
     * @param dataFilePath filsökvägen till det data som ska verifieras.
     * @param signatureFilePath filsökvägen till den sparade signaturen.
     */
    private static void processVerification(Signature signature, String dataFilePath, String signatureFilePath){
        byte[] signatureBytes = null;

        try {
            FileInputStream fis = new FileInputStream(signatureFilePath);
            signatureBytes = new byte[fis.available()];
            fis.read(signatureBytes);
            fis.close();
        } catch (IOException ioe) {
            System.out.println("IOException generated");
            ioe.printStackTrace();
        }

        try {
            BufferedInputStream bis = new BufferedInputStream(new FileInputStream(dataFilePath));
            byte[] buffer = new byte[1024];

            while (bis.available() != 0){
                int bytesRead = bis.read(buffer);
                signature.update(buffer, 0, bytesRead);
            }
            bis.close();
            System.out.println("DONE DELIVERING DATA TO SIGNATURE/VERIFYING ENGINE");
        } catch (SignatureException se) {
            System.out.println("SignatureException generated");
            se.printStackTrace();
        } catch (IOException ioe) {
            System.out.println("IOException generated");
            ioe.printStackTrace();
        }

        try {
            if (signature.verify(signatureBytes)){
                System.out.println("*** SIGNATURE VERIFIES ***");
            } else {
                System.out.println("*** SIGNATURE VERIFIES NOT ***");
            }
        } catch (SignatureException se) {
            System.out.println("SignatureException generated.");
            se.printStackTrace();
        }
    }
}