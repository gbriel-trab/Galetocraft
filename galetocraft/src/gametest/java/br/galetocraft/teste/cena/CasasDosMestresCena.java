package br.galetocraft.teste.cena;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.client.tela.TelaMestre;
import br.galetocraft.client.tela.TelaRinha;
import br.galetocraft.dados.Aprendizado;
import br.galetocraft.mapa.Lugares;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.mestre.Plumas;
import br.galetocraft.registro.ModItens;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.phys.Vec3;

/**
 * A casa de cada Mestre num mundo de verdade (GALETO_MUNDO=inteiro): acha a mais perto, fotografa de cima, do chão e de perto, chega nela, acha o dono
 * sentado e treina no terreiro. GALETO_QUAIS=mare,granizo escolhe as casas; GALETO_TREINO=mare, em quais se treina.
 */
public final class CasasDosMestresCena implements CenaNoJogo {
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		if (!palco.noServidor(p -> p.level().getServer().getWorldData().worldGenOptions().generateStructures()))
			throw new AssertionError("esta cena pede GALETO_MUNDO=inteiro");
		Relogio.comandos(palco, "gamemode creative @p", "gamerule advance_time false", "time set 3000", "weather clear", "tp @p 0 200 0");
		voar();
		final String so = System.getenv("GALETO_QUAIS");
		final List<String> treinos = List.of(System.getenv().getOrDefault("GALETO_TREINO", "").split(","));
		for (String slug : so == null ? Aprendizado.get().mestres().stream().map(Aprendizado.Mestre::slug).toList() : List.of(so.split(",")))
			casa(slug, treinos.contains(slug));
	}

	private void voar() {
		palco.fazerNoServidor(p -> {
			p.getAbilities().flying = p.getAbilities().mayfly;
			p.onUpdateAbilities();
		});
	}

	private void olhar(Vec3 de, Vec3 para, String nome, boolean doChao) {
		final int chao = !doChao ? -64 : palco.noServidor(p -> p.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, (int) Math.floor(de.x), (int) Math.floor(de.z)));
		palco.comando(String.format(Locale.ROOT, "tp @p %.1f %.1f %.1f facing %.1f %.1f %.1f", de.x, Math.max(de.y, chao + 1), de.z, para.x, para.y, para.z));
		palco.chegar();
		voar();
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		palco.esperar(20);
		final int[] pronto = {0};
		palco.esperarAte(300, () -> (pronto[0] = palco.noCliente(mc -> mc.levelRenderer.hasRenderedAllSections()) ? pronto[0] + 1 : 0) >= 8);
		palco.foto(nome);
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
	}

	private static MestreEntity dono(net.minecraft.server.level.ServerPlayer p, String slug) {
		return p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(64), m -> m.slug().equals(slug) && m.casa() != null).stream().findFirst().orElse(null);
	}

	private void casa(String slug, boolean treinar) {
		final Pair<BlockPos, Holder<Structure>> onde = palco.noServidor(p -> {
			final ServerLevel m = (ServerLevel) p.level();
			final Holder<Structure> ela = m.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, GaletocraftMod.id("casa_de_mestre_" + slug)));
			return m.getChunkSource().getGenerator().findNearestMapStructure(m, HolderSet.direct(ela), BlockPos.ZERO, 40, false);
		});
		palco.conferir(onde != null, slug + ": a casa dele existe a menos de quatorze mil blocos do começo");
		if (onde == null)
			return;
		final BlockPos la = onde.getFirst();
		VilaCena.desenharLonge(palco, 6);
		palco.comando("tp @p " + la.getX() + " 160 " + la.getZ());
		palco.carregar(la.getX() - 48, la.getZ() - 48, la.getX() + 48, la.getZ() + 48);
		palco.chegar();
		voar();
		final BoundingBox caixa = palco.noServidor(p -> {
			final Structure ela = p.level().registryAccess().lookupOrThrow(Registries.STRUCTURE).getValue(GaletocraftMod.id("casa_de_mestre_" + slug));
			final StructureStart s = ((ServerLevel) p.level()).structureManager().startsForStructure(new net.minecraft.world.level.ChunkPos(la), e -> e == ela).stream().findFirst().orElse(null);
			return s == null ? null : BoundingBox.encapsulatingBoxes(s.getPieces().stream().map(x -> x.getBoundingBox()).toList()).orElseThrow();
		});
		palco.conferir(caixa != null, slug + ": nasceu onde a busca disse, " + la.toShortString());
		if (caixa == null)
			return;
		final int[] conta = palco.noServidor(p -> {
			int baus = 0, folhas = 0;
			for (BlockPos b : BlockPos.betweenClosed(caixa.minX(), caixa.minY(), caixa.minZ(), caixa.maxX(), caixa.maxY(), caixa.maxZ())) {
				if (p.level().getBlockEntity(b) instanceof RandomizableContainerBlockEntity c && c.getLootTable() != null)
					baus++;
				if (p.level().getBlockState(b).getBlock() instanceof LeavesBlock && !p.level().getBlockState(b).getValue(LeavesBlock.PERSISTENT))
					folhas++;
			}
			return new int[] { baus, folhas };
		});
		palco.log(slug + " em " + la.toShortString() + " (" + palco.noServidor(p -> p.level().getBiome(la).getRegisteredName()) + "): " + conta[0] + " baú, " + conta[1] + " folhas do Minecraft");
		palco.conferirIgual(1, conta[0], slug + ": tem um baú com prêmio");
		palco.conferir(conta[1] <= 25, slug + ": nenhuma árvore do Minecraft nasceu dentro");
		final BlockPos meio = caixa.getCenter();
		final int graos = palco.noServidor(p -> p.getInventory().countItem(ModItens.GRAOS));
		palco.comando("tp @p " + meio.getX() + " " + (caixa.maxY() + 2) + " " + meio.getZ());
		palco.conferir(palco.esperarAte(300, () -> palco.noServidor(p -> p.getInventory().countItem(ModItens.GRAOS)) > graos), slug + ": quem pisa lá ganha Grãos");
		palco.esperar(25);
		palco.foto(slug + "_letreiro");
		palco.chegar();
		voar();
		palco.conferir(palco.esperarAte(80, () -> palco.noServidor(p -> dono(p, slug) != null)), slug + ": o Mestre está em casa");
		palco.foto(slug + "_achou");
		palco.conferir(palco.noServidor(p -> p.getInventory().countItem(ModItens.GRAOS)) >= graos + 25, slug + ": achar a casa dá Grãos");
		palco.conferirIgual(1L, palco.noServidor(p -> Lugares.de(p).stream().filter(l -> l.tipo().equals("casa_de_mestre") && l.onde().atY(0).closerThan(la.atY(0), 60)).count()), slug + ": a casa está no mapa");
		final MestreEntity.Casa casa = palco.noServidor(p -> dono(p, slug) instanceof MestreEntity m ? m.casa() : null);
		if (casa == null)
			return;
		palco.esperar(30);
		palco.fazerNoServidor(p -> {
			final MestreEntity m = dono(p, slug);
			palco.log(slug + ": assento " + casa.assento() + ", terreiro " + casa.terreiro() + ", ele em " + m.position());
			palco.conferir(m.sentado() && m.position().distanceTo(casa.assento()) < 0.2, slug + ": sentado no lugar dele");
			palco.conferirIgual(2, m.classe(), slug + ": em casa ele ensina tudo");
			palco.conferirIgual(1, p.level().getEntitiesOfClass(MestreEntity.class, p.getBoundingBox().inflate(64)).size(), slug + ": e é um só");
		});
		final Vec3 terreiro = casa.terreiro(), casaRumo = casa.paraCasa(), lado = new Vec3(-casaRumo.z, 0, casaRumo.x), miolo = terreiro.add(casaRumo.scale(8)).add(0, 6, 0);
		olhar(terreiro.subtract(casaRumo.scale(17)).add(lado.scale(17)).add(0, 17, 0), miolo.add(0, -2, 0), slug + "_alto", true);
		olhar(terreiro.subtract(casaRumo.scale(11)).add(lado.scale(5)).add(0, 1.2, 0), miolo, slug + "_chao", true);
		olhar(casa.assento().subtract(casaRumo.scale(3.4)).add(lado.scale(1.2)).add(0, 0.2, 0), casa.assento().add(0, 1.1, 0), slug + "_dono", false);
		if (treinar)
			treinar(slug, casa);
	}

	private void treinar(String slug, MestreEntity.Casa casa) {
		palco.comando("gamemode survival @p");
		final String aluno = switch (slug) {
			case "granizo" -> "cisnevao";
			case "penumbra" -> "corveu";
			case "braseiro" -> "pirococo";
			case "mare" -> "axococo";
			default -> "taturico";
		};
		palco.bando(aluno + ":40", "wukoco:50", "kintsugema:50");
		palco.esperar(5);
		final UUID id = palco.noServidor(p -> br.galetocraft.captura.EquipeTreinador.de(p).equipe().getFirst().id());
		final Vec3 frente = casa.assento().subtract(casa.paraCasa().scale(2.2));
		palco.comando(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f facing %.2f %.2f %.2f", frente.x, frente.y + 0.6, frente.z, casa.assento().x, casa.assento().y + 1.2, casa.assento().z));
		palco.esperar(20);
		palco.fazerNoServidor(p -> dono(p, slug).interact(p, InteractionHand.MAIN_HAND));
		palco.conferir(palco.esperarAte(40, () -> "TelaMestre".equals(palco.tela())), slug + ": ele conversa");
		palco.esperar(10);
		palco.foto(slug + "_conversa");
		final String golpe = palco.noCliente(mc -> mc.screen instanceof TelaMestre t ? t.primeiroGolpe(id) : null);
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof TelaMestre t)
				t.treinar(id, golpe);
		});
		palco.conferir(palco.esperarAte(200, () -> "TelaRinha".equals(palco.tela())), slug + ": o treino de " + golpe + " começou");
		palco.fazerNoCliente(mc -> {
			if (mc.screen instanceof TelaRinha t) {
				t.fecharBoasVindas();
				t.acelerarSempre(true);
			}
		});
		palco.esperar(70);
		palco.foto(slug + "_treino");
		palco.fazerNoServidor(p -> {
			palco.log(slug + ": a pessoa em " + p.position() + ", o Mestre em " + dono(p, slug).position());
			palco.conferir(p.position().distanceTo(casa.terreiro()) < 9 && Math.abs(p.getY() - casa.terreiro().y) < 1.1, slug + ": a Rinha é no terreiro da frente");
		});
		palco.conferir(PlumasCena.vencer(palco), slug + ": o treino acabou");
		palco.conferir(palco.noServidor(p -> Plumas.venceu(p, slug)), slug + ": venceu o Mestre");
		if (Plumas.DE_FORA.contains(slug)) {
			palco.conferirIgual(0, palco.noServidor(p -> Plumas.quantas(p)), slug + ": o de longe não pinta pluma dos sete");
			palco.conferir(palco.noServidor(p -> p.getInventory().contains(s -> s.is(ModItens.PENAS_ESPECIAIS.get(br.galetocraft.captura.PenaEspecial.MESTRA)))), slug + ": mas deixa a Pena Mestra");
		}
		palco.conferir(palco.esperarAte(700, () -> palco.noServidor(p -> dono(p, slug) instanceof MestreEntity m && m.sentado() && m.position().distanceTo(casa.assento()) < 0.3)), slug + ": e volta a sentar em casa");
		palco.fazerNoCliente(mc -> mc.setScreen(null)); // a pergunta do nome de guerra
		palco.esperar(5);
		palco.foto(slug + "_depois");
		palco.comando("gamemode creative @p");
		palco.esperar(5);
		voar();
	}
}
