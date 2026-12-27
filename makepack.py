import json,os,random,struct,zlib,zipfile
random.seed(7)
# name: (parent, pivot, rotation, [(origin,size,uv)])
B={
"root":(None,[0,0,0],[0,0,0],[]),
"body":("root",[0,8,0],[0,0,0],[([-3.5,6,-6],[7,6,12],[0,16]),([-3,6.5,-7],[6,5,1],[0,46])]),
"head":("body",[0,12,-5.5],[0,0,0],[([-5,10.5,-12],[10,8,8],[0,0]),([-2,10.5,-15],[4,3,3],[36,0])]),
"ear_l":("head",[3.4,18.5,-8],[0,0,-7],[([1.9,18.3,-8.5],[3,3,1],[50,0]),([2.4,21.3,-8.5],[2,1,1],[50,4])]),
"ear_r":("head",[-3.4,18.5,-8],[0,0,7],[([-4.9,18.3,-8.5],[3,3,1],[50,0]),([-4.4,21.3,-8.5],[2,1,1],[50,4])]),
"leg_fl":("root",[2.2,6.5,-4.4],[0,0,0],[([1.2,0,-5.4],[2,6,2],[36,6])]),
"leg_fr":("root",[-2.2,6.5,-4.4],[0,0,0],[([-3.2,0,-5.4],[2,6,2],[36,6])]),
"leg_bl":("root",[2.2,6.5,4.4],[0,0,0],[([1.2,0,3.4],[2,6,2],[36,6])]),
"leg_br":("root",[-2.2,6.5,4.4],[0,0,0],[([-3.2,0,3.4],[2,6,2],[36,6])]),
"tail1":("body",[0,10.5,5.5],[32,0,0],[([-2,8.5,5],[4,4,4],[24,34])]),
"tail2":("tail1",[0,10.5,8.5],[16,0,0],[([-3,7.5,8.3],[6,6,6],[0,34])]),
"tail3":("tail2",[0,10.5,14],[10,0,0],[([-2,8.5,14.2],[4,4,3],[40,34])]),
}
bones=[]
for n,(p,pv,rot,cs) in B.items():
    b={"name":n,"pivot":pv}
    if p: b["parent"]=p
    if any(rot): b["rotation"]=rot
    if cs: b["cubes"]=[{"origin":o,"size":s,"uv":u} for o,s,u in cs]
    bones.append(b)
W=128; px=[[(0,0,0,0)]*W for _ in range(W)]
G=150 # alpha below 255 makes the coat glow a little in the dark
def rect(x,y,w,h,c,a=G,v=.03):
    for j in range(int(y),int(y+h)):
        for i in range(int(x),int(x+w)):
            k=1+random.uniform(-v,v/2); px[j][i]=tuple(max(0,min(255,int(q*k))) for q in c)+(a,)
A=(198,214,242);A2=(172,193,232);WH=(246,249,255);PK=(245,178,206);INK=(20,26,51);PAW=(111,136,204)
def fur(x,y,w,h):
    rect(x,y,w,h,A)
    for j in range(int(y),int(y+h),2):
        for i in range(int(x),int(x+w),2):
            if random.random()<.22: rect(i,j,2,2,A2)
def box(u,v,w,h,d): fur((u+d)*2,v*2,w*4,d*2); fur(u*2,(v+d)*2,(2*d+2*w)*2,h*2)
for _,_,_,cs in B.values():
    for o,(w,h,d),(u,v) in cs: box(u,v,w,h,d)
# head: white jaw, eyes, cheeks (front face starts at px 16,16 and is 20x16)
rect(0,28,72,4,WH); rect(36,0,20,16,WH); rect(16,26,4,2,WH); rect(32,26,4,2,WH); rect(16,27,20,1,WH)
for x in (19,30): rect(x,20,3,5,INK,255,0); 
for x in (20,31): rect(x,21,1,2,(255,255,255),60,0)
for x in (17,32): rect(x,26,3,2,PK)
# snout
rect(72,0,28,12,WH); rect(80,6,4,2,(45,52,92),255,0)
# belly and chest
rect(38,32,14,24,WH); rect(0,64,76,4,WH); rect(0,92,28,12,WH)
# tail tip, a couple of white flecks where it meets the tail
rect(80,68,28,14,WH)
for i in range(0,48,4): rect(i,80+random.choice((0,2,4)),2,2,WH) if False else None
# paws, inner ears
rect(72,24,16,4,PAW); rect(80,12,4,4,PAW) ; rect(76,12,4,4,A)
rect(103,3,4,4,PK); rect(100,2,2,6,A2)
def png(path):
    raw=b''.join(b'\0'+b''.join(bytes(p) for p in r) for r in px)
    ch=lambda t,d: struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d))
    open(path,'wb').write(b'\x89PNG\r\n\x1a\n'+ch(b'IHDR',struct.pack('>IIBBBBB',W,W,8,6,0,0,0))+ch(b'IDAT',zlib.compress(raw,9))+ch(b'IEND',b''))
def w(p,o):
    p='pack/'+p; os.makedirs(os.path.dirname(p),exist_ok=True); json.dump(o,open(p,'w'),indent=1)
w('manifest.json',{"format_version":2,"header":{"name":"Moonling","description":"The Moonling's body and coat","uuid":"6f0f6a52-3c1b-4a47-9d0e-5b1f0c7a2e11","version":[1,2,0],"min_engine_version":[1,21,0]},"modules":[{"type":"resources","uuid":"b8a4b1a0-96c5-4b0c-8a55-0d8c5f3e7c22","version":[1,2,0]}]})
w('entity/moonling.entity.json',{"format_version":"1.10.0","minecraft:client_entity":{"description":{"identifier":"moonling:moonling","materials":{"default":"entity_emissive_alpha"},"textures":{"default":"textures/entity/moonling"},"geometry":{"default":"geometry.moonling"},
 "scripts":{"scale":"0.55","animate":["idle","look",{"walk":"query.modified_move_speed > 0.01"},{"paw":"query.modified_move_speed <= 0.01 && !query.is_sitting"},{"sit":"query.is_sitting"}]},
 "animations":{"idle":"animation.moonling.idle","look":"animation.moonling.look","walk":"animation.moonling.walk","paw":"animation.moonling.paw","sit":"animation.moonling.sit"},"render_controllers":["controller.render.moonling"]}}})
w('models/entity/moonling.geo.json',{"format_version":"1.12.0","minecraft:geometry":[{"description":{"identifier":"geometry.moonling","texture_width":64,"texture_height":64,"visible_bounds_width":4,"visible_bounds_height":3,"visible_bounds_offset":[0,1,0]},"bones":bones}]})
w('render_controllers/moonling.json',{"format_version":"1.8.0","render_controllers":{"controller.render.moonling":{"geometry":"Geometry.default","materials":[{"*":"Material.default"}],"textures":["Texture.default"]}}})
c="math.cos(query.modified_distance_moved * 65.0%s) * 42.0 * math.min(query.modified_move_speed * 2.0, 1.0)"
t="query.life_time"
w('animations/moonling.json',{"format_version":"1.8.0","animations":{
"animation.moonling.idle":{"loop":True,"bones":{"body":{"position":[0,f"math.sin({t}*110)*0.12",0]},
  "tail1":{"rotation":[f"math.sin({t}*70)*4",f"math.sin({t}*95)*14",0]},"tail2":{"rotation":[f"math.sin({t}*70-40)*5",f"math.sin({t}*95-45)*12",0]},"tail3":{"rotation":[0,f"math.sin({t}*95-90)*10",0]},
  "ear_l":{"rotation":[0,0,f"math.sin({t}*47) > 0.96 ? math.sin({t}*1400)*9 : 0"]},"ear_r":{"rotation":[0,0,f"math.sin({t}*61+50) > 0.96 ? math.sin({t}*1400)*9 : 0"]}}},
"animation.moonling.look":{"loop":True,"bones":{"head":{"rotation":["query.target_x_rotation","query.target_y_rotation",f"math.sin({t}*38) > 0.6 ? math.min((math.sin({t}*38)-0.6)*50, 13) : 0"]}}},
"animation.moonling.walk":{"loop":True,"bones":{"root":{"position":[0,"math.abs(math.sin(query.modified_distance_moved * 65.0)) * 0.7",0]},"leg_fl":{"rotation":[c%"",0,0]},"leg_br":{"rotation":[c%"",0,0]},"leg_fr":{"rotation":[c%" + 180",0,0]},"leg_bl":{"rotation":[c%" + 180",0,0]}}},
"animation.moonling.sit":{"loop":True,"bones":{"body":{"rotation":[-28,0,0],"position":[0,-2.6,0]},"head":{"rotation":[26,0,0]},"tail1":{"rotation":[10,0,0]},"leg_bl":{"rotation":[-78,0,0],"position":[0,-4.2,0]},"leg_br":{"rotation":[-78,0,0],"position":[0,-4.2,0]}}},
"animation.moonling.paw":{"loop":True,"bones":{"leg_fr":{"rotation":[f"math.sin({t}*38) > 0.6 ? -math.min((math.sin({t}*38)-0.6)*170, 45) : 0",0,0]}}}}})
os.makedirs('pack/textures/entity',exist_ok=True); png('pack/textures/entity/moonling.png'); png('pack/pack_icon.png')
import moonstone
os.makedirs('pack/textures/items',exist_ok=True); moonstone.save(moonstone.stone(),'pack/textures/items/moonstone.png')
w('textures/item_texture.json',{"resource_pack_name":"moonling","texture_name":"atlas.items","texture_data":{"moonling:moonstone":{"textures":"textures/items/moonstone"}}})
json.dump(["textures/entity/moonling","textures/items/moonstone"],open('pack/textures/textures_list.json','w'))
json.dump({"format_version":2,"items":{"minecraft:amethyst_shard":[{"type":"legacy","custom_model_data":7261,"bedrock_identifier":"moonling:moonstone","display_name":"Lumi's Moonstone","bedrock_options":{"icon":"moonling:moonstone","allow_offhand":True}}]}},open('moonstone_mapping.json','w'),indent=1)
with zipfile.ZipFile('moonling.mcpack','w',zipfile.ZIP_DEFLATED) as z:
    for d,_,fs in os.walk('pack'):
        for f in fs: z.write(os.path.join(d,f),os.path.relpath(os.path.join(d,f),'pack'))
# flat list for the preview renderer
json.dump([{"n":n,"p":p or "","pv":pv,"r":r,"c":[[*o,*s,*u] for o,s,u in cs]} for n,(p,pv,r,cs) in B.items()],open('preview.json','w'))
print("pack ok",os.path.getsize('moonling.mcpack'))
