/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package AI.util;


import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketAddress;
import java.net.SocketException;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;
import java.util.logging.Logger;

/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */

/**
 *
 * @author X. Wang
 */
public class RemoteClass {
    public static final int BS_REMOTE_ERROR_VERSION_MISMATCH          = 0;
    public static final int BS_REMOTE_ERROR_GAME_SHUTTING_DOWN        = 1;
    public static final int BS_REMOTE_ERROR_NOT_ACCEPTING_CONNECTIONS = 2;

    public static final int REMOTE_MSG_ID_REQUEST     = 2;
    public static final int REMOTE_MSG_ID_RESPONSE    = 3;
    public static final int REMOTE_MSG_DISCONNECT     = 4;
    public static final int REMOTE_MSG_STATE          = 5;
    public static final int REMOTE_MSG_STATE_ACK      = 6;
    public static final int REMOTE_MSG_DISCONNECT_ACK = 7;
    public static final int REMOTE_MSG_STATE2         = 10;

    public static final int BS_REMOTE_STATE_PUNCH = 1;
    public static final int BS_REMOTE_STATE_JUMP  = 1 << 1;
    public static final int BS_REMOTE_STATE_THROW = 1 << 2;
    public static final int BS_REMOTE_STATE_BOMB  = 1 << 3;
    public static final int BS_REMOTE_STATE_MENU  = 1 << 4;
    // (bits 6-10 are d-pad h-value and bits 11-15 are dpad v-value)

    public static final int BS_REMOTE_STATE2_MENU  = 1;
    public static final int BS_REMOTE_STATE2_JUMP  = 1 << 1;
    public static final int BS_REMOTE_STATE2_PUNCH = 1 << 2;
    public static final int BS_REMOTE_STATE2_THROW = 1 << 3;
    public static final int BS_REMOTE_STATE2_BOMB  = 1 << 4;
    public static final int BS_REMOTE_STATE2_RUN   = 1 << 5;

    public static final int BS_PACKET_REMOTE_GAME_QUERY    = 8;
    public static final int BS_PACKET_REMOTE_GAME_RESPONSE = 9;
  
    public RemoteClass(DatagramSocket socket) {
        this._socket = socket;
        _requestID = ThreadLocalRandom.current().nextInt(24, 10000 + 1);
    }
    
    public static void main(String[] args){
        try {
            DatagramSocket socket = new DatagramSocket();
            socket.setBroadcast(true);
            RemoteClass remote = new RemoteClass(socket);
            remote.Scanner();
        } catch (SocketException ex) {
            Logger.getLogger(RemoteClass.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    
    boolean _shuttingDown = false;
    String name;
    
    public void sendDisconnectPacket() {
        if (_id != -1) {
            byte[] data = new byte[2];
            data[0] = REMOTE_MSG_DISCONNECT;
            data[1] = _id;
            try {
            _socket.send(new DatagramPacket(data, data.length, _serverEntries.get(name)));
            } catch (IOException e) {
            }
        }
    }

  private void _shipUnAckedStatesV2() {

    // if we don't have an id yet this is moot..
    if (_id == -1) {
      return;
    }

    // ok we need to ship out everything from their last requested state
    // to our current state.. (clamping at a reasonable value)
    if (_id != -1) {

      int statesToSend = (_nextState - _requestedState) & 0xFF;
      if (statesToSend > 11) {
        statesToSend = 11;
      }
      if (statesToSend < 1) {
        return;
      }

      byte[] data = new byte[150];
      data[0] = REMOTE_MSG_STATE2;
      data[1] = _id;
      data[2] = (byte) statesToSend; // number of states we have here

      int s = (_nextState - statesToSend) & 0xFF;

      data[3] = (byte) (s & 0xFF); // starting index

      // pack em in
      int index = 4;
      for (int i = 0; i < statesToSend; i++) {
        data[index++] = (byte) (_statesV2[s] & 0xFF);
        data[index++] = (byte) (_statesV2[s] >> 8);
        data[index++] = (byte) (_statesV2[s] >> 16);
        s = (s + 1) % 256;
      }
      if (_connected) {
        try {
          _socket.send(
              new DatagramPacket(data, 4 + 3 * statesToSend, _serverEntries.get(name)));
        } catch (IOException e) {

          _connected = false;

        }
      }
    }
  }
  
  void _doStateChangeV2(boolean force) {

    // compile our state value
    int s = _buttonStateV2; // buttons
    int hVal = (int) (256.0f * (0.5f + _dPadStateH * 0.5f));
    if (hVal < 0) {
      hVal = 0;
    } else if (hVal > 255) {
      hVal = 255;
    }

    int vVal = (int) (256.0f * (0.5f + _dPadStateV * 0.5f));
    if (vVal < 0) {
      vVal = 0;
    } else if (vVal > 255) {
      vVal = 255;
    }

    s |= hVal << 8;
    s |= vVal << 16;

    _statesV2[_nextState] = s;
    _nextState = (_nextState + 1) % 256;

    // if we're pretty up to date as far as state acks, lets go ahead
    // and send out this state immediately..
    // (keeps us nice and responsive on low latency networks)
    int unackedCount = (_nextState - _requestedState) & 0xFF; // upcast to
    // get unsigned
    if (unackedCount < 3) {
      _shipUnAckedStatesV2();
    }
  }
    
    private void _process() {

    // if we're shutting down but are still connected, keep sending
    // disconnects out
    if (_shuttingDown) {

      boolean finishUsOff = false;

      // shoot off another disconnect notice
      // once we're officially disconnected we can die
      if (!_connected) {
        finishUsOff = true;
      } else {
        sendDisconnectPacket();
      }
      if (finishUsOff) {
        // this should kill our read-thread
        _socket.close();
        return;
      }
    }

    // if we've got states we haven't heard an ack for yet, keep shipping 'em
    // out
    int stateDiff = (_requestedState - _nextState) & 0xFF;

    // if they've requested a state we don't have yet, we don't need to
    // resend anything
    if (stateDiff < 128) {
      // .. however we wanna shoot states at the server every now and then
      // even if we have no new states,
      // to keep from timing out and such..
      /*if (t - _lastNullStateTime > 3000) {
        _doStateChange(true);
      }*/
    } else {
      // ok we've got at least one state we haven't heard confirmation for
      // yet.. lets ship 'em out..
        _shipUnAckedStatesV2();

    }

    // if we don't have an ID yet, keep sending off those requests...
    if (_id == -1) {
      _sendIdRequest();
    }
  }
    
    Map<String, SocketAddress> _serverEntries = new HashMap<>();
    
    private Timer _processTimer;
    private int _nextState;
    private boolean _connected = false;
    private int _requestedState = 0;
    private short _buttonStateV2 = 0;
    private float _dPadStateH = 0.0f;
    private float _dPadStateV = 0.0f;
    private int[] _statesV2;
    private byte _id = -1;
    private final int _requestID;
    private final DatagramSocket _socket;

    public void _sendIdRequest() {
    if (_connected) {
      throw new AssertionError();
    }
    if (_id != -1) {
      throw new AssertionError();
    }

    // on new-style connections we include unique id info in our name so we
    // can be re-connected
    // if we disconnect
    String deviceName = "AI remote (linux)";
    
    byte[] nameBytes;
    nameBytes = deviceName.getBytes();
    int dLen = nameBytes.length;
    if (dLen > 99) {
      dLen = 99;
    }

    // send a hello on all our addrs
    //Logger.getLogger(TAG, "Sending ID Request");
    byte[] data = new byte[128];
    data[0] = REMOTE_MSG_ID_REQUEST;
    data[1] = 121; // old protocol version..
    data[2] = (byte) (_requestID & 0xFF);
    data[3] = (byte) (_requestID >> 8);
    data[4] = 50; // protocol version request (this implies we support
    // state-packet-2 if they do)
    int len = 5;
    for (int i = 0; i < dLen; i++) {
      data[5 + i] = nameBytes[i];
      len++;
    }
        try {
        DatagramPacket packet = new DatagramPacket(data, len, _serverEntries.get(name));
          _socket.send(packet);
        } catch (IOException e) {
          //Logger.getLogger(TAG, "Error on ID-request send: " + e.getMessage());
        } catch (NullPointerException e) {
          //Logger.getLogger(TAG, "Bad IP specified: " + e.getMessage());
        } catch (IllegalArgumentException e) {}

  }

  public void _readFromSocket(DatagramPacket packet) {
    byte[] buffer = packet.getData();
    int amt = packet.getLength();

    if (amt > 0) {
        switch (buffer[0]) {
            case REMOTE_MSG_ID_RESPONSE:
                if (amt == 3) {
                    if (_connected) {
                        return;
                    }
                    // for whatever reason .connect started behaving wonky in android 7
                    // or so
                    // ..(perhaps ipv6 related?..)
                    // ..looks like just grabbing the addr and feeding it to our outgoing
                    // datagrams works though
                    //_addr = packet.getAddress();
                    // hooray we have an id.. we're now officially connected
                    _id = buffer[1];
                    
                    // we said we support protocol v2.. if they respond with 100, they
                    // do too.
                    if(buffer[2] != 100){
                        System.out.println("error");
                    }
                    _nextState = 0; // start over with this ID
                    _connected = true;
                    if (_id == -1) {
                        throw new AssertionError();
                    }
                    System.out.println("connected");
                } else {
                    //Logger.getLogger(TAG, "INVALID ID RESPONSE!");
                }       break;
            case REMOTE_MSG_STATE_ACK:
                if (amt == 2) {
                    int stateDiff = (buffer[1] - _requestedState) & 0xFF; // upcast to
                    // positive
                    if (stateDiff > 0 && stateDiff < 128) {
                        _requestedState = (_requestedState + (stateDiff - 1)) % 256;
                        _requestedState = (_requestedState + 1) % 256;
                        if (_requestedState != (buffer[1] & 0xFF)) {
                            throw new AssertionError();
                        }
                    }
                }       break;
            case REMOTE_MSG_DISCONNECT_ACK:
                if (amt == 1) {
                    _connected = false;
                }       break;
            case REMOTE_MSG_DISCONNECT:
                if (amt == 2) {
                    // ignore disconnect msgs for the first second or two in case we're
                    // doing a quick disconnect/reconnect and some old ones come
                    // trickling in
                    {
                    String msg;
                        switch (buffer[1]) {
                        //msg = getString(R.string.versionMismatch);
                            case BS_REMOTE_ERROR_VERSION_MISMATCH:
                                break;
                        //msg = getString(R.string.gameShutDown);
                            case BS_REMOTE_ERROR_GAME_SHUTTING_DOWN:
                                break;
                        //msg = getString(R.string.gameFull);
                            case BS_REMOTE_ERROR_NOT_ACCEPTING_CONNECTIONS:
                                break;
                        //msg = getString(R.string.disconnected);
                            default:
                                break;
                        }
                    
                    _connected = false;
                }
                }       break;
            default:
                break;
        }
    }
  }
  
    public void Scanner(){
        // start our timer to send out query packets, etc
    _processTimer = new Timer();
    _processTimer.schedule(new TimerTask() {
      @Override
      public void run() {
        // when this timer fires, tell our process thread to run
        Thread _scannerThread = new Thread(() -> {
            // send broadcast packets to all our network
            // interfaces to find games
            try {
                
                byte[] sendData = new byte[1];
                sendData[0] = BS_PACKET_REMOTE_GAME_QUERY;
                    
                DatagramPacket sendPacket = new DatagramPacket(sendData, sendData.length, InetAddress.getByName("255.255.255.255"), 43210);
                _socket.send(sendPacket);

            } catch (IOException ex) {
                //LogThread.log("", ex, ScanActivity.this);
            }
        });
        _scannerThread.start();
      }
    }, 0, 1000);
    
    while (true) {
            try {
                byte[] buf = new byte[256];
                DatagramPacket packet = new DatagramPacket(buf, buf.length);
                _socket.receive(packet);
                Thread _scannerThread = new Thread(() -> {
                    _readFromSocket(packet);
                    // if this is a game response packet...
                    if (packet.getData().length > 1 &&
                            packet.getData()[0] == BS_PACKET_REMOTE_GAME_RESPONSE) {
                        // extract name
                        String s = new String(
                                Arrays.copyOfRange(packet.getData(), 1, packet.getLength()));

                        // if this one isnt on our list, add it and
                        // inform the ui of its existence
                        if (!_serverEntries.containsKey(s)) {
                            _serverEntries.put(s, packet.getSocketAddress());
                            // hmm should we store its address only
                            // when adding or every time
                            // we hear from them?..
                            name = s;
                            System.out.println(s);
                            Game();
                        }
                    }
                });
                _scannerThread.start();
            } catch (IOException e) {
                // assuming this means the socket is closed..                
                break;
            } catch (ArrayIndexOutOfBoundsException e) {
                //LogThread.log("Got excessively sized datagram packet", e, ScanActivity.this);
            }
        }
    }
    
  public void Game() {
        // kick off an id request... (could just wait for the process
        // timer to do this)
        if (_id == -1) {
            _sendIdRequest();
        }

        _processTimer = new Timer();
        _processTimer.schedule(new TimerTask() {
            @Override
            public void run() {
                Thread _processThread = new Thread(() -> {
                    _process();
                });
                _processThread.start();
            }
        }, 0, 100);
  }
}
