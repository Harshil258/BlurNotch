from curves import *
V=lambda vid,f:(lambda c:(c.set(1,f),c.read()[1])[1])(cv2.VideoCapture(A+f'AiMess_Video_{vid}.mp4'))
P=lambda n:cv2.imread(A+n)
S=[('timer_expanded',V(1794824439310,200),None,.61),('timer_expanded2',V(1794824439310,330),None,.61),('large_ringer',V(1794824387840,215),None,.61),('large_ringer2',V(1794824387840,230),None,.61)]
for name,img,oR,oS in S:
    k=393/img.shape[1]
    try: w,h,res,c=fitstate(name,img,k)
    except Exception as e: print(name,'ERR',e);continue
    R=(oR if oR else h/2);op=path(w,h,R,oS).reshape(-1,1,2)
    dev=max(abs(cv2.pointPolygonTest(op,(float(x),float(y)),True)) for x,y in c[::3])
    t,b=res['top'],res['bot']
    print(f"{name:26s} W{w:6.1f} H{h:5.1f} h/2={h/2:5.1f} | TOP sq R{t[0][1]:5.1f} s{t[0][2]:.1f} e{t[0][0][0]:.2f}/{t[0][0][1]:.2f} circR{t[1][1]:5.1f} e{t[1][0][0]:.2f} | BOT sq R{b[0][1]:5.1f} s{b[0][2]:.1f} e{b[0][0][0]:.2f}/{b[0][0][1]:.2f} circR{b[1][1]:5.1f} e{b[1][0][0]:.2f} | ours R{min(R,min(w,h)/2):.1f} maxdev {dev:.2f}")
    sc=6;Wc,Hc=int(w*sc)+40,int(h*sc)+40;im=np.full((Hc,Wc,3),255,np.uint8)
    cv2.polylines(im,[(c*sc+20).astype(np.int32)],True,(0,0,0),2)
    cv2.polylines(im,[(path(w,h,R,oS)*sc+20).astype(np.int32)],True,(0,0,255),1)
    bb=path(w,h,b[0][1],b[0][2]);cv2.polylines(im,[(bb*sc+20).astype(np.int32)],True,(0,170,0),1)
    cv2.imwrite(OUT+name+'.png',im)
