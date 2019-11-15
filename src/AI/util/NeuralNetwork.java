/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package AI.util;

import org.opencv.core.Mat;
import org.opencv.core.Core;
import org.opencv.core.CvType;
import org.opencv.core.Scalar;

public class NeuralNetwork {
    private final Scalar gamma = new Scalar(0.01);
    private final Layer layer1, layer2, layer3;    
    private final int m;
    
    public NeuralNetwork(int nodes, int m){
        this.m = m;
        Mat W1 = new Mat(nodes, 2, CvType.CV_64F);
        Core.randn(W1, 0, 1);

        Mat b1 = new Mat(nodes, m, CvType.CV_64F);
        
        Mat W2 = new Mat(m, nodes, CvType.CV_64F);
        Core.randn(W2, 0, 1);

        Mat b2 = new Mat(m, m, CvType.CV_64F);
        
        Mat W3 = new Mat(1, m, CvType.CV_64F);
        Core.randn(W3, 0, 1);
        
        Mat b3 = new Mat(1, m, CvType.CV_64F);
        
        layer1 = new Layer(W1, b1);
        layer2 = new Layer(W2, b2);
        layer3 = new Layer(W3, b3);
    }
    
    public class Layer{
            private final Mat Z = new Mat(), normalized = new Mat();
            private final Mat dZ = new Mat(), dW = new Mat(), db = new Mat();
            private final Mat weight, bias;

            public Layer(Mat weight, Mat bias){
                this.weight = weight;
                this.bias = bias;
            }
            
         public void Process(Mat X){
                Core.gemm(weight, X, 1, bias, 1, Z);
                sigmoid(Z).copyTo(normalized);
            }
         
        public void BackPropogation(Mat A){
                Core.gemm(dZ, A, 1 / m, new Mat(), 0, dW);
                Core.divide(dZ, new Scalar(m), db);
            }

        private void GD(){
                Core.multiply(dW, gamma, dW);
                Core.subtract(weight, dW, weight);
                Core.multiply(db, gamma, db);
                Core.subtract(bias, db, bias);
            }

         public Mat getNormalized(){
             return normalized;
         }
         
         public Mat getDZ(){
             return dZ;
         }
         
         public Mat getWeight(){
         return weight;
    }
    }

    public void Training(Mat X, int i, Mat Y) {
        ForwardPropogation(X, i);
        
        // Back Prop
        //LAYER3
         Core.subtract(layer3.getNormalized(), Y.t(), layer3.getDZ());
        layer3.BackPropogation(layer2.getNormalized());
        
        //LAYER 2
        Core.pow(layer2.getNormalized(), 2, layer2.getNormalized());
        Core.subtract(layer2.getNormalized(), new Scalar(1), layer2.getNormalized());
        Core.multiply(layer2.getNormalized(), new Scalar(-1), layer2.getNormalized());
        Core.multiply(dot(layer3.getWeight().t(), layer3.getDZ()), layer2.getNormalized(), layer2.getDZ());
        layer2.BackPropogation(layer1.getNormalized());
        
        //LAYER 1
        Core.pow(layer1.getNormalized(), 2, layer1.getNormalized());
        Core.subtract(layer1.getNormalized(), new Scalar(1), layer1.getNormalized());
        Core.multiply(layer1.getNormalized(), new Scalar(-1), layer1.getNormalized());
        Core.multiply(dot(layer2.getWeight().t(), layer2.getDZ()), layer1.getNormalized(), layer1.getDZ());
        layer1.BackPropogation(X);
        
        // G.D
        layer1.GD();
        layer2.GD();
        layer3.GD();
    }

    public void ForwardPropogation(Mat X, int i) {
        // Foward Prop
        // LAYER 1
        layer1.Process(X.t());
        
        //LAYER 2
        layer2.Process(layer1.getNormalized());
        
        //LAYER 3
        layer3.Process(layer2.getNormalized());
        
        //double cost = np.cross_entropy(m, Y, A2);
        //costs.getData().add(new XYChart.Data(i, cost));
        
        if (i % 50000 == 0) {
            System.out.println("==============");
            //System.out.print("Cost = " + cost);
            System.out.println("Predictions = " + layer3.getNormalized().dump());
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
    
    public static Mat dot(Mat x, Mat y){
        Mat z = new Mat();
        Core.gemm(x, y, 1, new Mat(), 0, z);
        return z;
    }
}
