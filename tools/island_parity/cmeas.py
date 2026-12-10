import cv2,numpy as np,sys
def island(img,ppt):
    g=img.max(axis=2); h,w=g.shape; cx=w//2
    m=(g<14).astype(np.uint8); m[int(160*ppt):]=0
    n,l,st,_=cv2.connectedComponentsWithStats(m,8)
    cands=[i for i in range(1,n) if st[i][0]<cx<st[i][0]+st[i][2] and st[i][3]>20*ppt and st[i][1]<40*ppt]
    i=max(cands,key=lambda i:st[i][4]); x,y,ww,hh,_=st[i]; return y,y+hh-1,x,x+ww-1
def parts(img,ppt,name):
    top,bot,L,R=island(img,ppt); reg=img[top:bot+1,L:R+1].astype(int); B,G,Rr=reg[...,0],reg[...,1],reg[...,2]
    out=[f'{name}: island {round((R-L+1)/ppt,1)} x {round((bot-top+1)/ppt,1)} (top {round(top/ppt,1)})']
    masks={'white':(B>150)&(G>150)&(Rr>150),'green':(G>150)&(Rr<160)&(B<170)&(G-Rr>40),'darkgreen':(G>60)&(G<150)&(G-Rr>25)&(G-B>15)}
    hh=bot-top+1; edge=np.zeros_like(B,bool); edge[:, :hh//3]=True; edge[:, -(hh//3):]=True
    for k,m in masks.items():
        m=m&~edge
        n,l,st,_=cv2.connectedComponentsWithStats(m.astype(np.uint8),8); s=[x for x in st[1:] if x[4]>2]
        if not s: continue
        # cluster by x gaps > 6pt
        s=sorted(s,key=lambda q:q[0]); groups=[[s[0]]]
        for q in s[1:]:
            px=max(a[0]+a[2] for a in groups[-1])
            if q[0]-px>6*ppt: groups.append([q])
            else: groups[-1].append(q)
        for gp in groups:
            x0=min(a[0] for a in gp);y0=min(a[1] for a in gp);x1=max(a[0]+a[2] for a in gp);y1=max(a[1]+a[3] for a in gp)
            out.append(f'   {k}: x {round(x0/ppt,1)} y {round(y0/ppt,1)} w {round((x1-x0)/ppt,1)} h {round((y1-y0)/ppt,1)} right-pad {round((R-L-x1)/ppt,1)}')
    print('\n'.join(out)); return img[max(0,top-int(6*ppt)):bot+int(6*ppt),max(0,L-int(6*ppt)):R+int(6*ppt)]
def sheet(a,ap,b,bp,out,K=3.0):
    a=cv2.resize(a,None,fx=K/ap,fy=K/ap); b=cv2.resize(b,None,fx=K/bp,fy=K/bp)
    h=max(a.shape[0],b.shape[0]); w=max(a.shape[1],b.shape[1])
    pad=lambda x:cv2.copyMakeBorder(x,0,h-x.shape[0],0,w-x.shape[1],cv2.BORDER_CONSTANT,value=(255,255,255))
    a,b=pad(a),pad(b); cv2.imwrite(out,np.vstack([a,b,cv2.addWeighted(a,.5,b,.5,0)]))
if __name__=='__main__':
    ref,ours,out=sys.argv[1:4]
    rp=384/393; op=2.4375*430/393
    a=parts(cv2.imread(ref),rp,'REF '); b=parts(cv2.imread(ours)[:, :],op,'OURS'); sheet(a,rp,b,op,out)
