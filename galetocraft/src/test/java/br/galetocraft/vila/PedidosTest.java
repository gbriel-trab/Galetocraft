package br.galetocraft.vila;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Stream;

import br.galetocraft.MinecraftLigado;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.dados.Regras;
import br.galetocraft.foto.PanoBlock;
import br.galetocraft.galo.Individuo;
import br.galetocraft.galo.Peso;
import br.galetocraft.texto.Textos;
import br.galetocraft.texto.Textos.Lingua;
import br.galetocraft.trabalho.Talentos;
import br.galetocraft.vila.Anotados.Anotado;
import br.galetocraft.vila.Pedido.Carta;
import br.galetocraft.vila.Pedido.Tipo;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** O quadro de pedidos: o que ele pode pedir em cada vila, quanto paga e o que fica anotado. */
@ExtendWith(MinecraftLigado.class)
class PedidosTest {
	private static final List<String> TAMANHOS = List.of("sitio", "vila", "cidade");
	/** Do meio do largo até a beira dele. */
	private static final Map<String, int[]> METADE = Map.of("sitio", new int[] { 13, 13 }, "vila", new int[] { 19, 19 }, "cidade", new int[] { 28, 24 });
	/** Por onde as ruas e as casas entram no largo, contado do meio dele: igual em todo povo. */
	private static final Map<String, List<int[]>> PASSAGENS = Map.of("sitio", List.of(new int[] { 0, -13 }, new int[] { -13, -7 }, new int[] { 13, -7 }, new int[] { -13, 7 }, new int[] { 13, 7 }, new int[] { 0, 13 }),
			"vila", List.of(new int[] { -13, -19 }, new int[] { -2, -19 }, new int[] { 11, -19 }, new int[] { -19, 0 }, new int[] { 19, 0 }, new int[] { -13, 19 }, new int[] { -2, 19 }, new int[] { 11, 19 }),
			"cidade", List.of(new int[] { -22, -24 }, new int[] { -9, -24 }, new int[] { 10, -24 }, new int[] { 24, -24 }, new int[] { -28, 0 }, new int[] { 28, 0 }, new int[] { -22, 24 }, new int[] { 24, 24 }));
	private static final GlobalPos AQUI = GlobalPos.of(Level.OVERWORLD, new BlockPos(10, 64, -30)), ALI = GlobalPos.of(Level.OVERWORLD, new BlockPos(900, 70, 40));

	private static List<String> moram(String estilo, String tamanho, long semente) {
		final int desenhados = tamanho.equals("sitio") ? 2 : 3;
		return Stream.concat(GaletosDaVila.completar(List.of(), semente, desenhados, DadosDaVila.galetos(tamanho, true, desenhados), DadosDaVila.galetos(estilo), true).stream(),
				GaletosDaVila.completar(List.of(), semente * 31 + 5, 2, DadosDaVila.galetos(tamanho, false, 2), DadosDaVila.galetos(estilo), false).stream()).map(Guardado::especie).toList();
	}

	@Test
	void cadaCoisaTemPedidoTextosEDesenho() {
		final Path recursos = Path.of("src/main/resources/assets/galetocraft");
		assertEquals(EnumSet.allOf(Coisa.class), EnumSet.copyOf(Pedido.todos().stream().map(Pedido::coisa).toList()));
		for (Coisa c : Coisa.values()) {
			for (Lingua l : Lingua.values())
				for (String fim : List.of("", ".fala", ".obrigado"))
					assertTrue(l.textos().containsKey("galetocraft.pedido." + c.id() + fim), l + " " + c.id() + fim);
			for (String fim : List.of("", "_feito")) {
				assertTrue(Files.exists(recursos.resolve("models/block/pedidos/" + c.id() + fim + ".json")), c.id() + fim);
				assertTrue(Files.exists(recursos.resolve("items/pedidos/" + c.id() + fim + ".json")), c.id() + fim);
			}
		}
		for (Pedido p : Pedido.todos()) {
			assertEquals(p.tipo() == Tipo.ELEMENTO, p.elemento() != null, p.coisa().id());
			assertEquals(p.tipo() == Tipo.PESO, p.ate() > 0, p.coisa().id());
			assertTrue(p.vezes() >= 1 && p.vezes() <= 8, p.coisa().id());
		}
		assertTrue(Pedido.todos().size() >= 18, "a ficha aprovada pede pelo menos 18");
	}

	/** Vinte, trinta ou cinquenta Grãos, e no máximo 150 por dia. */
	@Test
	void osPremiosSaoOsAprovados() {
		for (Pedido p : Pedido.todos())
			for (int nivel = 1; nivel <= 2; nivel++)
				assertTrue(Set.of(20, 30, 50).contains(p.paga(nivel)), p.coisa().id() + " paga " + p.paga(nivel));
		assertEquals(3, Pedido.POR_DIA);
		assertEquals(3, Pedido.GUARDA);
		assertTrue(Pedido.PEGA_POR_DIA * Pedido.todos().stream().mapToInt(p -> p.paga(2)).max().orElseThrow() <= 150);
	}

	/** Quem serve para um pedido sempre o termina: pelo elemento, pelo peso ou pelo canto, ninguém precisa saber o trabalho. */
	@Test
	void quemServeTermina() {
		for (Pedido p : Pedido.todos())
			for (Especie e : DadosGaletocraft.get().especies())
				for (int nivel = 1; nivel <= 2; nivel++)
					if (p.serve(e.id(), nivel))
						assertTrue(FazPedido.passo(p, Talentos.nivel(e.id(), p.gesto())) > 0, e.id() + " nunca termina " + p.coisa().id());
	}

	/** Em toda vila do mundo há três tipos de pedido para o dia, mesmo sem outra vila por perto. */
	@Test
	void todaVilaTemTresTiposPorDia() {
		for (String estilo : DadosDaVila.estilos())
			for (String tamanho : TAMANHOS)
				for (long semente = 0; semente < 20; semente++) {
					final List<Carta> cartas = Pedido.cartas(DadosDaVila.galetos(estilo), moram(estilo, tamanho, semente), Set.of(), false);
					assertTrue(cartas.stream().map(c -> c.pedido().tipo()).distinct().count() >= 3, estilo + ": " + cartas);
					assertTrue(cartas.stream().map(c -> c.pedido().coisa()).distinct().count() >= 10, estilo + " repete demais: " + cartas);
				}
	}

	/** Os três são de tipos diferentes, e cada um é coisa que um galeto comum dali resolve. */
	@Test
	void soPedeOQueViveAliPerto() {
		final Map<Tipo, Integer> quantos = new EnumMap<>(Tipo.class);
		final Map<Coisa, Integer> coisas = new EnumMap<>(Coisa.class);
		for (String estilo : DadosDaVila.estilos()) {
			final RandomSource sorte = RandomSource.create(estilo.hashCode());
			final List<Especie> comuns = DadosDaVila.galetos(estilo).stream().map(DadosGaletocraft.get()::especie).filter(e -> Regras.caipira(e.raridade())).toList();
			for (int dia = 0; dia < 300; dia++) {
				final List<Carta> tres = Pedido.sortear(Pedido.cartas(DadosDaVila.galetos(estilo), moram(estilo, "vila", dia % 9), Set.of(), true), sorte);
				assertEquals(Pedido.POR_DIA, tres.size(), estilo);
				assertEquals(Pedido.POR_DIA, tres.stream().map(c -> c.pedido().tipo()).distinct().count(), estilo + ": " + tres);
				for (Carta c : tres) {
					assertTrue(comuns.stream().anyMatch(e -> c.pedido().serve(e.id(), c.nivel())), estilo + " pede o que ninguém dali sabe: " + c);
					quantos.merge(c.pedido().tipo(), 1, Integer::sum);
					coisas.merge(c.pedido().coisa(), 1, Integer::sum);
				}
			}
		}
		assertEquals(EnumSet.allOf(Tipo.class), quantos.keySet());
		assertEquals(EnumSet.allOf(Coisa.class), coisas.keySet(), "algum pedido nunca aparece em lugar nenhum");
		final double todos = quantos.values().stream().mapToInt(Integer::intValue).sum();
		quantos.forEach((t, n) -> assertTrue(n / todos > 0.05 && n / todos < 0.32, t + " aparece demais ou de menos: " + quantos));
	}

	/** O de ontem que alguém ainda guarda não volta hoje. */
	@Test
	void oQueEstaDeForaNaoEntra() {
		final Set<Coisa> fora = EnumSet.of(Coisa.FORNO, Coisa.PONTE, Coisa.SINO);
		assertTrue(Pedido.cartas(DadosDaVila.galetos("fazenda"), List.of(), fora, true).stream().noneMatch(c -> fora.contains(c.pedido().coisa())));
		assertTrue(Pedido.cartas(DadosDaVila.galetos("fazenda"), List.of(), fora, false).stream().noneMatch(c -> c.pedido().tipo() == Tipo.ENCOMENDA), "sem vizinha não há encomenda");
	}

	private static Guardado galeto(String especie) {
		final Especie e = DadosGaletocraft.get().especie(especie);
		return new Guardado(new UUID(especie.hashCode(), 7), especie, Individuo.novo(e, RandomSource.create(5), 10));
	}

	@Test
	void quemServeParaCadaUm() {
		final Guardado vagalo = galeto("vagalo"), castoroco = galeto("castoroco"), salambrasa = galeto("salambrasa"), frankoco = galeto("frankoco");
		final List<Guardado> bando = List.of(vagalo, castoroco, salambrasa, frankoco);
		assertEquals(salambrasa, Pedido.de(Coisa.FORNO).quemVai(bando, null, 1), "o forno quer Fogo");
		assertEquals(castoroco, Pedido.de(Coisa.PAREDE).quemVai(bando, null, 1), "a parede quer quem sabe de obra");
		assertEquals(frankoco, Pedido.de(Coisa.PAREDE).quemVai(bando, frankoco, 2), "quem já está fora e serve vai na frente");
		assertEquals(castoroco, Pedido.de(Coisa.PONTE).quemVai(bando, null, 1), "a ponte quer nove quilos ou mais");
		assertEquals(vagalo, Pedido.de(Coisa.PIPA).quemVai(bando, null, 1), "a pipa quer alguém leve");
		assertNull(Pedido.de(Coisa.CISTERNA).quemVai(bando, null, 1), "ninguém ali é de Água");
		assertEquals(vagalo, Pedido.de(Coisa.BANCO).quemVai(bando, frankoco, 1), "um grande não cabe no braço");
		assertEquals(frankoco, Pedido.de(Coisa.SINO).quemVai(bando, frankoco, 1), "todo galeto canta");
	}

	/** No largo cada coisa tem o seu lugar: a balança, com a coluna de um lado e quem chega do outro, não encosta em nada que já fica ali. */
	@Test
	void aBalancaTemLugarSoDela() {
		for (String tamanho : TAMANHOS) {
			final List<Pedido.Canto> dela = Pedido.daBalanca(tamanho), outros = new ArrayList<>(Pedido.doPalco(tamanho));
			assertTrue(dela.size() >= 3, tamanho + ": três lugares, para o caso de um deles estar ocupado");
			outros.addAll(Pedido.cantos(tamanho, false));
			Stream.of(Pedido.cantos(tamanho, true), Pedido.daCopa(tamanho)).flatMap(List::stream).forEach(o -> { // estes dois têm três de largura
				for (int i = -1; i <= 1; i++)
					outros.add(new Pedido.Canto(o.x() + i * o.frente().getClockWise().getStepX(), o.z() + i * o.frente().getClockWise().getStepZ(), o.frente()));
			});
			for (Pedido.Canto c : dela) {
				final Direction lado = c.frente().getClockWise();
				assertTrue(Math.hypot(c.x(), c.z()) > 9.5, "fora da roda da Rinha: " + c);
				for (int i = -1; i <= 1; i++) {
					final int x = c.x() + i * lado.getStepX(), z = c.z() + i * lado.getStepZ();
					assertTrue(Math.abs(x) <= METADE.get(tamanho)[0] && Math.abs(z) <= METADE.get(tamanho)[1], "fora do largo: " + c);
					assertTrue(PASSAGENS.get(tamanho).stream().noneMatch(p -> Math.abs(p[0] - x) <= 2 && Math.abs(p[1] - z) <= 2), tamanho + ": na boca de uma rua " + c);
					assertTrue(outros.stream().noneMatch(o -> Math.max(Math.abs(o.x() - x), Math.abs(o.z() - z)) < 2), tamanho + ": " + c + " encosta em outra coisa do largo");
				}
			}
		}
	}

	/** O estúdio do fotógrafo é a maior coisa do largo: nem o pano, nem a máquina, nem quem trabalha nela encosta no que já fica ali. Nos sítios ele não cabe. */
	@Test
	void oEstudioTemLugarSoDele() {
		assertEquals(List.of(), Pedido.doEstudio("sitio"));
		for (String tamanho : List.of("vila", "cidade")) {
			assertTrue(Pedido.doEstudio(tamanho).size() >= 3, tamanho + ": três lugares, para o caso de um deles estar ocupado");
			final List<BlockPos> outros = new ArrayList<>();
			Stream.of(Pedido.cantos(tamanho, false), Pedido.doPalco(tamanho), Pedido.daBalanca(tamanho)).flatMap(List::stream).forEach(o -> outros.add(new BlockPos(o.x(), 0, o.z())));
			Stream.of(Pedido.doPalco(tamanho), Pedido.daBalanca(tamanho)).flatMap(List::stream).forEach(o -> outros.add(new BlockPos(o.x(), 0, o.z()).relative(o.frente())));
			Stream.of(Pedido.cantos(tamanho, true), Pedido.daCopa(tamanho), Pedido.daBalanca(tamanho)).flatMap(List::stream).forEach(o -> { // estes têm três de largura
				for (int i = -1; i <= 1; i++)
					outros.add(new BlockPos(o.x(), 0, o.z()).relative(o.frente().getClockWise(), i));
			});
			for (Pedido.Canto c : Pedido.doEstudio(tamanho)) {
				final BlockPos tapete = new BlockPos(c.x(), 0, c.z());
				for (BlockPos p : Stream.concat(PanoBlock.chao(tapete, c.frente()), PanoBlock.postos(PanoBlock.maquina(tapete, c.frente()), c.frente())).toList()) {
					assertTrue(Math.hypot(p.getX(), p.getZ()) > 9.5, "fora da roda da Rinha: " + c + " " + p);
					assertTrue(Math.abs(p.getX()) <= METADE.get(tamanho)[0] && Math.abs(p.getZ()) <= METADE.get(tamanho)[1], "fora do largo: " + c);
					assertTrue(PASSAGENS.get(tamanho).stream().noneMatch(q -> Math.abs(q[0] - p.getX()) <= 2 && Math.abs(q[1] - p.getZ()) <= 2), tamanho + ": na boca de uma rua " + c);
					assertTrue(outros.stream().noneMatch(p::equals), tamanho + ": " + c + " pega o lugar de outra coisa do largo em " + p);
				}
			}
		}
	}

	/** Pedido de peso olha o peso daquele galeto; e, quando a espécie "serve", quase todos os dela servem mesmo. */
	@Test
	void oPesoEDeCadaUm() {
		final RandomSource sorte = RandomSource.create(9);
		for (Pedido p : Pedido.todos().stream().filter(x -> x.tipo() == Tipo.PESO).toList())
			for (Especie e : DadosGaletocraft.get().especies()) {
				int cabem = 0;
				for (int i = 0; i < 1000; i++) {
					final Guardado g = new Guardado(new UUID(i, 3), e.id(), Individuo.novo(e, sorte, 10));
					final double kg = Peso.de(e, g.individuo()) / 10.0;
					assertEquals(kg >= p.de() - 1e-9 && kg <= p.ate() + 1e-9, p.serve(g, 1), e.id() + " de " + kg + " kg em " + p.coisa().id());
					cabem += p.serve(g, 1) ? 1 : 0;
				}
				if (p.serve(e.id(), 1))
					assertTrue(cabem > 700, p.coisa().id() + " conta com " + e.id() + ", mas só " + cabem + " de cada mil servem");
				else
					assertTrue(cabem < 800, p.coisa().id() + " não conta com " + e.id() + ", e " + cabem + " de cada mil servem");
			}
	}

	private static Bilhete bilhete(Coisa c) {
		return new Bilhete(c, 1, new Pessoa(Oficio.MORADOR, 2, "estepe/estepe_3", Component.literal("Tuya")), new BlockPos(3, 64, 9), 1,
				c == Coisa.ENCOMENDA ? Optional.of(new Bilhete.Destino(ALI.pos(), Component.literal("Vila Nova"))) : Optional.empty());
	}

	private static Anotado anotado(GlobalPos praca, Coisa c, long dia) {
		return new Anotado(praca, Component.literal("Largo"), new BlockPos(1, 64, 2), bilhete(c), dia, false);
	}

	@Test
	void aContaDoDia() {
		Anotados a = Anotados.NADA.em(8);
		assertTrue(a.cabe());
		final Anotado forno = anotado(AQUI, Coisa.FORNO, 8), sino = anotado(AQUI, Coisa.SINO, 8), flores = anotado(ALI, Coisa.FLORES, 8);
		a = a.com(forno).com(sino).com(flores);
		assertTrue(!a.cabe() && a.pegos() == 3);
		assertEquals(sino, a.achar(AQUI, Coisa.SINO));
		assertNull(a.achar(ALI, Coisa.SINO), "o mesmo pedido em outra vila é outro");
		final Anotados largou = a.sem(sino, false);
		assertTrue(largou.cabe() && largou.pegos() == 2, "o que ela larga no mesmo dia não conta");
		final Anotados fez = a.sem(forno, true);
		assertTrue(fez.fez(AQUI, Coisa.FORNO) && !fez.fez(ALI, Coisa.FORNO) && !fez.cabe(), "o que ela fez conta até o dia virar");
		final Anotados amanha = fez.em(9);
		assertTrue(amanha.cabe() && amanha.pegos() == 0 && amanha.lista().size() == 2 && !amanha.fez(AQUI, Coisa.FORNO), "sem prazo: o que ela guardou continua com ela");
		assertEquals(0, amanha.sem(amanha.lista().getFirst(), false).pegos(), "largar um de ontem não devolve vez de hoje");
	}

	@Test
	void salvaELe() {
		final Anotado caixa = anotado(AQUI, Coisa.ENCOMENDA, 4);
		final Anotados a = Anotados.NADA.em(4).com(anotado(ALI, Coisa.MUDA, 4)).com(caixa).sem(anotado(ALI, Coisa.PIPA, 4), true).trocar(caixa, caixa.comACaixa(true));
		assertTrue(a.achar(AQUI, Coisa.ENCOMENDA).levando());
		assertEquals(a, Anotados.CODEC.parse(JsonOps.INSTANCE, Anotados.CODEC.encodeStart(JsonOps.INSTANCE, a).getOrThrow()).getOrThrow());
	}

	/** O quadro e as coisas ficam no largo, fora da roda da Rinha, sem encostar um no outro. */
	@Test
	void osLugaresCabemNoLargo() {
		for (String tamanho : TAMANHOS) {
			final int[] metade = METADE.get(tamanho);
			final List<Pedido.Canto> cantos = Pedido.cantos(tamanho, false), todos = new ArrayList<>(Pedido.cantos(tamanho, true));
			assertTrue(todos.size() >= 2, tamanho + ": o quadro precisa de um segundo lugar para a vila antiga em que alguém construiu");
			assertTrue(cantos.size() >= Pedido.POR_DIA + Pedido.GUARDA, tamanho + ": os do dia e os guardados");
			todos.addAll(cantos);
			for (Pedido.Canto c : todos) {
				assertTrue(Math.abs(c.x()) < metade[0] && Math.abs(c.z()) < metade[1], tamanho + ": fora do largo, ou na beira dele " + c);
				assertTrue(PASSAGENS.get(tamanho).stream().noneMatch(p -> Math.abs(p[0] - c.x()) <= 2 && Math.abs(p[1] - c.z()) <= 2), tamanho + ": na boca de uma rua " + c);
				assertTrue(Math.hypot(c.x(), c.z()) > 9.5, tamanho + ": dentro da roda " + c);
				assertTrue(c.frente().getAxis() != Direction.Axis.Y, tamanho + ": " + c);
			}
			for (Pedido.Canto a : cantos)
				for (Pedido.Canto b : cantos)
					assertTrue(a == b || Math.max(Math.abs(a.x() - b.x()), Math.abs(a.z() - b.z())) >= 2, tamanho + ": " + a + " em cima de " + b);
		}
	}
	/** A chave da Copa ocupa três colunas: nenhuma na roda, na boca de uma rua ou em cima do quadro e das coisas dele. */
	@Test
	void aCopaCabeSoNoLargoDaCidade() {
		assertEquals(List.of(), Pedido.daCopa("sitio"));
		assertEquals(List.of(), Pedido.daCopa("vila"));
		final List<Pedido.Canto> copas = Pedido.daCopa("cidade"), outros = new ArrayList<>(Pedido.cantos("cidade", false));
		assertTrue(copas.size() >= 2, "um segundo lugar, para a cidade antiga em que alguém construiu");
		for (Pedido.Canto q : Pedido.cantos("cidade", true))
			for (int i = -1; i <= 1; i++)
				outros.add(new Pedido.Canto(q.x() + i * q.frente().getClockWise().getStepX(), q.z() + i * q.frente().getClockWise().getStepZ(), q.frente()));
		for (Pedido.Canto c : copas)
			for (int i = -1; i <= 1; i++) {
				final int x = c.x() + i * c.frente().getClockWise().getStepX(), z = c.z() + i * c.frente().getClockWise().getStepZ();
				assertTrue(Math.hypot(x, z) > 9.5, "dentro da roda " + c);
				assertTrue(PASSAGENS.get("cidade").stream().noneMatch(p -> Math.abs(p[0] - x) <= 2 && Math.abs(p[1] - z) <= 2), "na boca de uma rua " + c);
				assertTrue(outros.stream().noneMatch(o -> Math.max(Math.abs(o.x() - x), Math.abs(o.z() - z)) < 2), "colada em outra coisa do largo " + c);
			}
	}


	/** Quando o largo gira, a coisa gira junto e continua de frente para o mesmo lado dele. */
	@Test
	void oQuadroTemTresPartesDeCadaLado() {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			final List<BlockPos> seis = QuadroBlock.seis(BlockPos.ZERO, d);
			assertEquals(6, seis.stream().distinct().count());
			assertTrue(seis.stream().allMatch(p -> p.getY() == 0 || p.getY() == 1));
			assertTrue(seis.stream().allMatch(p -> d.getAxis() == Direction.Axis.X ? p.getX() == 0 && Math.abs(p.getZ()) <= 1 : p.getZ() == 0 && Math.abs(p.getX()) <= 1), d + ": " + seis);
		}
		assertNotNull(Textos.t("pedido.quadro"));
		assertEquals(3, new TreeMap<>(METADE).size());
	}
}
