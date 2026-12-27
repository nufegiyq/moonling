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
a=Bot('TestBot'); w=Bot('WatchBot'); say('gamerule keep_inventory false'); say('time set 18000'); say('clear TestBot')
say('execute positioned over motion_blocking_no_leaves run tp TestBot 3.5 ~ 3.5'); time.sleep(.6); X,Y,Z=pos('TestBot'); say(f'tp WatchBot {X} {Y+4} {Z+4}'); say('moonling moonstone TestBot'); time.sleep(.8)
def levels(L): return Counter(re.findall(r'-?\d+',l)[-1] for l in L if l.startswith('block') and not re.search(r'\D0\D*$',l))
k=len(w.log()); say(f'gamemode creative TestBot')
for i in range(30): say(f'tp TestBot {X+i*.25:.2f} {Y+6} {Z}'); time.sleep(.1)
time.sleep(.4); L=w.log()[k:].split('\n'); sp=[l.split() for l in L if l.startswith('spark')]
print('walked 7.5 blocks: sparks',Counter(s[-1] for s in sp),'| height above feet %.1f to %.1f'%(min(float(s[2]) for s in sp)-Y-6,max(float(s[2]) for s in sp)-Y-6)); on=[l for l in L if l.startswith('block')]; print('light moved through',len(set(tuple(re.findall(r'-?\d+',l)[1:4]) for l in on)),'blocks')
st={}
for l in w.log().split('\n'):
    if l.startswith('block'): n=re.findall(r'-?\d+',l); st[tuple(n[-4:-1])]=n[-1]
print('blocks still lit after walking:',[(p,v) for p,v in st.items() if v!='0'])
say('gamemode survival TestBot'); say(f'tp TestBot {X} {Y} {Z}'); time.sleep(.8)
def look(t):
    k=len(w.log()); time.sleep(2.2); L=w.log()[k:].split('\n'); print('%-34s'%t,'light states',dict(levels(L)),'sparks',dict(Counter(l.split()[-1] for l in L if l.startswith('spark'))))
look('full moon, no Lumi'); n=story(a,'visit'); say(f'tp TestBot {X} {Y} {Z}'); print('   she is %.0f blocks away'%a.follow(999)); look('full moon, Lumi near'); say('time set 114000'); time.sleep(.3); look('half-cycle moon, Lumi near'); say('time set 18000'); time.sleep(.3)
near(a,1); time.sleep(.3); say('moonling remove'); time.sleep(.5); look('beside her when she leaves'); say('time set 18000'); say('clear TestBot'); time.sleep(.5); print(ask('mspt',.5)[-70:].strip())
print([l[:200] for l in since(0).split('\n') if re.search('ERROR|Exception|WARN.*Moonling',l)]); a.quit(); w.quit()
