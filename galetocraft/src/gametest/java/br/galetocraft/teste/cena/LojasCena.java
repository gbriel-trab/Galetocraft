package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import br.galetocraft.client.tela.TelaLoja;
import br.galetocraft.comercio.Comercio;
import br.galetocraft.comercio.DadosComercio;
import br.galetocraft.comercio.DadosComercio.Banca;
import br.galetocraft.comercio.DadosComercio.Lote;
import br.galetocraft.comercio.NomesDeGente;
import br.galetocraft.comercio.Papo;
import br.galetocraft.vila.AcessoVilas;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.Pessoa;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.PovoEntity;
import br.galetocraft.vila.Povos;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * A loja de cada ofício em foto: de dia, em português na janela grande e em inglês na pequena, e de noite, pela janela.
 * GALETO_LOJA=bodega,cordel só essas; GALETO_LOJA_FOTOS=dia,ingles,noite,nomes só esses jeitos. Com GALETO_POVO=estepe são as lojas das vilas
 * desse povo, com alguém dali atendendo.
 */
public final class LojasCena implements CenaNoJogo {
	private static final List<String> SO = pedido("GALETO_LOJA"), FOTOS = pedido("GALETO_LOJA_FOTOS");
	/** O estilo de vila em que cada uma mostra mais coisa. */
	private static final List<String> ESTILOS = List.of("praia", "fazenda", "serra", "rio", "colonia", "sertao");
	private static final @Nullable PovoDoMundo POVO = Povos.de(System.getenv().getOrDefault("GALETO_POVO", ""));

	private static List<String> pedido(String nome) {
		return Arrays.stream(System.getenv().getOrDefault(nome, "").split(",")).filter(s -> !s.isEmpty()).toList();
	}

	@Override
	public void rodar(Palco palco) {
		palco.limpar();
		palco.bando("taturico:12", "axococo:11", "sirenoco:20", "wukoco:30", "renacoco:25");
		palco.fazerNoServidor(p -> {
			p.getInventory().clearContent();
			for (ItemStack i : List.of(new ItemStack(Items.WHEAT, 40), new ItemStack(Items.COD, 12), new ItemStack(Items.IRON_INGOT, 64), new ItemStack(Items.POPPY, 9),
					new ItemStack(Items.CLAY_BALL, 40), new ItemStack(Items.EMERALD, 5), new ItemStack(Items.SALMON, 20), gasta(Items.IRON_PICKAXE, 200), gasta(Items.DIAMOND_SWORD, 300),
					gasta(Items.SHEARS, 40), gasta(Items.BOW, 200)))
				p.getInventory().add(i);
			Papo.guardar(p, 340 - Papo.de(p));
		});
		if (querem("dia"))
			Ponteiro.telaGrande(palco, () -> todas(palco, "pt", false));
		Ponteiro.emIngles(palco, x -> {
			if (querem("ingles"))
				todas(palco, "en", false);
			if (querem("nomes"))
				nomesDeTodos(palco, "en");
		});
		if (querem("nomes"))
			nomesDeTodos(palco, "pt");
		if (querem("noite"))
			todas(palco, "noite", true);
		palco.limpar();
	}

	private static boolean querem(String jeito) {
		return FOTOS.isEmpty() || FOTOS.contains(jeito);
	}

	private static ItemStack gasta(net.minecraft.world.item.Item oque, int quanto) {
		final ItemStack p = new ItemStack(oque);
		p.setDamageValue(Math.min(quanto, p.getMaxDamage() - 1));
		return p;
	}

	private void todas(Palco palco, String jeito, boolean noite) {
		for (Oficio o : Oficio.values()) {
			final int corpo = noite || jeito.equals("en") ? 1 : 0;
			if (o == Oficio.MORADOR)
				continue;
			final Pessoa quem = POVO == null ? deSempre(o, corpo) : dali(POVO, o, corpo);
			final String estilo = POVO == null ? ESTILOS.get(o.ordinal() % ESTILOS.size()) : POVO.id();
			final Banca b = DadosComercio.get().banca(o, estilo, quem.povo());
			if (b == null || !SO.isEmpty() && !SO.contains(o.id()) || noite && b.semHora() && o != Oficio.MASCATE && o != Oficio.REGATAO)
				continue;
			palco.comando("time set " + (noite ? o == Oficio.BOTEQUIM ? 22000 : 21000 : o == Oficio.BOTEQUIM ? 13000 : o == Oficio.CORDEL ? 8000 : 9500));
			palco.fazerNoServidor(p -> Comercio.conversar(p, chamar(p, quem, estilo, b.trocas().isEmpty() ? new BlockPos(9000 + o.ordinal(), 64, 0) : null)));
			if (!palco.esperarAte(100, () -> palco.tela().equals("TelaLoja"))) {
				palco.conferir(false, "a loja abre: " + o.id());
				continue;
			}
			palco.esperar(6);
			palco.fazerNoCliente(mc -> {
				((TelaLoja) mc.screen).testeParada();
				mc.getToastManager().clear();
			});
			final int[] tela = Ponteiro.tela(palco);
			Ponteiro.mover(palco, tela[0] * 0.62, tela[1] * 0.17);
			palco.esperar(2);
			palco.foto(jeito + "_" + String.format(Locale.ROOT, "%02d", o.ordinal()) + "_" + o.id());
			palco.conferirIgual(List.of(), palco.noCliente(mc -> ((TelaLoja) mc.screen).testeCortados()), "nenhum texto cortado: " + jeito + ", " + o.id());
			nomesCabem(palco, o, b, jeito);
			palco.fazerNoCliente(mc -> mc.setScreen(null));
			palco.semNinguem();
		}
	}

	/** As prateleiras de todo povo do mundo, sem foto: basta uma loja aberta para medir os nomes de todas. */
	private static void nomesDeTodos(Palco palco, String jeito) {
		palco.conferirIgual(java.util.Set.of(), br.galetocraft.comercio.DadosComercio.testeFaltam(), "tudo o que as lojas vendem existe no jogo");
		palco.fazerNoServidor(p -> Comercio.conversar(p, chamar(p, deSempre(Oficio.BODEGA, 0), "fazenda", new BlockPos(9000, 64, 0))));
		if (!palco.esperarAte(100, () -> palco.tela().equals("TelaLoja"))) {
			palco.conferir(false, "a loja abre para medir os nomes");
			return;
		}
		for (PovoDoMundo povo : Povos.todos())
			for (Oficio o : Oficio.values()) {
				final Banca b = o == Oficio.MORADOR ? null : DadosComercio.get().banca(o, povo.id(), povo.id());
				if (b != null)
					nomesCabem(palco, o, b, jeito + " " + povo.id());
			}
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.semNinguem();
	}

	/** Todo nome que um dia pode aparecer nesta prateleira cabe nela: são dias demais para olhar foto por foto. */
	private static void nomesCabem(Palco palco, Oficio o, Banca b, String jeito) {
		final int naRegiao = b.daRegiao().values().stream().mapToInt(List::size).max().orElse(0), largura = !b.trocas().isEmpty() ? 64 : b.sempre().size() + naRegiao + b.gira() <= 6 ? 84 : 62;
		final List<Lote> todos = Stream.of(b.sempre().stream(), b.giram().stream(), b.daRegiao().values().stream().flatMap(List::stream)).flatMap(s -> s).map(DadosComercio.Mercadoria::oque)
				.collect(Collectors.toCollection(ArrayList::new));
		Stream.concat(b.trocas().stream(), b.trocasQueGiram().stream()).forEach(t -> {
			todos.add(t.da());
			todos.addAll(t.quer());
		});
		palco.conferirIgual(List.of(), palco.noCliente(mc -> todos.stream().filter(l -> !((TelaLoja) mc.screen).testeCabe(l, largura)).map(Lote::id).distinct().toList()),
				"todo nome cabe na prateleira: " + jeito + ", " + o.id());
	}

	/** Põe alguém deste ofício, da gente de sempre, a três passos do jogador. Sem vila = de passagem. */
	static PovoEntity chamar(ServerPlayer p, Oficio o, int corpo, String estilo, @Nullable BlockPos vila) {
		return chamar(p, deSempre(o, corpo), estilo, vila);
	}

	private static Pessoa deSempre(Oficio o, int corpo) {
		return new Pessoa(o, corpo, "", NomesDeGente.de(o, corpo, 7L * o.ordinal() + corpo));
	}

	/** Alguém deste povo com este ofício: a cada um cabe um corpo diferente. */
	static Pessoa dali(PovoDoMundo povo, Oficio o, int corpo) {
		final List<Pessoa> l = AcessoVilas.gente(povo, o);
		return l.get((o.ordinal() + corpo) % l.size());
	}

	static PovoEntity chamar(ServerPlayer p, Pessoa pessoa, String estilo, @Nullable BlockPos vila) {
		final PovoEntity quem = PovoEntity.TIPO.create((ServerLevel) p.level(), EntitySpawnReason.COMMAND);
		quem.definir(pessoa);
		if (vila != null)
			quem.morar(estilo, vila);
		quem.snapTo(p.getX(), p.getY(), p.getZ() + 3, 180, 0);
		quem.setYBodyRot(180);
		quem.setYHeadRot(180);
		quem.setNoAi(true);
		p.level().addFreshEntity(quem);
		return quem;
	}
}
