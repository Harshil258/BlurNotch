import cv2,numpy as np,math,os
A=r'C:/Users/Windows/Desktop/Harshil/AI-MESS/blurdynamicdemo/blurdynamicdemo/appleexample/'
OUT=r'appleref/curves/'
def corner(r,budget,s):
    r=min(r,budget); s=min(max(s,0),1,max(budget/r-1,0)); p=min((1+s)*r,budget); arc=90*(1-s)
    chord=math.sin(math.radians(arc/2))*r*math.sqrt(2); tg=r*math.tan(math.radians((90-arc)/4))
    c=tg*math.cos(math.radians(45*s)); d=c*math.tan(math.radians(45*s)); b=(p-chord-c-d)/3
    return r,s,p,2*b,b,c,d,arc
def bez(p0,p1,p2,p3,n=24):
    t=np.linspace(0,1,n)[:,None];return ((1-t)**3)*p0+3*((1-t)**2)*t*p1+3*(1-t)*t*t*p2+t**3*p3
def path(w,h,R,s):
    r,s,p,a,b,c,d,arc=corner(R,min(w,h)/2,s); pts=[]
    cur=np.array([w-p,0.])
    def rc(c1,c2,e):
        nonlocal cur; P=bez(cur,cur+c1,cur+c2,cur+e);pts.extend(P);cur=cur+np.array(e)
    def circ(cx,cy,start):
        nonlocal cur
        if arc<=0:return
        th=np.radians(np.linspace(start+45*s,start+45*s+arc,20));P=np.c_[cx+r*np.cos(th),cy+r*np.sin(th)];pts.extend(P);cur=P[-1].copy()
    def line(x,y):
        nonlocal cur;cur=np.array([x,y.__float__()]);pts.append(cur.copy())
    pts.append(cur.copy())
    rc((a,0),(a+b,0),(a+b+c,d));circ(w-r,r,270);rc((d,c),(d,b+c),(d,a+b+c))
    line(w,h-p);rc((0,a),(0,a+b),(-d,a+b+c));circ(w-r,h-r,0);rc((-c,d),(-b-c,d),(-a-b-c,d))
    line(p,h);rc((-a,0),(-a-b,0),(-a-b-c,-d));circ(r,h-r,90);rc((-d,-c),(-d,-b-c),(-d,-a-b-c))
    line(0,p);rc((0,-a),(0,-a-b),(d,-a-b-c));circ(r,r,180);rc((c,-d),(b+c,-d),(a+b+c,-d))
    return np.array(pts,np.float32)
def contour(img,k,scale=4):
    g=img.max(axis=2).astype(np.float32);g=cv2.resize(g,None,fx=scale,fy=scale,interpolation=cv2.INTER_CUBIC)
    m=(g<60).astype(np.uint8);n,l,st,_=cv2.connectedComponentsWithStats(m,8)
    H,W=m.shape;best=max([j for j in range(1,n) if st[j][0]<W/2<st[j][0]+st[j][2] and st[j][1]<H*.3],key=lambda j:st[j][4])
    mm=(l==best).astype(np.uint8)*255;cs,_=cv2.findContours(mm,cv2.RETR_EXTERNAL,cv2.CHAIN_APPROX_NONE)
    c=max(cs,key=cv2.contourArea)[:,0,:].astype(np.float32)/scale*k;return c
def fitstate(name,img,k,region=None):
    c=contour(img,k);x0,y0=c.min(0);x1,y1=c.max(0);w,h=x1-x0,y1-y0;c=c-[x0,y0]
    # corner points only: within min(w,h)/2 of a corner horizontally
    lim=min(w,h)/2;cm=c[(np.minimum(c[:,0],w-c[:,0])<lim*1.6)]
    top=cm[cm[:,1]<h/2];bot=cm[cm[:,1]>=h/2]
    def err(P,R,s):
        poly=path(w,h,R,s).reshape(-1,1,2);d=np.array([abs(cv2.pointPolygonTest(poly,(float(x),float(y)),True)) for x,y in P[::2]]);return d.mean(),d.max()
    res={}
    for lab,P in(('top',top),('bot',bot)):
        best=None
        for s in [0,.2,.4,.6,.8,1]:
            for R in np.arange(4,lim+.01,max(.5,lim/40)):
                e=err(P,R,s)
                if best is None or e[0]<best[0][0]:best=(e,R,s)
        circ=min(((err(P,R,0),R) for R in np.arange(4,lim+.01,max(.5,lim/40))),key=lambda t:t[0][0])
        res[lab]=(best,circ)
    return w,h,res,c
def ours(state_w,state_h,R,s):return path(state_w,state_h,R,s)
