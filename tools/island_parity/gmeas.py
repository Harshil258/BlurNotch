# measure island in a playground gallery screenshot (canvas area), output pt
import cv2,numpy as np,sys
def gallery_island(path):
    img=cv2.imread(path); ppt=2.4375*430/393
    reg=img[640:1200,60:1020]; g=reg.max(axis=2)
    m=(g<10).astype(np.uint8); m=cv2.morphologyEx(m,cv2.MORPH_CLOSE,np.ones((5,5),np.uint8))
    n,l,st,_=cv2.connectedComponentsWithStats(m,8)
    if n<2: return None
    i=max(range(1,n),key=lambda i:st[i][4]); x,y,w,h,_=st[i]
    return round(w/ppt,1),round(h/ppt,1),reg[y:y+h,x:x+w]
if __name__=='__main__':
    for p in sys.argv[1:]: r=gallery_island(p); print(p.split('/')[-1], r[:2] if r else None)
