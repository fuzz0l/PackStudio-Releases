import java.io.*;
import java.util.*;
import java.util.zip.*;
import java.nio.file.*;
import java.security.*;
import java.security.spec.*;
class SignPorts {
    static String hash(Path p)throws Exception{
        var md=MessageDigest.getInstance("SHA-256");
        try(var in=new DigestInputStream(Files.newInputStream(p),md)){in.transferTo(OutputStream.nullOutputStream());}
        return HexFormat.of().formatHex(md.digest());
    }
    public static void main(String[] args)throws Exception{
        var dst=Files.createDirectories(Path.of("build/ports152"));
        var kp=Path.of(System.getProperty("user.home"),".packstudio-release");
        var key=KeyFactory.getInstance("Ed25519");
        var signer=Signature.getInstance("Ed25519");
        var pub=kp.resolve("public.der");
        if(!hash(pub).equalsIgnoreCase(Files.readString(Path.of("publisher.sha256")).strip()))throw new IOException("Publisher mismatch");
        for(String v:args){
            var legacy=hash(Path.of("build/distribution/textures.zip"));
            var pack=hash(dst.resolve("textures-"+v+".zip"));
            if(!legacy.equals(pack))throw new IOException("Incompatible 1.1.4 alias: "+v);
            String ver="1.15.2+"+v;
            Path built=Path.of("ports",v,"build/libs/Re-PackStudio-"+ver+".jar");
            Path jar=dst.resolve("PackStudio-"+v+".jar");
            try(var z=new ZipFile(built.toFile())){
                Properties cfg=new Properties();
                cfg.load(z.getInputStream(z.getEntry("packstudio-release.properties")));
                String json=new String(z.getInputStream(z.getEntry("fabric.mod.json")).readAllBytes());
                if(!json.contains(ver)||!pack.equals(cfg.getProperty("portPack"))||!legacy.equals(cfg.getProperty("pack"))||!cfg.getProperty("key").equals(Base64.getEncoder().encodeToString(Files.readAllBytes(pub))))throw new IOException("Invalid "+v);
            }
            Files.copy(built,jar,StandardCopyOption.REPLACE_EXISTING);
            Properties manifest=new Properties();
            manifest.setProperty("version",ver);
            manifest.setProperty("minecraft",v);
            manifest.setProperty("jar",hash(jar));
            manifest.setProperty("pack",legacy);
            manifest.setProperty("portPack",pack);
            manifest.setProperty("notes","Re-PackStudio для Minecraft "+v+". "+Files.readString(Path.of("changes.txt")).strip());
            var out=new ByteArrayOutputStream();
            manifest.store(out,null);
            signer.initSign(key.generatePrivate(new PKCS8EncodedKeySpec(Files.readAllBytes(kp.resolve("signing.pk8")))));
            signer.update(out.toByteArray());
            byte[] sig=signer.sign();
            signer.initVerify(key.generatePublic(new X509EncodedKeySpec(Files.readAllBytes(pub))));
            signer.update(out.toByteArray());
            if(!signer.verify(sig))throw new IOException("Signature");
            Files.writeString(dst.resolve("latest-"+v+".txt"),Base64.getEncoder().encodeToString(sig)+"\n"+Base64.getEncoder().encodeToString(out.toByteArray()));
            System.out.println("Verified "+ver);
        }
    }
}
