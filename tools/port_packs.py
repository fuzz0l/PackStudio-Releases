import zipfile,json,pathlib,hashlib
root=pathlib.Path("build/ports115")
root.mkdir(parents=True,exist_ok=True)
with zipfile.ZipFile("build/distribution/textures.zip") as src:
 for v,fmt in [('26.2',[88,0]),('26.3',[97,1]),('1.21.11',[75,0])]:
    path=root/f'textures-{v}.zip'
    with zipfile.ZipFile(path,'w',zipfile.ZIP_DEFLATED,compresslevel=2) as dst:
        for name in src.namelist():
            data=src.read(name)
            if name.endswith('pack.mcmeta'):
                obj=json.loads(data)
                pack=obj['pack']
                for key in ['pack_format','supported_formats']:pack.pop(key,None)
                pack.update(min_format=fmt,max_format=fmt)
                data=json.dumps(obj,ensure_ascii=False).encode()
            dst.writestr(name,data)
    with zipfile.ZipFile(path) as check:
        assert check.namelist()==src.namelist() and check.testzip() is None
        print(v,len(check.namelist()),hashlib.sha256(path.read_bytes()).hexdigest(),flush=True)
