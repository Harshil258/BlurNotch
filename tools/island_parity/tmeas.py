import cv2,numpy as np,sys
L=sys.argv[1]; ppt=2.4375*430/393; rppt=384/393
v=cv2.VideoCapture(L+'/ours_timer.mp4'); fr=[]
while True:
    ok,f=v.read()
    if not ok: break
    c=f[:,498:1578]; g=c.max(axis=2); col=np.where(g[:420,540]<40)[0]
    if len(col): fr.append((v.get(0),(col.max()-col.min()+1)/ppt,c))
st=[x for x in fr if x[1]>80]
def brown(c):
    r=c[:400].astype(int); return int(((r[...,2]>45)&(r[...,2]<110)&(r[...,1]>20)&(r[...,1]<70)&(r[...,0]<30)).sum())
def wid(c):
    g=c.max(axis=2); col=np.where(g[:420,540]<40)[0]; mid=(col.min()+col.max())//2; r=np.where(g[mid]<40)[0]; return (r.max()-r.min())/ppt
st=[x for x in st if wid(x[2])>370]; c=max(st,key=lambda x:brown(x[2]))[2]; cv2.imwrite(L+'/ours_timer_expanded.png',c[0:400])
def measure(img,ppt,name):
    g=img.max(axis=2); col=np.where(g[:int(130*ppt),img.shape[1]//2]<40)[0]; top,bot=col.min(),col.max()
    row=np.where(g[(top+bot)//2]<40)[0]; L,R=row.min(),row.max(); reg=img[top:bot+1,L:R+1].astype(int); out={'island':(round((R-L+1)/ppt,1),round((bot-top+1)/ppt,1))}
    for nm,mm in (('pause',(reg[...,2]>45)&(reg[...,2]<110)&(reg[...,1]>20)&(reg[...,1]<70)&(reg[...,0]<30)),('second',(abs(reg[...,2]-reg[...,1])<12)&(abs(reg[...,1]-reg[...,0])<12)&(reg[...,2]>30)&(reg[...,2]<90))):
        n,l,s2,_=cv2.connectedComponentsWithStats(mm.astype(np.uint8),8); s=max(s2[1:],key=lambda q:q[4]); out[nm+' x,y,w,h']=tuple(round(float(v)/ppt,1) for v in s[:4])
    m=(reg[...,2]>170)&(reg[...,1]>80)&(reg[...,1]<210)&(reg[...,0]<100); m[:, :int(150*ppt)]=False
    n,l,st2,_=cv2.connectedComponentsWithStats(m.astype(np.uint8),8); s=[x for x in st2[1:] if x[4]>3]
    x0=min(a[0] for a in s);y0=min(a[1] for a in s);x1=max(a[0]+a[2] for a in s);y1=max(a[1]+a[3] for a in s)
    out['digits cap h, right pad']=(round((y1-y0)/ppt,1),round((R-L-x1)/ppt,1))
    print(name,out); return img[max(0,top-int(8*ppt)):bot+int(8*ppt),max(0,L-int(8*ppt)):R+int(8*ppt)]
rc=measure(cv2.imread(L+'/ref_timer_expanded.png'),rppt,'REF ')
oc=measure(c,ppt,'OURS')
K=3.0
a=cv2.resize(rc,None,fx=K/rppt,fy=K/rppt); b=cv2.resize(oc,None,fx=K/ppt,fy=K/ppt)
h=max(a.shape[0],b.shape[0]); w=max(a.shape[1],b.shape[1])
pad=lambda x:cv2.copyMakeBorder(x,0,h-x.shape[0],0,w-x.shape[1],cv2.BORDER_CONSTANT,value=(255,255,255))
a,b=pad(a),pad(b); cv2.imwrite(L+'/timer_expanded_sheet.png',np.vstack([a,b,cv2.addWeighted(a,.5,b,.5,0)]))
# compact
o=cv2.imread(L+'/ours_compact.png')[0:200]; g=o.max(axis=2); m=(g<40).astype(np.uint8); n,l,st3,_=cv2.connectedComponentsWithStats(m,8)
bl=sorted([s for s in st3[1:] if s[1]<150 and 60<s[3]<120 and s[2]>60],key=lambda s:s[0])
for s in bl:
    x,y,w,h=s[:4]; reg=o[y:y+h,x:x+w].astype(int); mm=(reg[...,2]>170)&(reg[...,1]>80)&(reg[...,1]<210)&(reg[...,0]<100)
    n2,l2,s4,_=cv2.connectedComponentsWithStats(mm.astype(np.uint8),8); parts=sorted([q for q in s4[1:] if q[4]>3],key=lambda q:q[0])
    print('compact pill w',round(w/ppt,1),'h',round(h/ppt,1),'orange parts x,w:',[(round(q[0]/ppt,1),round(q[2]/ppt,1),round(q[3]/ppt,1)) for q in parts][:6],'right pad',round((w-max(q[0]+q[2] for q in parts))/ppt,1) if parts else None)
