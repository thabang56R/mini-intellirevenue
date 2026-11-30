package za.co.miniintellirevenue.ml;
import java.util.*;
/** Plain Java logistic regression. Inputs must be standardised before training. */
public class LogisticRegressionModel {
 private final double[] weights=new double[5];
 public static double sigmoid(double z){if(z>=0){double e=Math.exp(-z);return 1/(1+e);}double e=Math.exp(z);return e/(1+e);}
 public double predict(double[] x){double z=weights[0];for(int j=0;j<4;j++)z+=weights[j+1]*x[j];return sigmoid(z);}
 public void train(double[][] x,int[] y,int iterations,double learningRate){if(x.length==0||x.length!=y.length)throw new IllegalArgumentException("Training data mismatch");for(int step=0;step<iterations;step++){double[] gradient=new double[5];for(int i=0;i<x.length;i++){double error=predict(x[i])-y[i];gradient[0]+=error;for(int j=0;j<4;j++)gradient[j+1]+=error*x[i][j];}for(int j=0;j<5;j++)weights[j]-=learningRate*gradient[j]/x.length;}}
 public double[] weights(){return weights.clone();}
 public void setWeights(double[] w){if(w.length!=5)throw new IllegalArgumentException("Need five coefficients");System.arraycopy(w,0,weights,0,5);}
}
