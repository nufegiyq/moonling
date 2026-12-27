# Paints Lumi's Moonstone: a round, pale stone with a crescent moon glowing inside it. 16x16, like every Minecraft item.
import math,struct,zlib
def stone():
    g=[[(0,0,0,0)]*16 for _ in range(16)]
    mix=lambda a,b,t:tuple(round(a[i]+(b[i]-a[i])*t) for i in range(3))
    for y in range(16):
        for x in range(16):
            d=math.hypot(x-7,y-8.5)
            if d<=6.6:
                if any(math.hypot(x+i-7,y+j-8.5)>6.6 for i,j in ((1,0),(-1,0),(0,1),(0,-1))): c=(62,66,128) if x+y>14 else (92,108,176)                       # rim
                else:
                    t=max(0,min(1,((x-7)+(y-8.5)+7)/14)); t=round(t*4)/4
                    c=mix((150,196,250),(134,112,214),t)                                    # moon blue into violet
                    if math.hypot(x-6.6,y-8.6)<=4.2 and math.hypot(x-8.9,y-7.4)>3.6: c=(255,252,232) if math.hypot(x-6.6,y-8.6)<3.5 else (226,236,255)   # crescent
                g[y][x]=c+(255,)
    g[5][4]=(255,255,255,255); g[4][5]=(236,246,255,255)                                    # shine
    for x,y in ((13,2),(12,2),(14,2),(13,1),(13,3)): g[y][x]=(255,255,255,255) if (x,y)==(13,2) else (190,222,255,255)   # sparkle
    g[13][14]=(214,196,255,255)
    return g
def save(g,path,k=1):
    n=len(g)*k; raw=b''.join(b'\0'+b''.join(bytes(g[y//k][x//k]) for x in range(n)) for y in range(n))
    ch=lambda t,d: struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d))
    open(path,'wb').write(b'\x89PNG\r\n\x1a\n'+ch(b'IHDR',struct.pack('>IIBBBBB',n,n,8,6,0,0,0))+ch(b'IDAT',zlib.compress(raw,9))+ch(b'IEND',b''))
