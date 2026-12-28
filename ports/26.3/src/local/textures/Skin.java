package local.textures;

record Skin(int category,int sub,int material,String name,int primary,int detail,int shade,int alpha) {
    private static final String[] tools="netherite diamond iron golden stone wooden".split(" ");
    private static final String[] armor="netherite diamond iron golden chainmail leather".split(" ");
    static String id(int cat,int sub,int mat){
        String id=Catalog.items[cat].split(" ")[sub];
        if(cat==0&&sub<5||cat==1&&sub==0)
            id=(cat==0?tools:armor)[mat]+id.substring(id.indexOf('_'));
        return id;
    }
    static String key(int cat,int sub,int mat){
        return switch(cat){
            case 0,1,3,4,5,6->id(cat,sub,mat);
            case 8->sub==0?"sound_hits":"sound_totems";
            case 9->"potion_"+sub;
            default->"category_"+cat;
        };
    }
    String key(){return key(category,sub,material);}
    int index(){return Catalog.names(category,sub).indexOf(name);}
    boolean original(){return index()==Catalog.defaultIndex(category);}
    int[] pigments(){return new int[]{primary,detail,shade};}
    Variant model(int part){
        String id=id(category,sub,material);
        if(category==1&&sub==0)id=id.replace("chestplate",Catalog.armorParts[part]);
        return Variant.choose(id,category,sub,index(),part,pigments());
    }
    Skin forSub(int other){return new Skin(category,other,material,name,primary,detail,shade,alpha);}
    String save(){
        return category+","+sub+","+material+","+primary+","+detail+","+shade+","+alpha+","+name;
    }
    static Skin parse(String value){
        String[] parts=value.split(",",8);
        var skin=new Skin(Integer.parseInt(parts[0]),Integer.parseInt(parts[1]),Integer.parseInt(parts[2]),
            parts[7],Integer.parseInt(parts[3]),Integer.parseInt(parts[4]),Integer.parseInt(parts[5]),Integer.parseInt(parts[6]));
        if(skin.category==8&&skin.sub==0&&skin.index()<0&&Catalog.names(8,1).contains(skin.name))
            skin=skin.forSub(1);
        if(skin.index()<0||skin.alpha<0||skin.alpha>100||skin.material<0||skin.material>5)
            throw new IllegalArgumentException(value);
        return skin;
    }
}
