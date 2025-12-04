
package AIBase;

import AI.AIZeroLogic;
import AIBase.Models.Info;
import javax.imageio.ImageIO;
import org.opencv.core.Mat;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.concurrent.ThreadLocalRandom;


/**
 * This is the logic class of AI.
 * 
 * @author X. Wang 
 * @version 1.0
 */
public abstract class AIBaseLogic extends AIZeroLogic
{
        
    /**
     * Constructor for objects of class AILogic
     * @param mem
     */
    public AIBaseLogic(AIBaseMemory mem)
    {
        // sign an instance variable        
        super(mem);
    }

    /**
     * this is a wait method
     * 
     * @param t in seconds
     */
    public static void Wait(double t)
    {
        if(t > 0){
            try {
                Thread.sleep((int)(t * 1000));
            } catch (InterruptedException e) {
                Logger.getLogger(AIBaseLogic.class.getName()).log(Level.SEVERE, null, e);
            }
        }
    }
    
    private void ProcessMessages(){
        while(true){
            Info info = (Info)mem.dequeFirst("incomingMessages");
            if(info == null) break;
            String output = mem.GetShortMemory(Wish(mem.getShortLength()));
            if (output != null){
                mem.add(info, output);
            }
            mem.SaveShort(info.getPayload(), Wish(mem.getShortLength()));
            Fuzzy(info);
            Info response = Induction(info);
            if (response == null){
                response = RandomSentence();
            }
            if(response != null){
                String res = response.getPayload();
                if(response.getPayload().endsWith(".")){
                    mem.add(response, "outgoingMessages");
                    mem.SaveShort(response.getPayload(), Wish(mem.getShortLength()));
                } else {
                    response = Induction(response);
                    while(true){
                        res += response.getPayload();
                        if(res.endsWith(".")){
                            mem.add(new Info(res), "outgogingMessages");
                            mem.SaveShort(res, Wish(mem.getShortLength()));
                            break;
                        } else {
                            response = Induction(response);
                        }
                    }
                }
            }
            MessagesLogic(info);
        }
    }

    private Info Induction(Info info) // todo: this function is wrong
    {
        List<Info> messages = ((AIBaseMemory)mem).search(info.getPayload());
        int s = messages.size();
        if(s > 0){
            mem.addEmotion();
            return messages.get(Wish(s));
        }
        mem.minEmotion();
        return null;
    }
    
    private void Fuzzy(Info info)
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
            mem.add(info, "longterm");
        } else {
            mem.minEmotion();
        }
    }
    
    private Info RandomSentence()
    {
    	String info = mem.GetShortMemory(Wish(mem.getShortLength()));
        if (info == null){
            return Induction(new Info("longterm"));
        }
        return new Info(info);
    }
    
    private int Wish(int length) // todo: this function is wrong
    {
        return ThreadLocalRandom.current().nextInt(0, length);
    }
    
     public static BufferedImage Mat2BufferedImage(Mat mat) {    
        byte[] data = new byte[mat.width() * mat.height() * (int)mat.elemSize()];    
        int type;
        mat.get(0, 0, data);    
        switch (mat.channels()) {      
            case 1:      
                type = BufferedImage.TYPE_BYTE_GRAY;      
                break;      
            case 3:      
                type = BufferedImage.TYPE_3BYTE_BGR;      
                byte b;      
                for(int i=0; i<data.length; i=i+3) {      
                    b = data[i];      
                    data[i] = data[i+2];      
                    data[i+2] = b;      
                }      
                break;      
            default:      
                throw new IllegalStateException("Unsupported number of channels");    
        }      
        BufferedImage out = new BufferedImage(mat.width(), mat.height(), type);    
        out.getRaster().setDataElements(0, 0, mat.width(), mat.height(), data);    
        return out;
    }
    
    public static String Image2Base64(BufferedImage image) {  
        ByteArrayOutputStream baos = new ByteArrayOutputStream();  
        if (image != null) {  
            try {  
                ImageIO.write(image, "jpg", baos);  
                return Base64.getEncoder().encodeToString(baos.toByteArray());  
            } catch( IOException ex ) {  
                Logger.getLogger(AIBaseInput.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
        return null;
    }  

    @Override
    public void ChangeShort()
    {
        ((AIBaseMemory)mem).search("longterm").forEach((item) -> {
            mem.SaveShort(item.getPayload(), Wish(mem.getShortLength()));   
            Wait(10 * Math.pow(Math.E, mem.getEmotion()));
        });
    }

    @Override
    public void run() {
        Thread Mutation = new Thread(){
            @Override
            public void run(){
                while(true){
                    ChangeShort();
                    Wait(dt);
                }
            }
        };
        Mutation.start();
        while(true){
            ProcessMessages();
            mem.CleanClients();
            loop();
            Wait(dt);
        }
    }
    
    abstract protected void MessagesLogic(Info info);
}
