
package AIBase.Models;

import AI.Models.InfoZero;
import org.opencv.core.Mat;
import org.opencv.videoio.VideoCapture;

/**
 *
 * @author X. Wang
 */
public class Info extends InfoZero {
    private final Mat image;
    private final Node computer;
    private final VideoCapture cap;
    
    public Info(VideoCapture cap){
        super(null);
        this.cap = cap;
        image = null;
        computer = null;
    }
    
    public Info(String name){
        super(name);
        image = null;
        computer = null;
        cap = null;
    }
    
    public Info(Mat image){
        super(null);
        this.image = image;
        computer = null;
        cap = null;
    }
    
    public Info(Node computer){
        super(null);
        this.computer = computer;
        //computer.start();
        image = null;
        cap = null;
    }
    
    public Mat getImage(){
        return image;
    }
    
    public boolean isOnline(){
        if (computer != null)
            return computer.isOnline();
        return false;
    }
    
    public void send(Info info){
        if(computer != null){
            computer.send(info);
        }
    }
    
    public String Receive(){
        if(computer != null){
            return computer.getInput();
        }
        return null;
    }
    
    public void close(){
        if(cap != null){
            cap.release();
        }
    }
}
