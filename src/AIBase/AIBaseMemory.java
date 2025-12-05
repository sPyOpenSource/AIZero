
package AIBase;

import AI.AIZeroMemory;
import AIBase.Models.Node;
import AIBase.Models.Info;
import AIBase.util.WebsocketServer;
import static AIBase.util.RemoteClass.BS_PACKET_REMOTE_GAME_QUERY;
import static AIBase.util.RemoteClass.BS_PACKET_REMOTE_GAME_RESPONSE;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.net.URL;
import java.net.HttpURLConnection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import org.json.JSONArray;
import org.jsoup.Jsoup;
import org.jsoup.select.Elements;
 
/**
 * This is the memory class of AI.
 * 
 * @author X. Wang 
 * @version 1.0
 */
public class AIBaseMemory extends AIZeroMemory
{
    // instance variables
    private ConcurrentHashMap<String, List<Info>> dict = new ConcurrentHashMap<>();
    private DatagramSocket socket;
    private final WebsocketServer server;
    private String target = "https://en.wikipedia.org";
    
    /**
     * Constructor for objects of class AIMemory
     */
    public AIBaseMemory()
    {
        // Initialize instance variables
        super();
        try {
            socket = new DatagramSocket(9000); //todo: safety test
            socket.setBroadcast(true);
        } catch (SocketException ex) {
            Logger.getLogger(AIBaseMemory.class.getName()).log(Level.SEVERE, null, ex);
        }
        server = new WebsocketServer(9090); //todo: safety test
    }
    
    public void add(Info info, String key){
        String[] tokens = key.split(" ");
        if (tokens.length > 1) {
          for(int i = 1; i < tokens.length; i++){
              add(new Info(tokens[i]), tokens[i-1]);
          }
        }
        key = tokens[-1];
        tokens = info.getPayload().split(" ");
        if(tokens.length > 1){
            for (String token : tokens) {
                add(new Info(token), key);
                key = token;
            }
        } else {
            search(key).add(info);
        }
    }
    
    public void broadcast(){
        try {
            byte[] sendData = new byte[1];
            sendData[0] = BS_PACKET_REMOTE_GAME_QUERY;
            
            DatagramPacket sendPacket = new DatagramPacket(sendData, sendData.length, InetAddress.getByName("255.255.255.255"), 43210);
            socket.send(sendPacket);
        } catch (IOException ex) {
            Logger.getLogger(AIBaseMemory.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    
    @Override
    public Info dequeFirst(String key){
        List<Info> messages = search(key);
        if (!messages.isEmpty()){
            return messages.remove(0);
        }
        return null;
    }
    
    @Override
    public Info dequeLast(String key){
        List<Info> messages = search(key);
        int length = messages.size();
        if (length > 0){
            return messages.remove(length - 1);
        }
        return null;
    }
    
    @Override
    public Info getLast(String key){
        List<Info> messages = search(key);
        int length = messages.size();
        if (length > 0){
            return messages.get(length - 1);
        }
        return null;
    }
    
    public List<Info> search(String key)
    {
        if (dict.containsKey(key)){
            return dict.get(key);
        } else {
            List<Info> temp = new ArrayList<>();
            dict.put(key, temp);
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
    
    @Override
    public void ReceiveFromNetwork(int bufferSize){
        byte[] buffer = new byte[bufferSize];
        DatagramPacket inPacket = new DatagramPacket(buffer, bufferSize);
        try {
            socket.receive(inPacket);
        } catch (IOException ex) {
            Logger.getLogger(AIBaseMemory.class.getName()).log(Level.SEVERE, null, ex);
            return;
        }
        if (inPacket.getData().length > 1 &&
                inPacket.getData()[0] == BS_PACKET_REMOTE_GAME_RESPONSE) {
            // extract name
            String name = new String(
                    Arrays.copyOfRange(inPacket.getData(), 1, inPacket.getLength())
            );

            // if this one isnt on our list, add it and
            // inform the ui of its existence
            add(new Info(new Node(inPacket.getSocketAddress())), name);

            System.out.println(name);

        }
        String info = new String(buffer, 0, inPacket.getLength());
        System.out.println(inPacket.getSocketAddress());
        System.out.println(info);
        try {
            //DatagramSocket socket = new DatagramSocket(9040);
            //AIBaseLogic.Wait(5);
            //socket.send(inPacket);
            AIBaseLogic.Wait(5);
            socket.send(inPacket);
        } catch (SocketException ex) {
            Logger.getLogger(AIBaseMemory.class.getName()).log(Level.SEVERE, null, ex);
        } catch (IOException ex) {
            Logger.getLogger(AIBaseMemory.class.getName()).log(Level.SEVERE, null, ex);
        }
       
        if("subscribe".equals(info)){
            add(new Info(new Node(inPacket.getSocketAddress())), "networkClients");
        } else {
            add(new Info(info), "incomingMessages");
        }
    }
    
    @Override
    public void AddWebsocketClient(){
        final Info info = new Info(new Node(server.WaitOnConnection()));
        add(info, "networkClients");
        Thread thread = new Thread(){
            @Override
            public void run(){
                while(info.isOnline()){
                    String message = info.Receive();
                    if (message != null){
                        add(new Info(message), "incomingMessages");
                    }
                }
            }
        };
        thread.start();
    }
    
    @Override
    public void CleanClients(){
        for(Iterator<Info> iterator = search("networkClients").iterator(); iterator.hasNext();){
            Info client = iterator.next();
            if(!client.isOnline()){
                iterator.remove();
            }
        }
    }
    
    @Override
    public void Save(String file){
        try (ObjectOutputStream memory = new ObjectOutputStream(new FileOutputStream(new File(file + ".dict")))){
            removeAll("networkClients");
            removeAll("colorCameraImages");
            removeAll("depthCameraImages");
            removeAll("the webcam");
            memory.writeObject(dict);
        } catch (IOException ex) {
            Logger.getLogger(AIBaseMemory.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    
    @Override
    public void Import(String file){
        try (ObjectInputStream memory = new ObjectInputStream(new FileInputStream(new File(file + ".dict")))){
            dict = (ConcurrentHashMap<String, List<Info>>) memory.readObject();
        } catch (IOException | ClassNotFoundException ex) {
            Logger.getLogger(AIBaseMemory.class.getName()).log(Level.SEVERE, null, ex);
            ImportBackup(file);
        }
    }
    
    @Override
    public void ImportBackup(String file){
        try (BufferedReader memory = new BufferedReader(new FileReader(file + ".txt"))){
            String line;
            while((line = memory.readLine()) != null){
                String[] pair = line.split("::");
                if (pair.length == 2){
                    add(new Info(pair[1]), pair[0]);
                } else {
                    add(new Info(""), pair[0]);
                }
            }
        } catch (IOException ex) {
            Logger.getLogger(AIBaseMemory.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    
    public JSONArray Wikipedia(String item){
        try {
            URL entity =  new URL(target + "/w/api.php?action=opensearch&search=" + item);
            HttpURLConnection connection = (HttpURLConnection) entity.openConnection();
            // 3. Configure the connection (optional: set method)
            //connection.setRequestMethod("GET"); 
            
            // 4. Set the header(s)
            // The setRequestProperty method is used to set a general request property (header)
            connection.addRequestProperty("User-Agent", "Mozilla/5.0");
            //connection.setRequestProperty("Accept", "application/json");
            int responseCode = connection.getResponseCode();
            //System.out.println("Response Code: " + responseCode);
            if (responseCode == HttpURLConnection.HTTP_OK) {
                BufferedReader in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                String response = in.lines().collect(Collectors.joining());
                in.close();
                //System.out.println(response);
                return new JSONArray(response);
            }
        } catch (IOException ex) {
            Logger.getLogger(AIBaseMemory.class.getName()).log(Level.SEVERE, null, ex);
        }
        return null;
    }
    
    public Elements getHeadlines(){
        try {
            return Jsoup.connect(target).get().select("#mp-itn b a");
        } catch (IOException ex) {
            Logger.getLogger(AIBaseMemory.class.getName()).log(Level.SEVERE, null, ex);
        }
        return null;
    }
}