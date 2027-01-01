package br.galetocraft.teste.cena;

import static br.galetocraft.teste.cena.AjudaNoPalco.em;
import static br.galetocraft.teste.cena.AjudaNoPalco.limpo;
import static br.galetocraft.teste.cena.AjudaNoPalco.tem;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.chefe.Prendas;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.itens.Numeros;
import br.galetocraft.mato.AcessoMato;
import br.galetocraft.mato.Milho;
import br.galetocraft.rasgado.BauBlock;
import br.galetocraft.registro.ModItens;
import br.galetocraft.trabalho.base.Estaca;
import br.galetocraft.trabalho.base.Parado;
import br.galetocraft.trabalho.base.PostosDaBase;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

/** O que a revisão de todas as mecânicas achou de errado fora da Rinha, e que outra cena ainda não provava. */
public final class AcertosCena implements CenaNoJogo {
	private static final BlockPos ESTACA = new BlockPos(-3, -60, 3), BAU = new BlockPos(3, -60, 3);
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		final Map<String, Runnable> partes = new LinkedHashMap<>();
		partes.put("dono do ninho", this::donoDoNinho);
		partes.put("ima", this::ima);
		partes.put("premio na tela de morte", this::naTelaDeMorte);
		partes.put("bau do mapa", this::bauDoMapa);
		partes.put("estaca cheia", this::estacaCheia);
		partes.put("capim alto", this::capimAlto);
		partes.forEach((nome, parte) -> {
			palco.log("---- " + nome);
			limpo(palco);
			palco.bando("taturico:20", "cocorion:20", "castoroco:20");
			palco.comando("gamemode survival @p");
			parte.run();
		});
		limpo(palco);
	}

	/** O dono volta bravo mesmo de dia, e o sol só o acalma depois de meio minuto. Os outros bravos se acalmam logo. */
	private void donoDoNinho() {
		palco.comando("time set noon");
		palco.comando("gamemode creative @p"); // ninguém leva bicada enquanto a cena conta o tempo
		final List<UUID> dois = List.of(RinhaNoPalco.indomado(palco, "taturico:10", 0.5, 4), RinhaNoPalco.indomado(palco, "taturico:10", 0.5, 8));
		palco.fazerNoServidor(p -> {
			AcessoMato.ofender(RinhaNoPalco.achar(p, dois.get(0)));
			RinhaNoPalco.achar(p, dois.get(1)).embravecer(true);
		});
		palco.conferir(palco.esperarAte(120, () -> !bravo(dois.get(1))), "um bravo qualquer se acalma no sol");
		palco.esperar(200);
		palco.conferir(bravo(dois.get(0)), "o dono do ninho continua bravo, ao meio-dia");
		palco.conferir(palco.esperarAte(500, () -> !bravo(dois.get(0))), "e meio minuto depois se acalma");
	}

	private boolean bravo(UUID qual) {
		return palco.noServidor(p -> p.level().getEntity(qual) instanceof GaloEntity g && g.bravo());
	}

	private void ima() {
		em(palco, 0.5, 0.5, new Vec3(0.5, -60, 5));
		final Vec3 onde = new Vec3(0.5, -59.8, 0.5 + Numeros.IMA_BLOCOS - 1);
		palco.fazerNoServidor(p -> {
			p.getInventory().add(new ItemStack(ModItens.IMA));
			for (UUID dono : new UUID[] { UUID.randomUUID(), null }) {
				final ItemEntity i = new ItemEntity(p.level(), onde.x, onde.y, onde.z, new ItemStack(dono == null ? Items.EMERALD : Items.DIAMOND), 0, 0, 0);
				i.setTarget(dono);
				p.level().addFreshEntity(i);
			}
		});
		palco.conferir(palco.esperarAte(80, () -> tem(palco, Items.EMERALD) == 1), "o ímã traz o que não é de ninguém");
		palco.esperar(40);
		palco.conferir(palco.noServidor(p -> p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(30), i -> i.getItem().is(Items.DIAMOND)).stream()
				.anyMatch(i -> i.position().closerThan(onde, 1))), "e o prêmio de outra pessoa fica onde caiu");
	}

	private void naTelaDeMorte() {
		palco.comando("kill @p");
		palco.esperar(10);
		final UUID eu = palco.noServidor(Entity::getUUID);
		palco.fazerNoServidor(p -> Prendas.dar(p.level(), eu, new Prendas.Prenda("mutirao.premio", Component.literal("Vila"), "", List.of("milho"), Optional.empty())));
		palco.conferirIgual(1, palco.noServidor(p -> Prendas.testeEsperam(p.level(), eu)), "na tela de morte, o prêmio espera");
		palco.fazerNoCliente(mc -> mc.player.respawn());
		palco.conferir(palco.esperarAte(100, () -> palco.noServidor(p -> p.isAlive() && Prendas.testeEsperam(p.level(), eu) == 0)), "renasci, e ele veio");
		palco.conferirIgual(1, tem(palco, Milho.ESPIGA), "uma vez só");
		palco.esperar(10);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
	}

	private void bauDoMapa() {
		final String onde = BAU.getX() + " " + BAU.getY() + " " + BAU.getZ();
		palco.fazerNoServidor(p -> p.level().setBlockAndUpdate(BAU, BauBlock.BAU.defaultBlockState()));
		palco.comando("data merge block " + onde + " {quem:[I;1,2,3,4],dono:\"Outra\"}");
		palco.conferir(!palco.noServidor(p -> p.gameMode.destroyBlock(BAU)) && palco.noServidor(p -> p.level().getBlockState(BAU).is(BauBlock.BAU)), "o baú de outra pessoa não se quebra");
		palco.fazerNoServidor(p -> p.level().setBlockAndUpdate(BAU, Blocks.AIR.defaultBlockState()));
		palco.fazerNoServidor(p -> p.level().setBlockAndUpdate(BAU, BauBlock.BAU.defaultBlockState()));
		palco.conferir(palco.noServidor(p -> p.gameMode.destroyBlock(BAU)), "o sem dono, sim");
	}

	private Parado parado() {
		return palco.noServidor(p -> ((Estaca) p.level().getBlockEntity(ESTACA)).parado(p.level()));
	}

	private void estacaCheia() {
		em(palco, -2.5, 0.5, Vec3.atCenterOf(ESTACA));
		palco.conferir(palco.noServidor(p -> PostosCena.por(p, PostosDaBase.ESTACA, ESTACA, 0)), "a estaca está de pé");
		palco.esperar(6);
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.fazerNoServidor(p -> {
			final Estaca e = (Estaca) p.level().getBlockEntity(ESTACA);
			for (int i = 0; i < e.caixa().getContainerSize(); i++)
				e.caixa().setItem(i, new ItemStack(Items.DIRT, 64));
			e.entregarTudo(p.level(), new ItemStack(Items.COBBLESTONE, 40));
		});
		palco.conferirIgual(Parado.CHEIO, parado(), "sem baú e com a caixa cheia, ela para");
		palco.comando("setblock " + (ESTACA.getX() - 1) + " -60 " + ESTACA.getZ() + " chest");
		palco.conferir(palco.esperarAte(300, () -> parado() != Parado.CHEIO), "pus um baú ao lado, e ela destrava sozinha");
		palco.conferirIgual(40, palco.noServidor(p -> ((Container) p.level().getBlockEntity(ESTACA.west())).countItem(Items.COBBLESTONE)), "com o que sobrava guardado nele");
	}

	/** Cada pé de capim alto sorteia uma espiga só, em 5 de cada 100, quebrado pela metade de baixo ou pela de cima. */
	private void capimAlto() {
		final BlockPos pe = new BlockPos(0, -60, 2);
		final int pes = 4000;
		for (boolean porCima : new boolean[] { false, true }) {
			final int veio = palco.noServidor(p -> {
				int n = 0;
				for (int i = 0; i < pes; i++) {
					p.level().setBlock(pe, Blocks.TALL_GRASS.defaultBlockState(), 18);
					p.level().setBlock(pe.above(), Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER), 18);
					p.gameMode.destroyBlock(porCima ? pe.above() : pe);
					p.level().removeBlock(pe.above(), false);
					p.level().removeBlock(pe, false);
				}
				for (ItemEntity i : p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(20))) {
					if (i.getItem().is(Milho.ESPIGA))
						n += i.getItem().getCount();
					i.discard();
				}
				return n;
			});
			palco.conferir(veio > pes * 0.035 && veio < pes * 0.065, (porCima ? "pela metade de cima: " : "pela de baixo: ") + veio + " espigas em " + pes + " pés");
		}
	}
}
