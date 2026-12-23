package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.casa.AcessoSaudade;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Vozes;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.teste.Ouvido;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.phys.Vec3;

/** As cenas do terreiro ao mesmo tempo: festa com disco tocando, dança com o sol nascendo, dois poleiros em volta da mesma caixa. */
public final class TerreiroJuntoCena implements CenaNoJogo {
	private static final BlockPos UM = new BlockPos(0, -60, 8), DOIS = new BlockPos(7, -60, 8), CAIXA = new BlockPos(3, -60, 3), NA_SALA = new BlockPos(0, -60, -1);
	private static final String[] QUEM = { "taturico:12", "pirococo:20", "axococo:9", "vagalo:10", "faiscoco:8", "quartzalo:7", "cocorvolt:15", "frankoco:30", "quetzalcoco:40", "morcegalo:9" };
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.comando("fill -16 -60 -16 24 -50 24 air");
		palco.bando(QUEM);
		palco.comando("tp @p 0.5 -60 5.5 0 0");
		palco.esperar(5);
		palco.fazerNoServidor(p -> {
			p.setAttached(Plumas.TIPO, Plumas.MESTRES);
			p.setAttached(Moradores.TIPO, Map.of());
			AcessoSaudade.nunca(p);
		});
		palco.conferir(palco.noServidor(p -> PoleiroCena.por(p, UM)), "um poleiro");
		morar(UM, 0, 10);
		palco.conferir(palco.esperarAte(80, () -> corpos(UM).size() == 10), "os dez no terreiro");

		palco.conferir(atrasDaParede() >= 6, "caixa numa sala fechada: dançam do lado do poleiro");
		palco.conferir(cantamDancando() == 0, "o sol nasce no meio da dança: quem dança não para para cantar");
		palco.conferir(festaComDisco(), "o dono volta de uma semana com o disco tocando: a festa acontece");
		palco.conferir(palco.esperarAte(500, () -> dancam(UM) >= 6), "acabou a festa e a música não: voltam a dançar");
		tirarCaixa(CAIXA);

		palco.fazerNoServidor(p -> p.setPos(3.5, -60, 5.5));
		palco.conferir(palco.noServidor(p -> PoleiroCena.por(p, DOIS)), "o segundo poleiro, sete blocos ao lado");
		morar(DOIS, 5, 10);
		palco.conferir(palco.esperarAte(80, () -> corpos(DOIS).size() == 5 && corpos(UM).size() == 5), "cinco em cada um");
		palco.conferirIgual(List.of(), dancamJuntos(), "dois poleiros e uma caixa: ninguém dança dentro do outro");
		palco.conferirIgual(1, festasJuntas(), "um dia fora e dois poleiros: uma festa só");
		palco.conferirIgual(List.of(), dormemJuntos(), "dois poleiros: ninguém dorme dentro do outro");
		palco.comando("setblock 0 -60 8 air");
		palco.comando("setblock 7 -60 8 air");
		palco.comando("time set noon");
	}

	// ---------------------------------------------------------------- as cenas

	/** Quantos dançam com a caixa numa sala fechada, a nove blocos do poleiro. */
	private int atrasDaParede() {
		palco.comando("fill -5 -60 -6 5 -57 3 stone");
		palco.comando("fill -4 -60 -5 4 -58 2 air");
		tocar(NA_SALA);
		palco.esperarAte(500, () -> dancam(UM) == 10);
		final int n = dancam(UM);
		palco.log("parede: dançam " + n);
		tirarCaixa(NA_SALA);
		palco.comando("fill -5 -60 -6 5 -57 3 air");
		palco.conferir(palco.esperarAte(200, () -> guiados(UM) == 0), "acabou a música: ninguém fica preso");
		return n;
	}

	/** Quantos cantos se ouviram dos moradores com o dia nascendo no meio da dança. */
	private long cantamDancando() {
		palco.comando("tp @p 0.5 -60 5.5 0 0");
		tocar(CAIXA);
		palco.esperarAte(500, () -> dancam(UM) == 10);
		palco.esperar(40);
		Ouvido.SONS.clear();
		final Set<String> dancavam = quemDanca();
		Relogio.comandos(palco, "time set 23440");
		palco.esperar(25);
		Relogio.comandos(palco, "time set 0");
		palco.esperar(280);
		dancavam.retainAll(quemDanca());
		// os cantos da fila vêm no tom certinho da espécie (o canto à toa varia um pouco)
		final long n = Ouvido.SONS.stream().filter(s -> s.nome().equals("voz.canto") && dancavam.stream().anyMatch(e -> Vozes.tom(e) == s.tom())).count();
		palco.log("amanhecer: dançaram o tempo todo " + dancavam + ", cantos deles " + n);
		palco.conferir(!dancavam.isEmpty(), "dançavam com o dia nascendo");
		palco.comando("time set noon");
		return n;
	}

	/** O dono volta de oito dias fora, com todo mundo dançando. */
	private boolean festaComDisco() {
		palco.comando("tp @p 0.5 -60 -20 0 10");
		palco.esperar(12);
		tocar(CAIXA);
		palco.fazerNoServidor(p -> AcessoSaudade.longe(p, 8, 0));
		palco.esperar(25);
		palco.esperarAte(400, () -> dancam(UM) >= 6);
		palco.log("a festa espera: dançam " + dancam(UM) + ", devidos " + palco.noServidor(AcessoSaudade::devidos));
		palco.conferir(dancam(UM) >= 6 && palco.noServidor(AcessoSaudade::devidos) == 8, "ele ainda não chegou: dançam, e a festa é devida");
		palco.comando("tp @p 0.5 -60 1.5 0 15");
		final boolean veio = palco.esperarAte(400, () -> palco.noServidor(p -> AcessoSaudade.devidos(p) == 0));
		palco.esperar(12);
		palco.foto("festa_com_disco");
		palco.log("festa com disco: " + veio + " " + palco.noServidor(p -> Moradores.testeCena(casa(p, UM))));
		return veio;
	}

	private List<String> dancamJuntos() {
		palco.comando("tp @p 3.5 -60 -3.5 0 15");
		tocar(CAIXA);
		palco.esperarAte(700, () -> dancam(UM) + dancam(DOIS) == 10);
		palco.log("dois poleiros: dançam " + dancam(UM) + " e " + dancam(DOIS));
		final List<String> r = unsNosOutros(0.6);
		palco.foto("dois_poleiros_dancam");
		tirarCaixa(CAIXA);
		palco.esperarAte(200, () -> guiados(UM) + guiados(DOIS) == 0);
		return r;
	}

	/** Em quantos poleiros houve festa ao mesmo tempo. */
	private int festasJuntas() {
		palco.comando("tp @p 3.5 -60 -20 0 10");
		palco.esperar(12);
		palco.fazerNoServidor(p -> AcessoSaudade.longe(p, 1, 0));
		palco.esperar(25);
		palco.comando("tp @p 3.5 -60 3.5 0 15");
		int mais = 0;
		for (int t = 0; t < 160; t += 2) {
			mais = Math.max(mais, palco.noServidor(p -> (int) Stream.of(UM, DOIS).filter(c -> AcessoSaudade.acontece(casa(p, c))).count()));
			palco.esperar(1);
		}
		palco.log("festas ao mesmo tempo: " + mais);
		palco.esperarAte(300, () -> guiados(UM) + guiados(DOIS) == 0);
		return mais;
	}

	private List<String> dormemJuntos() {
		palco.comando("time set 14000");
		palco.esperarAte(900, () -> palco.noServidor(p -> Stream.of(UM, DOIS).flatMap(c -> Moradores.testeCorpos(casa(p, c)).stream()).allMatch(GaloEntity::isDormindo)));
		palco.comando("time set 23000");
		palco.esperar(5);
		palco.foto("dois_poleiros_dormem");
		return unsNosOutros(0.6);
	}

	// ---------------------------------------------------------------- atalhos

	/** Quem está a menos disto (vezes a soma das larguras) de um morador do outro poleiro. */
	private List<String> unsNosOutros(double folga) {
		final List<String> r = palco.noServidor(p -> {
			final List<String> l = new ArrayList<>();
			for (GaloEntity a : Moradores.testeCorpos(casa(p, UM)))
				for (GaloEntity b : Moradores.testeCorpos(casa(p, DOIS))) {
					final double d = a.position().subtract(b.position()).horizontalDistance(), larguras = a.getBbWidth() + b.getBbWidth();
					if (d < larguras * folga && Math.abs(a.getY() - b.getY()) < 0.3)
						l.add(String.format(Locale.ROOT, "%s e %s a %.2f (larguras %.2f)", a.especie(), b.especie(), d, larguras));
				}
			return l;
		});
		palco.log("uns nos outros: " + r);
		return r;
	}

	private static PoleiroMemoria casa(ServerPlayer p, BlockPos onde) {
		return (PoleiroMemoria) p.level().getBlockEntity(onde);
	}

	private List<GaloEntity> corpos(BlockPos onde) {
		return palco.noServidor(p -> Moradores.testeCorpos(casa(p, onde)));
	}

	private int dancam(BlockPos onde) {
		return palco.noServidor(p -> (int) Moradores.testeCorpos(casa(p, onde)).stream().filter(g -> g.danca() != GaloEntity.SEM_DANCA).count());
	}

	private Set<String> quemDanca() {
		return palco.noServidor(p -> Moradores.testeCorpos(casa(p, UM)).stream().filter(g -> g.danca() != GaloEntity.SEM_DANCA).map(GaloEntity::especie).collect(Collectors.toCollection(TreeSet::new)));
	}

	private int guiados(BlockPos onde) {
		return palco.noServidor(p -> (int) Moradores.testeCorpos(casa(p, onde)).stream().filter(GaloEntity::guiado).count());
	}

	private void morar(BlockPos onde, int de, int ate) {
		palco.conferir(palco.noServidor(p -> {
			final Vec3 era = p.position();
			p.setPos(onde.getX() + 0.5, -60, 5.5);
			boolean todos = true;
			for (int i = de; i < ate; i++)
				todos &= Moradores.atender(p, new Moradores.Morar(onde, EquipeTreinador.de(p).todos().get(i).id(), true));
			p.setPos(era);
			return todos;
		}), "moram ali: " + de + " a " + (ate - 1));
	}

	private void tocar(BlockPos onde) {
		palco.fazerNoServidor(p -> {
			p.level().setBlockAndUpdate(onde, Blocks.JUKEBOX.defaultBlockState());
			((JukeboxBlockEntity) p.level().getBlockEntity(onde)).setTheItem(new ItemStack(Items.MUSIC_DISC_MELLOHI));
		});
	}

	private void tirarCaixa(BlockPos onde) {
		palco.fazerNoServidor(p -> {
			((JukeboxBlockEntity) p.level().getBlockEntity(onde)).clearContent();
			p.level().setBlockAndUpdate(onde, Blocks.AIR.defaultBlockState());
		});
	}
}
