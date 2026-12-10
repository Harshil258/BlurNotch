import cv2,glob,os,sys,numpy as np
for v in sorted(glob.glob(sys.argv[1]+'/*.mp4')):
    n=os.path.basename(v)[-10:-4];c=cv2.VideoCapture(v);fps=c.get(5);W=int(c.get(3));H=int(c.get(4));k=393/W
    out=open(f"appleref/M_{n}.txt","w");i=0;prev=None
    while True:
        ok,f=c.read()
        if not ok:break
        top=f[:int(H*.45)];g=top.max(axis=2)<40
        num,lab,st,_=cv2.connectedComponentsWithStats(g.astype(np.uint8),8)
        best=None
        for j in range(1,num):
            x,y,w,h,a=st[j]
            if y<H*.05 and x<W/2<x+w and a>200 and (best is None or a>st[best][4]):best=j
        if best:
            x,y,w,h,a=st[best];s=f"{i:4d} {i*1000/fps:7.0f}ms x={x*k:5.1f} y={y*k:5.1f} w={w*k:6.1f} h={h*k:6.1f}pt"
        else:s=f"{i:4d} {i*1000/fps:7.0f}ms none"
        key=s.split(' x=')[-1] if best else 'none'
        out.write(s+"\n");i+=1
    print(n,fps,W,H)
