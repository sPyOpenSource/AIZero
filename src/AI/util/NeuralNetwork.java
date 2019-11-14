/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package AI.util;

import org.opencv.core.Mat;
import org.opencv.core.Core;
import org.opencv.core.Scalar;

public class NeuralNetwork {
    private static final Scalar gamma = new Scalar(0.01);
    private static final Mat Z1 = new Mat(), A1 = new Mat(), Z2 = new Mat(), A2 = new Mat(), dZ2 = new Mat(), dW2 = new Mat(), db2 = new Mat(), dZ1 = new Mat(), dW1 = new Mat(), db1 = new Mat();

    public static void Training(Mat X, Mat W1, Mat b1, Mat W2, Mat b2, int i, Mat Y, int m) {
        ForwardProp(X, W1, b1, W2, b2, i);
        
        // Back Prop
        //LAYER 2
        Core.subtract(A2, Y.t(), dZ2);
        BackProp(A1.t(), m, dZ2, dW2, db2);
        
        //LAYER 1
        Core.pow(A1, 2, A1);
        Core.subtract(A1, new Scalar(1), A1);
        Core.multiply(A1, new Scalar(-1), A1);
        Core.multiply(dot(W2.t(), dZ2), A1, dZ1);
        BackProp(X, m, dZ1, dW1, db1);
        
        // G.D
        GD(dW1, db1, W1, b1);
        GD(dW2, db2, W2, b2);
    }

    public static void ForwardProp(Mat X, Mat W1, Mat b1, Mat W2, Mat b2, int i) {
        // Foward Prop
        // LAYER 1
        Layer(X.t(), W1, b1, Z1, A1);
        
        //LAYER 2
        Layer(A1, W2, b2, Z2, A2);
        
        //double cost = np.cross_entropy(m, Y, A2);
        //costs.getData().add(new XYChart.Data(i, cost));
        
        if (i % 50000 == 0) {
            System.out.println("==============");
            //System.out.print("Cost = " + cost);
            System.out.println("Predictions = " + A2.dump());
        }
    }
    
    public static Mat sigmoid(Mat x){
        for (int i = 0; i < x.width(); i++){
            for (int j = 0; j < x.height(); j++){
                double y = x.get(j, i)[0];
                double z = 1 / (1 + Math.pow(Math.E, (-1 * y)));
                x.put(j, i, z);
            }
        }
        return x;
    }
    
    private static void Layer(Mat X, Mat W, Mat b, Mat Z, Mat A){
        Core.gemm(W, X, 1, b, 1, Z);
        sigmoid(Z).copyTo(A);
    }
    
    private static Mat dot(Mat x, Mat y){
        Mat z = new Mat();
        Core.gemm(x, y, 1, new Mat(), 0, z);
        return z;
    }
    
    private static void BackProp(Mat A, double m, Mat dZ, Mat dW, Mat db){
        Core.gemm(dZ, A, 1 / m, new Mat(), 0, dW);
        Core.divide(dZ, new Scalar(m), db);
    }
    
    private static void GD(Mat dW, Mat db, Mat W, Mat b){
        Core.multiply(dW, gamma, dW);
        Core.subtract(W, dW, W);
        Core.multiply(db, gamma, db);
        Core.subtract(b, db, b);
    }
}
