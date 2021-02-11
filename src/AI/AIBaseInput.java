package AI;
/**
 * This is the input class of AI.
 * 
 * @author X. Wang 
 * @version 1.0
 */

import AI.Models.Computer;
import AI.Models.Info;
import AI.Models.WebsocketServer;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.apache.http.ParseException;
import org.json.JSONArray;
import org.opencv.core.Mat;
import org.opencv.videoio.VideoCapture;

public abstract class AIBaseInput extends AIZeroInput
{
    /**
     * This is the initialization of AIInput class 
     */
    
    /**
     * Constructor for objects of class AIInput
     * @param mem
     */
    public AIBaseInput(AIBaseMemory mem)
    {
        super(mem);
        try {
      JSONArray arr = mem.Wikipedia("AI");
for (int i = 0; i < arr.getJSONArray(3).length(); i++)
{
    System.out.println(arr.getJSONArray(3).get(i));
}
    } catch (ParseException ex) {
        Logger.getLogger(AIBaseInput.class.getName()).log(Level.SEVERE, null, ex);
    }
    }
    
 WebsocketServer server = new WebsocketServer(8090);
    protected void getImageFromWebcam(VideoCapture cap, String name){
        Mat image = new Mat();
        Info client = new Info(new Computer(server.WaitOnConnection()));
        while(true){
        cap.read(image);
        if(!image.empty()){
            //mem.addInfo(new Info(image), name);
               client.send(new Info(AIBaseLogic.Image2Base64(AIBaseLogic.Mat2BufferedImage(image))));
            }
        }
    }
    
    private void ImportMemoryTxt(){
        try {
            try (BufferedReader log = new BufferedReader(new FileReader(mem.getLogPath() + "log.txt"))){
                String memory = log.readLine();
                if(memory != null){
                    mem.ImportTxt(mem.getLogPath() + memory);
                }
            }
        } catch (IOException ex) {
            Logger.getLogger(AIBaseInput.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    
    private void ImportMemory(){
        try {
            try (BufferedReader log = new BufferedReader(new FileReader(mem.getLogPath() + "log.txt"))){
                String memory = log.readLine();
                if(memory != null){
                    mem.Import(mem.getLogPath() + memory);
                }
            }
        } catch (IOException ex) {
            Logger.getLogger(AIBaseInput.class.getName()).log(Level.SEVERE, null, ex);
            ImportMemoryTxt();
        }
    }

    @Override
    public void run() {
        ImportMemory();
        Thread ReceiveFromNetwork = new Thread(){
            @Override
            public void run(){
                while(true)
                    mem.ReceiveFromNetwork(BUFFER_SIZE);
            }
        };
        ReceiveFromNetwork.start();
        Thread AddWebsocketClient = new Thread(){
            @Override
            public void run(){
                while(true){
                    mem.AddWebsocketClient();
                }
            }
        };
        AddWebsocketClient.start();
        Thread  persistence = new Thread(){
            @Override
            public void run(){
                while(true){
                    ((AIBaseMemory)mem).getHeadlines().forEach((headline) -> {
                        System.out.println(headline.attr("title") + " - " + headline.absUrl("href"));
                    });
                        AIBaseLogic.Wait(24 * 60 * 60);
                }
            }
        };
        persistence.start();
        Thread();
    }
    
    @Override
    abstract protected void Thread();
}