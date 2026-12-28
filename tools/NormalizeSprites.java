import java.nio.file.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

// Item sprites in the shared atlas must support all four Minecraft mip levels.
class NormalizeSprites {
    public static void main(String[] args)throws Exception{
        for(String file:new String[]{"sword/by_deathgodsuka_4","egapple/by_deathgodsuka_2"}){
            var path=Path.of(args[0],"textures/item",file+".png").toFile();
            var src=ImageIO.read(path);
            int size=(src.getWidth()+15)&~15;
            var dst=new BufferedImage(size,size,BufferedImage.TYPE_INT_ARGB);
            var g=dst.createGraphics();
            g.drawImage(src,(size-src.getWidth())/2,0,null);
            g.dispose();
            ImageIO.write(dst,"png",path);
        }
    }
}
