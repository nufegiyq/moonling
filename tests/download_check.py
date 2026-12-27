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
C=T+'/plugins/Moonling/config.yml'
def url(u):
    s=re.sub(r'java-pack-url:.*','java-pack-url: "'+u+'"',open(C).read()); open(C,'w').write(s); n=size(); say('moonling pack'); m=wait(r'Java pack (checked|not used).*|No java-pack-url.*',n,8); return m.group(0) if m else since(n)[-200:]
def sees(name):
    b=Bot(name); time.sleep(.8); n=story(b); b.do('seen'); time.sleep(.3); r=[l for l in b.log().split('\n') if l.startswith('sees')][-1:]; say('moonling remove'); return b,r
print('bad file  ->',url('http://127.0.0.1:8766/bad.zip')); b,r=sees('TestBot'); print('   player',r); print('fixed while playing ->',url('http://127.0.0.1:8766/good.zip')); time.sleep(1); n=story(b); b.do('seen'); time.sleep(.3); print('   player',[l for l in b.log().split('\n') if l.startswith('sees')][-1:]); say('moonling remove')
print('missing   ->',url('http://127.0.0.1:8766/none.zip')); print('dead host ->',url('http://127.0.0.1:9/x.zip')); print('empty     ->',url('')); print('good      ->',url('http://127.0.0.1:8766/good.zip')); b.quit()
