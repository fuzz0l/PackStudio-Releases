package local.textures;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Properties;
import javax.imageio.ImageIO;
import javax.swing.*;

// Minecraft has no window yet while Fabric registers its built-in packs.
// A standalone, non-focusable badge closes when the download pipe closes.
public final class DownloadBadge extends JPanel {
    private int accent=0xffff922b,bg=0xff131417,ink=0xffd0d0d4,radius=18;
    private final long start=System.nanoTime();
    private final BufferedImage logo;
    private final Font title,body;
    private volatile int percent=-1;
    DownloadBadge(String config)throws Exception{
        setOpaque(false);
        var props=new Properties();
        try(var in=new FileReader(config,java.nio.charset.StandardCharsets.UTF_8)){
            props.load(in);
            var style=props.getProperty("style","").split(",");
            if(style.length==13){
                accent=Integer.parseInt(style[1]);bg=Integer.parseInt(style[2]);
                ink=Integer.parseInt(style[4]);radius=Math.clamp(Integer.parseInt(style[5]),0,36);
            }
        }catch(IOException|NumberFormatException ignored){}
        String root="/assets/localtexturestudio/";
        try(var in=getClass().getResourceAsStream(root+"textures/gui/logo_mark.png");
            var b=getClass().getResourceAsStream(root+"font/golos_bold.ttf");
            var f=getClass().getResourceAsStream(root+"font/golos_medium.ttf")){
            logo=ImageIO.read(in);
            title=Font.createFont(Font.TRUETYPE_FONT,b).deriveFont(17f);
            body=Font.createFont(Font.TRUETYPE_FONT,f).deriveFont(15f);
        }
        if(accent!=0xffff922b)for(int y=0;y<logo.getHeight();y++)for(int x=0;x<logo.getWidth();x++){
            int c=logo.getRGB(x,y);
            float lum=Math.min(1,((c>>16&255)*.54f+(c>>8&255)*.72f)/255);
            int rgb=c&0xff000000;
            for(int i=0;i<24;i+=8)rgb|=Math.min(255,(int)((accent>>i&255)*lum+Math.max(0,(c>>8&255)-135)))<<i;
            logo.setRGB(x,y,rgb);
        }
    }
    @Override protected void paintComponent(Graphics graphics){
        var g=(Graphics2D)graphics;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setColor(new Color(bg&0xffffff|0xf5000000,true));g.fillRoundRect(0,0,380,84,radius*2,radius*2);
        g.drawImage(logo,20,23,36,38,null);
        g.setFont(title);g.setColor(new Color(ink));g.drawString("Re-PackStudio · Ресурсы",74,29);
        g.setFont(body);g.setColor(new Color(ink&0xffffff|0xb5000000,true));
        g.drawString(percent==100?"Проверяем файлы…":"Загружаем с сервера…",74,51);
        if(percent>=0)g.drawString(percent+"%",314,51);
        g.setColor(new Color(ink&0xffffff|0x22000000,true));g.fillRoundRect(74,65,283,5,5,5);
        g.setColor(new Color(accent));
        if(percent>=0)g.fillRoundRect(74,65,Math.max(4,283*percent/100),5,5,5);
        else g.fillRoundRect(74+(int)(104*(1-Math.cos((System.nanoTime()-start)*5e-9))),65,74,5,5,5);
    }
    public static void main(String[] args)throws Exception{
        DownloadBadge badge=new DownloadBadge(args[0]);
        JWindow window=new JWindow();
        Timer timer=new Timer(25,e->badge.repaint());
        SwingUtilities.invokeAndWait(()->{
            window.setFocusableWindowState(false);window.setAlwaysOnTop(true);
            window.setBackground(new Color(0,true));window.setContentPane(badge);
            window.setSize(380,84);
            var area=GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
            window.setLocation(area.x+(area.width-380)/2,area.y+22);
            window.setVisible(true);timer.start();
        });
        try{for(int n;(n=System.in.read())>=0;)badge.percent=n;}
        finally{SwingUtilities.invokeAndWait(()->{timer.stop();window.dispose();});}
    }
}
