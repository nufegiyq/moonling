# Builds the Java resource pack and the bone list from the same body as the Bedrock pack.
exec(open('makepack.py').read())
import shutil
shutil.rmtree('jpack',ignore_errors=True)
def jw(p,o):
    p='jpack/'+p; os.makedirs(os.path.dirname(p),exist_ok=True); json.dump(o,open(p,'w'),indent=1)
os.makedirs('jpack',exist_ok=True)
json.dump({"pack":{"description":"The Moonling's body and coat","min_format":97,"max_format":97}},open('jpack/pack.mcmeta','w'))
for row in px:                      # Java draws see-through pixels as see-through, so make the coat solid
    for i,p in enumerate(row):
        if p[3]: row[i]=p[:3]+(255,)
os.makedirs('jpack/assets/moonling/textures/item',exist_ok=True); png('jpack/assets/moonling/textures/item/coat.png'); png('jpack/pack.png')
moonstone.save(moonstone.stone(),'jpack/assets/moonling/textures/item/moonstone.png')
jw('assets/moonling/models/item/moonstone.json',{"parent":"minecraft:item/generated","textures":{"layer0":"moonling:item/moonstone"}})
# an ordinary shard still looks ordinary; only one marked 7261 is a Moonstone
jw('assets/minecraft/items/amethyst_shard.json',{"model":{"type":"minecraft:range_dispatch","property":"minecraft:custom_model_data","index":0,"entries":[{"threshold":7261,"model":{"type":"minecraft:model","model":"moonling:item/moonstone"}}],"fallback":{"type":"minecraft:model","model":"minecraft:item/amethyst_shard"}}})
rig=[]
for n,(p,pv,rot,cs) in B.items():
    rig.append(' '.join(map(str,[n,p or '-',*pv,*rot,1 if cs else 0])))
    if not cs: continue
    els=[]
    for (ox,oy,oz),(w,h,d),(u,v) in cs:
        x1=8-(ox-pv[0]+w); y1=8+oy-pv[1]; z1=8+oz-pv[2]
        f=lambda a,b,c,e:{"uv":[q/4 for q in (a,b,c,e)],"texture":"#coat"}
        r=lambda q:round(q,4)
        els.append({"from":[r(x1),r(y1),r(z1)],"to":[r(x1+w),r(y1+h),r(z1+d)],"faces":{
          "east":f(u,v+d,u+d,v+d+h),"north":f(u+d,v+d,u+d+w,v+d+h),"west":f(u+d+w,v+d,u+2*d+w,v+d+h),"south":f(u+2*d+w,v+d,u+2*d+2*w,v+d+h),
          "up":f(u+d+w,v+d,u+d,v),"down":f(u+d+2*w,v,u+d+w,v+d)}})
        for k in ("from","to"): assert all(-16<=q<=32 for q in els[-1][k]),n
    jw(f'assets/moonling/models/item/{n}.json',{"textures":{"coat":"moonling:item/coat","particle":"moonling:item/coat"},"elements":els})
    jw(f'assets/moonling/items/{n}.json',{"model":{"type":"minecraft:model","model":f"moonling:item/{n}"}})
open('rig.txt','w').write('\n'.join(rig)+'\n')
with zipfile.ZipFile('moonling-java.zip','w',zipfile.ZIP_DEFLATED) as z:
    for d,_,fs in os.walk('jpack'):
        for f in sorted(fs): z.write(os.path.join(d,f),os.path.relpath(os.path.join(d,f),'jpack'))
print('java pack ok',os.path.getsize('moonling-java.zip'),len(rig),'bones')
