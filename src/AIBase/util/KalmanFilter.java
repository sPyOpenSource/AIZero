
package AIBase.util;

/**
 * This is a KalmanFilter class.
 * 
 * @author X. Wang
 * @version 1.0
 */

import static org.opencv.core.Core.gemm;
import org.opencv.core.CvType;
import org.opencv.core.Mat;

public class KalmanFilter
{
    private final Mat H, R, F, P, K;
    private Mat Q, X;
    
    public KalmanFilter(double Qx, double Qv, double Rx, double Rv, double dt)
    {
        P = Mat.zeros(2, 2, CvType.CV_64F);
        H = new Mat(2, 2, CvType.CV_64F);
        H.put(0, 0, 1d, 0d, 0d, 1d);
        R = new Mat(2, 2, CvType.CV_64F);
        R.put(0, 0, Rx, 0d, 0d, Rv);
        F = new Mat(2, 2, CvType.CV_64F);
        F.put(0, 0, 1d, dt, 0d, 1d);
        Q = new Mat(2, 2, CvType.CV_64F);
        Q.put(0, 0, Qx, 0d, 0d, Qv);
        Q = Q.mul(Mat.ones(2, 2, CvType.CV_64F), dt);
        K = new Mat();
    }
    
    public void init(double x, double v){
        X = new Mat(2, 1, CvType.CV_64F);
        X.put(0, 0, x, v);
    }
    
    public Mat Filter(Mat Z)
    {
        KalmanGain();
        ProjectX();
        UpdateEstimate(Z);        
        UpdateCovariance();
        ProjectP();                
        return X;
    }
    
    private void KalmanGain()
    {
    	Mat S0 = new Mat();
    	Mat S1 = new Mat();
    	Mat S2 = new Mat();
    	gemm(    P,    H.t(), 1, new Mat(), 0, S1);
    	gemm(    H,       S1, 1,         R, 1, S0);
        gemm(H.t(), S0.inv(), 1, new Mat(), 0, S2);
        gemm(    P,       S2, 1, new Mat(), 0,  K);
    }
    
    private void UpdateEstimate(Mat Z)
    {
    	Mat S = new Mat();
    	gemm(H, X, - 1, Z, 1, S);
    	gemm(K, S,   1, X, 1, X);
    }
    
    private void UpdateCovariance()
    {
    	Mat S = new Mat();
    	gemm(H, P,   1, new Mat(), 0, S);
    	gemm(K, S, - 1,         P, 1, P);
    }
          
    private void ProjectX()
    {
        gemm(F, X, 1, new Mat(), 0, X);
    }
    
    private void ProjectP()
    {
    	Mat S = new Mat();
    	gemm(P, F.t(), 1, new Mat(), 0, S);
    	gemm(F,     S, 1,         Q, 1, P);
    }
}
