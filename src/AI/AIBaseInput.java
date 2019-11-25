package AI;
/**
 * This is the input class of AI.
 * 
 * @author X. Wang 
 * @version 1.0
 */

import AI.Models.Info;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.apache.http.HttpEntity;
import org.apache.http.HttpHost;
import org.apache.http.HttpResponse;
import org.apache.http.ParseException;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.util.EntityUtils;
import org.json.JSONArray;
import org.json.JSONObject;

import org.opencv.core.Mat;
import org.opencv.videoio.VideoCapture;

public abstract class AIBaseInput implements Runnable
{
    /**
     * This is the initialization of AIInput class 
     */
    protected final AIBaseMemory mem;
    private final static int BUFFER_SIZE = 1024;
    private HttpGet getRequest;
    
    /**
     * Constructor for objects of class AIInput
     * @param mem
     */
    public AIBaseInput(AIBaseMemory mem)
    {
    	this.mem = mem;
        try {
      HttpHost target = mem.getTarget();
      getRequest = new HttpGet("/w/api.php?action=opensearch&search=AI");
      HttpResponse httpResponse = mem.getHTTP().execute(target, getRequest);
      HttpEntity entity = httpResponse.getEntity();
      if (entity != null) {
        JSONObject obj = new JSONObject("{\"result\":"+EntityUtils.toString(entity)+"}");
        JSONArray arr = obj.getJSONArray("result");
for (int i = 0; i < arr.getJSONArray(3).length(); i++)
{
    System.out.println(arr.getJSONArray(3).get(i));
}
      }
    } catch (IOException | ParseException ex) {
        Logger.getLogger(AIBaseInput.class.getName()).log(Level.SEVERE, null, ex);
    }
    }
    
    protected void getImageFromWebcam(VideoCapture cap, String name){
        Mat image = new Mat();
        cap.read(image);
        if(!image.empty())
            mem.addInfo(new Info(image), name);
    }
    
    private void ImportMemoryTxt(){
        try {
            try (BufferedReader log = new BufferedReader(new FileReader(mem.getLogPath() + "log.txt"))){
                String memory = log.readLine();
                if(memory != null)
                    mem.ImportTxt(mem.getLogPath() + memory);
            }
        } catch (IOException ex) {
            Logger.getLogger(AIBaseInput.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    
    private void ImportMemory(){
        try {
            try (BufferedReader log = new BufferedReader(new FileReader(mem.getLogPath() + "log.txt"))){
                String memory = log.readLine();
                if(memory != null)
                    mem.Import(mem.getLogPath() + memory);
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
        //ReceiveFromNetwork.start();
        Thread AddWebsocketClient = new Thread(){
            @Override
            public void run(){
                while(true)
                    mem.AddWebsocketClient();
            }
        };
        AddWebsocketClient.start();
        Thread  persistence = new Thread(){
            @Override
            public void run(){
                while(true){
                    try {
      HttpHost target = mem.getTarget();
      getRequest = new HttpGet("/wiki/Main_Page");
      HttpResponse httpResponse = mem.getHTTP().execute(target, getRequest);
      HttpEntity entity = httpResponse.getEntity();
      if (entity != null) {
        System.out.println(EntityUtils.toString(entity));
      }
    } catch (IOException | ParseException ex) {
        Logger.getLogger(AIBaseInput.class.getName()).log(Level.SEVERE, null, ex);
    } finally {
      // When HttpClient instance is no longer needed,
      // shut down the connection manager to ensure
      // immediate deallocation of all system resources
      mem.getHTTP().getConnectionManager().shutdown();
    }
                    AIBaseLogic.Wait(24 * 60 * 60);
                }
            }
        };
        persistence.start();
        Thread();
    }
    
    abstract protected void Thread();
}