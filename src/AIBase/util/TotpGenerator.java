
package AIBase.util;

/**
 *
 * @author xuyi
 */
import java.io.File;
import java.io.FileNotFoundException;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.time.Instant;
import java.util.Scanner;

public class TotpGenerator {

    private static final String HMAC_ALGO = "HmacSHA1";
    private static final int TIME_STEP_SECONDS = 30;
    private static final int CODE_DIGITS = 6;

    public static void main(String[] args) throws Exception {
        // 1. The shared secret key (usually encoded in Base32 in QR codes)
        File file = new File("/Users/xuyi/secret");
        byte[] secretBytes = null;
        // try-with-resources: Scanner will be closed automatically
        try (Scanner myReader = new Scanner(file)) {
            while (myReader.hasNextLine()) {
                String data = myReader.nextLine();
                if (data.strip().startsWith("key0")){
                    secretBytes = decodeBase32(data.split(":")[1].strip());
                }
            }
        } catch (FileNotFoundException e) {
            System.out.println("An error occurred.");
            e.printStackTrace();
        }

        // 2. Get current Unix time and divide by 30 seconds
        long currentUnixSeconds = Instant.now().getEpochSecond();
        long timeStepCounter = currentUnixSeconds / TIME_STEP_SECONDS;

        // 3. Generate the 6-digit code
        String otp = generateTOTP(secretBytes, timeStepCounter);
        
        long secondsRemaining = TIME_STEP_SECONDS - (currentUnixSeconds % TIME_STEP_SECONDS);
        System.out.println("Current 2FA Code: " + otp);
        System.out.println("Expires in: " + secondsRemaining + " seconds");
    }

    public static String generateTOTP(byte[] secretKey, long timeCounter) throws Exception {
        // Convert the time counter into an 8-byte array
        byte[] timeBytes = ByteBuffer.allocate(8).putLong(timeCounter).array();

        // Mix the secret key and time counter using HMAC-SHA1
        Mac mac = Mac.getInstance(HMAC_ALGO);
        mac.init(new SecretKeySpec(secretKey, HMAC_ALGO));
        byte[] hash = mac.doFinal(timeBytes);

        // Dynamic Truncation: Grab the last 4 bits to determine an offset (0 to 15)
        int offset = hash[hash.length - 1] & 0x0F;

        // Extract 4 bytes starting at the offset and mask the sign bit
        int binary = ((hash[offset] & 0x7F) << 24)
                   | ((hash[offset + 1] & 0xFF) << 16)
                   | ((hash[offset + 2] & 0xFF) << 8)
                   | (hash[offset + 3] & 0xFF);

        // Shrink down to 6 digits and pad with leading zeros if needed
        int otp = binary % (int) Math.pow(10, CODE_DIGITS);
        return String.format("%0" + CODE_DIGITS + "d", otp);
    }

    // Helper method to convert standard Base32 QR secrets into raw bytes
    private static byte[] decodeBase32(String base32) {
        String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
        base32 = base32.toUpperCase().replaceAll("=", "").replaceAll("\\s+", "");
        
        byte[] bytes = new byte[base32.length() * 5 / 8];
        int buffer = 0, bitsLeft = 0, index = 0;

        for (char c : base32.toCharArray()) {
            int val = alphabet.indexOf(c);
            if (val < 0) throw new IllegalArgumentException("Invalid Base32 character: " + c);
            buffer = (buffer << 5) | val;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                bytes[index++] = (byte) (buffer >> (bitsLeft - 8));
                bitsLeft -= 8;
            }
        }
        return bytes;
    }
    
}
