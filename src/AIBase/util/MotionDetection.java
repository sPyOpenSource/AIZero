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

import AIBase.Models.Info;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.Core;
import org.opencv.core.Point;
import org.opencv.core.Scalar;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;

/**
 *
 * @author X. Wang
 */
public class MotionDetection {
    private Mat X, Y, Ones, Background;
    private final Mat original = new Mat(), diff = new Mat(), sumMat = new Mat();
    private double x, y, sum;
    private final double filter, threshold;
    private static final int W = 400;
    
    public MotionDetection(double filter, double threshold){
        x = 0;
        y = 0;
        this.threshold = threshold;
        this.filter = filter;      
    }
    
    public void UpdatePosition(Info image){
        if (image != null){
            image.getImage().assignTo(original, CvType.CV_32FC3);
            image.getImage().release();
            Imgproc.cvtColor(original, sumMat, Imgproc.COLOR_RGB2GRAY);
            int height = original.height();
            int width  = original.width();
            if(Background == null){
                Background = sumMat.clone();
                X = new Mat(height, width, CvType.CV_32F);
                Y = new Mat(height, width, CvType.CV_32F);
                Ones = Mat.ones(height, width, CvType.CV_32F);
                for(int i = 0; i < height; i++){
                    for(int j = 0; j < width; j++){
                        Y.put(i, j, i - height / 2);
                        X.put(i, j, j - width  / 2);
                    }
                }
            } else {
                Core.absdiff(Background, sumMat, diff);
                sum = Core.sumElems(diff).val[0];
                if(sum > threshold){
                    x = diff.dot(X) / sum;
                    y = diff.dot(Y) / sum;
                }
                FilledCircle(original, new Point(x + width / 2, y + height / 2));
                UpdateBackground();
                sumMat.release();
            }
        }
    }
    
    private void FilledCircle( Mat img, Point center ) {
        int thickness = -1;
        int lineType  = 8;
        int shift     = 0;
        Imgproc.circle( img,
                center,
                W / 32,
                new Scalar( 255, 0, 255 ),
                thickness,
                lineType,
                shift );
    }
    
    private void UpdateBackground(){
        Mat temp1 = Background.mul(Ones, filter);
        Mat temp2 = sumMat.mul(Ones, 1 - filter); 
        Core.add(temp1, temp2, Background);
        temp1.release();
        temp2.release();
    }
    
    public void saveBack(String path){
        Imgcodecs.imwrite(path, original);
    }
    
    public double getX(){
        return x;
    }
    
    public double getY(){
        return y;
    }
    
    public double getSum(){
        return sum;
    }
}
