# usage: python meas.py video.mp4 out_prefix fold|unfold  -> size log + strip of size-change frames
import cv2,numpy as np,sys
vid,pre,mode=sys.argv[1:4]
v=cv2.VideoCapture(vid); W=int(v.get(3))
px=2.4375; sw=(1080 if mode=='fold' else 2076)/px; sc=min(max(min(sw,883 if mode!='fold' else sw),320),430)/393
cx=W//2; log=[]; fr=[]; prev=None
while True:
    ok,f=v.read()
    if not ok: break
    t=v.get(cv2.CAP_PROP_POS_MSEC); top=f[0:900]
    m=(top.max(axis=2)<25).astype(np.uint8); _,l,st,_=cv2.connectedComponentsWithStats(m,8)
    labs=[l[y,cx] for y in (40,60,80) if l[y,cx]]
    if not labs: continue
    x,y,w,h,_=st[labs[0]]
    # also count other dark blobs on the island row (companion bubble)
    others=[(s[0],s[2],s[3]) for j,s in enumerate(st[1:],1) if j!=labs[0] and s[1]<60 and 40<s[3]<140 and s[2]<s[3]*1.4 and s[2]>40]
    Wd,Hd=round(w/px/sc,1),round(h/px/sc,1)
    key=(Wd,Hd,len(others))
    if key!=prev:
        bub=' bubble=%s gap=%.1f'%(round(others[0][2]/px/sc,1),(others[0][0]-(x+w))/px/sc) if others else ''
        log.append(f"{t:7.0f}ms w={Wd:6.1f} h={Hd:6.1f}{bub}"); fr.append((t,f[0:min(900,int(h)+120),max(0,cx-700):cx+700].copy())); prev=key
open(pre+'_log.txt','w').write('\n'.join(log))
tiles=[]
for t,f in fr[:40]:
    im=cv2.resize(f,(420,int(f.shape[0]*420/f.shape[1]))); im=cv2.copyMakeBorder(im,0,max(0,270-im.shape[0]),0,0,cv2.BORDER_CONSTANT,value=(255,255,255))[:270]
    cv2.putText(im,f'{t:.0f}',(4,265),0,0.5,(0,0,255),1); tiles.append(im)
while len(tiles)%5: tiles.append(np.full_like(tiles[0],255))
if tiles: cv2.imwrite(pre+'_strip.png',np.vstack([np.hstack(tiles[i:i+5]) for i in range(0,len(tiles),5)]))
print('\n'.join(log))
