package local.textures;

import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.HexFormat;
import static java.nio.file.StandardCopyOption.*;

// Runs in a separate JVM with only this class on its classpath.
public final class Install {
    static String hash(Path path)throws IOException{
        try{
            var digest=MessageDigest.getInstance("SHA-256");
            try(var in=new DigestInputStream(Files.newInputStream(path),digest)){
                in.transferTo(OutputStream.nullOutputStream());
            }
            return HexFormat.of().formatHex(digest.digest());
        }catch(NoSuchAlgorithmException e){throw new AssertionError(e);}
    }
    public static void main(String[] args)throws Exception{
        var parent=ProcessHandle.of(Long.parseLong(args[0]));
        Path target=Path.of(args[1]),next=Path.of(args[2]);
        Path ready=next.resolveSibling("ready");
        Files.createFile(ready);
        if(parent.isPresent())parent.get().onExit().get(15,java.util.concurrent.TimeUnit.MINUTES);
        if(!hash(target).equals(args[3])||!hash(next).equals(args[4]))throw new IOException("Unexpected file change");
        Path backup=target.resolveSibling(target.getFileName()+".bak");
        Path temp=Files.createTempFile(target.getParent(),"packstudio-",".tmp");
        try{
            Files.copy(next,temp,REPLACE_EXISTING);
            if(!hash(temp).equals(args[4]))throw new IOException("Copy failed");
            Files.copy(target,backup,REPLACE_EXISTING);
            for(int i=0;;i++){
                try{Files.move(temp,target,ATOMIC_MOVE,REPLACE_EXISTING);break;}
                catch(AccessDeniedException locked){if(i>=60)throw locked;Thread.sleep(250);}
            }
            Files.deleteIfExists(next);
            System.out.println("PackStudio installed");
        }finally{Files.deleteIfExists(temp);}
    }
}
