"""Mede se a Mira anatômica decide lutas (pedido do dono, 03/12: "me diga com sinceridade se a mira está sendo um
elemento relevante ou não nos combates").

Usa o simulador de kits (simular_kits.py) e põe a Mira inteira nele, com os números da Rinha.java / Regiao.java:
4 regiões (precisão 78/86/100/90%, fator de pressão 1,10/1,00/0,55/1,00), pressão 18 + 200·dano/Vigor (máx. 65 por
ação, mais a pressão extra do golpe), exposta com 50 (+15%), ruptura com 100 por 2 rodadas (Cabeça −45% AtM, Asas −40%
Agi, Tronco −30% DfF/DfM, Pernas −45% AtF) e golpe final +25%, decaimento de 10 sem acerto, Guarda certa 65% do dano
e 20% da pressão, Guarda errada 110% e +10 de pressão.

O lado A é o jogador (escolhe o golpe de maior dano esperado); o lado B é o indomado, com a IA do jogo (golpe de dano
ao acaso, mira e Guarda da miraIA/guardaIA). Muda só a política de Mira e de Guarda do jogador.

Uso: python -I -X utf8 ferramentas/medir_mira.py [--nivel N] [--n LUTAS]
"""
import math
import random
import statistics
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import simular_kits as sk  # noqa: E402

CABECA, ASAS, TRONCO, PERNAS = range(4)
NOME = ["Cabeça", "Asas", "Tronco", "Pernas"]
PREC = [0.78, 0.86, 1.0, 0.90]
FATOR = [1.10, 1.00, 0.55, 1.00]
RUPTURA = {CABECA: {"ataque_magico": -0.45}, ASAS: {"velocidade": -0.40},
           TRONCO: {"defesa_fisica": -0.30, "defesa_magica": -0.30}, PERNAS: {"ataque_fisico": -0.45}}


class CM(sk.C):
    def __init__(self, d, especie, mira, guarda, escolha):
        super().__init__(d, especie, "ataque")
        self.pr, self.rompida, self.rest, self.fin_r, self.acertado = [0] * 4, -1, 0, False, False
        self.mira_pol, self.guarda_pol, self.escolha = mira, guarda, escolha
        self.mira_rodada, self.guarda_rodada = TRONCO, -1

    def atr(self, k):
        v = super().atr(k)
        if self.rompida >= 0:
            v *= 1 + RUPTURA[self.rompida].get(k, 0)
        return max(1, v)


class RM(sk.Rinha):
    def __init__(self, d, mira_on, st):
        super().__init__(d)
        self.mira_on, self.st = mira_on, st

    # ---------------------------------------------------------------- escolhas
    def escolher(self, u, a):
        if u.escolha != "ia":
            return super().escolher(u, a)
        # IA do indomado (Rinha.escolherGolpeIA): cura < 40% (metade das vezes), Concentração com pouco fôlego, senão ao acaso
        dano, conc, cura = [], {"id": "concentracao", "energia": 0, "categoria": "suporte", "poder": None}, None
        for g in u.golpes:
            if (g["energia"] or 0) > u.en:
                continue
            if g["categoria"] == "cura":
                cura = g
            elif g.get("poder") and g["categoria"] in ("fisico", "magico"):
                dano.append(g)
        if cura and u.hp < 0.4 * u.hpmax and random.random() < 0.5:
            return cura
        if not dano or (u.en < 30 and random.random() < 1 / 3):
            return conc
        return random.choice(dano)

    def mira(self, u, a):
        p = u.mira_pol
        if p == "tronco":
            return TRONCO
        if p == "ia" or p == "esperta":
            if a.rompida >= 0 and a.fin_r and (p == "esperta" or random.random() < 0.5):
                return a.rompida
            expostas = [i for i in range(4) if a.pr[i] >= 50 and i != a.rompida]
            if p == "esperta" and expostas:
                return max(expostas, key=lambda i: a.pr[i])
            for i in expostas:
                if p == "ia" and random.random() < 0.6:
                    return i
            if p == "esperta":
                # a ruptura que mais atrapalha o adversário: Pernas contra quem bate no físico, Cabeça no mágico
                return PERNAS if a.b["ataque_fisico"] >= a.b["ataque_magico"] else CABECA
            r = random.random()
            return TRONCO if r < 0.4 else CABECA if r < 0.6 else ASAS if r < 0.8 else PERNAS
        raise ValueError(p)

    def guarda(self, c):
        p = c.guarda_pol
        if p == "neutra":
            return -1
        if p == "tronco":
            return TRONCO
        if p == "ia":
            if random.random() < 0.5:
                return -1
            melhor = -1
            for i in range(4):
                if c.pr[i] >= 25 and (melhor < 0 or c.pr[i] > c.pr[melhor]):
                    melhor = i
            return melhor if melhor >= 0 else random.randrange(4)
        if p == "esperta":
            # o indomado prefere região exposta (60%) ou o Tronco (40% das outras vezes)
            expostas = [i for i in range(4) if c.pr[i] >= 50 and i != c.rompida]
            return max(expostas, key=lambda i: c.pr[i]) if expostas else TRONCO
        raise ValueError(p)

    # ---------------------------------------------------------------- ataque com Mira
    def atacar(self, u, a, g):
        d, r, n = self.d, self.d.atq.get(g["id"], {}), g.get("efeito_nucleo") or {}
        lado = "A" if u.lado == "A" else "B"
        fis = g["categoria"] == "fisico"
        usa_def = "usa_defesa" in r or n.get("usa_defesa_fisica_em_vez_de_ataque_fisico")
        A = u.atr("defesa_fisica") * r.get("usa_defesa", n.get("fracao_defesa_fisica_para_calculo_ataque", 1)) if usa_def \
            else u.atr("ataque_fisico" if fis else "ataque_magico")
        D = a.atr("defesa_fisica" if fis else "defesa_magica")
        va, vd = u.atr("velocidade"), a.atr("velocidade")
        mult = d.mult(g["elemento"], a.id)
        cocorion = u.id == "cocorion"
        if "sequencia" in r:
            chances, frac = r["sequencia"], [1.0] * len(r["sequencia"])
        elif "acertos" in r or ("acertos_se" in r and self.cond(r["acertos_se"]["se"], u, a)):
            ac = r if "acertos" in r else r["acertos_se"]
            chances = [1.0] * ac["acertos"]
            frac = [1.0] + [ac.get("fracao_segundo", 1.0)] * (ac["acertos"] - 1)
        else:
            seg = va > vd and random.random() * 100 < min(50, max(15, 100 * (va - vd) / (va + vd)))
            if not seg and n.get("possui_chance_intrinseca_segundo_golpe"):
                seg = random.random() < n.get("chance_intrinseca", 0)
            chances = [1.0, 1.0] if seg else [1.0]
            frac = [1.0, 0.75 if cocorion else 0.5]
        poder = self.poder(g, u, a)
        furia = 0
        if fis and u.id == "cocorak":
            u.hp -= max(0, min(u.hp - 1, math.ceil(0.1 * u.hpmax)))
            furia = 0.4 if self.clima == "tempestade_areia" else 0.3
        vperd = r.get("vigor_perdido", 0) * (1 - u.hp / u.hpmax)
        extra = sum(x["pct"] for x in r.get("dano_extra", []) if self.cond(x.get("se"), u, a))
        if "bonus_dano_se_queimado" in n and a.est == "Queimadura":
            extra += 100 * n["bonus_dano_se_queimado"]
        mira = u.mira_rodada if self.mira_on else TRONCO
        guarda = a.guarda_rodada if self.mira_on else -1
        if r.get("ignora_guarda"):
            guarda = -1
        certa, errada = guarda == mira, guarda >= 0 and guarda != mira
        prec = 1.0 if (not self.mira_on or r.get("precisao_total")) else PREC[mira]
        p_extra = r.get("pressao_extra", 0)
        exposta_antes = a.pr[mira] >= 50
        total, acertou, ganho_acao = 0, False, 0
        st = self.st[lado]
        st["ataques"] += 1
        for h, ch in enumerate(chances):
            if a.hp <= 0 or (h > 0 and random.random() >= ch):
                break
            esq = random.random() * 100 < min(10, max(5, 7.5 + 5 * (vd - va) / (vd + va)))
            if not esq and a.id == "cocorion" and random.random() < 0.25:
                esq = True
            if esq:
                if a.id == "cocorion":
                    a.danca = True
                break
            if random.random() >= prec:
                st["errou_mira"] += 1
                break
            dano = math.ceil(1.2 * math.floor(poder * frac[h]) * A / (A + 1.5 * D))
            dano = math.ceil(dano * mult) * (1 + self.bonus(g["elemento"])) * (1 + extra / 100) * (1 + furia) * (1 + vperd / 100)
            dano *= (1 + u.dano_mod() / 100) * (1 + a.recebido(fis) / 100)
            if fis and u.danca:
                u.danca = False
                dano *= 1.2
            if self.mira_on:
                if a.rompida == mira and a.fin_r and guarda != mira:
                    dano *= 1.25
                    a.fin_r = False
                    st["golpe_final"] += 1
                elif a.pr[mira] >= 50:
                    dano *= 1.15
                    st["exposta"] += 1
                if r.get("bonus_regiao") and (a.pr[mira] >= 50 or a.rompida == mira):
                    dano *= 1 + r["bonus_regiao"] / 100
                if certa:
                    dano *= 0.65
                elif errada:
                    dano *= 1.10
            if a.id == "cocorrego":
                dano *= 0.9
            dano = min(a.hp, max(1, math.ceil(dano)))
            a.hp -= dano
            a.atingido, a.acertado = True, True
            total += dano
            acertou = True
            st["acertos"] += 1
            if h == 0:
                st["guarda_certa" if certa else "guarda_errada" if errada else "guarda_neutra"] += 1
            if self.mira_on and a.rompida != mira:
                gp = (18 + 200 * dano / a.hpmax) * FATOR[mira]
                if certa:
                    gp *= 0.2
                elif errada:
                    gp += 10
                gp += p_extra
                add = max(0, min(round(gp), 65 + p_extra * len(chances) - ganho_acao))
                ganho_acao += add
                a.pr[mira] = min(99 if a.rompida >= 0 else 100, a.pr[mira] + add)
        if not acertou:
            return
        if r.get("recuo"):
            u.hp -= max(0, min(u.hp - 1, math.ceil(total * r["recuo"])))
        if r.get("dreno"):
            u.hp = min(u.hpmax, u.hp + math.ceil(total * r["dreno"]))
        if n.get("bloqueia_troca_voluntaria") and a.preso == 0:
            a.preso = n.get("duracao_oportunidades_acao_alvo", 2)
        for e in r.get("apos_dano", []):
            if not self.cond(e.get("se"), u, a) or random.random() >= e.get("chance", 1):
                continue
            if e["tipo"] == "mod":
                quem = u if e["alvo"] == "proprio" else a
                quem.mods = [m for m in quem.mods if m["fonte"] != g["id"]]
                quem.mods.append({"fonte": g["id"], "dano": e.get("dano", 0), "recebido": e.get("recebido", 0), "cat": None,
                                  "atr": {sk.ATR[k]: v for k, v in e.get("atributos", {}).items()}, "acoes": e.get("acoes", 0),
                                  "novo": quem is u})
            elif e["tipo"] == "energia":
                quem = u if e["alvo"] == "proprio" else a
                quem.en = max(0, min(100, quem.en + e["quanto"]))
            elif e["tipo"] == "pressao" and self.mira_on:
                regs = range(4) if e["regiao"] == "todas" else [mira if e["regiao"] == "mira" else
                                                              {"CABECA": CABECA, "ASAS": ASAS, "TRONCO": TRONCO, "PERNAS": PERNAS}[e["regiao"]]]
                for i in regs:
                    if i != a.rompida:
                        a.pr[i] = min(99 if a.rompida >= 0 else 100, a.pr[i] + e["quanto"])
        if a.hp > 0:
            if self.mira_on and a.rompida < 0:
                for i in [mira] + [j for j in range(4) if j != mira]:
                    if a.pr[i] >= 100:
                        a.rompida, a.rest, a.fin_r = i, 2, True
                        st["rupturas"] += 1
                        st["romp_" + NOME[i]] += 1
                        break
            elif self.mira_on and not exposta_antes and a.pr[mira] >= 50:
                pass
            est, chance = g.get("estado"), g.get("chance_estado") or 0
            for x in r.get("estado_regras", []):
                if self.cond(x.get("se"), u, a):
                    est, chance = x.get("estado", est), x["chance"]
                    break
            if est:
                self.estado(a, est, chance)
            if a.id == "cocorrego":
                a.en = min(100, a.en + 20)

    def executar(self, u, a, g):
        # o adversário agiu com uma região rompida (a ruptura teve chance de pesar)
        if u.hp > 0 and a.hp > 0 and u.rompida >= 0:
            self.st[u.lado]["agiu_rompido"] += 1
        super().executar(u, a, g)

    def fim(self, cs):
        super().fim(cs)
        for c in cs:
            if c.hp <= 0:
                continue
            if not c.acertado:
                for i in range(4):
                    if i != c.rompida:
                        c.pr[i] = max(0, c.pr[i] - 10)
            c.acertado = False
            if c.rompida >= 0:
                c.rest -= 1
                if c.rest <= 0:
                    c.pr[c.rompida], c.rompida, c.fin_r = 0, -1, False


CAMPOS = ["ataques", "acertos", "errou_mira", "exposta", "golpe_final", "rupturas", "agiu_rompido", "guarda_certa",
          "guarda_errada", "guarda_neutra", "romp_Cabeça", "romp_Asas", "romp_Tronco", "romp_Pernas"]


def duelo(d, a, b, mira_a, guarda_a, mira_on, st):
    x, y = CM(d, a, mira_a, guarda_a, "greedy"), CM(d, b, "ia", "ia", "ia")
    x.lado, y.lado = "A", "B"
    r, rodadas = RM(d, mira_on, st), 0
    while x.hp > 0 and y.hp > 0 and rodadas < 40:
        rodadas += 1
        for c, o in ((x, y), (y, x)):
            c.mira_rodada, c.guarda_rodada = r.mira(c, o), r.guarda(c)
        gx, gy = r.escolher(x, y), r.escolher(y, x)
        px, py = r.prioridade(gx), r.prioridade(gy)
        vx, vy = x.atr("velocidade"), y.atr("velocidade")
        xp = px if px != py else (vx > vy or (vx == vy and random.random() < 0.5))
        for u, v, g in ([(x, y, gx), (y, x, gy)] if xp else [(y, x, gy), (x, y, gx)]):
            r.executar(u, v, g)
            r.chama(v)
            r.chama(u)
        r.fim((x, y))
    return rodadas, x.hp > 0


def medir(d, mira_a, guarda_a, mira_on, n):
    st = {"A": {k: 0 for k in CAMPOS}, "B": {k: 0 for k in CAMPOS}}
    ws, rs, por_par = 0, [], {}
    for a in sk.ESPECIES:
        for b in sk.ESPECIES:
            w = 0
            for _ in range(n):
                k, ganhou = duelo(d, a, b, mira_a, guarda_a, mira_on, st)
                rs.append(k)
                w += ganhou
            por_par[a, b] = w / n
            ws += w
    return ws / (n * 25), statistics.mean(rs), st, por_par


def pct(x, y):
    return f"{100 * x / max(1, y):4.0f}%"


if __name__ == "__main__":
    random.seed(3)
    nivel = int(sys.argv[sys.argv.index("--nivel") + 1]) if "--nivel" in sys.argv else 35
    n = int(sys.argv[sys.argv.index("--n") + 1]) if "--n" in sys.argv else 300
    d = sk.Dados(sk.DADOS, passivas_novas=True)
    d.nivel = nivel
    casos = [("sem Mira nenhuma (todo golpe acerta, sem pressão nem Guarda)", "tronco", "neutra", False),
             ("jogador mira sempre no Tronco, Guarda neutra", "tronco", "neutra", True),
             ("jogador mira como o indomado, Guarda como o indomado", "ia", "ia", True),
             ("jogador mira 'esperto' (expostas/rompidas, senão Pernas ou Cabeça), Guarda neutra", "esperta", "neutra", True),
             ("jogador mira 'esperto' e guarda a região exposta (ou o Tronco)", "esperta", "esperta", True),
             ("jogador mira sempre no Tronco e guarda sempre o Tronco", "tronco", "tronco", True)]
    print(f"Kits do nível {nivel}, {n} lutas por par (25 pares), jogador × indomado do mesmo nível\n")
    for titulo, m, gd, on in casos:
        w, rod, st, _ = medir(d, m, gd, on, n)
        A, B = st["A"], st["B"]
        print(f"{titulo}\n  vitórias do jogador {w * 100:.1f}% · {rod:.2f} rodadas")
        if on:
            print(f"  jogador: errou a mira {pct(A['errou_mira'], A['ataques'])} dos ataques · acertos com região exposta "
                  f"{pct(A['exposta'], A['acertos'])} · golpe final {pct(A['golpe_final'], A['acertos'])} · rupturas por luta "
                  f"{A['rupturas'] / (n * 25):.2f} · o indomado agiu rompido {B['agiu_rompido'] / (n * 25):.2f} vezes por luta")
            print(f"  Guarda do indomado nos golpes do jogador: certa {pct(A['guarda_certa'], A['acertos'])}, errada "
                  f"{pct(A['guarda_errada'], A['acertos'])} · Guarda do jogador nos golpes do indomado: certa "
                  f"{pct(B['guarda_certa'], B['acertos'])}, errada {pct(B['guarda_errada'], B['acertos'])}")
            print(f"  indomado: errou a mira {pct(B['errou_mira'], B['ataques'])} dos ataques; rupturas dele por luta "
                  f"{B['rupturas'] / (n * 25):.2f}")
        print()
