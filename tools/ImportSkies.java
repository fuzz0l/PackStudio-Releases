import javax.imageio.ImageIO;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.ZipFile;

class ImportSkies {
    static final Path root=Path.of("src/localEditor/resources/assets/packstudio_cergif");
    static final Set<String> seen=new HashSet<>();
    // The top edge of the floor and bottom edge of the ceiling both meet tile 4.
    static final int[] tiles={4,5,2,3,1,0};
    static void tile(BufferedImage src,int index,int size,Path file) throws IOException {
        int n=src.getWidth()/3,x=index%3*n,y=index/3*n;
        BufferedImage dst=new BufferedImage(size,size,BufferedImage.TYPE_INT_ARGB);
        var g=dst.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src,0,0,size,size,x,y,x+n,y+n,null);
        g.dispose();
        Files.createDirectories(file.getParent());
        ImageIO.write(dst,"png",file.toFile());
    }
    static void add(List<String> rows,String source,String file,byte[] data)throws Exception {
        String id="mg_"+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data),0,8);
        if(!seen.add(id))return;
        var src=ImageIO.read(new ByteArrayInputStream(data));
        if(src==null||src.getWidth()*2!=src.getHeight()*3)throw new IOException(file);
        String label=(source.replaceAll("§.|\\.zip$|1\\.21\\.4","").replace('_',' ').replace("!","").trim()
                +" · "+file.replaceAll("^.*/|\\.png$","")).replaceAll("\\s+"," ");
        String code="sky/"+id;
        for(int i=0;i<6;i++)tile(src,tiles[i],Math.min(src.getWidth()/3,1024),root.resolve("textures/"+code+"/panorama_"+i+".png"));
        tile(src,4,128,root.resolve("textures/gui/"+code+".png"));
        rows.add("sky\t"+label+"\t"+code+"\t\tMawGram\t");
        System.out.println(label);
    }
    public static void main(String[] args)throws Exception{
        ImageIO.setUseCache(false);
        var path=root.resolve("catalog.tsv");
        var rows=Files.readAllLines(path);
        rows.removeIf(line->line.startsWith("sky\t")&&line.contains("\tsky/mg_"));
        try(var list=Files.walk(Path.of(args[0]))){
            for(var p:list.filter(Files::isRegularFile).sorted().toList()){
                String name=p.getFileName().toString();
                if(!name.endsWith(".zip"))continue;
                try(var z=new ZipFile(p.toFile())){
                    for(var e:z.stream().filter(e->e.getName().matches("(?i).*/sky/.*\\.png")).toList()){
                        try(var in=z.getInputStream(e)){add(rows,name,e.getName(),in.readAllBytes());}
                    }
                }
            }
        }
        Files.writeString(path,String.join("\n",rows)+"\n");
        System.out.println("Added "+seen.size()+" skies");
    }
}
