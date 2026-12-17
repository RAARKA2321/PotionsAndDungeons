import com.example.potionsanddungeons.*;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
import java.util.Random;
class FilmBoards {
 static Graphics2D g;
 static Color c(String h){return new Color(Integer.parseInt(h,16));}
 static void rect(int x,int y,int w,int h,String col){g.setColor(c(col));g.fillRect(x,y,w,h);}
 static void line(int x,int y,int a,int b,String col,float t){g.setColor(c(col));g.setStroke(new BasicStroke(t,1,1));g.drawLine(x,y,a,b);}
 static void oval(int x,int y,int a,int b,String col){g.setColor(c(col));g.fillOval(x-a,y-b,2*a,2*b);}
 static void glow(int x,int y,int r,String color,int alpha){
  var k=c(color);
  g.setPaint(new RadialGradientPaint(x,y,r,new float[]{0f,.46f,1f},new Color[]{new Color(k.getRed(),k.getGreen(),k.getBlue(),alpha),new Color(k.getRed(),k.getGreen(),k.getBlue(),alpha/3),new Color(0,true)}));
  g.fillRect(x-r,y-r,2*r,2*r);
 }
 static void shape(Shape p,String fill,String edge,float stroke){
  if(fill!=null){g.setColor(c(fill));g.fill(p);}
  if(edge!=null){g.setColor(c(edge));g.setStroke(new BasicStroke(stroke,1,1));g.draw(p);}
 }
 static void poly(String fill,String edge,int...v){var p=new Polygon();for(int i=0;i<v.length;i+=2)p.addPoint(v[i],v[i+1]);shape(p,fill,edge,1.25f);}
 static String ink="191222",brass="B08564",gold="F4CD94",pink="A56179",blue="658F91";
 static void title(String s,int x,int y,int sz,String col){g.setFont(new Font("Georgia",Font.PLAIN,sz));g.setColor(c(col));g.drawString(s,x-g.getFontMetrics().stringWidth(s)/2,y);}
 static void strokeText(String s,int x,int y,int sz,String col){g.setFont(new Font("Arial",Font.PLAIN,sz));g.setColor(c(col));g.drawString(s,x-g.getFontMetrics().stringWidth(s)/2,y);}
 static BufferedImage[] figures=new BufferedImage[3];
 static void pawn(int x,int y,String col,boolean active){
  int i=active?0:col.equals(blue)?1:2;
  try{
   if(figures[i]==null){
    int s=124;
    var scene=new androidx.compose.ui.ImageComposeScene(s,s,androidx.compose.ui.unit.DensityKt.Density(2f,1f),androidx.compose.ui.unit.LayoutDirection.Ltr,kotlin.coroutines.EmptyCoroutineContext.INSTANCE,(composer,changed)->{
     var m=androidx.compose.foundation.layout.SizeKt.fillMaxSize(androidx.compose.ui.Modifier.Companion,1f);
     if(i==2) DungeonFiguresKt.DungeonGuardian(false,m,composer,0,0);
     else try{
      for(var method:DungeonFiguresKt.class.getDeclaredMethods())if(method.getName().startsWith("DungeonAdventurer-"))method.invoke(null,(i==0?0xffe8605cL:0xff5ca8e8L)<<32,active,false,m,composer,0,0);
     }catch(Exception e){throw new RuntimeException(e);}
     return kotlin.Unit.INSTANCE;
    });
    scene.render(0).close();
    try(var frame=scene.render(16000000L);var png=frame.encodeToData(org.jetbrains.skia.EncodedImageFormat.PNG,100)){figures[i]=ImageIO.read(new java.io.ByteArrayInputStream(png.getBytes()));}
    scene.close();
   }
   g.drawImage(figures[i],x-31,y-31,62,62,null);
  }catch(Exception e){throw new RuntimeException(e);}
 }
 static void flask(int x,int y,double scale,String col){
  var tr=g.getTransform();g.translate(x,y);g.scale(scale,scale);
  oval(0,14,15,3,ink);
  var p=new Path2D.Double();p.moveTo(-5,-13);p.lineTo(-5,-7);p.curveTo(-22,8,-12,14,0,14);p.curveTo(16,14,19,7,5,-7);p.lineTo(5,-13);p.closePath();
  shape(p,"30243C","E5C2A8",1.5f);
  var q=new Path2D.Double();q.moveTo(-11,5);q.quadTo(2,6,11,1);q.curveTo(18,15,-17,16,-11,5);shape(q,col,null,0);
  line(-9,1,-5,-4,"FAE7D8",1.5f);shape(new RoundRectangle2D.Double(-6,-18,12,6,2,2),"A66F4C",gold,1);
  poly("E2BE88","9F785D",6,-7,13,-3,12,7,4,6,2,-2);line(6,0,10,1,"91674F",1);
  g.setTransform(tr);
 }
 static String[] vials={"C98096","77C4BA","A486CD","EFB465","96B8D9"};
 static void shelf(int x,int y,int n,int rows,int step){
  int w=n*step+8;shape(new RoundRectangle2D.Double(x-w/2,y,w,rows*step+6,5,5),"1C1524","61434A",1.2f);
  for(int r=0;r<rows;r++){
   for(int j=0;j<n;j++)if((j+r*3)%7!=1)flask(x-(n-1)*step/2+j*step,y+step/2+4+r*step,.024*step,vials[(j+r)%5]);
   line(x-w/2+4,y+step*(r+1)+1,x+w/2-4,y+step*(r+1)+1,"785248",2.5f);
  }
 }
 static void door(int x,int y,double scale,boolean lit){
  var tr=g.getTransform();g.translate(x,y);g.scale(scale,scale);
  var p=new Path2D.Double();p.moveTo(-23,0);p.lineTo(-23,-47);p.quadTo(-22,-61,0,-76);p.quadTo(22,-61,23,-47);p.lineTo(23,0);p.closePath();
  shape(p,"261B25","80616A",6);shape(p,null,"C79278",1);
  if(lit){g.setClip(p);glow(0,-6,64,"EB976B",244);g.setClip(null);for(int j=0;j<3;j++)line(-17+j*2,-5-j*5,17-j*2,-5-j*5,"FAC99A",1);}
  else{for(int j=-2;j<3;j++)line(j*8,0,j*8,-67+Math.abs(j)*6,"48303A",1);line(-22,-23,22,-23,brass,1.6f);poly(null,brass,0,-53,6,-47,0,-41,-6,-47);}
  g.setTransform(tr);
 }
 static void vine(int x,int y,int side){
  for(int i=0;i<9;i++){int X=x+(int)(5*Math.sin(i*.9)),Y=y-i*7;line(X,Y,x+(int)(5*Math.sin((i+1)*.9)),Y-7,"7E7350",1.2f);int m=side*(i%2==0?1:-1);poly(i%3==1?"68664B":"515643",null,X,Y,X+m*7,Y-1,X+m*11,Y-7,X+m*3,Y-5);}
 }
 static void lamp(int x,int y){
  glow(x,y,49,"FFA655",110);shape(new RoundRectangle2D.Double(x-6,y-8,12,16,2,2),"C98649",gold,1);oval(x,y+1,3,5,"FFE7AA");line(x-6,y-8,x,y-14,brass,1);line(x,y-14,x+6,y-8,brass,1);
 }
 static void pot(int x,int y,double s){
  var tr=g.getTransform();g.translate(x,y);g.scale(s,s);
  oval(0,30,48,6,"150F1A");
  for(int i:new int[]{-1,1})shape(new Ellipse2D.Double(i*39-11,1,22,15),null,"997364",4);
  var p=new Path2D.Double();p.moveTo(-37,0);p.quadTo(-34,35,0,31);p.quadTo(34,35,37,0);p.closePath();
  g.setPaint(new GradientPaint(0,0,c("754557"),0,32,c("292031")));g.fill(p);shape(p,null,"AE846E",1.4f);
  shape(new Ellipse2D.Double(-37,-10,74,20),ink,"A37B68",3);oval(0,0,32,6,"CF766A");oval(0,0,18,3,"F1947B");glow(0,-8,40,"FF7568",84);
  for(int j=0;j<5;j++)oval(-19+j*9,-14-(j*7)%16,j%2+1,j%2+1,"F68D7B");
  g.setTransform(tr);
 }
 static void sky(int k){
  g.setPaint(new GradientPaint(0,40,c("130F1D"),0,193,c(k==0?"473043":k==1?"5C3742":"241427")));g.fillRect(22,43,516,146);
  glow(280,140,196,k==2?"BA304C":"E08D6E",83);
  if(k==0){
   oval(443,90,22,22,"73606A");
   Random r=new Random(7);
   for(int x=23;x<520;x+=32){int h=r.nextInt(41)+119;poly("2A2033","473145",x,187,x,h,x+10,h+3,x+21,h-22,x+30,h+6,x+31,187);}
   poly("311F32","54334B",168,184,178,128,205,117,210,98,251,50,281,80,313,56,341,91,377,115,395,185);
   poly("261A2C",null,282,81,312,57,345,95,382,124,358,133,306,100);
   line(282,80,282,99,"BA7073",1.6f);line(282,99,295,107,"BA7073",1.6f);
   door(280,186,1.10,false);vine(210,184,1);vine(351,184,-1);lamp(229,154);
  }else if(k==1){
   shelf(108,80,5,3,29);shelf(452,80,5,3,29);
   glow(280,135,100,"D6736E",136);door(280,183,1.45,true);
   poly("472D36","916458",187,166,373,166,388,177,172,177);rect(173,178,214,10,"301E2C");
   flask(220,154,.85,vials[2]);flask(244,156,.68,vials[3]);flask(343,153,.95,vials[1]);
  }else{
   for(int i:new int[]{-1,1})for(int j=0;j<5;j++){int x=280+i*189;rect(x-17,65+j*25,34,23,"2D2134");line(x-17,65+j*25,x+17,65+j*25,"503548",1);}
   glow(280,101,90,"D5304D",130);var p=new Path2D.Double();p.moveTo(222,99);p.quadTo(280,60,338,99);p.quadTo(280,137,222,99);p.closePath();shape(p,"2A1026","E88E91",1.6f);
   oval(280,99,17,17,"982034");glow(282,100,18,"FF927E",255);oval(280,99,3,16,ink);oval(274,93,3,3,"FAD0A7");pot(280,146,1.14);
   for(int i:new int[]{-1,1}){lamp(280+i*155,164);line(280+i*155,149,280+i*155,46,"825955",1);}
  }
 }
 static void board(int k){
  rect(0,0,560,824,"100D15");strokeText("P O T I O N S    &    D U N G E O N S",136,28,11,gold);
  strokeText(new String[]{"М Ё Р Т В А Я   С Т О Л И Ц А","Л А В К А   А Л Х И М И К А","Ц Е Н А   Б Е С С М Е Р Т И Я"}[k],421,28,11,gold);
  sky(k);
  rect(22,188,516,536,"191421");
  for(int i:new int[]{21,539})for(int j:new int[]{42,725}){
   int x=i<30?1:-1,y=j<50?1:-1;
   line(i-5*x,j-5*y,i+10*x,j-5*y,brass,1);line(i-5*x,j-5*y,i-5*x,j+10*y,brass,1);
  }
  shape(new Rectangle2D.Double(21,42,518,683),null,brass,1.3f);
  line(22,188,538,188,brass,1);title("1",280,207,15,gold);title("3",280,719,15,gold);title("2",527,461,15,gold);title("4",33,461,15,gold);

  for(int r=0;r<7;r++)for(int a=0;a<7;a++){
    int x=79+67*a,y=256+67*r;
    boolean blocked=k==0?((r==0||r==6)&&(a==0||a==6)||a==3&&r>=1&&r<=4||a==0&&r==2):k==1?(r==2||r==4)&&(a==2||a==4):((r==2||r==4)&&(a==2||a==4)||a==3&&r==5);
    if(blocked)continue;
    boolean walk=(r==5&&a==2)||(r==6&&a==1)||(r==6&&a==3);
    boolean danger=r==1&&a==5;
    long tint=danger?0xff743d46L:r==6&&a==3?0xff674b32L:walk?0xff253a39L:(r+a)%2==0?0xff423b4bL:0xff383340L;
    final Cell cell=new Cell(r,a);
    var scene=new androidx.compose.ui.ImageComposeScene(130,130,androidx.compose.ui.unit.DensityKt.Density(2f,1f),androidx.compose.ui.unit.LayoutDirection.Ltr,kotlin.coroutines.EmptyCoroutineContext.INSTANCE,(composer,changed)->{
     var m=androidx.compose.foundation.layout.SizeKt.fillMaxSize(androidx.compose.ui.Modifier.Companion,1f);
     try{
      for(var method:DesktopMatchArtKt.class.getDeclaredMethods())if(method.getName().startsWith("desktopMatchTile-")){
       var paint=(androidx.compose.ui.Modifier)method.invoke(null,m,cell,7,tint<<32,walk?MatchCellCue.WALK:MatchCellCue.QUIET,danger,null,composer,0);
       androidx.compose.foundation.layout.BoxKt.Box(paint,composer,0);
      }
     }catch(Exception e){throw new RuntimeException(e);}
     return kotlin.Unit.INSTANCE;
    });
    try(var frame=scene.render(0);var png=frame.encodeToData(org.jetbrains.skia.EncodedImageFormat.PNG,100)){
      g.drawImage(ImageIO.read(new java.io.ByteArrayInputStream(png.getBytes())),x-32,y-32,65,65,null);
    }catch(Exception e){throw new RuntimeException(e);}finally{scene.close();}
    if(walk){line(x+24,y+29,x+26,y+31,"68E0BA",1.5f);line(x+26,y+31,x+30,y+25,"68E0BA",1.5f);}  }
  if(k==0){
   for(int x:new int[]{79,481})for(int y:new int[]{256,658}){
    poly("372537","5C3D4D",x-24,y+20,x-18,y-15,x+3,y-6,x+11,y-21,x+27,y+19);vine(x,y+24,1);}
   vine(83,417,1);
   rect(249,302,62,237,"2B1D2C");
   for(int h=0;h<3;h++){int y=330+h*77;line(252,y,308,y+10,"876061",2);poly(h%2==0?"824C63":"665166",null,260,y+2,297,y+8,294,y+56,285,y+51,279,y+63,269,y+51,258,y+58);}
   vine(251,426,-1);lamp(306,373);
   glow(146,323,29,"7F9AE9",99);shape(new Ellipse2D.Double(131,312,30,22),"3A5080",gold,2);poly("83ACDF",null,133,322,142,314,153,314,140,324);
  }else if(k==1){
   for(int x:new int[]{213,347})for(int y:new int[]{390,524})shelf(x,y-25,3,2,18);
   for(int a:new int[]{146,280,414}){int y=a==280?323:457;glow(a,y,42,"F6AD59",90);lamp(a,y);}
  }else{
   for(int x:new int[]{213,347})for(int y:new int[]{390,524}){
    rect(x-17,y-24,34,48,"392638");line(x-22,y-24,x+22,y-24,"895564",3);line(x-22,y+24,x+22,y+24,"895564",3);poly(null,"B96C74",x,y-12,x+9,y,x,y+12,x-9,y);
   }
   pot(280,591,.61);
   for(int x:new int[]{146,280,414}){int y=x==280?323:457;glow(x,y,34,"FB385B",127);poly("351526","F58F86",x,y-16,x+13,y,x,y+16,x-13,y);oval(x,y,4,5,"FF8377");}
  }
  for(int a:new int[]{146,414})for(int y:new int[]{390,591})flask(a,y,1,"85CFC3");
  door(280,681,.60,true);pawn(213,658,pink,true);pawn(347,658,blue,false);pawn(414,323,"7E688E",false);
  poly("DBBD96",brass,27,766,45,737,531,737,531,796,45,796);
  poly("8A3945",null,503,767,509,761,515,767,509,773);
  strokeText(new String[]{"Найти застёжку и вернуться к арке","Погасить три светильника","Разомкнуть три узла у котла"}[k],273,773,18,"33212B");
 }
 public static void main(String[] args)throws Exception{
  var all=new BufferedImage(1680,824,BufferedImage.TYPE_INT_RGB);
  for(int k=0;k<3;k++){
   var img=new BufferedImage(1120,1648,BufferedImage.TYPE_INT_RGB);
   g=img.createGraphics();g.scale(2,2);g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);board(k);g.dispose();
   ImageIO.write(img,"png",new File("docs/field-concepts/game-board-"+k+".png"));
   var d=all.createGraphics();d.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);d.drawImage(img,k*560,0,560,824,null);d.dispose();
  }
  ImageIO.write(all,"png",new File("docs/field-concepts/game-boards.png"));
 }
}

