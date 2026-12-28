package local.textures;

import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.util.*;
import java.util.zip.ZipFile;
import java.util.concurrent.*;
import net.fabricmc.loader.api.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.*;

final class Updates {
    private static Path dir,target;
    private static String base,version,packHash,key;
    private static volatile Properties offer;
    private static volatile boolean ready;
    private static volatile String problem;
    private static boolean shown;
    private static volatile Path prepared;
    static Path start(ModContainer mod){
        if(!baseIsEmpty())CompletableFuture.runAsync(Updates::check);
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            if(!shown && (offer!=null||problem!=null)&&client.gui.screen() instanceof net.minecraft.client.gui.screens.TitleScreen&&client.gui.overlay()==null){
                shown=true; LiveTextures.loadState();
                client.gui.setScreen(new Notice(client.gui.screen(),offer));
            }
        });
        return prepared;
    }
    private static boolean baseIsEmpty(){return base==null||base.isBlank();}
    static void prepare(ModContainer mod){
        try{
            var loader=FabricLoader.getInstance();
            dir=Files.createDirectories(loader.getGameDir().resolve("packstudio"));
            target=mod.getOrigin().getPaths().getFirst().toAbsolutePath();
            version=mod.getMetadata().getVersion().getFriendlyString();
            Properties cfg=new Properties();
            try(var in=Updates.class.getResourceAsStream("/packstudio-release.properties")){cfg.load(in);}
            // 1.1.4 verifies the shared archive before replacing its JAR.
            packHash=cfg.getProperty("portPack");
            key=cfg.getProperty("key");
            base=System.getProperty("packstudio.testFeed",cfg.getProperty("feed")).strip().replaceAll("/+$","");
            prepared=resources(packHash,version);
            System.out.println("[Re-PackStudio] Resource archive verified before window creation");
        }catch(Exception e){
            System.err.println("[PackStudio] Resources: "+e);
            problem="Нет ресурсов. Проверьте сеть или архив packstudio/textures-26.3.zip";
        }finally{boot=false;}
    }
    private static boolean boot=true;
    private static volatile String transfer;
    private static volatile int progress;
    private static OutputStream badge(){
        if(boot){
            try{
                String exe=File.separatorChar=='\\'?"javaw.exe":"java";
                return new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin",exe).toString(),
                    "-Djava.awt.headless=false","-cp",Files.isRegularFile(target)?target.toString():FabricLoader.getInstance().getModContainer("localtexturestudio").orElseThrow().getRootPaths().stream().map(Path::toString).collect(java.util.stream.Collectors.joining(File.pathSeparator)),"local.textures.DownloadBadge",
                    FabricLoader.getInstance().getConfigDir().resolve("packstudio-state.properties").toString())
                    .redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start().getOutputStream();
            }catch(IOException ignored){}
        }
        return OutputStream.nullOutputStream();
    }
    private static volatile long totalBytes;
    private static InputStream request(String name,String release)throws IOException{
        if(base==null||base.isBlank())throw new IOException("No update feed configured");
        String origin=base;
        if(release!=null&&base.startsWith("https://github.com/")&&base.endsWith("/releases/latest/download")){
            String tag="v"+release.split("[+]",2)[0];
            origin=base.replace("/releases/latest/download","/releases/download/"+tag);
        }
        URI uri=URI.create(origin+"/"+name);
        if(!"https".equals(uri.getScheme())&&!("http".equals(uri.getScheme())&&"127.0.0.1".equals(uri.getHost())))
            throw new IOException("HTTPS required");
        var c=(HttpURLConnection)uri.toURL().openConnection();
        c.setConnectTimeout(6000);c.setReadTimeout(20000);
        c.setUseCaches(false);
        if(c.getResponseCode()!=200)throw new IOException("HTTP "+c.getResponseCode());
        if(!name.equals("latest-26.3.txt"))totalBytes=c.getContentLengthLong();
        return c.getInputStream();
    }
    private static void download(String name,Path dest,String hash,long limit,String release)throws IOException{
        Path temp=Files.createTempFile(dir,"download-",".part");
        try{
            transfer=name.equals("textures-26.3.zip")?"Ресурсы":"Re-PackStudio";progress=-1;
            var pipe=badge();
            try{
            try(var in=request(name,release);var out=Files.newOutputStream(temp)){
                long got=0;
                byte[] buf=new byte[65536];
                for(int n;(n=in.read(buf))!=-1;){
                    if((limit-=n)<0)throw new IOException("Download too large");
                    out.write(buf,0,n);got+=n;
                    int next=totalBytes>0?(int)Math.min(100,got*100/totalBytes):-1;
                    if(next!=progress){
                        progress=next;
                        try{pipe.write(next);pipe.flush();}catch(IOException ignored){}
                    }
                }
            }
            if(!Install.hash(temp).equals(hash))throw new IOException("Invalid "+name+" digest");
            Files.move(temp,dest,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            }finally{transfer=null;try{pipe.close();}catch(IOException ignored){}}
        }finally{Files.deleteIfExists(temp);}
    }
    private static Path resources(String hash,String release)throws IOException{
        Path cached=dir.resolve(hash+".zip"),manual=dir.resolve("textures-26.3.zip");
        for(Path p:List.of(cached,manual))if(Files.isRegularFile(p)&&Install.hash(p).equals(hash)){
            if(p.equals(manual))Files.move(p,cached,StandardCopyOption.REPLACE_EXISTING);
            return cached;
        }
        download("textures-26.3.zip",cached,hash,768L<<20,release);
        return cached;
    }
    static Properties verify(String message,String publicKey,String current)throws Exception{
        String[] parts=message.strip().split("\\s+",2);
        var decode=Base64.getDecoder();
        byte[] body=decode.decode(parts[1]);
        Signature signature=Signature.getInstance("Ed25519");
        signature.initVerify(KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(decode.decode(publicKey))));
        signature.update(body);
        if(!signature.verify(decode.decode(parts[0])))throw new SignatureException("Invalid update signature");
        Properties p=new Properties();
        p.load(new ByteArrayInputStream(body));
        if(!"26.3".equals(p.getProperty("minecraft")))return null;
        for(String k:List.of("pack","portPack","jar"))if(!p.getProperty(k,"").matches("[a-f0-9]{64}"))throw new IOException("Bad hash");
        String next=p.getProperty("version");
        if(!next.matches("[0-9]+[.][0-9]+[.][0-9]+[+]26[.]3"))throw new IOException("Bad version");
        return SemanticVersion.parse(next).compareTo(SemanticVersion.parse(current))>0?p:null;
    }
    static boolean ignored(String version){
        try{return version.equals(Files.readString(dir.resolve("ignored-version.txt")).strip());}
        catch(IOException e){return false;}
    }
    private static void check(){
        try(var in=request("latest-26.3.txt",null)){
            Properties next=verify(new String(in.readNBytes(65536),java.nio.charset.StandardCharsets.UTF_8),key,version);
            if(next!=null&&!ignored(next.getProperty("version")))offer=next;
        }catch(Exception e){System.err.println("[PackStudio] Update check: "+e);}
    }
    private static void prepare(Properties release)throws Exception{
        if(!Files.isRegularFile(target)||!target.toString().endsWith(".jar")||Files.isSymbolicLink(target))
            throw new IOException("Not a regular mod JAR");
        Path work=Files.createTempDirectory(dir,"update-");
        Path next=work.resolve("next.bin");
        String hash=release.getProperty("jar");
        download("PackStudio-26.3.jar",next,hash,64L<<20,release.getProperty("version"));
        try(var z=new ZipFile(next.toFile())){
            var cfg=new Properties();
            try(var in=z.getInputStream(z.getEntry("packstudio-release.properties"))){cfg.load(in);}
            if(!release.getProperty("portPack").equals(cfg.getProperty("portPack"))||!key.equals(cfg.getProperty("key")))
                throw new IOException("Release metadata mismatch");
            try(var in=z.getInputStream(z.getEntry("fabric.mod.json"))){
                String json=new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).replaceAll("\\s+","");
                if(!json.contains("\"version\":\""+release.getProperty("version")+"\"")||
                    !json.contains("\"id\":\"localtexturestudio\""))throw new IOException("Wrong mod");
            }
        }
        resources(release.getProperty("portPack"),release.getProperty("version"));
        String cls=Install.class.getName();
        String path=cls.replace('.','/')+".class";
        Files.createDirectories(work.resolve(path).getParent());
        try(var in=Install.class.getResourceAsStream("/"+path)){Files.copy(in,work.resolve(path));}
        String exe=File.separatorChar=='\\'?"javaw.exe":"java";
        Process helper=new ProcessBuilder(Path.of(System.getProperty("java.home"),"bin",exe).toString(),
            "-cp",work.toString(),cls,""+ProcessHandle.current().pid(),target.toString(),next.toString(),Install.hash(target),hash)
            .redirectErrorStream(true).redirectOutput(work.resolve("install.log").toFile()).start();
        for(int i=0;i<100&&helper.isAlive();i++){
            if(Files.exists(work.resolve("ready"))){ready=true;return;}
            Thread.sleep(100);
        }
        helper.destroy();
        throw new IOException("Installer did not start");
    }

    static final class Notice extends net.minecraft.client.gui.screens.Screen {
        final net.minecraft.client.gui.screens.Screen previous;
        final Properties release;
        final List<String> lines=new ArrayList<>();
        long started;
        volatile boolean busy;
        private boolean dismissed;
        private int scrollGrab=-1;
        volatile String error;
        int offset;
        float scale,hover,hoverLater,hoverSkip;
        static final int W=730;
        static final long WAIT=15_000_000_000L;
        Notice(net.minecraft.client.gui.screens.Screen previous,Properties release){
            super(net.minecraft.network.chat.Component.literal("Re-PackStudio"));
            this.previous=previous;this.release=release;
        }
        float em(){return 22*Math.clamp(TextureScreen.size/100f,.85f,1.25f);}
        @Override protected void init(){
            lines.clear();
            String text=release==null?problem:release.getProperty("notes","Обновление Re-PackStudio");
            var face=Typeface.get(TextureScreen.font,TextureScreen.flags[6]);
            for(String s:text.split("\\R")){
                s=s.strip();
                while(!s.isEmpty()){
                    int end=Math.min(s.length(),120);
                    while(end>1&&face.width(s.substring(0,end))*em()/40>W-126)end--;
                    if(end<s.length()){
                        int space=s.lastIndexOf(' ',end);
                        if(space>0)end=space;
                    }
                    lines.add(s.substring(0,end));s=s.substring(end).stripLeading();
                }
            }
            if(started==0)started=System.nanoTime();
        }
        int rows(){return Math.clamp(lines.size(),1,7);}
        int height(){return 362+rows()*35;}
        float factor(){
            return Math.min(width/820f,Math.min(height/(height()+90f),
                Math.min(width/1300f,height/800f)*Math.clamp(TextureScreen.zoom/100f,.85f,1.3f)));
        }
        double x(double v){return (v-width*.5)/scale+W*.5;}
        double y(double v){return (v-height*.5)/scale+height()*.5;}
        @Override public boolean shouldCloseOnEsc(){return !busy;}
        @Override public void onClose(){
            if(!busy){
                dismissed=true;
                minecraft.gui.setScreen(previous);
            }
        }
        @Override public boolean mouseScrolled(double x,double y,double h,double v){
            offset=Math.clamp(offset-(int)Math.signum(v),0,Math.max(0,lines.size()-rows()));return true;
        }
        void begin(){
            if(dismissed||busy||release==null)return;
            busy=true;error=null;
            CompletableFuture.runAsync(()->{
                try{prepare(release);}
                catch(Exception e){
                    System.err.println("[PackStudio] "+e);
                    error="Ошибка загрузки. Установленная версия сохранена.";busy=false;
                }
            });
        }
        @Override public void tick(){
            if(ready){minecraft.stop();return;}
            if(!dismissed&&release!=null&&!busy&&error==null&&System.nanoTime()-started>WAIT)begin();
        }
        boolean over(double mx,double my,int l,int r){
            return scale>0&&x(mx)>=l&&x(mx)<r&&y(my)>=height()-88&&y(my)<height()-28;
        }
        private int scrollThumb(){
            return Math.max(20,rows()*35*rows()/Math.max(1,lines.size()));
        }
        private void scrollTo(double mouseY){
            int travel=rows()*35-scrollThumb();
            if(travel>0)offset=Math.clamp((int)Math.round((y(mouseY)-180-scrollGrab)*(lines.size()-rows())/travel),0,lines.size()-rows());
        }
        @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event,double dx,double dy){int button=event.button();double my=event.y();
            if(button!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT||scrollGrab<0)return false;
            scrollTo(my);
            return true;
        }
        @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event){int button=event.button();double my=event.y();
            if(button!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT||scrollGrab<0)return false;
            scrollTo(my);scrollGrab=-1;return true;
        }
        @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean twice){double mx=event.x(),my=event.y();int button=event.button();
            if(button==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT&&!busy&&!dismissed&&scale>0){
                if(lines.size()>rows()&&x(mx)>=W-55&&x(mx)<=W-28&&y(my)>=180&&y(my)<180+rows()*35){
                    int thumb=scrollThumb(),top=180+offset*(rows()*35-thumb)/(lines.size()-rows());
                    scrollGrab=y(my)>=top&&y(my)<top+thumb?(int)(y(my)-top):thumb/2;
                    scrollTo(my);
                    return true;
                }
                if(over(mx,my,28,release==null?W-28:164)){onClose();return true;}
                if(release!=null&&over(mx,my,176,456)){
                    try{
                        Files.writeString(dir.resolve("ignored-version.txt"),release.getProperty("version"));
                        onClose();
                    }catch(IOException e){error="Не удалось сохранить выбор. Нажмите «Потом».";}
                    return true;
                }
                if(release!=null&&over(mx,my,468,W-28)){begin();return true;}
            }
            return false;
        }
        void label(net.minecraft.client.gui.GuiGraphicsExtractor g,String text,int x,int y,float px,int color,boolean center,boolean bold,int limit){
            Typeface.get(TextureScreen.font,bold||TextureScreen.flags[6]).draw(g,text,x,y,px,color,center,limit);
        }
        void rect(net.minecraft.client.gui.GuiGraphicsExtractor g,int x,int y,int w,int h,int r,int col){
            StudioGui.rounded(g,x,y,w,h,Math.min(h/2,r*TextureScreen.round/18),col);
        }
        @Override public void extractBackground(net.minecraft.client.gui.GuiGraphicsExtractor g,int x,int y,float d){}
        @Override public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor g,int mx,int my,float delta){
            int h=height(),accent=TextureScreen.accent,bg=TextureScreen.bg,ink=TextureScreen.ink,card=TextureScreen.card;
            int muted=TextureScreen.mix(ink,bg,.28);
            var win=minecraft.getWindow();
            Typeface.screenScale=win.getWidth()/(float)width;
            Typeface.screenScaleY=win.getHeight()/(float)height;
            double elapsed=(System.nanoTime()-started)/(double)WAIT;
            scale=factor()*(1-.055f*(float)Math.exp(-elapsed*250));
            super.extractBackground(g,-500,-500,delta);
            g.fill(0,0,width,height,0xac06070c);
            var m=g.pose();m.pushMatrix();
            m.translate(width*.5f,height*.5f);m.scale(scale,scale);m.translate(-W/2f,-h/2f);
            for(int i=21;i>0;i-=3)rect(g,-i,4-i,W+i*2,h+i*2,30+i,Math.round(22*TextureScreen.shadow/100f)<<24);
            rect(g,0,0,W,h,30,bg);
            m.pushMatrix();m.translate(-91,-13);Brand.draw(g,accent);m.popMatrix();
            label(g,"Re-PackStudio",126,46,32,ink,false,true,350);
            label(g,release==null?"Ресурсы недоступны":"Доступно обновление",126,82,em(),muted,false,false,365);
            if(release!=null){
                rect(g,W-218,36,190,50,16,TextureScreen.mix(bg,accent,.15));
                label(g,release.getProperty("version"),W-123,61,21,accent,true,true,166);
            }
            rect(g,28,124,W-56,rows()*35+72,20,TextureScreen.mix(card,ink,.035));
            label(g,release==null?"Как исправить":"Что нового",52,157,23,accent,false,true,500);
            for(int i=0;i<rows()&&i+offset<lines.size();i++)
                label(g,lines.get(i+offset),52,195+i*35,em(),ink,false,false,W-118);
            if(lines.size()>rows()){
                int len=rows()*35,thumb=scrollThumb();
                rect(g,W-44,180,5,len,2,TextureScreen.mix(card,ink,.12));
                rect(g,W-44,180+offset*(len-thumb)/(lines.size()-rows()),5,thumb,2,accent);
            }
            if(release!=null){
                String text=busy?"Загрузка и проверка файлов…":error!=null?error:
                    "Автозагрузка через "+Math.max(0,(int)Math.ceil((1-elapsed)*15))+" с. Затем игра закроется.";
                label(g,text,32,h-146,20,muted,false,false,W-64);
                rect(g,32,h-120,W-64,6,3,TextureScreen.mix(card,ink,.15));
                int bar=(int)((W-64)*Math.clamp(1-elapsed,0,1));
                if(busy){
                    int pos=(int)((W-224)*(.5+.5*Math.sin(elapsed*42)));
                    rect(g,32+pos,h-120,160,6,3,accent);
                }else if(bar>4&&error==null)rect(g,32,h-120,bar,6,3,accent);
            }
            if(busy)label(g,"После обновления запустите Minecraft снова",W/2,h-58,22,ink,true,true,W-88);
            else{
                int right=release==null?W-28:164;
                hoverLater+=((over(mx,my,28,right)?1:0)-hoverLater)*.22f;
                rect(g,28,h-88,right-28,60,17,TextureScreen.mix(card,ink,.06+.09*hoverLater));
                label(g,release==null?"Продолжить без мода":"Потом",(28+right)/2,h-58,em(),ink,true,false,right-48);
                if(release!=null){
                    hoverSkip+=((over(mx,my,176,456)?1:0)-hoverSkip)*.22f;
                    rect(g,176,h-88,280,60,17,TextureScreen.mix(card,ink,.06+.09*hoverSkip));
                    label(g,"Больше не напоминать",316,h-58,em(),ink,true,false,258);
                    hover+=((over(mx,my,468,W-28)?1:0)-hover)*.22f;
                    rect(g,468,h-88,W-496,60,17,TextureScreen.mix(accent,-1,.12*hover));
                    int brightness=(accent>>16&255)*3+(accent>>8&255)*6+(accent&255);
                    label(g,error!=null?"Повторить":"Обновить сейчас",(W+440)/2,h-58,em(),brightness>1450?0xff131417:-1,true,true,W-520);
                }
            }
            m.popMatrix();
            String file=transfer;
            if(busy&&file!=null){
                float k=Math.min(scale*.8f,Math.max(0,(height-h*scale-12)/205));
                if(k>.08f){
                    m.pushMatrix();m.translate(width*.5f,3);m.scale(k,k);
                    ApplyScreen.toast(g,file,"Загружаем с сервера…"+(progress>=0?"  "+progress+"%":""),elapsed*15);
                    m.popMatrix();
                }
            }
        }
    }
}
