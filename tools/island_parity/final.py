import cv2,numpy as np,sys,csv
sys.path.insert(0,r'C:/Users/Windows/AppData/Local/Temp/claude/6b9600b1f6c3a34c/0bb0b242-93fe-45bb-9f0b-8f110edaabba/scratchpad/parity')
from cmeas import island, sheet
O,mode=sys.argv[1:3]; op=2.4375*430/393; rp=384/393
L=r'C:/Users/Windows/AppData/Local/Temp/claude/6b9600b1f6c3a34c/0bb0b242-93fe-45bb-9f0b-8f110edaabba/scratchpad/parity/layout'
refs={'charging':(L+'/charging/ref_charging.png',(313.2,37.9)),'ring':(L+'/ringer/ref_ring.png',(210.8,37.9)),
      'timer_compact':(None,(218.0,37.9)),'timer_expanded':(L+'/timer/ref_timer_expanded.png',(373.6,86.0)),'silent':(None,None)}
rows=[]
for n,(rf,(ref)) in refs.items():
    p=f'{O}/{n}.png' if n!='timer_expanded' else None
    if n=='timer_expanded':
        best=None
        for c in ('timer_expanded_a','timer_expanded_b'):
            img=cv2.imread(f'{O}/{c}.png'); t,b,Lx,R=island(img,op)
            if best is None or (b-t)>best[0]: best=(b-t,c)
        p=f'{O}/{best[1]}.png'
    img=cv2.imread(p); t,b,Lx,R=island(img,op); W=round((R-Lx+1)/op,1); H=round((b-t+1)/op,1)
    cx=(Lx+R)/2/img.shape[1]
    if ref:
        rows.append((mode,n,'width',ref[0],W,'PASS' if abs(W-ref[0])<=1.5 else 'FAIL'))
        rows.append((mode,n,'height',ref[1],H,'PASS' if abs(H-ref[1])<=1.5 else 'FAIL'))
    else: rows.append((mode,n,'width','no clean ref',W,'-'))
    rows.append((mode,n,'centred (x/width)',0.5,round(cx,3),'PASS' if abs(cx-0.5)<0.005 else 'FAIL'))
    if rf:
        a=cv2.imread(rf); t2,b2,L2,R2=island(a,rp)
        sheet(a[max(0,t2-6):b2+6,max(0,L2-6):R2+6],rp,img[max(0,t-15):b+15,max(0,Lx-15):R+15],op,f'{O}/{n}_sheet.png')
for r in rows: print(r)
csv.writer(open(f'{O}/results.csv','w',newline='')).writerows(rows)
