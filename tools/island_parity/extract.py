import cv2,os,sys,glob
from PIL import Image,ImageDraw
src,out=sys.argv[1],sys.argv[2]
for v in sorted(glob.glob(src+'/*.mp4')):
    n=os.path.basename(v)[:-4]; d=os.path.join(out,n); os.makedirs(d,exist_ok=True)
    c=cv2.VideoCapture(v); fps=c.get(5); W=int(c.get(3));H=int(c.get(4)); N=int(c.get(7))
    print(n,fps,W,H,N)
    step=max(1,round(fps/20)); frames=[];i=0
    while True:
        ok,f=c.read()
        if not ok:break
        if i%step==0:
            crop=f[:int(H*0.32)]  # top region where island lives
            cv2.imwrite(f"{d}/f{i:04d}.jpg",crop); frames.append((i,crop))
        i+=1
    # strips: 24 per sheet, 6 cols, thumb width 240
    tw=240
    for s in range(0,len(frames),24):
        chunk=frames[s:s+24]; th=int(chunk[0][1].shape[0]*tw/W)
        sheet=Image.new('RGB',(tw*6,(th+14)*((len(chunk)+5)//6)),'white');dr=ImageDraw.Draw(sheet)
        for k,(fi,im) in enumerate(chunk):
            p=Image.fromarray(cv2.cvtColor(im,cv2.COLOR_BGR2RGB)).resize((tw,th))
            x,y=(k%6)*tw,(k//6)*(th+14); sheet.paste(p,(x,y+14)); dr.text((x+2,y),f"{fi} {fi*1000/fps:.0f}ms",fill='red')
        sheet.save(f"{d}_sheet{s//24:02d}.jpg",quality=80)
