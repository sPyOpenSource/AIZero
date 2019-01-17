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
package AI.util;

import java.util.ArrayList;
import java.util.List;

import AI.Models.Info;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.Core;
import org.opencv.imgcodecs.Imgcodecs;

/**
 *
 * @author X. Wang
 */
public class MotionDetection {
    private Mat X, Y, Ones;
    private final List<Mat> tempImages = new ArrayList<>(), Background = new ArrayList<>(), channels = new ArrayList<>();
    private final Mat temp = new Mat(), temp1 = new Mat();
    private double x, y;
    private final double filter, threshold;
    public MotionDetection(double filter, double threshold){
        for (int i = 0; i < 2; i++)
            tempImages.add(new Mat());
        x = 0;
        y = 0;
        this.threshold = threshold;
        this.filter = filter;      
    }
    public void UpdatePosition(Info image){
        if (image != null){
            image.getImage().assignTo(temp, CvType.CV_32FC3);
            image.getImage().release();
            Core.split(temp, channels);
            if(Background.isEmpty()){
                Background.addAll(channels);
                int height = temp.height();
                int width  = temp.width();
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
                Core.absdiff(Background.get(0), channels.get(0), temp1);
                double sum = Core.sumElems(temp1).val[0];
                if(sum > threshold){
                    x = temp1.dot(X) / sum;
                    y = temp1.dot(Y) / sum;
                }
                UpdateBackground();
                channels.parallelStream().forEach((channel) -> {
                    channel.release();
                });
            }
        }
    }
    private void UpdateBackground(){
        tempImages.parallelStream().forEach((tempImage) -> {
            tempImage.release();
        });
        tempImages.set(0, Background.get(0).mul(Ones, filter));
        tempImages.set(1, channels.get(0).mul(Ones, 1 - filter));
        Core.add(tempImages.get(0), tempImages.get(1), Background.get(0));
    }
    public void saveBack(String path){
        Imgcodecs.imwrite(path, temp1);
    }
    public double getX(){
        return x;
    }
    public double getY(){
        return y;
    }
}
