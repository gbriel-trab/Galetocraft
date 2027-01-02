package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.google.gson.JsonArray;

import br.galetocraft.captura.CapturaPena;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.NivelNaMira;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.rinha.AcessoRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import br.galetocraft.texto.Textos;

/**
 * A turma do mato que topa a briga junto: a mira diz de quantos ela é, os outros esperam atrás, entra um de cada vez, a Pena só serve
 * no último, cada vencido paga, e quem sobra volta à vida dele quando a pessoa foge.
 */
public final class TurmaNaRinhaCena implements CenaNoJogo {
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		vence();
		captura();
		foge();
		poucos();
		palco.fazerNoServidor(p -> CapturaPena.sorteDoTeste = null);
		palco.limpar();
	}

	/** Três Taturicos a uns passos uns dos outros, na mesma turma. O primeiro é o chefe. */
	private List<UUID> turma(int nivel) {
		palco.limpar();
		final List<UUID> l = new ArrayList<>();
		l.add(RinhaNoPalco.indomado(palco, "taturico:" + nivel, 0.5, 10.5));
		l.add(RinhaNoPalco.indomado(palco, "taturico:" + (nivel - 1), 5.5, 12.5));
		l.add(RinhaNoPalco.indomado(palco, "taturico:" + (nivel - 2), -4.5, 12.5));
		palco.fazerNoServidor(p -> l.forEach(id -> {
			final GaloEntity g = RinhaNoPalco.achar(p, id);
			g.entrarNaTurma(l.getFirst());
			g.setNoAi(true);
		}));
		palco.esperar(25);
		return l;
	}

	private List<Integer> vigorDeles() {
		return palco.noCliente(mc -> {
			final List<Integer> l = new ArrayList<>();
			if (mc.screen instanceof TelaRinha t) {
				final JsonArray a = t.estado().getAsJsonArray("equipeAdv");
				a.forEach(e -> l.add(e.getAsJsonObject().get("hp").getAsInt()));
			}
			return l;
		});
	}

	private String corpos(List<UUID> quem) {
		return palco.noServidor(p -> quem.stream().map(id -> RinhaNoPalco.achar(p, id)).map(g -> g == null ? "foi" : g.emRinha() ? "na briga" : g.papel() == Papel.MATO ? "solto" : g.papel().name()).toList().toString());
	}

	private boolean abrir(UUID alvo) {
		return RinhaNoPalco.lancar(palco, alvo) || RinhaNoPalco.lancar(palco, alvo) || RinhaNoPalco.lancar(palco, alvo);
	}

	private boolean abriu(UUID alvo, String oQue) {
		final boolean sim = abrir(alvo);
		palco.conferir(sim, oQue);
		return sim;
	}

	private void vence() {
		palco.bando("cocorrego:20", "esporoco:20", "trovim:18");
		final List<UUID> t = turma(20);
		RinhaNoPalco.mirar(palco, t.getFirst(), 6);
		palco.esperar(25);
		final String rotulo = palco.noCliente(mc -> NivelNaMira.alvo() == null ? "" : NivelNaMira.rotulo(NivelNaMira.alvo()).getString());
		palco.conferir(rotulo.endsWith(Textos.s("mira.turma", "", 3)), "a mira diz de quantos é a turma: " + rotulo);
		palco.foto("1_na_mira");
		final long antes = palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().mapToLong(g -> g.individuo().xp()).sum());
		if (!abriu(t.getFirst(), "a Rinha contra a turma abre"))
			return;
		palco.conferirIgual(3, vigorDeles().size(), "com os três do lado de lá");
		palco.conferirIgual("[na briga, na briga, na briga]", corpos(t), "e os três parados ali");
		final double perto = palco.noServidor(p -> t.stream().skip(1).mapToDouble(id -> RinhaNoPalco.achar(p, id).distanceTo(RinhaNoPalco.achar(p, t.getFirst()))).max().orElse(99));
		palco.conferir(perto < 5, "os que esperam ficam logo atrás: a " + Math.round(perto * 10) / 10.0 + " blocos");
		RinhaNoPalco.vez(palco);
		palco.foto("2_comeca");
		palco.conferir(palco.noServidor(AcessoRinha::penasNegadas), "a Pena não serve com os outros de pé");
		int vivos = 3;
		for (int rodada = 0; rodada < 30 && RinhaNoPalco.vez(palco); rodada++) {
			final int agora = (int) vigorDeles().stream().filter(h -> h > 0).count();
			if (agora < vivos) {
				vivos = agora;
				palco.conferirIgual(vivos, corpos(t).split("na briga", -1).length - 1, "caiu um, sobram na briga"); // os dois que esperam estão à mesma distância: entra qualquer um
				palco.foto("3_sobram_" + vivos);
				if (vivos == 1)
					palco.conferir(!palco.noServidor(AcessoRinha::penasNegadas), "no último, a Pena já serve");
			}
			palco.fazerNoServidor(AcessoRinha::semForcas);
			RinhaNoPalco.agir(palco);
		}
		palco.conferir(palco.noServidor(p -> AcessoRinha.venceu()), "vence os três");
		palco.esperar(80);
		palco.foto("4_acabou");
		final long ganhou = palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().mapToLong(g -> g.individuo().xp()).sum()) - antes;
		final long um = br.galetocraft.rinha.XpBando.vitoria(br.galetocraft.dados.DadosGaletocraft.get().especie("taturico"), 20, 20);
		palco.conferir(ganhou > 3.5 * um, "e cada um dos três paga XP: " + ganhou + ", contra " + um + " de um só");
		palco.esperarAte(400, () -> !corpos(t).contains("na briga")); // a cena do vencido, até ele se levantar e ir embora
		palco.conferir(!corpos(t).contains("na briga"), "não sobra ninguém preso na briga: " + corpos(t));
	}

	/** Derruba dois e captura o terceiro. */
	private void captura() {
		palco.bando("cocorrego:20", "esporoco:20", "trovim:18");
		palco.fazerNoServidor(p -> CapturaPena.sorteDoTeste = chance -> true);
		palco.comando("give @p galetocraft:pena_captura");
		final List<UUID> t = turma(20);
		if (!abriu(t.getFirst(), "a Rinha abre de novo"))
			return;
		final int eram = palco.noServidor(p -> EquipeTreinador.de(p).equipe().size());
		for (int rodada = 0; rodada < 30 && RinhaNoPalco.vez(palco); rodada++) {
			if (vigorDeles().stream().filter(h -> h > 0).count() == 1) {
				palco.foto("5_captura");
				palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("captura", 0));
				palco.esperar(6);
				continue;
			}
			palco.fazerNoServidor(AcessoRinha::semForcas);
			RinhaNoPalco.agir(palco);
		}
		palco.esperar(40);
		palco.conferirIgual(eram + 1, palco.noServidor(p -> EquipeTreinador.de(p).equipe().size()), "o último da turma entra no Bando");
		palco.conferirIgual("[foi, foi, foi]", corpos(t), "e não sobra ninguém");
	}

	/** Quem foge deixa a turma livre, no lugar em que estava. */
	private void foge() {
		palco.bando("cocorrego:20", "esporoco:20", "trovim:18");
		final List<UUID> t = turma(20);
		if (!abriu(t.get(1), "dá para desafiar qualquer um da turma"))
			return;
		RinhaNoPalco.vez(palco);
		palco.fazerNoCliente(mc -> ((TelaRinha) mc.screen).enviar("fugir", 0));
		palco.esperarAte(300, () -> palco.noServidor(p -> !GerenciadorRinhas.emRinha(p)));
		palco.esperar(20);
		palco.conferirIgual("[solto, solto, solto]", corpos(t), "fugiu: os três continuam no mato");
		palco.conferir(palco.noServidor(p -> t.stream().noneMatch(id -> RinhaNoPalco.achar(p, id).isInvulnerable())), "e livres de verdade");
	}

	/** Nunca entram mais do que a pessoa leva, e quem está começando luta contra um só. */
	private void poucos() {
		palco.bando("cocorrego:20", "esporoco:20");
		if (abriu(turma(20).getFirst(), "com dois galetos"))
			palco.conferirIgual(2, vigorDeles().size(), "vêm dois");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, br.galetocraft.rinha.EventosRinha.Fim.FUGA));
		palco.esperar(20);
		palco.bando("cocorrego:20", "esporoco:6", "trovim:6");
		palco.fazerNoServidor(p -> EquipeTreinador.de(p).equipe().getFirst().individuo().definirNivel(8));
		if (abriu(turma(8).getFirst(), "abaixo do nível 10"))
			palco.conferirIgual(1, vigorDeles().size(), "vem um só");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, br.galetocraft.rinha.EventosRinha.Fim.FUGA));
		palco.esperar(20);
	}
}
