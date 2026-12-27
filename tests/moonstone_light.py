from drive import *
def story(b,trip='short'):
    for _ in range(4):
        n=size(); say(f'moonling {trip} {b.name}'); m=wait(r'She is visiting|No open ground',n,3)
        if m and 'visiting' in m.group(0): time.sleep(.6); return n
        say(f'execute at {b.name} run spreadplayers ~ ~ 0 60 false {b.name}'); time.sleep(1)
    raise SystemExit('no ground')
def hunt(b,n,secs=35):
    t=time.time()
    while time.time()-t<secs:
        b.follow(); m=re.search(r'Treasure at (-?\d+) (-?\d+) (-?\d+)',since(n))
        if m: time.sleep(.5); return m.groups()
        if 'vanished' in since(n): break
        time.sleep(.1)
    print('  no treasure:',[l[-90:] for l in since(n).split('\n') if 'vanished' in l]); return None
def van(n,s=3): m=wait('She vanished: .*',n,s); return m.group(0) if m else 'still here'
def blk(p,k): return 'passed' in ask(f'execute if block {p[0]} {p[1]} {p[2]} {k}')
def near(b,g=2): say(f'execute at {FOX} run tp {b.name} ~{g} ~ ~'); time.sleep(.5)
from collections import Counter
a=Bot('TestBot'); c=Bot('PageBot'); w=Bot('WatchBot')
say('gamerule keep_inventory true'); say('time set 18000')
for b in (a,c,w): say('clear '+b.name)
say('execute positioned over motion_blocking_no_leaves run tp TestBot 3.5 ~ 3.5'); time.sleep(.8); P0=pos('TestBot'); X,Y,Z=P0; say(f'tp PageBot {X} {Y} {Z}'); say(f'tp WatchBot {X+4} {Y+3} {Z}'); time.sleep(.8)
head=(int(X//1),int(Y//1)+1,int(Z//1)); 
def seen(secs=1.4,b=w):
    k=len(b.log()); time.sleep(secs); L=b.log()[k:].split('\n'); bl=[l.split(' ',2)[2] for l in L if l.startswith('block')]; return bl,Counter(l.split()[-1] for l in L if l.startswith('spark'))
def short(x):
    out=[]
    for e in x[0]:
        n=re.findall(r'-?\d+',e); t=(tuple(n[:3]),n[-1]); 
        if not out or out[-1]!=t: out.append(t)
    return out[-6:],dict(x[1])
print('head block',head); print('before        ',short(seen(.8)))
def act(label,*cmds,secs=1.4):
    k=len(w.log()); [say(x) for x in cmds]; time.sleep(secs); L=w.log()[k:].split('\n'); print('%-26s'%label,short(([l.split(' ',2)[2] for l in L if l.startswith('block')],Counter(l.split()[-1] for l in L if l.startswith('spark')))))
off=lambda n:f'item replace entity {n} weapon.mainhand with air'
act('fake renamed shard','item replace entity TestBot weapon.mainhand with amethyst_shard[custom_name="Lumi\'s Moonstone"]'); say(off('TestBot')); time.sleep(.3)
act('A holds it','moonling moonstone TestBot'); act('B too, same spot','moonling moonstone PageBot'); act('A puts it away',off('TestBot')); print('  world block is still air:','passed' in ask('execute if block %d %d %d air'%head)); act('B puts it away',off('PageBot'))
act('A, other hand','item replace entity TestBot weapon.offhand with air','moonling moonstone TestBot','item replace entity TestBot weapon.offhand from entity TestBot weapon.mainhand',off('TestBot')); act('off hand emptied','item replace entity TestBot weapon.offhand with air')
say('moonling moonstone TestBot'); time.sleep(.6); act('A dies','kill TestBot'); act('B goes to the Nether','moonling moonstone PageBot',secs=.8); act('  gone','execute in the_nether run tp PageBot 0 90 0'); say(f'execute in overworld run tp PageBot {X} {Y} {Z}'); time.sleep(1); act('B logs out',secs=.1); k=len(w.log()); c.do('quit'); time.sleep(1); L=[l.split(' ',2)[2] for l in w.log()[k:].split('\n') if l.startswith('block')]; print('  after logout',short((L,{}))[0])
print([l[:200] for l in since(0).split('\n') if re.search('ERROR|Exception|WARN.*Moonling',l)]); w.quit(); a.quit(); say('whitelist remove PageBot')
