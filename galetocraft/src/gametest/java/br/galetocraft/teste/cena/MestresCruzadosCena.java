package br.galetocraft.teste.cena;

import java.util.List;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.galista.Aparencia;
import br.galetocraft.galista.DadosGalista;
import br.galetocraft.galista.GalistaEntity;
import br.galetocraft.galista.Galistas;
import br.galetocraft.mestre.CadeiraBlock;
import br.galetocraft.mestre.Cadeiras;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.mestre.NoiteDosMestres;
import br.galetocraft.mestre.NoiteLugar;
import br.galetocraft.rinha.EventosRinha;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Mestres e galista no meio de outra coisa: a casa por cima da roda, a cadeira virada debaixo do Mestre, o barco, o galista
 * que chega durante uma Rinha e o cordel de quem vai embora antes da festa.
 */
public final class MestresCruzadosCena implements CenaNoJogo {
	private static final BlockPos CADEIRA = new BlockPos(0, -60, -6);
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		NoiteCena.comAsNove(palco);
		try {
			rodaForaDoTelhado();
			galistaEsperaARinha();
			cadeiraVirada();
			revancheAteDepoisDoSol();
			cordelDeQuemFoiEmbora();
		} finally {
			palco.comando("fill -16 -56 -16 16 -56 16 air");
			palco.comando("setblock 0 -60 -6 air");
			palco.fazerNoServidor(Cadeiras::testeOutraNoite);
			palco.limpar();
		}
	}

	private void rodaForaDoTelhado() {
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.comando("fill -12 -56 -12 12 -56 12 minecraft:oak_planks");
		palco.esperar(5);
		palco.conferir(palco.noServidor(p -> {
			final NoiteLugar l = NoiteLugar.procurar(p.level(), p.position(), p.getYRot());
			return l == null || l.centro().getY() == p.getBlockY();
		}), "dentro de casa, os sete não vão para o telhado");
		palco.comando("fill -12 -56 -12 12 -56 12 air");
		palco.esperar(5);
		palco.conferir(palco.noServidor(p -> NoiteLugar.procurar(p.level(), p.position(), p.getYRot()) != null), "a céu aberto a roda cabe");
	}

	private void galistaEsperaARinha() {
		palco.comando("time set 2000");
		palco.bando("taturico:12", "axococo:11", "espinhoco:10");
		palco.conferir(LutaDeTeste.contraIndomado(palco, "taturico:12"), "uma Rinha contra um indomado");
		final GalistaEntity ele = palco.noServidor(p -> Galistas.testeChegar(p, new DadosGalista.Pessoa("Tonho", Aparencia.VAQUEIRO),
				List.of(Palco.galeto("axococo:12", p.getRandom()), Palco.galeto("espinhoco:12", p.getRandom())), new Vec3(18.5, -60, -10.5)));
		palco.conferir(palco.esperarAte(500, () -> palco.noServidor(p -> ele.momento() == GalistaEntity.Momento.ESPERANDO)), "o galista chega no meio dela");
		palco.conferir(palco.noServidor(p -> ele.distanceTo(p) > 8), "e para do lado de fora da roda");
		palco.fazerNoServidor(p -> ele.testeAdiantar(5000));
		palco.esperar(30);
		palco.foto("galista_espera");
		palco.conferir(palco.noServidor(p -> ele.momento() == GalistaEntity.Momento.ESPERANDO && ele.fala() == null), "espera calado, sem desistir");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.FUGA));
		palco.conferir(palco.esperarAte(300, () -> palco.noServidor(p -> ele.fala() != null)), "acabou a Rinha: aí sim ele grita o desafio");
		palco.conferirIgual(GalistaEntity.Momento.ESPERANDO, palco.noServidor(p -> ele.momento()), "e espera a resposta");
		palco.fazerNoServidor(p -> ele.discard());
		palco.limpar();
	}

	private static void por(ServerPlayer p, Direction frente) {
		final CadeiraBlock b = CadeiraBlock.cadeiras().get("braseiro");
		p.level().setBlockAndUpdate(CADEIRA, b.defaultBlockState().setValue(CadeiraBlock.FACING, frente));
		b.setPlacedBy(p.level(), CADEIRA, p.level().getBlockState(CADEIRA), p, ItemStack.EMPTY);
	}

	private static MestreEntity nela(ServerPlayer p) {
		return NoiteCena.mestres(p).stream().filter(m -> CADEIRA.equals(m.cadeira()) && !m.indoEmbora()).findFirst().orElse(null);
	}

	private void cadeiraVirada() {
		palco.fazerNoServidor(Cadeiras::testeOutraNoite);
		palco.comando("tp @p 0.5 -60 1.5 180 6");
		palco.fazerNoServidor(p -> por(p, Direction.SOUTH));
		palco.comando("time set 12050");
		palco.conferir(palco.esperarAte(500, () -> palco.noServidor(p -> nela(p) != null && nela(p).sentado())), "o Mestre senta");
		palco.fazerNoServidor(p -> {
			p.level().removeBlock(CADEIRA, false);
			por(p, Direction.EAST);
		});
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(p -> nela(p) != null && nela(p).sentado()
				&& Math.abs(net.minecraft.util.Mth.wrapDegrees(nela(p).getYRot() - Direction.EAST.toYRot())) < 1)), "viraram a cadeira: ele se vira com ela");
		palco.esperar(5);
		palco.foto("cadeira_virada");
		palco.fazerNoServidor(p -> p.level().getBlockState(CADEIRA).useWithoutItem(p.level(), p,
				new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(CADEIRA), Direction.UP, CADEIRA, false)));
		palco.esperar(4);
		palco.conferir(palco.noServidor(p -> !p.isPassenger()), "o jogador não senta no colo dele");
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		palco.conferir(palco.noServidor(p -> {
			final var barco = EntityType.OAK_BOAT.create(p.level(), EntitySpawnReason.COMMAND);
			barco.setPos(nela(p).position());
			p.level().addFreshEntity(barco);
			final boolean levou = nela(p).startRiding(barco);
			barco.discard();
			return !levou;
		}), "um barco não leva o Mestre");
		palco.comando("setblock 0 -60 -6 air");
		palco.conferir(palco.esperarAte(300, () -> palco.noServidor(p -> NoiteCena.mestres(p).isEmpty())), "sem cadeira, ele vai embora");
	}

	/** A luta que começa antes do amanhecer e acaba depois dele gasta a noite em que começou, e não a que vem. */
	private void revancheAteDepoisDoSol() {
		final List<UUID> ids = palco.bando(NoiteCena.BANDO);
		palco.fazerNoServidor(Cadeiras::testeOutraNoite);
		palco.comando("tp @p 0.5 -60 1.5 180 6");
		palco.fazerNoServidor(p -> por(p, Direction.SOUTH));
		palco.comando("time set 23000");
		palco.conferir(palco.esperarAte(500, () -> palco.noServidor(p -> nela(p) != null && nela(p).sentado())), "de madrugada, o Mestre ainda vem");
		palco.fazerNoServidor(p -> Cadeiras.testeLutar(p, nela(p), ids.subList(0, 3)));
		palco.conferir(palco.esperarAte(60, () -> palco.noServidor(GerenciadorRinhas::emRinha)), "a revanche começa");
		palco.comando("time set 24050");
		palco.esperar(30);
		palco.conferir(palco.noServidor(p -> GerenciadorRinhas.emRinha(p) && !NoiteCena.mestres(p).isEmpty()), "amanheceu no meio: a luta continua");
		palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.VITORIA));
		palco.conferir(palco.esperarAte(400, () -> palco.noServidor(p -> !GerenciadorRinhas.emRinha(p) && !GerenciadorRinhas.emCena(p))), "ela acaba de dia");
		palco.conferir(palco.noServidor(p -> PlumasCena.meta(p, "cadeira")), "e a vitória conta");
		palco.conferir(palco.noServidor(p -> !Cadeiras.testeJaValeu(p, "braseiro")), "mas a XP da noite que vem ainda está lá");
		palco.comando("setblock 0 -60 -6 air");
		palco.conferir(palco.esperarAte(400, () -> palco.noServidor(p -> NoiteCena.mestres(p).isEmpty())), "de manhã ele vai embora");
	}

	private static long noChao(ServerPlayer p, java.util.function.Predicate<ItemStack> qual) {
		return p.level().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(8), i -> qual.test(i.getItem())).size();
	}

	private static long cordeis(ServerPlayer p) {
		return p.getInventory().getNonEquipmentItems().stream().filter(i -> i.is(Items.WRITTEN_BOOK)).count();
	}

	private void cordelDeQuemFoiEmbora() {
		NoiteCena.comAsNove(palco);
		palco.comando("advancement revoke @p everything"); // outra cena já pode ter vencido a noite
		final List<UUID> ids = palco.bando(NoiteCena.BANDO);
		palco.comando("tp @p 0.5 -60 0.5 0 0");
		palco.comando("time set 246000");
		palco.conferir(palco.noServidor(NoiteDosMestres::chamar), "o jogador chama os sete, no dia 11");
		palco.esperar(25);
		palco.comando("time set 13600"); // o que "/time set night" faz: volta ao primeiro dia
		palco.conferir(NoiteCena.ateAFase(palco, "SORTEIO", 1200), "eles vêm");
		for (int luta = 0; luta < 3; luta++) {
			palco.conferir(NoiteCena.ateAFase(palco, "ESPERA", 600), "a vez da luta " + (luta + 1));
			palco.fazerNoServidor(p -> NoiteDosMestres.testeLutar(p, ids.subList(0, 3)));
			palco.conferir(palco.esperarAte(60, () -> palco.noServidor(GerenciadorRinhas::emRinha)), "ela começa");
			palco.esperar(10);
			palco.fazerNoServidor(p -> GerenciadorRinhas.testeAcabar(p, EventosRinha.Fim.VITORIA));
			palco.esperar(5);
		}
		palco.conferirIgual(0L, palco.noServidor(MestresCruzadosCena::cordeis), "a terceira acabou agora: o cordel ainda não veio");
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < 36; i++)
				p.getInventory().setItem(i, new ItemStack(Items.COBBLESTONE, 64));
			p.getInventory().setItem(net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND, new ItemStack(Items.COBBLESTONE, 64));
		});
		palco.comando("tp @p 0.5 -60 70.5 0 0");
		palco.conferir(palco.esperarAte(60, () -> "".equals(NoiteCena.fase(palco))), "o jogador vai para casa e a noite se desfaz");
		palco.conferirIgual(1L, palco.noServidor(p -> noChao(p, i -> i.is(Items.WRITTEN_BOOK))), "de bolsa cheia, o cordel fica aos pés dele");
		palco.conferirIgual(1L, palco.noServidor(p -> noChao(p, i -> i.getItem() instanceof BlockItem b && b.getBlock() instanceof CadeiraBlock)), "e a cadeira também");
		palco.conferir(palco.noServidor(p -> PlumasCena.meta(p, "noite")), "e a caderneta marca a noite");
		palco.fazerNoServidor(p -> p.getInventory().clearContent());
		palco.comando("kill @e[type=item]");
	}
}
