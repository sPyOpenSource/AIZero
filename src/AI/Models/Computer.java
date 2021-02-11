/*
 * Copyright (C) 2016 X. Wang
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package AI.Models;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.Socket;
import java.net.SocketAddress;
import java.net.SocketException;

import java.util.Arrays;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 *
 * @author X. Wang
 */
public class Computer extends Thread {
    private DatagramSocket socket;
    private boolean isOnline = false;
    private final Socket webSocket;
    private final SocketAddress client;
    private static final int BUFFER_SIZE = 131;
    
    public Computer(SocketAddress client){
        try {
            socket = new DatagramSocket();
            socket.connect(client);
            isOnline = true;
        } catch (SocketException ex) {
            Logger.getLogger(Computer.class.getName()).log(Level.SEVERE, null, ex);
        }
        this.client = client;
        webSocket = null;
    }
    
    public Computer(Socket webSocket){
        this.webSocket = webSocket;
        client = null;
        socket = null;
            isOnline = true;
    }
    
    public boolean isOnline(){
        return isOnline;
    }
    
    public void send(Info info){
        if (isOnline()){
            if(socket == null){
                try {
                    OutputStream out = webSocket.getOutputStream();
                    byte[] response = info.getPayload().getBytes("UTF-8");
                    byte[] message = new byte[4];
                    message[0] = (byte)129;
                    if(response.length > 0xffff){
                        message[1] = (byte)127;
                    System.out.println(response.length);
                    } else if(response.length > 125){
                        message[1] = (byte)126;
                    message[2] = (byte)(response.length >> 8);
                    message[3] = (byte)response.length;
                    out.write(message, 0, 4);
                }else {
                        message[1] = (byte)response.length;
                        out.write(message, 0, 2);
                    }
                    out.write(response, 0, response.length);
                } catch (IOException ex) {
                    Logger.getLogger(WebsocketServer.class.getName()).log(Level.SEVERE, null, ex);
                    isOnline = false;
                }
            } else {
                byte[] outMessage = info.getPayload().getBytes();
                DatagramPacket outPacket = new DatagramPacket(outMessage, outMessage.length, client);
                try {
                    socket.send(outPacket);
                } catch (IOException ex) {
                    Logger.getLogger(Computer.class.getName()).log(Level.SEVERE, null, ex);
                    isOnline = false;
                }
            }
        }
    }
    
    public void run(){
        /*while(true){
                getInput();
        }*/
    }
    
    public String getInput(){
        try {
            InputStream in = webSocket.getInputStream();
        if(in != null){
                byte[] buffer = new byte[BUFFER_SIZE];
                in.read(buffer, 0, BUFFER_SIZE);
                if (buffer[0] == -127){
                    byte[] key = Arrays.copyOfRange(buffer, 2, 6);
                    int length = (buffer[1] & 0xff) - 128;
                    byte[] decode = new byte[length];
                    for(int i = 0; i < length; i++){
                        decode[i] = (byte)(buffer[i + 6] ^ key[i & 0x3]);
                    }
                    //System.out.println(Arrays.toString(buffer));
                    return new String(decode);
                } else if(buffer[0] == 0){
                    //isOnline = false;
                }
        }
                } catch (IOException ex) {
            Logger.getLogger(Computer.class.getName()).log(Level.SEVERE, null, ex);
            isOnline = false;
        }
        return null;
    }
}