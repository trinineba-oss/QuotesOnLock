import numpy as np, wave, sys, os
# Builds the soft interface sounds (ui_*.ogg) as WAV into the folder given; encode with ffmpeg -c:a libvorbis -q:a 2.
# The page turns are recordings (see SOURCES.md), so the synthesized ui_page here is not used.
SR=44100
out=sys.argv[1]
rng=np.random.default_rng(7)
def t(d): return np.arange(int(SR*d))/SR
def env(x,a,dec):
    tt=np.arange(len(x))/SR
    e=np.minimum(tt/a,1.0)*np.exp(-tt/dec); return x*e
def bell(f,d,dec,a=0.004,partials=((1,1),(2.0,.25),(3.01,.08),(4.2,.04))):
    tt=t(d); x=sum(g*np.sin(2*np.pi*f*r*tt)*np.exp(-tt/(dec/(1+0.6*(r-1)))) for r,g in partials)
    return np.minimum(tt/a,1)*x
def felt(f,d,dec):  # soft felt-piano: few harmonics, quick lowpass feel
    return bell(f,d,dec,a=0.008,partials=((1,1),(2,.18),(3,.05)))
def noise(d): return rng.standard_normal(int(SR*d))
def lp(x,c):
    a=np.exp(-2*np.pi*c/SR); y=np.zeros_like(x); s=0.
    for i,v in enumerate(x): s=(1-a)*v+a*s; y[i]=s
    return y
def hp(x,c): return x-lp(x,c)
def place(buf,x,at):
    i=int(at*SR); buf[i:i+len(x)]+=x[:len(buf)-i]; return buf
def norm(x,peak):
    x=x/np.max(np.abs(x))*peak
    f=int(0.01*SR); x[-f:]*=np.linspace(1,0,f); return x
def save(name,x,peak=0.5):
    x=norm(x,peak); d=(np.clip(x,-1,1)*32767).astype(np.int16)
    with wave.open(os.path.join(out,name+'.wav'),'wb') as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(d.tobytes())
N=lambda: None
# 1 save: two soft felt notes rising (E5 -> B5)
b=np.zeros(int(SR*0.9)); place(b,felt(659.3,.8,.22),0); place(b,0.8*felt(987.8,.8,.28),0.085); save('ui_save',b,.55)
# 2 unsave: one low soft felt note
save('ui_unsave',felt(493.9,.45,.12),.35)
# 3 tab: tiny wooden tick (filtered click + short 1.6k tone)
x=env(hp(lp(noise(.06),3500),600),.0008,.008)+0.6*env(np.sin(2*np.pi*1600*t(.06)),.0005,.012); save('ui_tab',x,.3)
# 4 chip on / off: glass tink up, down
save('ui_on',bell(1318.5,.35,.07,a=.002),.3)
save('ui_off',bell(880,.3,.05,a=.002),.25)
# 5 theme apply: airy swell + soft bell (singing-bowl-lite)
d=1.6; s=lp(hp(noise(d),300),2500); tt=t(d); s*=np.sin(np.pi*np.minimum(tt/0.5,1))**2*np.exp(-np.maximum(tt-0.5,0)/0.15)*0.35
b=np.zeros(int(SR*d)); b+=s
place(b,bell(587.3,1.1,.45,a=.01,partials=((1,1),(2.76,.2),(5.4,.05))),0.42); place(b,.5*bell(880,1.0,.4,a=.01,partials=((1,1),(2.76,.15))),0.45)
save('ui_theme',b,.5)
# 6 setup finish: warm rolled chord D maj9 (D4 F#4 A4 C#5 E5)
d=2.6; b=np.zeros(int(SR*d))
for i,f in enumerate([293.7,370,440,554.4,659.3]): place(b,(1-.08*i)*felt(f,2.2,.9),i*0.07)
save('ui_finish',b,.55)
# 7 next quote: paper page swish
d=.32; x=lp(hp(noise(d),800),5000); tt=t(d); x*=np.sin(np.pi*tt/d)**3*(1+0.3*np.sin(2*np.pi*18*tt)); save('ui_page',x,.22)
# 8 copy/share: soft pop
tt=t(.12); f=900*np.exp(-tt/0.02)+300; ph=2*np.pi*np.cumsum(f)/SR; x=np.sin(ph)*np.exp(-tt/0.025)*np.minimum(tt/.002,1); save('ui_pop',x,.3)
