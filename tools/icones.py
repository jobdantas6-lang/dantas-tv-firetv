from PIL import Image, ImageDraw, ImageFont
import os, sys
B="/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"
def icone(S):
    k=S/512; im=Image.new("RGBA",(S,S),"#16c25a"); d=ImageDraw.Draw(im)
    for x,y,c in [(132,78,"#0a8f3c"),(106,110,"#0a5c2a"),(80,142,"#071a10")]:
        d.rounded_rectangle([x*k,y*k,(x+300)*k,(y+300)*k],radius=66*k,fill=c)
    f1=ImageFont.truetype(B,int(36*k)); f2=ImageFont.truetype(B,int(118*k))
    d.text((230*k,222*k),"DANTAS",font=f1,fill="#16c25a",anchor="mm")
    d.text((226*k,318*k),"dtv",font=f2,fill="#ffffff",anchor="mm")
    r=14*k; d.ellipse([344*k-r,196*k-r,344*k+r,196*k+r],fill="#e53935")
    return im
def banner(W=320,H=180):
    im=Image.new("RGBA",(W,H),"#071a10"); d=ImageDraw.Draw(im)
    ic=icone(140); im.paste(ic,(20,20))
    d.text((176,70),"DANTAS",font=ImageFont.truetype(B,24),fill="#16c25a",anchor="lm")
    d.text((176,108),"TV",font=ImageFont.truetype(B,44),fill="#ffffff",anchor="lm")
    return im
base=sys.argv[1]
for dens,s in [("mdpi",48),("hdpi",72),("xhdpi",96),("xxhdpi",144),("xxxhdpi",192)]:
    p=f"{base}/mipmap-{dens}"; os.makedirs(p,exist_ok=True); icone(s).save(f"{p}/ic_launcher.png")
p=f"{base}/drawable-xhdpi"; os.makedirs(p,exist_ok=True); banner().save(f"{p}/banner.png")
icone(512).save("/home/claude/dantas-tv-firetv/icone-512.png"); banner(640,360).save("/home/claude/dantas-tv-firetv/banner-preview.png")
