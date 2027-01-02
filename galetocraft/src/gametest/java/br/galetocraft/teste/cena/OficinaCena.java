package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import br.galetocraft.dados.Animacoes;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.trabalho.Talento;
import br.galetocraft.trabalho.base.PostoBlock;
import br.galetocraft.trabalho.base.PostosDaBase;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A oficina: os 40 galetos fazendo o serviço de cada um, a carga pulando do bico para o alto da cabeça e os blocos do trabalho de perto.
 * GALETO_OFICINA=gestos,cargas,blocos escolhe a parte (sem nada, todas).
 */
public final class OficinaCena implements CenaNoJogo {
	/** GALETO_ESPECIE=x,y: só estes. */
	private static final List<String> SO = java.util.Arrays.stream(System.getenv().getOrDefault("GALETO_ESPECIE", "").split(",")).filter(s -> !s.isBlank()).toList();
	/** O serviço em que cada um se mostra melhor, de seis em seis por foto. */
	private static final List<Map.Entry<String, Talento>> SERVICOS = java.util.stream.Stream.of(
			Map.entry("castoroco", Talento.OBRA), Map.entry("taturico", Talento.MINA), Map.entry("axococo", Talento.PESCA),
			Map.entry("libeloco", Talento.REGA), Map.entry("vagalo", Talento.ENERGIA), Map.entry("espinhoco", Talento.PLANTIO),
			Map.entry("morcegalo", Talento.CARGA), Map.entry("salambrasa", Talento.FOGO), Map.entry("quartzalo", Talento.MINA),
			Map.entry("carangoco", Talento.LENHA), Map.entry("faiscoco", Talento.ENERGIA), Map.entry("mariposoco", Talento.PLANTIO),
			Map.entry("esporoco", Talento.PLANTIO), Map.entry("cocorion", Talento.LENHA), Map.entry("cocorvolt", Talento.ENERGIA),
			Map.entry("sirenoco", Talento.PESCA), Map.entry("renacoco", Talento.CUIDADO), Map.entry("pirococo", Talento.FOGO),
			Map.entry("cocorrego", Talento.REGA), Map.entry("cocorak", Talento.MINA), Map.entry("frankoco", Talento.CARGA),
			Map.entry("cabacoco", Talento.OBRA), Map.entry("wukoco", Talento.MINA), Map.entry("quetzalcoco", Talento.PLANTIO),
			Map.entry("cisnevao", Talento.CUIDADO), Map.entry("corveu", Talento.CARGA), Map.entry("alectarion", Talento.LENHA), Map.entry("vesperon", Talento.MINA), Map.entry("abissario", Talento.PESCA),
			Map.entry("garnaparte", Talento.OBRA), Map.entry("karakanto", Talento.LENHA), Map.entry("alvorante", Talento.CARGA),
			Map.entry("esporacus", Talento.FOGO), Map.entry("kintsugema", Talento.REGA),
			Map.entry("cinerim", Talento.FOGO), Map.entry("marulino", Talento.REGA), Map.entry("oleana", Talento.PLANTIO),
			Map.entry("dunico", Talento.MINA), Map.entry("ventisco", Talento.LENHA), Map.entry("trovim", Talento.ENERGIA), Map.entry("cisneve", Talento.CUIDADO), Map.entry("corvino", Talento.CARGA),
			Map.entry("tartugalo", Talento.CARGA), Map.entry("polvoco", Talento.OBRA), Map.entry("baiaco", Talento.REGA), Map.entry("martelion", Talento.MINA), Map.entry("morsgard", Talento.LENHA),
			Map.entry("medusiria", Talento.CUIDADO), Map.entry("abissolume", Talento.PESCA), Map.entry("glacibala", Talento.CARGA), Map.entry("orcarrasco", Talento.FOGO), Map.entry("nidharok", Talento.MINA))
			.filter(s -> SO.isEmpty() || SO.contains(s.getKey())).toList();
	private static final Item[] CARGAS = {Items.OAK_LOG, Items.IRON_ORE, Items.CARROT, Items.BRICKS, Items.COD, Items.CHEST, Items.WHEAT, Items.STONE};
	private static final int POR_FOTO = 6, Z = 6;
	/** Os que não cabem no espaço dos outros. */
	private static final java.util.Map<String, Double> ESPACO = java.util.Map.of("nidharok", 8.5, "glacibala", 4.6, "orcarrasco", 4.6, "abissario", 3.4);

	@Override
	public void rodar(Palco palco) {
		final String quais = System.getenv().getOrDefault("GALETO_OFICINA", "gestos,cargas,blocos");
		palco.comando("gamemode spectator @p");
		palco.comando("time set noon");
		palco.comando("weather clear");
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.contexto.getInput().resizeWindow(1600, 900);
		if (quais.contains("gestos"))
			for (int foto = 0; foto * POR_FOTO < SERVICOS.size(); foto++)
				fila(palco, foto, false);
		if (quais.contains("cargas"))
			for (int foto = 0; foto * POR_FOTO < SERVICOS.size(); foto++)
				fila(palco, foto, true);
		palco.semNinguem();
		if (quais.contains("blocos"))
			blocos(palco);
		palco.contexto.getInput().resizeWindow(854, 480);
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
	}

	/** Os nove postos no gramado, com todos os estados: a pedra gasta, a arvorezinha cresce, o cocho enche e três deles acendem. */
	private void blocos(Palco palco) {
		final List<List<BlockState>> fotos = List.of(
				fases(PostosDaBase.PEDREIRA), fases(PostosDaBase.TOCO), fases(PostosDaBase.COCHO),
				List.of(aceso(PostosDaBase.BICA, false), aceso(PostosDaBase.BICA, true), aceso(PostosDaBase.FOLE, false), aceso(PostosDaBase.FOLE, true)),
				List.of(aceso(PostosDaBase.DINAMO, false), aceso(PostosDaBase.DINAMO, true), PostosDaBase.ESTACA.defaultBlockState(), PostosDaBase.PRANCHETA.defaultBlockState()),
				List.of(PostosDaBase.PESQUEIRO.defaultBlockState(), PostosDaBase.PRANCHETA.defaultBlockState(), aceso(PostosDaBase.BICA, true), PostosDaBase.ESTACA.defaultBlockState()));
		palco.comando("tick freeze"); // com o mundo parado, a memória do posto não apaga quem não tem gente trabalhando
		for (int i = 0; i < fotos.size(); i++) {
			final List<BlockState> estes = fotos.get(i);
			palco.fazerNoServidor(p -> por(p.level(), estes, 2));
			Vitrines.olhar(palco, new Vec3(0, Vitrines.CHAO + 0.45, Z), 3.1, 14, 1.2);
			palco.esperar(15);
			palco.foto("blocos_" + i);
			palco.fazerNoServidor(p -> por(p.level(), estes.stream().map(e -> Blocks.AIR.defaultBlockState()).toList(), 2));
		}
		final List<BlockState> todos = List.of(fases(PostosDaBase.PEDREIRA).get(0), fases(PostosDaBase.TOCO).get(3), PostosDaBase.ESTACA.defaultBlockState(),
				aceso(PostosDaBase.BICA, true), aceso(PostosDaBase.FOLE, true), aceso(PostosDaBase.DINAMO, true), PostosDaBase.PESQUEIRO.defaultBlockState(),
				PostosDaBase.PRANCHETA.defaultBlockState(), fases(PostosDaBase.COCHO).get(3));
		palco.fazerNoServidor(p -> por(p.level(), todos, 2));
		for (final String hora : List.of("noon", "midnight")) {
			palco.comando("time set " + hora);
			Vitrines.olhar(palco, new Vec3(0, Vitrines.CHAO + 0.5, Z), 7.2, 0, 1.6);
			palco.esperar(25);
			palco.foto("blocos_todos_" + hora);
		}
		palco.comando("time set noon");
		Vitrines.olhar(palco, new Vec3(0, Vitrines.CHAO + 0.5, Z), 15, 12, 2.2);
		palco.esperar(15);
		palco.foto("blocos_de_longe");
		palco.fazerNoServidor(p -> {
			por(p.level(), todos.stream().map(e -> Blocks.AIR.defaultBlockState()).toList(), 2);
			p.getInventory().clearContent();
			for (int i = 0; i < PostosDaBase.todos().size(); i++)
				p.getInventory().setItem(i, new ItemStack(PostosDaBase.todos().get(i)));
		});
		palco.comando("tick unfreeze");
		palco.comando("gamemode survival @p");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		for (int i = 0; i < 9; i += 4) {
			final int casa = i;
			palco.fazerNoCliente(mc -> mc.player.getInventory().setSelectedSlot(casa));
			palco.esperar(12);
			palco.foto("blocos_na_mao_" + i);
		}
		palco.fazerNoServidor(p -> p.getInventory().clearContent());
	}

	/** Lado a lado, virados para quem olha. */
	private static void por(Level mundo, List<BlockState> estes, int vao) {
		for (int i = 0; i < estes.size(); i++)
			mundo.setBlock(new BlockPos(-(estes.size() - 1) * vao / 2 + i * vao, Vitrines.CHAO, Z), estes.get(i), Block.UPDATE_CLIENTS);
	}

	private static List<BlockState> fases(PostoBlock bloco) {
		return IntStream.range(0, 4).mapToObj(f -> bloco.defaultBlockState().setValue(PostoBlock.FASE, f)).toList();
	}

	private static BlockState aceso(PostoBlock bloco, boolean sim) {
		return bloco.defaultBlockState().setValue(PostoBlock.ACESO, sim);
	}

	/** Seis lado a lado, todos com o golpe caindo no mesmo instante: o golpe de cada clipe é na metade dele. */
	private void fila(Palco palco, int foto, boolean cargas) {
		palco.semNinguem();
		final List<Map.Entry<String, Talento>> estes = SERVICOS.subList(foto * POR_FOTO, Math.min((foto + 1) * POR_FOTO, SERVICOS.size()));
		final double[] vao = new double[estes.size()];
		double largo = 0;
		for (int i = 0; i < estes.size(); i++) {
			vao[i] = foto < 2 && SO.isEmpty() ? 1.85 : ESPACO.getOrDefault(estes.get(i).getKey(), 3.1);
			largo += vao[i];
		}
		final double inteiro = largo;
		final List<Integer> ids = palco.noServidor(p -> {
			final List<Integer> lista = new ArrayList<>();
			double x = -inteiro / 2;
			for (int i = 0; i < estes.size(); i++) {
				x += vao[i] / 2;
				final GaloEntity g = Vitrines.galeto((ServerLevel) p.level(), estes.get(i).getKey(), new Vec3(x, Vitrines.CHAO, Z), 180 + 50, 1);
				lista.add(g.getId());
				x += vao[i] / 2;
			}
			return lista;
		});
		final boolean miudos = foto < 2 && SO.isEmpty();
		final double longe = miudos ? 4.7 : Math.max(5, largo * 0.45);
		Vitrines.olhar(palco, new Vec3(0, Vitrines.CHAO + (miudos ? 0.85 : 1.6), Z), longe, 0, miudos ? 0.9 : 1.1);
		palco.esperar(25);
		final int meio = 12;
		final String nome = (cargas ? "carga_" : "gesto_") + foto;
		for (int t = 0; t <= 34; t++) {
			final int agora = t;
			palco.fazerNoServidor(p -> {
				for (int i = 0; i < estes.size(); i++)
					if (p.level().getEntity(ids.get(i)) instanceof GaloEntity g) {
						final Talento qual = cargas ? Talento.CARGA : estes.get(i).getValue();
						final int metade = Animacoes.de(g.especie()).ticks("trabalho_" + qual.id()) / 2;
						if (agora == meio - metade)
							g.trabalhar(qual);
						if (cargas && agora == meio)
							g.levar(new ItemStack(CARGAS[i % CARGAS.length]));
					}
			});
			if (cargas ? t == 8 || t == 15 || t == 28 : t == 6 || t == 13 || t == 16)
				palco.foto(nome + "_" + t);
			palco.esperar(1);
		}
		if (cargas)
			for (int i = 0; i < estes.size(); i++) {
				final int id = ids.get(i);
				palco.conferir(palco.noCliente(mc -> mc.level.getEntity(id) instanceof GaloEntity g && !g.levando().isEmpty()), estes.get(i).getKey() + " leva a carga à vista de todos");
			}
	}
}
