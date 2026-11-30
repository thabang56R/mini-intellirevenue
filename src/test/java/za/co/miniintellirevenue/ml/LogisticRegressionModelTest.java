package za.co.miniintellirevenue.ml;
import org.junit.jupiter.api.Test;import java.util.Random;import static org.junit.jupiter.api.Assertions.*;
class LogisticRegressionModelTest {
 @Test void sigmoid(){assertEquals(.5,LogisticRegressionModel.sigmoid(0),1e-10);assertTrue(LogisticRegressionModel.sigmoid(10)>.99);}
 @Test void learnsPriceAndAccuracy(){Random r=new Random(11);int n=1000;double[][] x=new double[n][4];int[] y=new int[n];for(int i=0;i<n;i++){x[i][0]=r.nextGaussian();for(int j=1;j<4;j++)x[i][j]=r.nextGaussian();y[i]=x[i][0]+r.nextGaussian()*.45>0?1:0;}LogisticRegressionModel m=new LogisticRegressionModel();m.train(x,y,1000,.01);assertTrue(m.weights()[1]>0);int correct=0;for(int i=0;i<n;i++)if((m.predict(x[i])>=.5)==(y[i]==1))correct++;assertTrue(correct/(double)n>.7);}
}
