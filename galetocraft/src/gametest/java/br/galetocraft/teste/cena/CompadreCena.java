package br.galetocraft.teste.cena;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import br.galetocraft.captura.Descobertas;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.client.Opcoes;
import br.galetocraft.client.mapa.Mapa;
import br.galetocraft.client.tela.AcessoTelas;
import br.galetocraft.client.tela.TelaGaletario;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.desafio.Escada;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mapa.Lugares.Lugar;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.meta.Caderneta;
import br.galetocraft.meta.Caderneta.Meta;
import br.galetocraft.meta.Caminhos.Que;
import br.galetocraft.meta.Proximo;
import br.galetocraft.trabalho.companheiro.Dupla;
import br.galetocraft.vila.AcessoVilas;
import net.minecraft.network.chat.Component;

/** "E agora, compadre?": o que o primeiro galeto do Bando aponta na primeira página do Galetário, os três carimbos e o caminho. */
public final class CompadreCena implements CenaNoJogo {
	private static final List<String> SO = List.of(System.getenv().getOrDefault("GALETO_COMPADRE", "").split(","));
	private static final List<Lugar> DE_FORA = new CopyOnWriteArrayList<>();
	private static boolean ligada;

	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		if (!ligada) {
			ligada = true;
			Lugares.fonte((p, saida) -> DE_FORA.forEach(saida));
		}
		palco.limpar();
		parte("passos", this::passos);
		limpo();
	}

	private void parte(String nome, Runnable acao) {
		if (!SO.get(0).isEmpty() && !SO.contains(nome))
			return;
		palco.log("---- " + nome);
		limpo();
		acao.run();
	}

	/** Como no primeiro dia: sem galeto, sem metas, sem plumas. */
	private void limpo() {
		DE_FORA.clear();
		palco.fazerNoCliente(mc -> {
			mc.setScreen(null);
			Opcoes.compadre(true);
		});
		palco.fazerNoServidor(p -> {
			Palco.galetos(p).forEach(GaloEntity::discard);
			EquipeTreinador.gravar(p, EquipeTreinador.VAZIA);
			p.removeAttached(Plumas.TIPO);
			p.removeAttached(Descobertas.TIPO);
			p.removeAttached(Dupla.PEDIDOS);
			Escada.testePor(p, 0, 0);
			AcessoVilas.achou(p, null);
		});
		palco.comando("advancement revoke @p everything");
		palco.esperar(5);
		palco.fazerNoCliente(mc -> AcessoTelas.compadreEsquece());
	}

	private void marcar(Meta m) {
		palco.fazerNoServidor(p -> Caderneta.marcar(p, m));
	}

	private void plumas(int n) {
		palco.fazerNoServidor(p -> p.setAttached(Plumas.TIPO, Plumas.MESTRES.subList(0, n)));
	}

	private void lugar(String tipo, int dx, int dz, String nome) {
		palco.fazerNoServidor(p -> DE_FORA.add(new Lugar(tipo, p.level().dimension(), p.blockPosition().offset(dx, 0, dz), Component.literal(nome))));
		palco.conferir(palco.esperarAte(200, () -> palco.noCliente(mc -> Mapa.lugares().stream().anyMatch(l -> l.nome().getString().equals(nome)))), "o mapa fica sabendo: " + tipo);
	}

	private void sabe(Que que, String especie, String terra, String quem, String nome, int dx, int dz) {
		palco.fazerNoCliente(mc -> AcessoTelas.compadreSabe(que, especie, terra, quem, nome, dx, dz));
	}

	/** Todos capturados, menos estes, que ela só encontrou, e a Lenda. */
	private void conhece(String... soEncontrou) {
		final Map<String, Descobertas.Registro> m = new HashMap<>();
		for (Especie e : DadosGaletocraft.get().especies())
			if (!Regras.lendario(e.raridade()))
				m.put(e.id(), new Descobertas.Registro(!List.of(soEncontrou).contains(e.id()), List.of(), List.of()));
		palco.fazerNoServidor(p -> p.setAttached(Descobertas.TIPO, new Descobertas(m, Map.of())));
	}

	private Proximo aponta() {
		return palco.noCliente(mc -> mc.screen instanceof TelaGaletario t ? t.testeCompadre() : null);
	}

	private void abrir() {
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaGaletario(0)));
		Ponteiro.mover(palco, 2, 2);
		palco.esperar(3);
	}

	private void tocar(String botao) {
		Ponteiro.clicar(palco, palco.noCliente(mc -> ((TelaGaletario) mc.screen).testeToque(botao)));
		palco.esperar(3);
	}

	private void ve(String nome, Proximo qual) {
		abrir();
		palco.conferir(palco.esperarAte(60, () -> aponta() == qual), nome + ": ele aponta " + qual + ", e apontava " + aponta());
		palco.fazerNoCliente(mc -> mc.getToastManager().clear());
		palco.esperar(8);
		palco.foto(nome);
	}

	private void passos() {
		ve("00_inicial", Proximo.INICIAL);
		marcar(Meta.INICIAL);
		palco.bando("taturico:12");
		ve("01_rinha", Proximo.RINHA);
		RinhaNoPalco.indomado(palco, "axococo:14", 6, 9);
		palco.esperar(30);
		ve("02_rinha_do_mato", Proximo.RINHA);
		palco.fazerNoServidor(p -> Palco.galetos(p).forEach(GaloEntity::discard));
		marcar(Meta.RINHA);
		ve("03_ajuda", Proximo.AJUDA);
		palco.fazerNoServidor(p -> p.setAttached(Dupla.PEDIDOS, Map.of("mina", 1)));
		ve("04_bando_sem_ninguem", Proximo.BANDO);
		palco.fazerNoServidor(p -> {
			final EquipeTreinador eq = EquipeTreinador.de(p);
			EquipeTreinador.gravar(p, new EquipeTreinador(eq.equipe(), List.of(Palco.galeto("axococo:12", p.getRandom())), true, true));
		});
		palco.esperar(5);
		ve("05_bando_do_plantel", Proximo.BANDO);
		palco.bando("castoroco:12", "axococo:12", "pirococo:12");
		ve("06_poleiro", Proximo.POLEIRO);
		marcar(Meta.POLEIRO);
		sabe(Que.VILA, "", "nilo", "", "Porto dos Juncos", 300, -120);
		ve("07_vila", Proximo.VILA);
		palco.fazerNoServidor(p -> AcessoVilas.achou(p, p.blockPosition().offset(900, 0, 40)));
		palco.bando("libeloco:12", "axococo:12", "pirococo:12", "cocorrego:12", "esporoco:12");
		ve("08_mestre_procura", Proximo.MESTRE);
		sabe(Que.MESTRE, "", "beira_mar", "mare", "", -500, 200);
		ve("09_mestre", Proximo.MESTRE);
		lugar("mestre", 85, -85, "Fogueira");
		ve("10_fogueira", Proximo.MESTRE);
		DE_FORA.clear();
		plumas(6);
		sabe(Que.MESTRE, "", "campo", "terreiro", "", -500, 200);
		palco.bando("frankoco:42", "axococo:12", "pirococo:12", "cocorrego:12", "esporoco:12");
		ve("11_plumas", Proximo.PLUMAS);
		plumas(7);
		ve("12_noite", Proximo.NOITE);
		marcar(Meta.NOITE);
		palco.bando("cocorak:52", "axococo:12", "pirococo:12", "cocorrego:12", "esporoco:12");
		sabe(Que.DONO, "", "mata", "vagalo", "", 700, 200);
		ve("13_dono", Proximo.DONO);
		palco.bando("wukoco:42", "axococo:12", "pirococo:12", "cocorrego:12", "esporoco:12");
		ve("14_galetario_ninguem", Proximo.GALETARIO);
		conhece("renacoco", "cabacoco", "sirenoco");
		sabe(Que.ESPECIE, "renacoco", "brasa", "renacoco", "", 700, 200);
		sabe(Que.ESPECIE, "cabacoco", "mata", "cabacoco", "", 700, 200);
		sabe(Que.ESPECIE, "sirenoco", "beira_mar", "sirenoco", "", 700, 200);
		ve("15_galetario", Proximo.GALETARIO);
		conhece();
		ve("16_escada", Proximo.ESCADA);
		palco.fazerNoServidor(p -> Escada.testePor(p, 30, 30));
		ve("17_lenda", Proximo.LENDA);
		conhece("sirenoco");
		sabe(Que.POVO, "", "andes", "", "Alto do Tear", 800, -300);
		sabe(Que.ESPECIE, "sirenoco", "beira_mar", "sirenoco", "", 700, 200);
		abrir();
		for (String v : List.of("passear", "passear", "passear", "cuidar", "cuidar", "cuidar", "lutar", "lutar")) {
			tocar("carimbo_" + v);
			Ponteiro.mover(palco, 2, 2);
			palco.esperar(6);
			palco.foto("20_" + v + "_" + aponta());
		}
	}
}
