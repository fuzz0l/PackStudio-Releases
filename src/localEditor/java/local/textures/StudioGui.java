package local.textures;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.class_1921;
import net.minecraft.class_2960;
import net.minecraft.class_332;

/** Local rendering primitives using the recovered original artwork and fonts. */
final class StudioGui {
    static final int PANEL = 0xff18191b;
    static final int INNER = 0xff121315;
    static final int CARD = 0xff222326;
    static final int HOVER = 0xff2c2d31;
    static final int BORDER = 0xff34353a;
    static final int TEXT = 0xfff2f2f2;
    static final int MUTED = 0xffb5b5b8;
    static final int DIM = 0xff7c7c80;
    static final int ACCENT = 0xffff922b;
    private static final Map<String, Integer> ICON_INDEX = loadIcons();

    private StudioGui() { }

    static class_2960 id(String path) { return class_2960.method_60655("localtexturestudio", path); }

    private static Map<String, Integer> loadIcons() {
        Map<String, Integer> result = new HashMap<>();
        try (var stream = StudioGui.class.getResourceAsStream("/assets/localtexturestudio/textures/gui/icons.txt")) {
            if (stream == null) return result;
            String[] names = new String(stream.readAllBytes(), StandardCharsets.UTF_8).split("\\|")[0].split(",");
            for (int i = 0; i < names.length; i++) result.put(names[i].trim(), i);
        } catch (IOException ignored) { }
        return result;
    }

    static void rounded(class_332 context, int x, int y, int width, int height, int radius, int color) {
        UiRaster.rect(context,x,y,width,height,radius,color,0);
    }

    static void outline(class_332 context, int x, int y, int width, int height, int radius, int edge, int fill) {
        rounded(context, x, y, width, height, radius, edge);
        UiRaster.rect(context,x,y,width,height,radius,fill,1);
    }

    static void picture(class_332 context, class_2960 image, int x, int y, int width, int height,
                        int imageWidth, int imageHeight) {
        context.method_25293(class_1921::method_62277, image, x, y, 0, 0, width, height,
                imageWidth, imageHeight, imageWidth, imageHeight, -1);
    }

    static void icon(class_332 context, String name, int x, int y, int size) {
        symbol(context,name,x+size/2,y+size/2,Math.round(size*.82f),TextureScreen.ink);
    }

    static void symbol(class_332 context,String name,int centerX,int centerY,int side,int color) {
        Integer index=ICON_INDEX.get(name);
        if(index!=null||name.startsWith("dock_"))
            UiRaster.symbol(context,name,index==null?0:index,centerX,centerY,side,color);
    }

    static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

}
