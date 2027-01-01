package br.galetocraft.teste.cena;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.casa.AcessoPoleiro;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroBlock;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.client.tela.TelaTurma;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.mestre.Plumas;

import br.galetocraft.trabalho.base.Mimo;
import br.galetocraft.trabalho.base.PostosDaBase;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Os mimos do terreiro: blocos comuns que os moradores usam quando descansam, e o que eles somam à base. */
public final class MimosCena implements CenaNoJogo {
	private static final BlockPos CASA = new BlockPos(0, -60, 0), FENO = new BlockPos(-5, -60, 3), FOGO = new BlockPos(6, -60, 3), AGUA = new BlockPos(5, -61, -5), ALVO = new BlockPos(-5, -60, -5);
	/** De todos os tamanhos; o Cisneve é de Gelo, o Pirococó é de Fogo. */
	private static final List<String> QUEM = List.of("taturico:30", "axococo:27", "pirococo:33", "vagalo:25", "cisneve:18", "garnaparte:12");
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.limpar();
		palco.acordar(20);
		palco.comando("gamemode creative @p");
		palco.comando("tp @p 0.5 -60 9.5 180 0");
		palco.comando("gamerule advance_time false");
		palco.comando("time set 4000");
		palco.fazerNoServidor(p -> {
			p.setAttached(Plumas.TIPO, Plumas.MESTRES);
			p.setAttached(Moradores.TIPO, Map.of());
		});
		palco.bando(QUEM.toArray(String[]::new));
		palco.conferir(palco.noServidor(p -> PostosCena.por(p, PoleiroBlock.POLEIRO, CASA, 0) && casa(p).ehDe(p)), "o poleiro é do jogador");
		palco.fazerNoServidor(p -> EquipeTreinador.de(p).todos().forEach(g -> Moradores.mudar(p, casa(p), g.id(), true)));
		palco.esperar(160); // duas voltas inteiras de olhar as camadas
		palco.conferirIgual(Set.of(), tem(), "sem nada em volta, mimo nenhum");
		blocos("hay_block", "campfire[lit=true]", "water", "target");
		palco.comando("setblock 0 -60 -6 jukebox");
		palco.esperar(160); // duas voltas inteiras de olhar as camadas
		palco.conferirIgual(Set.of(Mimo.values()), tem(), "os cinco, a poucos blocos do poleiro");
		tela("tela_cheia", 2);
		usar(Mimo.FENO, FENO, new Vec3(-7.6, -58.2, 5.2), 7);
		usar(Mimo.FOGUEIRA, FOGO, new Vec3(9.2, -57.4, 6.4), 9);
		usar(Mimo.BANHO, AGUA, new Vec3(8.8, -57.6, -2), 9);
		usar(Mimo.ALVO, ALVO, new Vec3(-7.6, -58, -2.2), 9);
		palco.comando("setblock " + FOGO.getX() + " -60 " + FOGO.getZ() + " campfire[lit=false]");
		palco.comando("setblock " + FENO.getX() + " -60 " + FENO.getZ() + " air");
		palco.esperar(160); // duas voltas inteiras de olhar as camadas
		palco.conferirIgual(Set.of(Mimo.BANHO, Mimo.ALVO, Mimo.MUSICA), tem(), "fogueira apagada não aquece ninguém");
		palco.esperar(110);
		tela("tela_faltando", 0);
		final BlockPos posto = new BlockPos(3, -60, 5);
		palco.conferir(palco.noServidor(p -> PostosCena.por(p, PostosDaBase.TOCO, posto, 0)), "um posto perto do poleiro");
		palco.esperar(3);
		palco.conferirIgual(1, palco.noServidor(p -> casa(p).turma().postos().size()), "a base nota o posto na hora, sem esperar a vez dela");
		palco.comando("setblock 3 -60 5 air");
		// quem constrói manda: o bloco entra onde há um morador, e ele é que sai
		final BlockPos nele = palco.noServidor(p -> Moradores.testeCorpos(casa(p)).stream().filter(c -> c.onGround() && p.level().getBlockState(c.blockPosition()).isAir() && p.level().getBlockState(c.blockPosition().below()).is(Blocks.GRASS_BLOCK))
				.map(GaloEntity::blockPosition).findFirst().orElseThrow());
		palco.conferir(palco.noServidor(p -> PostosCena.por(p, Blocks.OAK_PLANKS, nele, 0)), "dá para pôr um bloco onde há um morador");
		palco.esperar(12);
		palco.conferirIgual(0L, palco.noServidor(p -> Moradores.testeCorpos(casa(p)).stream().filter(c -> c.getBoundingBox().deflate(0.1).intersects(new net.minecraft.world.phys.AABB(nele))).count()), "e ele sai de dentro dele");
		palco.comando("setblock " + nele.getX() + " " + nele.getY() + " " + nele.getZ() + " air");
		blocos("air", "air", "grass_block", "air");
		palco.comando("setblock 0 -60 -6 air");
		palco.comando("setblock 0 -60 0 air destroy");
		palco.fazerNoServidor(p -> {
			p.setAttached(Moradores.TIPO, Map.of());
			p.removeAttached(Plumas.TIPO);
		});
		palco.comando("kill @e[type=item]");
		palco.comando("clear @p");
		palco.limpar();
	}

	private static PoleiroMemoria casa(ServerPlayer p) {
		return (PoleiroMemoria) p.level().getBlockEntity(CASA);
	}

	private Set<Mimo> tem() {
		return palco.noServidor(p -> Set.copyOf(casa(p).turma().mimos().tem()));
	}

	private void blocos(String feno, String fogo, String agua, String alvo) {
		palco.comando("setblock " + FENO.getX() + " " + FENO.getY() + " " + FENO.getZ() + " " + feno);
		palco.comando("setblock " + FOGO.getX() + " " + FOGO.getY() + " " + FOGO.getZ() + " " + fogo);
		palco.comando("fill 5 -61 -6 6 -61 -5 " + agua);
		palco.comando("setblock " + ALVO.getX() + " " + ALVO.getY() + " " + ALVO.getZ() + " " + alvo);
	}

	/** Todos querem este: alguém vai até ele e o usa do jeito certo. */
	private void usar(Mimo qual, BlockPos onde, Vec3 olho, int fotos) {
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		olhar(olho, Vec3.atCenterOf(onde));
		palco.fazerNoServidor(p -> AcessoPoleiro.querMimo(casa(p), qual));
		palco.conferir(palco.esperarAte(900, () -> palco.noServidor(p -> !AcessoPoleiro.noMimo(casa(p), qual).isEmpty())), qual + ": alguém chega para usar");
		palco.log(qual + ": " + palco.noServidor(p -> AcessoPoleiro.noMimo(casa(p), qual).stream().map(GaloEntity::especie).toList()));
		boolean certo = false, ninguemErrado = true;
		for (int i = 0; i < fotos * 5; i++) {
			palco.esperar(5);
			certo |= palco.noServidor(p -> AcessoPoleiro.noMimo(casa(p), qual).stream().anyMatch(c -> switch (qual) {
				case FENO -> c.isDormindo() && (c.getBbWidth() > 1.2 || c.getY() > -59.1);
				case FOGUEIRA -> c.isDeitado();
				case BANHO -> c.gesto().equals("sacudir") && c.position().distanceTo(Vec3.atCenterOf(onde)) < 4;
				case ALVO -> p.level().getBlockState(onde).getValue(BlockStateProperties.POWER) > 0;
				case MUSICA -> false;
			}));
			ninguemErrado &= palco.noServidor(p -> AcessoPoleiro.noMimo(casa(p), qual).stream().noneMatch(c -> qual == Mimo.FOGUEIRA && c.especie().equals("cisneve") || qual == Mimo.BANHO && c.especie().equals("pirococo")));
			if (i % 5 == 4)
				palco.foto(qual.id() + "_" + i / 5);
		}
		palco.conferir(certo, qual + ": usa do jeito certo");
		palco.conferir(ninguemErrado, qual + ": quem é de Gelo não vai ao fogo, quem é de Fogo não vai à água");
		palco.conferir(palco.noServidor(p -> AcessoPoleiro.noMimo(casa(p), qual).size() <= qual.cabem * (long) casa(p).turma().mimos().de(qual).size()), qual + ": sem aperto");
		palco.fazerNoServidor(p -> AcessoPoleiro.querMimo(casa(p), null));
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
	}

	private void tela(String nome, int qual) {
		palco.comando("tp @p 0.5 -60 4.5 180 0");
		palco.esperar(5);
		palco.fazerNoCliente(mc -> mc.setScreen(new TelaTurma(new Moradores.Abrir(CASA, true, "", List.of()))));
		palco.esperar(25);
		Ponteiro.mover(palco, new double[] { 2, 200 });
		palco.foto(nome);
		final double[] onde = palco.noCliente(mc -> ((br.galetocraft.client.tela.TelaDaCasa) mc.screen).testeToque("mimo_" + Mimo.values()[qual].id()));
		Ponteiro.mover(palco, onde);
		palco.foto(nome + "_dica");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private void olhar(Vec3 olho, Vec3 alvo) {
		final Vec3 d = alvo.subtract(olho);
		palco.comando(String.format(Locale.ROOT, "tp @p %.3f %.3f %.3f %.2f %.2f", olho.x, olho.y - 1.62, olho.z, Math.toDegrees(Math.atan2(-d.x, d.z)),
				-Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()))));
		palco.esperar(4);
	}
}
