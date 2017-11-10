package AI;

import AI.Models.Computer;
import AI.Models.Info;
import AI.Models.WebsocketServer;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

        
/**
 * This is the memory class of AI.
 * 
 * @author X. Wang 
 * @version 1.0
 */
public class AIBaseMemory
{
    // instance variables
    private final String[] shortterm;
    private final double[] emotions;
    private final ConcurrentHashMap<String, List<Info>> dict = new ConcurrentHashMap<>();
    private DatagramSocket socket;
    private final static String LOG = "log.txt";
    private final WebsocketServer server;
    
    /**
     * Constructor for objects of class AIMemory
     */
    public AIBaseMemory()
    {
        // Initialize instance variables
        shortterm = new String[20];
        emotions = new double[4];
        try {
            socket = new DatagramSocket(8000);
        } catch (SocketException ex) {
            Logger.getLogger(AIBaseMemory.class.getName()).log(Level.SEVERE, null, ex);
        }
        server = new WebsocketServer(9000);
    }
    
    public void SaveShort(String x, int n)
    {
        shortterm[n%shortterm.length] = x;    
    }

    public String GetShortMemory(int j)
    {
        if (shortterm.length>j&&j>0)
            return shortterm[j];
        else
            return null;
    }
    
    public int getShortLength()
    {
        return shortterm.length;
    }
    
    public void addInfo(Info info, String key){
        if(info!=null&&key!=null)
            search(key).add(info);
    }
    
    public Info dequeFirst(String key){
        List<Info> messages = search(key);
        if (messages.size()>0)
            return messages.remove(0);
        else 
            return null;
    }
    
    public Info dequeLast(String key){
        List<Info> messages = search(key);
        int length = messages.size();
        if (length>0)
            return messages.remove(length-1);
        else
            return null; 
    }
    
    public Info getLast(String key){
        List<Info> messages = search(key);
        int length = messages.size();
        if (length>0)
            return messages.get(length-1);
        else 
            return null;
    }

    public void setEmotions(int j, double y)
    {
        emotions[j] = y;
    }
    
    public double getEmotions(int j){
        return emotions[j];
    }
    
    public List<Info> search(String key)
    {
        if (dict.containsKey(key))
            return dict.get(key);
        else
        {
            List<Info> temp = new ArrayList<>();
            dict.put(key,temp);
            return temp;
        }
    }
    
    public void removeAll(String key){
        if (dict.containsKey(key)){
            dict.get(key).clear();
        }
    }
    
    public Enumeration<String> getKeys(){
        return dict.keys();
    }
    
    public void ReceiveFromNetwork(int bufferSize){
        byte[] buffer = new byte[bufferSize];
        DatagramPacket inPacket = new DatagramPacket(buffer, bufferSize);
        try {
            socket.receive(inPacket);
        } catch (IOException ex) {
            Logger.getLogger(AIBaseMemory.class.getName()).log(Level.SEVERE, null, ex);
        }
        String[] info = new String(inPacket.getData()).split(";");
        if("subscribe".equals(info[0]))
            addInfo(new Info(new Computer(inPacket.getSocketAddress())), "networkClients");
        else
            addInfo(new Info(info[0]), "incomingMessages");
    } 
    
    public String getLogPath(){
        return LOG;
    }
    
    public void AddWebsocketClient(){
        addInfo(new Info(new Computer(server.WaitOnConnection())), "networkClients");
    }
    
    public void ReceiveFromWebsocket(){
        List<Info> list = search("networkClients");
        for(int i=list.size()-1;i>=0;i--){
            if(!list.get(i).isOnline()){
                list.remove(i);
            } else {
                if(!list.get(i).isStart()){
                    final Info info = list.get(i);
                    Thread thread;
                    thread = new Thread(){
                        @Override
                        public void run(){
                            while(info.isOnline())
                                addInfo(new Info(info.Receive()), "incomingMessages");
                        }
                    };
                    thread.start();
                }
            }
        }
    }
}