"""Import only named pack data into PackStudio. Run after import_cergif.py on a fresh output."""
from pathlib import Path
import collections, hashlib, io, json, re, struct, subprocess, sys, zipfile
from PIL import Image

root=Path(__file__).resolve().parents[1]
out=root/'src/localEditor/resources'
assets=out/'assets/packstudio_cergif'
source=Path(sys.argv[1])
rar=Path(sys.argv[2])
vanilla=zipfile.ZipFile(sys.argv[3])
sekai=zipfile.ZipFile(source)
(out/'Sekai-credits.txt').write_bytes(sekai.read('credits.txt'))
ns='packstudio_cergif:'
rows=[line.split('\t') for line in (assets/'catalog.tsv').read_text(encoding='utf8').splitlines() if '\tCergif\t' in line]
seen=set()
operations=[]
failures=[]
stats=collections.Counter()
def digest(data):
    return hashlib.sha256(data).hexdigest()
def png(data):
    if not data or not data.startswith(b'\x89PNG'):return None
    try:
        with Image.open(io.BytesIO(data)) as im:
            if im.width*im.height>20000000:return None
            im.load()
            return im.size
    except (ValueError,OSError,Image.DecompressionBombError):
        stats['bad PNG']+=1
        return None
def signature(data):
    with Image.open(io.BytesIO(data)) as im:
        im.load()
        return (im.size,digest(im.convert('RGBA').tobytes()))
def put(path,data,crop=None,atlas=False):
    if not re.fullmatch('[a-z0-9_./-]+',path) or '..' in path or path.startswith('/'):raise ValueError(path)
    f=assets/path
    f.parent.mkdir(parents=True,exist_ok=True)
    f.write_bytes(data if isinstance(data,bytes) else json.dumps(data,ensure_ascii=False).encode())
    if crop: operations.append([f,*crop])
    elif atlas:
        w,h=png(data)
        if w%16 or w>512 or w!=h and not Path(str(f)+'.mcmeta').exists(): operations.append([f])
def clean(s):
    s=re.sub(r'§.|https?://\S+|@\S+|_?1\.2\d(?:\.\d+)?', '',s)
    s=re.sub(r'\s+',' ',s.replace('_',' ')).strip(' !.-/')
    return s or 'Pack'
def row(group,label,code,extra='',tag=''):
    rows.append([group,clean(label),code,extra,origin,tag])
    stats[origin]+=1
def unique(group,signature):
    if (group,signature) in seen:
        stats['duplicates']+=1
        return False
    seen.add((group,signature))
    return True
def model_entry(group,label,uid,model,extra='',tag=''):
    code='custom/'+uid
    put('models/item/'+code+'.json',model)
    put('items/'+code+'.json',{'model':{'type':'minecraft:model','model':ns+'item/'+code}})
    row(group,label,code,extra,tag)
def sprite(group,label,data,meta=None,tag=''):
    if not png(data):return
    key=signature(data)
    if not unique(group,(key,meta)):return
    uid=prefix+'_'+group+'_'+digest(data+(meta or b''))[:16]
    base='item/custom/'+uid
    if meta:
        try:
            info=json.loads(meta.decode('utf-8-sig'))
            if 'animation' in info and key[0][1]>key[0][0] and key[0][1]%key[0][0]==0:
                put('textures/'+base+'.png.mcmeta',info)
        except ValueError:pass
    put('textures/'+base+'.png',data,atlas=True)
    parent='handheld' if group in ('sword','pickaxe','axe','lopata','motiga','mace','trezubec','udochka') else 'generated'
    model_entry(group,label,uid,{'parent':'minecraft:item/'+parent,'textures':{'layer0':ns+base}},base,tag)
def one(group,label,data,crop=None):
    if not png(data) or not unique(group,(signature(data),crop)):return
    code=group+'/'+prefix+'_'+digest(data)[:16]
    put('textures/gui/'+code+'.png',data,crop)
    row(group,label,code)
def armor(name,material,raw):
    if not all(png(d) for d in raw[:2]):return
    if not unique('armor',tuple(signature(d) if d else None for d in raw)):return
    uid=prefix+'_'+digest(b''.join(raw))[:16]
    for folder,data in zip(['humanoid','humanoid_leggings'],raw):
        put('textures/entity/equipment/'+folder+'/'+uid+'.png',data)
    for i,icon in enumerate(raw[2:]):
        if png(icon):put('textures/gear/'+uid+'/'+str(i)+'.png',icon)
    row('armor',name+' · '+materials.get(material,material),'armor/'+uid,material)
def hud(group,name,files):
    if not files:return
    key=tuple((k,digest(d)) for k,d in sorted(files.items()))
    if not unique(group,key):return
    code={'sitost':'hud','hotbar':'hotbar','bossbar':'bossbar','particle':'particle'}[group]+'/'+prefix+'_'+digest(str(key).encode())[:16]
    first=next(iter(files))
    for k,data in files.items():
        path='particles/'+code.split('/')[1] if group=='particle' else 'textures/gui/'+code
        put(path+'/'+k+'.png',data)
    preview={'sitost':'food_full','hotbar':'hotbar','bossbar':'pink_progress','particle':'critical_hit'}[group]
    put('textures/gui/'+code+('_preview' if group=='sitost' else '')+'.png',files.get(preview,files[first]))
    row(group,name,code,','.join(files))
materials=dict(netherite='Незерит',diamond='Алмаз',iron='Железо',stone='Камень',wooden='Дерево',golden='Золото',gold='Золото',chainmail='Кольчуга',leather='Кожа',copper='Медь')
# Match the existing mod's native textures before appending new sources.
for group,_,code,extra,_,tag in rows:
    file=assets/('textures/'+extra+'.png')
    if extra.startswith('item/') and file.is_file():
        seen.add((group,(signature(file.read_bytes()),None)))
    if group=='armor':
        uid=code.split('/')[1]
        data=[(assets/f'textures/entity/equipment/{folder}/{uid}.png').read_bytes() for folder in ('humanoid','humanoid_leggings')]
        seen.add((group,tuple([signature(d) for d in data]+[None]*4)))
origin,prefix='Sekai','sk'
z=zipfile.ZipFile(io.BytesIO(sekai.read('collection.zip')))
for line in sekai.read('collection.tsv').decode().splitlines():
    kind,i,mat,name=line.split('\t',3)
    name=re.sub(r'^\d+ ','',name.split('  /  ')[0])
    data=z.read(kind+i+'.png')
    if kind=='S':sprite('sword',name,data)
    elif kind=='P':sprite('prochee13',name,data)
    elif kind=='C':one('crosshair',name,data)
    else:raise ValueError(kind)
f=io.BytesIO(sekai.read('armor.bin'))
def num():return struct.unpack('>I',f.read(4))[0]
for _ in range(num()):
    mat={5:'diamond',6:'netherite'}[num()]
    label=f.read(int.from_bytes(f.read(2),'big')).decode()
    end=num()+f.tell()
    parts=[f.read(num()) for i in range(6)]
    assert f.tell()==end
    armor(label,mat,parts)
assert not f.read()
for archive in ('catalog.zip','legacy.zip','additions.zip'):
    z=zipfile.ZipFile(io.BytesIO(sekai.read(archive)))
    for fn in z.namelist():
        if fn.endswith('.zip'):
            inner=zipfile.ZipFile(io.BytesIO(z.read(fn)))
            items=[(n,inner.read(n)) for n in inner.namelist()]
        else: items=[(fn,z.read(fn))]
        name=re.sub(r'^\d+ ','',fn.split('/')[0].removesuffix('.zip'))
        for path,data in items:
            if not path.endswith('.png'):continue
            base=Path(path).stem
            if 'sword' in base or base=='knockback':sprite('sword',name,data)
            if 'pearl' in base:sprite('prochee13',name,data)
            if base=='golden_apple':sprite('eda0',name,data)
            if base=='apple':sprite('eda5',name,data)
            if base=='crosshair':one('crosshair',name,data)
            if base=='icons':one('crosshair',name,data,(0,0,15,15))
print('Sekai',stats,flush=True)

origin,prefix='MawGram','mg'
groups={
 'golden_apple':'eda0','golden_carrot':'eda1','chorus_fruit':'eda2','cooked_beef':'eda3','enchanted_golden_apple':'eda4','apple':'eda5',
 'elytra':'elytra','mace':'mace','trident':'trezubec','crossbow':'arbalet','bow':'luk','fishing_rod':'udochka','shield':'shiled',
 'totem_of_undying':'talisman','splash_potion':'baff','potion_bottle_splash':'baff','potion':'baff',
 'bow_standby':'luk','fishing_rod_uncast':'udochka','crossbow_standby':'arbalet','handheld_mace':'mace',
 'bow_pulling_0':'luk','totem':'talisman','mace_in_hand':'mace','eye_of_ender':'prochee1','exp_bottle':'prochee5'}
for i,item in enumerate('phantom_membrane ender_eye wind_charge end_crystal dried_kelp experience_bottle heart_of_the_sea snowball nether_star netherite_scrap prismarine_shard popped_chorus_fruit firework_rocket ender_pearl sugar'.split()):
    groups[item]='prochee'+str(i)
for material in [*materials,'wood']:
    for item,key in zip('sword pickaxe axe shovel hoe'.split(),'sword pickaxe axe lopata motiga'.split()):groups[material+'_'+item]=key

def translate(value):
    namespace,sep,path=value.partition(':')
    if not sep:return 'minecraft/'+value
    return namespace+'/'+path
def complete_faces(art):
    if not art.get('elements'):return
    textures=art['textures']
    fallback=next(v for v in textures.values() if not v.startswith('#'))
    textures.setdefault('particle',fallback)
    for elem in art['elements']:
        faces=elem.get('faces',{})
        # Some Blockbench exports use a placeholder on one side of a textured element.
        default=next((face['texture'] for face in faces.values() if face['texture']!='#missing'),'#particle')
        for face in faces.values():
            if face['texture']=='#missing':face['texture']=default
def model(files,group,label,definition):
    # Copy only self-contained model geometry and its directly referenced textures.
    textures={}
    used=set()
    while definition:
        if definition in used:return False
        used.add(definition)
        try:m=json.loads(files[definition].decode('utf-8-sig'))
        except (KeyError,ValueError):return False
        textures={**m.get('textures',{}),**textures}
        if 'elements' in m:break
        parent=m.get('parent','')
        if not parent or parent.split('/')[-1] in ('handheld','generated','handheld_rod'):break
        namespace,path=translate(parent).split('/',1)
        definition=namespace+'/models/'+path+'.json'
        if definition not in files:break
    if not textures:return False
    resources={}
    aliases={}
    for k,v in textures.items():
        if v.startswith('#'):aliases[k]=v;continue
        nsid,p=translate(v.lower()).split('/',1)
        path=nsid+'/textures/'+p+'.png'
        if path not in files:path=path.replace('/items/','/item/')
        data=files.get(path)
        if not png(data):
            if k=='particle':continue
            if 'assets/'+path in vanilla.namelist():aliases[k]=v;continue
            if k in ('layer0','0') or 'elements' in m:return False
            continue
        resources[k]=(data,files.get(path+'.mcmeta'))
    if not resources:return False
    if not m.get('elements') and len(resources)==1:
        sprite(group,label,*next(iter(resources.values())))
        return True
    art={k:m[k] for k in ('display','gui_light','elements','ambientocclusion') if k in m}
    if not art.get('elements'):art['parent']='minecraft:item/handheld' if group=='sword' else 'minecraft:item/generated'
    for elem in art.get('elements',[]):
        for coord in ('from','to'):
            elem[coord]=[min(32,max(-16,x)) for x in elem[coord]]
        rot=elem.get('rotation')
        if rot:
            if 'angle' not in rot or 'axis' not in rot:elem.pop('rotation')
            else:rot['angle']=min((-45,-22.5,0,22.5,45),key=lambda a:abs(rot['angle']-a))
    for k,(data,meta) in resources.items():
        ref='item/custom/map_'+digest(data+(meta or b''))[:16]
        aliases[k]=ns+ref
    art['textures']=aliases
    uid='mg_'+group+'_'+digest(json.dumps(art,sort_keys=True).encode())[:16]
    if not unique(group,uid):return True
    for k,(data,meta) in resources.items():
        target='textures/'+aliases[k].split(':')[1]+'.png'
        if meta:
            try:put(target+'.mcmeta',json.loads(meta.decode('utf-8-sig')))
            except ValueError:pass
        put(target,data,atlas=True)
    complete_faces(art)
    model_entry(group,label,uid,art)
    return True

def read_zip(file):
    with zipfile.ZipFile(file) as z:
        return {n:z.read(n) for n in z.namelist() if n.lower().endswith(('.png','.mcmeta','.ogg','.json','.ttf','.zip'))}
def packs():
    for path in sorted(rar.iterdir()):
        if path.is_dir():
            yield path.name,{p.relative_to(path).as_posix():p.read_bytes() for p in path.rglob('*') if p.is_file() and p.suffix.lower() in ('.png','.mcmeta','.ogg','.json','.ttf')}
    for path in sorted(rar.rglob('*.zip')):
        try:files=read_zip(path)
        except zipfile.BadZipFile:
            temp=root/'build/pack-read.zip'
            subprocess.run(['java','-cp',str(root/'build/importer'),'PackMedia','zip',str(path),str(temp)],check=True)
            files=read_zip(temp)
        for k,b in files.items():
            if k.endswith('.zip') and zipfile.is_zipfile(io.BytesIO(b)):
                try:child=read_zip(io.BytesIO(b))
                except zipfile.BadZipFile:
                    packed=root/'build/child.zip'
                    packed.write_bytes(b)
                    temp=root/'build/pack-read.zip'
                    subprocess.run(['java','-cp',str(root/'build/importer'),'PackMedia','zip',str(packed),str(temp)],check=True)
                    child=read_zip(temp)
                yield path.stem+" "+Path(k).stem,child
        yield path.stem,files

# Extra vanilla assets outside the switcher's supported slots remain opt-in in the resource pack list.
optional=[]
vanilla_files=set(vanilla.namelist())
index=Path(sys.argv[3]).parent.parent/'assets/indexes/1.21.4-19.json'
effects=json.loads(index.read_text(encoding='utf8'))['objects']
def extras(name,files):
    collect={}
    for path,data in files.items():
        if not path.startswith('minecraft/'):continue
        path=path.replace('textures/items/','textures/item/').replace('textures/blocks/','textures/block/')
        if not path.startswith(('minecraft/textures/','minecraft/sounds/')):continue
        if not path.endswith(('.png','.ogg','.png.mcmeta')) or any(x in path for x in ('/music/','/records/','/disc/')):continue
        k='assets/'+path
        if path.endswith('.ogg'):
            if not data.startswith(b'OggS'):continue
            targets=[path]
            if path.endswith('/mace/smash_air.ogg'):
                targets=[p for p in effects if p.startswith('minecraft/sounds/item/mace/smash_air')]
            elif path.endswith('/mace/cbar_hit2.ogg'):
                targets=[p for p in effects if re.fullmatch(r'minecraft/sounds/item/mace/smash_(air|ground)\d+.ogg',p)]
            elif path.endswith('/mace/cbar_hit1.ogg'):
                targets=['minecraft/sounds/item/mace/smash_ground_heavy.ogg']
            for target in targets:
                if target in effects and hashlib.sha1(data).hexdigest()!=effects[target]['hash']:
                    collect['assets/'+target]=data
            continue
        if k not in vanilla_files:continue
        if data==vanilla.read(k):continue
        if k.endswith('.png') and not png(data):continue
        if k.endswith('.mcmeta'):
            try:data=json.loads(data.decode('utf-8-sig'))
            except ValueError:continue
            if 'animation' not in data:continue
            data=json.dumps(data).encode()
        collect[k]=data
    extra_count=sum(not k.startswith(('assets/minecraft/textures/item/','assets/minecraft/textures/gui/sprites/hud/')) for k in collect)
    if extra_count<3 and not any(k.endswith('.ogg') for k in collect):return
    identifier='mawgram_'+digest(name.encode())[:10]
    folder=out/'resourcepacks'/identifier
    for k,data in collect.items():
        p=folder/k
        p.parent.mkdir(parents=True,exist_ok=True)
        p.write_bytes(data)
    (folder/'pack.mcmeta').write_text(json.dumps({'pack':{'pack_format':46,'description':'MawGram · '+clean(name)}},ensure_ascii=False),encoding='utf8')
    optional.append(identifier+'\t'+clean(name))
    stats['extra files']+=len(collect)

for name,source_files in packs():
    files={}
    for k,data in source_files.items():
        path=k.replace('\\','/').lower().split('assets/')[-1]
        if path.startswith(('minecraft/','cskins_user/','z/','funtime/','appleskin/')) and '..' not in path:
            files[path]=data
    if not files:continue
    label=clean(name)
    if name.endswith('.zip'):label=clean(name[:-4])
    if name=='cergif_skins_auto':label='Auto'
    extras(name,files)
    for k,data in files.items():
        base=Path(k).stem
        if k.startswith('minecraft/models/item/') and k.endswith('.json') and base in groups:
            if not model(files,groups[base],label,k) and b'"elements"' in data:failures.append(name+' '+k)
        if k.startswith('cskins_user/models/item/') and k.endswith('.json'):
            cat=k.split('/')[3]
            if cat in ('mace','sword','totem'):model(files,groups.get(cat,cat),label,k)
        if k.startswith(('minecraft/textures/item/','minecraft/textures/items/')) and k.endswith('.png') and base in groups:
            sprite(groups[base],label,data,files.get(k+'.mcmeta'))
        if k.startswith('minecraft/textures/item/_/') and k.endswith('.png'):sprite('talisman',label,data)
        if k.startswith('minecraft/textures/misc/enchanted') and 'glint' in k and k.endswith('.png'):one('glint',label,data)
        if k.startswith(('minecraft/textures/models/armor/','minecraft/textures/entity/equipment/humanoid/','cskins_user/textures/entity/equipment/humanoid/')) and k.endswith('.png'):
            second=k.replace('/humanoid/','/humanoid_leggings/').replace('_layer_1.','_layer_2.')
            if second==k or second not in files:continue
            mat=base.removesuffix('_layer_1')
            raw=[data,files[second]]+[files.get(f'minecraft/textures/item/{mat}_{part}.png',files.get(f'minecraft/textures/items/{mat}_{part}.png',b'')) for part in ('helmet','chestplate','leggings','boots')]
            armor(label,mat,raw)
        if k=='minecraft/textures/entity/equipment/wings/elytra.png' or k=='minecraft/textures/entity/elytra.png':
            one('elytra',label,data)
    tex='minecraft/textures/'
    gui=tex+'gui/'
    def first(*paths):
        return next((files[k] for k in paths if k in files),None)
    def block(*names):
        return first(*(tex+folder+'/'+base+'.png' for folder in ('block','blocks') for base in names))
    for group,side,top,bottom in [('bloki0','tnt_side','tnt_top','tnt_bottom'),('bloki1','ancient_debris_side','ancient_debris_top',None),('bloki2','obsidian',None,None),('bloki3','grass_block_side','grass_block_top',None)]:
        data=block(side,side.replace('grass_block','grass'))
        if not png(data):continue
        roof=block(top,top.replace('grass_block','grass')) if top else None
        base=block(bottom) if bottom else None
        uid='block/'+group+'_'+digest(data+(roof or b'')+(base or b''))[:12]
        if unique(group,uid):
            for face,img in enumerate([data,roof or data,base or roof or data]):put(f'textures/gui/{uid}/{face}.png',img)
            row(group,label,uid)
    data=block('water_still')
    if data:one('water',label,data)
    data=block('fire_0','fire_layer_0')
    if png(data) and png(data)[1]>=png(data)[0] and unique('fire',signature(data)):
        uid='fire/mg_'+digest(data)[:12]
        for i,strip in enumerate([data,block('fire_1','fire_layer_1') or data]):
            if png(strip)[0]>png(strip)[1]:strip=data
            put(f'textures/gui/{uid}/fire_{i}.png',strip)
        put('textures/gui/'+uid+'/preview.png',data)
        row('fire',label,uid)
    inv=files.get(gui+'container/inventory.png')
    if png(inv) and unique('inventory',signature(inv)):
        uid='mg_'+digest(inv)[:14]
        put('textures/gui/inv/'+uid+'/inventory.png',inv)
        put('textures/gui/inv/'+uid+'/preview.png',inv,(0,0,176,166))
        row('inventory',label,'inventory/'+uid)
    reticle=files.get(gui+'sprites/hud/crosshair.png')
    if reticle:one('crosshair',label,reticle)
    elif gui+'icons.png' in files:one('crosshair',label,files[gui+'icons.png'],(0,0,15,15))
    for group,folder,pattern in [('hotbar','gui/sprites/hud/','hotbar'),('bossbar','gui/sprites/boss_bar/',''),('sitost','gui/sprites/hud/','food_'),('particle','particle/','')]:
        path=tex+folder
        match={k[len(path):-4]:d for k,d in files.items() if k.startswith(path+pattern) and k.endswith('.png') and png(d) and re.fullmatch('[a-z0-9_/.-]+',k)}
        if group=='particle':match={k:v for k,v in match.items() if 'assets/'+path+k+'.png' in vanilla_files}
        hud(group,label,match)
    for k,data in files.items():
        if k.endswith(('.ogg',)) and re.search(r'(attack/crit|totem/use|random/(successful_hit|bowhit)|player/attack/strong)',k):
            if not data.startswith(b'OggS') or not unique('sounds',digest(data)):continue
            uid='crit/mg_'+digest(data)[:14]
            put('sounds/'+uid+'.ogg',data)
            group='sound_totems' if '/totem/' in k else 'sound_hits'
            row(group,label+' · '+Path(k).stem,uid)
    print(name,len(rows),flush=True)

def potion_layers():
    packs_by_name={entry.split('\t')[1]:entry.split('\t')[0] for entry in optional}
    for group,label,code,extra,origin,tag in rows:
        if group!='baff' or origin!='MawGram':continue
        model='models/item/'+code+'.json'
        art=json.loads((assets/model).read_text('utf8'))
        textures=art['textures']
        if 'layer1' not in textures:
            folder=out/'resourcepacks'/packs_by_name[label]/'assets/minecraft/textures/item'
            overlay=folder/'potion_overlay.png'
            layer='minecraft:item/potion_overlay'
            if overlay.is_file():
                data=overlay.read_bytes()
                ref='item/custom/liquid_'+digest(data)[:16]
                target='textures/'+ref+'.png'
                meta=overlay.with_suffix('.png.mcmeta')
                if meta.is_file():put(target+'.mcmeta',meta.read_bytes())
                put(target,data,atlas=True)
                layer=ns+ref
            art['textures']={'layer0':layer,'layer1':textures['layer0']}
            put(model,art)
        put('items/'+code+'.json',{'model':{'type':'minecraft:model','model':ns+'item/'+code,
            'tints':[{'type':'minecraft:potion','default':-13083194}]}})
potion_layers()

sounds=json.loads((assets/'sounds.json').read_text(encoding='utf8'))
for group,label,code,extra,origin,tag in rows:
    if group in ('sound_hits','sound_totems') and origin=='MawGram':sounds[code]={'sounds':[ns+code]}
put('sounds.json',sounds)
put('catalog.tsv',('\n'.join('\t'.join(r) for r in rows)+'\n').encode())
(out/'builtin-packs.tsv').write_text('\n'.join(optional)+'\n',encoding='utf8')
jobs=root/'build/pack-media.tsv'
jobs.write_text('\n'.join('\t'.join(map(str,t)) for t in operations),encoding='utf8')
subprocess.run(['java','-cp',str(root/'build/importer'),'PackMedia',str(jobs)],check=True)
print('Rows:',len(rows),collections.Counter(r[0] for r in rows),stats)
print('Optional:',len(optional),'unresolved:',failures)
