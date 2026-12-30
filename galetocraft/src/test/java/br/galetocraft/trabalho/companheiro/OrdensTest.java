package br.galetocraft.trabalho.companheiro;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.galo.Individuo;
import br.galetocraft.trabalho.Talento;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

/** Quem vai quando a tecla pede: o que já está fora, se dá conta; senão o melhor do Bando; e, se ninguém dá, o aviso sabe quem mostrar. */
class OrdensTest {
	private static final Guardado CASTOROCO = galeto("castoroco", 5), COCORION = galeto("cocorion", 5), TATURICO = galeto("taturico", 5), VAGALO = galeto("vagalo", 40);

	private static Guardado galeto(String especie, int nivel) {
		return new Guardado(UUID.randomUUID(), especie, Individuo.novo(DadosGaletocraft.get().especie(especie), RandomSource.create(1), nivel));
	}

	/** Uma ordem deste trabalho, que serve em qualquer lugar. */
	private record De(Talento talento) implements Ordem {
		@Override
		public boolean serve(Player pessoa, BlockPos alvo, Direction face, ItemStack naMao) {
			return true;
		}

		@Override
		public @Nullable Tarefa comecar(ServerPlayer pessoa, Guardado galeto, BlockPos alvo, Direction face, ItemStack naMao) {
			return null;
		}
	}

	private static Guardado quem(Talento t, int nivel, @Nullable Guardado fora, Guardado... bando) {
		return Ordens.quemFaz(new De(t), nivel, fora, List.of(bando)).quem();
	}

	@Test
	void oMelhorDoBandoVai() {
		assertSame(CASTOROCO, quem(Talento.OBRA, 1, null, TATURICO, CASTOROCO, VAGALO));
		assertSame(TATURICO, quem(Talento.MINA, 1, null, CASTOROCO, VAGALO, COCORION, TATURICO), "mina 2 ganha de mina 1");
	}

	@Test
	void quemJaEstaForaContinuaSeDaConta() {
		assertSame(COCORION, quem(Talento.MINA, 1, COCORION, TATURICO, COCORION), "o outro minera melhor, mas ele já está ali e sabe");
		assertSame(TATURICO, quem(Talento.MINA, 2, COCORION, TATURICO, COCORION), "para este minério ele não tem nível: vem quem tem");
		assertSame(VAGALO, quem(Talento.ENERGIA, 1, COCORION, COCORION, VAGALO), "quem não sabe dá lugar a quem sabe");
	}

	@Test
	void oEscolhidoVaiNaFrenteDeTodos() {
		assertSame(COCORION, Ordens.quemFaz(new De(Talento.MINA), 1, COCORION, null, List.of(COCORION, TATURICO)).quem(), "o outro minera melhor, mas é este que a pessoa escolheu");
		assertSame(COCORION, Ordens.quemFaz(new De(Talento.MINA), 1, COCORION, TATURICO, List.of(COCORION, TATURICO)).quem(), "mesmo com outro já fora");
		assertSame(TATURICO, Ordens.quemFaz(new De(Talento.MINA), 2, COCORION, null, List.of(COCORION, TATURICO)).quem(), "sem nível para isto, vem quem tem");
	}

	@Test
	void ninguemDaConta() {
		assertNull(quem(Talento.PESCA, 1, CASTOROCO, CASTOROCO, COCORION));
		assertNull(quem(Talento.MINA, 3, null, TATURICO, COCORION), "todos sabem, ninguém tem nível para o diamante");
		assertNull(quem(Talento.OBRA, 1, null));
	}

	@Test
	void primeiroOQueEleSabeDepoisOQueOBandoSabe() {
		final var mina = Ordens.quemFaz(new De(Talento.MINA), 1, CASTOROCO, List.of(CASTOROCO, TATURICO));
		final var pesca = Ordens.quemFaz(new De(Talento.PESCA), 1, CASTOROCO, List.of(CASTOROCO, TATURICO));
		final var obra = Ordens.quemFaz(new De(Talento.OBRA), 1, CASTOROCO, List.of(CASTOROCO, TATURICO));
		assertSame(obra, Ordens.melhor(List.of(pesca, mina, obra), null, CASTOROCO), "o que ele mesmo faz ganha");
		assertSame(mina, Ordens.melhor(List.of(pesca, mina), null, CASTOROCO), "depois o que outro do Bando faz");
		assertSame(pesca, Ordens.melhor(List.of(pesca), null, CASTOROCO), "e só então o aviso de que ninguém sabe");
		assertNull(Ordens.melhor(List.of(), null, CASTOROCO));
		assertSame(mina, Ordens.melhor(List.of(mina, Ordens.quemFaz(new De(Talento.LENHA), 1, null, List.of(COCORION))), null, null), "empate: a primeira da fila");
	}

	@Test
	void oAvisoMostraQuemAPessoaConheceEDaConta() {
		assertEquals("castoroco", Companheiro.conhecido(Set.of("vagalo", "carangoco", "castoroco"), Talento.OBRA, 1));
		assertEquals("cocorak", Companheiro.conhecido(Set.of("taturico", "cocorak"), Talento.MINA, 3));
		assertEquals("", Companheiro.conhecido(Set.of("taturico", "quartzalo"), Talento.MINA, 3), "quem não chega ao nível não é mostrado");
		assertEquals("", Companheiro.conhecido(Set.of(), Talento.PESCA, 1), "nunca viu nenhum: só o desenho do trabalho");
	}

	@Test
	void pedidoDeLongeERecusado() {
		final Vec3 olhos = new Vec3(0.5, 65.6, 0.5);
		assertTrue(Companheiro.aoAlcance(olhos, new BlockPos(0, 65, 12)));
		assertFalse(Companheiro.aoAlcance(olhos, new BlockPos(0, 65, 15)));
		assertFalse(Companheiro.aoAlcance(olhos, new BlockPos(9, 65, 11)), "a distância é em linha reta");
		assertFalse(Companheiro.aoAlcance(olhos, new BlockPos(30_000_000, 65, 0)));
	}
}
