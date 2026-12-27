# Helpers for steering the pretend player and reading the server's answers.
import os,re,subprocess,time,sys
T=os.path.expanduser('~/moonling-test'); CON=T+'/console.in'; OUT=T+'/console.out'
JB=os.path.expanduser('~/Library/Application Support/minecraft/runtime/java-runtime-epsilon/mac-os-arm64/java-runtime-epsilon/jre.bundle/Contents/Home/bin/java')
VAN={'tp','time','give','clear','kill','gamemode','list','item','execute','summon','gamerule','data'}
def say(c):
    if c.split()[0] in VAN: c='minecraft:'+c      # EssentialsX has its own versions of some of these
    c=re.sub(r'\brun (tp|time|give|clear|kill|gamemode|item|summon|data)\b',r'run minecraft:\1',c)
    with open(CON,'a') as f: f.write(c+'\n')
def size(): return os.path.getsize(OUT)
def since(n):
    with open(OUT,errors='replace') as f: f.seek(n); return f.read()
def ask(c,wait=.25):
    n=size(); say(c); time.sleep(wait); return since(n)
def wait(pat,n,secs):
    end=time.time()+secs
    while time.time()<end:
        m=re.search(pat,since(n))
        if m: return m
        time.sleep(.1)
def pos(sel):
    m=re.search(r'entity data: \[(-?[\d.E-]+)d, (-?[\d.E-]+)d, (-?[\d.E-]+)d\]',ask(f'data get entity {sel} Pos',.15)); return tuple(map(float,m.groups())) if m else None
FOX='@e[type=fox,limit=1]'
class Bot:
    def __init__(s,name,pack=True):
        s.f=f'{T}/build/bot/{name}.in'; open(s.f,'w').close(); s.name=name; n=size(); say(f'whitelist add {name}'); time.sleep(.5)
        s.p=subprocess.Popen([JB,'-cp',f'{T}/build/bot/out:'+open(T+'/build/bot/cp.txt').read().strip(),'Bot',name,'pack' if pack else 'nopack',s.f],stdout=open(s.f+'.log','w'),stderr=subprocess.STDOUT)
        assert wait(f'{name} joined',n,20),open(s.f+'.log').read()[-1500:]
        say(f'gamemode survival {name}'); time.sleep(1)
    def do(s,c):
        with open(s.f,'a') as f: f.write(c+'\n')
        time.sleep(.25)
    def log(s): return open(s.f+'.log').read()
    def follow(s,gap=5):
        """Steps after her at walking speed, like a polite player."""
        a,b=pos(s.name),pos(FOX)
        if not a or not b: return None
        d=((a[0]-b[0])**2+(a[2]-b[2])**2)**.5
        if d>gap:
            k=min(1.6,d-gap+1)/d; say(f'execute positioned {a[0]+(b[0]-a[0])*k:.2f} 0 {a[2]+(b[2]-a[2])*k:.2f} positioned over motion_blocking_no_leaves run tp {s.name} ~ ~ ~')
        return d
    def quit(s): s.do('quit'); time.sleep(.5); s.p.kill() if s.p.poll() is None else None; say(f'whitelist remove {s.name}')
