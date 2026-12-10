import cv2,glob,os,sys
from PIL import Image,ImageDraw
for v in sorted(glob.glob(sys.argv[1]+'/*.mp4')):
    n=os.path.basename(v)[:-4];c=cv2.VideoCapture(v);fps=c.get(5);N=int(c.get(7));W=int(c.get(3));H=int(c.get(4))
    idx=[int(i*N/40) for i in range(40)];tw=160;th=int(H*0.25*tw/W)
    sh=Image.new('RGB',(tw*8,(th+12)*5),'white');d=ImageDraw.Draw(sh)
    for k,i in enumerate(idx):
        c.set(1,i);ok,f=c.read()
        if not ok:continue
        p=Image.fromarray(cv2.cvtColor(f[:int(H*.25)],cv2.COLOR_BGR2RGB)).resize((tw,th))
        x,y=(k%8)*tw,(k//8)*(th+12);sh.paste(p,(x,y+12));d.text((x+2,y),f"{i} {i*1000/fps:.0f}",fill='red')
    sh.save(f"appleref/OV_{n[-6:]}.jpg",quality=85)
