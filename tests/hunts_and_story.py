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
a=Bot('TestBot'); c=Bot('PageBot'); st=size()
for b in (a,c): say('clear '+b.name); say('moonling pages reset '+b.name)
say('moonling treasures PageBot'); o=ask('data get entity PageBot Inventory',.8); names=['A Coat Button','The Wrong Key','Half a Love Letter','Stopped Watch','Lantern for the Way Home',"Stargazer's Spyglass",'Pocketful of Comets','The Compass That Remembers','Moonlight Line','Softstep Boots','The Quiet Pick',"The Collector's Pouch"]
print('treasures made: %d of 12, missing %s'%(sum(x in o for x in names),[x for x in names if x not in o]),'| compass target:','lodestone_tracker' in o,'| pouch filled:','bundle_contents' in o,'| comet stars:','fade_colors' in o); say('clear PageBot')
for i in range(5):
    n=story(a); say('tp PageBot TestBot'); t=time.time(); q=None
    while time.time()-t<22 and not q:
        a.follow(); say('tp PageBot TestBot'); q=re.search(r'Treasure at (-?\d+) (-?\d+) (-?\d+)',since(n)); time.sleep(.1)
    if not q: print('no treasure',i); continue
    p=q.groups(); o=ask(f'data get block {p[0]} {p[1]} {p[2]} Items',.3); lost=[x for x in names if x in o]
    say(f'tp TestBot {p[0]} {int(p[1])+1} {int(p[2])+2}'); time.sleep(.5); a.do('open '+' '.join(p)); time.sleep(.4); a.do('close'); time.sleep(.2)
    print('chest',i+1,lost,re.findall(r'(\w+) received page (\[.*?\])',since(n))); say('moonling remove')
o=ask('data get entity PageBot Inventory',.5); print('books:',o.count('written_book'),'| titles:',sorted(set(re.findall(r'Torn Page \w+: [\w ]+',o)))); print('moonstones:',len(re.findall(r'amethyst_shard',o)),"Lumi's Moonstone" in o,'| lore:','She wanted you to have it.' in o)
print('bars:',sorted(set(l for l in a.log().split('\n') if l.startswith('bar')))); a.quit(); c.quit()
print([l[:200] for l in since(0).split('\n') if re.search('ERROR|Exception|WARN.*Moonling',l)])
