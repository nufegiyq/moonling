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
a=Bot('TestBot'); say('moonling natural on'); now=[18000]
say('time set 146000')
def go(day,t,label,secs=6):
    k=len(a.log()); n=size(); say(f'time set {day*24000+t}'); time.sleep(secs)
    bars=[]; [bars.append(x[5:]) for x in a.log()[k:].split('\n') if x.startswith('bar') and x[5:] not in bars]
    ev=[re.sub(r'.*Moonling\] ','',l) for l in since(n).split('\n') if 'Moonling]' in l and 'Told' not in l]; print(f'{label}:\n   words {bars}\n   log   {ev}'); return n
go(6,2000,'two days before'); go(7,2000,'day before'); go(8,12100,'full moon 1, sunset (chance set to 0)'); go(8,18100,'full moon 1, midnight')
go(16,12100,'full moon 2, sunset (must come)',5.5); go(16,18050,'full moon 2, later')
c=Bot('LateBot'); time.sleep(5.5); print('late joiner:',sorted(set(l for l in c.log().split('\n') if l.startswith('bar')))); c.quit()
near(a,3); n=size(); a.do('sprint on'); time.sleep(1.2); a.do('sprint off'); print('startled:',[l[-75:] for l in since(n).split('\n') if 'Moonling]' in l])
go(16,20800,'later that night'); near(a); n=size(); a.do('hit interaction'); time.sleep(.6); print('startled again:',[l[-75:] for l in since(n).split('\n') if 'Moonling]' in l]); go(16,21400,'after the second fright')
go(24,12100,'full moon 3, sunset (came last time, chance 0)'); go(32,12100,'full moon 4, sunset (must come)',5.5)
go(32,18050,'full moon 4, she arrives'); k=len(a.log()); time.sleep(58); print('nobody goes to her:',sorted(set(l for l in a.log()[k:].split('\n') if l.startswith('bar'))),'still here:','passed' in ask('execute if entity '+FOX))
go(32,22450,'before sunrise',2); go(32,23050,'sunrise',2); say('moonling natural off'); a.quit()
print([l[:200] for l in since(0).split('\n') if re.search('ERROR|Exception|WARN.*Moonling',l)])
