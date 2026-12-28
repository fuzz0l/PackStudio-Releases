"""Translate Reskin display selectors to vanilla Fabric 1.21.4. No mod classes are used."""
from pathlib import Path
import json,sys,zipfile
assets=Path(__file__).resolve().parents[1]/'src/localEditor/resources/assets/packstudio_cergif'
count=0
with zipfile.ZipFile(sys.argv[1]) as z:
    for entry in z.namelist():
        if not entry.startswith('assets/reskinmod/items/trident/') or not entry.endswith('.json'):continue
        model=json.loads(z.read(entry))['model']
        case=model['cases'][0]
        case['when']=[k for k in case['when'] if k in ('gui','ground','fixed')]
        item=case['model']['model'].removeprefix('reskinmod:')
        assert (assets/f'models/{item}.json').is_file(),item
        case['model']['model']='packstudio_cergif:'+item
        hand=model['fallback']
        # The 1.21.4 builtin renderer performs the hand transformation itself.
        hand.pop('transformation',None)
        for field in ('on_false','on_true'):
            layer=hand[field]['model']
            texture=layer.pop('texture').removeprefix('reskinmod:')
            assert texture=='textures/entity/trident/'+Path(entry).stem+'.png' and (assets/texture).is_file()
            layer['type']='minecraft:trident'
        (assets/'items/trident'/Path(entry).name).write_text(json.dumps({'model':model}),encoding='utf8')
        count+=1
print(count,'trident selectors linked to matching Cergif textures')
