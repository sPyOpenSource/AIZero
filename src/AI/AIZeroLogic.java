
package AI;

import jx.zero.FirstLevelIrqHandler;

/**
 * This is the logic class of AI.
 * 
 * @author X. Wang 
 * @version 1.0
 */

public abstract class AIZeroLogic extends Thread
{
    // instance variables
    protected final AIZeroMemory mem;
    protected final double dt = 0.02; // in seconds
    protected final double percentage = 0.5;
    /**
     * By interrupt line. A laptop can have eight USB controllers, sound and network at one line; a
     * device without a place here would keep the line active, and the interrupt never ends.
     */
    public static final FirstLevelIrqHandler[][] handlers = new FirstLevelIrqHandler[16][16];

    /**
     * Constructor for objects of class AILogic
     * @param mem
     */
    public AIZeroLogic(AIZeroMemory mem)
    {
        super("logic");
        // sign an instance variable        
        this.mem = mem;
    }

    /**
     * this is a wait method
     * 
     * @param t in seconds
     */
    public static void Wait(double t)
    {
        /*if(t > 0){
            try {
                Thread.sleep((int)(t * 1000));
            } catch (InterruptedException e) {
                Logger.getLogger(AIBaseLogic.class.getName()).log(Level.SEVERE, null, e);
            }   
        }*/
    }
    
    public static int getHash(String name, int length){
        int value = 0;
        for (int i = 0; i < name.length(); i++ )
            value += name.charAt(i);
        return ( value * name.length() ) % length + 100;
    }
    // ========== Inlined SHA-1 (RFC 3174) ==========
    private static int leftRotate(int value, int bits) {
        return (value << bits) | (value >>> (32 - bits));
    }

    public static byte[] sha1Hash(String message) {
        byte[] msgBytes = message.getBytes();
        int msgLen = msgBytes.length;
        int bitLen = msgLen * 8;

        int paddedLength = msgLen + 1 + 8;
        while (paddedLength % 64 != 0) {
            paddedLength++;
        }

        byte[] buffer = new byte[paddedLength];
        System.arraycopy(msgBytes, 0, buffer, 0, msgLen);
        buffer[msgLen] = (byte) 0x80;

        buffer[paddedLength - 8] = 0;
        buffer[paddedLength - 7] = 0;
        buffer[paddedLength - 6] = 0;
        buffer[paddedLength - 5] = 0;
        buffer[paddedLength - 4] = (byte) (bitLen >>> 24);
        buffer[paddedLength - 3] = (byte) (bitLen >>> 16);
        buffer[paddedLength - 2] = (byte) (bitLen >>> 8);
        buffer[paddedLength - 1] = (byte) bitLen;

        int h0 = 0x67452301;
        int h1 = 0xEFCDAB89;
        int h2 = 0x98BADCFE;
        int h3 = 0x10325476;
        int h4 = 0xC3D2E1F0;

        int[] w = new int[80];
        for (int chunkOffset = 0; chunkOffset < paddedLength; chunkOffset += 64) {
            for (int i = 0; i < 16; i++) {
                int base = chunkOffset + (i * 4);
                w[i] = ((buffer[base]     & 0xFF) << 24) |
                       ((buffer[base + 1] & 0xFF) << 16) |
                       ((buffer[base + 2] & 0xFF) << 8)  |
                       (buffer[base + 3]  & 0xFF);
            }

            for (int i = 16; i < 80; i++) {
                w[i] = leftRotate(w[i - 3] ^ w[i - 8] ^ w[i - 14] ^ w[i - 16], 1);
            }

            int a = h0, b = h1, c = h2, d = h3, e = h4;

            for (int i = 0; i < 80; i++) {
                int f, k;
                if (i < 20) {
                    f = (b & c) | (~b & d);
                    k = 0x5A827999;
                } else if (i < 40) {
                    f = b ^ c ^ d;
                    k = 0x6ED9EBA1;
                } else if (i < 60) {
                    f = (b & c) | (b & d) | (c & d);
                    k = 0x8F1BBCDC;
                } else {
                    f = b ^ c ^ d;
                    k = 0xCA62C1D6;
                }
                int temp = leftRotate(a, 5) + f + e + k + w[i];
                e = d;
                d = c;
                c = leftRotate(b, 30);
                b = a;
                a = temp;
            }

            h0 += a;
            h1 += b;
            h2 += c;
            h3 += d;
            h4 += e;
        }

        byte[] result = {
            (byte)(h0 >> 24), (byte)(h0 >> 16), (byte)(h0 >> 8), (byte) h0,
            (byte)(h1 >> 24), (byte)(h1 >> 16), (byte)(h1 >> 8), (byte) h1,
            (byte)(h2 >> 24), (byte)(h2 >> 16), (byte)(h2 >> 8), (byte) h2,
            (byte)(h3 >> 24), (byte)(h3 >> 16), (byte)(h3 >> 8), (byte) h3,
            (byte)(h4 >> 24), (byte)(h4 >> 16), (byte)(h4 >> 8), (byte) h4
        };
        return result;
    }

    // ========== Inlined Base64 (RFC 4648) ==========
    private static final char[] BASE64_ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/".toCharArray();

    public static String base64Encode(byte[] data) {
        if (data == null || data.length == 0) {
            return "";
        }

        StringBuilder result = new StringBuilder(((data.length + 2) / 3) * 4);
        int i = 0;

        while (i < data.length - 2) {
            int b1 = data[i++] & 0xFF;
            int b2 = data[i++] & 0xFF;
            int b3 = data[i++] & 0xFF;
            int combined = (b1 << 16) | (b2 << 8) | b3;
            result.append(BASE64_ALPHABET[(combined >> 18) & 0x3F]);
            result.append(BASE64_ALPHABET[(combined >> 12) & 0x3F]);
            result.append(BASE64_ALPHABET[(combined >> 6) & 0x3F]);
            result.append(BASE64_ALPHABET[combined & 0x3F]);
        }

        int remaining = data.length - i;
        if (remaining == 1) {
            int b1 = data[i] & 0xFF;
            result.append(BASE64_ALPHABET[(b1 >> 2) & 0x3F]);
            result.append(BASE64_ALPHABET[(b1 << 4) & 0x3F]);
            result.append("==");
        } else if (remaining == 2) {
            int b1 = data[i++] & 0xFF;
            int b2 = data[i] & 0xFF;
            int combined = (b1 << 8) | b2;
            result.append(BASE64_ALPHABET[(combined >> 10) & 0x3F]);
            result.append(BASE64_ALPHABET[(combined >> 4) & 0x3F]);
            result.append(BASE64_ALPHABET[(combined << 2) & 0x3F]);
            result.append("=");
        }

        return result.toString();
    }
    
    public static void createIRQ(int irqnr, FirstLevelIrqHandler handler){
        if (irqnr < 0 || irqnr >= handlers.length){
            System.out.println("AIZeroLogic: invalid IRQ number " + irqnr + ", createIRQ ignored");
            return;
        }
        for(int i = 0; i < handlers[irqnr].length; i++){
            if (handlers[irqnr][i] == null){
                handlers[irqnr][i] = handler;
                return;
            }
        }
        System.out.println("AIZeroLogic: too many devices at IRQ " + irqnr);
    }
    
    /*private void ProcessMessages(){
        while(true){
            Info info = mem.dequeFirst("incomingMessages");
            if(info == null)
                break;
            String output = mem.GetShortMemory(Wish(mem.getShortLength()));
            if (output != null)
                mem.addInfo(info, output);
            mem.SaveShort(info.getPayload(), Wish(mem.getShortLength()));
            Fuzzy(info);
            Info response = Induction(info);
            if (response == null)
                response = RandomSentence();
            if(response != null){
                mem.addInfo(response, "outgoingMessages");
                mem.SaveShort(response.getPayload(), Wish(mem.getShortLength()));
            }
            Messages(info);
        }
    }

    private Info Induction(Info info) // this function is wrong
    {
        List<Info> messages = mem.search(info.getPayload());
        int s = messages.size();
        if(s > 0){
            mem.addEmotion();
            return messages.get(Wish(s));
        }
        mem.minEmotion();
        return null;
    }*/
    
    /*private void Fuzzy(Info info)
    {
    	double p = 0;
        int l = mem.getShortLength();
    	for (int i = 0; i < l; i++)
    	{
            if (info.getPayload().equals(mem.GetShortMemory(i)))
                p = p + 1.0 / l;
    	}
    	if(p > percentage){
            mem.addEmotion();
            mem.addInfo(info, "longterm");
        } else {
            mem.minEmotion();
        }
    }*/
    
    /*private Info RandomSentence()
    {
    	String info = mem.GetShortMemory(Wish(mem.getShortLength()));
        if (info == null)
            return Induction(new Info("longterm"));
        return new Info(info);
    }*/
    
    private int Wish(int length) // this function is wrong
    {
        return 0;//ThreadLocalRandom.current().nextInt(0, length);
    }
    
    public void ChangeShort()
    {
        /*mem.search("longterm").forEach((_item) -> {
            mem.SaveShort(_item.getPayload(), Wish(mem.getShortLength()));   
            Wait(10*Math.pow(Math.E, mem.getEmotion()));
        });*/
    }

    @Override
    public void run() {
        /*Thread Mutation = new Thread(){
            @Override
            public void run(){
                while(true){
                    ChangeShort();
                    Wait(dt);
                }
            }
        };
        Mutation.start();*/
        /*while(true){
            ProcessMessages();
            //mem.CleanClients();
            Thread();
            Wait(dt);
        }*/
    }
    
    abstract protected void loop();
}
