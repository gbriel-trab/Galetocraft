"""Simula duelos completos entre os iniciais (os dois lados agem, energia real, Mira no Tronco, estados,
Firmeza, Chama Reencarnada) para medir o equilíbrio. Uso: python -I -X utf8 ferramentas/simular_duelos.py
Mude HP_MULTIPLICADOR/HP_CONSTANTE em CONFIG para comparar regras (as do jogo estão em Regras.java)."""
import json, math, random, statistics, sys
from pathlib import Path
B=str(Path(__file__).resolve().parent.parent / "galetocraft/src/main/resources/galetocraft_dados") + "/"
E={s['id']:s for s in json.load(open(B+'especies.json',encoding='utf-8'))['especies']}
G=json.load(open(B+'golpes.json',encoding='utf-8'))['golpes']
M=json.load(open(B+'elementos.json',encoding='utf-8'))['matriz']
P={n['nivel']:n['numerador']/n['denominador'] for n in json.load(open(B+'progressao.json',encoding='utf-8'))['niveis']}
def mult(el,d):
    if not el or el=='Neutro': return 1
    m=1
    for e in d['elementos']: m*=M.get(el,{}).get(e,1)
    return m
class C:
    def __init__(s,id,L,cfg):
        s.e=E[id]; s.L=L; s.cfg=cfg; b=s.e['atributos_nivel_50']
        s.hpmax=round((cfg['HPM']*b['hp']+cfg['HPC'])*P[L]+10); s.hp=s.hpmax; s.en=100
        s.est=None; s.venenos=0; s.press=0; s.romp=0; s.fin=False; s.renasceu=False
        s.gol=[g for g in G if g['especie']==s.e['numero'] and g['grupo']=='original']
    def a(s,k):
        v=math.floor(s.e['atributos_nivel_50'][k]*P[s.L])
        if k in('ataque_fisico','ataque_magico') and s.est=='Queimadura': v*=1-s.cfg['QUEIMA_ATQ']
        if k in('defesa_fisica','defesa_magica') and s.romp>0: v*=0.7
        return max(1,v)
def escolher(at,df):
    best=None;bv=-1
    for g in at.gol:
        if (g['energia'] or 0)>at.en: continue
        if g['poder'] and g['categoria'] in('fisico','magico'):
            v=g['poder']*mult(g['elemento'],df.e)*(1+0.3*(g['chance_estado'] or 0)*(df.est is None))
            if v>bv: bv=v;best=g
    if at.en<30 and any(g['id']=='concentracao' for g in at.gol) and random.random()<0.25:
        return next(g for g in at.gol if g['id']=='concentracao')
    return best
def golpe(at,df,g,cfg):
    at.en-=g['energia'] or 0
    if g['id']=='concentracao': at.en=min(100,at.en+35); return
    if random.random()<0.075: return  # esquiva
    fis=g['categoria']=='fisico'
    A=at.a('defesa_fisica' if 'usa_defesa_fisica_em_vez_de_ataque_fisico' in g.get('efeito_nucleo',{}) else ('ataque_fisico' if fis else 'ataque_magico'))
    D=df.a('defesa_fisica' if fis else 'defesa_magica')
    d=math.ceil(1.2*g['poder']*A/(A+1.5*D)*P[at.L])*mult(g['elemento'],df.e)
    if df.romp>0 and df.fin: d*=1.25; df.fin=False
    elif df.press>=50: d*=1.15
    if df.e['id']=='cocorrego': d*=0.9
    if cfg['AMORT']: 
        lim=0.35*df.hpmax
        if d>lim: d=lim+0.4*(d-lim)
    d=max(1,math.ceil(d))
    cheio=df.hp==df.hpmax
    df.hp-=d
    if cfg['FIRMEZA'] and cheio and df.hp<=0: df.hp=1
    # pressão no Tronco (fator 0,55)
    if df.romp==0:
        df.press=min(100,df.press+min(65,round((18+200*d/df.hpmax)*0.55)))
        if df.press>=100 and df.hp>0: df.romp=2; df.fin=True
    if df.hp>0 and g['estado'] and df.est is None and random.random()<(g['chance_estado'] or 0) and g['estado'] in('Queimadura','Envenenamento','Afogamento'):
        df.est=g['estado']; df.venenos=0
def fim_rodada(c,cfg):
    if c.hp<=0: return
    if c.est=='Queimadura': c.hp-=math.ceil(c.hpmax*cfg['QUEIMA_DOT'])
    if c.est=='Envenenamento':
        c.venenos+=1; c.hp-=math.ceil(c.hpmax*min(0.3,0.1*(1+(c.venenos-1)//2)))
    c.en=min(100,max(0,c.en+(-20 if c.est=='Afogamento' else 20)))
    if c.romp>0:
        c.romp-=1
        if c.romp==0: c.press=0; c.fin=False
def chama(c):
    if c.hp<=0 and c.e['id']=='pirococo' and not c.renasceu: c.renasceu=True; c.hp=math.ceil(0.15*c.hpmax); c.est=None
def duelo(a,b,La,Lb,cfg):
    x=C(a,La,cfg); y=C(b,Lb,cfg); r=0
    while x.hp>0 and y.hp>0 and r<40:
        r+=1
        vx=x.a('velocidade'); vy=y.a('velocidade')
        ordem=[(x,y),(y,x)] if (vx>vy or (vx==vy and random.random()<.5)) else [(y,x),(x,y)]
        for at,df in ordem:
            if at.hp>0 and df.hp>0:
                g=escolher(at,df)
                if g: golpe(at,df,g,cfg)
                chama(df)
        for c in (x,y): fim_rodada(c,cfg); chama(c)
    return r, (x.hp>0)
def media(a,b,La,Lb,cfg,n=300):
    rs=[];ws=0
    for _ in range(n):
        r,w=duelo(a,b,La,Lb,cfg); rs.append(r); ws+=w
    return statistics.mean(rs), ws/n

CONFIG=dict(HPM=1.1,HPC=20,AMORT=False,FIRMEZA=True,QUEIMA_DOT=1/12,QUEIMA_ATQ=0.2)
if __name__=="__main__":
    random.seed(7)
    casos=[("pirococo","cocorion",20,20,"ofensivo: Pirococó x Cocórion"),("cocorion","cocorvolt",20,20,"ofensivo: Cocórion x Cocórvolt"),
     ("pirococo","pirococo",20,20,"espelho Pirococó"),("cocorrego","cocorion",20,20,"tanque x ofensivo"),("cocorrego","cocorrego",20,20,"tanque x tanque"),
     ("pirococo","esporoco",20,18,"selvagem: Pirococó 20 x Esporocó 18"),("cocorion","cocorrego",20,18,"selvagem: Cocórion 20 x Cocórrego 18")]
    for a,b,La,Lb,nome in casos:
        r,w=media(a,b,La,Lb,CONFIG,300)
        print(f"{nome:<40} {r:4.1f} rodadas  ({w*100:.0f}% vitórias do primeiro)")
