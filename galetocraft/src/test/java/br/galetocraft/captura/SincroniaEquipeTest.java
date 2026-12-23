package br.galetocraft.captura;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.SincroniaEquipe.Chegado;
import br.galetocraft.captura.SincroniaEquipe.Pacote;
import br.galetocraft.captura.SincroniaEquipe.Sabido;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.galo.Individuo;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.RandomSource;

/** O Plantel chega inteiro ao cliente e, numa mudança, só o galeto que mudou viaja. */
class SincroniaEquipeTest {
	private static final RandomSource RND = RandomSource.create(11);

	private final Sabido servidor = new Sabido();
	private final Chegado cliente = new Chegado();
	/** Bytes e pacotes da última leva, como eles saem na rede. */
	private int bytes, pacotes, galetos;

	static Guardado galeto(String especie, int nivel) {
		final Especie esp = DadosGaletocraft.get().especie(especie);
		return new Guardado(UUID.randomUUID(), especie, Individuo.novo(esp, RND, nivel),
				new Memoria("#teimoso", true, false, false, "minecraft:savanna", 12, 30, 21, ""));
	}

	private static EquipeTreinador plantel(int quantos) {
		final List<String> especies = new ArrayList<>();
		DadosGaletocraft.get().especies().forEach(e -> especies.add(e.id()));
		final List<Guardado> l = new ArrayList<>();
		for (int i = 0; i < quantos; i++) {
			final Guardado g = galeto(especies.get(i % especies.size()), 1 + i % 90);
			g.individuo().escolherGolpes(List.of("golpe_um", "golpe_dois", "golpe_tres", "golpe_quatro"));
			l.add(g);
		}
		final int bando = Math.min(EquipeTreinador.VAGAS_EQUIPE, quantos);
		return new EquipeTreinador(List.copyOf(l.subList(0, bando)), List.copyOf(l.subList(bando, quantos)), true, true);
	}

	/** Leva o cliente até {@code eq} pela rede de mentira (cada pacote vira bytes e volta) e confere que ele ficou igual. */
	private void mandar(EquipeTreinador eq) {
		bytes = pacotes = galetos = 0;
		EquipeTreinador montada = null;
		for (Pacote p : servidor.ate(eq)) {
			final RegistryFriendlyByteBuf fio = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
			Pacote.CODEC.encode(fio, p);
			assertTrue(fio.readableBytes() < 32_000, "pacote de " + fio.readableBytes() + " bytes");
			bytes += fio.readableBytes();
			pacotes++;
			galetos += p.galetos().size();
			montada = cliente.receber(Pacote.CODEC.decode(fio));
		}
		if (pacotes > 0)
			igual(eq, montada);
	}

	private static void igual(EquipeTreinador servidor, EquipeTreinador cliente) {
		assertEquals(servidor.equipe().size(), cliente.equipe().size());
		assertEquals(servidor.reservas().size(), cliente.reservas().size());
		final List<Guardado> s = servidor.todos(), c = cliente.todos();
		for (int i = 0; i < s.size(); i++)
			assertArrayEquals(SincroniaEquipe.forma(s.get(i)), SincroniaEquipe.forma(c.get(i)), "posição " + i);
		assertEquals(servidor.recebeuPena(), cliente.recebeuPena());
		assertEquals(servidor.escolheuInicial(), cliente.escolheuInicial());
	}

	private static int bytesDoValorInteiro(EquipeTreinador eq) {
		final ByteBuf b = Unpooled.buffer();
		ByteBufCodecs.fromCodec(EquipeTreinador.CODEC).encode(b, eq);
		return b.readableBytes();
	}

	@Test
	void numaMudancaDeUmSoOsOutrosNaoViajam() {
		final EquipeTreinador eq = plantel(300);
		mandar(eq);
		assertEquals(300, galetos);
		assertTrue(pacotes > 1, "300 galetos vão em pedaços");
		final int tudo = bytes, emPedacos = pacotes, antes = bytesDoValorInteiro(eq);

		// o Individuo muda no lugar: a equipe é o mesmo objeto, e mesmo assim a mudança é vista
		eq.reservas().get(200).individuo().ganharXp(1);
		mandar(eq);
		assertEquals(1, galetos);
		assertEquals(1, pacotes);
		System.out.println("[SincroniaEquipe] 300 galetos: entrada " + tudo + " bytes em " + emPedacos + " pacotes; mudança de um só: antes "
				+ antes + " bytes, agora " + bytes + " bytes");
		assertTrue(bytes < 700, "mudança de um só: " + bytes + " bytes");
		assertTrue(antes > 100 * bytes, "antes " + antes + ", agora " + bytes);

		final long inicio = System.nanoTime();
		for (int i = 0; i < 40; i++)
			mandar(eq);
		final double ms = (System.nanoTime() - inicio) / 40 / 1e6;
		System.out.printf("[SincroniaEquipe] conferir 300 galetos a cada gravação: %.1f ms%n", ms);
		assertTrue(ms < 50, "conferir 300 galetos cabe num tick do servidor: " + ms + " ms");
	}

	@Test
	void nadaMudouNadaVai() {
		final EquipeTreinador eq = plantel(12);
		mandar(eq);
		mandar(eq.copia());
		assertEquals(0, pacotes);
	}

	@Test
	void jogadorSemGaletosTambemRecebeAsMarcas() {
		mandar(new EquipeTreinador(List.of(), List.of(), false, false));
		assertEquals(1, pacotes, "o cliente precisa saber que está vazio");
		mandar(new EquipeTreinador(List.of(), List.of(), true, false));
		assertEquals(1, pacotes);
		assertEquals(0, galetos);
	}

	@Test
	void mudarDeLugarNaoMandaGaletoNenhum() {
		final EquipeTreinador eq = plantel(300);
		mandar(eq);
		mandar(eq.trocar(eq.equipe().get(1).id(), eq.reservas().get(150).id()));
		assertEquals(0, galetos);
		assertTrue(bytes < 100, "troca: " + bytes + " bytes");
	}

	/** Mil mudanças sorteadas, uma em cima da outra: o cliente termina cada uma igual ao servidor. */
	@Test
	void qualquerSequenciaDeMudancasChegaIgual() {
		final Random r = new Random(5);
		EquipeTreinador eq = plantel(40);
		mandar(eq);
		for (int i = 0; i < 1000; i++) {
			final List<Guardado> todos = eq.todos();
			final UUID um = todos.get(r.nextInt(todos.size())).id(), outro = todos.get(r.nextInt(todos.size())).id();
			final EquipeTreinador depois = switch (r.nextInt(9)) {
				case 0 -> eq.trocar(um, outro);
				case 1 -> eq.levarAoBando(um);
				case 2 -> eq.guardarNoPlantel(um);
				case 3 -> eq.porNaFrente(um);
				case 4 -> eq.sem(um);
				case 5 -> eq.comCapturado(galeto("taturico", 3));
				case 6 -> eq.favoritar(um);
				case 7 -> {
					final List<UUID> time = new ArrayList<>(todos.stream().map(Guardado::id).toList());
					Collections.shuffle(time, r);
					yield eq.comBando(time.subList(0, 1 + r.nextInt(5)));
				}
				default -> {
					eq.achar(um).individuo().ganharXp(1);
					yield eq.copia();
				}
			};
			if (depois == null)
				continue;
			eq = depois;
			mandar(eq);
		}
	}

	/** Entrar de novo (ou renascer, ou trocar de dimensão) recomeça do zero, sem sobra do que havia antes. */
	@Test
	void doZeroNaoGuardaSobra() {
		mandar(plantel(80));
		final Sabido outraEntrada = new Sabido();
		final EquipeTreinador menor = plantel(3);
		EquipeTreinador montada = null;
		for (Pacote p : outraEntrada.ate(menor))
			montada = cliente.receber(p);
		igual(menor, montada);
	}
}
