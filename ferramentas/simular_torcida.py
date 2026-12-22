"""Simula a Torcida do Terreiro (03/12) para calibrar os números antes de pôr no jogo.

Regras (versão 2, depois da 1ª medição: a corda única ficava sempre no meio e nunca enchia):
  - cada galista tem a SUA torcida (0..PONTA). O indomado não tem torcida (é bicho do mato);
  - enche com espetáculo do próprio bando: golpe inédito nesta Rinha, super eficaz, golpe forte (≥ 35% do Vigor do
    alvo), esquiva, estado aplicado, bravura (acertar com pouco Vigor), nocaute; e perder um galeto dá o empurrão do
    azarão;
  - a torcida do jogador acompanha o galista de uma Rinha para outra (só esvazia quando é usada);
  - cheia, acende o EMBALO: o jogador escolhe o golpe; ele age primeiro, causa +50% e não pode ser esquivado.
    O Mestre usa assim que enche.

Versão 3 testada e descartada (MENU=1): três gritos (Pra cima!, Vaia!, Respira!) não renderam mais que o Embalo
sozinho (64,3% × 65,4% contra indomado): ficou o Embalo, que é o que está no jogo (rinha/Torcida.java).

Mede: Rinhas contra indomado seguidas (a torcida passando de uma para outra) e treinos 3×3 com Mestre.
Uso: python -I -X utf8 ferramentas/simular_torcida.py [--nivel N] [--n LUTAS] [CHAVE=valor ...]
"""
import random
import statistics
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import simular_kits as sk  # noqa: E402

PADRAO = dict(INEDITO=15, SUPER=10, FORTE=10, FORTE_FRACAO=0.35, ESQUIVA=8, ESTADO=8, BRAVURA=10, BRAVURA_FRACAO=0.3,
              NOCAUTE=10, PERDEU=50, PONTA=100, EMBALO_DANO=0.5, GUARDA_EMBALO=1, MENU=0, VAIA=50)


class Torcida:
    """A torcida de um lado: valor, se o Embalo está aceso e quantas vezes foi usado."""

    def __init__(self, valor=0):
        self.valor, self.aceso, self.usos = valor, False, 0


class RT(sk.Rinha):
    def __init__(self, d, cfg, torcidas):
        super().__init__(d)
        self.cfg, self.tor = cfg, torcidas  # {"A": Torcida|None, "B": Torcida|None}
        self.vistos = {"A": set(), "B": set()}

    def empurrar(self, lado, n):
        t = self.tor.get(lado)
        if t is None or t.aceso or n <= 0:
            return
        t.valor = min(self.cfg["PONTA"], t.valor + n)
        if t.valor >= self.cfg["PONTA"]:
            t.aceso = True

    def outro(self, lado):
        return "B" if lado == "A" else "A"

    def evento(self, tipo, quem, valor=0):
        c = self.cfg
        if tipo == "esquiva":
            self.empurrar(quem.lado, c["ESQUIVA"])
        elif tipo == "estado":
            self.empurrar(self.outro(quem.lado), c["ESTADO"])
        elif tipo == "acerto":
            total, mult, alvo = valor
            n = (c["SUPER"] if mult >= 2 else 0) + (c["FORTE"] if total >= c["FORTE_FRACAO"] * alvo.hpmax else 0)
            n += c["BRAVURA"] if quem.hp <= c["BRAVURA_FRACAO"] * quem.hpmax else 0
            n += c["NOCAUTE"] if alvo.hp <= 0 else 0
            self.empurrar(quem.lado, n)

    def extra_dano(self, u, g):
        return 1 + self.cfg["EMBALO_DANO"] if getattr(u, "embalo_agora", False) else 1.0

    def pode_esquivar(self, u):
        return not getattr(u, "embalo_agora", False)

    def executar(self, u, a, g):
        antes = g["id"] in u.usou
        super().executar(u, a, g)
        if getattr(u, "embalo_agora", False):
            u.embalo_agora = False
        if g["id"] != "concentracao" and not antes and g["id"] in u.usou and g["id"] not in self.vistos[u.lado]:
            self.vistos[u.lado].add(g["id"])
            self.empurrar(u.lado, self.cfg["INEDITO"])

    def escolher(self, u, a):
        g = escolher_ia(u) if u.escolha == "ia" else super().escolher(u, a)
        if u.variado and g.get("poder"):
            melhor = self.esperado(g, u, a)
            for x in u.golpes:
                if x["id"] not in self.vistos[u.lado] and (x["energia"] or 0) <= u.en and self.esperado(x, u, a) >= 0.8 * melhor:
                    g = x
                    break
        # Grito da torcida (cheia): Pra cima! (golpe embalado), Vaia! (o próximo golpe do adversário causa metade) ou
        # Respira! (fôlego cheio e sem estado). O Mestre escolhe por uma regra simples; o jogador guarda para a hora certa.
        t = self.tor.get(u.lado)
        u.embalo_agora = False
        if not (t and t.aceso):
            return g
        ataque = bool(g.get("poder")) and g["categoria"] in ("fisico", "magico")
        derruba = ataque and self.esperado(g, u, a) * (1 + self.cfg["EMBALO_DANO"]) >= a.hp
        grito = None
        if self.cfg["MENU"]:
            if u.hp < 0.4 * u.hpmax and a.hp > 0.3 * a.hpmax:
                grito = "vaia"
            elif (u.en < 40 or u.est) and not derruba:
                grito = "respira"
            elif derruba or u.escolha == "ia" or not self.cfg["GUARDA_EMBALO"]:
                grito = "pra_cima" if ataque else None
        elif ataque and (u.escolha == "ia" or not self.cfg["GUARDA_EMBALO"] or derruba or u.hp < 0.35 * u.hpmax):
            grito = "pra_cima"
        if grito is None:
            return g
        t.valor, t.aceso, t.usos = 0, False, t.usos + 1
        if grito == "pra_cima":
            u.embalo_agora = True
        elif grito == "vaia":
            a.enfraq = max(a.enfraq, int(self.cfg["VAIA"]))
        else:
            u.en, u.est = 100, None
            g = self.escolher_sem_grito(u, a)
        return g

    def escolher_sem_grito(self, u, a):
        return escolher_ia(u) if u.escolha == "ia" else sk.Rinha.escolher(self, u, a)


def escolher_ia(u):
    dano, cura = [], None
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
        return {"id": "concentracao", "energia": 0, "categoria": "suporte", "poder": None}
    return random.choice(dano)


def novo(d, especie, lado, escolha, variado):
    c = sk.C(d, especie, "ataque")
    c.lado, c.escolha, c.variado, c.embalo_agora = lado, escolha, variado, False
    return c


def rinha(d, time_a, time_b, cfg, tor, variado=False):
    """Devolve (A venceu, rodadas, quem perdeu o 1º galeto)."""
    r = RT(d, cfg, tor)
    a = [novo(d, e, "A", "greedy", variado) for e in time_a]
    b = [novo(d, e, "B", "ia", False) for e in time_b]
    x, y, rodadas, primeiro = a.pop(0), b.pop(0), 0, None
    while rodadas < 60:
        rodadas += 1
        gx, gy = r.escolher(x, y), r.escolher(y, x)
        px, py = r.prioridade(gx) or x.embalo_agora, r.prioridade(gy) or y.embalo_agora
        vx, vy = x.atr("velocidade"), y.atr("velocidade")
        xp = px if px != py else (vx > vy or (vx == vy and random.random() < 0.5))
        for u, v, g in ([(x, y, gx), (y, x, gy)] if xp else [(y, x, gy), (x, y, gx)]):
            r.executar(u, v, g)
            r.chama(v)
            r.chama(u)
        r.fim((x, y))
        for c in (x, y):
            if c.hp <= 0:
                primeiro = primeiro or c.lado
                r.empurrar(c.lado, cfg["PERDEU"])
        if x.hp <= 0:
            if not a:
                return False, rodadas, primeiro
            x = a.pop(0)
        if y.hp <= 0:
            if not b:
                return True, rodadas, primeiro
            y = b.pop(0)
    return x.hp > 0, rodadas, primeiro


def indomados(d, cfg, ligada, n, variado=False, seguidas=10):
    """n sequências de `seguidas` Rinhas contra indomado, com a torcida do jogador passando de uma para outra."""
    vit, usos, total = 0, 0, 0
    for _ in range(n):
        t = Torcida()
        for _ in range(seguidas):
            w, _, _ = rinha(d, [random.choice(sk.ESPECIES)], [random.choice(sk.ESPECIES)], cfg,
                            {"A": t if ligada else None, "B": None}, variado)
            vit += w
            total += 1
        usos += t.usos
    return dict(vit=vit / total, por_rinha=usos / total)


def mestres(d, cfg, ligada, n, variado=False):
    vit, rod, ua, ub, virou, perdeu1 = 0, [], [], [], 0, 0
    for _ in range(n):
        ta, tb = Torcida(), Torcida()
        w, k, prim = rinha(d, random.sample(sk.ESPECIES, 3), random.sample(sk.ESPECIES, 3), cfg,
                           {"A": ta if ligada else None, "B": tb if ligada else None}, variado)
        vit += w
        rod.append(k)
        ua.append(ta.usos)
        ub.append(tb.usos)
        if prim:
            perdeu1 += 1
            virou += (prim == "A" and w) or (prim == "B" and not w)
    return dict(vit=vit / n, rod=statistics.mean(rod), ua=statistics.mean(ua), ub=statistics.mean(ub),
                virada=virou / max(1, perdeu1))


if __name__ == "__main__":
    random.seed(12)
    nivel = int(sys.argv[sys.argv.index("--nivel") + 1]) if "--nivel" in sys.argv else 35
    n = int(sys.argv[sys.argv.index("--n") + 1]) if "--n" in sys.argv else 300
    d = sk.Dados(sk.DADOS, passivas_novas=True)
    d.nivel = nivel
    cfg = dict(PADRAO)
    for arg in sys.argv[1:]:
        if "=" in arg:
            k, v = arg.split("=")
            cfg[k] = float(v)
    print(f"Kits do nível {nivel}; números: {cfg}\n")
    print(f"Contra indomados ({n} sequências de 10 Rinhas, a torcida do jogador passando de uma para outra):")
    for nome, lig, var in (("sem Torcida", False, False), ("com Torcida", True, False), ("com Torcida, variando os golpes", True, True)):
        m = indomados(d, cfg, lig, n, var)
        print(f"  {nome:<36} vitórias {m['vit'] * 100:5.1f}% · Embalos usados por Rinha {m['por_rinha']:.2f}"
              + (f" (1 a cada {1 / m['por_rinha']:.1f} Rinhas)" if m['por_rinha'] else ""))
    print(f"\nTreino 3×3 com Mestre ({n * 10} Rinhas, bandos sorteados):")
    for nome, lig, var in (("sem Torcida", False, False), ("com Torcida", True, False), ("com Torcida, variando os golpes", True, True)):
        m = mestres(d, cfg, lig, n * 10, var)
        print(f"  {nome:<36} vitórias {m['vit'] * 100:5.1f}% · {m['rod']:5.2f} rodadas · Embalos jogador {m['ua']:.2f}, "
              f"Mestre {m['ub']:.2f} · virada (quem perdeu o 1º galeto venceu) {m['virada'] * 100:4.1f}%")
