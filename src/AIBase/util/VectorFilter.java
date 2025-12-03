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

package AIBase.util;

import AI.Models.Vector;
import AI.Models.Vector3D;
import AIBase.Models.VectorMat;
import org.opencv.core.Mat;
import org.opencv.core.CvType;

/**
 *
 * @author X. Wang
 */
public class VectorFilter extends Vector<KalmanFilter>{
    public Vector3D vectorV;
    public Vector3D vectorU;
    
    public VectorFilter(double Qx, double Qv, double Rx, double Rv, double dt){
        super(
                new KalmanFilter(Qx, Qv, Rx, Rv, dt),
                new KalmanFilter(Qx, Qv, Rx, Rv, dt),
                new KalmanFilter(Qx, Qv, Rx, Rv, dt)
        );
    }
    
    public VectorMat Filter(Vector3D vector, Vector3D gyr){
        vectorU = vector.getUnitVector();
        vectorV = vectorU.cross(gyr);
        Mat X = new Mat(2, 1, CvType.CV_64F);
	X.put(0, 0, vectorU.x, vectorV.x);
	Mat Y = new Mat(2, 1, CvType.CV_64F);
	Y.put(0, 0, vectorU.y, vectorV.y);
	Mat Z = new Mat(2, 1, CvType.CV_64F);
	Z.put(0, 0, vectorU.z, vectorV.z);
        return new VectorMat(
                x.Filter(X),
                y.Filter(Y),
                z.Filter(Z)
        );
    }
    
    public void init(Vector3D vector, Vector3D gyro){
        vectorU = vector.getUnitVector();
        vectorV = vectorU.cross(gyro);
        x.init(vectorU.x, vectorV.x);
        y.init(vectorU.y, vectorV.y);
        z.init(vectorU.z, vectorV.z);
    }
}
