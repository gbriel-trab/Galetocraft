# Simula os 36 confrontos entre os iniciais (só atacando, energia real, amortecimento) para comparar regras de HP.
# Uso: python -I -X utf8 ferramentas/simular_rinha.py  (rodar de dentro de galetocraft/src/main/resources/galetocraft_dados)
import json, math, statistics
E={s['id']:s for s in json.load(open('especies.json',encoding='utf-8'))['especies']}
G=json.load(open('golpes.json',encoding='utf-8'))['golpes']
M=json.load(open('elementos.json',encoding='utf-8'))['matriz']
P={n['nivel']:n['numerador']/n['denominador'] for n in json.load(open('progressao.json',encoding='utf-8'))['niveis']}
ids=['pirococo','cocorrego','esporoco','cocorak','cocorion','cocorvolt']
def atr(s,a,L): return max(1,math.floor(s['atributos_nivel_50'][a]*P[L]))
def mult(el,d):
    if not el or el=='Neutro': return 1
    m=1
    for e in d['elementos']: m*=M.get(el,{}).get(e,1)
    return m
def ofensivos(a): return [g for g in G if g['especie']==a['numero'] and g['grupo']=='original' and g['poder'] and g['categoria'] in('fisico','magico')]
def sim(HPM,HPC,LIM,AM,L=20):
    def hp(s): return round((HPM*s['atributos_nivel_50']['hp']+HPC)*P[L]+10)
    def dano(a,d,g):
        fis=g['categoria']=='fisico'
        A=atr(a,'defesa_fisica' if 'usa_defesa_fisica_em_vez_de_ataque_fisico' in g.get('efeito_nucleo',{}) else ('ataque_fisico' if fis else 'ataque_magico'),L)
        D=atr(d,'defesa_fisica' if fis else 'defesa_magica',L)
        v=math.ceil(1.2*g['poder']*A/(A+1.5*D)*P[L])*mult(g['elemento'],d)
        if d['id']=='cocorrego': v*=0.9
        H=hp(d); lim=LIM*H
        if v>lim: v=lim+AM*(v-lim)
        return v*0.925
    res=[]; ohko=0; frac=[]
    for a in ids:
        for d in ids:
            A,D=E[a],E[d]; h=hp(D); en=100; r=0; first=True
            while h>0 and r<80:
                r+=1
                if r>1: en=min(100,en+20)
                g=max([g for g in ofensivos(A) if (g['energia'] or 0)<=en],key=lambda g:dano(A,D,g))
                en-=g['energia'] or 0; dmg=dano(A,D,g); h-=dmg
                if first: frac.append(dmg/hp(D)); first=False
                if r==1 and h<=0: ohko+=1
            res.append(r)
    return statistics.median(res), max(res), sum(1 for x in res if x>10), ohko, statistics.median(frac)
print(f"{'regra de HP':<28}{'mediana':>8}{'pior':>6}{'>10 rod':>9}{'nocaute 1º':>11}{'1º golpe (mediana % HP)':>25}")
for HPM,HPC in [(2.2,80),(1.8,50),(1.6,40),(1.4,30),(1.2,20)]:
    m,mx,esp,o,f=sim(HPM,HPC,0.35,0.4)
    print(f"({HPM}·ficha+{HPC})·f+10".ljust(28)+f"{m:>8}{mx:>6}{esp:>9}{o:>11}{f*100:>24.0f}%")
