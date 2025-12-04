
package test;

import AIBase.AIBaseMemory;
import AI.Models.Vector3D;
import AIBase.Models.Info;
import AIBase.Models.Node;
import AIBase.util.VectorFilter;
import AIBase.Models.VectorMat;
import AIBase.util.KalmanFilter;
import AIBase.util.NeuralNetwork;

import org.junit.Test;
import org.opencv.core.CvType;
import org.opencv.core.Mat;

import java.net.Socket;

import junit.framework.TestCase;
import static junit.framework.TestCase.assertEquals;

/**
 *
 * @author X. Wang
 */
public class JUnitTest extends TestCase{
    private final static AIBaseMemory MEMORY = new AIBaseMemory();
    
    public JUnitTest(){
        //System.load("/home/spy/Source/C/opencv/build/lib/libopencv_java412.so");
    }

    @Test
    public void testIncomingMessages(){
        System.out.println("* JUnitTest: memoryTestIncomingMessages()");
        MEMORY.add(new Info("configure:test"), "incomingMessages");
        assertEquals("configure:test", MEMORY.dequeFirst("incomingMessages").getPayload());
    }
    
    @Test
    public void testOutgoingMessages2ArduinoDequeLast(){
        System.out.println("* JUnitTest: memoryTestOutgoingMessages2ArduinoDequeLast()");
        MEMORY.add(new Info("test1"), "outgoingMessages2Arduino");
        assertEquals("test1", MEMORY.dequeLast("outgoingMessages2Arduino").getPayload());
    }
    
    @Test
    public void testConfiguresGetLast(){
        System.out.println("* JUnitTest: memoryTestConfiguresGetLast()");
        MEMORY.add(new Info("test2"), "configures");
        assertEquals("test2", MEMORY.dequeLast("configures").getPayload());
    }
    
    @Test
    public void testVector3D(){
        Vector3D vector = new Vector3D(1.0, 1.0, 1.0);
        System.out.println("* JUnitTest: testVector3D()");
        assertEquals(vector.Dot(vector), 3.0);
        assertEquals(vector.cross(vector).Compare(new Vector3D(0.0, 0.0, 0.0)), true);
        vector.Normalize();
        assertEquals(vector.getUnitVector().Compare(vector), true);
        vector.Sub(vector);
        assertEquals(vector.Compare(new Vector3D(0.0, 0.0, 0.0)), true);
    }
    
    @Test
    public void testInfo(){
        Info info = new Info("test");
        System.out.println("* JUnitTest: testInfo()");
        assertEquals(info.getPayload(), "test");
        assertEquals(info.isOnline(), false);
    }
    
    @Test
    public void testComputer(){
        Node COMPUTER = new Node(new Socket());
        System.out.println("* JUnitTest: testComputer()");
        
        String test = COMPUTER.getInput();
        assertEquals(test, null);
        assertEquals(COMPUTER.isOnline(), false);
    }
    
    @Test
    public void testKalmanFilterZero(){
        System.out.println("* JUnitTest: testKalmanFilter()");
        VectorFilter filter = new VectorFilter(10, 10, 0.0001, 0.1, 0.02);
        filter.init(new Vector3D(0.0, 0.0, 0.0),new Vector3D(0.0, 0.0, 0.0));
        VectorMat X = filter.Filter(new Vector3D(0.0, 0.0, 0.0),new Vector3D(0.0, 0.0, 0.0));
        assertEquals(X.getVector(0).Compare(new Vector3D(0.0, 0.0, 0.0)),true);
        assertEquals(X.getVector(1).Compare(new Vector3D(0.0, 0.0, 0.0)),true);
    }
    
    @Test
    public void testKalmanFilter(){
        System.out.println("* JUnitTest: testKalmanFilter()");
        VectorFilter filter = new VectorFilter(10, 10, 0.0001, 0.1, 0.02);
        filter.init(new Vector3D(1.0, 100.0, 0.001),new Vector3D(0.0, 0.0, 0.0));
        VectorMat X = filter.Filter(new Vector3D(1.0, 1.0, 1.0), new Vector3D(1.0, 1.0, 1.0));
        assertEquals(X.getVector(0).Compare(new Vector3D(0.00999950003699695, 0.999950003699695, 9.99950003699695E-6)), true);
        assertEquals(X.getVector(1).Compare(new Vector3D(0.0, 0.0, 0.0)), true);
    }
    
    @Test
    public void testKalmanFilterTwoTimes(){
        System.out.println("* JUnitTest: testKalmanFilter()");
        KalmanFilter kalmanFilter = new KalmanFilter(10, 10, 0.0001, 0.1, 0.02);
        kalmanFilter.init(0.001, 0.1);
        Mat Z = Mat.ones(2, 1, CvType.CV_64F);
        kalmanFilter.Filter(Z);
        Mat X = kalmanFilter.Filter(Z);
        assertEquals(X.get(0, 0)[0], 0.9995027486256873);
        assertEquals(X.get(1, 0)[0], 0.7);
    }
    
    @Test
    public void testKalmanFilterThreeTimes(){
        System.out.println("* JUnitTest: testKalmanFilter()");
        KalmanFilter kalmanFilter = new KalmanFilter(10, 10, 0.0001, 0.1, 0.02);
        kalmanFilter.init(0.001, 0.1);
        Mat Z = Mat.ones(2, 1, CvType.CV_64F);
        kalmanFilter.Filter(Z);
        kalmanFilter.Filter(Z);
        Mat X = kalmanFilter.Filter(Z);
        assertEquals(X.get(0, 0)[0], 1.0000072887467968);
        assertEquals(X.get(1, 0)[0], 0.9181553136480118);
    }
    
    @Test
    public void testKalmanFilterManyTimes(){
        System.out.println("* JUnitTest: testKalmanFilter()");
        KalmanFilter kalmanFilter = new KalmanFilter(10, 10, 0.0001, 0.1, 0.02);
        kalmanFilter.init(0.001, 0.1);
        Mat Z = Mat.ones(2, 1, CvType.CV_64F);
        for(int i = 0; i < 100; i++)
            kalmanFilter.Filter(Z);
        Mat X = kalmanFilter.Filter(Z);
        assertEquals(X.get(0, 0)[0], 1.0000099933988171);
        assertEquals(X.get(1, 0)[0], 0.9999464388129045);
    }
    
    @Test
    public void testKalmanFilterXManyTimes(){
        System.out.println("* JUnitTest: testKalmanFilter()");
        KalmanFilter kalmanFilter = new KalmanFilter(10, 10, 0.0001, 0.1, 0.02);
        kalmanFilter.init(0.7, 0.0);
        Mat Z = new Mat(2, 1, CvType.CV_64F);
        Z.put(0, 0, 1d, 0);
        for(int i = 0; i < 100000; i++)
            kalmanFilter.Filter(Z);
        Mat X = kalmanFilter.Filter(Z);
        assertEquals(X.get(0, 0)[0], 1.0);
        assertEquals(X.get(1, 0)[0], 0.0);
    }
    
    @Test
    public void testNeuralNetwork() {    
        System.out.println("* JUnitTest: testNeuralNetwork()");
        int length = 4;

        Mat X = new Mat(length, 2, CvType.CV_64F);
        Mat Y = new Mat(length, 1, CvType.CV_64F);
        
        int nodes = 4;
        
        NeuralNetwork neuralNetwork = new NeuralNetwork(nodes, length, 3);

        for (int i = 0; i < 100000; i++) {
            X.put(0, 0, 0d, 0d, 0d, 1d, 0d, 0d, 1d, 1d);
            Y.put(0, 0, 0d, 1d, 0d, 0d);
            neuralNetwork.Training(X, Y);
            X.put(0, 0, 0d, 0d, 0d, 1d, 1d, 0d, 1d, 1d);
            Y.put(0, 0, 0d, 1d, 1d, 0d);
            neuralNetwork.Training(X, Y);
        }
        
        X.put(0, 0, 0d, 0d, 0d, 1d, 1d, 0d, 1d, 1d);
        neuralNetwork.Predict(X);
        neuralNetwork.Print();
        X.put(0, 0, 0d, 0d, 0d, 1d, 0d, 0d, 1d, 1d);
        neuralNetwork.Predict(X);
        neuralNetwork.Print();
    }
}
