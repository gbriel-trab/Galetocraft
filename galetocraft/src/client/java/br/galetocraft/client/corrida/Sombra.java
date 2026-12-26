package br.galetocraft.client.corrida;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.corrida.Corrida;
import br.galetocraft.corrida.Rastro;
import br.galetocraft.corrida.Volta;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.texto.Textos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A sombra da melhor volta: um galeto que só existe neste computador e refaz o {@link Rastro} de alguém, passo a passo com quem corre. Quanto
 * mais perto de quem corre e dos olhos dele, mais ela some: nunca tapa o caminho.
 */
public final class Sombra extends GaloEntity {
	/** Números de corpo que o servidor nunca usa. */
	private static final int NUMERO = -770_024;
	/** De que distância ela começa a aparecer e em que distância se vê toda, em blocos; e o quanto é "toda". */
	private static final double SOME = 1.6, INTEIRA = 5;
	private static final float FORTE = 0.55f;
	/** Quanto ela demora para se desfazer quando o caminho acaba, em tiques. */
	private static final int DESFAZ = 20;

	private final Vec3 largada;
	private final Rastro rastro;
	private int passo;

	private Sombra(EntityType<? extends GaloEntity> tipo, ClientLevel mundo, Vec3 largada, Corrida.Sombra s) {
		super(tipo, mundo);
		this.largada = largada;
		rastro = new Rastro(s.rastro());
		setId(NUMERO);
		definirPapel(Papel.MONTARIA);
		noPhysics = true;
		setCustomName(s.sua() ? Textos.t("corrida.sombra.sua", Volta.texto(s.tempo())) : Textos.t("corrida.sombra.de", s.nome(), Volta.texto(s.tempo())));
		por(0);
		setOldPosAndRot();
	}

	/** Ela aparece na largada, no mundo de quem corre. Null = não há o que mostrar. */
	@SuppressWarnings("unchecked")
	static @Nullable Sombra nascer(ClientLevel mundo, Vec3 largada, Corrida.Sombra s) {
		if (!BuiltInRegistries.ENTITY_TYPE.containsKey(GaletocraftMod.id(s.especie())) || new Rastro(s.rastro()).quantos() < 2)
			return null;
		final Sombra ela = new Sombra((EntityType<? extends GaloEntity>) BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(s.especie())), mundo, largada, s);
		mundo.addEntity(ela);
		return ela;
	}

	private void por(int passo) {
		this.passo = passo;
		setPos(largada.add(rastro.longe(passo)));
		setYRot(rastro.giro(passo));
		yBodyRot = yHeadRot = getYRot();
	}

	/** O mundo já guardou o ponto de antes: aqui ela dá o passo que quem corre está dando neste mesmo tique. */
	@Override
	public void tick() {
		yBodyRotO = yBodyRot;
		yHeadRotO = yHeadRot;
		final Vec3 antes = position();
		por(CorridaNaTela.passoDaSombra());
		updateWalkAnimation((float) position().subtract(antes).horizontalDistance());
	}

	/** Quanto dela se vê agora, de 0 a 1. */
	public float vista(float parcial) {
		final Minecraft mc = Minecraft.getInstance();
		final Vec3 aqui = getPosition(parcial);
		double longe = mc.gameRenderer.getMainCamera().position().distanceTo(aqui.add(0, getBbHeight() * 0.5, 0));
		if (mc.player != null)
			longe = Math.min(longe, mc.player.getRootVehicle().getPosition(parcial).distanceTo(aqui));
		return FORTE * (float) Mth.clamp((longe - SOME) / (INTEIRA - SOME), 0, 1) * Mth.clamp(1 - (passo - rastro.fim()) / (float) DESFAZ, 0, 1);
	}

	/** Quem corre nela é só lembrança: o corpo anda como quem leva alguém. */
	@Override
	public boolean isVehicle() {
		return true;
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}
}
