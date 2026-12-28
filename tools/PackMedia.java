import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.zip.*;

// Read resource data with Java's ZIP reader, including packs that have differently
// cased file names in the central directory and the local header.
class PackMedia {
    public static void main(String[] args)throws Exception{
        ImageIO.setUseCache(false);
        if(args[0].equals("zip")){
            try(var source=new ZipFile(args[1]);var dest=new ZipOutputStream(Files.newOutputStream(Path.of(args[2])))){
                for(var entry:source.stream().toList()){
                    if(entry.isDirectory()||!entry.getName().matches("(?i).*\\.(json|png|mcmeta|ogg|ttf)"))continue;
                    dest.putNextEntry(new ZipEntry(entry.getName()));
                    try(var in=source.getInputStream(entry)){in.transferTo(dest);}
                    dest.closeEntry();
                }
            }
            return;
        }
        for(var line:Files.readAllLines(Path.of(args[0]))){
            String[] t=line.split("\t");
            var file=new File(t[0]);
            BufferedImage src=ImageIO.read(file);
            int w=src.getWidth(),h=src.getHeight();
            if(t.length==5){
                int x=Integer.parseInt(t[1])*w/256,y=Integer.parseInt(t[2])*h/256;
                int width=Integer.parseInt(t[3])*w/256,height=Integer.parseInt(t[4])*h/256;
                src=src.getSubimage(x,y,width,height);
                w=width;h=height;
            }else{
                int side=Math.max(16,Math.min(512,(w+15)&~15));
                if(h%w!=0||!new File(file+".mcmeta").isFile())h=Math.min(w,h);
                int frames=Math.max(1,h/w);
                var dst=new BufferedImage(side,side*frames,BufferedImage.TYPE_INT_ARGB);
                var g=dst.createGraphics();
                for(int frame=0;frame<frames;frame++)
                    g.drawImage(src,0,frame*side,side,(frame+1)*side,0,frame*w,w,Math.min(h,(frame+1)*w),null);
                g.dispose();src=dst;
            }
            ImageIO.write(src,"png",file);
        }
    }
}
