
package AIBase.util;

import java.util.ArrayList;
import org.opencv.core.Mat;
import org.opencv.core.Core;
import org.opencv.core.CvType;
import org.opencv.core.Scalar;

public class NeuralNetwork {
    private final Scalar gamma = new Scalar(0.01);
    private final ArrayList<Layer> layers = new ArrayList<>();    
    private final int length;
    
    public NeuralNetwork(int nodes, int length, int layer){
        this.length = length;
        for(int i = 0; i < layer; i++){
            Mat W = new Mat(nodes, 2, CvType.CV_64F);
            Core.randn(W, 0, 1);

            Mat b = new Mat(nodes, length, CvType.CV_64F);

            layers.add(new Layer(W, b));
        }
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
            Core.gemm(dZ, A, 1 / length, new Mat(), 0, dW);
            Core.divide(dZ, new Scalar(length), db);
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

    public void Training(Mat X, Mat Y) {
        Predict(X);
        
        // Back Prop
        //TOP LAYER
        Core.subtract(layers.get(-1).getNormalized(), Y.t(), layers.get(-1).getDZ());
        layers.get(-1).BackPropogation(layers.get(-2).getNormalized());
        
        //LAYERS
        for(int i = 0; i < layers.size() - 2; i++ ){
            Core.pow(layers.get(i+1).getNormalized(), 2, layers.get(i+1).getNormalized());
            Core.subtract(layers.get(i+1).getNormalized(), new Scalar(1), layers.get(i+1).getNormalized());
            Core.multiply(layers.get(i+1).getNormalized(), new Scalar(-1), layers.get(i+1).getNormalized());
            Core.multiply(dot(layers.get(i+2).getWeight().t(), layers.get(i+2).getDZ()), layers.get(i+1).getNormalized(), layers.get(i+1).getDZ());
            layers.get(i+1).BackPropogation(layers.get(i).getNormalized());
        }
        
        //BOTTOM LAYER
        Core.pow(layers.get(0).getNormalized(), 2, layers.get(0).getNormalized());
        Core.subtract(layers.get(0).getNormalized(), new Scalar(1), layers.get(0).getNormalized());
        Core.multiply(layers.get(0).getNormalized(), new Scalar(-1), layers.get(0).getNormalized());
        Core.multiply(dot(layers.get(1).getWeight().t(), layers.get(1).getDZ()), layers.get(0).getNormalized(), layers.get(0).getDZ());
        layers.get(0).BackPropogation(X);
        
        // G.D
        for(Layer layer:layers)
            layer.GD();
    }

    public void Predict(Mat X) {
        // Foward Prop
        layers.get(0).Process(X.t());
        for(int i = 1; i < layers.size(); i++)
            layers.get(i).Process(layers.get(i-1).getNormalized());
    }
    
    public void Print(){
        //double cost = np.cross_entropy(m, Y, A2);
        //costs.getData().add(new XYChart.Data(i, cost));
        
        System.out.println("==============");
        //System.out.print("Cost = " + cost);
        System.out.println("Predictions = " + layers.get(-1).getNormalized().dump());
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
