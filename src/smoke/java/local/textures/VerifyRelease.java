package local.textures;

import java.nio.file.*;
import java.util.*;
import java.util.zip.ZipFile;

public final class VerifyRelease {
    public static void main(String[] args)throws Exception{
        Path dir=Path.of("build/distribution");
        String message=Files.readString(dir.resolve("latest.txt"));
        Properties cfg=new Properties();
        try(var jar=new ZipFile(dir.resolve("PackStudio.jar").toFile())){
            if(jar.stream().anyMatch(e->e.getName().startsWith("resourcepacks/")||(!e.isDirectory()&&e.getName().startsWith("assets/packstudio_cergif/")&&!Bundle.embedded(e.getName()))))
                throw new AssertionError("Asset leak");
            try(var in=jar.getInputStream(jar.getEntry("packstudio-release.properties"))){cfg.load(in);}
        }
        String key=cfg.getProperty("key");
        Properties offer=Updates.verify(message,key,"0.0.0+1.21.4");
        if(!offer.getProperty("jar").equals(Install.hash(dir.resolve("PackStudio.jar")))||
            !offer.getProperty("pack").equals(Install.hash(dir.resolve("textures.zip")))||
            !offer.getProperty("pack").equals(cfg.getProperty("pack")))throw new AssertionError("Wrong files");
        if(Updates.verify(message,key,offer.getProperty("version"))!=null||
            Updates.verify(message,key,"9999.0.0+1.21.4")!=null)throw new AssertionError("Invalid upgrade direction");
        int pos=message.indexOf('\n')+5;
        String bad=message.substring(0,pos)+(message.charAt(pos)=='A'?"B":"A")+message.substring(pos+1);
        try{
            Updates.verify(bad,key,"0.0.0+1.21.4");
            throw new AssertionError("Tampered message accepted");
        }catch(java.security.SignatureException expected){}
        System.out.println("Release signature, file hashes, version and tamper tests PASS");
    }
}
