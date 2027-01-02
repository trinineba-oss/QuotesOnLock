"""The view behind the Rain wallpaper: one street through a wet window, lit as at dawn, by day, in the evening and at night.

Everything is drawn here, so there is nothing to license. For each part of the day it writes, into res/drawable-nodpi:
  rain_<part>_scene.webp   the street, seen sharply inside the drops
  rain_<part>_fog.webp     the same through the fogged glass, its lights opened into soft discs
  rain_<part>_still.webp   a whole frame of the rain, for phones that can't draw it and for a wallpaper that is still
  rain_<part>_frame.webp   a strip of it, for the card, the widget and the preview
The last two are drawn by the app's own shader, read out of RainArt.kt, so they match what moves.

    python3 tools/rain_street.py [dawn day evening night]      (needs numpy, scipy, pillow, skia-python)
"""
import random
import re
import struct
import sys
from pathlib import Path

import numpy as np
import skia
from PIL import Image
from scipy.ndimage import gaussian_filter, gaussian_filter1d
from scipy.signal import fftconvolve

ROOT = Path(__file__).resolve().parent.parent / "app/src/main"
OUT = ROOT / "res/drawable-nodpi"
W,H=900,1950; VX,HY,F=430.,930.,620.; EYE=1.55
def P(x,y,z): return VX+F*x/z, HY-F*(y-EYE)/z
def c3(h): return np.array([(h>>16)&255,(h>>8)&255,h&255])/255.
# sky from top to horizon, the haze far things fade into, wall tint (multiplies), road, lamps, share of windows lit, cars
T={
 'dawn':dict(sky=[0x5E6B86,0x8C8DA0,0xC9A49A,0xE8BE9C],haze=0xC6A9A2,walls=.50,tint=0xB9A7B4,road=0x6F6C7C,lamp=.55,win=.16,cars=.45,gain=1.0),
 'day':dict(sky=[0x6F7F8D,0x83929C,0xA3AEB2,0xC0C7C5],haze=0xB7BFBD,walls=.60,tint=0xB4BDB8,road=0x6E7B80,lamp=0,win=.03,cars=.12,gain=.7),
 'evening':dict(sky=[0x26345C,0x40497A,0x7C6488,0xC98A78],haze=0x6C6284,walls=.27,tint=0x7E7FB0,road=0x343B5C,lamp=1,win=.62,cars=.9,gain=1.25),
 'night':dict(sky=[0x0F1730,0x16203F,0x202B50,0x2E365C],haze=0x222C50,walls=.115,tint=0x8C9CD8,road=0x18203C,lamp=1.05,win=.5,cars=1,gain=1.5)}
def col(a,al=1): a=np.clip(a,0,1); return skia.Color4f(float(a[0]),float(a[1]),float(a[2]),al)
def draw(part,mirror):
    """The street; base colours and, apart, the lights. mirror: as the wet road shows it."""
    t=T[part]; R=random.Random(11); sb,sl=[skia.Surface.MakeRaster(skia.ImageInfo.Make(W,H,skia.kRGBA_F16_ColorType,skia.kPremul_AlphaType)) for _ in 'ab']
    b,l=sb.getCanvas(),sl.getCanvas(); l.clear(skia.ColorBLACK); hz=c3(t['haze']); tint=c3(t['tint']); m=-1 if mirror else 1
    sky=[col(c3(k)) for k in t['sky']]; y1=HY
    g=skia.GradientShader.MakeLinear([(0,0),(0,y1)] if not mirror else [(0,2*HY),(0,HY)],[k.toColor() for k in sky],[0,.45,.82,1])
    b.drawPaint(skia.Paint(Shader=g))
    def q(c,pts,colr,al=1,aa=True):
        p=skia.Path(); p.addPoly([skia.Point(*P(x,m*y,z)) for x,y,z in pts],True); c.drawPath(p,skia.Paint(Color4f=col(colr,al),AntiAlias=aa))
    def fade(c,z): k=1-np.exp(-(z-1)/15.); return c*(1-k)+hz*k
    # hills and trees at the far end, with a church
    for k,(dist,hh,a) in enumerate([(60,13,.72),(44,8,.5)]):
        pts=[(-70,0,dist)]; x=-70
        while x<70: pts.append((x,hh*(.62+.25*np.sin(x*.09+k*2)+.10*R.random()),dist)); x+=.9
        pts.append((70,0,dist)); q(b,pts,hz*a+tint*t['walls']*(1-a)*.8)
    far=hz*.42+tint*t['walls']*.5
    q(b,[(1.2,0,38),(1.2,9,38),(2.3,15.5,38),(3.4,9,38),(3.4,0,38)],far); q(b,[(3.2,0,38),(3.2,6,38),(5.6,9,38),(8,6,38),(8,0,38)],far)
    # lights on the hill
    for _ in range(46):
        x,y,w=R.uniform(-17,19),R.uniform(1.2,8),R.random()
        if w<max(t['win'],t['lamp']*.6) and not mirror: 
            X,Y=P(x,y,43); l.drawCircle(X,Y,R.uniform(1.6,3),skia.Paint(Color4f=col(np.array([1,.78,.45]) if R.random()<.7 else np.array([.75,.86,1]),.8),AntiAlias=True))
    hues=[0xC9A98C,0xA8B0A6,0xC4B8A0,0x9FA9B5,0xB88F7C,0xB9BEB2,0xA98F8A]
    for side in (-1,1):
        z=33.; row=[]; r=random.Random(5 if side<0 else 23)
        while z>1.5:
            d=r.uniform(2.6,4.6); row.append((z-d,z,r.choice([5.2,6.1,7.6,8.4,6.6]),c3(r.choice(hues)),r.random()<.55,r.random())); z-=d
        for z0,z1,h,hue,gable,sd in row:
            z0=max(z0,.55); X=side*4.3; rr=random.Random(int(sd*1e6)); w=fade(hue*tint*t['walls']*1.5,(z0+z1)/2)
            # the end wall towards us, then the front
            q(b,[(X,0,z0),(X,h,z0),(X+side*6,h,z0),(X+side*6,0,z0)],w*.78)
            q(b,[(X,0,z0),(X,h,z0),(X,h,z1),(X,0,z1)],w)
            roof=fade(c3(0x6A625F)*tint*t['walls']*1.3,(z0+z1)/2)
            if gable: q(b,[(X-side*.25,h-.1,z0),(X+side*2.2,h+2.1,z0),(X+side*2.2,h+2.1,z1),(X-side*.25,h-.1,z1)],roof); q(b,[(X,h,z0),(X+side*2.2,h+2.0,z0),(X+side*4.4,h,z0)],w*.78)
            else: q(b,[(X-side*.18,h-.35,z0),(X-side*.18,h+.1,z0),(X-side*.18,h+.1,z1),(X-side*.18,h-.35,z1)],roof)
            n=max(1,int((z1-z0)/1.25)); fl=int(h//2.5)
            for f in range(fl):
                for i in range(n):
                    a=z0+(i+.26)*(z1-z0)/n; e=z0+(i+.74)*(z1-z0)/n; shop=f==0 and rr.random()<.5
                    y0=.5 if shop else .95+f*2.5; y2=2.35+f*2.5; pts=[(X,y0,a),(X,y2,a),(X,y2,e),(X,y0,e)]
                    q(b,pts,w*.55 if part!='day' else w*.62+.06)
                    lit=rr.random(); k=rr.random(); thr=t['win']*(1.25 if shop else 1)
                    if lit<thr:
                        c=np.array([1,.72,.36]) if k<.62 else np.array([1,.86,.62]) if k<.82 else np.array([.62,.82,1]) if k<.93 else np.array([1,.5,.46])
                        if a<6.5: c=np.array([1,.70,.36])*(.62 if shop else .42)
                        else: c=c*(.85 if shop else .58)
                        q(l,pts,c*np.exp(-a/40))
                        if a<9: q(l,[(X,y0,(a+e)/2-.03),(X,y2,(a+e)/2-.03),(X,y2,(a+e)/2+.03),(X,y0,(a+e)/2+.03)],c*.45)
    for z in (26,20,15,11,7.6,4.9):
        for side in (-1,1):
            if (side<0)==(z in(26,15,7.6)):
                X=side*3.15; pc=fade(c3(0x3A3F44)*(.25+t['walls']),z); q(b,[(X-.05,0,z),(X-.05,4.6,z),(X+.05,4.6,z),(X+.05,0,z)],pc); q(b,[(X,4.5,z),(X,4.6,z),(X-side*.75,4.7,z),(X-side*.75,4.6,z)],pc)
                A,B=P(X-side*.75,m*4.5,z); rad=F*.17/z
                if t['lamp']: l.drawCircle(A,B,max(2.4,rad),skia.Paint(Color4f=col(np.array([1,.80,.50])*min(1,t['lamp'])),AntiAlias=True))
                else: b.drawCircle(A,B,rad,skia.Paint(Color4f=col(hz*1.05),AntiAlias=True))
    rc=random.Random(8)
    for z,x,come in ((22,-1.1,1),(17,1.25,0),(12.5,-1.2,1),(9.2,1.3,0),(27,1.1,0),(31,-1.0,1),(6.3,1.35,0)):
        if rc.random()<t['cars']:
            bc=fade(c3(0x4A505A)*tint*(t['walls']+.12)*1.4,z); q(b,[(x-.85,.25,z),(x-.85,.95,z),(x-.6,1.45,z),(x+.6,1.45,z),(x+.85,.95,z),(x+.85,.25,z)],bc)
            for s in (-.62,.62):
                A,B=P(x+s,m*.72,z); on=1 if part!='day' else .6
                l.drawCircle(A,B,max(2.2,F*(.13 if come else .10)/z),skia.Paint(Color4f=col((np.array([1,.95,.84]) if come else np.array([1,.20,.16]))*on),AntiAlias=True))
    f=lambda s: np.array(s.makeImageSnapshot().toarray(colorType=skia.kRGBA_F32_ColorType))[...,:3].astype(np.float32) if 0 else np.frombuffer(s.makeImageSnapshot().tobytes(),np.float16).reshape(H,W,4)[...,:3].astype(np.float32)
    return f(sb),f(sl)
def disc(r):
    n=int(r)+1; y,x=np.mgrid[-n:n+1,-n:n+1]; d=np.hypot(x,y); k=np.clip(r+.5-d,0,1)*(1+.5*(d/r)**4); return (k/k.sum()).astype(np.float32)
def conv(a,k): return np.stack([fftconvolve(np.pad(a[...,i],((60,60),(60,60)),'edge'),k,'same')[60:-60,60:-60] for i in range(3)],-1)
def tone(x):
    """Bright lights ease off towards white without losing their colour."""
    m = np.maximum(x.max(-1, keepdims=True), 1e-6)
    return x * np.where(m > .8, (.8 + .2 * (1 - np.exp(-(m - .8) / .5))) / m, 1)
def picture(a):
    """An image from [0, 1] colours, with a little noise against banding."""
    a = (np.clip(a, 0, 1) * 255 + np.random.default_rng(1).random(a.shape) * .9).astype(np.uint8)
    return Image.fromarray(a)
def make(part):
    t=T[part]; b,l=draw(part,False); rb,rl=draw(part,True)
    y=np.arange(H)[:,None,None]; x=np.arange(W)[None,:,None]; down=np.clip((y-HY)/(H-HY),0,1)
    # wet road and pavements: the mirrored street, smeared downwards, more so close by
    rs=gaussian_filter1d(gaussian_filter(rb,(14,3,0)),22,axis=0); rls=gaussian_filter1d(gaussian_filter(rl,(10,4,0)),30,axis=0)*1.9+gaussian_filter(rl,(5,2,0))*.5
    road=c3(t['road'])*(1-.34*down); rip=.96+.04*np.sin(y*.21+5*np.sin(x*.011+y*.017))
    g=road*(.52+.10*down)+rs*(.48-.12*down)*rip; below=(y>=HY).astype(np.float32); near=np.clip((y-HY)/6,0,1)
    base=b*(1-near*below)+g*near*below
    # only ground is wet: walls below the horizon line stay walls
    X=(x-VX)*EYE/np.maximum(y-HY,1e-3); ground=((np.abs(X)<4.3)&(y>HY)).astype(np.float32); ground=gaussian_filter(np.broadcast_to(ground,(H,W,1)).astype(np.float32),(1,1,0))
    base=b*(1-ground)+g*ground; kerb=np.exp(-((np.abs(X)-2.9)/.05)**2)*ground; base=base*(1-.25*kerb); L=l*(1-ground)+(l*.999+rls*.8*rip)*ground
    glow=gaussian_filter(L,(26,26,0))*1.6+gaussian_filter(L,(80,80,0))*2.0; G=t['gain']
    scene=tone(base+L*1.05+glow*.2*G); 
    # through the fogged glass: lights open into soft discs
    fb=gaussian_filter(base,(15,15,0)); boke=conv(L**1.3,disc(23))*1.15+conv(L,disc(12))*.30+glow*.34
    boke=gaussian_filter(boke,(2.2,2.2,0)); veil=c3(t['haze'])
    fog=tone(fb*.90+veil*.085+boke*G); return picture(scene),picture(fog)

# How much falling rain shows, and how much the glow outside lightens a drop: as in RainStreet.Part.
AIR = {'dawn': (.7, .25), 'day': (1, 0), 'evening': (.45, .35), 'night': (.2, .5)}


def rain(part, scene, fog, w, h, seconds=31.):
    """A frame of the app's rain over the street."""
    sksl = re.search(r'SHADER = """(.*?)"""', (ROOT / "java/com/trinineba/quotesonlock/RainArt.kt").read_text(encoding="utf8"), re.S).group(1)
    effect = skia.RuntimeEffect.MakeForShader(sksl)
    effect = effect[0] if isinstance(effect, tuple) else getattr(effect, "effect", effect)
    q = max(w / scene.width, h / scene.height)
    m = skia.Matrix()
    m.setScale(q, q)
    m.postTranslate((w - scene.width * q) / 2, (h - scene.height * q) / 2)
    clamp, linear = skia.TileMode.kClamp, skia.SamplingOptions(skia.FilterMode.kLinear)
    b = skia.RuntimeShaderBuilder(effect)
    for name, im in (("scene", scene), ("fog", fog)):
        b.setChild(name, skia.Image.fromarray(np.array(im.convert("RGBA")), colorType=skia.kRGBA_8888_ColorType).makeShader(clamp, clamp, linear, m))
    b.setUniform("res", [w, h])
    b.setUniform("time", seconds)
    b.setUniform("streakAmt", AIR[part][0])
    b.setUniform("lensLift", AIR[part][1])
    s = skia.Surface(w, h)
    s.getCanvas().drawPaint(skia.Paint(Shader=b.makeShader()))
    return Image.fromarray(s.makeImageSnapshot().toarray(colorType=skia.kRGBA_8888_ColorType)[..., :3].copy())


for part in sys.argv[1:] or T:
    scene, fog = (p.resize((W // 2, H // 2), Image.LANCZOS) for p in make(part))
    still = rain(part, scene, fog, W, H)
    strip = rain(part, scene, fog, 720, 1560).crop((0, 600, 720, 900))
    for name, im, quality in (("scene", scene, 86), ("fog", fog, 88), ("still", still, 80), ("frame", strip, 82)):
        im.save(OUT / f"rain_{part}_{name}.webp", quality=quality, method=6)
