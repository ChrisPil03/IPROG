import java.io.BufferedInputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.NoSuchProviderException;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.SignatureException;

/**
 * Uppgift 4.1.2.
 * Signerar en godtycklig fil med en privat DSA-nyckel och sparar signaturen i en fil.
 * 
 * @author Chris Pilegård
 */
public class SignHandler {
    private static final String provider = "SUN";
    private static final String signatureAlgorithm = "SHA256withDSA";

    /**
     * Programmets startpunkt.
     * Tar emot filsökväg till: den data som ska signeras, privat nyckel och där signaturen ska sparas.
     * Laddar den privata nyckeln, skapar en signatur med nyckeln och signerar datat med signaturen, sparar signaturen i angiven fil.
     * @param args Kommandoradsargument, args 0: filsökväg till datat som ska signeras. arg 1: filsökväg till privat nyckel. arg 2: filsökväg till vart signaturen ska sparas.
     */
    public static void main(String[] args){
        if (args.length != 3){
            System.out.println("Has to have to 3 arguments, file to be signed, private key and filepath to where signature is saved.");
            return;
        }
        PrivateKey privateKey = (PrivateKey)KeyHandler.loadKey(args[1]);
        System.out.println("DONE LOADING PRIVATE KEY");
        
        Signature signature = createSignature(privateKey);
        processSignature(signature, args[0], args[2]);
    }

    /**
     * Skapar en signatur med den privata nyckeln.
     * @param privateKey nyckeln som ska användas för signatur.
     * @return en initirad signatur.
     */
    private static Signature createSignature(PrivateKey privateKey){
        Signature signatureTmp = null;

        try {
            signatureTmp = Signature.getInstance(signatureAlgorithm, provider);
            System.out.println("DONE MAKING SIGNATURE/VERIFYING ENGINE");
        } catch (NoSuchAlgorithmException nsae) {
            System.out.println("NoSuchAlgorithmException generated");
            nsae.printStackTrace();
        } catch (NoSuchProviderException nspe) {
            System.out.println("NoSuchProviderException generated");
            nspe.printStackTrace();
        }

        try {
            signatureTmp.initSign(privateKey);
        } catch (InvalidKeyException ike) {
            System.out.println("InvalidKeyException generated");
            ike.printStackTrace();
        }
        return signatureTmp;
    }

    /**
     * Signerar datat med signaturen och den privata nyckeln, signaturen sparas i den angivna filen.
     * @param signature den signatur som ska användas för att signera datat.
     * @param dataFilePath filsökvägen till det datat som ska signeras.
     * @param signatureOutputFilePath filsökvägen till vart signaturen ska sparas.
     */
    private static void processSignature(Signature signature, String dataFilePath, String signatureOutputFilePath)
        {
        try {
            BufferedInputStream bis = new BufferedInputStream(new FileInputStream(dataFilePath));
            byte[] buffer = new byte[1024];

            while(bis.available() != 0){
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

        byte[] signatureBytes = null;

        try {
            signatureBytes = signature.sign();
            System.out.println("DONE MESSAGE SIGNED");
        } catch (SignatureException se) {
            System.out.println("SignatureException");
            se.printStackTrace();
        }

        try {
            FileOutputStream fos = new FileOutputStream(signatureOutputFilePath);
            fos.write(signatureBytes);
            fos.close();
            System.out.println("DONE SAVING SIGNATURE");
        } catch (IOException ioe) {
            System.out.println("IOException generated");
            ioe.printStackTrace();
        }
    }
}