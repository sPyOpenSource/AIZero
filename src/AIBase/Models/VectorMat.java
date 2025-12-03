
package AIBase.Models;

import AI.Models.Vector;
import AI.Models.Vector3D;
import org.opencv.core.Mat;

/**
 *
 * @author X. Wang
 */
public class VectorMat extends Vector<Mat> {
    public VectorMat(Mat x, Mat y, Mat z){
        super(x, y, z);
    }
    
    public Vector3D getVector(int i){
        return new Vector3D(x.get(i, 0)[0], y.get(i, 0)[0], z.get(i, 0)[0]);
    }
}
