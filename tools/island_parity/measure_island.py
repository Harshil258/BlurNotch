import subprocess, sys, numpy as np
FF = r"C:\Users\Windows\AppData\Roaming\Python\Python312\site-packages\imageio_ffmpeg\binaries\ffmpeg-win-x86_64-v9.0.2.exe"
path, w, h = sys.argv[1], int(sys.argv[2]), int(sys.argv[3])
t0 = float(sys.argv[4]) if len(sys.argv) > 4 else 0
dur = float(sys.argv[5]) if len(sys.argv) > 5 else 999
fps = 60
top = int(h * 0.40)
cmd = [FF, "-v", "error", "-ss", str(t0), "-t", str(dur), "-i", path, "-vf", f"fps={fps},crop={w}:{top}:0:0,format=gray", "-f", "rawvideo", "-"]
raw = subprocess.run(cmd, capture_output=True).stdout
n = len(raw) // (w * top)
frames = np.frombuffer(raw[: n * w * top], np.uint8).reshape(n, top, w)
cx = w // 2
prev = None
for i, f in enumerate(frames):
    dark = f < 28
    # island: dark run on center column starting near the top
    col = dark[:, cx]
    ys = np.where(col[: int(h * 0.38)])[0]
    if len(ys) == 0:
        out = "none"
    else:
        y0 = ys[0]
        y1 = y0
        while y1 + 1 < top and col[y1 + 1]:
            y1 += 1
        hh = y1 - y0 + 1
        d = 3
        mid = y0 + d
        row = dark[mid]
        r = hh / 2
        corr = r - (r * r - (r - d) ** 2) ** 0.5 if d < r else 0
        x0 = cx
        while x0 - 1 >= 0 and row[x0 - 1]:
            x0 -= 1
        x1 = cx
        while x1 + 1 < w and row[x1 + 1]:
            x1 += 1
        # detached bubble to the right on same row
        rest = np.where(row[x1 + 3:])[0]
        bub = ""
        if len(rest):
            b0 = x1 + 3 + rest[0]
            b1 = b0
            while b1 + 1 < w and row[b1 + 1]:
                b1 += 1
            if 6 < b1 - b0 < w * 0.2:
                bub = f" bubble x{b0}-{b1} w{(b1-b0+1)/w:.3f} gap{(b0-x1-1)/w:.3f}"
        W = (2 * max(cx - x0, x1 - cx) + 1 + 2 * corr) / w
        H = (y1 - y0 + 1) / w
        out = f"x{x0}-{x1} y{y0}-{y1} W{W:.3f} H{H:.3f}{bub}"
    if out != prev:
        print(f"t={t0 + i / fps:6.3f} {out}")
        prev = out
