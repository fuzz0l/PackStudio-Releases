"""Import resources from the supplied cergif-skins JAR. Never execute mod code."""
import json, sys, zipfile, re, io, subprocess
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'build/import-libs'))
from collections import Counter

def truetype(data):
    if not data.startswith(b'OTTO'):return data
    from fontTools.ttLib import TTFont,newTable
    from fontTools.pens.cu2quPen import Cu2QuPen
    from fontTools.pens.ttGlyphPen import TTGlyphPen
    font=TTFont(io.BytesIO(data))
    glyphs=font.getGlyphSet()
    table=newTable('glyf')
    table.glyphs={}
    table.glyphOrder=font.getGlyphOrder()
    for name in table.glyphOrder:
        pen=TTGlyphPen(None)
        glyphs[name].draw(Cu2QuPen(pen,1.0,reverse_direction=True))
        table.glyphs[name]=pen.glyph()
    del font['CFF ']
    if 'VORG' in font: del font['VORG']
    font['glyf']=table
    font['loca']=newTable('loca')
    font['post'].formatType=3.0
    font['maxp'].tableVersion=0x10000
    for field in ('maxTwilightPoints','maxStorage','maxFunctionDefs','maxInstructionDefs','maxStackElements','maxSizeOfInstructions'):
        setattr(font['maxp'],field,0)
    font['maxp'].maxZones=1
    font.sfntVersion='\x00\x01\x00\x00'
    out=io.BytesIO()
    font.save(out)
    return out.getvalue()

target=Path(__file__).resolve().parents[1]/'src/localEditor/resources'
assets=target/'assets/packstudio_cergif'
source=zipfile.ZipFile(sys.argv[1])
root=next(n[:-12] for n in source.namelist() if n.endswith('assets/cskins/catalog.json'))
files={p[len(root):] for p in source.namelist() if p.startswith(root)}
def get(path):
    return source.read(root+path)
def write(path,data):
    if not re.fullmatch('[a-z0-9_./-]+',path) or '..' in path or path.startswith('/'):
        raise ValueError(path)
    out=assets/path
    out.parent.mkdir(parents=True,exist_ok=True)
    if isinstance(data,bytes):
        out.write_bytes(data)
    else:
        out.write_text(json.dumps(data,ensure_ascii=False),encoding='utf8')
catalog=json.loads(get('catalog.json'))
minecraft=zipfile.ZipFile(Path(sys.argv[2]) if len(sys.argv)>2 else Path.home()/'.gradle/caches/fabric-loom/1.21.4/minecraft-client.jar')
bitmaps=json.loads(minecraft.read('assets/minecraft/font/include/default.json'))['providers']
(target/'LICENSE_cergif-skins').write_bytes(source.read(next(n for n in source.namelist() if n.endswith('LICENSE_cergif-skins'))))
# Never load Java, mixins, global replacements or configuration from the source archive.
for path in sorted(files):
    if path=='textures/item/pearl/ass.png.mcmeta':continue # The source supplies just one frame.
    if path.startswith(('textures/','particles/','hud/','sounds/')) and path.endswith(('.png','.png.mcmeta','.ogg')):
        write(path.replace(' ','_'),get(path))
items={'sword':'sword','mace':'mace','trident':'trezubec','totem':'talisman',
       'gapple':'eda0','carrot':'eda1','chorus':'eda2','egapple':'eda4','scrap':'prochee9',
       'pearl':'prochee13','exp':'prochee5','big_pearl':'prochee13','big_gapple':'eda0',
       'big_egapple':'eda4','big_chorus':'eda2','big_exp':'prochee5'}
other={'glint':'glint','inventory':'inventory','hud':'sitost','armor':'armor','particle':'particle',
       'sky':'sky','grass':'bloki3','fire':'fire','font':'fonts','crit':'sound_hits','sound':'sound_totems','glow':'svechenie'}
rows=[]
sounds={}
for category,key in {**items,**other}.items():
    for entry in catalog[category]:
        uid=entry['id']
        name=entry['name'].replace('\t',' ').replace('\n',' ')
        code=category+'/'+uid
        extra=''
        if category in items:
            path=entry['model'].removeprefix('cskins:')
            model=json.loads(get('models/item/'+path+'.json').decode().replace('cskins:', 'packstudio_cergif:'))
            if model.get('parent')=='minecraft:item/handheld_mace':
                model['parent']='minecraft:item/handheld'
            if 'elements' not in model:
                extra=model['textures']['layer0'].replace('packstudio_cergif:','')
                if extra.startswith('item/') and 'textures/'+extra+'.png' not in files: extra=''
            write('models/item/'+code+'.json',model)
            write('items/'+code+'.json',{'model':{'type':'minecraft:model','model':'packstudio_cergif:item/'+code}})
        elif category=='armor':
            extra=entry['mat']
            name+=' · '+{'diamond':'Алмаз','netherite':'Незерит'}.get(extra,extra)
        elif category=='glow':
            extra=entry['tag']
            if not extra.startswith('solid:') and uid!='rainbow':continue
        elif category=='hud':
            extra=','.join(sorted(p.split('/'+uid+'/',1)[1][:-4].replace(' ','_') for p in files if p.startswith('textures/gui/hud/'+uid+'/') and p.endswith('.png')))
            if not extra:assert 'hud/'+uid+'/appleskin/textures/icons.png' in files
        elif category=='particle':
            extra=','.join(sorted(p.rsplit('/',1)[1][:-4] for p in files if p.startswith('particles/'+uid+'/') and p.endswith('.png')))
            assert extra,code
        elif category=='font':
            extra=next((p for p in sorted(files) if p.startswith('fonts/'+uid+'/') and p.endswith('.ttf')),'')
            providers=[]
            if extra:
                definition=json.loads(get('fonts/'+uid+'/font/default.json'))
                for provider in definition['providers']:
                    if provider['type']!='ttf':continue
                    filename=provider['file'].split(':')[-1]
                    write('font/'+filename,truetype(get('fonts/'+uid+'/font/'+filename)))
                    provider['file']='packstudio_cergif:'+filename
                    provider['oversample']=min(provider['oversample'],4)
                    providers.append(provider)
            else:
                for original in bitmaps:
                    path='fonts/'+uid+'/textures/'+original['file'].split(':')[-1]
                    if path not in files:continue
                    dest='font/'+uid+'/'+path.split('/')[-1]
                    write('textures/'+dest,get(path))
                    providers.append(dict(original,file='packstudio_cergif:'+dest))
            assert providers,code
            providers.append({'type':'reference','id':'minecraft:default'})
            write('font/'+uid+'.json',{'providers':providers})
        elif category in ('crit','sound'):
            name=('Крит · ' if category=='crit' else 'Тотем · ')+name
            clips=[p[7:-4] for p in sorted(files) if p.endswith('.ogg') and (p.startswith('sounds/crit/'+uid+'/') if category=='crit' else p=='sounds/sound/totem/'+uid+'.ogg')]
            assert clips,code
            sounds[code]={'sounds':['packstudio_cergif:'+p for p in clips]}
        rows.append('\t'.join([key,name,code,extra,'Cergif',entry.get('tag','') if category=='totem' else '']))
write('sounds.json',sounds)
write('catalog.tsv',('\n'.join(rows)+'\n').encode())
subprocess.run(['java',str(Path(__file__).with_name('NormalizeSprites.java')),str(assets)],check=True)
print(len(rows),Counter(row.split('\t')[0] for row in rows))

