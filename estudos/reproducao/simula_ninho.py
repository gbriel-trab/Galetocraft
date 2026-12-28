# Simula a linhagem no ninho: quanto a soma do Sangue (6 a 240) sobe por geracao, com e sem as ideias. Tudo sorteado como em NinhoRegras.filhote.
import random, statistics as st
R=random.Random(7)
def mato(): return [R.randint(1,40) for _ in range(6)]
def filho(m,p,certos=1,piso=False,puxa=50):
    # a pessoa escolhe os atributos em que o melhor dos dois mais supera a media do sorteio
    f=[0]*6
    esc=sorted(range(6),key=lambda i:max(m[i],p[i])-(m[i]+p[i])/4,reverse=True)[:certos]
    for i in range(6):
        if i in esc: f[i]=max(m[i],p[i])
        elif R.randrange(100)<puxa: f[i]=R.choice((m,p))[i]
        else:
            f[i]=R.randint(1,40)
            if piso: f[i]=max(f[i],min(m[i],p[i]))
    return f
def linha(n,ovos,**k):
    # de cada geracao saem `ovos` filhotes de cada sexo; ficam o melhor de cada
    m=max((mato() for _ in range(3)),key=sum); p=max((mato() for _ in range(3)),key=sum); saida=[(sum(m)+sum(p))/2]
    for _ in range(n):
        fs=[filho(m,p,**k) for _ in range(ovos)]; fs.sort(key=sum,reverse=True)
        a,b=fs[0],fs[1]; m,p=a,b; saida.append(sum(a))
    return saida
for nome,k in {'hoje':{}, 'anilha: 2 certos':{'certos':2}, 'piso: nunca abaixo do menor dos pais':{'piso':True}, 'anilha + piso':{'certos':2,'piso':True}, '3 certos':{'certos':3}}.items():
    T=[linha(8,6,**k) for _ in range(4000)]
    print(f'{nome:40s}',[round(st.mean(t[i] for t in T)) for i in range(9)])

    def linhagem(g):
        m=max((mato() for _ in range(3)),key=sum); p=max((mato() for _ in range(3)),key=sum)
        for _ in range(g):
            fs=sorted((filho(m,p,**k) for _ in range(6)),key=sum,reverse=True); m,p=fs[0],fs[1]
        return m,p
    for g in (0,3,6):
        n=4000; pior=melhor=0; 
        for _ in range(n):
            m,p=linhagem(g); f=sum(filho(m,p,**k)); pior+=f<min(sum(m),sum(p)); melhor+=f>max(sum(m),sum(p))
        print(f'   pais de {g} gerações: filhote pior que os dois {100*pior/n:.0f}%, melhor que os dois {100*melhor/n:.0f}%')
